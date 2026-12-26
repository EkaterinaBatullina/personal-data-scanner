package scanner.service

import org.springframework.stereotype.Service
import scanner.controller.model.response.CrawledPageResponse
import scanner.controller.model.response.ScanResponse
import scanner.service.crawler.SiteCrawler
import scanner.util.validator.UrlValidator

@Service
class ScanService(
    private val urlValidator: UrlValidator,
    private val siteCrawler: SiteCrawler,
) {
    fun scan(url: String): ScanResponse {
        val uri = urlValidator.validate(url)
        val crawledPages = siteCrawler.crawl(uri)

        val responsePages = crawledPages.map { page ->
            CrawledPageResponse(
                url = page.url,
                html = page.html
            )
        }

        return ScanResponse(pages = responsePages)
    }
}
