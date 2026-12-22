package so.notype.android.core.asr

import java.io.File
import java.security.MessageDigest

/**
 * Deterministic SHA-256 verification ensuring unverified, missing, or tampered model
 * files are rejected before passing paths into native ONNX Runtime code.
 */
object ModelFileVerifier {
    private val HEX_64 = Regex("^[0-9a-fA-F]{64}$")

    fun verifyDirectory(
        modelDir: File,
        requiredRelativePaths: Collection<String>,
        expectedSha256ByFile: Map<String, String>,
    ): Result<Unit> {
        if (!modelDir.exists() || !modelDir.isDirectory) {
            return Result.failure(AsrException(AsrError.ModelNotInstalled(modelDir.name)))
        }

        val canonicalBase = modelDir.canonicalFile
        for (relativePath in requiredRelativePaths) {
            if (isUnsafeRelativePath(relativePath)) {
                return Result.failure(
                    AsrException(AsrError.ModelIntegrityFailed(relativePath, "Unsafe relative path")),
                )
            }
            val file = File(canonicalBase, relativePath).canonicalFile
            if (!file.path.startsWith(canonicalBase.path + File.separator)) {
                return Result.failure(
                    AsrException(AsrError.ModelIntegrityFailed(relativePath, "Escapes model directory")),
                )
            }
            if (!file.exists() || !file.isFile) {
                return Result.failure(AsrException(AsrError.ModelNotInstalled(relativePath)))
            }

            val expected = expectedSha256ByFile[relativePath]?.trim()?.lowercase()
            if (expected.isNullOrEmpty() || !HEX_64.matches(expected)) {
                return Result.failure(
                    AsrException(AsrError.ModelIntegrityFailed(relativePath, "Missing or invalid expected SHA-256")),
                )
            }

            val actual = sha256Hex(file)
            if (!actual.equals(expected, ignoreCase = true)) {
                return Result.failure(
                    AsrException(AsrError.ModelIntegrityFailed(relativePath, "SHA-256 mismatch")),
                )
            }
        }
        return Result.success(Unit)
    }

    fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(16 * 1024)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun isUnsafeRelativePath(path: String): Boolean {
        if (path.isBlank() || path.startsWith("/") || path.startsWith("\\")) return true
        return path.split('/', '\\').any { it == ".." || it.isEmpty() }
    }
}
