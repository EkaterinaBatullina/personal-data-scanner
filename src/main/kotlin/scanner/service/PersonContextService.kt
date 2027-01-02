package scanner.service

import org.springframework.stereotype.Service
import scanner.model.ContextInformation
import scanner.model.ContextInformationType
import scanner.model.PersonMention
import scanner.service.detector.model.DetectionResult
import scanner.service.detector.model.PersonalDataType

@Service
class PersonContextService {
    /*
        Метод обогащения модели обнаруженных людей

        На вход даем:
        - список сущностей, модель которых будет обогащена обнаруженными сведениями
        - детекции: результат работы детекторов (почта/телефон/снилс/паспорт) для обогащения сущности

        Возврат - обогащенные сущности
     */
    fun enrich(
        personMentions: List<PersonMention>,
        detections: List<DetectionResult>,
    ): List<PersonMention> {
        /*
            Пересмотрим
         */
        if (personMentions.isEmpty() || detections.isEmpty()) {
            return personMentions
        }
        /*
            Накапливаем информацию в виде моделей по сущности человека
         */
        val informationByPerson = mutableMapOf<Int, MutableList<ContextInformation>>()

        detections.forEach { detection ->
            /*
                Ищем ближайшую предшествующую сущность человека
             */
            val nearestPersonIndex = personMentions
                .mapIndexedNotNull { index, person ->
                    if (person.endIndex <= detection.startIndex) {
                        index to person.endIndex
                    } else {
                        null
                    }
                }
                .maxByOrNull { it.second }
                ?.first ?: return@forEach

            /*
                Добавление информации в карту
             */
            informationByPerson
                .getOrPut(nearestPersonIndex) { mutableListOf() }
                .add(
                    ContextInformation(
                        value = detection.value,
                        startIndex = detection.startIndex,
                        endIndex = detection.endIndex,
                        type = when (detection.type) {
                            PersonalDataType.EMPLOYMENT_STATUS ->
                                ContextInformationType.EMPLOYMENT_INFORMATION

                            else ->
                                ContextInformationType.PERSONAL_DATA
                        },
                        personalDataType = detection.type.takeIf {
                            it != PersonalDataType.EMPLOYMENT_STATUS
                        },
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
}
