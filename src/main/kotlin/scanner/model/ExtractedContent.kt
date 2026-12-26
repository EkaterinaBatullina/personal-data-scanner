package scanner.model

import scanner.service.detector.model.DetectionResult

data class ExtractedContent(
    val text: String,
    val detections: List<DetectionResult>
)