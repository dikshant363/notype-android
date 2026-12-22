package so.notype.android.feature.models

import so.notype.android.core.asr.ModelKind
import so.notype.android.core.common.DeviceProfile
import so.notype.android.core.common.LanguageMode
import so.notype.android.core.common.ScriptMode

data class ModelLicenseInfo(
    val spdxId: String,
    val name: String,
    val attribution: String,
)

data class ModelFileExpectation(
    val relativePath: String,
    val sha256: String?,
)

/**
 * Curated offline model pack descriptor.
 *
 * Honesty & fail-closed security:
 * - [downloadUrl] and [archiveSha256] remain `null` until exact release tags & hashes
 *   are verified from upstream archives. [ModelInstallPipeline] refuses to install
 *   any pack whose expected SHA-256 checksums are missing.
 * - Unmeasured accuracy, RTF, and peak RAM stay `null` (`UNKNOWN`).
 */
data class ModelPackDescriptor(
    val modelId: String,
    val displayName: String,
    val version: String,
    val kind: ModelKind,
    val languages: Set<LanguageMode>,
    val defaultScript: ScriptMode,
    val supportsCodeSwitching: Boolean,
    val recommendedProfile: DeviceProfile,
    val approximateDiskBytes: Long,
    val estimatedRamMb: Int? = null,
    val downloadUrl: String? = null,
    val archiveSha256: String? = null,
    val files: List<ModelFileExpectation>,
    val license: ModelLicenseInfo,
    val supportedAbis: Set<String> = setOf("arm64-v8a", "x86_64"),
    val benchmarkStatus: String = "UNKNOWN",
) {
    val hasVerifiedChecksums: Boolean
        get() = !archiveSha256.isNullOrBlank() &&
            files.isNotEmpty() &&
            files.all { !it.sha256.isNullOrBlank() }
}

sealed interface ModelInstallState {
    data object Available : ModelInstallState
    data object ChecksumPending : ModelInstallState
    data object CheckingSpace : ModelInstallState
    data class Downloading(val percent: Int) : ModelInstallState
    data object Verifying : ModelInstallState
    data object Extracting : ModelInstallState
    data class Installed(val diskBytes: Long) : ModelInstallState
    data class Failed(val reason: String) : ModelInstallState
}

object ModelCatalogue {
    private const val MB = 1024L * 1024L

    val entries: List<ModelPackDescriptor> = listOf(
        ModelPackDescriptor(
            modelId = "indicconformer-hi-large-int8",
            displayName = "Hindi — IndicConformer Large (INT8)",
            version = "unpinned",
            kind = ModelKind.NEMO_CTC_INDIC_CONFORMER,
            languages = setOf(LanguageMode.HI),
            defaultScript = ScriptMode.DEVANAGARI,
            supportsCodeSwitching = false,
            recommendedProfile = DeviceProfile.BALANCED,
            approximateDiskBytes = 160L * MB,
            files = listOf(
                ModelFileExpectation("model.int8.onnx", null),
                ModelFileExpectation("tokens.txt", null),
            ),
            license = ModelLicenseInfo("MIT", "MIT License", "AI4Bharat (IIT Madras)"),
        ),
        ModelPackDescriptor(
            modelId = "indicconformer-gu-large-int8",
            displayName = "Gujarati — IndicConformer Large (INT8)",
            version = "unpinned",
            kind = ModelKind.NEMO_CTC_INDIC_CONFORMER,
            languages = setOf(LanguageMode.GU),
            defaultScript = ScriptMode.GUJARATI,
            supportsCodeSwitching = false,
            recommendedProfile = DeviceProfile.BALANCED,
            approximateDiskBytes = 160L * MB,
            files = listOf(
                ModelFileExpectation("model.int8.onnx", null),
                ModelFileExpectation("tokens.txt", null),
            ),
            license = ModelLicenseInfo("MIT", "MIT License", "AI4Bharat (IIT Madras)"),
        ),
        ModelPackDescriptor(
            modelId = "dolphin-base-ctc-multi-int8",
            displayName = "Multilingual Indic — Dolphin Base (INT8)",
            version = "unpinned",
            kind = ModelKind.DOLPHIN_CTC,
            languages = setOf(LanguageMode.EN, LanguageMode.HI, LanguageMode.GU, LanguageMode.HI_EN),
            defaultScript = ScriptMode.MIXED_AUTO,
            supportsCodeSwitching = true,
            recommendedProfile = DeviceProfile.LOW_MEMORY,
            approximateDiskBytes = 115L * MB,
            files = listOf(
                ModelFileExpectation("model.int8.onnx", null),
                ModelFileExpectation("tokens.txt", null),
            ),
            license = ModelLicenseInfo("Apache-2.0", "Apache License 2.0", "DataoceanAI / Tsinghua University"),
        ),
        ModelPackDescriptor(
            modelId = "whisper-small-multi-int8",
            displayName = "Multilingual / Hinglish — Whisper Small (INT8)",
            version = "unpinned",
            kind = ModelKind.WHISPER_ONNX,
            languages = setOf(LanguageMode.EN, LanguageMode.HI, LanguageMode.GU, LanguageMode.HI_EN),
            defaultScript = ScriptMode.MIXED_AUTO,
            supportsCodeSwitching = true,
            recommendedProfile = DeviceProfile.HIGH_PERFORMANCE,
            approximateDiskBytes = 260L * MB,
            files = listOf(
                ModelFileExpectation("encoder.int8.onnx", null),
                ModelFileExpectation("decoder.int8.onnx", null),
                ModelFileExpectation("tokens.txt", null),
            ),
            license = ModelLicenseInfo("MIT", "MIT License", "OpenAI Whisper (sherpa-onnx ONNX export)"),
        ),
    )

    fun modelsForLanguage(languageMode: LanguageMode): List<ModelPackDescriptor> =
        entries.filter { languageMode in it.languages }
}

object DeviceCapabilityMatcher {
    const val LOW_MEMORY_THRESHOLD_MB = 4_500L
    const val HIGH_MEMORY_THRESHOLD_MB = 10_000L

    fun classifyProfile(totalRamMb: Long, supportedAbis: Collection<String>): DeviceProfile {
        val hasArm64OrX86_64 = supportedAbis.any { it == "arm64-v8a" || it == "x86_64" }
        return when {
            !hasArm64OrX86_64 || totalRamMb <= LOW_MEMORY_THRESHOLD_MB -> DeviceProfile.LOW_MEMORY
            totalRamMb >= HIGH_MEMORY_THRESHOLD_MB -> DeviceProfile.HIGH_PERFORMANCE
            else -> DeviceProfile.BALANCED
        }
    }

    fun isCompatible(model: ModelPackDescriptor, deviceProfile: DeviceProfile, supportedAbis: Collection<String>): Boolean {
        val abiMatch = supportedAbis.any { it in model.supportedAbis }
        return abiMatch && model.recommendedProfile.ordinal <= deviceProfile.ordinal
    }
}
