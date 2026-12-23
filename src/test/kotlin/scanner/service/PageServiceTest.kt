package scanner.service

import io.mockk.every
import io.mockk.mockk
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import scanner.detection.PersonalDataDetector
import scanner.detection.model.DetectionResult
import scanner.detection.model.PersonalDataType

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

        val result = pageService.getPersonalData(html)

        result shouldBe expected
    }

    @Test
    fun `should return empty list when no personal data found`() {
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

        val result = pageService.getPersonalData(html)

        result shouldBe emptyList()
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

        every {
            personalDataDetector.detect("user@example.com Additional information")
        } returns emptyList()

        val result = pageService.getPersonalData(html)

        result shouldHaveSize 0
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

        every {
            personalDataDetector.detect("Contact user@example.com")
        } returns emptyList()

        pageService.getPersonalData(html) shouldBe emptyList()
    }

    @Test
    fun `should return empty list for empty html`() {
        every {
            personalDataDetector.detect("")
        } returns emptyList()

        pageService.getPersonalData("") shouldBe emptyList()
    }
}