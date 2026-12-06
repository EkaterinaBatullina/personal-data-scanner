package scanner.crawler

import org.jsoup.Jsoup
import org.springframework.stereotype.Component
import scanner.fetcher.PageFetcher
import scanner.model.CrawledPage
import scanner.validator.UrlValidator
import java.net.URI

private const val MAX_PAGES = 100

@Component
class SiteCrawler(
    private val htmlFetcher: PageFetcher,
    private val urlValidator: UrlValidator
) {

    fun crawl(startUrl: String): List<CrawledPage> {
        val startUri = urlValidator.validate(startUrl)

        val pagesToVisit = ArrayDeque<URI>()
        val visitedPages = mutableSetOf<URI>()
        val crawledPages = mutableListOf<CrawledPage>()

        pagesToVisit.add(startUri)

        while (pagesToVisit.isNotEmpty() && crawledPages.size < MAX_PAGES) {
            val currentUri = pagesToVisit.removeFirst()

            if (!visitedPages.add(currentUri)) {
                continue
            }

            val response = htmlFetcher.fetch(currentUri.toString())

            crawledPages.add(response)

            val document = Jsoup.parse(
                response.html,
                response.url.toString()
            )

            for (link in document.select("a[href]")) {
                val linkUri = try {
                    response.url.resolve(link.attr("href")).normalize()
                } catch (e: Exception) {
                    continue
                }

                if (!isInternalLink(linkUri, startUri)) {
                    continue
                }

                val normalizedUri = URI(
                    linkUri.scheme,
                    linkUri.authority,
                    linkUri.path,
                    linkUri.query,
                    null
                )

                if (normalizedUri !in visitedPages &&
                    normalizedUri !in pagesToVisit
                ) {
                    pagesToVisit.add(normalizedUri)
                }
            }
        }

        return crawledPages
    }

    private fun isInternalLink(uri: URI, startUri: URI): Boolean {
        return uri.scheme?.lowercase() in setOf("http", "https") &&
                uri.host.equals(startUri.host, ignoreCase = true) &&
                effectivePort(uri) == effectivePort(startUri) &&
                uri.userInfo == null
    }

    private fun effectivePort(uri: URI): Int {
        return when {
            uri.port != -1 -> uri.port
            uri.scheme.equals("https", ignoreCase = true) -> 443
            else -> 80
        }
    }
}
