package scanner.model

data class ContextInformation(
    val value: String,
    val startIndex: Int,
    val endIndex: Int,
    val type: ContextInformationType,
)
