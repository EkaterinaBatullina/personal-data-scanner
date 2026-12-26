package scanner.ml.testcase

import scanner.ml.model.ExpectedEntity
import scanner.ml.model.NerTestCase

object RussianNerTestCases {

    private fun entities(
        text: String,
        vararg values: Pair<String, String>
    ): List<ExpectedEntity> {
        val nextSearchPosition = mutableMapOf<String, Int>()

        return values.map { (value, type) ->
            val start = text.indexOf(
                value,
                startIndex = nextSearchPosition[value] ?: 0
            )

            require(start >= 0) {
                "Expected entity '$value' not found in text: $text"
            }

            val end = start + value.length
            nextSearchPosition[value] = end

            ExpectedEntity(
                text = value,
                type = type,
                startIndex = start,
                endIndex = end
            )
        }
    }

    val cases = listOf(

        // Полное ФИО
        NerTestCase(
            id = "fio-001",
            category = "full_name",
            text = "Иванов Иван Иванович",
            expected = entities(
                "Иванов Иван Иванович",
                "Иванов" to "LAST_NAME",
                "Иван" to "FIRST_NAME",
                "Иванович" to "MIDDLE_NAME"
            )
        ),
        NerTestCase(
            id = "fio-002",
            category = "full_name",
            text = "Петрова Анна Сергеевна",
            expected = entities(
                "Петрова Анна Сергеевна",
                "Петрова" to "LAST_NAME",
                "Анна" to "FIRST_NAME",
                "Сергеевна" to "MIDDLE_NAME"
            )
        ),

        // Неполное ФИО
        NerTestCase(
            id = "fio-003",
            category = "partial_name",
            text = "Иван Иванов",
            expected = entities(
                "Иван Иванов",
                "Иван" to "FIRST_NAME",
                "Иванов" to "LAST_NAME"
            )
        ),
        NerTestCase(
            id = "fio-004",
            category = "partial_name",
            text = "Иванов Иван",
            expected = entities(
                "Иванов Иван",
                "Иванов" to "LAST_NAME",
                "Иван" to "FIRST_NAME"
            )
        ),
        NerTestCase(
            id = "fio-005",
            category = "partial_name",
            text = "Иванов",
            expected = entities(
                "Иванов",
                "Иванов" to "LAST_NAME"
            )
        ),

        // Короткие и нестандартные фамилии
        NerTestCase(
            id = "surname-001",
            category = "unusual_surname",
            text = "Ким Алексей Викторович",
            expected = entities(
                "Ким Алексей Викторович",
                "Ким" to "LAST_NAME",
                "Алексей" to "FIRST_NAME",
                "Викторович" to "MIDDLE_NAME"
            )
        ),
        NerTestCase(
            id = "surname-002",
            category = "unusual_surname",
            text = "Цой Виктор Робертович",
            expected = entities(
                "Цой Виктор Робертович",
                "Цой" to "LAST_NAME",
                "Виктор" to "FIRST_NAME",
                "Робертович" to "MIDDLE_NAME"
            )
        ),
        NerTestCase(
            id = "surname-003",
            category = "unusual_surname",
            text = "Ли Александр Сергеевич",
            expected = entities(
                "Ли Александр Сергеевич",
                "Ли" to "LAST_NAME",
                "Александр" to "FIRST_NAME",
                "Сергеевич" to "MIDDLE_NAME"
            )
        ),
        NerTestCase(
            id = "surname-004",
            category = "unusual_surname",
            text = "Шойгу Сергей Кужугетович",
            expected = entities(
                "Шойгу Сергей Кужугетович",
                "Шойгу" to "LAST_NAME",
                "Сергей" to "FIRST_NAME",
                "Кужугетович" to "MIDDLE_NAME"
            )
        ),

        // Инициалы: в базовой NER-оценке учитываем только фамилии
        NerTestCase(
            id = "initials-001",
            category = "initials",
            text = "И. И. Иванов",
            expected = entities(
                "И. И. Иванов",
                "Иванов" to "LAST_NAME"
            )
        ),
        NerTestCase(
            id = "initials-002",
            category = "initials",
            text = "Иванов И. И.",
            expected = entities(
                "Иванов И. И.",
                "Иванов" to "LAST_NAME"
            )
        ),
        NerTestCase(
            id = "initials-003",
            category = "initials",
            text = "Иванов И.И.",
            expected = entities(
                "Иванов И.И.",
                "Иванов" to "LAST_NAME"
            )
        ),
        NerTestCase(
            id = "initials-004",
            category = "initials_context",
            text = "Иванов И.И. — директор",
            expected = entities(
                "Иванов И.И. — директор",
                "Иванов" to "LAST_NAME"
            )
        ),
        NerTestCase(
            id = "initials-005",
            category = "initials_context",
            text = "Директор — Иванов И. И.",
            expected = entities(
                "Директор — Иванов И. И.",
                "Иванов" to "LAST_NAME"
            )
        ),

        // Склонения: пока оцениваем исходную словоформу
        NerTestCase(
            id = "declension-001",
            category = "declension",
            text = "Иванова Анна Сергеевна",
            expected = entities(
                "Иванова Анна Сергеевна",
                "Иванова" to "LAST_NAME",
                "Анна" to "FIRST_NAME",
                "Сергеевна" to "MIDDLE_NAME"
            )
        ),
        NerTestCase(
            id = "declension-002",
            category = "declension",
            text = "Иванову Анне Сергеевне",
            expected = entities(
                "Иванову Анне Сергеевне",
                "Иванову" to "LAST_NAME",
                "Анне" to "FIRST_NAME",
                "Сергеевне" to "MIDDLE_NAME"
            )
        ),
        NerTestCase(
            id = "declension-003",
            category = "declension",
            text = "Ивановым Иваном Ивановичем",
            expected = entities(
                "Ивановым Иваном Ивановичем",
                "Ивановым" to "LAST_NAME",
                "Иваном" to "FIRST_NAME",
                "Ивановичем" to "MIDDLE_NAME"
            )
        ),
        NerTestCase(
            id = "declension-004",
            category = "declension",
            text = "об Иванове Иване Ивановиче",
            expected = entities(
                "об Иванове Иване Ивановиче",
                "Иванове" to "LAST_NAME",
                "Иване" to "FIRST_NAME",
                "Ивановиче" to "MIDDLE_NAME"
            )
        ),

        // ФИО в контексте
        NerTestCase(
            id = "context-001",
            category = "employee_list",
            text = """
                Сотрудники компании:
                Иванов Иван Иванович — директор
                Петрова Анна Сергеевна — бухгалтер
                Ким Алексей Викторович — разработчик
            """.trimIndent(),
            expected = entities(
                """
                    Сотрудники компании:
                    Иванов Иван Иванович — директор
                    Петрова Анна Сергеевна — бухгалтер
                    Ким Алексей Викторович — разработчик
                """.trimIndent(),
                "Иванов" to "LAST_NAME",
                "Иван" to "FIRST_NAME",
                "Иванович" to "MIDDLE_NAME",
                "Петрова" to "LAST_NAME",
                "Анна" to "FIRST_NAME",
                "Сергеевна" to "MIDDLE_NAME",
                "Ким" to "LAST_NAME",
                "Алексей" to "FIRST_NAME",
                "Викторович" to "MIDDLE_NAME"
            )
        ),
        NerTestCase(
            id = "context-002",
            category = "contact_person",
            text = """
                Контактное лицо: Иванов И. И.
                Телефон: +7 900 123-45-67
            """.trimIndent(),
            expected = entities(
                """
                    Контактное лицо: Иванов И. И.
                    Телефон: +7 900 123-45-67
                """.trimIndent(),
                "Иванов" to "LAST_NAME"
            )
        ),
        NerTestCase(
            id = "context-003",
            category = "document_signature",
            text = """
                Генеральный директор
                Иванов Иван Иванович
                Подпись: Иванов И.И.
            """.trimIndent(),
            expected = entities(
                """
                    Генеральный директор
                    Иванов Иван Иванович
                    Подпись: Иванов И.И.
                """.trimIndent(),
                "Иванов" to "LAST_NAME",
                "Иван" to "FIRST_NAME",
                "Иванович" to "MIDDLE_NAME",
                "Иванов" to "LAST_NAME"
            )
        ),

        // Потенциальные ложные срабатывания
        NerTestCase(
            id = "false-positive-001",
            category = "organization_name",
            text = "Компания «Иванов и партнёры».",
            expected = emptyList()
        ),
        NerTestCase(
            id = "context-004",
            category = "person_mention",
            text = "Иван работает над проектом.",
            expected = entities(
                "Иван работает над проектом.",
                "Иван" to "FIRST_NAME"
            )
        ),
        NerTestCase(
            id = "false-positive-002",
            category = "location",
            text = "Город Иваново.",
            expected = entities(
                "Город Иваново.",
                "Иваново" to "CITY"
            )
        ),
        NerTestCase(
            id = "false-positive-003",
            category = "organization_name",
            text = "Ким — название компании.",
            expected = emptyList()
        ),
        NerTestCase(
            id = "context-005",
            category = "person_mention",
            text = "Сергей подготовил документ.",
            expected = entities(
                "Сергей подготовил документ.",
                "Сергей" to "FIRST_NAME"
            )
        )
    )
}
