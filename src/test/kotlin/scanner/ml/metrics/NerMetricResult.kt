package scanner.ml.metrics

data class NerMetricResult(
    val truePositive: Int,
    val falsePositive: Int,
    val falseNegative: Int
) {
    val precision: Double
        get() = ratio(truePositive, truePositive + falsePositive)

    val recall: Double
        get() = ratio(truePositive, truePositive + falseNegative)

    val f1: Double
        get() = if (precision + recall == 0.0) {
            0.0
        } else {
            2 * precision * recall / (precision + recall)
        }

    private fun ratio(numerator: Int, denominator: Int): Double =
        if (denominator == 0) 0.0
        else numerator.toDouble() / denominator
}
