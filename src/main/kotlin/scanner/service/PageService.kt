package scanner.service

import org.jsoup.Jsoup
import org.springframework.stereotype.Service
import scanner.service.detector.PersonalDataDetector
import scanner.model.ExtractedContent

@Service
class PageService(
    private val personalDataDetector: PersonalDataDetector,
) {
    fun extractContent(html: String): ExtractedContent {
        val text = Jsoup.parse(html).text()
        return ExtractedContent(
            text = text,
            detections = personalDataDetector.detect(text)
        )
    }
}