package so.notype.android.feature.keyboard

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import so.notype.android.core.asr.SherpaOnnxSpeechEngine
import so.notype.android.core.asr.SpeechRecognitionEngine
import so.notype.android.core.asr.TranscriptionOptions
import so.notype.android.core.audio.AndroidAudioRecordSource
import so.notype.android.core.audio.AudioCaptureSource
import so.notype.android.core.common.CleanupMode
import so.notype.android.core.common.LanguageMode
import java.util.Locale

/**
 * Native offline voice-dictation [InputMethodService].
 *
 * Compliance & privacy guarantees:
 * - Never auto-starts the microphone on create, bind, or editor focus.
 * - Requires explicit user action on the visible keyboard and granted `RECORD_AUDIO`.
 * - Enforces Android 14/15/16+ `FOREGROUND_SERVICE_MICROPHONE` while-in-use lifecycle.
 * - Blocks dictation on password/PIN/OTP fields and respects `IME_FLAG_NO_PERSONALIZED_LEARNING`.
 * - Uses editor session tracking + [SafeTranscriptInserter] so app switches hold text
 *   in memory for **Paste Again** instead of pasting into a wrong field.
 * - Never logs raw audio or transcript content.
 */
class NotypeInputMethodService : InputMethodService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val triggerController = KeyboardTriggerController()
    private val cleanupSession = TriggerCleanupSession()
    private val inserter = SafeTranscriptInserter()

    private val pcmLock = Any()
    private val pcmChunks = ArrayList<FloatArray>()
    private var totalSamples = 0

    private lateinit var audioSource: AudioCaptureSource
    private lateinit var speechEngine: SpeechRecognitionEngine

    private var editorSessionId = 0L
    private var startedEditorSessionId = 0L
    private var currentSafety = EditorInputPolicy.evaluate(0, 0)
    private var selectedLanguage = LanguageMode.EN
    private var globalCleanupMode = CleanupMode.PRESERVE_EXACT_WORDING
    private var isRecording = false
    private var isTranscribing = false
    private var modelInstalled = false

    private var frameJob: Job? = null
    private var transcriptionJob: Job? = null
    private var doubleTapJob: Job? = null

    private var statusView: TextView? = null
    private var languageButton: Button? = null
    private var modeButton: Button? = null
    private var micButton: Button? = null
    private var pasteAgainButton: Button? = null
    private var cancelButton: Button? = null

    override fun onCreate() {
        super.onCreate()
        audioSource = AndroidAudioRecordSource(applicationContext)
        speechEngine = SherpaOnnxSpeechEngine()
        ensureNotificationChannel()
    }

    override fun onCreateInputView(): View {
        val density = resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#181D1B"))
            setPadding(dp(12), dp(12), dp(12), dp(16))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }

        // Top row: status + language + cleanup mode
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }

        statusView = TextView(this).apply {
            text = "Ready (Offline)"
            setTextColor(Color.parseColor("#F0F2EF"))
            textSize = 14f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        languageButton = makeChipButton(selectedLanguage.displayName) {
            cycleLanguage()
        }
        modeButton = makeChipButton("Exact") {
            toggleCleanupMode()
        }

        topRow.addView(statusView)
        topRow.addView(languageButton)
        topRow.addView(modeButton)
        root.addView(topRow)

        // Primary microphone button supporting both tap-to-toggle and hold-to-talk.
        micButton = Button(this).apply {
            text = "Tap or Hold to Dictate"
            contentDescription = "Microphone button. Tap to toggle or hold to dictate offline."
            isAllCaps = false
            setTextColor(Color.parseColor("#003730"))
            background = roundedDrawable("#4FB3A2", dp(16))
            minHeight = dp(64)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dp(12)
                bottomMargin = dp(12)
            }
            attachMicTouchHandling(this)
        }
        root.addView(micButton)

        // Bottom utility row: Cancel, Paste Again, Backspace, Switch Keyboard.
        val utilityRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }

        cancelButton = makeUtilityButton("Cancel") { cancelDictation() }
        pasteAgainButton = makeUtilityButton("Paste Again") { onPasteAgainClicked() }
        val backspaceButton = makeUtilityButton("Backspace") {
            currentInputConnection?.deleteSurroundingText(1, 0)
        }
        val switchButton = makeUtilityButton("Switch") {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showInputMethodPicker()
        }

        utilityRow.addView(cancelButton)
        utilityRow.addView(pasteAgainButton)
        utilityRow.addView(backspaceButton)
        utilityRow.addView(switchButton)
        root.addView(utilityRow)

        refreshUiState()
        return root
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        if (!restarting) {
            editorSessionId += 1L
        }
        currentSafety = EditorInputPolicy.evaluate(
            inputType = attribute?.inputType ?: 0,
            imeOptions = attribute?.imeOptions ?: 0,
        )
        refreshUiState()
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        currentSafety = EditorInputPolicy.evaluate(
            inputType = info?.inputType ?: 0,
            imeOptions = info?.imeOptions ?: 0,
        )
        refreshUiState()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        // Comply strictly with while-in-use microphone rules: stop when IME hides.
        if (isRecording) {
            cancelDictation()
        }
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        cancelDictation()
        audioSource.release()
        speechEngine.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachMicTouchHandling(button: Button) {
        var pressStartedMs = 0L
        button.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    pressStartedMs = System.nanoTime() / 1_000_000L
                    if (!isRecording && !isTranscribing) {
                        val action = triggerController.handle(
                            event = TriggerEvent.HOLD_DOWN,
                            isTranscribing = false,
                            doubleTapToLatchEnabled = false,
                            nowMs = pressStartedMs,
                        )
                        if (action is TriggerAction.Start) startDictation(action.mode)
                    } else if (isRecording) {
                        val action = triggerController.handle(
                            event = TriggerEvent.TOGGLE_TAP,
                            isTranscribing = false,
                            nowMs = pressStartedMs,
                        )
                        if (action is TriggerAction.Stop) stopAndInsert()
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    view.performClick()
                    val nowMs = System.nanoTime() / 1_000_000L
                    val heldLong = (nowMs - pressStartedMs) > HOLD_VS_TAP_THRESHOLD_MS
                    if (isRecording && triggerController.activeMode == TriggerMode.HOLD) {
                        if (heldLong) {
                            val action = triggerController.handle(
                                event = TriggerEvent.HOLD_UP,
                                isTranscribing = isTranscribing,
                                nowMs = nowMs,
                            )
                            if (action is TriggerAction.Stop) stopAndInsert()
                        } else {
                            // Short tap latches into toggle mode so next tap stops.
                            triggerController.forceToggleMode()
                            refreshUiState()
                        }
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    if (isRecording && triggerController.activeMode == TriggerMode.HOLD) {
                        cancelDictation()
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun startDictation(triggerMode: TriggerMode) {
        if (!currentSafety.allowDictation) {
            triggerController.reset()
            updateStatus("Password field — dictation disabled")
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            triggerController.reset()
            updateStatus("Grant microphone permission in NoType app")
            return
        }
        if (!modelInstalled) {
            triggerController.reset()
            updateStatus("Model not installed — no cloud fallback")
            return
        }

        if (!promoteToForegroundMicrophone()) {
            triggerController.reset()
            updateStatus("Unable to start microphone foreground service")
            return
        }

        startedEditorSessionId = editorSessionId
        cleanupSession.start(triggerMode = triggerMode, globalMode = globalCleanupMode)
        clearPcmBuffer()

        frameJob?.cancel()
        frameJob = serviceScope.launch {
            audioSource.frames.collect { frame ->
                appendPcm(frame.pcm16kMono)
                val secs = (frame.elapsedMs / 1_000L).coerceAtLeast(0L)
                updateStatus(String.format(Locale.ROOT, "Recording · %02d:%02d", secs / 60L, secs % 60L))
            }
        }

        serviceScope.launch {
            val result = audioSource.start()
            if (result.isSuccess) {
                isRecording = true
                refreshUiState()
            } else {
                frameJob?.cancel()
                frameJob = null
                stopForegroundSafely()
                triggerController.reset()
                updateStatus("Microphone unavailable")
            }
        }
    }

    private fun stopAndInsert() {
        if (!isRecording) return
        isRecording = false
        isTranscribing = true
        refreshUiState()
        updateStatus("Transcribing locally…")

        transcriptionJob?.cancel()
        transcriptionJob = serviceScope.launch {
            try {
                audioSource.stop()
                frameJob?.cancel()
                frameJob = null
                stopForegroundSafely()

                val pcm = drainPcmBuffer()
                if (pcm.isEmpty()) {
                    updateStatus("No audio captured")
                    return@launch
                }

                val effectiveCleanup = cleanupSession.activeMode ?: globalCleanupMode
                val options = TranscriptionOptions(
                    languageMode = selectedLanguage,
                    scriptMode = selectedLanguage.defaultScript,
                    preserveExactWording = effectiveCleanup == CleanupMode.PRESERVE_EXACT_WORDING,
                )

                val result = speechEngine.transcribe(pcm, options)
                result.fold(
                    onSuccess = { transcription ->
                        val outcome = inserter.insertIfSameEditor(
                            text = transcription.rawText,
                            startedEditorSessionId = startedEditorSessionId,
                            currentEditorSessionId = editorSessionId,
                            currentSafety = currentSafety,
                            target = wrapInputConnection(currentInputConnection),
                        )
                        updateStatus(
                            when (outcome) {
                                InsertOutcome.Committed -> "Inserted"
                                InsertOutcome.EmptyIgnored -> "No speech detected"
                                InsertOutcome.BlockedPasswordField -> "Blocked in password field"
                                InsertOutcome.HeldForPasteAgainEditorChanged -> "App changed — tap Paste Again"
                                InsertOutcome.HeldForPasteAgainUnavailable -> "Field closed — tap Paste Again"
                            },
                        )
                    },
                    onFailure = {
                        updateStatus("Local transcription failed")
                    },
                )
            } catch (e: CancellationException) {
                throw e
            } finally {
                isTranscribing = false
                cleanupSession.reset()
                triggerController.reset()
                stopForegroundSafely()
                refreshUiState()
            }
        }
    }

    private fun cancelDictation() {
        doubleTapJob?.cancel()
        doubleTapJob = null
        frameJob?.cancel()
        frameJob = null
        transcriptionJob?.cancel()
        transcriptionJob = null
        audioSource.cancel()
        clearPcmBuffer()
        isRecording = false
        isTranscribing = false
        cleanupSession.reset()
        triggerController.reset()
        stopForegroundSafely()
        refreshUiState()
    }

    private fun onPasteAgainClicked() {
        val outcome = inserter.pasteAgain(
            currentSafety = currentSafety,
            target = wrapInputConnection(currentInputConnection),
        )
        updateStatus(
            when (outcome) {
                InsertOutcome.Committed -> "Pasted again"
                InsertOutcome.EmptyIgnored -> "Nothing to paste yet"
                InsertOutcome.BlockedPasswordField -> "Blocked in password field"
                InsertOutcome.HeldForPasteAgainEditorChanged,
                InsertOutcome.HeldForPasteAgainUnavailable,
                -> "No active text field"
            },
        )
    }

    private fun cycleLanguage() {
        val modes = LanguageMode.entries
        val nextIndex = (modes.indexOf(selectedLanguage) + 1) % modes.size
        selectedLanguage = modes[nextIndex]
        refreshUiState()
    }

    private fun toggleCleanupMode() {
        globalCleanupMode = if (globalCleanupMode == CleanupMode.PRESERVE_EXACT_WORDING) {
            CleanupMode.CLEANUP
        } else {
            CleanupMode.PRESERVE_EXACT_WORDING
        }
        refreshUiState()
    }

    private fun wrapInputConnection(ic: InputConnection?): InputConnectionTarget? {
        if (ic == null) return null
        return object : InputConnectionTarget {
            override fun commitTextBatch(text: String): Boolean {
                return try {
                    ic.beginBatchEdit()
                    val committed = ic.commitText(text, 1)
                    ic.endBatchEdit()
                    committed
                } catch (_: RuntimeException) {
                    false
                }
            }

            override fun deleteBeforeCursor(charCount: Int): Boolean =
                ic.deleteSurroundingText(charCount, 0)
        }
    }

    private fun promoteToForegroundMicrophone(): Boolean = try {
        val notification = Notification.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle("NoType Voice Keyboard")
            .setContentText("Microphone active — processing offline")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        true
    } catch (_: SecurityException) {
        false
    } catch (_: IllegalStateException) {
        false
    }

    private fun stopForegroundSafely() {
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: RuntimeException) {
            // Already stopped.
        }
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            "Offline Voice Dictation",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Shown only while actively recording offline via the keyboard."
        }
        manager.createNotificationChannel(channel)
    }

    private fun refreshUiState() {
        languageButton?.text = selectedLanguage.displayName
        modeButton?.text = if (globalCleanupMode == CleanupMode.PRESERVE_EXACT_WORDING) "Exact" else "Clean"
        pasteAgainButton?.isEnabled = inserter.lastTranscript != null && currentSafety.allowDictation
        cancelButton?.isEnabled = isRecording || isTranscribing
        micButton?.isEnabled = !isTranscribing && currentSafety.allowDictation
        micButton?.text = when {
            !currentSafety.allowDictation -> "Disabled in Password Field"
            isRecording -> "Stop & Insert"
            isTranscribing -> "Transcribing…"
            else -> "Tap or Hold to Dictate"
        }
        if (!isRecording && !isTranscribing) {
            statusView?.text = when {
                !currentSafety.allowDictation -> "Password field — dictation disabled"
                currentSafety.noPersonalizedLearning -> "Incognito field — history off"
                !modelInstalled -> "Model not installed (Phase 9)"
                else -> "Ready (Offline)"
            }
        }
    }

    private fun updateStatus(text: String) {
        statusView?.text = text
    }

    private fun makeChipButton(label: String, onClick: () -> Unit): Button {
        val density = resources.displayMetrics.density
        val padH = (10 * density).toInt()
        val marginStart = (6 * density).toInt()
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 12f
            setTextColor(Color.parseColor("#D2F3EC"))
            background = roundedDrawable("#232B28", (10 * density).toInt())
            setPadding(padH, 0, padH, 0)
            minHeight = (36 * density).toInt()
            minWidth = 0
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { leftMargin = marginStart }
            setOnClickListener { onClick() }
        }
    }

    private fun makeUtilityButton(label: String, onClick: () -> Unit): Button {
        val density = resources.displayMetrics.density
        val margin = (4 * density).toInt()
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 12f
            setTextColor(Color.parseColor("#F0F2EF"))
            background = roundedDrawable("#232B28", (10 * density).toInt())
            minHeight = (44 * density).toInt()
            minWidth = 0
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = margin
                rightMargin = margin
            }
            setOnClickListener { onClick() }
        }
    }

    private fun roundedDrawable(hexColor: String, cornerRadiusPx: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(Color.parseColor(hexColor))
            cornerRadius = cornerRadiusPx.toFloat()
        }

    private fun appendPcm(chunk: FloatArray) {
        if (chunk.isEmpty()) return
        synchronized(pcmLock) {
            pcmChunks.add(chunk)
            totalSamples += chunk.size
        }
    }

    private fun drainPcmBuffer(): FloatArray = synchronized(pcmLock) {
        if (totalSamples == 0) return@synchronized FloatArray(0)
        val merged = FloatArray(totalSamples)
        var offset = 0
        for (chunk in pcmChunks) {
            chunk.copyInto(merged, destinationOffset = offset)
            offset += chunk.size
        }
        pcmChunks.clear()
        totalSamples = 0
        merged
    }

    private fun clearPcmBuffer() {
        synchronized(pcmLock) {
            pcmChunks.clear()
            totalSamples = 0
        }
    }

    companion object {
        private const val NOTIFICATION_CHANNEL_ID = "notype_ime_mic"
        private const val NOTIFICATION_ID = 4102
        private const val HOLD_VS_TAP_THRESHOLD_MS = 350L
    }
}
