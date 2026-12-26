package scanner.service.detector

import scanner.service.detector.model.DetectionResult
import scanner.service.detector.model.PersonalDataType

class EmailDetector : DataPatternDetector {

    private val emailRegex = Regex(
        """(?i)(?<![A-Z0-9._%+!-])[A-Z0-9_%+!-]+(?:\.[A-Z0-9_%+!-]+)*@[A-Z0-9](?:[A-Z0-9-]*[A-Z0-9])?(?:\.[A-Z0-9](?:[A-Z0-9-]*[A-Z0-9])?)+\b"""
    )

    override fun detect(text: String): List<DetectionResult> {
        return emailRegex.findAll(text).map { match ->
            DetectionResult(
                type = PersonalDataType.EMAIL,
                value = match.value,
                startIndex = match.range.first,
                endIndex = match.range.last + 1
            )
        }.toList()
    }
}
