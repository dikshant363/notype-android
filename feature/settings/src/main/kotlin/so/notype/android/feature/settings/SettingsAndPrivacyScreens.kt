package so.notype.android.feature.settings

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import so.notype.android.core.common.CleanupMode
import so.notype.android.core.common.LanguageMode
import so.notype.android.core.database.NotypePreferencesStore
import so.notype.android.core.database.RetentionPolicy
import so.notype.android.core.database.UserPreferences
import so.notype.android.core.designsystem.NotypeSectionCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferencesStore: NotypePreferencesStore,
    onOpenPrivacy: () -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val prefs by preferencesStore.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())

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
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )

            NotypeSectionCard(title = "Default Language") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LanguageMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.languageMode == mode,
                            onClick = { scope.launch { preferencesStore.setLanguageMode(mode) } },
                            label = { Text(mode.displayName) },
                        )
                    }
                }
            }

            NotypeSectionCard(title = "Text Processing") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Preserve exact wording", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = prefs.cleanupMode == CleanupMode.PRESERVE_EXACT_WORDING,
                        onCheckedChange = { exact ->
                            scope.launch {
                                preferencesStore.setCleanupMode(
                                    if (exact) CleanupMode.PRESERVE_EXACT_WORDING else CleanupMode.CLEANUP,
                                )
                            }
                        },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Remove hesitation fillers (um/uh)", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = prefs.removeFillers,
                        onCheckedChange = { enabled ->
                            scope.launch { preferencesStore.setRemoveFillers(enabled) }
                        },
                    )
                }
                Text(
                    text = "Optional local LLM (llama.cpp): not bundled / disabled by default.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            NotypeSectionCard(title = "History Retention") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RetentionPolicy.entries.forEach { policy ->
                        FilterChip(
                            selected = prefs.retentionPolicy == policy,
                            onClick = { scope.launch { preferencesStore.setRetentionPolicy(policy) } },
                            label = { Text(policy.displayName) },
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenPrivacy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Privacy & Data Controls")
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
fun PrivacyScreen(
    isOfflineOnlyFlavor: Boolean,
    onDeleteAllHistory: () -> Unit,
    onDeleteAllVocabulary: () -> Unit,
    onResetAllData: () -> Unit,
    onBack: () -> Unit,
) {
    var status by remember { mutableStateOf<String?>(null) }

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
                text = "Privacy & Data",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )

            NotypeSectionCard(title = "Strict Offline Guarantee") {
                Text(
                    text = "• Zero cloud transcription, zero remote LLM, zero API keys.\n" +
                        "• Zero analytics, zero ads, zero telemetry, zero crash uploads.\n" +
                        "• Android cloud Auto Backup disabled (allowBackup=false).\n" +
                        "• Raw audio is discarded from RAM immediately after transcription.\n" +
                        "• Password/PIN/OTP fields never save history.\n" +
                        "• Build flavor: ${if (isOfflineOnlyFlavor) "offlineOnly (NO INTERNET permission)" else "standard (model download isolated)"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            NotypeSectionCard(title = "Delete Your Data") {
                OutlinedButton(
                    onClick = {
                        onDeleteAllHistory()
                        status = "All local transcript history deleted."
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Delete All History")
                }
                OutlinedButton(
                    onClick = {
                        onDeleteAllVocabulary()
                        status = "All custom vocabulary deleted."
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Delete All Vocabulary")
                }
                OutlinedButton(
                    onClick = {
                        onResetAllData()
                        status = "History, vocabulary, and preferences cleared."
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Reset All App Data")
                }
                status?.let {
                    Text(
                        text = it,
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
