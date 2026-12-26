package scanner.ml

import ai.djl.huggingface.tokenizers.HuggingFaceTokenizer
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import org.junit.jupiter.api.Test
import scanner.ml.decoder.BioLabelDecoder
import scanner.ml.metrics.NerMetricsCalculator
import scanner.ml.model.NerEntity
import scanner.ml.model.NerLabel
import scanner.ml.model.NerTokenPrediction
import scanner.ml.testcase.RussianNerTestCases
import java.nio.file.Paths

class RussianNerInferenceTest {

    private val labels = listOf(
        "B-FIRST_NAME",   // 0
        "I-HOUSE",        // 1
        "U-FIRST_NAME",   // 2
        "L-FIRST_NAME",   // 3
        "B-CITY",         // 4
        "B-STREET",       // 5
        "L-DISTRICT",     // 6
        "U-REGION",       // 7
        "I-REGION",       // 8
        "U-LAST_NAME",    // 9
        "I-STREET",       // 10
        "U-CITY",         // 11
        "L-CITY",         // 12
        "U-HOUSE",        // 13
        "U-COUNTRY",      // 14
        "B-COUNTRY",      // 15
        "B-HOUSE",        // 16
        "L-MIDDLE_NAME",  // 17
        "L-COUNTRY",      // 18
        "B-MIDDLE_NAME",  // 19
        "B-DISTRICT",     // 20
        "U-MIDDLE_NAME",  // 21
        "O",              // 22
        "B-REGION",       // 23
        "U-STREET",       // 24
        "L-HOUSE",        // 25
        "U-DISTRICT",     // 26
        "L-STREET",       // 27
        "I-CITY",         // 28
        "L-REGION",       // 29
        "L-LAST_NAME",    // 30
        "I-COUNTRY",      // 31
        "I-LAST_NAME",    // 32
        "B-LAST_NAME"     // 33
    )

    private val decoder = BioLabelDecoder()

    @Test
    fun `should run inference and decode all diagnostic test cases`() {
        val modelPath = Paths.get(
            "src/main/resources/models/russian-ner/model.onnx"
        )

        val tokenizerPath = Paths.get(
            "src/main/resources/models/russian-ner/tokenizer.json"
        )

        val environment = OrtEnvironment.getEnvironment()
        val session = environment.createSession(modelPath.toString())
        val tokenizer = HuggingFaceTokenizer.newInstance(tokenizerPath)

        // Сохраняем результаты декодирования для последующего расчёта метрик.
        val decodedByCase = mutableMapOf<String, List<NerEntity>>()

        try {
            RussianNerTestCases.cases.forEachIndexed { index, testCase ->
                println()
                println("=".repeat(80))
                println("CASE ${index + 1}: ${testCase.text}")
                println("=".repeat(80))

                val encoding = tokenizer.encode(testCase.text)

                val inputIds = OnnxTensor.createTensor(
                    environment,
                    arrayOf(encoding.ids)
                )

                val attentionMask = OnnxTensor.createTensor(
                    environment,
                    arrayOf(encoding.attentionMask)
                )

                val tokenTypeIds = OnnxTensor.createTensor(
                    environment,
                    arrayOf(encoding.typeIds)
                )

                try {
                    val inputs = mapOf(
                        "input_ids" to inputIds,
                        "attention_mask" to attentionMask,
                        "token_type_ids" to tokenTypeIds
                    )

                    session.run(inputs).use { result ->
                        @Suppress("UNCHECKED_CAST")
                        val logits =
                            (result[0] as OnnxTensor).value
                                    as Array<Array<FloatArray>>

                        val tokenPredictions =
                            mutableListOf<NerTokenPrediction>()

                        println("\nRAW TOKEN PREDICTIONS:")

                        encoding.tokens.forEachIndexed { tokenIndex, token ->
                            val span = encoding.charTokenSpans[tokenIndex]

                            if (span == null) {
                                println("$token -> SPECIAL")
                            } else {
                                val scores = logits[0][tokenIndex]
                                val predictedClass =
                                    scores.indices.maxBy { scores[it] }

                                val label = labels[predictedClass]
                                val originalText = testCase.text.substring(
                                    span.start,
                                    span.end
                                )

                                val logit = scores[predictedClass]

                                println(
                                    "$originalText -> $label " +
                                            "(logit: $logit)"
                                )

                                tokenPredictions += NerTokenPrediction(
                                    text = originalText,
                                    startIndex = span.start,
                                    endIndex = span.end,
                                    label = NerLabel.fromString(label),
                                    logit = logit
                                )
                            }
                        }

                        val entities = decoder.decode(
                            testCase.text,
                            tokenPredictions
                        )

                        decodedByCase[testCase.id] = entities

                        println("\nDECODED ENTITIES:")

                        if (entities.isEmpty()) {
                            println("No entities found")
                        } else {
                            entities.forEach { entity ->
                                println(
                                    "${entity.type}: '${entity.text}' " +
                                            "[${entity.startIndex}, ${entity.endIndex}) " +
                                            "(average logit: ${entity.logit})"
                                )
                            }
                        }
                    }
                } finally {
                    inputIds.close()
                    attentionMask.close()
                    tokenTypeIds.close()
                }
            }

            // Сравниваем предсказания модели с эталонной разметкой.
            val metrics = NerMetricsCalculator.calculate(
                cases = RussianNerTestCases.cases,
                predictions = decodedByCase
            )

            println()
            println("=".repeat(80))
            println("NER METRICS")
            println("=".repeat(80))

            metrics.forEach { (type, metric) ->
                println(
                    "%-12s P=%.4f R=%.4f F1=%.4f TP=%d FP=%d FN=%d".format(
                        type,
                        metric.precision,
                        metric.recall,
                        metric.f1,
                        metric.truePositive,
                        metric.falsePositive,
                        metric.falseNegative
                    )
                )
            }
        } finally {
            tokenizer.close()
            session.close()
        }
    }
}
