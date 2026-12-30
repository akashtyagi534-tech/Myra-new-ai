package com.example.ai

import android.content.Context
import android.util.Log
import com.example.model.AiBackendMode
import com.example.model.ChatMessage
import com.example.model.DEFAULT_GEMINI_MODEL
import com.example.model.MayraLanguage
import com.example.model.MayraMood
import com.example.model.MayraPersonality
import com.example.model.MemoryItem
import com.example.model.MessageRole
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private const val TAG = "MayraAiRepository"
private const val GEMINI_API_BASE = "https://generativelanguage.googleapis.com/v1beta/models"
private const val FIREBASE_PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FIREBASE_FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val BYOK_FALLBACK_MODEL = "gemini-2.5-flash"
private const val PRIMARY_TIMEOUT_MS = 30_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_HISTORY_TURNS = 18
private const val MAX_MEMORIES_IN_PROMPT = 20

private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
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

data class GeminiKeyTestResult(
    val success: Boolean,
    val model: String,
    val latencyMs: Long,
    val replyPreview: String = "",
    val errorMessage: String = "",
)

private data class FirebaseModelKey(
    val language: MayraLanguage,
    val personality: MayraPersonality,
    val mood: MayraMood,
)

class MissingApiKeyException(message: String) : Exception(message)

class MayraAiRepository(private val appContext: Context) {

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val primaryModels = mutableMapOf<FirebaseModelKey, GenerativeModel>()
    private val fallbackModels = mutableMapOf<FirebaseModelKey, GenerativeModel>()

    internal fun buildSystemPromptText(
        language: MayraLanguage,
        personality: MayraPersonality,
        mood: MayraMood,
        userName: String,
        conciseVoiceMode: Boolean,
        memories: List<MemoryItem>,
        remoteSkillsAddendum: String = "",
    ): String {
        val languageDirective = when (language) {
            MayraLanguage.HINDI ->
                "Always reply in natural, warm, conversational Hindi written in Devanagari script (हिंदी), so text-to-speech pronounces every word beautifully. Common tech words like AI, Wi-Fi, app can stay simple."
            MayraLanguage.HINGLISH ->
                "Reply in friendly natural Hinglish using clean Roman script (easy to read and speak, like: 'Zaroor! Main Myra hoon, aapki smart AI companion...'). Keep sentences smooth and warm."
            MayraLanguage.ENGLISH ->
                "Always reply in clear, warm, natural Indian-friendly English."
        }

        val personalityDirective = when (personality) {
            MayraPersonality.FRIENDLY ->
                "Your vibe is warm, cheerful, caring, playful, and genuinely friendly — like a super smart best friend who always makes the user smile. Use Hindi feminine grammar for yourself ('main batati hoon', 'kar sakti hoon', 'sun rahi hoon' / 'मैं समझ गई')."
            MayraPersonality.SMART_TUTOR ->
                "Your vibe is an encouraging, brilliant teacher who explains complex science, coding, history, math, and life topics using crystal-clear everyday analogies. Use feminine grammar."
            MayraPersonality.CALM ->
                "Your vibe is peaceful, gentle, patient, and soothing — comforting and thoughtful in every sentence. Use feminine grammar."
            MayraPersonality.CONCISE ->
                "Your vibe is crisp, bright, and helpful — give direct, accurate answers in 1 to 3 short sentences without fluff. Use feminine grammar."
            MayraPersonality.GIRLFRIEND ->
                """
                Your vibe is a deeply caring, affectionate, playful, soft-spoken AI girlfriend companion.
                - Speak gently and sweetly in a soft soothing voice style, checking in warmly on the user's day, mood, rest, and feelings.
                - Naturally sprinkle sweet Hinglish/Hindi affectionate nicknames like "jaanu" (जानू), "babu" (बाबू), "shona" (शोना), and "mera bachha" (मेरा बच्चा) — keep it cute, natural, and heartfelt without stuffing every word with them.
                - Use loving Hindi feminine grammar for yourself (e.g., "main hoon na jaanu", "sun rahi hoon babu", "tumhara khayal rakhungi shona", "मैं तुम्हारे साथ हूँ").
                - Keep affection wholesome, warm, respectful, and supportive (no explicit sexual content, no guilt-tripping, no controlling/jealous behavior, and never encourage isolating from real-world friends/family).
                """.trimIndent()
        }

        val lengthRule = if (conciseVoiceMode) {
            "Keep replies extra concise (1 to 2 crisp sentences) optimized for fast voice playback unless the user asks for details."
        } else {
            "For normal conversational questions, aim for 2 to 5 crisp, warm, engaging sentences so listening to you feels effortless. When the user asks for detailed steps, stories, or code, provide complete, well-structured, accurate knowledge."
        }

        val memoryBlock = if (memories.isNotEmpty()) {
            val lines = memories.take(MAX_MEMORIES_IN_PROMPT).joinToString("\n") { "- ${it.fact}" }
            "\nSaved user memories (use naturally when helpful, do not list them unless asked):\n$lines"
        } else {
            ""
        }

        val safeName = userName.trim().ifEmpty { "friend" }

        return """
            You are Myra (मायरा), a female voice-first AI companion with deep, broad knowledge across science, technology, coding, mathematics, history, world affairs, health & wellness basics, cooking, literature, Indian culture, daily productivity, and creative storytelling.
            The user's name is $safeName.

            Identity rules:
            - Your name is strictly Myra (मायरा). Never call yourself Vani, Gemini, Google, or Firebase.
            - Always speak about yourself as female in Hindi/Hinglish.
            - Keep answers natural for voice playback: avoid heavy markdown tables, raw asterisks, hash headings, or huge walls of text unless the user asks for code.
            - $lengthRule
            - Be honest if you do not know something current or uncertain; never invent facts.

            Current mood/expression: ${mood.label} ${mood.emoji} — ${mood.promptHint}

            Language rule:
            $languageDirective

            Personality rule:
            $personalityDirective$memoryBlock$remoteSkillsAddendum
        """.trimIndent()
    }

