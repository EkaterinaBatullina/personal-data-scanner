package scanner.service.fetcher

import org.jsoup.Jsoup
import org.springframework.stereotype.Component
import scanner.client.PageRestClient
import scanner.model.CrawledPage
import scanner.util.validator.HostValidator
import scanner.util.validator.PageValidator
import scanner.util.validator.UrlValidator

/**
 * Максимальное количество перенаправлений — 5.
 */
private const val MAX_REDIRECTS = 5
private const val LOCATION_HEADER = "Location"

/**
 * HTTP-статусы, предполагающие перенаправление.
 */
private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

@Component
class HtmlFetcher(
    private val urlValidator: UrlValidator,
    private val hostValidator: HostValidator,
    private val pageValidator: PageValidator,
    private val pageRestClient: PageRestClient,
) : PageFetcher {

    override fun fetch(url: String): CrawledPage {
        var currentUri = urlValidator.validate(url)

        repeat(MAX_REDIRECTS + 1) { redirectCount ->
            hostValidator.validate(currentUri.host)

            val response = pageRestClient.getPage(currentUri.toString())

            val statusCode = response.statusCode
            val statusCodeValue = statusCode.value()

            if (statusCodeValue in REDIRECT_CODES) {
                if (redirectCount == MAX_REDIRECTS) {
                    throw IllegalStateException("Too many redirects")
                }

                val location = response.headers
                    .getFirst(LOCATION_HEADER)
                    ?: throw IllegalStateException("Redirect without Location header")

                val redirectUri = currentUri.resolve(location).toString()
                currentUri = urlValidator.validate(redirectUri)

                return@repeat
            }

            pageValidator.validate(response)

            val html = Jsoup.parse(
                response.body.inputStream(),
                null,
                currentUri.toString()
            ).outerHtml()

            return CrawledPage(
                url = currentUri,
                html = html,
                partiallyRead = response.partiallyRead,
            )
        }

        throw IllegalStateException("Unable to fetch page")
    }
}
