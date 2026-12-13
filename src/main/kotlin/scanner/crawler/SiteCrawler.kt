package scanner.crawler

import org.springframework.stereotype.Component
import scanner.configuration.property.CrawlerProperties
import scanner.fetcher.PageFetcher
import scanner.model.CrawledPage
import scanner.service.DomService
import java.net.URI

@Component
class SiteCrawler(
    private val crawlerProperties: CrawlerProperties,
    private val htmlFetcher: PageFetcher,
    private val domService: DomService,
) {
    fun crawl(startUri: URI): List<CrawledPage> {
        val pagesToVisit = ArrayDeque<URI>()
        val discoveredPages = mutableSetOf<URI>()
        /*
            Ответ - возвращаем список для сохранения очередности обхода
         */
        val crawledPages = mutableListOf<CrawledPage>()

        pagesToVisit.add(startUri)
        discoveredPages.add(startUri)

        while (pagesToVisit.isNotEmpty() && crawledPages.size < crawlerProperties.maxPages) {
            val currentUri = pagesToVisit.removeFirst()

            val crawledPage = try {
                htmlFetcher.fetch(url = currentUri.toString())
            } catch (e: Exception) {
                continue
            }
            crawledPages.add(crawledPage)

            val documentsLinks = domService.getLinks(
                startUri = startUri,
                page = crawledPage,
            )

            for (link in documentsLinks) {
                if (discoveredPages.add(link)) {
                    pagesToVisit.add(link)
                }
            }
        }

        return crawledPages
    }
}
