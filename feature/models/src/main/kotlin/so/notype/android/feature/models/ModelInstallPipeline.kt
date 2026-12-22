package so.notype.android.feature.models

import so.notype.android.core.asr.ModelFileVerifier
import java.io.File

sealed interface ModelInstallError {
    data object ChecksumsMissing : ModelInstallError
    data class InsufficientStorage(val requiredBytes: Long, val availableBytes: Long) : ModelInstallError
    data class IntegrityFailed(val reason: String) : ModelInstallError
    data class ArchiveFailed(val reason: String) : ModelInstallError
    data object AtomicPromoteFailed : ModelInstallError
}

class ModelInstallException(val error: ModelInstallError, cause: Throwable? = null) :
    Exception(error.toString(), cause)

/**
 * Atomic, fail-closed installer managing model packs under `modelsRoot/<modelId>/<version>/`.
 *
 * Never promotes unverified files and always cleans `.part`/`.staging` directories on error.
 */
class ModelInstallPipeline(
    private val modelsRootDir: File,
    private val freeSpaceProvider: (File) -> Long = { dir ->
        if (dir.exists()) dir.usableSpace else dir.parentFile?.usableSpace ?: 0L
    },
) {
    fun requiredHeadroomBytes(archiveBytes: Long): Long =
        ((archiveBytes.coerceAtLeast(0L)).toDouble() * HEADROOM_MULTIPLIER).toLong()

    fun hasSufficientStorage(archiveBytes: Long): Boolean {
        val required = requiredHeadroomBytes(archiveBytes)
        val available = freeSpaceProvider(modelsRootDir)
        return available >= required
    }

    fun installVerifiedZipArchive(
        descriptor: ModelPackDescriptor,
        archiveFile: File,
        expectedArchiveSha256: String,
    ): Result<File> {
        val expectedArchive = expectedArchiveSha256.trim().lowercase()
        if (!HEX_64.matches(expectedArchive) || descriptor.files.isEmpty() || descriptor.files.any { it.sha256.isNullOrBlank() }) {
            return Result.failure(ModelInstallException(ModelInstallError.ChecksumsMissing))
        }

        if (!archiveFile.exists() || !archiveFile.isFile) {
            return Result.failure(ModelInstallException(ModelInstallError.IntegrityFailed("Archive missing")))
        }

        val archiveBytes = archiveFile.length()
        val required = requiredHeadroomBytes(archiveBytes)
        val available = freeSpaceProvider(modelsRootDir)
        if (available < required) {
            return Result.failure(ModelInstallException(ModelInstallError.InsufficientStorage(required, available)))
        }

        val actualArchiveSha = ModelFileVerifier.sha256Hex(archiveFile)
        if (!actualArchiveSha.equals(expectedArchive, ignoreCase = true)) {
            return Result.failure(ModelInstallException(ModelInstallError.IntegrityFailed("Archive SHA-256 mismatch")))
        }

        val modelParent = File(modelsRootDir, descriptor.modelId)
        val stagingDir = File(modelParent, ".staging-${descriptor.version}")
        val targetDir = File(modelParent, descriptor.version)
        val backupDir = File(modelParent, ".backup-${descriptor.version}")
        stagingDir.deleteRecursively()

        return try {
            val extractResult = archiveFile.inputStream().use { input ->
                SafeArchiveExtractor.extractZip(input, stagingDir)
            }
            if (extractResult.isFailure) {
                stagingDir.deleteRecursively()
                return Result.failure(
                    ModelInstallException(
                        ModelInstallError.ArchiveFailed(extractResult.exceptionOrNull()?.message ?: "extract failed"),
                        extractResult.exceptionOrNull(),
                    ),
                )
            }

            val expectedMap = descriptor.files.associate { it.relativePath to it.sha256!! }
            val verifyFiles = ModelFileVerifier.verifyDirectory(
                modelDir = stagingDir,
                requiredRelativePaths = expectedMap.keys,
                expectedSha256ByFile = expectedMap,
            )
            if (verifyFiles.isFailure) {
                stagingDir.deleteRecursively()
                return Result.failure(
                    ModelInstallException(
                        ModelInstallError.IntegrityFailed(verifyFiles.exceptionOrNull()?.message ?: "file verify failed"),
                        verifyFiles.exceptionOrNull(),
                    ),
                )
            }

            backupDir.deleteRecursively()
            if (targetDir.exists() && !targetDir.renameTo(backupDir)) {
                stagingDir.deleteRecursively()
                return Result.failure(ModelInstallException(ModelInstallError.AtomicPromoteFailed))
            }
            if (!stagingDir.renameTo(targetDir)) {
                if (backupDir.exists()) backupDir.renameTo(targetDir)
                stagingDir.deleteRecursively()
                return Result.failure(ModelInstallException(ModelInstallError.AtomicPromoteFailed))
            }
            backupDir.deleteRecursively()
            Result.success(targetDir)
        } catch (e: Throwable) {
            stagingDir.deleteRecursively()
            Result.failure(ModelInstallException(ModelInstallError.ArchiveFailed(e.message ?: "install error"), e))
        }
    }

    fun isInstalledOnDisk(descriptor: ModelPackDescriptor): Boolean {
        val targetDir = File(File(modelsRootDir, descriptor.modelId), descriptor.version)
        if (!targetDir.isDirectory) return false
        return descriptor.files.all { expectation ->
            File(targetDir, expectation.relativePath).isFile
        }
    }

    fun installedDiskBytes(modelId: String): Long {
        val dir = File(modelsRootDir, modelId)
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun removeModel(modelId: String): Boolean {
        val dir = File(modelsRootDir, modelId)
        return !dir.exists() || dir.deleteRecursively()
    }

    companion object {
        const val HEADROOM_MULTIPLIER = 2.2
        private val HEX_64 = Regex("^[0-9a-fA-F]{64}$")
    }
}
