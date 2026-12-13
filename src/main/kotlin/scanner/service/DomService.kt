package scanner.service

import org.jsoup.Jsoup
import org.springframework.stereotype.Service
import scanner.model.CrawledPage
import scanner.util.isInternalLink
import java.net.URI

private const val LINK_CSS_SELECTOR = "a[href]"
private const val LINK_ATTRIBUTE_KEY = "href"

@Service
class DomService {

    fun getLinks(startUri: URI, page: CrawledPage): List<URI> {
        val documentLinks = mutableListOf<URI>()
        val document = Jsoup.parse(
            page.html,
            page.url.toString()
        )

        for (link in document.select(LINK_CSS_SELECTOR)) {

            val linkUri = try {
                page.url.resolve(link.attr(LINK_ATTRIBUTE_KEY)).normalize()
            } catch (e: Exception) {
                continue
            }

            if (!linkUri.isInternalLink(startUri)) {
                continue
            }

            val normalizedUri = URI(
                linkUri.scheme,
                linkUri.authority,
                linkUri.path,
                linkUri.query,
                null
            )

            documentLinks.add(normalizedUri)
        }

        return documentLinks
    }
}
