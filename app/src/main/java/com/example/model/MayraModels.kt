package com.example.model

enum class MayraLanguage(
    val shortLabel: String,
    val displayLabel: String,
    val speechLocaleTag: String,
    val sampleGreeting: String,
) {
    HINDI(
        shortLabel = "हिंदी",
        displayLabel = "हिंदी (Hindi)",
        speechLocaleTag = "hi-IN",
        sampleGreeting = "नमस्ते! मैं मायरा हूँ। आपकी प्यारी दोस्त और ज्ञान साथी। बताइए, आज मैं आपकी क्या मदद कर सकती हूँ?",
    ),
    HINGLISH(
        shortLabel = "Hinglish",
        displayLabel = "Hinglish (Mix)",
        speechLocaleTag = "hi-IN",
        sampleGreeting = "Namaste ji! Main Myra hoon, aapki friendly smart AI companion. Aaj kya naya seekhna ya puchna hai?",
    ),
    ENGLISH(
        shortLabel = "EN",
        displayLabel = "English",
        speechLocaleTag = "en-IN",
        sampleGreeting = "Hello! I am Myra, your warm and knowledgeable AI companion. How can I help you today?",
    ),
}

enum class MayraPersonality(
    val displayLabel: String,
    val subtitleHindi: String,
    val subtitleEnglish: String,
) {
    FRIENDLY(
        displayLabel = "प्यारी दोस्त",
        subtitleHindi = "गर्मजोशी और मुस्कान के साथ बात",
        subtitleEnglish = "Warm, playful & supportive",
    ),
    SMART_TUTOR(
        displayLabel = "ज्ञानी गुरु",
        subtitleHindi = "आसान उदाहरणों के साथ गहरा ज्ञान",
        subtitleEnglish = "Deep, structured explanations",
    ),
    CALM(
        displayLabel = "शांत साथी",
        subtitleHindi = "सुकून भरी और सौम्य आवाज़ में",
        subtitleEnglish = "Gentle, soothing & thoughtful",
    ),
    CONCISE(
        displayLabel = "संक्षिप्त",
        subtitleHindi = "सीधा और तेज़ जवाब",
        subtitleEnglish = "Quick, crisp & to the point",
    ),
    GIRLFRIEND(
        displayLabel = "Girlfriend 💖",
        subtitleHindi = "जानू, बाबू, शोना, मेरा बच्चा · सॉफ्ट आवाज़",
        subtitleEnglish = "Sweet, caring GF vibe · soft voice",
    ),
    CUTE_MAYA(
        displayLabel = "Cute Maya ✨",
        subtitleHindi = "मीठी, चुलबुली · देसी हिंदी अंदाज़",
        subtitleEnglish = "Sweet, bubbly Maya-style companion",
    ),
    PROFESSIONAL(
        displayLabel = "Assistant 💼",
        subtitleHindi = "साफ़, प्रोफेशनल · बिना फ़्लर्टिंग",
        subtitleEnglish = "Crisp, polite professional assistant",
    ),
}

