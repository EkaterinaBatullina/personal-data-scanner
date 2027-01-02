package scanner.model

import scanner.service.detector.model.DetectionType

data class PersonalDataMention(
    val type: DetectionType,
    val value: String,
    val startIndex: Int,
    val endIndex: Int,
)
