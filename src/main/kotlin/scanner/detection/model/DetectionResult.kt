package scanner.detection.model

data class DetectionResult(
    val type: PersonalDataType,
    val value: String,
    val startIndex: Int,
    val endIndex: Int
)
