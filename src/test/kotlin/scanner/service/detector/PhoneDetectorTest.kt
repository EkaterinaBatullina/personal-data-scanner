package scanner.service.detector

import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import scanner.service.detector.model.PersonalDataType
import scanner.service.detector.PhoneDetector

class PhoneDetectorTest {
    private val detector = PhoneDetector()

    @Test
    fun `detect should detect phone with international prefix and spaces`() {
        val text = "Contact us: +7 999 123-45-67"

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 1
            result.single().value shouldBe "+7 999 123-45-67"
            result.single().type shouldBe PersonalDataType.PHONE
        }
    }

    @Test
    fun `detect should detect phone without separators`() {
        val text = "Contact us: +79991234567"

        val result = detector.detect(text)

        result shouldHaveSize 1
        result.single().value shouldBe "+79991234567"
    }

    @Test
    fun `detect should detect phone with parentheses`() {
        val text = "Contact us: +7 (999) 123-45-67"

        val result = detector.detect(text)

        result shouldHaveSize 1
        result.single().value shouldBe "+7 (999) 123-45-67"
    }

    @Test
    fun `detect should detect phone with national prefix`() {
        val text = "Contact us: 8 999 123-45-67"

        val result = detector.detect(text)

        result shouldHaveSize 1
        result.single().value shouldBe "8 999 123-45-67"
    }

    @Test
    fun `detect should detect phone with national prefix and parentheses`() {
        val text = "Contact us: 8 (999) 123-45-67"

        val result = detector.detect(text)

        result shouldHaveSize 1
        result.single().value shouldBe "8 (999) 123-45-67"
    }

    @Test
    fun `detect should detect local phone with spaces`() {
        val text = "Contact us: 999 123 45 67"

        val result = detector.detect(text)

        result shouldHaveSize 1
        result.single().value shouldBe "999 123 45 67"
    }

    @Test
    fun `detect should detect local phone with hyphens`() {
        val text = "Contact us: 999-123-45-67"

        val result = detector.detect(text)

        result shouldHaveSize 1
        result.single().value shouldBe "999-123-45-67"
    }

    @Test
    fun `detect should not detect phone with insufficient digits`() {
        val text = "Contact us: 999 123 45"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should not detect phone with extra digits`() {
        val text = "Contact us: 999 123 45 678"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should not detect phone with unsupported country code`() {
        val text = "Contact us: +1 999 123-45-67"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should not detect landline number`() {
        val text = "Contact us: +7 499 123-45-67"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should not detect phone with invalid mobile prefix`() {
        val text = "Contact us: 123 456 78 90"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should return correct match positions`() {
        val text = "Call us at +7 999 123-45-67 today"

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 1

            val detection = result.single()

            detection.value shouldBe "+7 999 123-45-67"
            text.substring(detection.startIndex, detection.endIndex) shouldBe detection.value
        }
    }
}