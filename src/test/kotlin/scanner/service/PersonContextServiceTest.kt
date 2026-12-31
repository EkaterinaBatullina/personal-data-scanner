package scanner.service

import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import scanner.model.ContextInformation
import scanner.model.ContextInformationType
import scanner.model.PersonMention
import scanner.service.detector.model.DetectionResult
import scanner.service.detector.model.PersonalDataType

class PersonContextServiceTest {

    private val service = PersonContextService()

    @Test
    fun `should associate email with person by explicit label`() {
        val text = "Почта Ивана: ivan@example.com"
        val person = personMention(text = text, firstName = "Иван")
        val detection = detection(text, "ivan@example.com", PersonalDataType.EMAIL)

        val result = service.enrich(text, listOf(person), listOf(detection))

        assertSoftly(result.single()) {
            information shouldHaveSize 1
            information.single().value shouldBe "ivan@example.com"
        }
    }

    @Test
    fun `should associate phone with person by explicit label`() {
        val text = "Телефон Иванова: +79990000000"
        val person = personMention(text = text, lastName = "Иванов")
        val detection = detection(text, "+79990000000", PersonalDataType.PHONE)

        val result = service.enrich(text, listOf(person), listOf(detection))

        assertSoftly(result.single()) {
            information shouldHaveSize 1
            information.single().value shouldBe "+79990000000"
        }
    }

    @Test
    fun `should associate email with person when name precedes email`() {
        val text = "Иванов: ivan@example.com"
        val person = personMention(text = text, lastName = "Иванов")
        val detection = detection(text, "ivan@example.com", PersonalDataType.EMAIL)

        val result = service.enrich(text, listOf(person), listOf(detection))

        assertSoftly(result.single()) {
            information shouldHaveSize 1
            information.single().value shouldBe "ivan@example.com"
        }
    }

    @Test
    fun `should associate email with person by explicit relation phrase`() {
        val text = "Иванов использует адрес ivan@example.com"
        val person = personMention(text = text, lastName = "Иванов")
        val detection = detection(text, "ivan@example.com", PersonalDataType.EMAIL)

        val result = service.enrich(text, listOf(person), listOf(detection))

        assertSoftly(result.single()) {
            information shouldHaveSize 1
            information.single().value shouldBe "ivan@example.com"
        }
    }

    @Test
    fun `should associate data with inflected name`() {
        val text = "Почта Петрова: petr@example.com"
        val person = personMention(text = text, lastName = "Петров")
        val detection = detection(text, "petr@example.com", PersonalDataType.EMAIL)

        val result = service.enrich(text, listOf(person), listOf(detection))

        assertSoftly(result.single()) {
            information shouldHaveSize 1
            information.single().value shouldBe "petr@example.com"
        }
    }

    @Test
    fun `should associate data with each person independently`() {
        val text = "Почта Иванова: ivan@example.com. Телефон Петрова: +79990000000"
        val ivanov = personMention(text = text, lastName = "Иванов")
        val petrov = personMention(text = text, lastName = "Петров")
        val detections = listOf(
            detection(text, "ivan@example.com", PersonalDataType.EMAIL),
            detection(text, "+79990000000", PersonalDataType.PHONE),
        )

        val result = service.enrich(text, listOf(ivanov, petrov), detections)

        assertSoftly(result) {
            shouldHaveSize(2)
            this[0].information.map { it.value } shouldBe listOf("ivan@example.com")
            this[1].information.map { it.value } shouldBe listOf("+79990000000")
        }
    }

    @Test
    fun `should associate data with person mentioned in another sentence`() {
        val text = "Иванов работает в компании. Петр: petr@example.com."
        val ivanov = personMention(text = text, lastName = "Иванов")
        val petr = personMention(text = text, firstName = "Петр")
        val detection = detection(text, "petr@example.com", PersonalDataType.EMAIL)

        val result = service.enrich(text, listOf(ivanov, petr), listOf(detection))

        assertSoftly(result) {
            this[0].information.shouldBeEmpty()
            this[1].information.map { it.value } shouldBe listOf("petr@example.com")
        }
    }

