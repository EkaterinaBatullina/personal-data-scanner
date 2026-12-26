package scanner.model

import scanner.service.detector.model.DetectionResult
import java.net.URI

data class CrawledPage(
    val url: URI,
    val html: String,
    val partiallyRead: Boolean,
    val text: String = "",
    val detections: List<DetectionResult> = emptyList(),
)
