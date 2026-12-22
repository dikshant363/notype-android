package so.notype.android.feature.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import so.notype.android.core.asr.ModelFileVerifier
import so.notype.android.core.asr.ModelKind
import so.notype.android.core.common.DeviceProfile
import so.notype.android.core.common.LanguageMode
import so.notype.android.core.common.ScriptMode
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ModelInstallPipelineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun validArchiveInstallsAtomicallyAndReportsInstalledFromDisk() {
        val root = tempFolder.newFolder("models")
        val tokensBytes = "a 0\nb 1\n".toByteArray()
        val modelBytes = byteArrayOf(10, 20, 30, 40)

        val zipFile = File(tempFolder.root, "pack.zip")
        ZipOutputStream(zipFile.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("tokens.txt"))
            zip.write(tokensBytes)
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("model.int8.onnx"))
            zip.write(modelBytes)
            zip.closeEntry()
        }

        val archiveHash = ModelFileVerifier.sha256Hex(zipFile)
        val tokensHash = sha256(tokensBytes)
        val modelHash = sha256(modelBytes)

        val descriptor = descriptorWith(archiveHash, tokensHash, modelHash)
        val pipeline = ModelInstallPipeline(root, freeSpaceProvider = { 10_000_000L })

        assertFalse(pipeline.isInstalledOnDisk(descriptor))
        val installed = pipeline.installVerifiedZipArchive(descriptor, zipFile, archiveHash)
        assertTrue(installed.isSuccess)
        assertTrue(pipeline.isInstalledOnDisk(descriptor))
        assertTrue(pipeline.installedDiskBytes(descriptor.modelId) > 0L)

        assertTrue(pipeline.removeModel(descriptor.modelId))
        assertFalse(pipeline.isInstalledOnDisk(descriptor))
    }

    @Test
    fun rejectsMissingChecksumsAndLowStorageAndBadHash() {
        val root = tempFolder.newFolder("models-fail")
        val zipFile = File(tempFolder.root, "bad.zip").apply { writeBytes(byteArrayOf(1, 2, 3)) }

        val noHashDescriptor = descriptorWith(null, null, null)
        val pipeline = ModelInstallPipeline(root, freeSpaceProvider = { 1_000_000L })
        val missingRes = pipeline.installVerifiedZipArchive(noHashDescriptor, zipFile, "")
        assertEquals(ModelInstallError.ChecksumsMissing, (missingRes.exceptionOrNull() as? ModelInstallException)?.error)

        val validDesc = descriptorWith("a".repeat(64), "b".repeat(64), "c".repeat(64))
        val lowSpace = ModelInstallPipeline(root, freeSpaceProvider = { 2L })
        val spaceRes = lowSpace.installVerifiedZipArchive(validDesc, zipFile, "a".repeat(64))
        assertTrue((spaceRes.exceptionOrNull() as? ModelInstallException)?.error is ModelInstallError.InsufficientStorage)

        val mismatchRes = pipeline.installVerifiedZipArchive(validDesc, zipFile, "a".repeat(64))
        assertTrue((mismatchRes.exceptionOrNull() as? ModelInstallException)?.error is ModelInstallError.IntegrityFailed)
        assertFalse(pipeline.isInstalledOnDisk(validDesc))
    }

    private fun descriptorWith(archiveHash: String?, tokensHash: String?, modelHash: String?) = ModelPackDescriptor(
        modelId = "test-model",
        displayName = "Test Model",
        version = "1.0.0",
        kind = ModelKind.DOLPHIN_CTC,
        languages = setOf(LanguageMode.HI_EN),
        defaultScript = ScriptMode.MIXED_AUTO,
        supportsCodeSwitching = true,
        recommendedProfile = DeviceProfile.LOW_MEMORY,
        approximateDiskBytes = 100L,
        archiveSha256 = archiveHash,
        files = listOf(
            ModelFileExpectation("tokens.txt", tokensHash),
            ModelFileExpectation("model.int8.onnx", modelHash),
        ),
        license = ModelLicenseInfo("MIT", "MIT License", "Test"),
    )

    private fun sha256(bytes: ByteArray): String {
        val f = File.createTempFile("hash", ".tmp", tempFolder.root)
        f.writeBytes(bytes)
        return ModelFileVerifier.sha256Hex(f)
    }
}
