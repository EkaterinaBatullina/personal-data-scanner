package scanner.service

import org.springframework.stereotype.Service
import scanner.controller.model.response.CrawledPageResponse
import scanner.controller.model.response.ScanResponse
import scanner.crawler.SiteCrawler

@Service
class ScanService(
    private val siteCrawler: SiteCrawler,
) {

    fun scan(url: String): ScanResponse {
        val crawledPages = siteCrawler.crawl(url)

        return ScanResponse(
            pages = crawledPages.map { page ->
                CrawledPageResponse(
                    url = page.url,
                    html = page.html
                )
            }
        )
    }
}
