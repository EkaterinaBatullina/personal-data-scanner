package scanner.service.detector

import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import scanner.service.detector.model.PersonalDataType
import scanner.service.detector.PassportDetector

class PassportDetectorTest {

    private val detector = PassportDetector()

    @Test
    fun `detect should detect passport with space separator`() {
        val text = "Passport: 1234 567890"

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 1
            result.single().value shouldBe "1234 567890"
            result.single().type shouldBe PersonalDataType.PASSPORT
        }
    }

    @Test
    fun `detect should detect passport with hyphen separator`() {
        val text = "Passport: 1234-567890"

        val result = detector.detect(text)

        result shouldHaveSize 1
        result.single().value shouldBe "1234-567890"
    }

    @Test
    fun `detect should detect passport without separator`() {
        val text = "Passport: 1234567890"

        val result = detector.detect(text)

        result shouldHaveSize 1
        result.single().value shouldBe "1234567890"
    }

    @Test
    fun `detect should return correct match positions`() {
        val text = "Document: 1234 567890"

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 1

            val detection = result.single()

            detection.value shouldBe "1234 567890"
            text.substring(detection.startIndex, detection.endIndex) shouldBe detection.value
        }
    }

    @Test
    fun `detect should not detect incomplete passport number`() {
        val text = "Passport: 1234 56789"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should not detect passport number with extra digits`() {
        val text = "Passport: 1234 5678901"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should detect multiple passports`() {
        val text = "First: 1234 567890, second: 4321-098765"

        val result = detector.detect(text)

        result shouldHaveSize 2
        result.map { it.value } shouldBe listOf(
            "1234 567890",
            "4321-098765"
        )
    }

    @Test
    fun `detect should not detect passport inside alphanumeric sequence`() {
        val text = "ABC1234567890XYZ"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should not detect passport number with extra leading digits`() {
        val text = "Document: 12345 567890"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should not detect passport number followed by letters`() {
        val text = "Document: 1234 567890ABC"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should detect passport surrounded by punctuation`() {
        val text = "Passport number: (1234 567890)."

        val result = detector.detect(text)

        result shouldHaveSize 1
        result.single().value shouldBe "1234 567890"
    }

    @Test
    fun `detect should not detect passport with unsupported separator`() {
        val text = "Passport: 1234/567890"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }
}