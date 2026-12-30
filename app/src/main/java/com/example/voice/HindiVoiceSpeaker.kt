package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.model.MayraLanguage
import com.example.model.VoiceOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

private const val TAG = "HindiVoiceSpeaker"

class HindiVoiceSpeaker(
    context: Context,
    private val onSpeakingFinished: () -> Unit = {},
) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = TextToSpeech(appContext, this)
    private val cartesiaClient = CartesiaTtsClient(appContext)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var currentPitch: Float = 1.12f
    private var currentRate: Float = 0.86f
    private var currentSoftVolume: Float = 0.92f
    private var currentSoftVoice: Boolean = true
    private var preferredVoiceName: String = ""
    private var currentLanguage: MayraLanguage = MayraLanguage.HINGLISH
    private var deviceVoices: List<Voice> = emptyList()

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            stop()
        }
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(focusListener)
                    .build()
                    .also { focusRequest = it }
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            }
        } catch (_: Exception) {
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(focusListener)
            }
        } catch (_: Exception) {
        }
    }

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _activeUtteranceId = MutableStateFlow<String?>(null)
    val activeUtteranceId: StateFlow<String?> = _activeUtteranceId.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<VoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<VoiceOption>> = _availableVoices.asStateFlow()

    private val _activeVoiceLabel = MutableStateFlow("हिंदी (Auto Female)")
    val activeVoiceLabel: StateFlow<String> = _activeVoiceLabel.asStateFlow()

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            Log.e(TAG, "TextToSpeech init failed with status=$status")
            _isReady.value = false
            return
        }

        val engine = tts ?: return
        engine.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
                _activeUtteranceId.value = utteranceId
            }

            override fun onDone(utteranceId: String?) {
                abandonAudioFocus()
                _isSpeaking.value = false
                _activeUtteranceId.value = null
                onSpeakingFinished()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                abandonAudioFocus()
                _isSpeaking.value = false
                _activeUtteranceId.value = null
                onSpeakingFinished()
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                Log.e(TAG, "TTS playback error code=$errorCode for id=$utteranceId")
                abandonAudioFocus()
                _isSpeaking.value = false
                _activeUtteranceId.value = null
                onSpeakingFinished()
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                if (!interrupted) abandonAudioFocus()
                _isSpeaking.value = false
                _activeUtteranceId.value = null
            }
        })

        deviceVoices = engine.voices?.toList().orEmpty()
        refreshVoiceOptions()
        applyVoiceConfiguration(currentLanguage, preferredVoiceName, currentPitch, currentRate, currentSoftVoice)
        _isReady.value = true
    }

    private fun scoreFemaleHindiVoice(voice: Voice): Int {
        val localeLang = voice.locale?.language.orEmpty().lowercase(Locale.ROOT)
        val localeCountry = voice.locale?.country.orEmpty().lowercase(Locale.ROOT)
        val nameLower = voice.name.lowercase(Locale.ROOT)
        var score = 0

        if (localeLang == "hi" && localeCountry == "in") score += 100
        else if (localeLang == "hi") score += 80
        else if (localeLang == "en" && localeCountry == "in") score += 25

        val femaleHints = listOf(
            "female", "woman", "hia", "hie", "hic", "hif", "hig", "cfn",
            "swara", "aditi", "neha", "sangeeta", "lekha", "kalpana", "priya", "ananya", "kanya",
        )
        val maleHints = listOf(
            "male", "man", "hib", "hid", "madhur", "prabhat", "ravi", "arjun", "rahul",
        )

        val isMale = maleHints.any { hint ->
            // Match word or hyphen token so "female" doesn't match "male"
            nameLower.contains("-$hint") || nameLower.contains("_$hint") ||
                nameLower == hint || nameLower.endsWith(hint) && !nameLower.contains("female")
        }
        val isFemale = femaleHints.any { hint ->
            nameLower.contains("-$hint") || nameLower.contains("_$hint") ||
                nameLower.contains(hint)
        }

        if (isFemale) score += 50
        if (isMale) score -= 45

        // Prefer offline local voices slightly for instant low-latency playback
        if (!voice.isNetworkConnectionRequired) score += 12
        if (voice.quality >= Voice.QUALITY_HIGH) score += 10
        else if (voice.quality >= Voice.QUALITY_NORMAL) score += 5

        return score
    }

    private fun formatVoiceLabel(voice: Voice, index: Int): String {
        val locale = voice.locale
        val langLabel = when (locale.language.lowercase(Locale.ROOT)) {
            "hi" -> "हिंदी"
            "en" -> if (locale.country.equals("IN", ignoreCase = true)) "Indian EN" else "EN"
            else -> locale.displayLanguage
        }
        val nameLower = voice.name.lowercase(Locale.ROOT)
        val genderTag = when {
            nameLower.contains("female") || nameLower.contains("hia") ||
                nameLower.contains("hie") || nameLower.contains("hic") ||
                nameLower.contains("swara") || nameLower.contains("aditi") ||
                nameLower.contains("neha") || nameLower.contains("sangeeta") ||
                nameLower.contains("lekha") || nameLower.contains("kalpana") -> "Female"
            nameLower.contains("-male") || nameLower.contains("_male") ||
                nameLower.contains("hib") || nameLower.contains("hid") -> "Alt"
            else -> "Voice ${index + 1}"
        }
        val modeTag = if (voice.isNetworkConnectionRequired) "HD" else "Local"
        return "$langLabel · $genderTag ($modeTag)"
    }

    private fun refreshVoiceOptions() {
        val filtered = deviceVoices
            .filter { voice ->
                val lang = voice.locale?.language.orEmpty().lowercase(Locale.ROOT)
                val country = voice.locale?.country.orEmpty().lowercase(Locale.ROOT)
                lang == "hi" || (lang == "en" && country == "in")
            }
            .sortedByDescending { scoreFemaleHindiVoice(it) }
            .distinctBy { it.name }
            .take(8)

        _availableVoices.value = filtered.mapIndexed { index, voice ->
            VoiceOption(
                name = voice.name,
                label = formatVoiceLabel(voice, index),
                localeTag = voice.locale?.toLanguageTag().orEmpty(),
                isFemalePreferred = scoreFemaleHindiVoice(voice) >= 120,
                isNetwork = voice.isNetworkConnectionRequired,
            )
        }
    }

    fun applyVoiceConfiguration(
        language: MayraLanguage,
        selectedVoiceName: String,
        pitch: Float,
        rate: Float,
        softVoice: Boolean = false,
    ) {
        currentLanguage = language
        preferredVoiceName = selectedVoiceName
        currentSoftVoice = softVoice
        // Gently soften cadence, warm pitch, and lower harshness in Girlfriend / Cute Maya Mode
        val effectivePitch = if (softVoice) pitch * 1.07f else pitch
        val effectiveRate = if (softVoice) rate * 0.88f else rate
        currentPitch = effectivePitch.coerceIn(0.85f, 1.25f)
        currentRate = effectiveRate.coerceIn(0.75f, 1.20f)
        currentSoftVolume = if (softVoice) 0.90f else 1.0f

        val engine = tts ?: return
        if (!_isReady.value && deviceVoices.isEmpty()) {
            return
        }

        engine.setPitch(currentPitch)
        engine.setSpeechRate(currentRate)

        val targetLocale = when (language) {
            MayraLanguage.HINDI, MayraLanguage.HINGLISH -> Locale.forLanguageTag("hi-IN")
            MayraLanguage.ENGLISH -> Locale.forLanguageTag("en-IN")
        }

        val explicitlyPicked = if (selectedVoiceName.isNotBlank()) {
            deviceVoices.find { it.name == selectedVoiceName }
        } else {
            null
        }

        val chosenVoice = explicitlyPicked ?: run {
            val langVoices = deviceVoices.filter { voice ->
                val lang = voice.locale?.language.orEmpty().lowercase(Locale.ROOT)
                when (language) {
                    MayraLanguage.HINDI, MayraLanguage.HINGLISH -> lang == "hi"
                    MayraLanguage.ENGLISH -> lang == "en" && voice.locale?.country.equals("IN", ignoreCase = true)
                }
            }
            langVoices.maxByOrNull { scoreFemaleHindiVoice(it) }
                ?: deviceVoices.filter { it.locale?.language.equals("hi", ignoreCase = true) }
                    .maxByOrNull { scoreFemaleHindiVoice(it) }
        }

        if (chosenVoice != null) {
            try {
                engine.voice = chosenVoice
                val option = _availableVoices.value.find { it.name == chosenVoice.name }
                _activeVoiceLabel.value = option?.label ?: formatVoiceLabel(chosenVoice, 0)
            } catch (e: Exception) {
                Log.w(TAG, "Unable to apply voice ${chosenVoice.name}", e)
                try {
                    engine.language = targetLocale
                } catch (inner: Exception) {
                    Log.w(TAG, "Unable to fallback TTS language", inner)
                }
                _activeVoiceLabel.value = if (language == MayraLanguage.ENGLISH) "Indian EN" else "हिंदी (Auto Female)"
            }
        } else {
            try {
                val result = engine.setLanguage(targetLocale)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.w(TAG, "Target locale $targetLocale not fully available; falling back to default")
                    engine.language = Locale.forLanguageTag("hi-IN")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Unable to set TTS language $targetLocale", e)
            }
            _activeVoiceLabel.value = if (language == MayraLanguage.ENGLISH) "Indian EN (Default)" else "हिंदी (Default)"
        }
    }

    /** Blocking IO helper to try Cartesia neural voice first; returns false to fall back to offline Android TTS. */
    fun trySpeakNeuralBlocking(
        rawText: String,
        utteranceId: String,
        apiKey: String,
        voiceId: String,
    ): Boolean {
        val cleaned = SpeechTextNormalizer.normalize(rawText, allowNonverbalTags = false, expandNumbers = true)
        if (cleaned.isBlank()) return true
        val localeTag = SpeechTextNormalizer.detectLocaleTag(cleaned, currentLanguage)
        requestAudioFocus()
        val ok = cartesiaClient.trySynthesizeAndPlay(
            text = cleaned,
            apiKey = apiKey,
            voiceId = voiceId,
            languageCode = localeTag,
            onStarted = {
                _isSpeaking.value = true
                _activeUtteranceId.value = utteranceId
            },
            onFinished = {
                abandonAudioFocus()
                _isSpeaking.value = false
                _activeUtteranceId.value = null
                onSpeakingFinished()
            },
        )
        if (!ok) abandonAudioFocus()
        return ok
    }

    fun speak(rawText: String, utteranceId: String = "mayra_${System.currentTimeMillis()}") {
        cartesiaClient.stop()
        val engine = tts ?: return
        if (!_isReady.value) {
            Log.w(TAG, "TTS not ready yet")
            return
        }

        val cleaned = SpeechTextNormalizer.normalize(rawText, allowNonverbalTags = false, expandNumbers = true)
        if (cleaned.isBlank()) return

        try {
            requestAudioFocus()
            // Switch locale dynamically per reply when no explicit voice was forced
            if (preferredVoiceName.isBlank()) {
                val detectedTag = SpeechTextNormalizer.detectLocaleTag(cleaned, currentLanguage)
                try {
                    engine.language = Locale.forLanguageTag(detectedTag)
                } catch (_: Exception) {
                }
            }
            engine.setPitch(currentPitch)
            engine.setSpeechRate(currentRate)

            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, currentSoftVolume)
            }
            _isSpeaking.value = true
            _activeUtteranceId.value = utteranceId
            engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        } catch (e: Exception) {
            Log.e(TAG, "TTS speak failed safely", e)
            abandonAudioFocus()
            _isSpeaking.value = false
            _activeUtteranceId.value = null
            onSpeakingFinished()
        }
    }

    fun stop() {
        cartesiaClient.stop()
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping TTS", e)
        } finally {
            abandonAudioFocus()
            _isSpeaking.value = false
            _activeUtteranceId.value = null
        }
    }

    fun shutdown() {
        cartesiaClient.stop()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            Log.w(TAG, "Error shutting down TTS", e)
        } finally {
            abandonAudioFocus()
            tts = null
            _isReady.value = false
            _isSpeaking.value = false
            _activeUtteranceId.value = null
        }
    }
}
