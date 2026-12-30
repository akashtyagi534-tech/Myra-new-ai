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
        sampleGreeting = "नमस्ते जी! मैं मायरा हूँ, आपकी friendly smart dost। आज क्या नया सीखना या पूछना है?",
    ),
    ENGLISH(
        shortLabel = "EN",
        displayLabel = "English",
        speechLocaleTag = "en-IN",
        sampleGreeting = "Hello! I am Mayra, your warm and knowledgeable companion. How can I help you today?",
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
}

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

data class VoiceOption(
    val name: String,
    val label: String,
    val localeTag: String,
    val isFemalePreferred: Boolean,
    val isNetwork: Boolean,
)

data class ChatMessage(
    val id: Long = 0L,
    val role: MessageRole,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
)

enum class MessageRole {
    USER,
    MAYRA,
}

data class MayraSettings(
    val language: MayraLanguage = MayraLanguage.HINDI,
    val personality: MayraPersonality = MayraPersonality.FRIENDLY,
    val themeMode: MayraThemeMode = MayraThemeMode.DARK,
    val autoSpeak: Boolean = true,
    val voicePitch: Float = 1.06f,
    val speechRate: Float = 0.96f,
    val selectedVoiceName: String = "",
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

enum class AppScreen {
    HOME,
    CHAT,
}

data class MayraUiState(
    val currentScreen: AppScreen = AppScreen.HOME,
    val status: AssistantStatus = AssistantStatus.IDLE,
    val messages: List<ChatMessage> = emptyList(),
    val streamingReply: String = "",
    val liveTranscript: String = "",
    val audioLevel: Float = 0f,
    val errorMessage: String? = null,
    val activeSpeakingMessageId: Long? = null,
    val isTtsReady: Boolean = false,
    val availableVoices: List<VoiceOption> = emptyList(),
    val activeVoiceLabel: String = "हिंदी (Auto Female)",
    val settings: MayraSettings = MayraSettings(),
    val showSettingsSheet: Boolean = false,
    val showClearChatDialog: Boolean = false,
    val showMicPermissionRationale: Boolean = false,
    val isSpeechAvailable: Boolean = true,
    val isComposerExpanded: Boolean = false,
    val composerText: String = "",
    val lastFailedPrompt: String? = null,
)
