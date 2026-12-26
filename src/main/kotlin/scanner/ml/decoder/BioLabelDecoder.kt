package scanner.ml.decoder

import org.springframework.stereotype.Component
import scanner.ml.model.NerEntity
import scanner.ml.model.NerEntityType
import scanner.ml.model.NerLabelPrefix
import scanner.ml.model.NerTokenPrediction

@Component
class BioLabelDecoder {

    fun decode(
        text: String,
        predictions: List<NerTokenPrediction>
    ): List<NerEntity> {
        if (predictions.isEmpty()) {
            return emptyList()
        }

        val entities = mutableListOf<NerEntity>()
        val currentTokens = mutableListOf<NerTokenPrediction>()

        predictions.forEach { prediction ->
            val prefix = prediction.label.prefix
            val entityType = prediction.label.entityType

            when (prefix) {
                NerLabelPrefix.O -> {
                    flush(text, currentTokens, entities)
                }

                NerLabelPrefix.U -> {
                    val previous = currentTokens.lastOrNull()

                    val canMergeSubtoken =
                        previous != null &&
                                currentTokens.all {
                                    it.label.prefix == NerLabelPrefix.U
                                } &&
                                previous.label.entityType == entityType &&
                                previous.endIndex == prediction.startIndex

                    if (canMergeSubtoken) {
                        currentTokens += prediction
                    } else {
                        flush(text, currentTokens, entities)
                        currentTokens += prediction
                    }
                }

                NerLabelPrefix.B -> {
                    flush(text, currentTokens, entities)
                    currentTokens += prediction
                }

                NerLabelPrefix.I -> {
                    if (canContinue(currentTokens, entityType)) {
                        currentTokens += prediction
                    } else {
                        flush(text, currentTokens, entities)
                        currentTokens += prediction
                    }
                }

                NerLabelPrefix.L -> {
                    if (canContinue(currentTokens, entityType)) {
                        currentTokens += prediction
                        flush(text, currentTokens, entities)
                    } else {
                        flush(text, currentTokens, entities)
                        entities += createEntity(text, listOf(prediction))
                    }
                }
            }
        }

        flush(text, currentTokens, entities)

        return entities
    }

    private fun canContinue(
        currentTokens: List<NerTokenPrediction>,
        entityType: NerEntityType?
    ): Boolean {
        if (currentTokens.isEmpty() || entityType == null) {
            return false
        }

        val previous = currentTokens.last()

        return previous.label.entityType == entityType &&
                (previous.label.prefix == NerLabelPrefix.B ||
                        previous.label.prefix == NerLabelPrefix.I)
    }

    private fun flush(
        text: String,
        currentTokens: MutableList<NerTokenPrediction>,
        entities: MutableList<NerEntity>
    ) {
        if (currentTokens.isEmpty()) {
            return
        }

        entities += createEntity(text, currentTokens)
        currentTokens.clear()
    }

    private fun createEntity(
        text: String,
        tokens: List<NerTokenPrediction>
    ): NerEntity {
        val first = tokens.first()
        val last = tokens.last()

        val startIndex = first.startIndex
        val endIndex = last.endIndex

        require(startIndex >= 0 && endIndex <= text.length) {
            "Entity offsets are outside the source text"
        }

        val averageLogit = tokens.map { it.logit }.average().toFloat()

        return NerEntity(
            text = text.substring(startIndex, endIndex),
            type = requireNotNull(first.label.entityType),
            startIndex = startIndex,
            endIndex = endIndex,
            logit = averageLogit
        )
    }
}
