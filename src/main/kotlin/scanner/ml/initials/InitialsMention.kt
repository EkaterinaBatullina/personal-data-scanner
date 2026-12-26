package scanner.ml.initials

data class InitialsMention(
    val text: String,
    val surname: String,
    val initials: List<String>,
    val startIndex: Int,
    val endIndex: Int
) {
    init {
        require(startIndex >= 0)
        require(endIndex >= startIndex)
        require(initials.isNotEmpty())
    }
}
