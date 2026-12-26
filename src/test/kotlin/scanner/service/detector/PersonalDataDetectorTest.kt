package scanner.service.detector

import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import scanner.ml.initials.InitialsDetector
import scanner.ml.service.RussianNerInferenceService
import scanner.service.detector.model.PersonalDataType

class PersonalDataDetectorTest {

    private val nerService = mockk<RussianNerInferenceService>()
    private val initialsDetector = InitialsDetector()

    private val detector = PersonalDataDetector(
        detectors = listOf(
            EmailDetector(),
            PhoneDetector(),
            SnilsDetector(),
            PassportDetector(),
            PersonNameDetector(nerService, initialsDetector),
        )
    )

    @Test
    fun `detect should find different personal data types`() {
        val text = """
            Email: user@example.com
            Phone: +7 999 123-45-67
            SNILS: 920-000-003 00
            Passport: 1234 567890
            Employee: Иванов Иван Иванович
        """.trimIndent()

        every { nerService.detect(text) } returns emptyList()

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 4
            result.map { it.type } shouldBe listOf(
                PersonalDataType.EMAIL,
                PersonalDataType.PHONE,
                PersonalDataType.SNILS,
                PersonalDataType.PASSPORT,
            )
        }
    }

    @Test
    fun `detect should sort results by start index`() {
        val text = "Passport: 1234 567890, email: user@example.com"

        every { nerService.detect(text) } returns emptyList()

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 2
            result.map { it.startIndex } shouldBe
                    result.map { it.startIndex }.sorted()
        }
    }

    @Test
    fun `detect should return empty list when no personal data found`() {
        val text = "This page contains no personal data."

        every { nerService.detect(text) } returns emptyList()

        detector.detect(text).shouldBeEmpty()
    }

    @Test
    fun `detect should return empty list when no detectors configured`() {
        val detector = PersonalDataDetector(emptyList())

        detector.detect("user@example.com").shouldBeEmpty()
    }

    @Test
    fun `detect should include person names`() {
        val text = "Employee: Иванов Иван Иванович"

        every { nerService.detect(text) } returns listOf(
            scanner.ml.model.NerEntity(
                text = "Иванов",
                type = scanner.ml.model.NerEntityType.LAST_NAME,
                startIndex = text.indexOf("Иванов"),
                endIndex = text.indexOf("Иванов") + "Иванов".length,
                logit = 5.0f,
            ),
            scanner.ml.model.NerEntity(
                text = "Иван",
                type = scanner.ml.model.NerEntityType.FIRST_NAME,
                startIndex = text.indexOf("Иван", text.indexOf("Иванов") + 1),
                endIndex = text.indexOf("Иван", text.indexOf("Иванов") + 1) + "Иван".length,
                logit = 5.0f,
            ),
            scanner.ml.model.NerEntity(
                text = "Иванович",
                type = scanner.ml.model.NerEntityType.MIDDLE_NAME,
                startIndex = text.indexOf("Иванович"),
                endIndex = text.indexOf("Иванович") + "Иванович".length,
                logit = 5.0f,
            ),
        )

        val result = detector.detect(text)

        assertSoftly {
            result shouldHaveSize 3
            result.map { it.type }.toSet() shouldBe
                    setOf(PersonalDataType.PERSON_NAME)
            result.map { it.value } shouldBe
                    listOf("Иванов", "Иван", "Иванович")
        }
    }
}
