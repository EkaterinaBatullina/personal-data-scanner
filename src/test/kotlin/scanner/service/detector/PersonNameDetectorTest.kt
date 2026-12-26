package scanner.service.detector

import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import scanner.ml.initials.InitialsDetector
import scanner.ml.model.NerEntity
import scanner.ml.model.NerEntityType
import scanner.ml.service.RussianNerInferenceService
import scanner.service.detector.model.PersonalDataType

class PersonNameDetectorTest {

    private val nerService = mockk<RussianNerInferenceService>()
    private val initialsDetector = InitialsDetector()

    private lateinit var detector: PersonNameDetector

    @BeforeEach
    fun setUp() {
        detector = PersonNameDetector(
            nerService = nerService,
            initialsDetector = initialsDetector,
        )
    }

    @Test
    fun `should detect person name using NER`() {
        val text = "Иванов Иван Иванович работает в компании"

        every { nerService.detect(text) } returns listOf(
            entity(text, "Иванов", NerEntityType.LAST_NAME),
            entity(text, "Иван", NerEntityType.FIRST_NAME),
            entity(text, "Иванович", NerEntityType.MIDDLE_NAME),
        )

        val results = detector.detect(text)

        assertSoftly {
            results shouldHaveSize 3
            results.map { it.value } shouldBe listOf(
                "Иванов",
                "Иван",
                "Иванович",
            )
            results.forEach {
                it.type shouldBe PersonalDataType.PERSON_NAME
            }
        }
    }

    @Test
    fun `should detect initials without NER duplicates`() {
        val text = "Иванов И. И."

        every { nerService.detect(text) } returns listOf(
            entity(text, "Иванов", NerEntityType.LAST_NAME),
        )

        val results = detector.detect(text)

        assertSoftly {
            results shouldHaveSize 1
            results.first().value shouldBe "Иванов И. И."
            results.first().type shouldBe PersonalDataType.PERSON_NAME
        }
    }

    @Test
    fun `should detect initials before surname`() {
        val text = "И. И. Иванов"

        every { nerService.detect(text) } returns listOf(
            entity(text, "Иванов", NerEntityType.LAST_NAME),
        )

        val results = detector.detect(text)

        assertSoftly {
            results shouldHaveSize 1
            results.first().value shouldBe "И. И. Иванов"
        }
    }

    @Test
    fun `should ignore location entities`() {
        val text = "Иванов живет в Казани"

        every { nerService.detect(text) } returns listOf(
            entity(text, "Иванов", NerEntityType.LAST_NAME),
            entity(text, "Казани", NerEntityType.CITY),
        )

        val results = detector.detect(text)

        assertSoftly {
            results shouldHaveSize 1
            results.first().value shouldBe "Иванов"
        }
    }

    @Test
    fun `should return empty list when no names detected`() {
        val text = "Компания работает в Казани"

        every { nerService.detect(text) } returns listOf(
            entity(text, "Казани", NerEntityType.CITY),
        )

        detector.detect(text).shouldBeEmpty()
    }

    @Test
    fun `should preserve source offsets`() {
        val text = "Сотрудник Иванов работает"

        every { nerService.detect(text) } returns listOf(
            entity(text, "Иванов", NerEntityType.LAST_NAME),
        )

        val result = detector.detect(text).single()

        assertSoftly {
            result.startIndex shouldBe text.indexOf("Иванов")
            result.endIndex shouldBe text.indexOf("Иванов") + "Иванов".length
            text.substring(result.startIndex, result.endIndex) shouldBe result.value
        }
    }

    private fun entity(
        source: String,
        value: String,
        type: NerEntityType,
    ): NerEntity {
        val start = source.indexOf(value)

        require(start >= 0) {
            "Entity '$value' not found in source text"
        }

        return NerEntity(
            text = value,
            type = type,
            startIndex = start,
            endIndex = start + value.length,
            logit = 5.0f,
        )
    }
}
