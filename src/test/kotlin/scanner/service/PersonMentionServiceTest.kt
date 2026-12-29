package scanner.service

import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import scanner.ml.initials.InitialsMention
import scanner.ml.model.NerEntity
import scanner.ml.model.NerEntityType

class PersonMentionServiceTest {

    private val service = PersonMentionService()
    private val sourceUrl = "https://example.com"

    @Test
    fun `should combine full name entities into one mention`() {
        val text = "Иванов Иван Иванович"

        val result = service.get(
            text = text,
            nerEntities = listOf(
                entity(text, NerEntityType.LAST_NAME, "Иванов"),
                entity(text, NerEntityType.FIRST_NAME, "Иван", startIndex = 7),
                entity(text, NerEntityType.MIDDLE_NAME, "Иванович"),
            ),
            initialsMentions = emptyList(),
            sourceUrl = sourceUrl,
        )

        assertSoftly(result) {
            shouldHaveSize(1)
            first().lastName shouldBe "Иванов"
            first().firstName shouldBe "Иван"
            first().middleName shouldBe "Иванович"
            first().startIndex shouldBe 0
            first().endIndex shouldBe text.length
        }
    }

    @Test
    fun `should combine partial name entities into one mention`() {
        val text = "Иванов Иван"

        val result = service.get(
            text = text,
            nerEntities = listOf(
                entity(text, NerEntityType.LAST_NAME, "Иванов"),
                entity(text, NerEntityType.FIRST_NAME, "Иван", startIndex = 7),
            ),
            initialsMentions = emptyList(),
            sourceUrl = sourceUrl,
        )

        assertSoftly(result) {
            shouldHaveSize(1)
            first().lastName shouldBe "Иванов"
            first().firstName shouldBe "Иван"
            first().middleName.shouldBeNull()
        }
    }

    @Test
    fun `should separate different person mentions`() {
        val text = "Иванов Иван, Петров Петр"

        val result = service.get(
            text = text,
            nerEntities = listOf(
                entity(text, NerEntityType.LAST_NAME, "Иванов"),
                entity(text, NerEntityType.FIRST_NAME, "Иван", startIndex = 7),
                entity(text, NerEntityType.LAST_NAME, "Петров"),
                entity(text, NerEntityType.FIRST_NAME, "Петр", startIndex = 20),
            ),
            initialsMentions = emptyList(),
            sourceUrl = sourceUrl,
        )

        assertSoftly(result) {
            shouldHaveSize(2)

            this[0].lastName shouldBe "Иванов"
            this[0].firstName shouldBe "Иван"

            this[1].lastName shouldBe "Петров"
            this[1].firstName shouldBe "Петр"
        }
    }

    @Test
    fun `should prefer initials mention over overlapping ner entity`() {
        val text = "Иванов И. И."

        val initials = InitialsMention(
            text = text,
            surname = "Иванов",
            initials = listOf("И", "И"),
            startIndex = 0,
            endIndex = text.length,
        )

        val result = service.get(
            text = text,
            nerEntities = listOf(
                entity(text, NerEntityType.LAST_NAME, "Иванов"),
            ),
            initialsMentions = listOf(initials),
            sourceUrl = sourceUrl,
        )

        assertSoftly(result) {
            shouldHaveSize(1)
            first().lastName shouldBe "Иванов"
            first().firstName shouldBe "И."
            first().middleName shouldBe "И."
            first().startIndex shouldBe 0
            first().endIndex shouldBe text.length
        }
    }

    @Test
    fun `should preserve source url`() {
        val text = "Иванов"

        val result = service.get(
            text = text,
            nerEntities = listOf(
                entity(text, NerEntityType.LAST_NAME, "Иванов"),
            ),
            initialsMentions = emptyList(),
            sourceUrl = sourceUrl,
        )

        assertSoftly(result) {
            shouldHaveSize(1)
            first().sourceUrl shouldBe sourceUrl
        }
    }

    @Test
    fun `should return empty list when there are no entities`() {
        val result = service.get(
            text = "",
            nerEntities = emptyList(),
            initialsMentions = emptyList(),
            sourceUrl = sourceUrl,
        )

        result shouldBe emptyList()
    }

