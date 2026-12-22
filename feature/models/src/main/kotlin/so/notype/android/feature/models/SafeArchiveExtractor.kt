package so.notype.android.feature.models

import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

sealed interface ArchiveError {
    data class PathTraversal(val entryName: String) : ArchiveError
    data object TooManyEntries : ArchiveError
    data object SizeLimitExceeded : ArchiveError
    data class CorruptArchive(val reason: String) : ArchiveError
}

class ArchiveExtractionException(val error: ArchiveError, cause: Throwable? = null) :
    Exception(error.toString(), cause)

/**
 * Zip-Slip and decompression-bomb safe extractor for offline model packs.
 */
object SafeArchiveExtractor {
    const val DEFAULT_MAX_ENTRIES = 256
    const val DEFAULT_MAX_EXTRACTED_BYTES = 2L * 1024L * 1024L * 1024L

    fun extractZip(
        inputStream: InputStream,
        destinationDir: File,
        maxEntries: Int = DEFAULT_MAX_ENTRIES,
        maxExtractedBytes: Long = DEFAULT_MAX_EXTRACTED_BYTES,
    ): Result<List<String>> {
        if (!destinationDir.exists() && !destinationDir.mkdirs()) {
            return Result.failure(ArchiveExtractionException(ArchiveError.CorruptArchive("Cannot create staging dir")))
        }

        val canonicalBase = destinationDir.canonicalFile
        val basePrefix = canonicalBase.path + File.separator
        val extractedPaths = mutableListOf<String>()
        var totalBytes = 0L
        var entryCount = 0
        val buffer = ByteArray(16 * 1024)

        return try {
            ZipInputStream(inputStream).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    entryCount += 1
                    if (entryCount > maxEntries) {
                        return Result.failure(ArchiveExtractionException(ArchiveError.TooManyEntries))
                    }

                    val name = entry.name
                    if (isUnsafeEntryName(name)) {
                        return Result.failure(ArchiveExtractionException(ArchiveError.PathTraversal(name)))
                    }

                    val target = File(canonicalBase, name).canonicalFile
                    if (target.path != canonicalBase.path && !target.path.startsWith(basePrefix)) {
                        return Result.failure(ArchiveExtractionException(ArchiveError.PathTraversal(name)))
                    }

                    if (entry.isDirectory) {
                        target.mkdirs()
                    } else {
                        target.parentFile?.mkdirs()
                        target.outputStream().use { out ->
                            while (true) {
                                val read = zip.read(buffer)
                                if (read <= 0) break
                                totalBytes += read
                                if (totalBytes > maxExtractedBytes) {
                                    return Result.failure(ArchiveExtractionException(ArchiveError.SizeLimitExceeded))
                                }
                                out.write(buffer, 0, read)
                            }
                        }
                        extractedPaths.add(target.relativeTo(canonicalBase).path.replace(File.separatorChar, '/'))
                    }
                    zip.closeEntry()
                }
            }
            Result.success(extractedPaths)
        } catch (e: Throwable) {
            Result.failure(ArchiveExtractionException(ArchiveError.CorruptArchive(e.message ?: "zip error"), e))
        }
    }

    private fun isUnsafeEntryName(name: String): Boolean {
        if (name.isBlank() || name.startsWith("/") || name.startsWith("\\")) return true
        if (name.contains('\u0000')) return true
        if (Regex("^[A-Za-z]:").containsMatchIn(name)) return true
        return name.split('/', '\\').any { it == ".." }
    }
}
