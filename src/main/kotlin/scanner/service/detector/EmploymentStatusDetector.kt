package scanner.service.detector

import scanner.service.detector.model.DetectionResult
import scanner.service.detector.model.PersonalDataType

class EmploymentStatusDetector : DataPatternDetector {

    private val employmentStatusPatterns = listOf(
        Regex(
            """(?<![\p{L}\p{N}])(?:уволен(?:а|о|ы)?|уволили|увольнени[ея])(?![\p{L}\p{N}])""",
            RegexOption.IGNORE_CASE,
        ),
        Regex(
            """(?<![\p{L}\p{N}])(?:временно\s+)?отстран[её]н(?:а|о|ы)?(?:\s+от\s+(?:работы|должности))?(?![\p{L}\p{N}])""",
            RegexOption.IGNORE_CASE,
        ),
        Regex(
            """(?<![\p{L}\p{N}])бывш(?:ий|ая|ее|ие)\s+(?:сотрудник|сотрудница|работник|работница)(?![\p{L}\p{N}])""",
            RegexOption.IGNORE_CASE,
        ),
        Regex(
            """(?<![\p{L}\p{N}])прекратил(?:а|и)?\s+(?:свою\s+)?работу(?![\p{L}\p{N}])""",
            RegexOption.IGNORE_CASE,
        ),
        Regex(
            """(?<![\p{L}\p{N}])освобожд[её]н(?:а|о|ы)?\s+от\s+(?:занимаемой\s+)?должности(?![\p{L}\p{N}])""",
            RegexOption.IGNORE_CASE,
        ),
    )

    override fun detect(text: String): List<DetectionResult> {
        return employmentStatusPatterns
            .flatMap { regex ->
                regex.findAll(text).map { match ->
                    DetectionResult(
                        type = PersonalDataType.EMPLOYMENT_STATUS,
                        value = match.value,
                        startIndex = match.range.first,
                        endIndex = match.range.last + 1,
                    )
                }
            }
            .sortedBy { it.startIndex }
    }
}
