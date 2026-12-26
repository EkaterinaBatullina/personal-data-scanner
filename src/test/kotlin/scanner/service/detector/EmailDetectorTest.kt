package scanner.service.detector

import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import scanner.service.detector.model.PersonalDataType
import scanner.service.detector.EmailDetector

class EmailDetectorTest {
    private val detector = EmailDetector()

    @Test
    fun `detect should detect email and return correct match positions`() {
        val text = "Contact us at support@example.com"

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 1
            result[0].value shouldBe "support@example.com"
            result[0].type shouldBe PersonalDataType.EMAIL

            val detection = result.single()
            detection.startIndex shouldBe 14
            detection.endIndex shouldBe 33
            text.substring(detection.startIndex, detection.endIndex) shouldBe detection.value
        }
    }

    @Test
    fun `detect should detect multiple emails`() {
        val text = "first@example.com and second@example.org"

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 2
            result[0].value shouldBe "first@example.com"
            result[1].value shouldBe "second@example.org"
            result.all { it.type == PersonalDataType.EMAIL } shouldBe true
        }
    }

    @Test
    fun `detect should return empty list when no emails found`() {
        val text = "There are no email addresses here"

        val result = detector.detect(text)

        assertSoftly {
            result shouldBe emptyList()
        }
    }

    @Test
    fun `detect should detect email regardless of letter case`() {
        val text = "SUPPORT@EXAMPLE.COM"

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 1
            result[0].value shouldBe "SUPPORT@EXAMPLE.COM"
        }
    }

    @Test
    fun `detect should detect email at the beginning of text`() {
        val text = "support@example.com is our email"

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 1
            result[0].value shouldBe "support@example.com"
            result[0].startIndex shouldBe 0
        }
    }

    @Test
    fun `detect should detect email at the end of text`() {
        val text = "Contact us: support@example.com"

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 1
            result[0].value shouldBe "support@example.com"
            result[0].endIndex shouldBe text.length
        }
    }

    @Test
    fun `detect should detect email with plus sign`() {
        val text = "user+tag@example.com"

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 1
            result[0].value shouldBe "user+tag@example.com"
        }
    }

    @Test
    fun `detect should detect email with dots and hyphens`() {
        val text = "first.last@mail-server.example.com"

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 1
            result[0].value shouldBe "first.last@mail-server.example.com"
        }
    }

    @Test
    fun `detect should detect email followed by punctuation`() {
        val text = "(support@example.com),"

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 1
            result[0].value shouldBe "support@example.com"
            text.substring(result[0].startIndex, result[0].endIndex) shouldBe result[0].value
        }
    }

    @Test
    fun `detect should not detect incomplete email addresses`() {
        val text = "user@ @example.com user@.com"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should not detect email with invalid dots in local part`() {
        val text = ".user@example.com user.@example.com user..name@example.com"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should not detect email with invalid hyphens in domain`() {
        val text = "user@-example.com user@example-.com"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should not detect email with consecutive dots in domain`() {
        val text = "user@example..com user@.example.com"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should not include trailing punctuation in email`() {
        val text = "user@example.com."

        val result = detector.detect(text)

        result shouldHaveSize 1
        result.single().value shouldBe "user@example.com"
    }

    @Test
    fun `detect should detect email with underscore`() {
        val text = "first_last@example.com"

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 1
            result.single().value shouldBe "first_last@example.com"
        }
    }

    @Test
    fun `detect should detect email with multiple subdomains`() {
        val text = "user@mail.department.example.com"

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 1
            result.single().value shouldBe "user@mail.department.example.com"
        }
    }

    @Test
    fun `detect should detect email with exclamation mark`() {
        val text = "us!er@example.com"

        val result = detector.detect(text)

        result shouldHaveSize 1
        result.single().value shouldBe "us!er@example.com"
    }

    @Test
    fun `detect should not detect email with missing top-level domain`() {
        val text = "user@example"

        val result = detector.detect(text)

        result shouldBe emptyList()
    }
}
