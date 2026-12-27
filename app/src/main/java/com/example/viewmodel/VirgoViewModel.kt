package com.example.viewmodel

import android.app.Application
import android.media.AudioManager
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.ai.EmotionalContextEngine
import com.example.ai.EmotionalTone
import com.example.data.ChatMessageEntity
import com.example.data.ChatSessionEntity
import com.example.data.CommandHistoryEntity
import com.example.data.CommandOutcome
import com.example.data.CommandProcessor
import com.example.data.MemoryEntity
import com.example.data.NoteEntity
import com.example.data.ReminderEntity
import com.example.data.RoutineEntity
import com.example.data.VirgoDatabase
import com.example.data.VirgoSettings
import com.example.data.VirgoSettingsRepository
import com.example.data.VoiceShortcutEntity
import com.example.services.ActionResult
import com.example.services.ApkDownloadState
import com.example.services.CapturedNotification
import com.example.services.ChatTurn
import com.example.services.DeviceTelemetry
import com.example.services.ExportedApkResult
import com.example.services.InstalledAppItem
import com.example.services.LiveCurrencyData
import com.example.services.LiveInfoResult
import com.example.services.LiveSearchHit
import com.example.services.LiveWeatherData
import com.example.services.ReplySuggestion
import com.example.services.SocialUploadPackage
import com.example.services.TtsVoiceInfo
import com.example.services.UpdateCheckResult
import com.example.services.VirgoAiService
import com.example.services.VirgoApkDownloader
import com.example.services.VirgoDeviceController
import com.example.services.VirgoLiveInfoService
import com.example.services.VirgoNotificationListenerService
import com.example.services.VirgoOverlayService
import com.example.services.VirgoReminderReceiver
import com.example.services.VirgoTtsService
import com.example.services.VirgoUpdateChecker
import com.example.services.VirgoVoiceRecognizer
import com.example.services.VirgoVoiceService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "VirgoViewModel"

enum class OrbState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data object Loading : AiTaskState
    data class Streaming(val text: String) : AiTaskState
    data class Success(val text: String) : AiTaskState
    data class Error(val message: String) : AiTaskState
}

@OptIn(ExperimentalCoroutinesApi::class)
class VirgoViewModel(application: Application) : AndroidViewModel(application) {

    private val db = VirgoDatabase.getInstance(application)
    val settingsRepo = VirgoSettingsRepository(application)
    val aiService = VirgoAiService()
    val deviceController = VirgoDeviceController(application)
    val ttsService = VirgoTtsService(application)
    val voiceRecognizer = VirgoVoiceRecognizer(application)

