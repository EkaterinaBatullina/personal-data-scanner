package scanner.service.detector

import scanner.service.detector.model.DetectionResult
import scanner.service.detector.model.PersonalDataType

class PhoneDetector : DataPatternDetector {

    private val phoneRegex = Regex(
        """(?<![\d+])(?:(?:\+7|8)[\s(]*9\d{2}[)\s-]*\d{3}[\s-]*\d{2}[\s-]*\d{2}|(?<!\+\d )9\d{2}[\s-]+\d{3}[\s-]+\d{2}[\s-]+\d{2})(?!\d)"""
    )

    override fun detect(text: String): List<DetectionResult> {
        return phoneRegex.findAll(text).map { match ->
            DetectionResult(
                type = PersonalDataType.PHONE,
                value = match.value,
                startIndex = match.range.first,
                endIndex = match.range.last + 1
            )
        }.toList()
    }
}