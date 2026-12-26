package scanner.service.detector

import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import scanner.service.detector.model.PersonalDataType
import scanner.service.detector.SnilsDetector

class SnilsDetectorTest {

    private val detector = SnilsDetector()

    @Test
    fun `detect should detect formatted SNILS`() {
        val text = "СНИЛС: 112-233-445 95"

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 1
            result.single().value shouldBe "112-233-445 95"
            result.single().type shouldBe PersonalDataType.SNILS
        }
    }

    @Test
    fun `detect should detect SNILS without separators`() {
        val text = "СНИЛС: 11223344595"

        val result = detector.detect(text)

        result shouldHaveSize 1
        result.single().value shouldBe "11223344595"
    }

    @Test
    fun `detect should return correct match positions`() {
        val text = "Document number: 112-233-445 95"

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 1

            val detection = result.single()

            detection.value shouldBe "112-233-445 95"
            text.substring(detection.startIndex, detection.endIndex) shouldBe detection.value
        }
    }

    @Test
    fun `detect should not detect incomplete SNILS`() {
        val text = "112-233-445"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should not detect SNILS with extra digits`() {
        val text = "112233445951"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should not detect invalid control number`() {
        val text = "112-233-445 96"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should not detect SNILS with invalid control number without separators`() {
        val text = "11223344596"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should detect multiple SNILS`() {
        val text = "First: 112-233-445 95, second: 11223344595"

        val result = detector.detect(text)

        result shouldHaveSize 2
        result.map { it.value } shouldBe listOf(
            "112-233-445 95",
            "11223344595"
        )
    }

    @Test
    fun `detect should detect SNILS at the beginning of text`() {
        val text = "112-233-445 95 belongs to the document"

        val result = detector.detect(text)

        result shouldHaveSize 1
        result.single().value shouldBe "112-233-445 95"
    }

    @Test
    fun `detect should detect SNILS at the end of text`() {
        val text = "Document number: 112-233-445 95"

        val result = detector.detect(text)

        result shouldHaveSize 1
        result.single().value shouldBe "112-233-445 95"
    }

    @Test
    fun `detect should not detect SNILS inside alphanumeric sequence`() {
        val text = "ABC11223344595XYZ"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should detect SNILS with zero control number`() {
        val text = "920-000-003 00"

        val result = detector.detect(text)

        result shouldHaveSize 1
        result.single().value shouldBe "920-000-003 00"
    }
}
