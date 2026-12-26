
package scanner.ml

import ai.djl.huggingface.tokenizers.HuggingFaceTokenizer
import org.junit.jupiter.api.Test
import java.nio.file.Paths

class RussianNerTokenizerTest {

    @Test
    fun `should tokenize Russian text`() {
        val tokenizerPath = Paths.get(
            "src/main/resources/models/russian-ner/tokenizer.json"
        )

        val tokenizer = HuggingFaceTokenizer.newInstance(tokenizerPath)

        try {
            val text = "Иванов Иван Иванович работает в компании."

            val encoding = tokenizer.encode(text)

            println("Tokens: ${encoding.tokens.contentToString()}")
            println("IDs: ${encoding.ids.contentToString()}")
            println("Attention mask: ${encoding.attentionMask.contentToString()}")
            println("Type IDs: ${encoding.typeIds.contentToString()}")
            println("Special token mask: ${encoding.specialTokenMask.contentToString()}")
            println("Character spans: ${encoding.charTokenSpans.contentToString()}")

            println("\nToken details:")

            encoding.tokens.forEachIndexed { index, token ->
                val span = encoding.charTokenSpans[index]

                if (span == null) {
                    println("Token: $token (special)")
                } else {
                    println(
                        "Token: $token, " +
                                "start: ${span.start}, " +
                                "end: ${span.end}, " +
                                "original: '${text.substring(span.start, span.end)}'"
                    )
                }
            }
        } finally {
            tokenizer.close()
        }
    }
}
