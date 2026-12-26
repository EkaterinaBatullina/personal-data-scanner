package scanner.ml

import ai.onnxruntime.OrtEnvironment
import org.junit.jupiter.api.Test
import java.nio.file.Paths

class RussianNerModelTest {

    @Test
    fun `should load ONNX model`() {
        val modelPath = Paths.get(
            "src/main/resources/models/russian-ner/model.onnx"
        )

        val environment = OrtEnvironment.getEnvironment()
        val session = environment.createSession(modelPath.toString())

        try {
            println("Inputs: ${session.inputNames}")
            println("Outputs: ${session.outputNames}")
            println("Input info: ${session.inputInfo}")
            println("Output info: ${session.outputInfo}")
        } finally {
            session.close()
        }
    }
}
