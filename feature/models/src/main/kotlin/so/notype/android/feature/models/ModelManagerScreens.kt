package so.notype.android.feature.models

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import so.notype.android.core.common.LanguageMode
import so.notype.android.core.designsystem.NotypeSectionCard
import so.notype.android.core.designsystem.NotypeStatusBadge

@Composable
fun ModelManagerScreen(
    isOfflineOnlyFlavor: Boolean,
    deviceRamMb: Long,
    supportedAbis: List<String>,
    onBack: () -> Unit,
) {
    val profile = DeviceCapabilityMatcher.classifyProfile(deviceRamMb, supportedAbis)

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Model Manager",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )

            NotypeSectionCard(title = "Device Capability Profile") {
                Text(
                    text = "Detected profile: ${profile.displayName}\n" +
                        "RAM: ~${deviceRamMb} MB · ABIs: ${supportedAbis.joinToString(", ")}\n" +
                        "Mode: ${if (isOfflineOnlyFlavor) "Local SAF import only (no INTERNET)" else "Verified HTTPS download or local SAF import"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            ModelCatalogue.entries.forEach { pack ->
                val approxMb = pack.approximateDiskBytes / (1024L * 1024L)
                val langs = pack.languages.joinToString(", ") { it.displayName }
                val compat = DeviceCapabilityMatcher.isCompatible(pack, profile, supportedAbis)

                NotypeSectionCard(title = pack.displayName) {
                    NotypeStatusBadge(
                        label = if (pack.hasVerifiedChecksums) "CHECKSUM VERIFIED" else "CHECKSUM PENDING",
                    )
                    Text(
                        text = "Languages: $langs · Default script: ${pack.defaultScript.displayName}\n" +
                            "Approx. size: ~$approxMb MB · Peak RAM: ${pack.estimatedRamMb?.let { "$it MB" } ?: "UNKNOWN"}\n" +
                            "Code-switching: ${if (pack.supportsCodeSwitching) "Supported (accuracy UNKNOWN)" else "Monolingual"}\n" +
                            "Benchmarks: ${pack.benchmarkStatus}\n" +
                            "License: ${pack.license.name} (${pack.license.attribution})\n" +
                            "Device match: ${if (compat) "Compatible (${pack.recommendedProfile.displayName}+)" else "Heavy for this profile"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (pack.hasVerifiedChecksums) {
                            "Ready to install with SHA-256 verification."
                        } else {
                            "Install disabled until pinned release URL and SHA-256 checksums are verified " +
                                "(fail-closed integrity policy)."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Back")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanguagesScreen(
    selectedLanguage: LanguageMode,
    onSelectLanguage: (LanguageMode) -> Unit,
    onOpenModels: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Languages & Scripts",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )

            NotypeSectionCard(title = "Primary Dictation Language") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LanguageMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedLanguage == mode,
                            onClick = { onSelectLanguage(mode) },
                            label = { Text(mode.displayName) },
                        )
                    }
                }
                Text(
                    text = "Hindi defaults to Devanagari, Gujarati defaults to Gujarati script, " +
                        "and Hinglish defaults to Mixed (Auto). Scripts are never silently stripped.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            ModelCatalogue.modelsForLanguage(selectedLanguage).forEach { pack ->
                NotypeSectionCard(title = pack.displayName) {
                    Text(
                        text = "License: ${pack.license.spdxId} · Benchmarks: ${pack.benchmarkStatus}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenModels,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Open Model Manager")
            }

            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Back")
            }
        }
    }
}
