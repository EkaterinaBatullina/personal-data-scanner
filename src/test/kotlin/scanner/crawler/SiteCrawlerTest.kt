package scanner.crawler

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import scanner.fetcher.PageFetcher
import scanner.model.CrawledPage
import scanner.validator.UrlValidator
import java.net.URI

class SiteCrawlerTest {

    @Test
    fun `should crawl internal pages and ignore external links`() {
        val pages = mapOf(
            "https://example.com/" to """
                <html>
                    <body>
                        <a href="/about">About</a>
                        <a href="/contacts">Contacts</a>
                        <a href="https://other.com/page">External</a>
                        <a href="/about#team">About fragment</a>
                    </body>
                </html>
            """.trimIndent(),

            "https://example.com/about" to """
                <html>
                    <body>
                        <a href="/">Home</a>
                    </body>
                </html>
            """.trimIndent(),

            "https://example.com/contacts" to """
                <html>
                    <body>
                        <h1>Contacts</h1>
                    </body>
                </html>
            """.trimIndent()
        )

        val fetcher = FakePageFetcher(pages)
        val crawler = SiteCrawler(fetcher, UrlValidator())

        val result = crawler.crawl("https://example.com/")

        assertEquals(3, result.size)

        assertEquals(
            listOf(
                "https://example.com/",
                "https://example.com/about",
                "https://example.com/contacts"
            ),
            fetcher.requestedUrls
        )

        assertTrue(
            result.none { it.url.host == "other.com" }
        )
    }

    @Test
    fun `should not crawl the same page more than once`() {
        val pages = mapOf(
            "https://example.com/" to """
                <html>
                    <body>
                        <a href="/about">About</a>
                        <a href="/contacts">Contacts</a>
                    </body>
                </html>
            """.trimIndent(),

            "https://example.com/about" to """
                <html>
                    <body>
                        <a href="/contacts">Contacts</a>
                        <a href="/">Home</a>
                    </body>
                </html>
            """.trimIndent(),

            "https://example.com/contacts" to """
                <html>
                    <body>
                        <a href="/">Home</a>
                        <a href="/about">About</a>
                    </body>
                </html>
            """.trimIndent()
        )

        val fetcher = FakePageFetcher(pages)
        val crawler = SiteCrawler(fetcher, UrlValidator())

        val result = crawler.crawl("https://example.com/")

        assertEquals(3, result.size)
        assertEquals(3, fetcher.requestedUrls.size)
        assertEquals(
            fetcher.requestedUrls.size,
            fetcher.requestedUrls.distinct().size
        )
    }

    @Test
    fun `should not crawl more than maximum number of pages`() {
        val rootUrl = "https://example.com/"

        val links = (1..120).joinToString("\n") { page ->
            """<a href="/page-$page">Page $page</a>"""
        }

        val pages = mapOf(
            rootUrl to """
                <html>
                    <body>
                        $links
                    </body>
                </html>
            """.trimIndent()
        )

        val fetcher = FakePageFetcher(pages)
        val crawler = SiteCrawler(fetcher, UrlValidator())

        val result = crawler.crawl(rootUrl)

        assertEquals(100, result.size)
        assertEquals(100, fetcher.requestedUrls.size)
    }

    private class FakePageFetcher(
        private val pages: Map<String, String>
    ) : PageFetcher {

        val requestedUrls = mutableListOf<String>()

        override fun fetch(url: String): CrawledPage {
            requestedUrls.add(url)

            val uri = URI(url)
            val html = pages[url] ?: "<html></html>"

            return CrawledPage(
                url = uri,
                html = html
            )
        }
    }
}