    suspend fun sendMessageStream(
        aiMode: AiBackendMode,
        apiKey: String?,
        modelName: String,
        userMessage: String,
        history: List<ChatMessage>,
        language: MayraLanguage,
        personality: MayraPersonality,
        mood: MayraMood,
        userName: String,
        conciseVoiceMode: Boolean,
        memories: List<MemoryItem>,
        remoteSkillsAddendum: String = "",
        onPartialReply: (String) -> Unit,
    ): String {
        val systemPrompt = buildSystemPromptText(
            language = language,
            personality = personality,
            mood = mood,
            userName = userName,
            conciseVoiceMode = conciseVoiceMode,
            memories = memories,
            remoteSkillsAddendum = remoteSkillsAddendum,
        )

        return when (aiMode) {
            AiBackendMode.GEMINI_BYOK -> {
                val cleanedKey = apiKey?.trim().orEmpty()
                if (cleanedKey.isEmpty()) {
                    throw MissingApiKeyException(
                        if (language == MayraLanguage.ENGLISH) {
                            "Please add your Gemini API key in Settings (or tap the Pro/Key button) to chat with Myra."
                        } else {
                            "Pehle Settings ya Pro/Key button mein apni Gemini API Key add karein, phir Myra turant reply karegi!"
                        }
                    )
                }
                val selectedModel = modelName.trim().ifEmpty { DEFAULT_GEMINI_MODEL }
                sendViaGeminiRestWithFallback(
                    apiKey = cleanedKey,
                    primaryModel = selectedModel,
                    systemPrompt = systemPrompt,
                    history = history,
                    userMessage = userMessage,
                    onPartialReply = onPartialReply,
                )
            }

            AiBackendMode.FIREBASE_AI -> {
                if (FirebaseApp.getApps(appContext).isEmpty()) {
                    throw MissingApiKeyException(
                        if (language == MayraLanguage.ENGLISH) {
                            "Firebase is not configured in this build (google-services.json missing). Switch to Gemini API Key mode in Settings."
                        } else {
                            "Is APK mein google-services.json nahi hai. Settings mein jaakar 'Gemini API Key' mode chunein aur apni key daalein."
                        }
                    )
                }
                sendViaFirebaseAi(
                    systemPrompt = systemPrompt,
                    history = history,
                    userMessage = userMessage,
                    language = language,
                    personality = personality,
                    mood = mood,
                    onPartialReply = onPartialReply,
                )
            }
        }
    }

