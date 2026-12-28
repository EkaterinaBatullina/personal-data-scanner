package scanner.ml.decoder

import org.springframework.stereotype.Component
import scanner.ml.model.NerEntity
import scanner.ml.model.NerEntityType
import scanner.ml.model.NerLabelPrefix
import scanner.ml.model.NerTokenPrediction

@Component
class BioulLabelDecoder {

    fun decode(
        text: String,
        predictions: List<NerTokenPrediction>
    ): List<NerEntity> {
        if (predictions.isEmpty()) {
            return emptyList()
        }

        val entities = mutableListOf<NerEntity>()
        /*
            Список содержащий токены
            Из которых в настоящий момент собирается сущность

            Типажа такого
            Иван    → B-MIDDLE_NAME
            ##ович  → L-MIDDLE_NAME

            Где хотим получить слитую сущность, которая была предварительно разбита токенизатором
            При выделении токенов в тексте
         */
        val currentTokens = mutableListOf<NerTokenPrediction>()

        predictions.forEach { prediction ->
            val prefix = prediction.label.prefix
            val entityType = prediction.label.entityType

            when (prefix) {
                /*
                    Кейс понятен

                    Если текущим получили О, то все предыдущие можно мержить в сущность
                    И очищать накопленный список
                    Текущий не добавляем
                    Его все равно ни с кем не смержить, он не относится к ФИО
                */
                NerLabelPrefix.O -> {
                    flush(text, currentTokens, entities)
                }

                /*
                    Кейс для условного

                    Ива  → U-MIDDLE_NAME
                    нов  → U-MIDDLE_NAME
                    ич   → U-MIDDLE_NAME

                    НО
                    Будет пропуск кейса если текущая запись Ю
                    Но предыдущая например тоже Ю но не того типа
                    Или предыдущая запись не Ю а Л
                    То есть при ошибочном дроблении фамилии не того типа/индекса
                    Декодер не склеит эти части
                    При обслуживании Ю он допустит только прежние Ю того же типа
                */
                NerLabelPrefix.U -> {
                    val previous = currentTokens.lastOrNull()

                    val canMergeSubtoken =
                        previous != null &&
                                currentTokens.all {
                                    it.label.prefix == NerLabelPrefix.U
                                } &&
                                previous.label.entityType == entityType &&
                                previous.endIndex == prediction.startIndex

                    if (canMergeSubtoken) {
                        currentTokens += prediction
                    } else {
                        /*
                            Сущности Ю будут копиться
                            Первый раз currentTokens пустой
                            Поэтому на этой итерации туда просто добавиться Ю
                            Далее если идет опять Ю того же типа с теми же индексами
                            ветка canMergeSubtoken просто пополняет список пока возомжно
                            а потом уже при другом токене формирование сущности + очистка + добавление нового результата
                            в currentTokens
                        */
                        flush(text, currentTokens, entities)
                        currentTokens += prediction
                    }
                }
                /*
                    Кейс понятен

                    При получении начала
                    мержим накопленное + очищаем список + добавляем на будущее токен
                */
                NerLabelPrefix.B -> {
                    flush(text, currentTokens, entities)
                    currentTokens += prediction
                }
                /*
                    Кейс понятен

                    Для продолжения смотрим на совпадение типа
                    И на предыдущую метку начала или инсайда
                    Заметим очищения пока нет и формирования сущности
                    Пока просто наращиваем предыдущие токены
                */
                NerLabelPrefix.I -> {
                    if (canContinue(currentTokens, entityType)) {
                        currentTokens += prediction
                    } else {
                        flush(text, currentTokens, entities)
                        currentTokens += prediction
                    }
                }
                /*
                    А тут интереснее

                    Используется тот же метод canContinue
                    но он допускает предыдущие токены только
                    Начала либо продолжения
                    То есть мы словно не рассматриваем кейс где предыдущим может лежать еще какой то конец
                    и потом мы опять получаем конец..
                */
                NerLabelPrefix.L -> {
                    if (canContinue(currentTokens, entityType)) {
                        /*
                            Что тут и подтверждается
                            Если смогли добавить л-токен
                            то сразу после этого идет формирование и очистка списка
                            Мы не полагаем что дальше может быть еще один л-токен того же типа
                            который можно смержить со всем этим
                        */
                        currentTokens += prediction
                        flush(text, currentTokens, entities)
                    } else {
                        /*
                            Иначе флашим накопленное
                            И формируем сущность из текущего л-токена
                        */
                        flush(text, currentTokens, entities)
                        entities += createEntity(text, listOf(prediction))
                    }
                }
            }
        }

        flush(text, currentTokens, entities)

        return entities
    }

    private fun canContinue(
        currentTokens: List<NerTokenPrediction>,
        entityType: NerEntityType?
    ): Boolean {
        if (currentTokens.isEmpty() || entityType == null) {
            return false
        }

        val previous = currentTokens.last()

        return previous.label.entityType == entityType &&
                (previous.label.prefix == NerLabelPrefix.B ||
                        previous.label.prefix == NerLabelPrefix.I)
    }

    /*
        Создать сущность из накопленных токенов
        Очистить временный список накапливающий части сущности
     */
    private fun flush(
        text: String,
        currentTokens: MutableList<NerTokenPrediction>,
        entities: MutableList<NerEntity>
    ) {
        if (currentTokens.isEmpty()) {
            return
        }

        entities += createEntity(text, currentTokens)
        currentTokens.clear()
    }

    private fun createEntity(
        text: String,
        tokens: List<NerTokenPrediction>
    ): NerEntity {
        val first = tokens.first()
        val last = tokens.last()

        val startIndex = first.startIndex
        val endIndex = last.endIndex

        require(startIndex >= 0 && endIndex <= text.length) {
            "Entity offsets are outside the source text"
        }

        val averageLogit = tokens.map { it.logit }.average().toFloat()

        return NerEntity(
            text = text.substring(startIndex, endIndex),
            type = requireNotNull(first.label.entityType),
            startIndex = startIndex,
            endIndex = endIndex,
            logit = averageLogit
        )
    }
}
