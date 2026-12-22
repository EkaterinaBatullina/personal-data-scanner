package scanner.detection.detector

import scanner.detection.model.DetectionResult

interface DataPatternDetector {
    fun detect(text: String): List<DetectionResult>
}
