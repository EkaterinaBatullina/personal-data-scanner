package scanner.ml.model

data class ExpectedEntity(
    val text: String,
    val type: String,
    val startIndex: Int,
    val endIndex: Int
) {
    init {
        require(startIndex >= 0)
        require(endIndex >= startIndex)
    }
}
