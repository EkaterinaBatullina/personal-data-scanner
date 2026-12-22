package scanner.detection

import scanner.detection.detector.DataPatternDetector
import scanner.detection.model.DetectionResult

class PersonalDataDetector(
    private val detectors: List<DataPatternDetector>
) {
    fun detect(text: String): List<DetectionResult> {
        return detectors.flatMap { it.detect(text) }
            .sortedBy { it.startIndex }
    }
}
