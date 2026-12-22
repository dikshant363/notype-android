package so.notype.android.feature.models

import java.io.File

/**
 * `offlineOnly`-flavor transport stub with ZERO networking code or HTTP imports.
 * Models in this flavor are imported exclusively from local storage via Android SAF.
 */
object ModelPackTransport {
    const val SUPPORTS_IN_APP_DOWNLOAD: Boolean = false

    suspend fun downloadToFile(
        url: String,
        partFile: File,
        onProgressPercent: (Int) -> Unit = {},
    ): Result<File> = Result.failure(
        UnsupportedOperationException("In-app downloads are disabled in the offlineOnly build flavor."),
    )
}
