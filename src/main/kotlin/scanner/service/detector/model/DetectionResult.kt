package scanner.service.detector.model

data class DetectionResult(
    val type: PersonalDataType,
    val value: String,
    val startIndex: Int,
    val endIndex: Int
)
