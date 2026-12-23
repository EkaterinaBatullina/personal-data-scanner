package scanner.service

import org.jsoup.Jsoup
import org.springframework.stereotype.Service
import scanner.detection.PersonalDataDetector
import scanner.detection.model.DetectionResult

@Service
class PageService(
    private val personalDataDetector: PersonalDataDetector
) {
    fun getPersonalData(html: String): List<DetectionResult> {
        val text = Jsoup.parse(html).text()
        return personalDataDetector.detect(text)
    }
}