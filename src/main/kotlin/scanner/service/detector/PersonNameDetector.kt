package scanner.service.detector

import org.springframework.stereotype.Component
import scanner.ml.initials.InitialsDetector
import scanner.ml.model.NerEntityType
import scanner.ml.service.RussianNerInferenceService
import scanner.service.detector.model.DetectionResult
import scanner.service.detector.model.PersonalDataType

@Component
class PersonNameDetector(
    private val nerService: RussianNerInferenceService,
    private val initialsDetector: InitialsDetector,
) : DataPatternDetector {

    override fun detect(text: String): List<DetectionResult> {
        val initials = initialsDetector.detect(text)

        val nerResults = nerService.detect(text)
            .filter { it.type in NAME_TYPES }
            .filterNot { entity ->
                initials.any { mention ->
                    entity.startIndex < mention.endIndex &&
                            entity.endIndex > mention.startIndex
                }
            }
            .map { entity ->
                DetectionResult(
                    type = PersonalDataType.PERSON_NAME,
                    value = entity.text,
                    startIndex = entity.startIndex,
                    endIndex = entity.endIndex,
                )
            }

        val initialsResults = initials.map { mention ->
            DetectionResult(
                type = PersonalDataType.PERSON_NAME,
                value = mention.text,
                startIndex = mention.startIndex,
                endIndex = mention.endIndex,
            )
        }

        return (nerResults + initialsResults)
            .sortedBy { it.startIndex }
    }

    private companion object {
        val NAME_TYPES = setOf(
            NerEntityType.FIRST_NAME,
            NerEntityType.LAST_NAME,
            NerEntityType.MIDDLE_NAME,
        )
    }
}
