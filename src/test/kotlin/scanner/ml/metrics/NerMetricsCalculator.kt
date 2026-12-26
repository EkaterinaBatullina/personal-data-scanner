package scanner.ml.metrics

import scanner.ml.model.NerEntity
import scanner.ml.model.NerTestCase

object NerMetricsCalculator {

    private data class EntityKey(
        val type: String,
        val startIndex: Int,
        val endIndex: Int
    )

    fun calculate(
        cases: List<NerTestCase>,
        predictions: Map<String, List<NerEntity>>
    ): Map<String, NerMetricResult> {
        val result = linkedMapOf<String, NerMetricResult>()

        val expected = cases.flatMap { testCase ->
            testCase.expected.map {
                EntityKey(it.type, it.startIndex, it.endIndex)
            }
        }

        val actual = cases.flatMap { testCase ->
            predictions[testCase.id].orEmpty().map {
                EntityKey(it.type.name, it.startIndex, it.endIndex)
            }
        }

        result["ALL"] = evaluate(expected, actual)

        val entityTypes = (
                expected.map { it.type } + actual.map { it.type }
                ).distinct().sorted()

        entityTypes.forEach { type ->
            result[type] = evaluate(
                expected.filter { it.type == type },
                actual.filter { it.type == type }
            )
        }

        return result
    }

    private fun evaluate(
        expected: List<EntityKey>,
        actual: List<EntityKey>
    ): NerMetricResult {
        val expectedCounts = expected.groupingBy { it }.eachCount()
        val actualCounts = actual.groupingBy { it }.eachCount()

        val truePositive = expectedCounts.entries.sumOf { (key, count) ->
            minOf(count, actualCounts[key] ?: 0)
        }

        return NerMetricResult(
            truePositive = truePositive,
            falsePositive = actual.size - truePositive,
            falseNegative = expected.size - truePositive
        )
    }
}
