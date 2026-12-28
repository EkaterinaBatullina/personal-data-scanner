package scanner.ml.initials

class InitialsDetector {
    /*
        Шаблон фамилии
        - Начинается с заглавной
        - Далее строчные буквы
        - Допускает дефисные части
    */
    private val surnamePattern =
        """[А-ЯЁ][а-яё]+(?:-[А-ЯЁ]?[а-яё]+)*"""

    /*
        Первый вариант расположения инициалов после фамилии
    */
    private val surnameFirstRegex = Regex(
        """(?<![\p{L}])(?<surname>$surnamePattern)\s+(?<initials>(?:[А-ЯЁ]\s*\.\s*){1,2})(?![\p{L}])"""
    )

    /*
        Второй вариант расположения инициалов перед фамилией
    */
    private val initialsFirstRegex = Regex(
        """(?<![\p{L}])(?<initials>(?:[А-ЯЁ]\s*\.\s*){1,2})(?<surname>$surnamePattern)(?![\p{L}])"""
    )

    fun detect(text: String): List<InitialsMention> {
        val mentions = mutableListOf<InitialsMention>()

        surnameFirstRegex.findAll(text).forEach { match ->
            mentions += createMention(
                text = text,
                match = match,
                surnameGroup = "surname",
                initialsGroup = "initials"
            )
        }

        initialsFirstRegex.findAll(text).forEach { match ->
            mentions += createMention(
                text = text,
                match = match,
                surnameGroup = "surname",
                initialsGroup = "initials"
            )
        }

        return mentions.sortedBy { it.startIndex }
    }

    private fun createMention(
        text: String,
        match: MatchResult,
        surnameGroup: String,
        initialsGroup: String
    ): InitialsMention {
        val surname = match.groups[surnameGroup]!!.value
        val initialsText = match.groups[initialsGroup]!!.value

        val initials = Regex("""[А-ЯЁ]""")
            .findAll(initialsText)
            .map { it.value }
            .toList()

        return InitialsMention(
            text = match.value,
            surname = surname,
            initials = initials,
            startIndex = match.range.first,
            endIndex = match.range.last + 1
        )
    }
}
