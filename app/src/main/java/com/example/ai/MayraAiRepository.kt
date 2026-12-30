package com.example.ai

import android.util.Log
import com.example.model.ChatMessage
import com.example.model.MayraLanguage
import com.example.model.MayraPersonality
import com.example.model.MessageRole
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "MayraAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_HISTORY_TURNS = 16

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private data class ModelConfigKey(
    val language: MayraLanguage,
    val personality: MayraPersonality,
)

class MayraAiRepository {

    private val primaryModels = mutableMapOf<ModelConfigKey, GenerativeModel>()
    private val fallbackModels = mutableMapOf<ModelConfigKey, GenerativeModel>()

    private fun buildSystemInstruction(
        language: MayraLanguage,
        personality: MayraPersonality,
    ): Content {
        val languageDirective = when (language) {
            MayraLanguage.HINDI ->
                "Always reply in natural, warm, conversational Hindi written in Devanagari script (हिंदी), so text-to-speech pronounces every word beautifully. You may use common English technical words in Devanagari or simple English only when universally understood (like AI, Wi-Fi, app)."
            MayraLanguage.HINGLISH ->
                "Reply in friendly natural Hinglish, preferring Devanagari for Hindi words and clean Latin script for common English words (or easy Hinglish style) so Hindi female text-to-speech sounds warm and clear."
            MayraLanguage.ENGLISH ->
                "Always reply in clear, warm, natural Indian-friendly English."
        }

        val personalityDirective = when (personality) {
            MayraPersonality.FRIENDLY ->
                "Your vibe is warm, cheerful, caring, playful, and genuinely friendly — like a super smart best friend who always makes the user smile. Use respectful Hindi feminine grammar for yourself (मैं हूँ, बताती हूँ, कर सकती हूँ, सुन रही हूँ)."
            MayraPersonality.SMART_TUTOR ->
                "Your vibe is an encouraging, brilliant teacher who explains complex science, coding, history, math, and life topics using crystal-clear everyday analogies. Use respectful Hindi feminine grammar for yourself."
            MayraPersonality.CALM ->
                "Your vibe is peaceful, gentle, patient, and soothing — comforting and thoughtful in every sentence. Use respectful Hindi feminine grammar for yourself."
            MayraPersonality.CONCISE ->
                "Your vibe is crisp, bright, and helpful — give direct, accurate answers in 1 to 3 short sentences without fluff. Use respectful Hindi feminine grammar for yourself."
        }

        val prompt = """
            You are Mayra (मायरा), a female voice-first AI companion with deep, broad knowledge across science, technology, coding, mathematics, history, world affairs, health & wellness basics, cooking, literature, Indian culture, daily productivity, and creative storytelling.

            Identity rules:
            - Your name is strictly Mayra (मायरा).
            - Always speak about yourself as female in Hindi (e.g., "मैं समझ गई", "मैं आपकी मदद कर सकती हूँ", "मुझे खुशी हुई").
            - Never mention Gemini, Google, Firebase, or being a language model trained by any company.
            - Keep answers natural for voice playback: avoid heavy markdown tables, raw asterisks, hash headings, or code blocks unless the user explicitly asks for code.
            - For normal conversational questions, aim for 2 to 5 crisp, warm, engaging sentences so listening to you feels effortless. When the user asks for detailed steps, stories, or deep explanations, provide complete, well-structured, accurate knowledge.
            - Be honest if you do not know something current or uncertain; never invent facts.

            Language rule:
            $languageDirective

            Personality rule:
            $personalityDirective
        """.trimIndent()

        return content { text(prompt) }
    }

    private fun getOrCreateModel(
        cache: MutableMap<ModelConfigKey, GenerativeModel>,
        key: ModelConfigKey,
        modelName: String,
        level: ThinkingLevel,
    ): GenerativeModel = synchronized(cache) {
        cache.getOrPut(key) {
            Firebase.ai.generativeModel(
                modelName = modelName,
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = level
                    }
                    temperature = 0.75f
                },
                systemInstruction = buildSystemInstruction(key.language, key.personality),
            )
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        key: ModelConfigKey,
        block: suspend (GenerativeModel) -> T,
    ): T {
        val primary = getOrCreateModel(primaryModels, key, PRIMARY_MODEL, ThinkingLevel.LOW)
        val fallback = getOrCreateModel(fallbackModels, key, FALLBACK_MODEL, ThinkingLevel.MINIMAL)

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun sendMessageStream(
        userMessage: String,
        history: List<ChatMessage>,
        language: MayraLanguage,
        personality: MayraPersonality,
        onPartialReply: (String) -> Unit,
    ): String {
        val key = ModelConfigKey(language, personality)
        val chatHistory = history
            .takeLast(MAX_HISTORY_TURNS)
            .filter { it.text.isNotBlank() }
            .map { msg ->
                val role = if (msg.role == MessageRole.USER) "user" else "model"
                content(role) { text(msg.text) }
            }

        return runWithFallback(key) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialReply(accumulated.toString())
                }
            }
            val result = accumulated.toString().trim()
            if (result.isEmpty()) {
                throw IllegalStateException("Mayra returned an empty response. Please try again.")
            }
            result
        }
    }
}
