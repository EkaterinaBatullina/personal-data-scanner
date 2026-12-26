package scanner.ml.model

data class NerTestCase(
    val id: String,
    val category: String,
    val text: String,
    val expected: List<ExpectedEntity>
)
