package scanner.ml.decoder

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import scanner.ml.model.NerEntityType
import scanner.ml.model.NerLabel
import scanner.ml.model.NerTokenPrediction

class BioulLabelDecoderTest {

    private val decoder = BioulLabelDecoder()

    @Test
    fun `should return empty list for empty predictions`() {
        val text = "Иванов"

        val result = decoder.decode(text, emptyList())

        assertTrue(result.isEmpty())
    }

    @Test
    fun `should decode single U token`() {
        val text = "Иванов"

        val predictions = listOf(
            token("Иванов", 0, 6, "U-LAST_NAME")
        )

        val result = decoder.decode(text, predictions)

        assertEquals(1, result.size)
        assertEquals("Иванов", result[0].text)
        assertEquals(NerEntityType.LAST_NAME, result[0].type)
        assertEquals(0, result[0].startIndex)
        assertEquals(6, result[0].endIndex)
    }

    @Test
    fun `should decode B I L sequence and preserve spaces`() {
        val text = "Иван Иванович Сергеевич"

        val predictions = listOf(
            token("Иван", 0, 4, "B-FIRST_NAME"),
            token("Иванович", 5, 13, "I-FIRST_NAME"),
            token("Сергеевич", 14, 23, "L-FIRST_NAME")
        )

        val result = decoder.decode(text, predictions)

        assertEquals(1, result.size)
        assertEquals("Иван Иванович Сергеевич", result[0].text)
        assertEquals(NerEntityType.FIRST_NAME, result[0].type)
        assertEquals(0, result[0].startIndex)
        assertEquals(23, result[0].endIndex)
    }

    @Test
    fun `should separate entities with different types`() {
        val text = "Иванов Иван Иванович"

        val predictions = listOf(
            token("Иванов", 0, 6, "U-LAST_NAME"),
            token("Иван", 7, 11, "U-FIRST_NAME"),
            token("Иванович", 12, 20, "U-MIDDLE_NAME")
        )

        val result = decoder.decode(text, predictions)

        assertEquals(3, result.size)
        assertEquals(
            listOf(
                NerEntityType.LAST_NAME,
                NerEntityType.FIRST_NAME,
                NerEntityType.MIDDLE_NAME
            ),
            result.map { it.type }
        )

        assertEquals(
            listOf("Иванов", "Иван", "Иванович"),
            result.map { it.text }
        )
    }

    @Test
    fun `should merge adjacent U subtokens of the same type`() {
        val text = "Петрова"

        val predictions = listOf(
            token("Петров", 0, 6, "U-LAST_NAME"),
            token("а", 6, 7, "U-LAST_NAME")
        )

        val result = decoder.decode(text, predictions)

        assertEquals(1, result.size)
        assertEquals("Петрова", result[0].text)
        assertEquals(NerEntityType.LAST_NAME, result[0].type)
        assertEquals(0, result[0].startIndex)
        assertEquals(7, result[0].endIndex)
    }

    @Test
    fun `should merge multiple adjacent U subtokens`() {
        val text = "Сергеевна"

        val predictions = listOf(
            token("Се", 0, 2, "U-MIDDLE_NAME"),
            token("рг", 2, 4, "U-MIDDLE_NAME"),
            token("еев", 4, 7, "U-MIDDLE_NAME"),
            token("на", 7, 9, "U-MIDDLE_NAME")
        )

        val result = decoder.decode(text, predictions)

        assertEquals(1, result.size)
        assertEquals("Сергеевна", result[0].text)
        assertEquals(NerEntityType.MIDDLE_NAME, result[0].type)
        assertEquals(0, result[0].startIndex)
        assertEquals(9, result[0].endIndex)
    }

    @Test
    fun `should merge city subtokens`() {
        val text = "Иваново"

        val predictions = listOf(
            token("Иванов", 0, 6, "U-CITY"),
            token("о", 6, 7, "U-CITY")
        )

        val result = decoder.decode(text, predictions)

        assertEquals(1, result.size)
        assertEquals("Иваново", result[0].text)
        assertEquals(NerEntityType.CITY, result[0].type)
    }

    @Test
    fun `should not merge same type entities separated by whitespace`() {
        val text = "Иванов Петров"

        val predictions = listOf(
            token("Иванов", 0, 6, "U-LAST_NAME"),
            token("Петров", 7, 13, "U-LAST_NAME")
        )

        val result = decoder.decode(text, predictions)

        assertEquals(2, result.size)
        assertEquals("Иванов", result[0].text)
        assertEquals("Петров", result[1].text)
    }

    @Test
    fun `should flush current entity on O label`() {
        val text = "Иванов работает Петров"

        val predictions = listOf(
            token("Иванов", 0, 6, "B-LAST_NAME"),
            token("работает", 7, 15, "O"),
            token("Петров", 16, 22, "U-LAST_NAME")
        )

        val result = decoder.decode(text, predictions)

        assertEquals(2, result.size)
        assertEquals("Иванов", result[0].text)
        assertEquals("Петров", result[1].text)
    }

    @Test
    fun `should start new entity when I has different type`() {
        val text = "Иванов Иван"

        val predictions = listOf(
            token("Иванов", 0, 6, "B-LAST_NAME"),
            token("Иван", 7, 11, "I-FIRST_NAME")
        )

        val result = decoder.decode(text, predictions)

        assertEquals(2, result.size)
        assertEquals(NerEntityType.LAST_NAME, result[0].type)
        assertEquals(NerEntityType.FIRST_NAME, result[1].type)
    }

    @Test
    fun `should decode L without preceding B as standalone entity`() {
        val text = "Иванович"

        val predictions = listOf(
            token("Иванович", 0, 8, "L-MIDDLE_NAME")
        )

        val result = decoder.decode(text, predictions)

        assertEquals(1, result.size)
        assertEquals("Иванович", result[0].text)
        assertEquals(NerEntityType.MIDDLE_NAME, result[0].type)
    }

    @Test
    fun `should preserve original offsets for decoded entity`() {
        val text = "Фамилия: Петрова"

        val predictions = listOf(
            token("Петров", 9, 15, "U-LAST_NAME"),
            token("а", 15, 16, "U-LAST_NAME")
        )

        val result = decoder.decode(text, predictions)

        assertEquals(1, result.size)
        assertEquals("Петрова", result[0].text)
        assertEquals(9, result[0].startIndex)
        assertEquals(16, result[0].endIndex)
    }

    private fun token(
        text: String,
        start: Int,
        end: Int,
        label: String,
        logit: Float = 5.0f
    ) = NerTokenPrediction(
        text = text,
        startIndex = start,
        endIndex = end,
        label = NerLabel.fromString(label),
        logit = logit
    )
}
