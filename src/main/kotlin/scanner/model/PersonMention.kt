package scanner.model

data class PersonMention(
    val lastName: String? = null,
    val firstName: String? = null,
    val middleName: String? = null,

    val startIndex: Int,
    val endIndex: Int,
    val sourceUrl: String,

    val information: List<ContextInformation> = emptyList(),
)
