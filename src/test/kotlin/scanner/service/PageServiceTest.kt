package scanner.service

import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import scanner.service.detector.PersonalDataDetector
import scanner.service.detector.model.DetectionResult
import scanner.service.detector.model.PersonalDataType

class PageServiceTest {

    private val personalDataDetector = mockk<PersonalDataDetector>()
    private val pageService = PageService(personalDataDetector)

    @Test
    fun `should detect personal data in html`() {
        val html = """
            <html>
                <body>
                    <p>Contact: user@example.com</p>
                </body>
            </html>
        """

        val expected = listOf(
            DetectionResult(
                type = PersonalDataType.EMAIL,
                value = "user@example.com",
                startIndex = 9,
                endIndex = 25,
            )
        )

        every {
            personalDataDetector.detect("Contact: user@example.com")
        } returns expected

        val result = pageService.extractContent(html)

        assertSoftly(result) {
            text shouldBe "Contact: user@example.com"
            detections shouldBe expected
        }
    }

    @Test
    fun `should return empty detections when no personal data found`() {
        val html = """
            <html>
                <body>
                    <p>Hello world</p>
                </body>
            </html>
        """

        every {
            personalDataDetector.detect("Hello world")
        } returns emptyList()

        val result = pageService.extractContent(html)

        assertSoftly(result) {
            text shouldBe "Hello world"
            detections.shouldBeEmpty()
        }
    }

    @Test
    fun `should extract text from nested html elements`() {
        val html = """
            <html>
                <body>
                    <div>
                        <p>user@example.com</p>
                        <span>Additional information</span>
                    </div>
                </body>
            </html>
        """

        val extractedText = "user@example.com Additional information"

        every {
            personalDataDetector.detect(extractedText)
        } returns emptyList()

        val result = pageService.extractContent(html)

        assertSoftly(result) {
            text shouldBe extractedText
            detections.shouldBeEmpty()
        }
    }

    @Test
    fun `should ignore html tags when extracting text`() {
        val html = """
            <html>
                <body>
                    <p>Contact</p>
                    <strong>user@example.com</strong>
                </body>
            </html>
        """

        val extractedText = "Contact user@example.com"

        every {
            personalDataDetector.detect(extractedText)
        } returns emptyList()

        val result = pageService.extractContent(html)

        assertSoftly(result) {
            text shouldBe extractedText
            detections.shouldBeEmpty()
        }
    }

    @Test
    fun `should return empty content for empty html`() {
        every {
            personalDataDetector.detect("")
        } returns emptyList()

        val result = pageService.extractContent("")

        assertSoftly(result) {
            text shouldBe ""
            detections.shouldBeEmpty()
        }
    }
}
