package scanner.ml.model

data class NerTokenPrediction(
    val text: String,
    val startIndex: Int,
    val endIndex: Int,
    val label: NerLabel,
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
