package so.notype.android.feature.vocabulary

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import so.notype.android.core.designsystem.NotypeSectionCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VocabularyScreen(
    repository: VocabularyRepository,
    onExportJson: (String) -> Unit,
    onBack: () -> Unit,
) {
    val state by repository.state.collectAsStateWithLifecycle()
    var preferredText by remember { mutableStateOf("") }
    var spokenVariant by remember { mutableStateOf("") }
    var pronunciationHint by remember { mutableStateOf("") }
    var selectedLang by remember { mutableStateOf("*") }
    var caseSensitive by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val langOptions = listOf("*" to "All", "en" to "English", "hi" to "Hindi", "gu" to "Gujarati", "hi-en" to "Hinglish")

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
                text = "Custom Vocabulary",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = "Corrections apply only to words you actually speak — NoType never invents unspoken terms. " +
                    "Note: storage persists in memory until Phase 11 Room migration.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            NotypeSectionCard(title = "Dictionaries") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.dictionaries.forEach { dict ->
                        FilterChip(
                            selected = state.activeDictionaryId == dict.id,
                            onClick = { repository.selectDictionary(dict.id) },
                            label = { Text(dict.name) },
                        )
                    }
                }
            }

            NotypeSectionCard(title = "Add Term") {
                OutlinedTextField(
                    value = preferredText,
                    onValueChange = { preferredText = it },
                    label = { Text("Preferred spelling") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = spokenVariant,
                    onValueChange = { spokenVariant = it },
                    label = { Text("Often misheard as (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = pronunciationHint,
                    onValueChange = { pronunciationHint = it },
                    label = { Text("Pronunciation hint (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    langOptions.forEach { (code, label) ->
                        FilterChip(
                            selected = selectedLang == code,
                            onClick = { selectedLang = code },
                            label = { Text(label) },
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Case sensitive", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = caseSensitive, onCheckedChange = { caseSensitive = it })
                }
                Button(
                    onClick = {
                        val ok = repository.addEntry(
                            preferredText = preferredText,
                            spokenVariant = spokenVariant.takeIf { it.isNotBlank() },
                            languageCode = selectedLang,
                            caseSensitive = caseSensitive,
                            pronunciationHint = pronunciationHint.takeIf { it.isNotBlank() },
                        )
                        if (ok) {
                            preferredText = ""
                            spokenVariant = ""
                            pronunciationHint = ""
                            statusMessage = "Term added."
                        } else {
                            statusMessage = "Enter a valid preferred spelling."
                        }
                    },
                    enabled = preferredText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Add Term")
                }
                statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            NotypeSectionCard(title = "Terms (${state.activeEntries.size})") {
                if (state.activeEntries.isEmpty()) {
                    Text(
                        text = "No custom vocabulary terms yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    state.activeEntries.forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.preferredText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                val meta = buildString {
                                    if (!entry.spokenVariant.isNullOrBlank()) {
                                        append("From: ${entry.spokenVariant} · ")
                                    }
                                    append("Lang: ${entry.languageCode}")
                                    if (entry.caseSensitive) append(" · Case-sensitive")
                                }
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = { repository.removeEntry(entry.id) }) {
                                Text("Remove")
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = { onExportJson(VocabularyCodec.exportJson(state.activeEntries)) },
                    enabled = state.activeEntries.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Copy Export JSON")
                }
                OutlinedButton(
                    onClick = {
                        repository.deleteAll()
                        statusMessage = "All vocabulary cleared."
                    },
                    enabled = state.entries.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Delete All")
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
