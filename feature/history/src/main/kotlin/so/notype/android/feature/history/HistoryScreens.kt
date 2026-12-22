package so.notype.android.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import so.notype.android.core.database.TranscriptHistoryDao
import so.notype.android.core.designsystem.NotypeSectionCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryAndSearchScreen(
    historyDao: TranscriptHistoryDao,
    onCopyText: (String) -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    val itemsFlow = remember(historyDao, query) {
        if (query.isBlank()) historyDao.observeAll() else historyDao.search(query.trim())
    }
    val items by itemsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val formatter = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }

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
                text = "History & Search",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search local transcripts") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (items.isEmpty()) {
                NotypeSectionCard(title = "No Saved Transcripts") {
                    Text(
                        text = "History stays strictly on this device in Room SQLite and never includes " +
                            "raw audio recordings or password-field text.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items.forEach { item ->
                    NotypeSectionCard(
                        title = "${item.languageMode} · ${formatter.format(Date(item.createdAtEpochMs))}",
                    ) {
                        Text(
                            text = item.finalTranscript,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onCopyText(item.finalTranscript) }) {
                                Text("Copy")
                            }
                            TextButton(onClick = { scope.launch { historyDao.deleteById(item.id) } }) {
                                Text("Delete")
                            }
                        }
                    }
                }
            }

            if (items.isNotEmpty()) {
                OutlinedButton(
                    onClick = { scope.launch { historyDao.deleteAll() } },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Delete All History")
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
