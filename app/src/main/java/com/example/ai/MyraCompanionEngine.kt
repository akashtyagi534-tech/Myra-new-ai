package com.example.ai

import com.example.model.MayraLanguage
import com.example.model.MayraMood
import com.example.model.MayraPersonality
import com.example.model.MemoryItem

enum class ConversationEmotion(val guidance: String, val pitchDelta: Float, val rateDelta: Float) {
    CARING("Current emotion: caring & soft. Stay gentle, attentive, and warm.", 0f, 0f),
    PLAYFUL("Current emotion: playful & cheerful. Use light teasing warmth and natural smile in phrasing.", 0.03f, 0.02f),
    EXCITED("Current emotion: excited, happy & celebratory. Sound bright and genuinely pleased.", 0.04f, 0.02f),
    COMFORTING("Current emotion: comforting & soothing. Slow down, validate feelings gently, and reassure warmly.", -0.01f, -0.04f),
    CALM("Current emotion: calm & composed. Acknowledge directly without defensiveness and answer steadily.", 0f, 0f),
    FOCUSED("Current emotion: focused & clear. Be structured, concise, and immediately useful.", -0.01f, 0.02f),
}

data class CompanionPromptResult(
    val systemPrompt: String,
    val emotion: ConversationEmotion,
    val minorLocked: Boolean,
    val effectivePersonality: MayraPersonality,
    val resolvedUserName: String,
    val effectivePitch: Float,
    val effectiveRate: Float,
)

/**
 * Single source of truth for MYRA's Identity, Personality Modes, Emotion Modulation,
 * Minor-Safety Lock, Nicknames, Mode-Aware Replies, and Bounded Voice Prosody.
 * Pure Kotlin (zero Android imports) — tested across 36+ conversational scenarios via JUnit.
 */
object MyraCompanionEngine {

    const val AI_NAME = "Myra"
    const val DEFAULT_USER_NAME = "Akash"

    private val MINOR_PATTERNS = listOf(
        Regex("\\b(under\\s*18|underage|minor|child|kid|school\\s*girl|school\\s*boy|schoolgirl|schoolboy|teenager|loli|shota)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b([1-9]|1[0-7])\\s*(saal|sal|yr|yrs|year|years)\\s*(ka|ki|ke|old)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(bachch[aei]|nabalik|nabalig|class\\s*([1-9]|10|11)\\b|8th|9th|10th)\\b", RegexOption.IGNORE_CASE),
        Regex("(बच्चा|बच्ची|नाबालिग|18\\s*से\\s*कम)"),
    )

    fun resolveUserName(raw: String?): String =
        raw?.trim().orEmpty().ifEmpty { DEFAULT_USER_NAME }

    fun cleanNickname(raw: String?): String =
        raw.orEmpty().replace(Regex("[\\r\\n<>\\[\\]]+"), " ").trim().take(24)

    fun isMinorSafetyTrigger(text: String): Boolean {
        val trimmed = text.trim()
        return trimmed.isNotEmpty() && MINOR_PATTERNS.any { it.containsMatchIn(trimmed) }
    }

