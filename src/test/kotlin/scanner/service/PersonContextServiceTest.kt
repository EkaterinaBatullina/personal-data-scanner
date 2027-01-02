package scanner.service

import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import scanner.model.ContextInformation
import scanner.model.ContextInformationType
import scanner.model.PersonMention
import scanner.service.detector.model.DetectionResult
import scanner.service.detector.model.PersonalDataType

class PersonContextServiceTest {

    private val personContextService = PersonContextService()

    private val sourceUrl = "https://example.com"

    private fun person(
        lastName: String,
        firstName: String,
        startIndex: Int,
        endIndex: Int,
        information: List<ContextInformation> = emptyList(),
    ) = PersonMention(
        lastName = lastName,
        firstName = firstName,
        middleName = null,
        startIndex = startIndex,
        endIndex = endIndex,
        sourceUrl = sourceUrl,
        information = information,
    )

    private fun detection(
        value: String,
        startIndex: Int,
        endIndex: Int,
        type: PersonalDataType = PersonalDataType.EMAIL,
    ) = DetectionResult(
        type = type,
        value = value,
        startIndex = startIndex,
        endIndex = endIndex,
    )

    private fun contextInformation(
        value: String,
        startIndex: Int,
        endIndex: Int,
        personalDataType: PersonalDataType = PersonalDataType.EMAIL,
    ) = ContextInformation(
        value = value,
        startIndex = startIndex,
        endIndex = endIndex,
        type = ContextInformationType.PERSONAL_DATA,
        personalDataType = personalDataType,
    )

    @Test
    fun `should associate detection with preceding person`() {
        val person = person(
            lastName = "Иванов",
            firstName = "Иван",
            startIndex = 0,
            endIndex = 11,
        )

        val detections = listOf(
            detection(
                value = "ivan@example.com",
                startIndex = 30,
                endIndex = 46,
            )
        )

        val result = personContextService.enrich(
            personMentions = listOf(person),
            detections = detections,
        )

        assertSoftly(result) {
            shouldHaveSize(1)

            first().information shouldBe listOf(
                contextInformation(
                    value = "ivan@example.com",
                    startIndex = 30,
                    endIndex = 46,
                )
            )
        }
    }

    @Test
    fun `should associate multiple detections with one person`() {
        val person = person(
            lastName = "Иванов",
            firstName = "Иван",
            startIndex = 0,
            endIndex = 11,
        )

        val detections = listOf(
            detection("ivan@example.com", 30, 46),
            detection("+79991234567", 60, 72, PersonalDataType.PHONE),
        )

        val result = personContextService.enrich(
            personMentions = listOf(person),
            detections = detections,
        )

        assertSoftly(result.first().information) {
            shouldHaveSize(2)

            this[0] shouldBe contextInformation(
                "ivan@example.com", 30, 46,
            )

            this[1] shouldBe contextInformation(
                "+79991234567", 60, 72, PersonalDataType.PHONE,
            )
        }
    }

    @Test
    fun `should associate detection with nearest preceding person`() {
        val firstPerson = person(
            lastName = "Иванов",
            firstName = "Иван",
            startIndex = 0,
            endIndex = 11,
        )

        val secondPerson = person(
            lastName = "Петров",
            firstName = "Пётр",
            startIndex = 40,
            endIndex = 51,
        )

        val detections = listOf(
            detection("ivan@example.com", 20, 36),
            detection("petr@example.com", 60, 76),
        )

        val result = personContextService.enrich(
            personMentions = listOf(firstPerson, secondPerson),
            detections = detections,
        )

        assertSoftly(result) {
            shouldHaveSize(2)

            this[0].information shouldBe listOf(
                contextInformation("ivan@example.com", 20, 36)
            )

            this[1].information shouldBe listOf(
                contextInformation("petr@example.com", 60, 76)
            )
        }
    }

    @Test
    fun `should not associate detection without preceding person`() {
        val person = person(
            lastName = "Иванов",
            firstName = "Иван",
            startIndex = 30,
            endIndex = 41,
        )

        val detections = listOf(
            detection("user@example.com", 0, 16),
        )

        val result = personContextService.enrich(
            personMentions = listOf(person),
            detections = detections,
        )

        assertSoftly(result) {
            shouldHaveSize(1)
            first().information shouldBe emptyList()
        }
    }

    @Test
    fun `should preserve person without associated detections`() {
        val firstPerson = person(
            lastName = "Иванов",
            firstName = "Иван",
            startIndex = 0,
            endIndex = 11,
        )

        val secondPerson = person(
            lastName = "Петров",
            firstName = "Пётр",
            startIndex = 40,
            endIndex = 51,
        )

        val result = personContextService.enrich(
            personMentions = listOf(firstPerson, secondPerson),
            detections = listOf(
                detection("ivan@example.com", 20, 36),
            ),
        )

        assertSoftly(result) {
            shouldHaveSize(2)

            this[0].information shouldHaveSize 1
            this[1].information shouldBe emptyList()
        }
    }

    @Test
    fun `should preserve existing person information`() {
        val existingInformation = ContextInformation(
            value = "Руководитель отдела",
            startIndex = 15,
            endIndex = 34,
            type = ContextInformationType.EMPLOYMENT_INFORMATION,
            personalDataType = null,
        )

        val person = person(
            lastName = "Иванов",
            firstName = "Иван",
            startIndex = 0,
            endIndex = 11,
            information = listOf(existingInformation),
        )

        val result = personContextService.enrich(
            personMentions = listOf(person),
            detections = listOf(
                detection("ivan@example.com", 40, 56),
            ),
        )

        assertSoftly(result.first().information) {
            shouldHaveSize(2)

            this[0] shouldBe existingInformation

            this[1] shouldBe contextInformation(
                "ivan@example.com", 40, 56,
            )
        }
    }

