package so.notype.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import so.notype.android.core.common.LanguageMode
import so.notype.android.core.designsystem.NotypeSectionCard
import so.notype.android.core.designsystem.NotypeStatusBadge
import so.notype.android.core.designsystem.NotypeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NotypeTheme {
                FoundationScreen(flavor = BuildConfig.FLAVOR)
            }
        }
    }
}

@Composable
private fun FoundationScreen(flavor: String) {
    val isOfflineOnly = flavor == "offlineOnly"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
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
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NotypeStatusBadge(label = if (isOfflineOnly) "Offline-Only Flavor" else "Standard Flavor")
                NotypeStatusBadge(label = "Phase 3 Scaffold")
            }

            NotypeSectionCard(title = "Offline Status") {
                Text(
                    text = "Speech recognition engine and downloadable model packs are not yet integrated. " +
                        "No audio is recorded and no cloud service is used.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            NotypeSectionCard(title = "Planned Language Modes") {
                LanguageMode.entries.forEach { mode ->
                    Text(
                        text = "${mode.displayName} (${mode.code}) — default script: ${mode.defaultScript.displayName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            NotypeSectionCard(title = "Privacy Boundary") {
                Text(
                    text = if (isOfflineOnly) {
                        "This build omits the INTERNET permission completely. Models will be imported locally."
                    } else {
                        "Network access is reserved strictly for user-triggered offline model downloads (Phase 9). " +
                            "Audio and transcripts never leave this device."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