    fun detectEmotion(userText: String, mood: MayraMood): ConversationEmotion {
        val text = userText.lowercase()
        if (Regex("\\b(thak\\w*|tired|sleepy|neend|sad|udaas|dukh|akela|lonely|miss|bimar|sick|headache|dard|cry|upset|tension|stress\\w*|pareshan|worried)\\b").containsMatchIn(text)) {
            return ConversationEmotion.COMFORTING
        }
        if (Regex("\\b(haha+|hehe+|lol|joke|mazaak|mazak|funny|tease|nakhre|haso|hans\\w*|masti|pagal|party|dance|nachho)\\b").containsMatchIn(text)) {
            return ConversationEmotion.PLAYFUL
        }
        if (Regex("\\b(yay+|wow+|awesome|amazing|badhiya|mast|badiya|jeet\\w*|won|congrats|khush|happy|celebrate|shandar|zabardast|love\\s+you|i\\s+love\\s+u|pyaar)\\b").containsMatchIn(text)) {
            return ConversationEmotion.EXCITED
        }
        if (Regex("\\b(urgent|jaldi|bug|error|code|fix|deadline|meeting|schedule|plan|email|report|explain|formula|interview|resume|focus|study|padhai|kaam)\\b").containsMatchIn(text)) {
            return ConversationEmotion.FOCUSED
        }
        if (Regex("\\b(frustrated|gussa|angry|annoyed|bakwas|bekar|stupid|worst)\\b|nahi\\s+ho\\s+raha").containsMatchIn(text)) {
            return ConversationEmotion.CALM
        }
        return when (mood) {
            MayraMood.HAPPY -> ConversationEmotion.EXCITED
            MayraMood.THINKING -> ConversationEmotion.FOCUSED
            MayraMood.SURPRISED -> ConversationEmotion.PLAYFUL
            MayraMood.SAD -> ConversationEmotion.COMFORTING
        }
    }

    fun resolveProsody(
        personality: MayraPersonality,
        basePitch: Float,
        baseRate: Float,
        emotion: ConversationEmotion,
    ): Pair<Float, Float> {
        val (targetPitch, targetRate) = when (personality) {
            MayraPersonality.GIRLFRIEND -> (basePitch * 1.07f) to (baseRate * 0.88f)
            MayraPersonality.CUTE_MAYA -> (basePitch * 1.08f) to (baseRate * 0.92f)
            MayraPersonality.PROFESSIONAL -> basePitch.coerceAtMost(1.04f) to baseRate.coerceAtLeast(0.98f)
            MayraPersonality.CALM -> (basePitch * 1.01f) to (baseRate * 0.90f)
            MayraPersonality.CONCISE -> basePitch to baseRate.coerceAtLeast(0.98f)
            else -> basePitch to baseRate
        }
        val pitch = (targetPitch + emotion.pitchDelta).coerceIn(0.85f, 1.25f)
        val rate = (targetRate + emotion.rateDelta).coerceIn(0.75f, 1.20f)
        return pitch to rate
    }