    @Test
    fun `should create mention from single ner entity`() {
        val text = "Иванов"

        val result = service.get(
            text = text,
            nerEntities = listOf(
                entity(text, NerEntityType.LAST_NAME, "Иванов"),
            ),
            initialsMentions = emptyList(),
            sourceUrl = sourceUrl,
        )

        assertSoftly(result) {
            shouldHaveSize(1)
            first().lastName shouldBe "Иванов"
            first().firstName.shouldBeNull()
            first().middleName.shouldBeNull()
            first().startIndex shouldBe 0
            first().endIndex shouldBe 6
        }
    }

    @Test
    fun `should combine name entities separated by multiple spaces`() {
        val text = "Иванов   Иван"

        val result = service.get(
            text = text,
            nerEntities = listOf(
                entity(text, NerEntityType.LAST_NAME, "Иванов"),
                entity(text, NerEntityType.FIRST_NAME, "Иван", startIndex = 9),
            ),
            initialsMentions = emptyList(),
            sourceUrl = sourceUrl,
        )

        assertSoftly(result) {
            shouldHaveSize(1)
            first().lastName shouldBe "Иванов"
            first().firstName shouldBe "Иван"
            first().startIndex shouldBe 0
            first().endIndex shouldBe 13
        }
    }

    @Test
    fun `should combine name entities separated by newline`() {
        val text = "Иванов\nИван"

        val result = service.get(
            text = text,
            nerEntities = listOf(
                entity(text, NerEntityType.LAST_NAME, "Иванов"),
                entity(text, NerEntityType.FIRST_NAME, "Иван", startIndex = 7),
            ),
            initialsMentions = emptyList(),
            sourceUrl = sourceUrl,
        )

        assertSoftly(result) {
            shouldHaveSize(1)
            first().lastName shouldBe "Иванов"
            first().firstName shouldBe "Иван"
            first().startIndex shouldBe 0
            first().endIndex shouldBe 11
        }
    }

    @Test
    fun `should separate mentions divided by punctuation`() {
        val text = "Иванов Иван, Петров Петр"

        val result = service.get(
            text = text,
            nerEntities = listOf(
                entity(text, NerEntityType.LAST_NAME, "Иванов"),
                entity(text, NerEntityType.FIRST_NAME, "Иван", startIndex = 7),
                entity(text, NerEntityType.LAST_NAME, "Петров"),
                entity(text, NerEntityType.FIRST_NAME, "Петр", startIndex = 20),
            ),
            initialsMentions = emptyList(),
            sourceUrl = sourceUrl,
        )

        assertSoftly(result) {
            shouldHaveSize(2)
            this[0].lastName shouldBe "Иванов"
            this[0].firstName shouldBe "Иван"
            this[1].lastName shouldBe "Петров"
            this[1].firstName shouldBe "Петр"
        }
    }

    @Test
    fun `should preserve both full name and initials mention`() {
        val text = "Иванов Иван работает с Петровым П. П."

        val initialsStart = text.indexOf("Петровым")
        val initialsText = "Петровым П. П."

        val result = service.get(
            text = text,
            nerEntities = listOf(
                entity(text, NerEntityType.LAST_NAME, "Иванов"),
                entity(text, NerEntityType.FIRST_NAME, "Иван", startIndex = 7),
                entity(
                    text,
                    NerEntityType.LAST_NAME,
                    "Петровым",
                    startIndex = initialsStart,
                ),
            ),
            initialsMentions = listOf(
                InitialsMention(
                    text = initialsText,
                    surname = "Петровым",
                    initials = listOf("П", "П"),
                    startIndex = initialsStart,
                    endIndex = initialsStart + initialsText.length,
                ),
            ),
            sourceUrl = sourceUrl,
        )

        assertSoftly(result) {
            shouldHaveSize(2)

            this[0].lastName shouldBe "Иванов"
            this[0].firstName shouldBe "Иван"

            this[1].lastName shouldBe "Петровым"
            this[1].firstName shouldBe "П."
            this[1].middleName shouldBe "П."
        }
    }

    private fun entity(
        text: String,
        type: NerEntityType,
        value: String,
        startIndex: Int = text.indexOf(value),
    ) = NerEntity(
        text = value,
        type = type,
        startIndex = startIndex,
        endIndex = startIndex + value.length,
        logit = 0.9f,
    )
}
