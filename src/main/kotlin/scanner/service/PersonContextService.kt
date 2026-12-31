package scanner.service

import org.springframework.stereotype.Service
import scanner.model.ContextInformation
import scanner.model.ContextInformationType
import scanner.model.PersonMention
import scanner.service.detector.model.DetectionResult

@Service
class PersonContextService {
    /*
        Метод обогащения модели обнаруженных людей

        На вход даем:
        - исходный текст страницы (для контекста и понимания наличия связи между сущностями)
        - список сущностей, модель которых будет обогащена обнаруженными сведениями
        - детектции: результат работы детекторов (почта/телефон/снилс/паспорт) для обогащения сущности

        Возврат - обогащенные сущности
     */
    fun enrich(
        text: String,
        personMentions: List<PersonMention>,
        detections: List<DetectionResult>,
    ): List<PersonMention> {
        /*
            Пересмотрим

            Для будущей задачи сопоставления не только с детекциями
            но и контекстными словами условными должностями выходить сразу рано
         */
        if (personMentions.isEmpty() || detections.isEmpty()) {
            return personMentions
        }

        val sentences = splitSentences(text)

        /*
            Накапливаем информацию в виде моделей по сущности человека
         */
        val informationByPerson = mutableMapOf<Int, MutableList<ContextInformation>>()

        /*
            Идем по детекциям
            Ищем предложение его содержащее
         */
        detections.forEach { detection ->
            val sentence = sentences.firstOrNull {
                detection.startIndex >= it.startIndex &&
                        detection.endIndex <= it.endIndex
                /*
                    Выход из цикла для детекции с неустановленным предложением
                 */
            } ?: return@forEach

            /*
                Поиск связанных с детекцией людей

                Перебираем сущности обнаруженных на странице
             */
            val relatedPeople = personMentions.indices.filter { personIndex ->
                hasExplicitRelation(
                    sentence = sentence,
                    person = personMentions[personIndex],
                    detection = detection,
                    /*
                        Учет влияния остальнх сущностей
                        Выявление неоднозначной связи с детекцией
                     */
                    otherPeople = personMentions.filterIndexed { index, _ ->
                        index != personIndex
                    },
                )
            }

            /*
                Связь не устанавливается:
                 - Не нашлось связанных людей
                 - Нашлось более одного - какой из сущностей сопоставить неизвестно

                 Условно
                 Иванов Иван Иванович и Петров Пётр Петрович.
                 Контактный телефон: +79991234567.

                 Явной связи нет
             */
            if (relatedPeople.size != 1) {
                return@forEach
            }

            val personIndex = relatedPeople.single()

            /*
                Добавление информации в карту
             */
            informationByPerson
                .getOrPut(personIndex) { mutableListOf() }
                .add(
                    ContextInformation(
                        value = detection.value,
                        startIndex = detection.startIndex,
                        endIndex = detection.endIndex,
                        type = ContextInformationType.PERSONAL_DATA,
                        personalDataType = detection.type,
                    )
                )
        }

        /*
            Обработали все детекции, имеем карту модели человека и списка информации по нему
            Формируем возврат обогащенных сущностей
         */
        return personMentions.mapIndexed { index, person ->
            val newInformation = informationByPerson[index].orEmpty()

            person.copy(
                information = (person.information + newInformation)
                    .sortedBy { it.startIndex }
            )
        }
    }

    private fun hasExplicitRelation(
        sentence: TextRange,
        person: PersonMention,
        detection: DetectionResult,
        otherPeople: List<PersonMention>,
    ): Boolean {
        val sentenceText = sentence.text

        val nameOccurrences = findNameOccurrences(
            text = sentenceText,
            person = person,
        )

        return nameOccurrences.any { occurrence ->
            val absoluteNameEnd =
                sentence.startIndex + occurrence.endIndex

            val hasInterveningPerson = otherPeople.any { otherPerson ->
                findNameOccurrences(sentenceText, otherPerson).any { otherOccurrence ->
                    val absoluteOtherNameStart =
                        sentence.startIndex + otherOccurrence.startIndex

                    absoluteOtherNameStart >= absoluteNameEnd &&
                            absoluteOtherNameStart < detection.startIndex - sentence.startIndex + sentence.startIndex
                }
            }

            (
                    !hasInterveningPerson &&
                            (
                                    hasLabelBeforeName(
                                        text = sentenceText,
                                        nameStart = occurrence.startIndex,
                                    ) ||
                                            hasRelationBetweenNameAndDetection(
                                                text = sentenceText,
                                                nameEnd = occurrence.endIndex,
                                                detectionStart =
                                                detection.startIndex - sentence.startIndex,
                                                detectionEnd =
                                                detection.endIndex - sentence.startIndex,
                                            )
                                    )
                    ) ||
                    hasRelationBetweenDetectionAndName(
                        text = sentenceText,
                        detectionStart =
                        detection.startIndex - sentence.startIndex,
                        detectionEnd =
                        detection.endIndex - sentence.startIndex,
                        nameStart = occurrence.startIndex,
                    )
        }
    }

    /**
     * Например:
     * "Почта Ивана: ivan@example.com"
     * "Телефон Иванова: +79990000000"
     */
    private fun hasLabelBeforeName(
        text: String,
        nameStart: Int,
    ): Boolean {
        val prefixStart =
            (nameStart - MAX_LABEL_PREFIX_LENGTH).coerceAtLeast(0)

        val prefix = text.substring(prefixStart, nameStart)

        return LABEL_BEFORE_NAME.containsMatchIn(prefix)
    }

