package scanner.service.crawler

import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import scanner.configuration.property.CrawlerProperties
import scanner.service.detector.model.DetectionResult
import scanner.service.detector.model.PersonalDataType
import scanner.service.fetcher.PageFetcher
import scanner.model.CrawledPage
import scanner.service.DomService
import scanner.service.PageService
import java.net.URI

class SiteCrawlerTest {

    private val crawlerProperties = CrawlerProperties(
        maxPages = 100,
        maxResponseSize = 2097152,
    )

    private val htmlFetcher = mockk<PageFetcher>()
    private val domService = mockk<DomService>()
    private val pageService = mockk<PageService>()

    private val siteCrawler = SiteCrawler(
        crawlerProperties = crawlerProperties,
        htmlFetcher = htmlFetcher,
        domService = domService,
        pageService = pageService,
    )

    @Test
    fun `should crawl start page`() {
        val startUri = URI("https://example.com")
        val html = "<html><body>Hello world</body></html>"

        val crawledPage = CrawledPage(
            url = startUri,
            html = html,
            partiallyRead = false,
        )

        every {
            htmlFetcher.fetch(startUri.toString())
        } returns crawledPage

        every {
            pageService.extractContent(html)
        } returns mockk {
            every { detections } returns emptyList()
        }

        every {
            domService.getLinks(startUri, crawledPage)
        } returns emptyList()

        val result = siteCrawler.crawl(startUri)

        assertSoftly(result) {
            shouldHaveSize(1)
            first().url shouldBe startUri
            first().html shouldBe html
            first().detections shouldBe emptyList()
        }
    }

    @Test
    fun `should add detected personal data to crawled page`() {
        val startUri = URI("https://example.com")
        val html = "<html><body>Contact: user@example.com</body></html>"

        val crawledPage = CrawledPage(
            url = startUri,
            html = html,
            partiallyRead = false,
        )

        val detections = listOf(
            DetectionResult(
                type = PersonalDataType.EMAIL,
                value = "user@example.com",
                startIndex = 9,
                endIndex = 25,
            )
        )

        every {
            htmlFetcher.fetch(startUri.toString())
        } returns crawledPage

        every {
            pageService.extractContent(html)
        } returns mockk {
            every { this@mockk.detections } returns detections
        }

        every {
            domService.getLinks(startUri, crawledPage)
        } returns emptyList()

        val result = siteCrawler.crawl(startUri)

        assertSoftly(result) {
            shouldHaveSize(1)
            first().detections shouldBe detections
            first().url shouldBe startUri
            first().html shouldBe html
        }
    }
}
