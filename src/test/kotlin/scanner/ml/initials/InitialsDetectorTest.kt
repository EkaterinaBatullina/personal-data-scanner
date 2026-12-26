package scanner.ml.initials

import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class InitialsDetectorTest {

    private val detector = InitialsDetector()

    @Test
    fun `should detect initials before surname`() {
        val text = "И. И. Иванов"

        val result = detector.detect(text)

        assertSoftly(result) {
            shouldHaveSize(1)
            first().text shouldBe "И. И. Иванов"
            first().surname shouldBe "Иванов"
            first().initials shouldBe listOf("И", "И")
        }
    }

    @Test
    fun `should detect initials without spaces`() {
        val text = "И.И. Иванов"

        val result = detector.detect(text)

        assertSoftly(result) {
            shouldHaveSize(1)
            first().initials shouldBe listOf("И", "И")
        }
    }

    @Test
    fun `should detect surname before initials`() {
        val text = "Иванов И. И."

        val result = detector.detect(text)

        assertSoftly(result) {
            shouldHaveSize(1)
            first().surname shouldBe "Иванов"
            first().initials shouldBe listOf("И", "И")
        }
    }

    @Test
    fun `should detect surname before compact initials`() {
        val text = "Иванов И.И."

        val result = detector.detect(text)

        assertSoftly(result) {
            shouldHaveSize(1)
            first().text shouldBe "Иванов И.И."
        }
    }

    @Test
    fun `should detect one initial before surname`() {
        val text = "И. Иванов"

        val result = detector.detect(text)

        assertSoftly(result) {
            shouldHaveSize(1)
            first().initials shouldBe listOf("И")
        }
    }

    @Test
    fun `should detect one initial after surname`() {
        val text = "Иванов И."

        val result = detector.detect(text)

        assertSoftly(result) {
            shouldHaveSize(1)
            first().initials shouldBe listOf("И")
        }
    }

    @Test
    fun `should preserve source offsets`() {
        val text = "Контактное лицо: Иванов И. И."

        val result = detector.detect(text)
        val mention = result.single()

        assertSoftly(mention) {
            text shouldBe "Контактное лицо: Иванов И. И."
            this.text shouldBe "Иванов И. И."
            this.text shouldBe text.substring(startIndex, endIndex)
        }
    }

    @Test
    fun `should detect multiple mentions`() {
        val text = """
            Иванов И. И. — директор.
            Петрова А. С. — бухгалтер.
        """.trimIndent()

        val result = detector.detect(text)

        assertSoftly(result) {
            shouldHaveSize(2)
            this[0].surname shouldBe "Иванов"
            this[1].surname shouldBe "Петрова"
        }
    }

    @Test
    fun `should not detect initials without surname`() {
        val text = "Подпись: И. И."

        val result = detector.detect(text)

        result.shouldBeEmpty()
    }

    @Test
    fun `should not detect lowercase initials`() {
        val text = "иванов и. и."

        val result = detector.detect(text)

        result.shouldBeEmpty()
    }
}
