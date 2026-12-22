package so.notype.android.feature.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class SafeArchiveExtractorTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun extractsValidZipCleanly() {
        val bytes = buildZip(
            "tokens.txt" to "a 0\nb 1\n".toByteArray(),
            "model.int8.onnx" to byteArrayOf(1, 2, 3, 4),
        )
        val dest = tempFolder.newFolder("valid")
        val result = SafeArchiveExtractor.extractZip(bytes.inputStream(), dest)
        assertTrue(result.isSuccess)
        assertTrue(File(dest, "tokens.txt").isFile)
        assertTrue(File(dest, "model.int8.onnx").isFile)
    }

    @Test
    fun rejectsZipSlipPathTraversal() {
        val bytes = buildZip("../evil.txt" to "boom".toByteArray())
        val dest = tempFolder.newFolder("slip")
        val result = SafeArchiveExtractor.extractZip(bytes.inputStream(), dest)
        val error = (result.exceptionOrNull() as? ArchiveExtractionException)?.error
        assertTrue(error is ArchiveError.PathTraversal)
        assertEquals(false, File(dest.parentFile, "evil.txt").exists())
    }

    @Test
    fun rejectsAbsolutePathEntry() {
        val bytes = buildZip("/etc/passwd" to "x".toByteArray())
        val dest = tempFolder.newFolder("abs")
        val result = SafeArchiveExtractor.extractZip(bytes.inputStream(), dest)
        val error = (result.exceptionOrNull() as? ArchiveExtractionException)?.error
        assertTrue(error is ArchiveError.PathTraversal)
    }

    @Test
    fun rejectsExcessiveEntriesAndBytes() {
        val many = buildZip(
            "a.txt" to byteArrayOf(1),
            "b.txt" to byteArrayOf(2),
            "c.txt" to byteArrayOf(3),
        )
        val dest1 = tempFolder.newFolder("many")
        val r1 = SafeArchiveExtractor.extractZip(many.inputStream(), dest1, maxEntries = 2)
        assertEquals(ArchiveError.TooManyEntries, (r1.exceptionOrNull() as? ArchiveExtractionException)?.error)

        val big = buildZip("big.bin" to ByteArray(64) { 7 })
        val dest2 = tempFolder.newFolder("big")
        val r2 = SafeArchiveExtractor.extractZip(big.inputStream(), dest2, maxExtractedBytes = 32L)
        assertEquals(ArchiveError.SizeLimitExceeded, (r2.exceptionOrNull() as? ArchiveExtractionException)?.error)
    }

    private fun buildZip(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            for ((name, data) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(data)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }
}
