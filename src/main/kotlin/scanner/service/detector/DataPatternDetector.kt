package scanner.service.detector

import scanner.service.detector.model.DetectionResult

interface DataPatternDetector {
    fun detect(text: String): List<DetectionResult>
}
