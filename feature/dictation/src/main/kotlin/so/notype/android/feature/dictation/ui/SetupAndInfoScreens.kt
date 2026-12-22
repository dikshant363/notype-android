package so.notype.android.feature.dictation.ui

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
import androidx.compose.material3.Button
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
import so.notype.android.feature.dictation.AppEnvironmentInfo
import so.notype.android.feature.dictation.DictationUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    state: DictationUiState,
    env: AppEnvironmentInfo,
    onSelectLanguage: (LanguageMode) -> Unit,
    onContinue: () -> Unit,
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
                text = "Welcome to NoType",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = "Private, strictly offline voice dictation for Android. Your voice and text stay on your device.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            NotypeSectionCard(title = "Choose Your Default Language") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LanguageMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.selectedLanguage == mode,
                            onClick = { onSelectLanguage(mode) },
                            label = { Text(mode.displayName) },
                        )
                    }
                }
                Text(
                    text = "Default script: ${state.selectedLanguage.defaultScript.displayName}. " +
                        "Devanagari and Gujarati are preserved natively.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            NotypeSectionCard(title = "Offline Privacy Promise") {
                Text(
                    text = if (env.isOfflineOnlyFlavor) {
                        "This offline-only build omits the INTERNET permission completely. " +
                            "Speech models will be imported locally from your device."
                    } else {
                        "No cloud transcription, no API keys, no analytics, and no ads. " +
                            "Internet access is reserved only for model packs you explicitly choose to download (Phase 9)."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Continue")
            }
        }
    }
}

@Composable
fun OfflineReadinessScreen(
    state: DictationUiState,
    env: AppEnvironmentInfo,
    onRequestMicPermission: () -> Unit,
    onOpenDictation: () -> Unit,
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
                text = "Offline Readiness",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )

            NotypeStatusBadge(
                label = if (state.isOfflineReady) "READY OFFLINE" else "SETUP REQUIRED",
            )

            NotypeSectionCard(title = "Speech Engine") {
                Text(
                    text = "sherpa-onnx v2.0.4 (Apache-2.0) — bundled locally, zero network code.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            NotypeSectionCard(title = "Microphone Permission") {
                Text(
                    text = if (state.hasMicrophonePermission) {
                        "Granted. Recording starts only when you explicitly tap the mic button."
                    } else {
                        "Not granted yet. Required to capture speech on-device."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!state.hasMicrophonePermission) {
                    OutlinedButton(onClick = onRequestMicPermission) {
                        Text("Allow Microphone Access")
                    }
                }
            }

            NotypeSectionCard(title = "Verified Speech Model") {
                Text(
                    text = if (state.modelInstalled) {
                        "Installed: ${state.activeModelLabel ?: "Verified local model"}"
                    } else {
                        "NOT INSTALLED — Separate downloadable/importable model packs arrive in Phase 9. " +
                            "NoType will never fall back to a cloud service or fake a transcript."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            NotypeSectionCard(title = "Network Boundary") {
                Text(
                    text = if (env.isOfflineOnlyFlavor) {
                        "Flavor: offlineOnly — INTERNET permission is absent from this APK."
                    } else {
                        "Flavor: standard — INTERNET is isolated for future model-pack downloads only."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Button(
                onClick = onOpenDictation,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Open Dictation")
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

@Composable
fun AboutLicensesScreen(
    env: AppEnvironmentInfo,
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
                text = "About & Licenses",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )

            NotypeSectionCard(title = "NoType Android") {
                Text(
                    text = "Version ${env.appVersionName} (${env.flavorName})\n" +
                        "MIT License — Copyright (c) 2026 Nishant Tiwari; Copyright (c) 2026 Zach Latta.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            NotypeSectionCard(title = "Core Open-Source Components") {
                Text(
                    text = "• sherpa-onnx 2.0.4 — Apache License 2.0 (includes ONNX Runtime, MIT)\n" +
                        "• AndroidX & Jetpack Compose — Apache License 2.0\n" +
                        "• Kotlin & kotlinx-coroutines — Apache License 2.0\n" +
                        "• JUnit 4 (tests only) — Eclipse Public License 1.0",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            NotypeSectionCard(title = "Repository Notice References") {
                Text(
                    text = "Bundled upstream repository font notices (Special Elite: Apache 2.0; " +
                        "EB Garamond & Figtree: SIL OFL 1.1) and future model-pack licenses are tracked " +
                        "in THIRD_PARTY_NOTICES.md.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
