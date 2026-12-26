package scanner.ml.model

data class NerEntity(
    val text: String,
    val type: NerEntityType,
    val startIndex: Int,
    val endIndex: Int,
    val logit: Float
) {
    init {
        require(startIndex >= 0) {
            "startIndex must not be negative"
        }

        require(endIndex >= startIndex) {
            "endIndex must not be less than startIndex"
        }
    }
}