    @Test
    fun `should not associate data when multiple people are mentioned without explicit relation`() {
        val text = "Иванов и Петров работают в компании. Email: test@example.com"
        val ivanov = personMention(text = text, lastName = "Иванов")
        val petrov = personMention(text = text, lastName = "Петров")
        val detection = detection(text, "test@example.com", PersonalDataType.EMAIL)

        val result = service.enrich(text, listOf(ivanov, petrov), listOf(detection))

        assertSoftly(result) {
            forEach { it.information.shouldBeEmpty() }
        }
    }

    @Test
    fun `should not associate data with person when there is no explicit relation`() {
        val text = "Иванов работает в компании. Его email ivan@example.com"
        val person = personMention(text = text, lastName = "Иванов")
        val detection = detection(text, "ivan@example.com", PersonalDataType.EMAIL)

        val result = service.enrich(text, listOf(person), listOf(detection))

        assertSoftly(result.single()) {
            information.shouldBeEmpty()
        }
    }

    @Test
    fun `should not associate data with person when name and data are far apart`() {
        val text = "Иванов работает в компании. " +
                "Он занимает должность руководителя отдела. " +
                "Контактная информация: ivan@example.com"
        val person = personMention(text = text, lastName = "Иванов")
        val detection = detection(text, "ivan@example.com", PersonalDataType.EMAIL)

        val result = service.enrich(text, listOf(person), listOf(detection))

        assertSoftly(result.single()) {
            information.shouldBeEmpty()
        }
    }

    @Test
    fun `should return empty list when there are no person mentions`() {
        val text = "Email: test@example.com"
        val detection = detection(text, "test@example.com", PersonalDataType.EMAIL)

        val result = service.enrich(text, emptyList(), listOf(detection))

        result.shouldBeEmpty()
    }

    @Test
    fun `should return original mentions when there are no detections`() {
        val text = "Иванов работает в компании"
        val person = personMention(text = text, lastName = "Иванов")

        val result = service.enrich(text, listOf(person), emptyList())

        result shouldBe listOf(person)
    }

    @Test
    fun `should preserve existing information`() {
        val text = "Почта Ивана: ivan@example.com"
        val existingInformation = ContextInformation(
            value = "Разработчик",
            startIndex = 0,
            endIndex = 10,
            type = ContextInformationType.POSITION,
        )
        val person = personMention(
            text = text,
            firstName = "Иван",
            information = listOf(existingInformation),
        )
        val detection = detection(text, "ivan@example.com", PersonalDataType.EMAIL)

        val result = service.enrich(text, listOf(person), listOf(detection))

        assertSoftly(result.single()) {
            information shouldHaveSize 2
            information.first() shouldBe existingInformation
            information.last().value shouldBe "ivan@example.com"
        }
    }

    @Test
    fun `should not duplicate information when called repeatedly`() {
        val text = "Почта Ивана: ivan@example.com"
        val person = personMention(text = text, firstName = "Иван")
        val detection = detection(text, "ivan@example.com", PersonalDataType.EMAIL)

        val firstResult = service.enrich(text, listOf(person), listOf(detection))
        val secondResult = service.enrich(text, firstResult, listOf(detection))

        assertSoftly(secondResult.single()) {
            information shouldHaveSize 1
        }
    }

    @Test
    fun `should preserve absolute detection positions`() {
        val text = "Контакты сотрудника. Почта Ивана: ivan@example.com"
        val person = personMention(text = text, firstName = "Иван")
        val detection = detection(text, "ivan@example.com", PersonalDataType.EMAIL)

        val result = service.enrich(text, listOf(person), listOf(detection))

        assertSoftly(result.single().information.single()) {
            startIndex shouldBe text.indexOf("ivan@example.com")
            endIndex shouldBe text.indexOf("ivan@example.com") + "ivan@example.com".length
        }
    }

    @Test
    fun `should not add person name detection as personal information`() {
        val text = "Почта Ивана: ivan@example.com"
        val person = personMention(text = text, firstName = "Иван")
        val detections = listOf(
            detection(text, "Иван", PersonalDataType.PERSON_NAME),
            detection(text, "ivan@example.com", PersonalDataType.EMAIL),
        )

        val result = service.enrich(text, listOf(person), detections)

        assertSoftly(result.single()) {
            information.map { it.value } shouldBe listOf("ivan@example.com")
        }
    }