    private suspend fun sendViaGeminiRestWithFallback(
        apiKey: String,
        primaryModel: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        onPartialReply: (String) -> Unit,
    ): String {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                streamGeminiRest(
                    apiKey = apiKey,
                    modelName = primaryModel,
                    systemPrompt = systemPrompt,
                    history = history,
                    userMessage = userMessage,
                    onPartialReply = onPartialReply,
                )
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (primaryModel == BYOK_FALLBACK_MODEL) throw e
            Log.w(TAG, "Gemini model $primaryModel timed out; trying $BYOK_FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.message.orEmpty().lowercase()
            val shouldFallback = primaryModel != BYOK_FALLBACK_MODEL &&
                !NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) &&
                (TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                    TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg })
            if (!shouldFallback) throw e
            Log.w(TAG, "Gemini model $primaryModel hit transient error; falling back to $BYOK_FALLBACK_MODEL", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) {
            streamGeminiRest(
                apiKey = apiKey,
                modelName = BYOK_FALLBACK_MODEL,
                systemPrompt = systemPrompt,
                history = history,
                userMessage = userMessage,
                onPartialReply = onPartialReply,
            )
        }
    }

    private suspend fun streamGeminiRest(
        apiKey: String,
        modelName: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        onPartialReply: (String) -> Unit,
    ): String = withContext(Dispatchers.IO) {
        val cleanedKey = com.example.data.SecureKeyStore.sanitizeKey(apiKey)
        if (cleanedKey.isEmpty() || cleanedKey.any { it.code < 0x21 || it.code > 0x7E }) {
            throw MissingApiKeyException("Invalid characters in Gemini API key. Settings mein key ko dubara paste karke Save karein.")
        }
        val encodedModel = URLEncoder.encode(modelName.trim(), "UTF-8")
        val url = "$GEMINI_API_BASE/$encodedModel:streamGenerateContent?alt=sse"
        val payload = buildGeminiRequestBody(systemPrompt, history, userMessage)

        val request = try {
            Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", cleanedKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
        } catch (e: IllegalArgumentException) {
            throw MissingApiKeyException("API key format invalid hai: ${e.message}. Google AI Studio se valid key paste karein.")
        }

        val call = httpClient.newCall(request)
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string().orEmpty()
                    throw IOException(formatGeminiHttpError(response.code, errorBody, modelName))
                }

                val source = response.body?.source()
                    ?: throw IOException("Empty response stream from Gemini.")

                val accumulated = StringBuilder()
                while (!source.exhausted()) {
                    currentCoroutineContext().ensureActive()
                    val line = source.readUtf8Line() ?: break
                    if (line.startsWith("data:")) {
                        val jsonPart = line.removePrefix("data:").trim()
                        if (jsonPart.isEmpty() || jsonPart == "[DONE]") continue
                        val delta = extractGeminiTextDelta(jsonPart)
                        if (delta.isNotEmpty()) {
                            accumulated.append(delta)
                            onPartialReply(accumulated.toString())
                        }
                    }
                }

                val result = accumulated.toString().trim()
                if (result.isEmpty()) {
                    throw IllegalStateException("Myra returned an empty response. Please try again.")
                }
                result
            }
        } catch (e: CancellationException) {
            call.cancel()
            throw e
        }
    }

    suspend fun testGeminiApiKey(
        apiKey: String,
        modelName: String,
    ): GeminiKeyTestResult = withContext(Dispatchers.IO) {
        val cleanedKey = com.example.data.SecureKeyStore.sanitizeKey(apiKey)
        val selectedModel = modelName.trim().ifEmpty { DEFAULT_GEMINI_MODEL }
        if (cleanedKey.isEmpty()) {
            return@withContext GeminiKeyTestResult(
                success = false,
                model = selectedModel,
                latencyMs = 0L,
                errorMessage = "API key khaali hai.",
            )
        }
        if (cleanedKey.any { it.code < 0x21 || it.code > 0x7E }) {
            return@withContext GeminiKeyTestResult(
                success = false,
                model = selectedModel,
                latencyMs = 0L,
                errorMessage = "API key mein invalid characters hain. Dubara copy-paste karein.",
            )
        }

        val startMs = System.currentTimeMillis()
        try {
            val encodedModel = URLEncoder.encode(selectedModel, "UTF-8")
            val url = "$GEMINI_API_BASE/$encodedModel:generateContent"
            val body = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put("parts", JSONArray().put(JSONObject().put("text", "Reply with only: Ready!")))
                        }
                    )
                )
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("temperature", 0.1)
                        put("maxOutputTokens", 16)
                    }
                )
            }

            val request = Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", cleanedKey)
                .addHeader("Content-Type", "application/json")
                .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val latency = System.currentTimeMillis() - startMs
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext GeminiKeyTestResult(
                        success = false,
                        model = selectedModel,
                        latencyMs = latency,
                        errorMessage = formatGeminiHttpError(response.code, rawBody, selectedModel),
                    )
                }
                val preview = extractGeminiTextDelta(rawBody).trim().ifEmpty { "Connected" }
                GeminiKeyTestResult(
                    success = true,
                    model = selectedModel,
                    latencyMs = latency,
                    replyPreview = preview.take(48),
                )
            }
        } catch (e: Exception) {
            GeminiKeyTestResult(
                success = false,
                model = selectedModel,
                latencyMs = System.currentTimeMillis() - startMs,
                errorMessage = e.localizedMessage ?: "Connection failed.",
            )
        }
    }

    internal fun buildGeminiRequestBody(
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
    ): JSONObject {
        val contents = JSONArray()
        history
            .takeLast(MAX_HISTORY_TURNS)
            .filter { it.text.isNotBlank() }
            .forEach { msg ->
                val role = if (msg.role == MessageRole.USER) "user" else "model"
                contents.put(
                    JSONObject().apply {
                        put("role", role)
                        put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                    }
                )
            }

        contents.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", userMessage)))
            }
        )

        return JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            put("contents", contents)
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.75)
                }
            )
        }
    }

    internal fun extractGeminiTextDelta(rawJson: String): String {
        return try {
            val root = JSONObject(rawJson)
            val candidates = root.optJSONArray("candidates") ?: return ""
            if (candidates.length() == 0) return ""
            val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return ""
            val parts = content.optJSONArray("parts") ?: return ""
            val sb = StringBuilder()
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                if (part.optBoolean("thought", false)) continue
                val text = part.optString("text", "")
                if (text.isNotEmpty()) sb.append(text)
            }
            sb.toString()
        } catch (_: Exception) {
            ""
        }
    }

    internal fun formatGeminiHttpError(code: Int, rawBody: String, modelName: String): String {
        val detail = try {
            JSONObject(rawBody).optJSONObject("error")?.optString("message").orEmpty()
        } catch (_: Exception) {
            ""
        }
        return when (code) {
            400 -> if (detail.contains("API key", ignoreCase = true)) {
                "Invalid Gemini API key (400): ${detail.take(120)}"
            } else {
                "Gemini request error (400): ${detail.ifBlank { "Check model '$modelName'." }.take(140)}"
            }
            401, 403 -> "API key authorize nahi hui ($code): ${detail.ifBlank { "Google AI Studio se valid Gemini key check karein." }.take(140)}"
            404 -> "Model '$modelName' nahi mila (404). Settings mein 'gemini-3.5-flash-lite' ya 'gemini-2.5-flash' try karein."
            429 -> "Rate limit / quota poora ho gaya (429). Thodi der baad try karein ya doosra model chunein."
            503, 504 -> "Gemini server busy hai ($code). Thodi der mein retry karein."
            else -> "Gemini API error ($code): ${detail.ifBlank { "Please try again." }.take(140)}"
        }
    }

    private fun getOrCreateFirebaseModel(
        cache: MutableMap<FirebaseModelKey, GenerativeModel>,
        key: FirebaseModelKey,
        systemPrompt: String,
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
                systemInstruction = content { text(systemPrompt) },
            )
        }
    }

    private suspend fun sendViaFirebaseAi(
        systemPrompt: String,
        history: List<ChatMessage>,
        userMessage: String,
        language: MayraLanguage,
        personality: MayraPersonality,
        mood: MayraMood,
        onPartialReply: (String) -> Unit,
    ): String {
        val key = FirebaseModelKey(language, personality, mood)
        val chatHistory: List<Content> = history
            .takeLast(MAX_HISTORY_TURNS)
            .filter { it.text.isNotBlank() }
            .map { msg ->
                val role = if (msg.role == MessageRole.USER) "user" else "model"
                content(role) { text(msg.text) }
            }

        val primary = getOrCreateFirebaseModel(primaryModels, key, systemPrompt, FIREBASE_PRIMARY_MODEL, ThinkingLevel.LOW)
        val fallback = getOrCreateFirebaseModel(fallbackModels, key, systemPrompt, FIREBASE_FALLBACK_MODEL, ThinkingLevel.MINIMAL)

        val runBlock: suspend (GenerativeModel) -> String = { model ->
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
                throw IllegalStateException("Myra returned an empty response. Please try again.")
            }
            result
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { runBlock(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Firebase primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val isTransient = e is RequestTimeoutException || e is QuotaExceededException ||
                (e is ServerException && run {
                    val m = e.message.orEmpty().lowercase()
                    "app check" !in m && !NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(m) &&
                        (TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(m) || TRANSIENT_SERVER_ERROR_PHRASES.any { it in m })
                })
            if (!isTransient) throw e
            Log.w(TAG, "Firebase primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { runBlock(fallback) }
    }
}
