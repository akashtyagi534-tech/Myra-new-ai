package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.example.model.MayraLanguage
import java.util.Locale

private const val TAG = "HindiSpeechListener"

class HindiSpeechListener(
    context: Context,
    private val onReadyForSpeech: () -> Unit,
    private val onRmsChanged: (Float) -> Unit,
    private val onPartialResult: (String) -> Unit,
    private val onFinalResult: (String) -> Unit,
    private val onError: (String) -> Unit,
) {
    private val appContext = context.applicationContext
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false

    val isAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(appContext)

    private fun ensureRecognizer(): SpeechRecognizer? {
        if (!isAvailable) return null
        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        isListening = true
                        onReadyForSpeech()
                    }

                    override fun onBeginningOfSpeech() = Unit

                    override fun onRmsChanged(rmsdB: Float) {
                        // Typical speech RMS ranges from -2dB (silence) to 10dB (loud)
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        onRmsChanged(normalized)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        onRmsChanged(0f)
                    }

                    override fun onError(error: Int) {
                        isListening = false
                        onRmsChanged(0f)
                        val message = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH ->
                                "माफ़ कीजिए, आवाज़ साफ़ सुनाई नहीं दी। फिर से बोलें।"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                                "मैंने कुछ सुना नहीं। माइक दबाकर फिर से बोलें।"
                            SpeechRecognizer.ERROR_AUDIO ->
                                "ऑडियो रिकॉर्ड करने में दिक्कत आई।"
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "इंटरनेट कनेक्शन जाँचें और फिर कोशिश करें।"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                "कृपया माइक्रोफ़ोन की अनुमति दें।"
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                                "माइक अभी व्यस्त है, एक पल बाद कोशिश करें।"
                            SpeechRecognizer.ERROR_CLIENT -> return
                            else -> "सुनने में दिक्कत आई। कृपया फिर से कोशिश करें।"
                        }
                        Log.w(TAG, "SpeechRecognizer error=$error ($message)")
                        onError(message)
                    }

                    override fun onResults(results: Bundle?) {
                        isListening = false
                        onRmsChanged(0f)
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull()?.trim().orEmpty()
                        if (text.isNotBlank()) {
                            onFinalResult(text)
                        } else {
                            onError("आवाज़ समझ नहीं आई। कृपया फिर से बोलें।")
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val partial = matches?.firstOrNull()?.trim().orEmpty()
                        if (partial.isNotBlank()) {
                            onPartialResult(partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
            }
        }
        return speechRecognizer
    }

    fun startListening(language: MayraLanguage, preferOffline: Boolean = false) {
        val recognizer = ensureRecognizer()
        if (recognizer == null) {
            onError("इस डिवाइस पर वॉइस रिकग्निशन उपलब्ध नहीं है। आप टाइप करके बात कर सकते हैं।")
            return
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            val localeTag = language.speechLocaleTag
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (language == MayraLanguage.ENGLISH) "Speak to Mayra" else "मायरा से बोलिए...",
            )
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1400L)
        }

        try {
            if (isListening) {
                recognizer.cancel()
            }
            recognizer.startListening(intent)
        } catch (e: Exception) {
            isListening = false
            Log.e(TAG, "Failed to start SpeechRecognizer for locale=${Locale.getDefault()}", e)
            onError("माइक शुरू नहीं हो सका। कृपया फिर कोशिश करें।")
        }
    }

    fun stopListening() {
        try {
            if (isListening) {
                speechRecognizer?.stopListening()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping SpeechRecognizer", e)
        }
    }

    fun cancel() {
        try {
            isListening = false
            onRmsChanged(0f)
            speechRecognizer?.cancel()
        } catch (e: Exception) {
            Log.w(TAG, "Error cancelling SpeechRecognizer", e)
        }
    }

    fun destroy() {
        try {
            isListening = false
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "Error destroying SpeechRecognizer", e)
        } finally {
            speechRecognizer = null
        }
    }
}