    val settings: StateFlow<VirgoSettings> = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VirgoSettings())

    val sessions: StateFlow<List<ChatSessionEntity>> = db.chatDao().observeSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeSessionId = MutableStateFlow<Long?>(null)
    val activeSessionId: StateFlow<Long?> = _activeSessionId.asStateFlow()

    val activeMessages: StateFlow<List<ChatMessageEntity>> = _activeSessionId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else db.chatDao().observeMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memories: StateFlow<List<MemoryEntity>> = db.memoryDao().observeMemories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = db.noteDao().observeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = db.reminderDao().observeReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val routines: StateFlow<List<RoutineEntity>> = db.routineDao().observeRoutines()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val commandHistory: StateFlow<List<CommandHistoryEntity>> = db.commandHistoryDao().observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val voiceShortcuts: StateFlow<List<VoiceShortcutEntity>> = db.voiceShortcutDao().observeShortcuts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val overlayRunning: StateFlow<Boolean> = VirgoOverlayService.isRunning
    val wakeServiceState: StateFlow<VirgoVoiceService.WakeServiceState> = VirgoVoiceService.serviceState

    private val _apkDownloadState = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)
    val apkDownloadState: StateFlow<ApkDownloadState> = _apkDownloadState.asStateFlow()
    private val _exportedApk = MutableStateFlow<ExportedApkResult?>(null)
    val exportedApk: StateFlow<ExportedApkResult?> = _exportedApk.asStateFlow()
    private val _exportingApk = MutableStateFlow(false)
    val exportingApk: StateFlow<Boolean> = _exportingApk.asStateFlow()
    private val _voiceChatActive = MutableStateFlow(false)
    val voiceChatActive: StateFlow<Boolean> = _voiceChatActive.asStateFlow()
    private var voiceChatTurnInFlight = false
    private var voiceChatRelistenJob: Job? = null
    private var downloadJob: Job? = null
    private var activeAiJob: Job? = null

    val notifications: StateFlow<List<CapturedNotification>> =
        VirgoNotificationListenerService.notifications

    val isTorchOn: StateFlow<Boolean> = deviceController.isTorchOn
    val isSpeaking: StateFlow<Boolean> = ttsService.isSpeaking
    val isListening: StateFlow<Boolean> = voiceRecognizer.isListening
    val voiceAmplitude: StateFlow<Float> = voiceRecognizer.amplitude
    val voicePartialText: StateFlow<String> = voiceRecognizer.partialText
    val voiceError: StateFlow<String?> = voiceRecognizer.errorMessage
    val availableVoices: StateFlow<List<TtsVoiceInfo>> = ttsService.availableVoices

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _streamingChatText = MutableStateFlow("")
    val streamingChatText: StateFlow<String> = _streamingChatText.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _pendingLockConfirm = MutableStateFlow(false)
    val pendingLockConfirm: StateFlow<Boolean> = _pendingLockConfirm.asStateFlow()

    private val _pendingRoutineConfirm = MutableStateFlow<RoutineEntity?>(null)
    val pendingRoutineConfirm: StateFlow<RoutineEntity?> = _pendingRoutineConfirm.asStateFlow()

    private val _telemetry = MutableStateFlow(deviceController.getTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppItem>> = _installedApps.asStateFlow()

    private val _toolState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val toolState: StateFlow<AiTaskState> = _toolState.asStateFlow()

    private val _socialPackage = MutableStateFlow<SocialUploadPackage?>(null)
    val socialPackage: StateFlow<SocialUploadPackage?> = _socialPackage.asStateFlow()

    private val _socialLoading = MutableStateFlow(false)
    val socialLoading: StateFlow<Boolean> = _socialLoading.asStateFlow()

    private val _socialError = MutableStateFlow<String?>(null)
    val socialError: StateFlow<String?> = _socialError.asStateFlow()

    private val _replySuggestion = MutableStateFlow<ReplySuggestion?>(null)
    val replySuggestion: StateFlow<ReplySuggestion?> = _replySuggestion.asStateFlow()

    private val _replyLoading = MutableStateFlow(false)
    val replyLoading: StateFlow<Boolean> = _replyLoading.asStateFlow()

    private val _replyError = MutableStateFlow<String?>(null)
    val replyError: StateFlow<String?> = _replyError.asStateFlow()

    private val _updateResult = MutableStateFlow<UpdateCheckResult?>(null)
    val updateResult: StateFlow<UpdateCheckResult?> = _updateResult.asStateFlow()

    private val _checkingUpdates = MutableStateFlow(false)
    val checkingUpdates: StateFlow<Boolean> = _checkingUpdates.asStateFlow()

    private val _navigateRequest = MutableStateFlow<Pair<String, Int?>?>(null)
    val navigateRequest: StateFlow<Pair<String, Int?>?> = _navigateRequest.asStateFlow()

    private val _lastDetectedTone = MutableStateFlow(EmotionalTone.NEUTRAL)
    val lastDetectedTone: StateFlow<EmotionalTone> = _lastDetectedTone.asStateFlow()

    private val _weatherResult = MutableStateFlow<LiveInfoResult<LiveWeatherData>?>(null)
    val weatherResult: StateFlow<LiveInfoResult<LiveWeatherData>?> = _weatherResult.asStateFlow()
    private val _weatherLoading = MutableStateFlow(false)
    val weatherLoading: StateFlow<Boolean> = _weatherLoading.asStateFlow()

    private val _currencyResult = MutableStateFlow<LiveInfoResult<LiveCurrencyData>?>(null)
    val currencyResult: StateFlow<LiveInfoResult<LiveCurrencyData>?> = _currencyResult.asStateFlow()
    private val _currencyLoading = MutableStateFlow(false)
    val currencyLoading: StateFlow<Boolean> = _currencyLoading.asStateFlow()

    private val _searchResult = MutableStateFlow<LiveInfoResult<List<LiveSearchHit>>?>(null)
    val searchResult: StateFlow<LiveInfoResult<List<LiveSearchHit>>?> = _searchResult.asStateFlow()
    private val _searchLoading = MutableStateFlow(false)
    val searchLoading: StateFlow<Boolean> = _searchLoading.asStateFlow()

    val orbState: StateFlow<OrbState> = combine(
        isListening,
        _isThinking,
        isSpeaking,
        _chatError,
        voiceError
    ) { listening, thinking, speaking, cErr, vErr ->
        when {
            listening -> OrbState.LISTENING
            thinking -> OrbState.THINKING
            speaking -> OrbState.SPEAKING
            !cErr.isNullOrBlank() || !vErr.isNullOrBlank() -> OrbState.ERROR
            else -> OrbState.IDLE
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OrbState.IDLE)

    init {
        viewModelScope.launch {
            seedDefaultsIfNeeded()
            ensureActiveSession()
            loadInstalledApps()
        }
        viewModelScope.launch {
            settingsRepo.settings.collect { s ->
                ttsService.applyConfig(s.language, s.ttsSpeed, s.ttsPitch, s.ttsVoiceName)
            }
        }
        // Continuous Voice Chat watcher: automatically re-arms mic after VIRGO finishes speaking.
        viewModelScope.launch {
            combine(_voiceChatActive, _isThinking, isSpeaking, isListening) { active, thinking, speaking, listening ->
                active && !thinking && !speaking && !listening
            }.collect { readyToListen ->
                voiceChatRelistenJob?.cancel()
                if (readyToListen && !voiceChatTurnInFlight) {
                    voiceChatRelistenJob = viewModelScope.launch {
                        delay(550L)
                        if (_voiceChatActive.value && !_isThinking.value && !isSpeaking.value && !isListening.value && !voiceChatTurnInFlight) {
                            listenForVoiceChatTurn()
                        }
                    }
                }
            }
        }
    }

    private suspend fun seedDefaultsIfNeeded() {
        if (db.routineDao().count() == 0) {
            listOf(
                RoutineEntity(
                    name = "Morning Briefing",
                    triggerLabel = "Manual / 07:30 AM",
                    actionsSummary = "Read battery & time, open Notification Assistant, greet warmly",
                    actionCodes = "TIME,BATTERY,NOTIFS",
                    requiredPermissions = "Notification Access (optional)",
                    isEnabled = true,
                    requiresConfirmation = false
                ),
                RoutineEntity(
                    name = "Study Focus",
                    triggerLabel = "Voice: \"Start study\"",
                    actionsSummary = "Open Display Settings, show Notes & Study Helper",
                    actionCodes = "DISPLAY,TOOLS",
                    requiredPermissions = "None",
                    isEnabled = true,
                    requiresConfirmation = false
                ),
                RoutineEntity(
                    name = "Gaming Boost",
                    triggerLabel = "Voice: \"Gaming mode\"",
                    actionsSummary = "Open Game Turbo (if supported) and launch Free Fire",
                    actionCodes = "GAMETURBO,FREEFIRE",
                    requiredPermissions = "Package visibility",
                    isEnabled = true,
                    requiresConfirmation = false
                ),
                RoutineEntity(
                    name = "Night Wind-Down",
                    triggerLabel = "Manual / 10:30 PM",
                    actionsSummary = "Turn off flashlight, open Alarm setup, lock screen safely",
                    actionCodes = "TORCH_OFF,ALARM,LOCK",
                    requiredPermissions = "Device Admin (for lock)",
                    isEnabled = true,
                    requiresConfirmation = true
                ),
                RoutineEntity(
                    name = "Battery Saver",
                    triggerLabel = "Manual",
                    actionsSummary = "Turn off flashlight, check battery & open optimization settings",
                    actionCodes = "TORCH_OFF,BATTERY_OPT",
                    requiredPermissions = "None",
                    isEnabled = true,
                    requiresConfirmation = false
                )
            ).forEach { db.routineDao().insert(it) }
        }
    }

    private suspend fun ensureActiveSession(): Long {
        val current = _activeSessionId.value
        if (current != null) return current
        val existing = db.chatDao().observeSessions().first()
        if (existing.isNotEmpty()) {
            _activeSessionId.value = existing.first().id
            return existing.first().id
        }
        val id = db.chatDao().insertSession(ChatSessionEntity(title = "New Conversation"))
        _activeSessionId.value = id
        return id
    }

    fun refreshTelemetry() {
        _telemetry.value = deviceController.getTelemetry()
    }

    fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val apps = deviceController.getInstalledApps()
            _installedApps.value = apps
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun clearNavigateRequest() {
        _navigateRequest.value = null
    }

    fun clearChatError() {
        _chatError.value = null
        voiceRecognizer.clearError()
    }

    fun showMessage(msg: String) {
        _statusBanner.value = msg
    }

    fun startNewSession() {
        viewModelScope.launch {
            val id = db.chatDao().insertSession(ChatSessionEntity(title = "New Conversation"))
            _activeSessionId.value = id
            _chatError.value = null
            _streamingChatText.value = ""
        }
    }

    fun selectSession(id: Long) {
        _activeSessionId.value = id
        _chatError.value = null
        _streamingChatText.value = ""
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch {
            db.chatDao().deleteSession(id)
            if (_activeSessionId.value == id) {
                _activeSessionId.value = null
                ensureActiveSession()
            }
        }
    }

    fun clearCurrentChat() {
        viewModelScope.launch {
            val id = _activeSessionId.value ?: return@launch
            db.chatDao().clearSessionMessages(id)
            db.chatDao().updateSessionTitle(id, "New Conversation")
            _statusBanner.value = "Conversation cleared."
        }
    }

    fun startVoiceCommand(onSpeakAfter: Boolean = true) {
        voiceRecognizer.clearError()
        _chatError.value = null
        ttsService.stop()
        voiceRecognizer.startListening(settings.value.language) { transcript ->
            handleUserInput(transcript, speakResponse = onSpeakAfter, fromVoice = true)
        }
    }

    fun stopVoiceCommand() {
        voiceRecognizer.stopListening()
    }

    fun toggleVoiceChat() {
        if (_voiceChatActive.value) stopVoiceChat() else startVoiceChat()
    }

    fun startVoiceChat() {
        _voiceChatActive.value = true
        voiceChatTurnInFlight = false
        _chatError.value = null
        voiceRecognizer.clearError()
        ttsService.stop()
        _statusBanner.value = "Live Voice Chat ON — speak naturally. Say \"Virgo stop\" to end."
        listenForVoiceChatTurn()
    }

    fun stopVoiceChat() {
        _voiceChatActive.value = false
        voiceChatTurnInFlight = false
        voiceChatRelistenJob?.cancel()
        voiceRecognizer.stopListening()
        _statusBanner.value = "Live Voice Chat ended."
    }

    private fun listenForVoiceChatTurn() {
        if (!_voiceChatActive.value) return
        if (!deviceController.hasPermission(android.Manifest.permission.RECORD_AUDIO)) {
            _voiceChatActive.value = false
            _statusBanner.value = "Microphone permission is required for Live Voice Chat."
            return
        }
        voiceRecognizer.startListening(
            language = settings.value.language,
            onError = { err ->
                if (!_voiceChatActive.value) return@startListening
                when (err) {
                    android.speech.SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS,
                    android.speech.SpeechRecognizer.ERROR_AUDIO -> {
                        _voiceChatActive.value = false
                        _statusBanner.value = "Live Voice Chat stopped due to a microphone issue."
                    }
                    else -> {
                        // Harmless silence/no-match/busy: quietly listen again after a short pause.
                        voiceChatRelistenJob?.cancel()
                        voiceChatRelistenJob = viewModelScope.launch {
                            delay(750L)
                            if (_voiceChatActive.value && !_isThinking.value && !isSpeaking.value && !isListening.value && !voiceChatTurnInFlight) {
                                voiceRecognizer.clearError()
                                listenForVoiceChatTurn()
                            }
                        }
                    }
                }
            }
        ) { transcript ->
            val lower = transcript.lowercase().trim()
            if (lower in setOf("virgo stop", "stop", "stop listening", "exit voice chat", "end voice chat", "band karo", "band gara")) {
                cancelActiveAiAndSpeech()
                stopVoiceChat()
                return@startListening
            }
            voiceChatTurnInFlight = true
            handleUserInput(transcript, speakResponse = true, fromVoice = true)
        }
    }

    fun handleUserInput(rawText: String, speakResponse: Boolean = true, fromVoice: Boolean = false) {
        val text = rawText.trim()
        if (text.isBlank()) {
            voiceChatTurnInFlight = false
            return
        }

        viewModelScope.launch {
            val sessionId = ensureActiveSession()
            _chatError.value = null
            val currentSettings = settings.value

            // Auto-title new session from first prompt
            val existingMsgs = db.chatDao().observeMessages(sessionId).first()
            if (existingMsgs.isEmpty()) {
                val shortTitle = text.take(36).ifBlank { "Conversation" }
                db.chatDao().updateSessionTitle(sessionId, shortTitle)
            }

            db.chatDao().insertMessage(
                ChatMessageEntity(sessionId = sessionId, isUser = true, text = text)
            )
            db.chatDao().touchSession(sessionId)

            val shortcuts = db.voiceShortcutDao().observeShortcuts().first()
            val outcome = CommandProcessor.process(text, deviceController, currentSettings.language, shortcuts)
            when (outcome) {
                is CommandOutcome.Handled -> {
                    if (outcome.displayReply == "Stopped speaking.") {
                        cancelActiveAiAndSpeech()
                    }
                    db.chatDao().insertMessage(
                        ChatMessageEntity(sessionId = sessionId, isUser = false, text = outcome.displayReply)
                    )
                    db.commandHistoryDao().insert(
                        CommandHistoryEntity(
                            commandText = text,
                            outcome = outcome.displayReply,
                            wasOffline = true
                        )
                    )
                    _statusBanner.value = outcome.displayReply
                    if (outcome.needsLockConfirmation) {
                        _pendingLockConfirm.value = true
                    }
                    if (outcome.navigateToTab != null) {
                        val section = outcome.openControlSection ?: outcome.openToolsSection
                        _navigateRequest.value = outcome.navigateToTab to section
                    }
                    when (outcome.liveMode) {
                        "weather" -> fetchLiveWeather(outcome.liveQuery ?: "Kathmandu")
                        "search" -> fetchLiveSearch(outcome.liveQuery ?: "")
                        "currency" -> fetchLiveCurrency(1.0, "USD", "NPR")
                    }
                    if (speakResponse && currentSettings.autoSpeak && outcome.spokenReply.isNotBlank()) {
                        ttsService.speak(outcome.spokenReply)
                    }
                    voiceChatTurnInFlight = false
                    refreshTelemetry()
                }
                is CommandOutcome.ForwardToAi -> {
                    activeAiJob?.cancel()
                    activeAiJob = viewModelScope.launch {
                        runAiChatTurn(
                            sessionId = sessionId,
                            historyEntities = existingMsgs,
                            userPrompt = outcome.cleanPrompt,
                            speakResponse = speakResponse && currentSettings.autoSpeak,
                            logAsVoice = fromVoice
                        )
                    }
                }
            }
        }
    }

    private suspend fun runAiChatTurn(
        sessionId: Long,
        historyEntities: List<ChatMessageEntity>,
        userPrompt: String,
        speakResponse: Boolean,
        logAsVoice: Boolean
    ) {
        _isThinking.value = true
        _streamingChatText.value = ""
        _chatError.value = null
        val s = settings.value
        val activeMemories = if (s.memoryEnabled) {
            db.memoryDao().observeMemories().first().map { it.content }
        } else emptyList()
        val turns = historyEntities.map { ChatTurn(it.isUser, it.text) }

        val detectedTone = EmotionalContextEngine.detectTone(userPrompt)
        _lastDetectedTone.value = detectedTone

        var spokenUpTo = 0
        try {
            val reply = aiService.streamChatReply(
                history = turns,
                userMessage = userPrompt,
                language = s.language,
                personality = s.personality,
                memories = activeMemories,
                emotionalTone = detectedTone,
                onChunk = { partial ->
                    _streamingChatText.value = partial
                    // Ultra-fast streaming voice: speak first completed sentence without waiting for full reply
                    if (speakResponse) {
                        val end = findSentenceBoundary(partial, spokenUpTo)
                        if (end > spokenUpTo) {
                            val sentence = partial.substring(spokenUpTo, end).trim()
                            val isFirst = spokenUpTo == 0
                            spokenUpTo = end
                            if (sentence.length >= 8) {
                                ttsService.speak(sentence, flush = isFirst)
                            }
                        }
                    }
                }
            )
            if (reply.isNotBlank()) {
                db.chatDao().insertMessage(
                    ChatMessageEntity(sessionId = sessionId, isUser = false, text = reply)
                )
                db.chatDao().touchSession(sessionId)
                if (logAsVoice) {
                    db.commandHistoryDao().insert(
                        CommandHistoryEntity(
                            commandText = userPrompt,
                            outcome = reply.take(120),
                            wasOffline = false
                        )
                    )
                }
                if (speakResponse && reply.length > spokenUpTo) {
                    val tail = reply.substring(spokenUpTo).trim()
                    if (tail.isNotBlank()) ttsService.speak(tail, flush = spokenUpTo == 0)
                }
            } else {
                _chatError.value = "VIRGO AI received an empty response. Please try again."
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI chat timed out", e)
            _chatError.value = "Connection timed out. Please check your internet and try again."
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI chat failed", e)
            _chatError.value = e.localizedMessage ?: "Couldn't reach Gemini AI. Basic offline commands still work."
        } finally {
            _isThinking.value = false
            _streamingChatText.value = ""
            voiceChatTurnInFlight = false
            activeAiJob = null
        }
    }

    fun editAndResendMessage(message: ChatMessageEntity, newText: String) {
        val trimmed = newText.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            db.chatDao().deleteMessagesFrom(message.sessionId, message.id)
            handleUserInput(trimmed, speakResponse = settings.value.autoSpeak)
        }
    }

    fun regenerateLastResponse() {
        viewModelScope.launch {
            val sessionId = _activeSessionId.value ?: return@launch
            val msgs = db.chatDao().observeMessages(sessionId).first()
            val lastUser = msgs.lastOrNull { it.isUser } ?: return@launch
            db.chatDao().deleteMessagesFrom(sessionId, lastUser.id)
            handleUserInput(lastUser.text, speakResponse = settings.value.autoSpeak)
        }
    }

    // Device control wrappers
    fun toggleFlashlight() {
        val next = !isTorchOn.value
        val res = deviceController.setFlashlight(next)
        _statusBanner.value = res.message
        if (settings.value.autoSpeak) ttsService.speak(res.message)
    }

    fun requestLockScreenConfirmation() {
        _pendingLockConfirm.value = true
    }

    fun dismissLockConfirmation() {
        _pendingLockConfirm.value = false
    }

    fun confirmLockScreen(): ActionResult {
        _pendingLockConfirm.value = false
        val res = deviceController.lockScreen()
        _statusBanner.value = res.message
        return res
    }

    fun openCamera(frontFacing: Boolean) {
        val res = deviceController.openCamera(frontFacing)
        _statusBanner.value = res.message
    }

    fun runDeviceAction(result: ActionResult) {
        _statusBanner.value = result.message
        refreshTelemetry()
    }

    fun setVolume(streamType: Int, value: Int) {
        deviceController.setStreamVolume(streamType, value)
        refreshTelemetry()
    }

    fun getMediaStreamType() = AudioManager.STREAM_MUSIC
    fun getAlarmStreamType() = AudioManager.STREAM_ALARM
    fun getRingStreamType() = AudioManager.STREAM_RING

    // Routines
    fun toggleRoutine(routine: RoutineEntity, enabled: Boolean) {
        viewModelScope.launch { db.routineDao().update(routine.copy(isEnabled = enabled)) }
    }

    fun addRoutine(name: String, trigger: String, summary: String, codes: String, perms: String, confirm: Boolean) {
        viewModelScope.launch {
            db.routineDao().insert(
                RoutineEntity(
                    name = name.trim(),
                    triggerLabel = trigger.trim().ifBlank { "Manual" },
                    actionsSummary = summary.trim(),
                    actionCodes = codes,
                    requiredPermissions = perms,
                    isEnabled = true,
                    requiresConfirmation = confirm
                )
            )
            _statusBanner.value = "Routine \"$name\" saved."
        }
    }

    fun deleteRoutine(routine: RoutineEntity) {
        viewModelScope.launch { db.routineDao().delete(routine.id) }
    }

    fun triggerRoutine(routine: RoutineEntity) {
        if (routine.requiresConfirmation) {
            _pendingRoutineConfirm.value = routine
        } else {
            executeRoutineNow(routine)
        }
    }

    fun dismissRoutineConfirm() {
        _pendingRoutineConfirm.value = null
    }

    fun confirmAndRunRoutine() {
        val routine = _pendingRoutineConfirm.value ?: return
        _pendingRoutineConfirm.value = null
        executeRoutineNow(routine)
    }

    private fun executeRoutineNow(routine: RoutineEntity) {
        val codes = routine.actionCodes.split(",").map { it.trim().uppercase() }
        val logs = mutableListOf<String>()
        for (code in codes) {
            when (code) {
                "TIME" -> {
                    val t = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()).format(java.util.Date())
                    logs.add("Time is $t")
                }
                "BATTERY" -> {
                    val t = deviceController.getTelemetry()
                    logs.add("Battery ${t.batteryPercent}%")
                }
                "TORCH_OFF" -> logs.add(deviceController.setFlashlight(false).message)
                "TORCH_ON" -> logs.add(deviceController.setFlashlight(true).message)
                "DISPLAY" -> logs.add(deviceController.openDisplaySettings().message)
                "ALARM" -> logs.add(deviceController.openAlarm(7, 0, routine.name).message)
                "GAMETURBO" -> logs.add(deviceController.openGameTools().message)
                "FREEFIRE" -> logs.add(deviceController.launchNamedApp("Free Fire").message)
                "BATTERY_OPT" -> logs.add(deviceController.openBatteryOptimizationSettings().message)
                "LOCK" -> logs.add(deviceController.lockScreen().message)
                "NOTIFS" -> _navigateRequest.value = "control" to 2
                "TOOLS" -> _navigateRequest.value = "tools" to null
            }
        }
        val summary = "Ran ${routine.name}: " + logs.joinToString(" · ").ifBlank { "Done!" }
        _statusBanner.value = summary
        if (settings.value.autoSpeak) ttsService.speak(summary)
        refreshTelemetry()
    }

    // AI Smart Tools
    fun runAiTool(prompt: String) {
        viewModelScope.launch {
            _toolState.value = AiTaskState.Loading
            try {
                val s = settings.value
                val output = aiService.streamToolPrompt(
                    prompt = prompt,
                    language = s.language,
                    personality = s.personality,
                    onChunk = { _toolState.value = AiTaskState.Streaming(it) }
                )
                if (output.isNotBlank()) {
                    _toolState.value = AiTaskState.Success(output)
                } else {
                    _toolState.value = AiTaskState.Error("Empty response received. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                _toolState.value = AiTaskState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Tool AI call failed", e)
                _toolState.value = AiTaskState.Error(e.localizedMessage ?: "AI tool request failed.")
            }
        }
    }

    fun resetToolState() {
        _toolState.value = AiTaskState.Idle
    }

    // Notification AI Reply Assistant
    fun generateNotificationReplies(notif: CapturedNotification) {
        viewModelScope.launch {
            _replyLoading.value = true
            _replyError.value = null
            _replySuggestion.value = null
            try {
                val targetLang = settings.value.language.let { if (it == "Auto") "English" else it }
                val res = aiService.suggestNotificationReplies(
                    appName = notif.appName,
                    sender = notif.sender,
                    messageText = notif.text,
                    targetLanguage = targetLang
                )
                _replySuggestion.value = res
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Reply suggestion failed", e)
                _replyError.value = e.localizedMessage ?: "Could not generate reply suggestions."
            } finally {
                _replyLoading.value = false
            }
        }
    }

    fun sendConfirmedReply(notif: CapturedNotification, text: String) {
        val res = VirgoNotificationListenerService.sendDirectReply(notif.key, text)
        _statusBanner.value = res.message
    }

    fun clearReplyState() {
        _replySuggestion.value = null
        _replyError.value = null
    }

    // Social Media Video Upload Assistant
    fun generateSocialMetadata(topic: String, platform: String, language: String, videoInfo: String) {
        viewModelScope.launch {
            _socialLoading.value = true
            _socialError.value = null
            _socialPackage.value = null
            try {
                val pkg = aiService.generateSocialPackage(topic, platform, language, videoInfo)
                _socialPackage.value = pkg
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Social metadata failed", e)
                _socialError.value = e.localizedMessage ?: "Failed to generate metadata."
            } finally {
                _socialLoading.value = false
            }
        }
    }

    fun shareSocialUpload(text: String, videoUri: Uri?, targetPackage: String? = null) {
        val res = deviceController.shareTextAndOptionalVideo(text, videoUri, targetPackage)
        _statusBanner.value = res.message
    }

    // Memories
    fun addMemory(content: String, category: String = "Preference") {
        val clean = content.trim()
        if (clean.isBlank()) return
        viewModelScope.launch { db.memoryDao().insert(MemoryEntity(content = clean, category = category)) }
    }

    fun updateMemory(memory: MemoryEntity, newContent: String) {
        viewModelScope.launch { db.memoryDao().update(memory.copy(content = newContent.trim())) }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch { db.memoryDao().delete(id) }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            db.memoryDao().clearAll()
            _statusBanner.value = "All AI memories deleted."
        }
    }

    // Notes
    fun addNote(title: String, body: String, isVoiceNote: Boolean = false) {
        if (title.isBlank() && body.isBlank()) return
        viewModelScope.launch {
            db.noteDao().insert(
                NoteEntity(
                    title = title.trim().ifBlank { "Untitled Note" },
                    body = body.trim(),
                    isVoiceNote = isVoiceNote
                )
            )
            _statusBanner.value = "Note saved locally."
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { db.noteDao().delete(id) }
    }

    // Reminders
    fun addReminder(title: String, note: String, triggerAtMillis: Long) {
        viewModelScope.launch {
            val id = db.reminderDao().insert(
                ReminderEntity(title = title.trim(), note = note.trim(), triggerAtMillis = triggerAtMillis)
            )
            val scheduled = VirgoReminderReceiver.schedule(
                getApplication(),
                id.toInt(),
                triggerAtMillis,
                title.trim(),
                note.trim().ifBlank { "Reminder from VIRGO AI" }
            )
            _statusBanner.value = if (scheduled) "Reminder scheduled!" else "Reminder saved (check alarm permissions)."
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            VirgoReminderReceiver.cancel(getApplication(), reminder.id.toInt())
            db.reminderDao().delete(reminder.id)
        }
    }

    fun clearCommandHistory() {
        viewModelScope.launch { db.commandHistoryDao().clear() }
    }

    // Wake-word foreground service toggle (explicit consent only)
    fun setWakeWordServiceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setWakeWordServiceEnabled(enabled)
            if (enabled) {
                VirgoVoiceService.start(getApplication())
                _statusBanner.value = "Hands-free ready notification enabled. Tap Stop anytime."
            } else {
                VirgoVoiceService.stop(getApplication())
                _statusBanner.value = "Background listening notification stopped."
            }
        }
    }

    // Update checker (real GitHub Releases API)
    fun checkForUpdates(repoSlug: String) {
        viewModelScope.launch {
            settingsRepo.setReleaseRepoSlug(repoSlug)
            _checkingUpdates.value = true
            _updateResult.value = withContext(Dispatchers.IO) {
                VirgoUpdateChecker.checkGitHubRelease(repoSlug, BuildConfig.VERSION_NAME)
            }
            _checkingUpdates.value = false
        }
    }

    // Live Internet Intelligence (Open-Meteo, Frankfurter, DuckDuckGo + Wikipedia)
    fun fetchLiveWeather(city: String) {
        viewModelScope.launch {
            _weatherLoading.value = true
            _weatherResult.value = VirgoLiveInfoService.fetchWeather(city)
            _weatherLoading.value = false
        }
    }

    fun fetchLiveCurrency(amount: Double, from: String, to: String) {
        viewModelScope.launch {
            _currencyLoading.value = true
            _currencyResult.value = VirgoLiveInfoService.fetchCurrencyRate(amount, from, to)
            _currencyLoading.value = false
        }
    }

    fun fetchLiveSearch(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _searchLoading.value = true
            _searchResult.value = VirgoLiveInfoService.searchLiveKnowledge(query)
            _searchLoading.value = false
        }
    }

    // Custom Voice Shortcuts CRUD
    fun addVoiceShortcut(triggerPhrase: String, actionTarget: String, description: String = "") {
        if (triggerPhrase.isBlank() || actionTarget.isBlank()) return
        viewModelScope.launch {
            db.voiceShortcutDao().insert(
                VoiceShortcutEntity(
                    triggerPhrase = triggerPhrase.trim(),
                    actionTarget = actionTarget.trim(),
                    description = description.trim()
                )
            )
            _statusBanner.value = "Voice shortcut saved: \"${triggerPhrase.trim()}\""
        }
    }

    fun updateVoiceShortcut(shortcut: VoiceShortcutEntity) {
        if (shortcut.triggerPhrase.isBlank() || shortcut.actionTarget.isBlank()) return
        viewModelScope.launch {
            db.voiceShortcutDao().update(
                shortcut.copy(
                    triggerPhrase = shortcut.triggerPhrase.trim(),
                    actionTarget = shortcut.actionTarget.trim(),
                    description = shortcut.description.trim()
                )
            )
            _statusBanner.value = "Voice shortcut updated: \"${shortcut.triggerPhrase.trim()}\""
        }
    }

    fun deleteVoiceShortcut(id: Long) {
        viewModelScope.launch { db.voiceShortcutDao().delete(id) }
    }

    fun cancelActiveAiAndSpeech() {
        activeAiJob?.cancel()
        activeAiJob = null
        ttsService.stop()
        voiceRecognizer.stopListening()
        _isThinking.value = false
        _streamingChatText.value = ""
    }

    private fun findSentenceBoundary(text: String, fromIndex: Int): Int {
        for (i in fromIndex until text.length) {
            val c = text[i]
            if (c == '.' || c == '!' || c == '?' || c == '\n' || c == '।') {
                return i + 1
            }
        }
        return -1
    }

    // Floating Overlay Controls
    fun startOverlay(): Boolean {
        val ok = VirgoOverlayService.start(getApplication())
        _statusBanner.value = if (ok) {
            "Floating VIRGO AI bubble enabled over other apps!"
        } else {
            "Please grant Display Over Other Apps permission first."
        }
        return ok
    }

    fun stopOverlay() {
        VirgoOverlayService.stop(getApplication())
        _statusBanner.value = "Floating assistant closed."
    }

    fun pauseWakeService() {
        VirgoVoiceService.pause(getApplication())
        _statusBanner.value = "Hey Virgo listener paused."
    }

    // Real HTTPS APK Downloader
    fun startApkDownload(url: String, versionName: String, expectedSha256: String?) {
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _apkDownloadState.value = ApkDownloadState.Downloading(0, 0f, 0f)
            val result = VirgoApkDownloader.downloadApk(
                context = getApplication(),
                httpsUrl = url,
                versionName = versionName,
                expectedSha256 = expectedSha256
            ) { progress ->
                _apkDownloadState.value = progress
            }
            _apkDownloadState.value = result
        }
    }

    fun cancelApkDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _apkDownloadState.value = ApkDownloadState.Cancelled
    }

    fun installDownloadedApk(filePath: String) {
        val res = VirgoApkDownloader.launchInstaller(getApplication(), filePath)
        _statusBanner.value = res.message
    }

    fun downloadApkFromDirectUrl(rawUrl: String) {
        val clean = rawUrl.trim()
        if (!clean.startsWith("https://")) {
            _apkDownloadState.value = ApkDownloadState.Failed("Please enter a valid https:// APK download link.")
            return
        }
        val inferredVersion = Regex("([0-9]+\\.[0-9]+(?:\\.[0-9]+)?)").find(clean)?.groupValues?.get(1) ?: "latest"
        startApkDownload(url = clean, versionName = inferredVersion, expectedSha256 = null)
    }

    fun exportInstalledApk() {
        if (_exportingApk.value) return
        viewModelScope.launch {
            _exportingApk.value = true
            val res = VirgoApkDownloader.exportInstalledApk(getApplication())
            _exportingApk.value = false
            res.onSuccess { exported ->
                _exportedApk.value = exported
                _statusBanner.value = if (exported.savedToPublicDownloads) {
                    "Saved ${exported.fileName} to your Downloads folder!"
                } else {
                    "APK ready (${exported.fileName}). Tap Share or Install below."
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Could not export APK."
            }
        }
    }

    fun shareExportedApk(filePath: String) {
        val res = VirgoApkDownloader.shareApk(getApplication(), filePath)
        _statusBanner.value = res.message
    }

    fun openDownloadsFolder() {
        val res = VirgoApkDownloader.openDownloadsFolder(getApplication())
        _statusBanner.value = res.message
    }

    // Custom Gallery Theme helpers
    fun importGalleryBackground(uri: Uri) {
        viewModelScope.launch {
            val saved = settingsRepo.saveGalleryBackground(uri)
            _statusBanner.value = if (saved != null) {
                "Custom Gallery background applied!"
            } else {
                "Could not load that image. Please try another photo."
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        _voiceChatActive.value = false
        voiceChatRelistenJob?.cancel()
        voiceRecognizer.stopListening()
        ttsService.shutdown()
        deviceController.release()
    }
}
