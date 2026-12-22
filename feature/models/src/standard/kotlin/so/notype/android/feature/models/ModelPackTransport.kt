package so.notype.android.feature.models

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/**
 * `standard`-flavor HTTPS downloader isolated strictly to `:feature:models`.
 *
 * Uses stdlib `HttpsURLConnection` (zero OkHttp/Retrofit dependencies), rejects
 * non-HTTPS URLs, streams to a temporary `.part` file, reports progress, supports
 * coroutine cancellation, and deletes partial files on any failure or cancel.
 */
object ModelPackTransport {
    const val SUPPORTS_IN_APP_DOWNLOAD: Boolean = true

    suspend fun downloadToFile(
        url: String,
        partFile: File,
        onProgressPercent: (Int) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!url.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("Only HTTPS model URLs are allowed"))
        }
        partFile.parentFile?.mkdirs()
        var connection: HttpsURLConnection? = null
        try {
            connection = (URL(url).openConnection() as? HttpsURLConnection)
                ?: return@withContext Result.failure(IllegalArgumentException("Expected HTTPS connection"))
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.instanceFollowRedirects = true
            connection.requestMethod = "GET"

            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("HTTP $code downloading model pack"))
            }

            val total = connection.contentLengthLong
            var downloaded = 0L
            val buffer = ByteArray(16 * 1024)

            connection.inputStream.use { input ->
                partFile.outputStream().use { output ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0L) {
                            onProgressPercent(((downloaded * 100L) / total).toInt().coerceIn(0, 100))
                        }
                    }
                }
            }
            Result.success(partFile)
        } catch (e: Throwable) {
            partFile.delete()
            if (e is kotlinx.coroutines.CancellationException) throw e
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }
}
