package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.MayraLanguage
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
    }

    val settingsFlow: Flow<MayraSettings> = context.mayraDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            MayraSettings(
                language = prefs[Keys.LANGUAGE]
                    ?.let { name -> MayraLanguage.entries.find { it.name == name } }
                    ?: MayraLanguage.HINDI,
                personality = prefs[Keys.PERSONALITY]
                    ?.let { name -> MayraPersonality.entries.find { it.name == name } }
                    ?: MayraPersonality.FRIENDLY,
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { name -> MayraThemeMode.entries.find { it.name == name } }
                    ?: MayraThemeMode.DARK,
                autoSpeak = prefs[Keys.AUTO_SPEAK] ?: true,
                voicePitch = (prefs[Keys.VOICE_PITCH] ?: 1.06f).coerceIn(0.8f, 1.3f),
                speechRate = (prefs[Keys.SPEECH_RATE] ?: 0.96f).coerceIn(0.7f, 1.3f),
                selectedVoiceName = prefs[Keys.SELECTED_VOICE].orEmpty(),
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
}
