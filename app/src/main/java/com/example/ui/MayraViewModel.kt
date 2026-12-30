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
import com.example.ai.MissingApiKeyException
import com.example.data.ChatHistoryRepository
import com.example.data.MayraDatabase
import com.example.data.MayraPreferences
import com.example.data.MemoryRepository
import com.example.data.SecureKeyStore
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
    private val aiRepository = MayraAiRepository(application)

    private val _uiState = MutableStateFlow(MayraUiState())
    val uiState: StateFlow<MayraUiState> = _uiState.asStateFlow()

    private var activeGenerationJob: Job? = null
    private var keyTestJob: Job? = null
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private val voiceSpeaker = HindiVoiceSpeaker(
        context = application,
        onSpeakingFinished = {
            _uiState.update { state ->
                if (state.status == AssistantStatus.SPEAKING) {
                    state.copy(status = AssistantStatus.IDLE, activeSpeakingMessageId = null)
                } else {
                    state.copy(activeSpeakingMessageId = null)
                }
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
            _uiState.update { it.copy(liveTranscript = spokenText, audioLevel = 0f) }
            sendPrompt(spokenText)
        },
        onError = { message ->
            _uiState.update {
                it.copy(
                    status = AssistantStatus.IDLE,
                    audioLevel = 0f,
                    errorMessage = message,
                )
            }
        },
    )

    init {
        val storedKey = secureKeyStore.readGeminiApiKey()
        _uiState.update {
            it.copy(
                isSpeechAvailable = speechListener.isAvailable,
                hasGeminiApiKey = !storedKey.isNullOrBlank(),
                geminiApiKeyMasked = SecureKeyStore.maskKey(storedKey),
                isOnline = checkCurrentOnline(application),
                lastCrashLog = com.example.data.CrashLogStore.read(application),
            )
        }

        registerNetworkObserver(application)

        viewModelScope.launch {
            preferences.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
                voiceSpeaker.applyVoiceConfiguration(
                    language = settings.language,
                    selectedVoiceName = settings.selectedVoiceName,
                    pitch = settings.voicePitch,
                    rate = settings.speechRate,
                    softVoice = settings.personality == MayraPersonality.GIRLFRIEND,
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

    fun startListening() {
        voiceSpeaker.stop()
        activeGenerationJob?.cancel()
        _uiState.update {
            it.copy(
                status = AssistantStatus.LISTENING,
                liveTranscript = "",
                errorMessage = null,
                streamingReply = "",
                isComposerExpanded = false,
            )
        }
        speechListener.startListening(_uiState.value.settings.language)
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
        voiceSpeaker.stop()
        speechListener.cancel()
        activeGenerationJob?.cancel()
        _uiState.update {
            it.copy(
                status = AssistantStatus.IDLE,
                streamingReply = "",
                audioLevel = 0f,
                activeSpeakingMessageId = null,
            )
        }
    }

    fun stopSpeaking() {
        voiceSpeaker.stop()
        _uiState.update {
            it.copy(
                status = if (it.status == AssistantStatus.SPEAKING) AssistantStatus.IDLE else it.status,
                activeSpeakingMessageId = null,
            )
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
        val s = _uiState.value.settings
        voiceSpeaker.applyVoiceConfiguration(
            language = s.language,
            selectedVoiceName = s.selectedVoiceName,
            pitch = s.voicePitch,
            rate = s.speechRate,
            softVoice = s.personality == MayraPersonality.GIRLFRIEND,
        )
        _uiState.update {
            it.copy(
                status = AssistantStatus.SPEAKING,
                activeSpeakingMessageId = message.id,
            )
        }
        voiceSpeaker.speak(message.text, utteranceId = "msg_${message.id}")
    }

    fun testMayraVoice() {
        speechListener.cancel()
        val s = _uiState.value.settings
        voiceSpeaker.applyVoiceConfiguration(
            language = s.language,
            selectedVoiceName = s.selectedVoiceName,
            pitch = s.voicePitch,
            rate = s.speechRate,
            softVoice = s.personality == MayraPersonality.GIRLFRIEND,
        )
        _uiState.update { it.copy(status = AssistantStatus.SPEAKING, activeSpeakingMessageId = -99L) }
        voiceSpeaker.speak(sampleGreetingFor(s.language, s.personality), utteranceId = "voice_test")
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
                chatRepository.addMessage(MessageRole.USER, prompt)
            }

            try {
                val reply = aiRepository.sendMessageStream(
                    aiMode = currentSettings.aiMode,
                    apiKey = apiKey,
                    modelName = currentSettings.geminiModel,
                    userMessage = prompt,
                    history = historySnapshot,
                    language = currentSettings.language,
                    personality = currentSettings.personality,
                    mood = currentSettings.mood,
                    userName = currentSettings.userName,
                    conciseVoiceMode = currentSettings.conciseVoiceMode,
                    memories = memoriesSnapshot,
                    onPartialReply = { partial ->
                        _uiState.update { it.copy(streamingReply = partial) }
                    },
                )

                val savedId = chatRepository.addMessage(MessageRole.MAYRA, reply)
                _uiState.update {
                    it.copy(
                        streamingReply = "",
                        liveTranscript = "",
                        lastFailedPrompt = null,
                        errorMessage = null,
                    )
                }

                if (_uiState.value.settings.autoSpeak) {
                    _uiState.update {
                        it.copy(
                            status = AssistantStatus.SPEAKING,
                            activeSpeakingMessageId = savedId,
                        )
                    }
                    voiceSpeaker.speak(reply, utteranceId = "msg_$savedId")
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

    override fun onCleared() {
        super.onCleared()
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
