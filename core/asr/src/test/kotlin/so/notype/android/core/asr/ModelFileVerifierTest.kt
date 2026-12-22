package so.notype.android.core.asr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import so.notype.android.core.common.LanguageMode
import java.io.File

class ModelFileVerifierTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun validFilesAndSha256PassVerification() {
        val dir = tempFolder.newFolder("model")
        val tokens = File(dir, "tokens.txt").apply { writeText("a 0\nb 1\n") }
        val expected = ModelFileVerifier.sha256Hex(tokens)

        val result = ModelFileVerifier.verifyDirectory(
            modelDir = dir,
            requiredRelativePaths = listOf("tokens.txt"),
            expectedSha256ByFile = mapOf("tokens.txt" to expected),
        )
        assertTrue(result.isSuccess)
    }

    @Test
    fun wrongSha256FailsWithModelIntegrityFailed() {
        val dir = tempFolder.newFolder("model-tampered")
        File(dir, "tokens.txt").writeText("tampered")
        val badHash = "0".repeat(64)

        val result = ModelFileVerifier.verifyDirectory(
            modelDir = dir,
            requiredRelativePaths = listOf("tokens.txt"),
            expectedSha256ByFile = mapOf("tokens.txt" to badHash),
        )
        val error = (result.exceptionOrNull() as? AsrException)?.error
        assertTrue(error is AsrError.ModelIntegrityFailed)
    }

    @Test
    fun missingFileFailsWithModelNotInstalled() {
        val dir = tempFolder.newFolder("model-missing")
        val result = ModelFileVerifier.verifyDirectory(
            modelDir = dir,
            requiredRelativePaths = listOf("model.int8.onnx"),
            expectedSha256ByFile = mapOf("model.int8.onnx" to "a".repeat(64)),
        )
        val error = (result.exceptionOrNull() as? AsrException)?.error
        assertTrue(error is AsrError.ModelNotInstalled)
    }

    @Test
    fun pathTraversalIsRejected() {
        val dir = tempFolder.newFolder("model-traversal")
        val result = ModelFileVerifier.verifyDirectory(
            modelDir = dir,
            requiredRelativePaths = listOf("../secret.txt"),
            expectedSha256ByFile = mapOf("../secret.txt" to "a".repeat(64)),
        )
        val error = (result.exceptionOrNull() as? AsrException)?.error
        assertTrue(error is AsrError.ModelIntegrityFailed)
    }

    @Test
    fun whisperLanguageMappingPreservesHinglishAutoDetect() {
        assertEquals("en", SherpaOnnxSpeechEngine.whisperLanguageCode(LanguageMode.EN))
        assertEquals("hi", SherpaOnnxSpeechEngine.whisperLanguageCode(LanguageMode.HI))
        assertEquals("gu", SherpaOnnxSpeechEngine.whisperLanguageCode(LanguageMode.GU))
        assertEquals("", SherpaOnnxSpeechEngine.whisperLanguageCode(LanguageMode.HI_EN))
    }
}
