package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.MayraAiRepository
import com.example.data.ChatHistoryRepository
import com.example.data.MayraDatabase
import com.example.data.MayraPreferences
import com.example.model.AppScreen
import com.example.model.AssistantStatus
import com.example.model.ChatMessage
import com.example.model.MayraLanguage
import com.example.model.MayraPersonality
import com.example.model.MayraThemeMode
import com.example.model.MayraUiState
import com.example.model.MessageRole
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
    private val chatRepository = ChatHistoryRepository(
        MayraDatabase.getInstance(application).chatMessageDao()
    )
    private val aiRepository = MayraAiRepository()

    private val _uiState = MutableStateFlow(MayraUiState())
    val uiState: StateFlow<MayraUiState> = _uiState.asStateFlow()

    private var activeGenerationJob: Job? = null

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
        _uiState.update { it.copy(isSpeechAvailable = speechListener.isAvailable) }

        viewModelScope.launch {
            preferences.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
                voiceSpeaker.applyVoiceConfiguration(
                    language = settings.language,
                    selectedVoiceName = settings.selectedVoiceName,
                    pitch = settings.voicePitch,
                    rate = settings.speechRate,
                )
            }
        }

        viewModelScope.launch {
            chatRepository.messagesFlow.collect { messages ->
                _uiState.update { it.copy(messages = messages) }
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

    fun navigateTo(screen: AppScreen) {
        _uiState.update { it.copy(currentScreen = screen) }
    }

    fun setShowSettingsSheet(show: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = show) }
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

    fun cancelListening() {
        speechListener.cancel()
        _uiState.update {
            it.copy(
                status = AssistantStatus.IDLE,
                liveTranscript = "",
                audioLevel = 0f,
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

    fun speakMessage(message: ChatMessage) {
        speechListener.cancel()
        val s = _uiState.value.settings
        voiceSpeaker.applyVoiceConfiguration(
            language = s.language,
            selectedVoiceName = s.selectedVoiceName,
            pitch = s.voicePitch,
            rate = s.speechRate,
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
        )
        _uiState.update { it.copy(status = AssistantStatus.SPEAKING, activeSpeakingMessageId = -99L) }
        voiceSpeaker.speak(s.language.sampleGreeting, utteranceId = "voice_test")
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

        val historySnapshot = _uiState.value.messages
        val currentSettings = _uiState.value.settings

        activeGenerationJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    status = AssistantStatus.THINKING,
                    streamingReply = "",
                    errorMessage = null,
                    lastFailedPrompt = null,
                    activeSpeakingMessageId = null,
                    liveTranscript = prompt,
                )
            }

            if (recordUserMessage) {
                chatRepository.addMessage(MessageRole.USER, prompt)
            }

            try {
                val reply = aiRepository.sendMessageStream(
                    userMessage = prompt,
                    history = historySnapshot,
                    language = currentSettings.language,
                    personality = currentSettings.personality,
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
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Mayra generation timed out after fallback", e)
                _uiState.update {
                    it.copy(
                        status = AssistantStatus.ERROR,
                        streamingReply = "",
                        errorMessage = "मायरा का जवाब आने में थोड़ा समय लग गया। कृपया फिर कोशिश करें।",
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
                            ?: "मायरा अभी जवाब नहीं दे सकी। कृपया अपना इंटरनेट जाँचें और फिर कोशिश करें।",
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

    fun updateLanguage(language: MayraLanguage) {
        viewModelScope.launch {
            preferences.updateLanguage(language)
            // Reset manual voice override when switching between Hindi and English so auto female picker runs cleanly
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

    fun updateThemeMode(themeMode: MayraThemeMode) {
        viewModelScope.launch { preferences.updateThemeMode(themeMode) }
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
        speechListener.destroy()
        voiceSpeaker.shutdown()
    }
}
