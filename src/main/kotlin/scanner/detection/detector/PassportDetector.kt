package scanner.detection.detector

import scanner.detection.model.DetectionResult
import scanner.detection.model.PersonalDataType

class PassportDetector : DataPatternDetector {

    private val passportRegex = Regex(
        """(?<![A-Za-zА-Яа-яЁё0-9])\d{4}(?:[ -]?\d{6})(?![A-Za-zА-Яа-яЁё0-9])"""
    )

    override fun detect(text: String): List<DetectionResult> {
        return passportRegex.findAll(text).map { match ->
            DetectionResult(
                type = PersonalDataType.PASSPORT,
                value = match.value,
                startIndex = match.range.first,
                endIndex = match.range.last + 1
            )
        }.toList()
    }
}
