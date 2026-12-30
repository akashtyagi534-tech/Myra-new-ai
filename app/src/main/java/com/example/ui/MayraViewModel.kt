package com.example.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.MayraAiRepository
import com.example.ai.MyraCompanionEngine
import com.example.ai.MissingApiKeyException
import com.example.data.ChatHistoryRepository
import com.example.data.MayraDatabase
import com.example.data.MayraPreferences
import com.example.data.MemoryRepository
import com.example.data.ReminderRepository
import com.example.data.SecureKeyStore
import com.example.data.RemoteCatalogManager
import com.example.model.CatalogSource
import com.example.model.MessageSource
import com.example.model.RemoteMarketPlugin
import com.example.model.RemoteSkillEntry
import com.example.model.AiBackendMode
import com.example.model.ApiKeyTestStatus
import com.example.model.AppScreen
import com.example.model.AssistantStatus
import com.example.model.ChatMessage
import com.example.model.MayraLanguage
import com.example.model.MayraMood
import com.example.model.MayraPersonality
import com.example.model.MayraSheet
import com.example.model.MayraThemeMode
import com.example.model.MayraUiState
import com.example.model.MessageRole
import com.example.model.sampleGreetingFor
import com.example.voice.HindiSpeechListener
import com.example.voice.HindiVoiceSpeaker
import com.example.util.MyraDeviceActions
import com.example.voice.BargeInMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "MayraViewModel"

class MayraViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = MayraPreferences(application)
    private val secureKeyStore = SecureKeyStore(application)
    private val database = MayraDatabase.getInstance(application)
    private val chatRepository = ChatHistoryRepository(database.chatMessageDao())
    private val memoryRepository = MemoryRepository(database.memoryDao())
    private val reminderRepository = ReminderRepository(database.reminderDao())
    private val aiRepository = MayraAiRepository(application)
    private val remoteCatalogManager = RemoteCatalogManager(application)

    private val _uiState = MutableStateFlow(MayraUiState())
    val uiState: StateFlow<MayraUiState> = _uiState.asStateFlow()

    private var activeGenerationJob: Job? = null
    private var keyTestJob: Job? = null
    private var voiceLoopRearmJob: Job? = null
    private var neuralSpeakJob: Job? = null
    private var quietRetryCount = 0
    private val bargeInMonitor: BargeInMonitor = BargeInMonitor(
        scope = viewModelScope,
        onBargeInDetected = {
            viewModelScope.launch { handleBargeInInterrupt() }
        },
    )
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private val voiceSpeaker = HindiVoiceSpeaker(
        context = application,
        onSpeakingFinished = {
            bargeInMonitor.stop()
            val shouldContinue = _uiState.value.voiceLoopActive
            _uiState.update { state ->
                if (state.status == AssistantStatus.SPEAKING) {
                    state.copy(status = AssistantStatus.IDLE, activeSpeakingMessageId = null)
                } else {
                    state.copy(activeSpeakingMessageId = null)
                }
            }
            if (shouldContinue) {
                scheduleAutoListen(delayMs = 260L)
            }
        },
    )

    private val speechListener = HindiSpeechListener(
        context = application,
        onReadyForSpeech = {
            _uiState.update {
                it.copy(
                    status = AssistantStatus.LISTENING,
                    liveTranscript = "",
                    errorMessage = null,
                    lastFailedPrompt = null,
                )
            }
        },
        onRmsChanged = { level ->
            _uiState.update { it.copy(audioLevel = level) }
        },
        onPartialResult = { partial ->
            _uiState.update { it.copy(liveTranscript = partial) }
        },
        onFinalResult = { spokenText ->
            quietRetryCount = 0
            _uiState.update { it.copy(liveTranscript = spokenText, audioLevel = 0f) }
            sendPrompt(spokenText)
        },
        onError = { message ->
            val keepLoop = _uiState.value.voiceLoopActive && quietRetryCount < 3 &&
                (message.contains("सुना नहीं") || message.contains("साफ़ सुनाई"))
            if (keepLoop) {
                quietRetryCount++
                _uiState.update { it.copy(audioLevel = 0f, status = AssistantStatus.IDLE) }
                scheduleAutoListen(delayMs = 380L)
            } else {
                quietRetryCount = 0
                _uiState.update {
                    it.copy(
                        status = AssistantStatus.IDLE,
                        audioLevel = 0f,
                        voiceLoopActive = false,
                        errorMessage = message,
                    )
                }
            }
        },
    )

    init {
        val storedKey = secureKeyStore.readGeminiApiKey()
        val storedCartesia = secureKeyStore.readCartesiaApiKey()
        _uiState.update {
            it.copy(
                isSpeechAvailable = speechListener.isAvailable,
                hasGeminiApiKey = !storedKey.isNullOrBlank(),
                geminiApiKeyMasked = SecureKeyStore.maskKey(storedKey),
                hasCartesiaApiKey = !storedCartesia.isNullOrBlank(),
                isOnline = checkCurrentOnline(application),
                lastCrashLog = com.example.data.CrashLogStore.read(application),
            )
        }

        registerNetworkObserver(application)

        viewModelScope.launch {
            val installedSkills = remoteCatalogManager.loadInstalledSkills()
            val installedMarket = remoteCatalogManager.loadInstalledMarketPlugins()
            val cachedSkills = remoteCatalogManager.fetchCachedSkillsCatalog(CatalogSource.MAYA_SKILLS)
            val cachedMarket = remoteCatalogManager.fetchCachedMayaMarketCatalog()
            val sizeKb = remoteCatalogManager.getCacheSizeKb()
            _uiState.update { state ->
                state.copy(
                    remoteStore = state.remoteStore.copy(
                        installedSkills = installedSkills,
                        installedMarketPlugins = installedMarket,
                        catalogSkills = cachedSkills,
                        marketPlugins = cachedMarket,
                        cacheSizeKb = sizeKb,
                    )
                )
            }
        }

        viewModelScope.launch {
            preferences.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings, settingsLoaded = true) }
                voiceSpeaker.applyVoiceConfiguration(
                    language = settings.language,
                    selectedVoiceName = settings.selectedVoiceName,
                    pitch = settings.voicePitch,
                    rate = settings.speechRate,
                    softVoice = settings.personality == MayraPersonality.GIRLFRIEND ||
                        settings.personality == MayraPersonality.CUTE_MAYA,
                )
            }
        }

        viewModelScope.launch {
            chatRepository.messagesFlow.collect { messages ->
                _uiState.update { it.copy(messages = messages) }
            }
        }

        viewModelScope.launch {
            memoryRepository.memoriesFlow.collect { memories ->
                _uiState.update { it.copy(memories = memories) }
            }
        }

        viewModelScope.launch {
            reminderRepository.remindersFlow.collect { reminders ->
                _uiState.update { it.copy(reminders = reminders) }
            }
        }

        viewModelScope.launch {
            voiceSpeaker.isReady.collect { ready ->
                _uiState.update { it.copy(isTtsReady = ready) }
                if (ready) {
                    val s = _uiState.value.settings
                    voiceSpeaker.applyVoiceConfiguration(
                        language = s.language,
                        selectedVoiceName = s.selectedVoiceName,
                        pitch = s.voicePitch,
                        rate = s.speechRate,
                        softVoice = s.personality == MayraPersonality.GIRLFRIEND,
                    )
                }
            }
        }

        viewModelScope.launch {
            voiceSpeaker.availableVoices.collect { voices ->
                _uiState.update { it.copy(availableVoices = voices) }
            }
        }

        viewModelScope.launch {
            voiceSpeaker.activeVoiceLabel.collect { label ->
                _uiState.update { it.copy(activeVoiceLabel = label) }
            }
        }
    }

    private fun checkCurrentOnline(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    private fun registerNetworkObserver(context: Context) {
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return
            connectivityManager = cm
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _uiState.update { it.copy(isOnline = true) }
                }

                override fun onLost(network: Network) {
                    _uiState.update { it.copy(isOnline = checkCurrentOnline(context)) }
                }
            }
            networkCallback = callback
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, callback)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to observe network status", e)
        }
    }

    fun navigateTo(screen: AppScreen) {
        _uiState.update { it.copy(currentScreen = screen, activeSheet = MayraSheet.NONE) }
    }

    fun openSheet(sheet: MayraSheet) {
        _uiState.update { it.copy(activeSheet = sheet) }
    }

    fun dismissSheet() {
        _uiState.update { it.copy(activeSheet = MayraSheet.NONE) }
    }

    fun setShowClearChatDialog(show: Boolean) {
        _uiState.update { it.copy(showClearChatDialog = show) }
    }

    fun setShowMicPermissionRationale(show: Boolean) {
        _uiState.update { it.copy(showMicPermissionRationale = show) }
    }

    fun toggleComposerExpanded() {
        _uiState.update { it.copy(isComposerExpanded = !it.isComposerExpanded) }
    }

    fun setComposerExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isComposerExpanded = expanded) }
    }

    fun toggleFullScreen() {
        _uiState.update { it.copy(isFullScreen = !it.isFullScreen) }
    }

    fun updateComposerText(text: String) {
        _uiState.update { it.copy(composerText = text) }
    }

    fun clearError() {
        _uiState.update {
            it.copy(
                errorMessage = null,
                status = if (it.status == AssistantStatus.ERROR) AssistantStatus.IDLE else it.status,
            )
        }
    }

    fun startListening(enableHandsFreeLoop: Boolean = true) {
        voiceLoopRearmJob?.cancel()
        bargeInMonitor.stop()
        voiceSpeaker.stop()
        activeGenerationJob?.cancel()
        _uiState.update {
            it.copy(
                status = AssistantStatus.LISTENING,
                voiceLoopActive = enableHandsFreeLoop,
                liveTranscript = "",
                errorMessage = null,
                streamingReply = "",
                isComposerExpanded = false,
            )
        }
        speechListener.startListening(_uiState.value.settings.language, _uiState.value.settings.preferOfflineStt)
    }

    private suspend fun handleBargeInInterrupt() {
        // User spoke while Myra was speaking -> silence immediately and listen!
        if (_uiState.value.status != AssistantStatus.SPEAKING && !_uiState.value.voiceLoopActive) return
        voiceSpeaker.stop()
        bargeInMonitor.stop()
        _uiState.update {
            it.copy(
                status = AssistantStatus.IDLE,
                activeSpeakingMessageId = null,
                liveTranscript = "",
            )
        }
        delay(90L)
        if (_uiState.value.voiceLoopActive) {
            startListening(enableHandsFreeLoop = true)
        }
    }

    private fun scheduleAutoListen(delayMs: Long) {
        voiceLoopRearmJob?.cancel()
        voiceLoopRearmJob = viewModelScope.launch {
            delay(delayMs)
            val state = _uiState.value
            if (state.voiceLoopActive && state.status == AssistantStatus.IDLE) {
                startListening(enableHandsFreeLoop = true)
            }
        }
    }

    fun stopListening() {
        speechListener.stopListening()
        _uiState.update {
            if (it.status == AssistantStatus.LISTENING) {
                it.copy(audioLevel = 0f)
            } else {
                it
            }
        }
    }

    fun stopAllActiveMedia() {
        voiceLoopRearmJob?.cancel()
        neuralSpeakJob?.cancel()
        bargeInMonitor.stop()
        voiceSpeaker.stop()
        speechListener.cancel()
        activeGenerationJob?.cancel()
        quietRetryCount = 0
        _uiState.update {
            it.copy(
                status = AssistantStatus.IDLE,
                voiceLoopActive = false,
                streamingReply = "",
                audioLevel = 0f,
                activeSpeakingMessageId = null,
            )
        }
    }

    fun onAppBackgrounded() {
        stopAllActiveMedia()
    }

    fun stopSpeaking() {
        voiceLoopRearmJob?.cancel()
        neuralSpeakJob?.cancel()
        bargeInMonitor.stop()
        voiceSpeaker.stop()
        _uiState.update {
            it.copy(
                status = if (it.status == AssistantStatus.SPEAKING) AssistantStatus.IDLE else it.status,
                activeSpeakingMessageId = null,
                voiceLoopActive = false,
            )
        }
    }

    private fun speakWithOptionalNeural(text: String, utteranceId: String, messageId: Long) {
        neuralSpeakJob?.cancel()
        val s = _uiState.value.settings
        val emotion = MyraCompanionEngine.detectEmotion(text, s.mood)
        val (effPitch, effRate) = MyraCompanionEngine.resolveProsody(
            personality = s.personality,
            basePitch = s.voicePitch,
            baseRate = s.speechRate,
            emotion = emotion,
        )
        voiceSpeaker.applyVoiceConfiguration(
            language = s.language,
            selectedVoiceName = s.selectedVoiceName,
            pitch = effPitch,
            rate = effRate,
            softVoice = false, // already applied via resolveProsody()
        )
        _uiState.update {
            it.copy(status = AssistantStatus.SPEAKING, activeSpeakingMessageId = messageId)
        }
        val cartesiaKey = secureKeyStore.readCartesiaApiKey().takeIf {
            s.cartesiaEnabled && !it.isNullOrBlank() &&
                s.cartesiaVoiceId.isNotBlank() && _uiState.value.isOnline
        }
        if (cartesiaKey != null) {
            neuralSpeakJob = viewModelScope.launch(Dispatchers.IO) {
                val played = voiceSpeaker.trySpeakNeuralBlocking(
                    rawText = text,
                    utteranceId = utteranceId,
                    apiKey = cartesiaKey,
                    voiceId = s.cartesiaVoiceId,
                )
                if (!played) {
                    voiceSpeaker.speak(text, utteranceId = utteranceId)
                }
            }
        } else {
            voiceSpeaker.speak(text, utteranceId = utteranceId)
        }
        if (_uiState.value.voiceLoopActive) {
            bargeInMonitor.start()
        }
    }

    fun replayLatestReply() {
        val latest = _uiState.value.messages.lastOrNull { it.role == MessageRole.MAYRA }
        if (latest != null) {
            speakMessage(latest)
        } else {
            testMayraVoice()
        }
    }

    fun speakMessage(message: ChatMessage) {
        speechListener.cancel()
        speakWithOptionalNeural(message.text, utteranceId = "msg_${message.id}", messageId = message.id)
    }

    fun testMayraVoice() {
        speechListener.cancel()
        val s = _uiState.value.settings
        speakWithOptionalNeural(
            text = sampleGreetingFor(s.language, s.personality),
            utteranceId = "voice_test",
            messageId = -99L,
        )
    }

    fun submitComposerText() {
        val text = _uiState.value.composerText.trim()
        if (text.isEmpty()) return
        _uiState.update { it.copy(composerText = "", isComposerExpanded = false) }
        sendPrompt(text)
    }

    fun retryLastFailedPrompt() {
        val prompt = _uiState.value.lastFailedPrompt ?: return
        sendPrompt(prompt, recordUserMessage = false)
    }

    fun sendPrompt(rawPrompt: String, recordUserMessage: Boolean = true) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty()) return

        speechListener.cancel()
        voiceSpeaker.stop()
        activeGenerationJob?.cancel()

        val stateSnapshot = _uiState.value
        val historySnapshot = stateSnapshot.messages
        val currentSettings = stateSnapshot.settings
        val memoriesSnapshot = if (currentSettings.memoryRecallEnabled) stateSnapshot.memories else emptyList()
        val remoteAddendum = RemoteCatalogManager.buildPromptAddendum(
            stateSnapshot.remoteStore.installedSkills,
            stateSnapshot.remoteStore.installedMarketPlugins,
        )
        val apiKey = secureKeyStore.readGeminiApiKey()

        activeGenerationJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    status = AssistantStatus.THINKING,
                    streamingReply = "",
                    errorMessage = null,
                    lastFailedPrompt = null,
                    activeSpeakingMessageId = null,
                    liveTranscript = prompt,
                    activeSheet = MayraSheet.NONE,
                )
            }

            if (recordUserMessage) {
                chatRepository.addMessage(MessageRole.USER, prompt, MessageSource.SYSTEM)
            }

            try {
                // Step 1: ALWAYS run Zero-LLM Offline-First Action Engine first!
                val offlineResult = MyraDeviceActions.tryExecuteOffline(
                    context = getApplication(),
                    rawText = prompt,
                    personality = currentSettings.personality,
                    userName = currentSettings.userName,
                    nickname = currentSettings.nickname,
                    memories = stateSnapshot.memories,
                    reminders = stateSnapshot.reminders,
                    installedSkills = stateSnapshot.remoteStore.installedSkills,
                    pendingAction = stateSnapshot.pendingAction,
                    onSaveMemory = { fact -> memoryRepository.addMemory(fact) },
                    onAddReminder = { title, triggerMs -> reminderRepository.addReminder(title, triggerMs) },
                    onCompleteReminder = { id -> reminderRepository.markCompleted(id) },
                )

                val reply: String
                val source: MessageSource
                val stopLoopAfterSpeak: Boolean

                if (offlineResult != null) {
                    reply = offlineResult.reply
                    source = MessageSource.OFFLINE
                    stopLoopAfterSpeak = offlineResult.shouldStopListening
                    _uiState.update { state ->
                        state.copy(
                            pendingAction = when {
                                offlineResult.newPendingAction != null -> offlineResult.newPendingAction
                                offlineResult.clearPendingAction -> null
                                else -> state.pendingAction
                            },
                            voiceLoopActive = if (stopLoopAfterSpeak) false else state.voiceLoopActive,
                        )
                    }
                } else if (!stateSnapshot.isOnline) {
                    reply = MyraCompanionEngine.offlineFallbackReply(
                        language = currentSettings.language,
                        personality = currentSettings.personality,
                        userName = currentSettings.userName,
                    )
                    source = MessageSource.OFFLINE
                    stopLoopAfterSpeak = false
                } else {
                    reply = aiRepository.sendMessageStream(
                        aiMode = currentSettings.aiMode,
                        apiKey = apiKey,
                        modelName = currentSettings.geminiModel,
                        userMessage = prompt,
                        history = historySnapshot,
                        language = currentSettings.language,
                        personality = currentSettings.personality,
                        mood = currentSettings.mood,
                        userName = currentSettings.userName,
                        nickname = currentSettings.nickname,
                        conciseVoiceMode = currentSettings.conciseVoiceMode,
                        memories = memoriesSnapshot,
                        remoteSkillsAddendum = remoteAddendum,
                        onPartialReply = { partial ->
                            _uiState.update { it.copy(streamingReply = partial) }
                        },
                    )
                    source = MessageSource.CLOUD
                    stopLoopAfterSpeak = false
                }

                val savedId = chatRepository.addMessage(MessageRole.MAYRA, reply, source)
                _uiState.update {
                    it.copy(
                        streamingReply = "",
                        liveTranscript = "",
                        lastFailedPrompt = null,
                        errorMessage = null,
                        lastResponseSource = source,
                    )
                }

                if (_uiState.value.settings.autoSpeak) {
                    speakWithOptionalNeural(reply, utteranceId = "msg_$savedId", messageId = savedId)
                    if (stopLoopAfterSpeak) bargeInMonitor.stop()
                } else {
                    _uiState.update { it.copy(status = AssistantStatus.IDLE) }
                }
            } catch (e: MissingApiKeyException) {
                _uiState.update {
                    it.copy(
                        status = AssistantStatus.ERROR,
                        streamingReply = "",
                        errorMessage = e.message,
                        lastFailedPrompt = prompt,
                        activeSheet = MayraSheet.PRO_API_KEY,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Mayra generation timed out after fallback", e)
                _uiState.update {
                    it.copy(
                        status = AssistantStatus.ERROR,
                        streamingReply = "",
                        errorMessage = "Myra ka reply aane mein thoda time lag gaya. Phir se try karein.",
                        lastFailedPrompt = prompt,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mayra AI call failed", e)
                _uiState.update {
                    it.copy(
                        status = AssistantStatus.ERROR,
                        streamingReply = "",
                        errorMessage = e.localizedMessage
                            ?: "Myra abhi reply nahi de saki. Internet ya API key check karein.",
                        lastFailedPrompt = prompt,
                    )
                }
            }
        }
    }

    fun clearConversation() {
        voiceSpeaker.stop()
        speechListener.cancel()
        activeGenerationJob?.cancel()
        viewModelScope.launch {
            chatRepository.clearAll()
            _uiState.update {
                it.copy(
                    status = AssistantStatus.IDLE,
                    streamingReply = "",
                    liveTranscript = "",
                    errorMessage = null,
                    lastFailedPrompt = null,
                    activeSpeakingMessageId = null,
                    showClearChatDialog = false,
                )
            }
        }
    }

    fun saveGeminiApiKey(rawKey: String) {
        val trimmed = SecureKeyStore.sanitizeKey(rawKey)
        secureKeyStore.saveGeminiApiKey(trimmed)
        _uiState.update {
            it.copy(
                hasGeminiApiKey = trimmed.isNotEmpty(),
                geminiApiKeyMasked = SecureKeyStore.maskKey(trimmed),
                apiKeyTestStatus = ApiKeyTestStatus.Idle,
                errorMessage = if (trimmed.isNotEmpty() && it.status == AssistantStatus.ERROR) null else it.errorMessage,
                status = if (trimmed.isNotEmpty() && it.status == AssistantStatus.ERROR) AssistantStatus.IDLE else it.status,
            )
        }
        if (trimmed.isNotEmpty()) {
            viewModelScope.launch {
                preferences.updateAiMode(AiBackendMode.GEMINI_BYOK)
            }
        }
    }

    fun clearCrashLog() {
        com.example.data.CrashLogStore.clear(getApplication())
        _uiState.update { it.copy(lastCrashLog = null) }
    }

    fun clearGeminiApiKey() {
        secureKeyStore.clearGeminiApiKey()
        _uiState.update {
            it.copy(
                hasGeminiApiKey = false,
                geminiApiKeyMasked = "",
                apiKeyTestStatus = ApiKeyTestStatus.Idle,
            )
        }
    }

    fun testGeminiApiKey(candidateKey: String? = null) {
        val keyToTest = candidateKey?.let { SecureKeyStore.sanitizeKey(it) }?.takeIf { it.isNotEmpty() }
            ?: secureKeyStore.readGeminiApiKey().orEmpty()
        val model = _uiState.value.settings.geminiModel

        keyTestJob?.cancel()
        keyTestJob = viewModelScope.launch {
            _uiState.update { it.copy(apiKeyTestStatus = ApiKeyTestStatus.Testing) }
            val result = aiRepository.testGeminiApiKey(keyToTest, model)
            _uiState.update {
                it.copy(
                    apiKeyTestStatus = if (result.success) {
                        ApiKeyTestStatus.Success(result.model, result.latencyMs, result.replyPreview)
                    } else {
                        ApiKeyTestStatus.Error(result.errorMessage)
                    }
                )
            }
        }
    }

    fun addMemory(fact: String) {
        viewModelScope.launch { memoryRepository.addMemory(fact) }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch { memoryRepository.deleteMemory(id) }
    }

    fun clearMemories() {
        viewModelScope.launch { memoryRepository.clearAll() }
    }

    fun updateLanguage(language: MayraLanguage) {
        viewModelScope.launch {
            preferences.updateLanguage(language)
            preferences.updateSelectedVoice("")
        }
    }

    fun cycleLanguage() {
        val next = when (_uiState.value.settings.language) {
            MayraLanguage.HINDI -> MayraLanguage.HINGLISH
            MayraLanguage.HINGLISH -> MayraLanguage.ENGLISH
            MayraLanguage.ENGLISH -> MayraLanguage.HINDI
        }
        updateLanguage(next)
    }

    fun updatePersonality(personality: MayraPersonality) {
        viewModelScope.launch { preferences.updatePersonality(personality) }
    }

    fun toggleGirlfriendMode() {
        val next = if (_uiState.value.settings.personality == MayraPersonality.GIRLFRIEND) {
            MayraPersonality.FRIENDLY
        } else {
            MayraPersonality.GIRLFRIEND
        }
        updatePersonality(next)
    }

    fun setGirlfriendMode(enabled: Boolean) {
        updatePersonality(if (enabled) MayraPersonality.GIRLFRIEND else MayraPersonality.FRIENDLY)
    }

    fun updateThemeMode(themeMode: MayraThemeMode) {
        viewModelScope.launch { preferences.updateThemeMode(themeMode) }
    }

    fun updateAiMode(mode: AiBackendMode) {
        viewModelScope.launch { preferences.updateAiMode(mode) }
    }

    fun updateGeminiModel(model: String) {
        viewModelScope.launch { preferences.updateGeminiModel(model) }
    }

    fun updateUserName(name: String) {
        viewModelScope.launch { preferences.updateUserName(name) }
    }

    fun updateNickname(nickname: String) {
        viewModelScope.launch { preferences.updateNickname(nickname) }
    }

    fun updatePreferOfflineStt(prefer: Boolean) {
        viewModelScope.launch { preferences.updatePreferOfflineStt(prefer) }
    }

    fun updateCartesiaEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.updateCartesiaEnabled(enabled) }
    }

    fun updateCartesiaVoiceId(voiceId: String) {
        viewModelScope.launch { preferences.updateCartesiaVoiceId(voiceId) }
    }

    fun saveCartesiaApiKey(rawKey: String) {
        val trimmed = SecureKeyStore.sanitizeKey(rawKey)
        secureKeyStore.saveCartesiaApiKey(trimmed)
        _uiState.update { it.copy(hasCartesiaApiKey = trimmed.isNotEmpty()) }
    }

    fun clearCartesiaApiKey() {
        secureKeyStore.clearCartesiaApiKey()
        _uiState.update { it.copy(hasCartesiaApiKey = false) }
    }

    fun completeReminder(id: Long) {
        viewModelScope.launch { reminderRepository.markCompleted(id) }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch { reminderRepository.deleteReminder(id) }
    }

    fun updateMood(mood: MayraMood) {
        viewModelScope.launch { preferences.updateMood(mood) }
    }

    fun updateShowFeaturesCard(show: Boolean) {
        viewModelScope.launch { preferences.updateShowFeaturesCard(show) }
    }

    fun updateConciseVoiceMode(enabled: Boolean) {
        viewModelScope.launch { preferences.updateConciseVoiceMode(enabled) }
    }

    fun updateMemoryRecallEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.updateMemoryRecallEnabled(enabled) }
    }

    fun updateHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.updateHapticFeedbackEnabled(enabled) }
    }

    fun toggleAutoSpeak() {
        val next = !_uiState.value.settings.autoSpeak
        if (!next) stopSpeaking()
        viewModelScope.launch { preferences.updateAutoSpeak(next) }
    }

    fun updateAutoSpeak(enabled: Boolean) {
        if (!enabled) stopSpeaking()
        viewModelScope.launch { preferences.updateAutoSpeak(enabled) }
    }

    fun updateVoicePitch(pitch: Float) {
        viewModelScope.launch { preferences.updateVoicePitch(pitch) }
    }

    fun updateSpeechRate(rate: Float) {
        viewModelScope.launch { preferences.updateSpeechRate(rate) }
    }

    fun selectVoice(voiceName: String) {
        viewModelScope.launch { preferences.updateSelectedVoice(voiceName) }
    }

    fun selectSkillCatalogSource(source: CatalogSource) {
        viewModelScope.launch {
            val cached = remoteCatalogManager.fetchCachedSkillsCatalog(source)
            _uiState.update { state ->
                state.copy(
                    remoteStore = state.remoteStore.copy(
                        selectedSkillSource = source,
                        catalogSkills = cached,
                        skillsError = null,
                        statusNotice = null,
                    )
                )
            }
            refreshSkillsCatalog(source)
        }
    }

    fun refreshSkillsCatalog(source: CatalogSource = _uiState.value.remoteStore.selectedSkillSource) {
        viewModelScope.launch {
            _uiState.update { it.copy(remoteStore = it.remoteStore.copy(isLoadingSkills = true, skillsError = null, statusNotice = null)) }
            try {
                val list = remoteCatalogManager.fetchSkillsCatalog(source)
                val sizeKb = remoteCatalogManager.getCacheSizeKb()
                _uiState.update {
                    it.copy(
                        remoteStore = it.remoteStore.copy(
                            catalogSkills = list,
                            isLoadingSkills = false,
                            skillsError = null,
                            statusNotice = "Loaded ${list.size} skills from ${source.label}",
                            cacheSizeKb = sizeKb,
                        )
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        remoteStore = it.remoteStore.copy(
                            isLoadingSkills = false,
                            skillsError = e.localizedMessage ?: "Skills catalog fetch failed.",
                        )
                    )
                }
            }
        }
    }

    fun installRemoteSkill(entry: RemoteSkillEntry) {
        viewModelScope.launch {
            _uiState.update { it.copy(remoteStore = it.remoteStore.copy(busyItemKey = entry.key, skillsError = null, statusNotice = null)) }
            try {
                remoteCatalogManager.installRemoteSkill(entry)
                val all = remoteCatalogManager.loadInstalledSkills()
                val sizeKb = remoteCatalogManager.getCacheSizeKb()
                _uiState.update {
                    it.copy(
                        remoteStore = it.remoteStore.copy(
                            installedSkills = all,
                            busyItemKey = null,
                            statusNotice = "Installed '${entry.title}' (SHA-256 verified)",
                            cacheSizeKb = sizeKb,
                        )
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        remoteStore = it.remoteStore.copy(
                            busyItemKey = null,
                            skillsError = e.localizedMessage ?: "Skill install failed.",
                        )
                    )
                }
            }
        }
    }

    fun toggleRemoteSkill(skillKey: String, enabled: Boolean) {
        viewModelScope.launch {
            val updated = remoteCatalogManager.toggleSkillEnabled(skillKey, enabled)
            _uiState.update { it.copy(remoteStore = it.remoteStore.copy(installedSkills = updated)) }
        }
    }

    fun removeRemoteSkill(skillKey: String) {
        viewModelScope.launch {
            val updated = remoteCatalogManager.removeSkill(skillKey)
            val sizeKb = remoteCatalogManager.getCacheSizeKb()
            _uiState.update {
                it.copy(
                    remoteStore = it.remoteStore.copy(
                        installedSkills = updated,
                        cacheSizeKb = sizeKb,
                        statusNotice = "Skill removed",
                    )
                )
            }
        }
    }

    fun refreshMayaMarket() {
        viewModelScope.launch {
            _uiState.update { it.copy(remoteStore = it.remoteStore.copy(isLoadingMarket = true, marketError = null)) }
            try {
                val list = remoteCatalogManager.fetchMayaMarketCatalog()
                val sizeKb = remoteCatalogManager.getCacheSizeKb()
                _uiState.update {
                    it.copy(
                        remoteStore = it.remoteStore.copy(
                            marketPlugins = list,
                            isLoadingMarket = false,
                            marketError = null,
                            cacheSizeKb = sizeKb,
                        )
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        remoteStore = it.remoteStore.copy(
                            isLoadingMarket = false,
                            marketError = e.localizedMessage ?: "Maya Market fetch failed.",
                        )
                    )
                }
            }
        }
    }

    fun installMarketPlugin(plugin: RemoteMarketPlugin) {
        viewModelScope.launch {
            try {
                val updated = remoteCatalogManager.installMarketPlugin(plugin)
                val sizeKb = remoteCatalogManager.getCacheSizeKb()
                _uiState.update {
                    it.copy(
                        remoteStore = it.remoteStore.copy(
                            installedMarketPlugins = updated,
                            cacheSizeKb = sizeKb,
                            marketError = null,
                        )
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        remoteStore = it.remoteStore.copy(
                            marketError = e.localizedMessage ?: "Failed to add market item.",
                        )
                    )
                }
            }
        }
    }

    fun toggleMarketPlugin(name: String, enabled: Boolean) {
        viewModelScope.launch {
            val updated = remoteCatalogManager.toggleMarketPluginEnabled(name, enabled)
            _uiState.update { it.copy(remoteStore = it.remoteStore.copy(installedMarketPlugins = updated)) }
        }
    }

    fun removeMarketPlugin(name: String) {
        viewModelScope.launch {
            val updated = remoteCatalogManager.removeMarketPlugin(name)
            val sizeKb = remoteCatalogManager.getCacheSizeKb()
            _uiState.update {
                it.copy(
                    remoteStore = it.remoteStore.copy(
                        installedMarketPlugins = updated,
                        cacheSizeKb = sizeKb,
                    )
                )
            }
        }
    }

    fun clearRemoteCache() {
        viewModelScope.launch {
            val sizeKb = remoteCatalogManager.clearIndexCache()
            _uiState.update {
                it.copy(
                    remoteStore = it.remoteStore.copy(
                        cacheSizeKb = sizeKb,
                        statusNotice = "Index cache cleared",
                    )
                )
            }
        }
    }

    fun openOnboarding(initialPage: Int = 2) {
        _uiState.update {
            it.copy(
                activeSheet = MayraSheet.NONE,
                showOnboardingOverride = true,
                onboardingInitialPage = initialPage,
            )
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferences.updateOnboardingCompleted(true)
            _uiState.update {
                it.copy(
                    showOnboardingOverride = false,
                    onboardingInitialPage = 0,
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceLoopRearmJob?.cancel()
        neuralSpeakJob?.cancel()
        bargeInMonitor.stop()
        activeGenerationJob?.cancel()
        keyTestJob?.cancel()
        try {
            networkCallback?.let { connectivityManager?.unregisterNetworkCallback(it) }
        } catch (_: Exception) {
        }
        speechListener.destroy()
        voiceSpeaker.shutdown()
    }
}
