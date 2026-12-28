package scanner.ml.service

import ai.djl.huggingface.tokenizers.HuggingFaceTokenizer
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import com.fasterxml.jackson.databind.ObjectMapper
import jakarta.annotation.PostConstruct
import jakarta.annotation.PreDestroy
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Service
import scanner.ml.decoder.BioulLabelDecoder
import scanner.ml.model.NerEntity
import scanner.ml.model.NerLabel
import scanner.ml.model.NerTokenPrediction
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

private const val MODEL_PATH = "models/russian-ner/model.onnx"
private const val TOKENIZER_PATH = "models/russian-ner/tokenizer.json"
private const val CONFIG_PATH = "models/russian-ner/config.json"
private const val MAX_SEQUENCE_LENGTH = 512

@Service
class RussianNerInferenceService(
    private val objectMapper: ObjectMapper,
    private val decoder: BioulLabelDecoder
) {

    private val environment: OrtEnvironment = OrtEnvironment.getEnvironment()

    private lateinit var session: OrtSession
    private lateinit var tokenizer: HuggingFaceTokenizer
    private lateinit var labels: List<NerLabel>

    private var temporaryDirectory: Path? = null

    @PostConstruct
    fun initialize() {
        /*
            Создается временная директория для файлов модели на диске
            Копируются model.onnx и tokenizer.json из ресурсов приложения в эту папку
            loadLabels() читает id2label из config.json и преобразует значения в объекты NerLabel
            environment.createSession() загружает ONNX-модель и создаёт сессию для выполнения инференса
            HuggingFaceTokenizer.newInstance() создаёт объект токенизатора на основе файла tokenizer.json
         */
        val directory = Files.createTempDirectory("russian-ner-")
        temporaryDirectory = directory

        try {
            val modelFile = copyResource(MODEL_PATH, directory)
            val tokenizerFile = copyResource(TOKENIZER_PATH, directory)

            labels = loadLabels()
            session = environment.createSession(modelFile.toString())
            tokenizer = HuggingFaceTokenizer.newInstance(tokenizerFile)
        } catch (exception: Exception) {
            closeResources()
            throw IllegalStateException(
                "Failed to initialize Russian NER model",
                exception
            )
        }
    }

    @Synchronized
    fun detect(text: String): List<NerEntity> {
        check(::session.isInitialized && ::tokenizer.isInitialized) {
            "Russian NER model is not initialized"
        }

        if (text.isBlank()) return emptyList()

        val encoding = tokenizer.encode(text)

        require(encoding.tokens.size <= MAX_SEQUENCE_LENGTH) {
            "Text is too long for one NER inference: " +
                    "${encoding.tokens.size} tokens, maximum is $MAX_SEQUENCE_LENGTH"
        }

        /*
            На вход нейросети 3 тензора
            Первый - числовые представления токенов
         */
        val inputIds = OnnxTensor.createTensor(
            environment,
            arrayOf(encoding.ids)
        )

        /*
            Второй - маска внимания для анализа контекста
            0 будут помечаться технические вхождения, а 1 смысловые токены
         */
        val attentionMask = OnnxTensor.createTensor(
            environment,
            arrayOf(encoding.attentionMask)
        )

        /*
            Третий - к какому сегменту относится токен
            У нас сегмент один / не разбиваем текст на сегменты условные вопрос/ответы
            Поэтому будет из нулей состоять
         */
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
                /*
                    Получаем выходной тензор
                */
                val logits = (result[0] as OnnxTensor).value
                        as Array<Array<FloatArray>>

                val tokenPredictions = encoding.tokens.mapIndexedNotNull {
                        tokenIndex, _ ->

                    val span = encoding.charTokenSpans[tokenIndex]
                        ?: return@mapIndexedNotNull null

                    /*
                        Берем первый текст [0] - а он у нас и есть один
                        И по индексу оценку нужному токену, затем выбираем из 34 классов
                        Лейбл с наивысшей оценкой
                    */
                    val scores = logits[0][tokenIndex]
                    val predictedClass = scores.indices.maxBy { scores[it] }
                    val label = labels[predictedClass]

                    NerTokenPrediction(
                        text = text.substring(span.start, span.end),
                        startIndex = span.start,
                        endIndex = span.end,
                        label = label,
                        logit = scores[predictedClass]
                    )
                }

                /*
                    Предполагается 1 вызов метода
                    В рамках одного обработанного одного текста
                 */
                return decoder.decode(text, tokenPredictions)
            }
        } finally {
            inputIds.close()
            attentionMask.close()
            tokenTypeIds.close()
        }
    }

    private fun loadLabels(): List<NerLabel> {
        val config = ClassPathResource(CONFIG_PATH).inputStream.use {
            objectMapper.readTree(it)
        }

        val idToLabel = config.get("id2label")
            ?: error("Model config does not contain id2label")

        return idToLabel.fields()
            .asSequence()
            .sortedBy { it.key.toInt() }
            .map { (_, value) -> NerLabel.fromString(value.asText()) }
            .toList()
    }

    private fun copyResource(
        resourcePath: String,
        directory: Path
    ): Path {
        val resource = ClassPathResource(resourcePath)
        check(resource.exists()) {
            "Model resource not found: $resourcePath"
        }

        val destination = directory.resolve(resourcePath.substringAfterLast('/'))

        resource.inputStream.use { input ->
            Files.copy(
                input,
                destination,
                StandardCopyOption.REPLACE_EXISTING
            )
        }

        return destination
    }

    @PreDestroy
    fun closeResources() {
        if (::tokenizer.isInitialized) {
            tokenizer.close()
        }

        if (::session.isInitialized) {
            session.close()
        }

        temporaryDirectory?.let { directory ->
            directory.toFile().deleteRecursively()
        }
    }
}