    @Test
    fun `should sort combined information by start index`() {
        val existingInformation = ContextInformation(
            value = "Руководитель отдела",
            startIndex = 40,
            endIndex = 59,
            type = ContextInformationType.EMPLOYMENT_INFORMATION,
            personalDataType = null,
        )

        val person = person(
            lastName = "Иванов",
            firstName = "Иван",
            startIndex = 0,
            endIndex = 11,
            information = listOf(existingInformation),
        )

        val result = personContextService.enrich(
            personMentions = listOf(person),
            detections = listOf(
                detection("ivan@example.com", 20, 36),
            ),
        )

        assertSoftly(result.first().information) {
            shouldHaveSize(2)

            this[0].value shouldBe "ivan@example.com"
            this[1].value shouldBe "Руководитель отдела"
        }
    }

    @Test
    fun `should return empty list when there are no persons`() {
        val result = personContextService.enrich(
            personMentions = emptyList(),
            detections = listOf(
                detection("ivan@example.com", 20, 36),
            ),
        )

        result shouldBe emptyList()
    }

    @Test
    fun `should return persons unchanged when there are no detections`() {
        val persons = listOf(
            person("Иванов", "Иван", 0, 11),
            person("Петров", "Пётр", 30, 41),
        )

        val result = personContextService.enrich(
            personMentions = persons,
            detections = emptyList(),
        )

        result shouldBe persons
    }


    @Test
    fun `should associate detection when it starts exactly at person end index`() {
        val person = person(
            lastName = "Иванов",
            firstName = "Иван",
            startIndex = 0,
            endIndex = 11,
        )

        val result = personContextService.enrich(
            personMentions = listOf(person),
            detections = listOf(
                detection("ivan@example.com", 11, 27),
            ),
        )

        result.first().information shouldBe listOf(
            contextInformation("ivan@example.com", 11, 27)
        )
    }

    @Test
    fun `should associate multiple detections with different persons`() {
        val persons = listOf(
            person("Иванов", "Иван", 0, 11),
            person("Петров", "Пётр", 50, 61),
        )

        val detections = listOf(
            detection("ivan@example.com", 20, 36),
            detection("+79991234567", 37, 49, PersonalDataType.PHONE),
            detection("petr@example.com", 70, 86),
        )

        val result = personContextService.enrich(
            personMentions = persons,
            detections = detections,
        )

        assertSoftly(result) {
            this[0].information shouldHaveSize 2
            this[1].information shouldHaveSize 1

            this[0].information.map { it.value } shouldBe listOf(
                "ivan@example.com",
                "+79991234567",
            )

            this[1].information.map { it.value } shouldBe listOf(
                "petr@example.com",
            )
        }
    }

    @Test
    fun `should keep multiple detections with same start index`() {
        val person = person("Иванов", "Иван", 0, 11)

        val detections = listOf(
            detection("ivan@example.com", 20, 36),
            detection("+79991234567", 20, 32, PersonalDataType.PHONE),
        )

        val result = personContextService.enrich(
            personMentions = listOf(person),
            detections = detections,
        )

        result.first().information shouldHaveSize 2
    }

    @Test
    fun `should sort detections when they are not ordered by position`() {
        val person = person("Иванов", "Иван", 0, 11)

        val detections = listOf(
            detection("third@example.com", 60, 77),
            detection("first@example.com", 20, 37),
            detection("second@example.com", 40, 58),
        )

        val result = personContextService.enrich(
            personMentions = listOf(person),
            detections = detections,
        )

        result.first().information.map { it.value } shouldBe listOf(
            "first@example.com",
            "second@example.com",
            "third@example.com",
        )
    }

    @Test
    fun `should associate detection with latest occurrence of same person`() {
        val persons = listOf(
            person("Иванов", "Иван", 0, 11),
            person("Петров", "Пётр", 30, 41),
            person("Иванов", "Иван", 60, 71),
        )

        val result = personContextService.enrich(
            personMentions = persons,
            detections = listOf(
                detection("ivan@example.com", 80, 96),
            ),
        )

        assertSoftly(result) {
            this[0].information shouldBe emptyList()
            this[1].information shouldBe emptyList()

            this[2].information shouldBe listOf(
                contextInformation("ivan@example.com", 80, 96)
            )
        }
    }

    @Test
    fun `should associate employment status as employment information`() {
        val person = person(
            lastName = "Иванов",
            firstName = "Иван",
            startIndex = 0,
            endIndex = 11,
        )

        val result = personContextService.enrich(
            personMentions = listOf(person),
            detections = listOf(
                detection(
                    value = "уволен",
                    startIndex = 30,
                    endIndex = 36,
                    type = PersonalDataType.EMPLOYMENT_STATUS,
                ),
            ),
        )

        assertSoftly(result.first().information) {
            shouldHaveSize(1)

            first() shouldBe ContextInformation(
                value = "уволен",
                startIndex = 30,
                endIndex = 36,
                type = ContextInformationType.EMPLOYMENT_INFORMATION,
                personalDataType = null,
            )
        }
    }
}