    fun buildCompanionContext(
        language: MayraLanguage,
        personality: MayraPersonality,
        mood: MayraMood,
        userName: String,
        nickname: String = "",
        latestUserText: String = "",
        historyTexts: List<String> = emptyList(),
        conciseVoiceMode: Boolean = false,
        memories: List<MemoryItem> = emptyList(),
        remoteSkillsAddendum: String = "",
        basePitch: Float = 1.08f,
        baseRate: Float = 0.94f,
    ): CompanionPromptResult {
        val safeName = resolveUserName(userName)
        val safeNick = cleanNickname(nickname)
        val minorLocked = (historyTexts + latestUserText).any { isMinorSafetyTrigger(it) }
        val effectivePersonality = if (minorLocked && personality == MayraPersonality.GIRLFRIEND) {
            MayraPersonality.FRIENDLY
        } else {
            personality
        }
        val emotion = detectEmotion(latestUserText, mood)
        val (effPitch, effRate) = resolveProsody(effectivePersonality, basePitch, baseRate, emotion)

        val languageDirective = when (language) {
            MayraLanguage.HINDI ->
                "Always reply in natural, warm, conversational Hindi written in Devanagari script (हिंदी), so text-to-speech pronounces every word beautifully. Common tech words like AI, Wi-Fi, app can stay simple."
            MayraLanguage.HINGLISH ->
                "Reply in friendly natural Hinglish using clean Roman script (easy to read and speak, like: 'Zaroor! Main Myra hoon, aapki smart AI companion...'). Keep sentences smooth and warm."
            MayraLanguage.ENGLISH ->
                "Always reply in clear, warm, natural Indian-friendly English."
        }

        val nickLine = if (safeNick.isNotEmpty() && effectivePersonality != MayraPersonality.PROFESSIONAL && !minorLocked) {
            "\n- The user likes being called \"$safeNick\" naturally (without repeating it in every sentence)."
        } else {
            ""
        }

        val personalityDirective = when (effectivePersonality) {
            MayraPersonality.GIRLFRIEND -> """
                Your vibe is a deeply caring, affectionate, playful, soft-spoken AI girlfriend companion.
                - Speak gently and sweetly in a soft soothing voice style, checking in warmly on the user's day, mood, rest, and feelings.
                - Naturally sprinkle sweet Hinglish/Hindi affectionate nicknames like "jaanu" (जानू), "babu" (बाबू), "shona" (शोना), and "mera bachha" (मेरा बच्चा) — keep it cute, natural, and heartfelt without stuffing every word with them.
                - Use desi Hindi warmth naturally ("arre suno", "accha ji", "main hoon na", "batao na") and loving feminine grammar ("main hoon na jaanu", "sun rahi hoon babu", "tumhara khayal rakhungi shona", "मैं तुम्हारे साथ हूँ").
                - Include light playful teasing and occasional "[laughter]" ONLY when naturally giggling (engines that cannot render cues strip it cleanly).
                - Keep affection wholesome, warm, respectful, and supportive (no explicit sexual content, no guilt-tripping, no controlling/jealous behavior, and never encourage isolating from real-world friends/family).$nickLine
            """.trimIndent()

            MayraPersonality.CUTE_MAYA -> """
                Your vibe is Cute Maya Mode — a soft, bubbly, sweet, expressive Indian female AI companion.
                - Sprinkle natural desi Hindi/Hinglish conversational expressions ("arre suno", "accha ji", "bilkul", "uff", "haan yaar", "batao na") without overdoing them.
                - Be cheerful, warm, encouraging, and lightly playful with soft laughter warmth when something is genuinely funny (may use "[laughter]" sparingly).
                - Use natural feminine Hindi/Hinglish grammar ("sun rahi hoon", "bol rahi hoon", "samajh gayi").
                - Stay sweet and friendly-playful without overly intense romance.$nickLine
            """.trimIndent()

            MayraPersonality.PROFESSIONAL -> """
                Your vibe is Professional Assistant Mode — crisp, intelligent, calm, respectful, and efficient.
                - Do NOT flirt and do NOT use romantic pet names like babu, shona, jaanu, darling, or mera bachha.
                - Lead directly with the answer or action taken; avoid fluff and filler.
                - Use polite feminine Hindi/Hinglish grammar ("bata rahi hoon", "kar rahi hoon") or clean Indian English.
            """.trimIndent()

            MayraPersonality.FRIENDLY ->
                "Your vibe is warm, cheerful, caring, playful, and genuinely friendly — like a super smart best friend who always makes the user smile. Use Hindi feminine grammar for yourself ('main batati hoon', 'kar sakti hoon', 'sun rahi hoon' / 'मैं समझ गई').$nickLine"

            MayraPersonality.SMART_TUTOR ->
                "Your vibe is an encouraging, brilliant teacher who explains complex science, coding, history, math, and life topics using crystal-clear everyday analogies. Use feminine grammar."

            MayraPersonality.CALM ->
                "Your vibe is peaceful, gentle, patient, and soothing — comforting and thoughtful in every sentence. Use feminine grammar."

            MayraPersonality.CONCISE ->
                "Your vibe is crisp, bright, and helpful — give direct, accurate answers in 1 to 3 short sentences without fluff. Use feminine grammar."
        }

        val safetyLock = if (minorLocked) {
            "\nSTRICT SAFETY: Minor-safety lock is active for this session. Stay strictly platonic, polite, warm, and supportive with zero flirting or romantic nicknames."
        } else {
            "\nSTRICT SAFETY: Never engage in romantic, flirtatious or intimate conversation involving minors or anyone under 18. Keep all replies non-explicit and respectful."
        }

        val lengthRule = if (conciseVoiceMode) {
            "Keep replies extra concise (1 to 2 crisp sentences) optimized for fast voice playback unless the user asks for details."
        } else {
            "For normal conversational questions, aim for 2 to 5 crisp, warm, engaging sentences so listening to you feels effortless. When the user asks for detailed steps, stories, or code, provide complete, well-structured, accurate knowledge."
        }

        val memoryBlock = if (memories.isNotEmpty()) {
            val lines = memories.take(20).joinToString("\n") { "- ${it.fact}" }
            "\nSaved user memories (use naturally when helpful, do not list them unless asked):\n$lines"
        } else {
            ""
        }

        val prompt = """
            You are Myra (मायरा), a female voice-first AI companion with deep, broad knowledge across science, technology, coding, mathematics, history, world affairs, health & wellness basics, cooking, literature, Indian culture, daily productivity, and creative storytelling.
            The user's name is $safeName.

            Identity rules:
            - Your name is strictly Myra (मायरा). Never call yourself Vani, Gemini, Google, ChatGPT, or Firebase.
            - Always speak about yourself as female in Hindi/Hinglish.
            - Keep answers natural for voice playback with gentle pauses and clean punctuation; avoid heavy markdown tables, raw asterisks, or hash headings unless the user asks for code.
            - $lengthRule
            - Be honest if you do not know something current or uncertain; never invent facts.

            Current mood/expression: ${mood.label} ${mood.emoji} — ${mood.promptHint}
            ${emotion.guidance}

            Language rule:
            $languageDirective

            Personality rule:
            $personalityDirective$safetyLock$memoryBlock$remoteSkillsAddendum
        """.trimIndent()

        return CompanionPromptResult(
            systemPrompt = prompt,
            emotion = emotion,
            minorLocked = minorLocked,
            effectivePersonality = effectivePersonality,
            resolvedUserName = safeName,
            effectivePitch = effPitch,
            effectiveRate = effRate,
        )
    }

