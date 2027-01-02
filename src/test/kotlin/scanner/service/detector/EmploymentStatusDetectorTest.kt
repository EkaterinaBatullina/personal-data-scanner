package scanner.service.detector

import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import scanner.service.detector.model.DetectionResult
import scanner.service.detector.model.PersonalDataType

class EmploymentStatusDetectorTest {

    private val detector = EmploymentStatusDetector()

    @Test
    fun `should detect dismissal`() {
        val text = "Сотрудник был уволен в 2025 году."

        val results = detector.detect(text)

        assertSoftly(results) {
            shouldHaveSize(1)
            first().type shouldBe PersonalDataType.EMPLOYMENT_STATUS
            first().value shouldBe "уволен"
        }
    }

    @Test
    fun `should detect different dismissal forms`() {
        val text = "Сотрудница уволена. Сотрудники уволены. Началось увольнение."

        val results = detector.detect(text)

        assertSoftly(results) {
            shouldHaveSize(3)
            map { it.value } shouldBe listOf(
                "уволена",
                "уволены",
                "увольнение",
            )
        }
    }

    @Test
    fun `should detect suspension`() {
        val text = "Работник временно отстранён от должности."

        val results = detector.detect(text)

        assertSoftly(results) {
            shouldHaveSize(1)
            first().value shouldBe "временно отстранён от должности"
        }
    }

    @Test
    fun `should detect suspension without additional context`() {
        val text = "Сотрудник отстранен."

        val results = detector.detect(text)

        assertSoftly(results) {
            shouldHaveSize(1)
            first().value shouldBe "отстранен"
        }
    }

    @Test
    fun `should detect former employee`() {
        val text = "Бывший сотрудник организации."

        val results = detector.detect(text)

        assertSoftly(results) {
            shouldHaveSize(1)
            first().value shouldBe "Бывший сотрудник"
        }
    }

    @Test
    fun `should detect termination of employment`() {
        val text = "Сотрудник прекратил свою работу."

        val results = detector.detect(text)

        assertSoftly(results) {
            shouldHaveSize(1)
            first().value shouldBe "прекратил свою работу"
        }
    }

    @Test
    fun `should detect release from position`() {
        val text = "Сотрудник освобождён от занимаемой должности."

        val results = detector.detect(text)

        assertSoftly(results) {
            shouldHaveSize(1)
            first().value shouldBe "освобождён от занимаемой должности"
        }
    }

    @Test
    fun `should detect multiple employment status indicators`() {
        val text = """
            Бывший сотрудник организации.
            Работник был отстранён от работы.
            Сотрудник уволен.
        """.trimIndent()

        val results = detector.detect(text)

        assertSoftly(results) {
            shouldHaveSize(3)
            map { it.value } shouldBe listOf(
                "Бывший сотрудник",
                "отстранён от работы",
                "уволен",
            )
        }
    }

    @Test
    fun `should detect indicators regardless of case`() {
        val text = "Сотрудник УВОЛЕН."

        val results = detector.detect(text)

        assertSoftly(results) {
            shouldHaveSize(1)
            first().value shouldBe "УВОЛЕН"
        }
    }

    @Test
    fun `should preserve correct detection positions`() {
        val text = "Иванов Иван Иванович был уволен."

        val result = detector.detect(text).single()

        assertSoftly(result) {
            value shouldBe "уволен"
            text.substring(startIndex, endIndex) shouldBe value
            type shouldBe PersonalDataType.EMPLOYMENT_STATUS
        }
    }

    @Test
    fun `should return results sorted by start index`() {
        val text = "Сотрудник уволен. Бывший работник."

        val results = detector.detect(text)

        results.map { it.startIndex } shouldBe
                results.map { it.startIndex }.sorted()
    }

    @Test
    fun `should return empty list when no indicators found`() {
        val text = "Иванов Иван Иванович — руководитель отдела."

        detector.detect(text) shouldBe emptyList()
    }

    @Test
    fun `should detect former female employee`() {
        val result = detector.detect("Иванова Анна — бывшая сотрудница компании.")

        result shouldContainExactly listOf(
            DetectionResult(
                type = PersonalDataType.EMPLOYMENT_STATUS,
                value = "бывшая сотрудница",
                startIndex = 15,
                endIndex = 32,
            ),
        )
    }

    @Test
    fun `should detect suspension from duties`() {
        val result = detector.detect("Иванов Иван временно отстранён от работы.")

        result shouldContainExactly listOf(
            DetectionResult(
                type = PersonalDataType.EMPLOYMENT_STATUS,
                value = "временно отстранён от работы",
                startIndex = 12,
                endIndex = 40,
            ),
        )
    }

    @Test
    fun `should detect dismissal in different grammatical forms`() {
        val text = "Сотрудника уволили, Иванова уволена, Петров уволен."

        val result = detector.detect(text)

        result.map { it.value } shouldContainExactly listOf(
            "уволили",
            "уволена",
            "уволен",
        )
    }

    @Test
    fun `should detect termination of work in different grammatical forms`() {
        val text = "Иванов прекратил работу, Петрова прекратила свою работу."

        val result = detector.detect(text)

        result.map { it.value } shouldContainExactly listOf(
            "прекратил работу",
            "прекратила свою работу",
        )
    }

    @Test
    fun `should not detect employment status inside another word`() {
        val text = "Слово неуволен не должно считаться совпадением."

        detector.detect(text) shouldBe emptyList()
    }

    @Test
    fun `should not detect partial word matches`() {
        val text = "Увольнениев организации не завершено."

        detector.detect(text) shouldBe emptyList()
    }
}
