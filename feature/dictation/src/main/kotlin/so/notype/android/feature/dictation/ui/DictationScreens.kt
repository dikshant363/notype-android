package so.notype.android.feature.dictation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import so.notype.android.core.common.CleanupMode
import so.notype.android.core.common.LanguageMode
import so.notype.android.core.designsystem.NotypeSectionCard
import so.notype.android.core.designsystem.NotypeStatusBadge
import so.notype.android.feature.dictation.AppEnvironmentInfo
import so.notype.android.feature.dictation.DictationUiState
import so.notype.android.feature.dictation.RecordingPhase
import java.util.Locale

@Composable
fun DashboardScreen(
    state: DictationUiState,
    env: AppEnvironmentInfo,
    onOpenDictation: () -> Unit,
    onOpenReadiness: () -> Unit,
    onOpenKeyboardSetup: () -> Unit,
    onOpenVocabulary: () -> Unit,
    onOpenModels: () -> Unit,
    onOpenLanguages: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTranscriptEdit: () -> Unit,
    onOpenAbout: () -> Unit,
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
                text = "NoType Android",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NotypeStatusBadge(label = if (env.isOfflineOnlyFlavor) "Offline-Only" else "Standard")
                NotypeStatusBadge(label = if (state.isOfflineReady) "Ready Offline" else "Setup Needed")
            }

            NotypeSectionCard(title = "Active Language") {
                Text(
                    text = "${state.selectedLanguage.displayName} (${state.selectedLanguage.code}) · " +
                        "${state.selectedScript.displayName}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (state.modelInstalled) {
                        "Model: ${state.activeModelLabel ?: "Installed"}"
                    } else {
                        "No speech model installed yet. Install a verified pack from Model Manager."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Button(
                onClick = onOpenDictation,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Start Dictation")
            }

            OutlinedButton(
                onClick = onOpenReadiness,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Offline Readiness")
            }

            OutlinedButton(
                onClick = onOpenKeyboardSetup,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Keyboard Setup")
            }

            OutlinedButton(
                onClick = onOpenVocabulary,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Custom Vocabulary")
            }

            OutlinedButton(
                onClick = onOpenModels,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Model Manager")
            }

            OutlinedButton(
                onClick = onOpenLanguages,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Languages & Scripts")
            }

            OutlinedButton(
                onClick = onOpenHistory,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("History & Search")
            }

            OutlinedButton(
                onClick = onOpenSettings,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Settings & Privacy")
            }

            OutlinedButton(
                onClick = onOpenTranscriptEdit,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (state.transcript.isBlank()) "Transcript Editor" else "Edit Last Transcript (${state.wordCount} words)",
                )
            }

            NotypeSectionCard(title = "Upcoming Modules") {
                Text(
                    text = "• Expanded Testing, Benchmarks & Optimization — Phase 12\n" +
                        "• Release Packaging & CI Hardening — Phase 13",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            TextButton(
                onClick = onOpenAbout,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text("About & Licenses")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DictationScreen(
    state: DictationUiState,
    onSelectLanguage: (LanguageMode) -> Unit,
    onToggleCleanupMode: () -> Unit,
    onStartOrStopClick: () -> Unit,
    onCancelClick: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onOpenTranscriptEdit: () -> Unit,
    onOpenReadiness: () -> Unit,
    onBack: () -> Unit,
) {
    val isRecording = state.phase is RecordingPhase.Recording
    val isTranscribing = state.phase is RecordingPhase.Transcribing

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
                text = "Dictation",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )

            NotypeSectionCard(title = "Language & Mode") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LanguageMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.selectedLanguage == mode,
                            onClick = { onSelectLanguage(mode) },
                            enabled = !isRecording && !isTranscribing,
                            label = { Text(mode.displayName) },
                        )
                    }
                }
                FilterChip(
                    selected = state.cleanupMode == CleanupMode.PRESERVE_EXACT_WORDING,
                    onClick = onToggleCleanupMode,
                    enabled = !isRecording && !isTranscribing,
                    label = {
                        Text(
                            if (state.cleanupMode == CleanupMode.PRESERVE_EXACT_WORDING) {
                                "Mode: Exact Wording"
                            } else {
                                "Mode: Cleanup (Phase 8)"
                            },
                        )
                    },
                )
            }

            NotypeSectionCard(title = formatPhaseTitle(state.phase, state.elapsedMs)) {
                WaveformIndicator(
                    level = state.liveLevel,
                    isRecording = isRecording,
                    elapsedMs = state.elapsedMs,
                )

                val statusText = when (val phase = state.phase) {
                    RecordingPhase.Idle -> "Tap Start Recording when you are ready to speak."
                    RecordingPhase.PermissionRequired ->
                        "Microphone permission is required. Audio never leaves this device."
                    RecordingPhase.ModelNotInstalled ->
                        "No verified offline speech model is installed yet. Model packs arrive in Phase 9."
                    RecordingPhase.Recording -> "Recording locally on-device. Tap Stop to transcribe."
                    RecordingPhase.Transcribing -> "Transcribing locally with sherpa-onnx…"
                    is RecordingPhase.Error -> phase.message
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite },
                )

                if (state.phase is RecordingPhase.PermissionRequired) {
                    OutlinedButton(onClick = onRequestMicPermission) {
                        Text("Allow Microphone")
                    }
                }
                if (state.phase is RecordingPhase.ModelNotInstalled) {
                    OutlinedButton(onClick = onOpenReadiness) {
                        Text("Check Offline Readiness")
                    }
                }
            }

            Button(
                onClick = onStartOrStopClick,
                enabled = !isTranscribing,
                colors = if (isRecording) {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    when {
                        isRecording -> "Stop & Transcribe"
                        isTranscribing -> "Transcribing…"
                        else -> "Start Recording"
                    },
                )
            }

            if (isRecording || isTranscribing) {
                OutlinedButton(
                    onClick = onCancelClick,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Cancel")
                }
            }

            if (state.transcript.isNotEmpty()) {
                NotypeSectionCard(title = "Transcript Preview") {
                    Text(
                        text = state.transcript,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TextButton(onClick = onOpenTranscriptEdit) {
                        Text("Edit or Copy Transcript")
                    }
                }
            }

            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Back to Dashboard")
            }
        }
    }
}