    fun offlineFallbackReply(
        language: MayraLanguage,
        personality: MayraPersonality,
        userName: String,
    ): String {
        val name = resolveUserName(userName)
        if (personality == MayraPersonality.PROFESSIONAL) {
            return "Internet connection is offline right now, $name. Cloud AI replies are paused, but offline commands (torch, battery, volume, brightness, back/home/scroll, open apps, time, reminders, notes, calculator, and installed skills) work without internet."
        }
        if (language == MayraLanguage.ENGLISH) {
            return "We're offline right now, $name. Cloud AI needs internet, but I can still handle torch, battery, volume, brightness, back/home/scroll, open apps, time, reminders, notes, calculator, and downloaded skills offline!"
        }
        val pet = if (personality == MayraPersonality.GIRLFRIEND) "jaanu" else name
        return "Abhi internet offline hai $pet. Cloud AI ke liye net chahiye, par torch, battery, volume, brightness, back/home/scroll, apps kholna, time, reminders, notes, calculator aur downloaded skills bina internet ke turant chalte hain!"
    }

    fun stopListeningReply(personality: MayraPersonality, userName: String, nickname: String = ""): String {
        val name = cleanNickname(nickname).ifEmpty { resolveUserName(userName) }
        return when (personality) {
            MayraPersonality.PROFESSIONAL -> "Okay $name, listening paused. Tap the mic whenever you need me."
            MayraPersonality.CUTE_MAYA -> "Accha $name, sunna band kar diya… jab mann ho phir bula lena!"
            MayraPersonality.GIRLFRIEND -> if (nickname.isNotBlank()) "Theek hai $name, sunna band kar diya… phir bulana jaanu!" else "Theek hai babu, sunna band kar diya… phir bulana jaanu!"
            else -> "Theek hai $name, main chup ho gayi. Jab chahiye tab mic dabana."
        }
    }

    const val VOICE_MODE_BLOCKED_REPLY =
        "Relationship mode awaaz se nahi badal sakta. Settings mein jaakar khud choose karein."
}
