package so.notype.android

import android.Manifest
import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import so.notype.android.core.asr.SherpaOnnxSpeechEngine
import so.notype.android.core.audio.AndroidAudioRecordSource
import so.notype.android.core.database.NotypeDatabase
import so.notype.android.core.database.NotypePreferencesStore
import so.notype.android.core.database.TranscriptHistoryEntity
import so.notype.android.core.designsystem.NotypeTheme
import so.notype.android.feature.dictation.AppEnvironmentInfo
import so.notype.android.feature.dictation.DictationSessionController
import so.notype.android.feature.dictation.ui.NotypeAppNavHost
import so.notype.android.feature.history.HistoryAndSearchScreen
import so.notype.android.feature.keyboard.KeyboardSetupScreen
import so.notype.android.feature.models.LanguagesScreen
import so.notype.android.feature.models.ModelManagerScreen
import so.notype.android.feature.settings.PrivacyScreen
import so.notype.android.feature.settings.SettingsScreen
import so.notype.android.feature.vocabulary.RoomVocabularyRepository
import so.notype.android.feature.vocabulary.VocabularyRepository
import so.notype.android.feature.vocabulary.VocabularyScreen
import java.util.UUID

class MainActivity : ComponentActivity() {
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var controller: DictationSessionController
    private lateinit var vocabularyRepository: VocabularyRepository

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        controller.updatePermissionGranted(granted)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val audioSource = AndroidAudioRecordSource(applicationContext)
        val speechEngine = SherpaOnnxSpeechEngine()
        val database = NotypeDatabase.getInstance(applicationContext)
        val preferencesStore = NotypePreferencesStore(applicationContext)
        vocabularyRepository = RoomVocabularyRepository(database.vocabularyDao(), activityScope)
        controller = DictationSessionController(
            audioSource = audioSource,
            speechEngine = speechEngine,
            initialModelInstalled = false,
            initialModelLabel = null,
            vocabularyProvider = { vocabularyRepository.state.value.activeEntries },
            onTranscriptCompleted = { saved ->
                activityScope.launch {
                    val policy = preferencesStore.preferences.first().retentionPolicy
                    if (!policy.savesHistory) return@launch
                    val now = System.currentTimeMillis()
                    database.transcriptHistoryDao().upsert(
                        TranscriptHistoryEntity(
                            id = UUID.randomUUID().toString(),
                            createdAtEpochMs = now,
                            rawTranscript = saved.rawTranscript,
                            finalTranscript = saved.finalTranscript,
                            languageMode = saved.languageMode,
                            scriptMode = saved.scriptMode,
                            cleanupMode = saved.cleanupMode,
                            modelId = saved.modelId,
                            engineId = saved.engineId,
                            durationMs = saved.durationMs,
                            status = "COMPLETED",
                        ),
                    )
                    policy.pruneCutoffEpochMs(now)?.let { cutoff ->
                        database.transcriptHistoryDao().deleteOlderThan(cutoff)
                    }
                }
            },
        )
        controller.updatePermissionGranted(hasMicPermission())

        val env = AppEnvironmentInfo(
            appVersionName = BuildConfig.VERSION_NAME,
            flavorName = BuildConfig.FLAVOR,
            isOfflineOnlyFlavor = BuildConfig.FLAVOR == "offlineOnly",
            modelInstalled = false,
            activeModelLabel = null,
        )

        setContent {
            NotypeTheme {
                NotypeAppNavHost(
                    controller = controller,
                    env = env,
                    onRequestMicPermission = {
                        if (hasMicPermission()) {
                            controller.updatePermissionGranted(true)
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onCopyTranscript = ::copyTranscriptExplicitly,
                    keyboardSetupContent = { hasMic, modelInstalled, onBack ->
                        KeyboardSetupScreen(
                            hasMicPermission = hasMic,
                            modelInstalled = modelInstalled,
                            onRequestMicPermission = {
                                if (hasMicPermission()) {
                                    controller.updatePermissionGranted(true)
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            onBack = onBack,
                        )
                    },
                    vocabularyContent = { onBack ->
                        VocabularyScreen(
                            repository = vocabularyRepository,
                            onExportJson = ::copyTranscriptExplicitly,
                            onBack = onBack,
                        )
                    },
                    modelsContent = { onBack ->
                        ModelManagerScreen(
                            isOfflineOnlyFlavor = BuildConfig.FLAVOR == "offlineOnly",
                            deviceRamMb = readTotalRamMb(),
                            supportedAbis = Build.SUPPORTED_ABIS.toList(),
                            onBack = onBack,
                        )
                    },
                    languagesContent = { selected, onSelect, onOpenModels, onBack ->
                        LanguagesScreen(
                            selectedLanguage = selected,
                            onSelectLanguage = onSelect,
                            onOpenModels = onOpenModels,
                            onBack = onBack,
                        )
                    },
                    historyContent = { onBack ->
                        HistoryAndSearchScreen(
                            historyDao = database.transcriptHistoryDao(),
                            onCopyText = ::copyTranscriptExplicitly,
                            onBack = onBack,
                        )
                    },
                    settingsContent = { onOpenPrivacy, onBack ->
                        SettingsScreen(
                            preferencesStore = preferencesStore,
                            onOpenPrivacy = onOpenPrivacy,
                            onBack = onBack,
                        )
                    },
                    privacyContent = { onBack ->
                        val scope = rememberCoroutineScope()
                        PrivacyScreen(
                            isOfflineOnlyFlavor = BuildConfig.FLAVOR == "offlineOnly",
                            onDeleteAllHistory = {
                                scope.launch {
                                    database.transcriptHistoryDao().deleteAll()
                                }
                            },
                            onDeleteAllVocabulary = {
                                vocabularyRepository.deleteAll()
                            },
                            onResetAllData = {
                                vocabularyRepository.deleteAll()
                                scope.launch {
                                    database.transcriptHistoryDao().deleteAll()
                                    preferencesStore.resetAll()
                                }
                            },
                            onBack = onBack,
                        )
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::controller.isInitialized) {
            controller.updatePermissionGranted(hasMicPermission())
        }
    }

    override fun onDestroy() {
        if (::controller.isInitialized) {
            controller.release()
        }
        activityScope.cancel()
        super.onDestroy()
    }

    private fun hasMicPermission(): Boolean =
        checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun readTotalRamMb(): Long {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return 0L
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return info.totalMem / (1024L * 1024L)
    }

    private fun copyTranscriptExplicitly(text: String) {
        if (text.isEmpty()) return
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("NoType Transcript", text))
        Toast.makeText(this, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }
}
