package scanner.model

import scanner.detection.model.DetectionResult

data class ExtractedContent(
    val text: String,
    val detections: List<DetectionResult>
)