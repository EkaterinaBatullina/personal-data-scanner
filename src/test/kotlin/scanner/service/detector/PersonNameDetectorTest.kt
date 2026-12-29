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
import scanner.ml.service.NerInferenceService
import scanner.service.PersonMentionService

class PersonNameDetectorTest {

    private val nerService = mockk<NerInferenceService>()
    private val initialsDetector = InitialsDetector()
    private val personMentionService = PersonMentionService()

    private lateinit var detector: PersonNameDetector

    private val sourceUrl = "https://example.com"

    @BeforeEach
    fun setUp() {
        detector = PersonNameDetector(
            nerService = nerService,
            initialsDetector = initialsDetector,
            personMentionService = personMentionService,
        )
    }

    @Test
    fun `should detect full person name using NER`() {
        val text = "Иванов Иван Иванович работает в компании"

        every { nerService.detect(text) } returns listOf(
            entity(text, "Иванов", NerEntityType.LAST_NAME),
            entity(text, "Иван", NerEntityType.FIRST_NAME),
            entity(text, "Иванович", NerEntityType.MIDDLE_NAME),
        )

        val results = detector.detect(text, sourceUrl)

        assertSoftly(results) {
            shouldHaveSize(1)

            first().lastName shouldBe "Иванов"
            first().firstName shouldBe "Иван"
            first().middleName shouldBe "Иванович"
            first().sourceUrl shouldBe sourceUrl
            text.substring(first().startIndex, first().endIndex) shouldBe "Иванов Иван Иванович"
        }
    }

    @Test
    fun `should detect initials without NER duplicates`() {
        val text = "Иванов И. И."

        every { nerService.detect(text) } returns listOf(
            entity(text, "Иванов", NerEntityType.LAST_NAME),
        )

        val results = detector.detect(text, sourceUrl)

        assertSoftly(results) {
            shouldHaveSize(1)

            first().lastName shouldBe "Иванов"
            first().firstName shouldBe "И."
            first().middleName shouldBe "И."
            first().sourceUrl shouldBe sourceUrl
            text.substring(first().startIndex, first().endIndex) shouldBe text
        }
    }

    @Test
    fun `should detect initials before surname`() {
        val text = "И. И. Иванов"

        every { nerService.detect(text) } returns listOf(
            entity(text, "Иванов", NerEntityType.LAST_NAME),
        )

        val results = detector.detect(text, sourceUrl)

        assertSoftly(results) {
            shouldHaveSize(1)

            first().lastName shouldBe "Иванов"
            first().firstName shouldBe "И."
            first().middleName shouldBe "И."
            text.substring(first().startIndex, first().endIndex) shouldBe text
        }
    }

    @Test
    fun `should return empty list when no names detected`() {
        val text = "Компания работает в Казани"

        every { nerService.detect(text) } returns emptyList()

        detector.detect(text, sourceUrl).shouldBeEmpty()
    }

    @Test
    fun `should preserve source offsets`() {
        val text = "Сотрудник Иванов работает"

        every { nerService.detect(text) } returns listOf(
            entity(text, "Иванов", NerEntityType.LAST_NAME),
        )

        val result = detector.detect(text, sourceUrl).single()

        assertSoftly {
            result.startIndex shouldBe text.indexOf("Иванов")
            result.endIndex shouldBe text.indexOf("Иванов") + "Иванов".length
            text.substring(result.startIndex, result.endIndex) shouldBe "Иванов"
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