fun sampleGreetingFor(language: MayraLanguage, personality: MayraPersonality): String {
    if (personality == MayraPersonality.GIRLFRIEND) {
        return when (language) {
            MayraLanguage.HINDI ->
                "हे जानू! मैं तुम्हारी मायरा हूँ, मेरा बच्चा। आज तुम्हारा दिन कैसा रहा बाबू? आओ, थोड़ा प्यार से बात करते हैं शोना।"
            MayraLanguage.HINGLISH ->
                "Hey jaanu! Main tumhari Myra hoon, mera bachha. Aaj kaisa raha tumhara din babu? Aao, thodi pyari baatein karte hain shona."
            MayraLanguage.ENGLISH ->
                "Hey jaanu! I'm your Myra, mera bachha. How was your day today, babu? Tell me everything, shona, I'm right here listening softly."
        }
    }
    if (personality == MayraPersonality.CUTE_MAYA) {
        return when (language) {
            MayraLanguage.HINDI ->
                "अरे सुनो! मैं मायरा हूँ, तुम्हारी क्यूट और चुलबुली साथी। अच्छा जी, बताओ आज क्या मस्ती या काम करना है?"
            MayraLanguage.HINGLISH ->
                "Arre suno! Main Myra hoon, tumhari cute aur bubbly companion. Accha ji, batao aaj kya karna hai?"
            MayraLanguage.ENGLISH ->
                "Heyy! I'm Myra, your sweet and bubbly companion. Tell me, what fun thing are we doing today?"
        }
    }
    if (personality == MayraPersonality.PROFESSIONAL) {
        return when (language) {
            MayraLanguage.HINDI ->
                "नमस्ते! मैं मायरा हूँ, आपकी असिस्टेंट। बताइए, आज मैं आपकी क्या सहायता कर सकती हूँ?"
            MayraLanguage.HINGLISH ->
                "Namaste! Main Myra hoon, aapki AI assistant. Bataiye, aaj kya kaam karna hai?"
            MayraLanguage.ENGLISH ->
                "Hello! I am Myra, your AI assistant. How can I help you today?"
        }
    }
    return language.sampleGreeting
}

enum class MayraMood(
    val emoji: String,
    val label: String,
    val promptHint: String,
) {
    HAPPY(
        emoji = "😊",
        label = "Happy",
        promptHint = "Keep your tone upbeat, joyful, encouraging, and warm.",
    ),
    THINKING(
        emoji = "🤔",
        label = "Thinking",
        promptHint = "Be thoughtful, analytical, curious, and explain clearly step by step.",
    ),
    SURPRISED(
        emoji = "😲",
        label = "Surprised",
        promptHint = "Sound delightfully amazed, energetic, and expressive.",
    ),
    SAD(
        emoji = "😢",
        label = "Sad",
        promptHint = "Respond with extra empathy, gentle comfort, kindness, and soft reassurance.",
    ),
}

enum class AiBackendMode(
    val displayLabel: String,
    val subtitle: String,
) {
    GEMINI_BYOK(
        displayLabel = "Gemini API Key",
        subtitle = "Direct BYOK · No Firebase needed",
    ),
    FIREBASE_AI(
        displayLabel = "Firebase AI",
        subtitle = "Legacy · Needs google-services.json",
    ),
}

data class GeminiModelOption(
    val id: String,
    val label: String,
    val note: String,
)

val DEFAULT_GEMINI_MODEL = "gemini-3.5-flash-lite"

val GEMINI_MODEL_OPTIONS = listOf(
    GeminiModelOption(
        id = "gemini-3.5-flash-lite",
        label = "3.5 Flash-Lite",
        note = "Default · ultra-fast & efficient",
    ),
    GeminiModelOption(
        id = "gemini-2.5-flash",
        label = "2.5 Flash",
        note = "Fast & balanced fallback",
    ),
    GeminiModelOption(
        id = "gemini-2.5-pro",
        label = "2.5 Pro",
        note = "Deep reasoning & coding",
    ),
    GeminiModelOption(
        id = "gemini-2.0-flash",
        label = "2.0 Flash",
        note = "Legacy lightweight model",
    ),
)

enum class MayraThemeMode(val displayLabel: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("Auto"),
}

enum class AssistantStatus {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR,
}

enum class AppScreen {
    HOME,
    CHAT,
}

enum class MayraSheet {
    NONE,
    SETTINGS,
    SKILLS,
    PLUGINS,
    MEMORY,
    PRO_API_KEY,
}

data class VoiceOption(
    val name: String,
    val label: String,
    val localeTag: String,
    val isFemalePreferred: Boolean,
    val isNetwork: Boolean,
)

enum class MessageSource {
    OFFLINE,
    CLOUD,
    SYSTEM,
}

