package scanner.model

import scanner.service.detector.model.DetectionType

data class ContextInformation(
    val value: String,
    val startIndex: Int,
    val endIndex: Int,
    val type: ContextInformationType,
    val detectionType: DetectionType? = null,
)
