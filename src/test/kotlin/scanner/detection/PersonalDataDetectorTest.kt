package scanner.detection

import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import scanner.detection.detector.EmailDetector
import scanner.detection.detector.PassportDetector
import scanner.detection.detector.PhoneDetector
import scanner.detection.detector.SnilsDetector
import scanner.detection.model.PersonalDataType

class PersonalDataDetectorTest {

    private val detector = PersonalDataDetector(
        detectors = listOf(
            EmailDetector(),
            PhoneDetector(),
            SnilsDetector(),
            PassportDetector()
        )
    )

    @Test
    fun `detect should find different personal data types`() {
        val text = """
            Email: user@example.com
            Phone: +7 999 123-45-67
            SNILS: 920-000-003 00
            Passport: 1234 567890
        """.trimIndent()

        val result = detector.detect(text)

        result shouldHaveSize 4
        result.map { it.type } shouldBe listOf(
            PersonalDataType.EMAIL,
            PersonalDataType.PHONE,
            PersonalDataType.SNILS,
            PersonalDataType.PASSPORT
        )
    }

    @Test
    fun `detect should sort results by start index`() {
        val text = "Passport: 1234 567890, email: user@example.com"

        val result = detector.detect(text)

        result shouldHaveSize 2
        result.map { it.startIndex } shouldBe
                result.map { it.startIndex }.sorted()
    }

    @Test
    fun `detect should return empty list when no personal data found`() {
        val text = "This page contains no personal data."

        val result = detector.detect(text)

        result shouldBe emptyList()
    }

    @Test
    fun `detect should return empty list when no detectors configured`() {
        val detector = PersonalDataDetector(emptyList())

        val result = detector.detect("user@example.com")

        result shouldBe emptyList()
    }
}