    /**
     * Например:
     * "Иванов: ivan@example.com"
     * "Иванов использует адрес ivan@example.com"
     */
    private fun hasRelationBetweenNameAndDetection(
        text: String,
        nameEnd: Int,
        detectionStart: Int,
        detectionEnd: Int,
    ): Boolean {
        if (nameEnd > detectionStart) {
            return false
        }

        val distance = detectionStart - nameEnd
        if (distance > MAX_RELATION_DISTANCE) {
            return false
        }

        val between = text.substring(nameEnd, detectionStart)

        return NAME_TO_DATA_RELATION.containsMatchIn(between)
    }

    /**
     * Например:
     * "ivan@example.com — Иванов"
     * "ivan@example.com (Иванов)"
     *
     * Простого соседства имени и значения недостаточно.
     */
    private fun hasRelationBetweenDetectionAndName(
        text: String,
        detectionStart: Int,
        detectionEnd: Int,
        nameStart: Int,
    ): Boolean {
        if (detectionEnd > nameStart) {
            return false
        }

        val distance = nameStart - detectionEnd
        if (distance > MAX_RELATION_DISTANCE) {
            return false
        }

        val between = text.substring(detectionEnd, nameStart)

        return DETECTION_TO_NAME_RELATION.containsMatchIn(between)
    }

    private fun findNameOccurrences(
        text: String,
        person: PersonMention,
    ): List<TextRange> {
        val nameForms = listOfNotNull(
            person.lastName,
            person.firstName,
            person.middleName,
        )
            .flatMap(::nameVariants)
            .map(::normalize)
            .distinct()
            .filter(String::isNotBlank)

        return nameForms.flatMap { name ->
            val pattern = Regex(
                pattern = """(?<![\p{L}\p{N}_])${Regex.escape(name)}(?![\p{L}\p{N}_])""",
                option = RegexOption.IGNORE_CASE,
            )

            pattern.findAll(normalize(text)).map { match ->
                TextRange(
                    startIndex = match.range.first,
                    endIndex = match.range.last + 1,
                    text = text.substring(
                        match.range.first,
                        match.range.last + 1,
                    ),
                )
            }.toList()
        }.distinctBy {
            it.startIndex to it.endIndex
        }
    }

    /**
     * Добавляем несколько распространённых падежных вариантов.
     * Это не полноценная морфология русского языка.
     */
    private fun nameVariants(name: String): Set<String> {
        val normalizedName = normalize(name)

        return buildSet {
            add(normalizedName)

            when {
                normalizedName.endsWith("й") -> {
                    add(normalizedName.dropLast(1) + "я")
                }

                normalizedName.endsWith("а") -> {
                    add(normalizedName.dropLast(1) + "ы")
                }

                normalizedName.endsWith("я") -> {
                    add(normalizedName.dropLast(1) + "и")
                }

                normalizedName.lastOrNull()?.isLetter() == true -> {
                    add(normalizedName + "а")
                }
            }
        }
    }

    private fun normalize(value: String): String =
        value.lowercase().replace('ё', 'е')

    private fun splitSentences(text: String): List<TextRange> {
        val result = mutableListOf<TextRange>()
        var sentenceStart = 0

        SENTENCE_BOUNDARY.findAll(text).forEach { match ->
            addSentence(
                text = text,
                start = sentenceStart,
                end = match.range.first + 1,
                result = result,
            )

            sentenceStart = match.range.last + 1
        }

        addSentence(
            text = text,
            start = sentenceStart,
            end = text.length,
            result = result,
        )

        return result
    }

    private fun addSentence(
        text: String,
        start: Int,
        end: Int,
        result: MutableList<TextRange>,
    ) {
        val raw = text.substring(start, end)

        val leadingWhitespace = raw.indexOfFirst {
            !it.isWhitespace()
        }

        if (leadingWhitespace == -1) {
            return
        }

        val trailingWhitespace = raw.indexOfLast {
            !it.isWhitespace()
        }

        val actualStart = start + leadingWhitespace
        val actualEnd = start + trailingWhitespace + 1

        result += TextRange(
            startIndex = actualStart,
            endIndex = actualEnd,
            text = text.substring(actualStart, actualEnd),
        )
    }

    private data class TextRange(
        val startIndex: Int,
        val endIndex: Int,
        val text: String,
    )

    private companion object {
        const val MAX_LABEL_PREFIX_LENGTH = 40
        const val MAX_RELATION_DISTANCE = 100

        val SENTENCE_BOUNDARY = Regex("""[.!?]\s+|\n+""")

        val LABEL_BEFORE_NAME = Regex(
            pattern = """(?:почт[аы]|телефон|номер|email|e-mail|адрес|контакт(?:ы|ная информация)?)\s*$""",
            option = RegexOption.IGNORE_CASE,
        )

        val NAME_TO_DATA_RELATION = Regex(
            pattern = """^\s*(?:(?:[:—–-])\s*|(?:использует|указал|указан|принадлежит|оставил|оставлен)\s+(?:адрес|почту|телефон|номер)?\s*)""",
            option = RegexOption.IGNORE_CASE,
        )

        val DETECTION_TO_NAME_RELATION = Regex(
            pattern = """^\s*(?:[—–-]|\()\s*""",
        )
    }
}
