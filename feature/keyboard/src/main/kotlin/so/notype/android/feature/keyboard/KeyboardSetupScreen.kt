package so.notype.android.feature.keyboard

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import so.notype.android.core.designsystem.NotypeSectionCard

@Composable
fun KeyboardSetupScreen(
    hasMicPermission: Boolean,
    modelInstalled: Boolean,
    onRequestMicPermission: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current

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
                text = "Keyboard Setup",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )

            NotypeSectionCard(title = "1. Enable NoType Voice Keyboard") {
                Text(
                    text = "Open Android keyboard settings and turn on NoType Voice Keyboard. " +
                        "Audio and transcripts stay strictly on-device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                    },
                ) {
                    Text("Open Keyboard Settings")
                }
            }

            NotypeSectionCard(title = "2. Select NoType Keyboard") {
                Text(
                    text = "Switch to NoType Voice Keyboard when dictating in any app, or use the " +
                        "Switch button on the keyboard to return to your typing keyboard.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = {
                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                        imm?.showInputMethodPicker()
                    },
                ) {
                    Text("Choose Keyboard")
                }
            }

            NotypeSectionCard(title = "3. Microphone & Offline Model") {
                Text(
                    text = "Microphone permission: ${if (hasMicPermission) "Granted" else "Not granted"}\n" +
                        "Verified speech model: ${if (modelInstalled) "Installed" else "Not installed (Phase 9)"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!hasMicPermission) {
                    OutlinedButton(onClick = onRequestMicPermission) {
                        Text("Allow Microphone Access")
                    }
                }
            }

            NotypeSectionCard(title = "Privacy & Safety") {
                Text(
                    text = "• Recording starts ONLY when you tap or hold the visible mic button.\n" +
                        "• Recording stops automatically if the keyboard closes.\n" +
                        "• Dictation is disabled in password/PIN/OTP fields.\n" +
                        "• No background eavesdropping is ever performed.",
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