@Composable
fun TranscriptEditScreen(
    state: DictationUiState,
    onUpdateTranscript: (String) -> Unit,
    onCopyTranscript: (String) -> Unit,
    onClearTranscript: () -> Unit,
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
                text = "Transcript Editor",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )

            OutlinedTextField(
                value = state.transcript,
                onValueChange = onUpdateTranscript,
                label = { Text("Transcript (${state.selectedLanguage.displayName})") },
                placeholder = { Text("Dictated or manually entered text appears here.") },
                minLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = "${state.wordCount} words · ${state.transcript.length} characters",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = { onCopyTranscript(state.transcript) },
                    enabled = state.transcript.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Copy")
                }
                OutlinedButton(
                    onClick = onClearTranscript,
                    enabled = state.transcript.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Clear")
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

private fun formatPhaseTitle(phase: RecordingPhase, elapsedMs: Long): String = when (phase) {
    RecordingPhase.Recording -> {
        val totalSec = (elapsedMs / 1_000L).coerceAtLeast(0L)
        String.format(Locale.ROOT, "Recording · %02d:%02d", totalSec / 60L, totalSec % 60L)
    }
    RecordingPhase.Transcribing -> "Processing Locally"
    RecordingPhase.ModelNotInstalled -> "Model Required"
    RecordingPhase.PermissionRequired -> "Permission Needed"
    is RecordingPhase.Error -> "Status"
    RecordingPhase.Idle -> "Ready"
}