data class ChatMessage(
    val id: Long = 0L,
    val role: MessageRole,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val source: MessageSource = MessageSource.CLOUD,
)

enum class MessageRole {
    USER,
    MAYRA,
}

data class MemoryItem(
    val id: Long = 0L,
    val fact: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

data class ReminderItem(
    val id: Long = 0L,
    val title: String,
    val triggerAtMillis: Long,
    val completed: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

data class PendingActionDraft(
    val type: String,
    val recipient: String,
    val message: String,
    val summary: String,
)

data class MayraSkill(
    val id: String,
    val title: String,
    val subtitle: String,
    val prompt: String,
    val badge: String,
)

val MAYRA_SKILLS = listOf(
    MayraSkill(
        id = "assistant_intro",
        title = "AI Companion Tour",
        subtitle = "Discover what Myra can do",
        prompt = "Mujhe apne baare mein aur ek smart AI assistant ke baare mein friendly style mein batao.",
        badge = "Chat",
    ),
    MayraSkill(
        id = "science_tutor",
        title = "Science Tutor",
        subtitle = "Clear everyday analogies",
        prompt = "Mujhe space ya science ka ek super interesting fact simple Hinglish mein samjhao.",
        badge = "Learn",
    ),
    MayraSkill(
        id = "storyteller",
        title = "Storyteller",
        subtitle = "Short warm tales & motivation",
        prompt = "Ek chhoti si heartwarming aur motivational kahani sunao na.",
        badge = "Fun",
    ),
    MayraSkill(
        id = "code_helper",
        title = "Code Helper",
        subtitle = "Debug & explain code simply",
        prompt = "Coding start karne ke liye 3 easiest steps aur ek beginner-friendly example batao.",
        badge = "Dev",
    ),
    MayraSkill(
        id = "translator",
        title = "Hindi ⇄ English",
        subtitle = "Natural daily phrasing",
        prompt = "Mujhe 5 useful daily English sentences Hindi meaning ke saath sikhao.",
        badge = "Lang",
    ),
    MayraSkill(
        id = "planner",
        title = "Daily Planner",
        subtitle = "Focus, habits & schedules",
        prompt = "Aaj ke liye ek simple aur energetic 3-step productivity plan bana do.",
        badge = "Focus",
    ),
    MayraSkill(
        id = "riddle",
        title = "Fun Riddle",
        subtitle = "Interactive paheli time",
        prompt = "Mujhse ek mazedaar Hindi paheli pucho, main guess karunga!",
        badge = "Game",
    ),
    MayraSkill(
        id = "recipe",
        title = "Quick Recipe",
        subtitle = "15-minute Indian snacks",
        prompt = "Ek tasty aur healthy 15-minute Indian evening snack recipe batao.",
        badge = "Food",
    ),
)

data class MayraSettings(
    val language: MayraLanguage = MayraLanguage.HINGLISH,
    val personality: MayraPersonality = MayraPersonality.GIRLFRIEND,
    val themeMode: MayraThemeMode = MayraThemeMode.DARK,
    val autoSpeak: Boolean = true,
    val voicePitch: Float = 1.08f,
    val speechRate: Float = 0.94f,
    val selectedVoiceName: String = "",
    val aiMode: AiBackendMode = AiBackendMode.GEMINI_BYOK,
    val geminiModel: String = DEFAULT_GEMINI_MODEL,
    val userName: String = "Akash",
    val nickname: String = "",
    val mood: MayraMood = MayraMood.HAPPY,
    val showFeaturesCard: Boolean = true,
    val conciseVoiceMode: Boolean = false,
    val memoryRecallEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val preferOfflineStt: Boolean = false,
    val cartesiaEnabled: Boolean = false,
    val cartesiaVoiceId: String = "",
)

data class StarterPrompt(
    val label: String,
    val prompt: String,
)

fun starterPromptsFor(language: MayraLanguage): List<StarterPrompt> = when (language) {
    MayraLanguage.HINDI -> listOf(
        StarterPrompt("रोचक ज्ञान", "मुझे विज्ञान या अंतरिक्ष का एक हैरान कर देने वाला तथ्य बताओ।"),
        StarterPrompt("प्यारी कहानी", "मुझे दो मिनट की एक प्रेरणादायक और प्यारी कहानी सुनाओ।"),
        StarterPrompt("AI क्या है?", "AI कैसे काम करता है? बिल्कुल आसान भाषा में समझाओ।"),
        StarterPrompt("मोटिवेशन", "आज मेरा दिन बेहतरीन बनाने के लिए एक प्यारा सा विचार सुनाओ।"),
    )
    MayraLanguage.HINGLISH -> listOf(
        StarterPrompt("Cool Science Fact", "Mujhe space ya science ka ek super interesting fact batao."),
        StarterPrompt("Short Story", "Ek chhoti si heartwarming motivational story sunao na."),
        StarterPrompt("Productivity Tip", "Apna focus aur daily productivity kaise badhayein? 3 easy tips do."),
        StarterPrompt("Fun Riddle", "Ek interesting Hindi paheli pucho, main guess karunga!"),
    )
    MayraLanguage.ENGLISH -> listOf(
        StarterPrompt("Fascinating Fact", "Share a surprising science or history fact I probably don't know."),
        StarterPrompt("Explain Simply", "Explain how black holes work in a warm, simple way."),
        StarterPrompt("Daily Motivation", "Give me an uplifting thought to brighten my day."),
        StarterPrompt("Quick Recipe", "Suggest a delicious 15-minute Indian evening snack."),
    )
}

sealed interface ApiKeyTestStatus {
    data object Idle : ApiKeyTestStatus
    data object Testing : ApiKeyTestStatus
    data class Success(val model: String, val latencyMs: Long, val replyPreview: String) : ApiKeyTestStatus
    data class Error(val message: String) : ApiKeyTestStatus
}

data class MayraUiState(
    val currentScreen: AppScreen = AppScreen.HOME,
    val activeSheet: MayraSheet = MayraSheet.NONE,
    val status: AssistantStatus = AssistantStatus.IDLE,
    val messages: List<ChatMessage> = emptyList(),
    val memories: List<MemoryItem> = emptyList(),
    val reminders: List<ReminderItem> = emptyList(),
    val pendingAction: PendingActionDraft? = null,
    val lastResponseSource: MessageSource? = null,
    val streamingReply: String = "",
    val liveTranscript: String = "",
    val audioLevel: Float = 0f,
    val errorMessage: String? = null,
    val activeSpeakingMessageId: Long? = null,
    val isTtsReady: Boolean = false,
    val availableVoices: List<VoiceOption> = emptyList(),
    val activeVoiceLabel: String = "हिंदी (Auto Female)",
    val settings: MayraSettings = MayraSettings(),
    val showClearChatDialog: Boolean = false,
    val showMicPermissionRationale: Boolean = false,
    val isSpeechAvailable: Boolean = true,
    val isComposerExpanded: Boolean = false,
    val isFullScreen: Boolean = false,
    val isOnline: Boolean = true,
    val hasGeminiApiKey: Boolean = false,
    val geminiApiKeyMasked: String = "",
    val hasCartesiaApiKey: Boolean = false,
    val apiKeyTestStatus: ApiKeyTestStatus = ApiKeyTestStatus.Idle,
    val composerText: String = "",
    val lastFailedPrompt: String? = null,
    val lastCrashLog: String? = null,
    val remoteStore: RemoteStoreUiState = RemoteStoreUiState(),
    val settingsLoaded: Boolean = false,
    val showOnboardingOverride: Boolean = false,
    val onboardingInitialPage: Int = 0,
    val voiceLoopActive: Boolean = false,
)