    @Test
    fun `should associate data with correct person when two people and two emails are mentioned in one sentence`() {
        val text = "Иванов Иван использует почту ivanov@example.com, а Петров Петр — petrov@example.com."
        val ivanov = personMention(text, lastName = "Иванов", firstName = "Иван")
        val petrov = personMention(text, lastName = "Петров", firstName = "Петр")
        val detections = listOf(
            detection(text, "ivanov@example.com", PersonalDataType.EMAIL),
            detection(text, "petrov@example.com", PersonalDataType.EMAIL),
        )

        val result = service.enrich(text, listOf(ivanov, petrov), detections)

        assertSoftly {
            result shouldHaveSize 2
            result[0].information.map { it.value } shouldBe listOf("ivanov@example.com")
            result[1].information.map { it.value } shouldBe listOf("petrov@example.com")
        }
    }

    @Test
    fun `should associate data only with explicitly named person when two people are mentioned`() {
        val text = "Иванов Иван и Петров Петр работают в одном отделе. Почта Иванова: ivanov@example.com."
        val ivanov = personMention(text, lastName = "Иванов", firstName = "Иван")
        val petrov = personMention(text, lastName = "Петров", firstName = "Петр")
        val detections = listOf(
            detection(text, "ivanov@example.com", PersonalDataType.EMAIL),
        )

        val result = service.enrich(text, listOf(ivanov, petrov), detections)

        assertSoftly {
            result[0].information.map { it.value } shouldBe listOf("ivanov@example.com")
            result[1].information shouldBe emptyList()
        }
    }

    @Test
    fun `should not cross associate emails of people with the same surname`() {
        val text = "Иванов Иван использует почту ivan@example.com. Иванов Петр использует почту petr@example.com."
        val ivan = personMention(text, lastName = "Иванов", firstName = "Иван")
        val petr = personMention(text, lastName = "Иванов", firstName = "Петр")
        val detections = listOf(
            detection(text, "ivan@example.com", PersonalDataType.EMAIL),
            detection(text, "petr@example.com", PersonalDataType.EMAIL),
        )

        val result = service.enrich(text, listOf(ivan, petr), detections)

        assertSoftly {
            result shouldHaveSize 2
            result[0].information.map { it.value } shouldBe listOf("ivan@example.com")
            result[1].information.map { it.value } shouldBe listOf("petr@example.com")
        }
    }

    @Test
    fun `should not associate data with first person when another person is explicitly related to it`() {
        val text = "Иванов Иван сообщил, что Петров Петр использует адрес petrov@example.com."
        val ivan = personMention(text, lastName = "Иванов", firstName = "Иван")
        val petr = personMention(text, lastName = "Петров", firstName = "Петр")
        val detections = listOf(
            detection(text, "petrov@example.com", PersonalDataType.EMAIL),
        )

        val result = service.enrich(text, listOf(ivan, petr), detections)

        assertSoftly {
            result[0].information shouldBe emptyList()
            result[1].information.map { it.value } shouldBe listOf("petrov@example.com")
        }
    }

    @Test
    fun `should not associate data with person mentioned in previous sentence`() {
        val text = "Иванов Иван является руководителем отдела. Контактный адрес: ivanov@example.com."
        val ivan = personMention(text, lastName = "Иванов", firstName = "Иван")
        val detections = listOf(
            detection(text, "ivanov@example.com", PersonalDataType.EMAIL),
        )

        val result = service.enrich(text, listOf(ivan), detections)

        assertSoftly {
            result.single().information shouldBe emptyList()
        }
    }

    @Test
    fun `should not associate data with person when relation is negated`() {
        val text = "Иванов Иван не использует адрес ivanov@example.com."
        val ivan = personMention(text, lastName = "Иванов", firstName = "Иван")
        val detections = listOf(
            detection(text, "ivanov@example.com", PersonalDataType.EMAIL),
        )

        val result = service.enrich(text, listOf(ivan), detections)

        assertSoftly {
            result.single().information shouldBe emptyList()
        }
    }

