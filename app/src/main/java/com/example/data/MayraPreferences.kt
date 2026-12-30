package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AiBackendMode
import com.example.model.DEFAULT_GEMINI_MODEL
import com.example.model.MayraLanguage
import com.example.model.MayraMood
import com.example.model.MayraPersonality
import com.example.model.MayraSettings
import com.example.model.MayraThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.mayraDataStore: DataStore<Preferences> by preferencesDataStore(name = "mayra_settings")

class MayraPreferences(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val PERSONALITY = stringPreferencesKey("personality")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SELECTED_VOICE = stringPreferencesKey("selected_voice")
        val AI_MODE = stringPreferencesKey("ai_mode")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val USER_NAME = stringPreferencesKey("user_name")
        val NICKNAME = stringPreferencesKey("nickname")
        val MOOD = stringPreferencesKey("mood")
        val SHOW_FEATURES_CARD = booleanPreferencesKey("show_features_card")
        val CONCISE_VOICE_MODE = booleanPreferencesKey("concise_voice_mode")
        val MEMORY_RECALL_ENABLED = booleanPreferencesKey("memory_recall_enabled")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PREFER_OFFLINE_STT = booleanPreferencesKey("prefer_offline_stt")
        val CARTESIA_ENABLED = booleanPreferencesKey("cartesia_enabled")
        val CARTESIA_VOICE_ID = stringPreferencesKey("cartesia_voice_id")
    }

    val settingsFlow: Flow<MayraSettings> = context.mayraDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            MayraSettings(
                language = prefs[Keys.LANGUAGE]
                    ?.let { name -> MayraLanguage.entries.find { it.name == name } }
                    ?: MayraLanguage.HINGLISH,
                personality = prefs[Keys.PERSONALITY]
                    ?.let { name -> MayraPersonality.entries.find { it.name == name } }
                    ?: MayraPersonality.GIRLFRIEND,
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { name -> MayraThemeMode.entries.find { it.name == name } }
                    ?: MayraThemeMode.DARK,
                autoSpeak = prefs[Keys.AUTO_SPEAK] ?: true,
                voicePitch = (prefs[Keys.VOICE_PITCH] ?: 1.08f).coerceIn(0.8f, 1.3f),
                speechRate = (prefs[Keys.SPEECH_RATE] ?: 0.94f).coerceIn(0.7f, 1.3f),
                selectedVoiceName = prefs[Keys.SELECTED_VOICE].orEmpty(),
                aiMode = prefs[Keys.AI_MODE]
                    ?.let { name -> AiBackendMode.entries.find { it.name == name } }
                    ?: AiBackendMode.GEMINI_BYOK,
                geminiModel = prefs[Keys.GEMINI_MODEL]?.trim().orEmpty()
                    .ifEmpty { DEFAULT_GEMINI_MODEL },
                userName = prefs[Keys.USER_NAME]?.trim().orEmpty()
                    .ifEmpty { "Akash" },
                nickname = prefs[Keys.NICKNAME]?.trim().orEmpty().take(24),
                mood = prefs[Keys.MOOD]
                    ?.let { name -> MayraMood.entries.find { it.name == name } }
                    ?: MayraMood.HAPPY,
                showFeaturesCard = prefs[Keys.SHOW_FEATURES_CARD] ?: true,
                conciseVoiceMode = prefs[Keys.CONCISE_VOICE_MODE] ?: false,
                memoryRecallEnabled = prefs[Keys.MEMORY_RECALL_ENABLED] ?: true,
                hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK_ENABLED] ?: true,
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                preferOfflineStt = prefs[Keys.PREFER_OFFLINE_STT] ?: false,
                cartesiaEnabled = prefs[Keys.CARTESIA_ENABLED] ?: false,
                cartesiaVoiceId = prefs[Keys.CARTESIA_VOICE_ID]?.trim().orEmpty(),
            )
        }

    suspend fun updateLanguage(language: MayraLanguage) {
        context.mayraDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun updatePersonality(personality: MayraPersonality) {
        context.mayraDataStore.edit { it[Keys.PERSONALITY] = personality.name }
    }

    suspend fun updateThemeMode(themeMode: MayraThemeMode) {
        context.mayraDataStore.edit { it[Keys.THEME_MODE] = themeMode.name }
    }

    suspend fun updateAutoSpeak(enabled: Boolean) {
        context.mayraDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun updateVoicePitch(pitch: Float) {
        context.mayraDataStore.edit { it[Keys.VOICE_PITCH] = pitch.coerceIn(0.8f, 1.3f) }
    }

    suspend fun updateSpeechRate(rate: Float) {
        context.mayraDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.7f, 1.3f) }
    }

    suspend fun updateSelectedVoice(voiceName: String) {
        context.mayraDataStore.edit { it[Keys.SELECTED_VOICE] = voiceName }
    }

    suspend fun updateAiMode(mode: AiBackendMode) {
        context.mayraDataStore.edit { it[Keys.AI_MODE] = mode.name }
    }

    suspend fun updateGeminiModel(model: String) {
        val cleaned = model.trim().ifEmpty { DEFAULT_GEMINI_MODEL }
        context.mayraDataStore.edit { it[Keys.GEMINI_MODEL] = cleaned }
    }

    suspend fun updateUserName(name: String) {
        val cleaned = name.trim().ifEmpty { "Akash" }.take(32)
        context.mayraDataStore.edit { it[Keys.USER_NAME] = cleaned }
    }

    suspend fun updateMood(mood: MayraMood) {
        context.mayraDataStore.edit { it[Keys.MOOD] = mood.name }
    }

    suspend fun updateShowFeaturesCard(show: Boolean) {
        context.mayraDataStore.edit { it[Keys.SHOW_FEATURES_CARD] = show }
    }

    suspend fun updateConciseVoiceMode(enabled: Boolean) {
        context.mayraDataStore.edit { it[Keys.CONCISE_VOICE_MODE] = enabled }
    }

    suspend fun updateMemoryRecallEnabled(enabled: Boolean) {
        context.mayraDataStore.edit { it[Keys.MEMORY_RECALL_ENABLED] = enabled }
    }

    suspend fun updateHapticFeedbackEnabled(enabled: Boolean) {
        context.mayraDataStore.edit { it[Keys.HAPTIC_FEEDBACK_ENABLED] = enabled }
    }

    suspend fun updateOnboardingCompleted(completed: Boolean) {
        context.mayraDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun updateNickname(nickname: String) {
        context.mayraDataStore.edit { it[Keys.NICKNAME] = nickname.trim().take(24) }
    }

    suspend fun updatePreferOfflineStt(prefer: Boolean) {
        context.mayraDataStore.edit { it[Keys.PREFER_OFFLINE_STT] = prefer }
    }

    suspend fun updateCartesiaEnabled(enabled: Boolean) {
        context.mayraDataStore.edit { it[Keys.CARTESIA_ENABLED] = enabled }
    }

    suspend fun updateCartesiaVoiceId(voiceId: String) {
        context.mayraDataStore.edit { it[Keys.CARTESIA_VOICE_ID] = voiceId.trim().take(128) }
    }
}