    @Test
    fun `should associate multiple personal data types with one person`() {
        val text = "Контакты Иванова Ивана: ivanov@example.com, +79991234567, СНИЛС: 123-456-789 00."
        val ivan = personMention(text, lastName = "Иванова", firstName = "Ивана")
        val detections = listOf(
            detection(text, "ivanov@example.com", PersonalDataType.EMAIL),
            detection(text, "+79991234567", PersonalDataType.PHONE),
            detection(text, "123-456-789 00", PersonalDataType.SNILS),
        )

        val result = service.enrich(text, listOf(ivan), detections)

        assertSoftly {
            result.single().information.map { it.value } shouldBe listOf(
                "ivanov@example.com",
                "+79991234567",
                "123-456-789 00",
            )
        }
    }

    @Test
    fun `should associate email with person in a long paragraph`() {
        val text = """
        Иванов Иван Иванович работает в компании с 2020 года
        и занимает должность руководителя отдела разработки.
        Он отвечает за развитие внутренних платформ и координацию команды.
        Контактная информация: почта Иванова — ivanov@company.ru.
    """.trimIndent()

        val ivanov = personMention(
            text = text,
            lastName = "Иванов",
            firstName = "Иван",
            middleName = "Иванович",
        )
        val detection = detection(
            text,
            "ivanov@company.ru",
            PersonalDataType.EMAIL,
        )

        val result = service.enrich(text, listOf(ivanov), listOf(detection))

        assertSoftly(result.single()) {
            information shouldHaveSize 1
            information.single().value shouldBe "ivanov@company.ru"
        }
    }

    @Test
    fun `should associate data with correct people in multiple paragraphs`() {
        val text = """
        Иванов Иван Иванович руководит отделом разработки.
        Почта Иванова: ivanov@company.ru.

        Петров Петр Петрович работает руководителем отдела аналитики.
        Почта Петрова: petrov@company.ru.
    """.trimIndent()

        val ivanov = personMention(
            text = text,
            lastName = "Иванов",
            firstName = "Иван",
            middleName = "Иванович",
        )
        val petrov = personMention(
            text = text,
            lastName = "Петров",
            firstName = "Петр",
            middleName = "Петрович",
        )
        val detections = listOf(
            detection(text, "ivanov@company.ru", PersonalDataType.EMAIL),
            detection(text, "petrov@company.ru", PersonalDataType.EMAIL),
        )

        val result = service.enrich(text, listOf(ivanov, petrov), detections)

        assertSoftly {
            result shouldHaveSize 2
            result[0].information.map { it.value } shouldBe listOf("ivanov@company.ru")
            result[1].information.map { it.value } shouldBe listOf("petrov@company.ru")
        }
    }

    @Test
    fun `should not associate data with person from previous paragraph without explicit relation`() {
        val text = """
        Иванов Иван Иванович руководит отделом разработки.

        Контактная информация: ivanov@company.ru.
    """.trimIndent()

        val ivanov = personMention(
            text = text,
            lastName = "Иванов",
            firstName = "Иван",
            middleName = "Иванович",
        )
        val detection = detection(
            text,
            "ivanov@company.ru",
            PersonalDataType.EMAIL,
        )

        val result = service.enrich(text, listOf(ivanov), listOf(detection))

        assertSoftly(result.single()) {
            information.shouldBeEmpty()
        }
    }

    private fun personMention(
        text: String,
        lastName: String? = null,
        firstName: String? = null,
        middleName: String? = null,
        information: List<ContextInformation> = emptyList(),
    ): PersonMention {
        val fullName = listOfNotNull(lastName, firstName, middleName)
            .joinToString(" ")

        val startIndex = text.indexOf(fullName)
        require(startIndex >= 0) {
            "Person name '$fullName' was not found in text"
        }

        return PersonMention(
            lastName = lastName,
            firstName = firstName,
            middleName = middleName,
            startIndex = startIndex,
            endIndex = startIndex + fullName.length,
            sourceUrl = SOURCE_URL,
            information = information,
        )
    }

    private fun detection(
        text: String,
        value: String,
        type: PersonalDataType,
    ): DetectionResult {
        val startIndex = text.indexOf(value)
        require(startIndex >= 0) {
            "Detection '$value' was not found in text"
        }

        return DetectionResult(
            type = type,
            value = value,
            startIndex = startIndex,
            endIndex = startIndex + value.length,
        )
    }

    private companion object {
        const val SOURCE_URL = "https://example.com"
    }
}
