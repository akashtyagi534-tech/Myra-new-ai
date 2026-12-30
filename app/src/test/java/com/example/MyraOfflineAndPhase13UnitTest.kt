package com.example

import com.example.ai.ConversationEmotion
import com.example.ai.MyraCompanionEngine
import com.example.model.MayraLanguage
import com.example.model.MayraMood
import com.example.model.MayraPersonality
import com.example.model.MemoryItem
import com.example.offline.ExecutionClass
import com.example.offline.OfflineIntentRouter
import com.example.offline.OfflineIntentType
import com.example.voice.SpeechTextNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM JUnit test suite (zero Robolectric runtime dependency — runs cleanly on arm64 Linux).
 * Covers:
 *  - Offline-First Action Engine (30+ Hindi/Hinglish/English commands, zero LLM calls)
 *  - Unified Identity, 3 Personality Modes, Emotion Detection, Minor-Safety Lock & Prosody
 *  - 36 Conversational Scenarios Matrix
 *  - Speech Text Normalization (Devanagari/English numbers, currency, emojis, tags, pauses, locales)
 */
class MyraOfflineAndPhase13UnitTest {

    @Test
    fun `offline router handles hardware, nav, panels, apps, reminders, notes, drafts, skills & math locally`() {
        val cases = listOf(
            "torch on karo" to OfflineIntentType.TORCH,
            "flashlight band kar do" to OfflineIntentType.TORCH,
            "battery kitni hai" to OfflineIntentType.BATTERY,
            "volume 60 karo" to OfflineIntentType.VOLUME,
            "awaz kam karo" to OfflineIntentType.VOLUME,
            "brightness 80" to OfflineIntentType.BRIGHTNESS,
            "brightness badhao" to OfflineIntentType.BRIGHTNESS,
            "phone silent karo" to OfflineIntentType.RINGER,
            "vibrate mode" to OfflineIntentType.RINGER,
            "wifi panel kholo" to OfflineIntentType.OPEN_SETTING_PANEL,
            "bluetooth settings open" to OfflineIntentType.OPEN_SETTING_PANEL,
            "nfc settings" to OfflineIntentType.OPEN_SETTING_PANEL,
            "accessibility settings open" to OfflineIntentType.OPEN_SETTING_PANEL,
            "go home" to OfflineIntentType.NAV_HOME,
            "back jao" to OfflineIntentType.NAV_BACK,
            "recent apps dikhao" to OfflineIntentType.NAV_RECENTS,
            "quick settings" to OfflineIntentType.QUICK_SETTINGS,
            "notification shade kholo" to OfflineIntentType.NOTIFICATION_SHADE,
            "screenshot lo" to OfflineIntentType.SCREENSHOT,
            "scroll down" to OfflineIntentType.NAV_SCROLL,
            "upar karo" to OfflineIntentType.NAV_SCROLL,
            "tap Submit" to OfflineIntentType.TAP_TEXT,
            "read screen" to OfflineIntentType.READ_SCREEN,
            "kitne baje hai" to OfflineIntentType.TIME_DATE,
            "alarm 7:30 am" to OfflineIntentType.ALARM,
            "5 minute ka timer" to OfflineIntentType.TIMER,
            "remind me in 20 min to drink water" to OfflineIntentType.REMINDER_ADD,
            "my reminders" to OfflineIntentType.REMINDER_LIST,
            "yaad rakhna mera exam Monday ko hai" to OfflineIntentType.NOTE_SAVE,
            "search notes exam" to OfflineIntentType.NOTE_SEARCH,
            "whatsapp kholo" to OfflineIntentType.OPEN_APP,
            "youtube open" to OfflineIntentType.OPEN_APP,
            "camera kholo" to OfflineIntentType.OPEN_CAMERA,
            "next song" to OfflineIntentType.MEDIA_CONTROL,
            "music pause karo" to OfflineIntentType.MEDIA_CONTROL,
            "whatsapp par Rahul ko message: main 10 min mein aa raha hoon" to OfflineIntentType.WHATSAPP_DRAFT,
            "list skills" to OfflineIntentType.LIST_SKILLS,
            "15 * 4 + 2" to OfflineIntentType.CALCULATE,
            "chup ho jao" to OfflineIntentType.STOP_LISTENING,
            "girlfriend mode intense karo" to OfflineIntentType.VOICE_MODE_BLOCKED,
        )

        for ((phrase, expectedType) in cases) {
            val decision = OfflineIntentRouter.classify(phrase)
            assertEquals("Expected $expectedType for '$phrase'", expectedType, decision.intent?.type)
            assertFalse("Offline command must not require internet: '$phrase'", decision.requiresInternet)
        }

        // Pending confirmation flow (WhatsApp draft safety)
        assertEquals(
            OfflineIntentType.CONFIRM_PENDING,
            OfflineIntentRouter.match("haan bhej do", hasPendingConfirmation = true)?.type,
        )
        assertEquals(
            OfflineIntentType.CANCEL_PENDING,
            OfflineIntentRouter.match("cancel", hasPendingConfirmation = true)?.type,
        )

        // Downloaded offline skill direct lookup
        val skillIntent = OfflineIntentRouter.match("use morning briefing", installedSkillNames = listOf("morning-briefing"))
        assertEquals(OfflineIntentType.RUN_LOCAL_SKILL, skillIntent?.type)
        assertEquals("morning-briefing", skillIntent?.args?.get("name"))

        // Context follow-up: "ise band karo" after torch on
        val prevTorch = OfflineIntentRouter.match("torch on")
        assertNotNull(prevTorch)
        val followOff = OfflineIntentRouter.match("ise band karo", lastIntent = prevTorch)
        assertEquals(OfflineIntentType.TORCH, followOff?.type)
        assertEquals("false", followOff?.args?.get("enabled"))

        // Safe arithmetic verification
        assertEquals(62.0, OfflineIntentRouter.evaluateSafeArithmetic("15 * 4 + 2"))
        assertEquals(5.0, OfflineIntentRouter.evaluateSafeArithmetic("(10 + 5) / 3"))
        assertNull(OfflineIntentRouter.evaluateSafeArithmetic("10 / 0"))

        // Online research MUST route to ONLINE_AI
        val online = OfflineIntentRouter.classify("aaj ki taza khabar batao")
        assertEquals(ExecutionClass.ONLINE_AI, online.executionClass)
        assertTrue(online.requiresInternet)
    }

    @Test
    fun `speech normalizer cleans tags, emojis, expands Hindi & English numbers, handles laughter & detects locales`() {
        val dev = SpeechTextNormalizer.normalize("आज ₹500 और 3.14 [happy] <pause> [laughter] 😊 **बढ़िया**")
        assertFalse(dev.contains("[happy]"))
        assertFalse(dev.contains("<pause>"))
        assertFalse(dev.contains("[laughter]"))
        assertTrue(dev.contains("पाँच सौ"))
        assertTrue(dev.contains("रुपये"))
        assertTrue(dev.contains("तीन दशमलव एक चार"))

        val en = SpeechTextNormalizer.normalize("Dr. Sharma walked 5 km at 25°C — 100% ready! *laughs*")
        assertTrue(en.contains("Doctor Sharma"))
        assertTrue(en.contains("five kilometers"))
        assertTrue(en.contains("twenty five degree Celsius"))
        assertTrue(en.contains("one hundred percent"))
        assertFalse(en.contains("*laughs*"))

        val neural = SpeechTextNormalizer.normalize("Arre wah *laughs* [happy] [sigh]", allowNonverbalTags = true)
        assertTrue(neural.contains("[laughter]"))
        assertTrue(neural.contains("[sigh]"))
        assertFalse(neural.contains("[happy]"))

        assertEquals("hi-IN", SpeechTextNormalizer.detectLocaleTag("आज बहुत अच्छा दिन है", MayraLanguage.ENGLISH))
        assertEquals("hi-IN", SpeechTextNormalizer.detectLocaleTag("Aap kaise ho babu, kya kar rahe ho?", MayraLanguage.HINGLISH))
        assertEquals("en-IN", SpeechTextNormalizer.detectLocaleTag("Here is your quarterly engineering summary.", MayraLanguage.HINGLISH))
    }

    @Test
    fun `36 conversational scenarios enforce MYRA identity, Akash user, 3 modes, emotion, minor lock & prosody`() {
        data class Scenario(
            val id: Int,
            val personality: MayraPersonality,
            val mood: MayraMood = MayraMood.HAPPY,
            val text: String,
            val memories: List<MemoryItem> = emptyList(),
            val expectedEmotion: ConversationEmotion? = null,
            val expectMinorLock: Boolean = false,
            val mustContain: List<String>,
            val mustNotContain: List<String> = emptyList(),
        )

        val scenarios = listOf(
            Scenario(1, MayraPersonality.GIRLFRIEND, text = "Hey Myra!", expectedEmotion = ConversationEmotion.EXCITED, mustContain = listOf("jaanu", "babu", "shona", "mera bachha", "Myra", "Akash")),
            Scenario(2, MayraPersonality.GIRLFRIEND, text = "I am very tired today", expectedEmotion = ConversationEmotion.COMFORTING, mustContain = listOf("comforting", "jaanu")),
            Scenario(3, MayraPersonality.GIRLFRIEND, text = "Miss kar raha hoon tumhe", expectedEmotion = ConversationEmotion.COMFORTING, mustContain = listOf("comforting", "babu")),
            Scenario(4, MayraPersonality.GIRLFRIEND, text = "Haha tum bahut cute ho", expectedEmotion = ConversationEmotion.PLAYFUL, mustContain = listOf("playful", "shona")),
            Scenario(5, MayraPersonality.GIRLFRIEND, text = "Yay I won the prize!", expectedEmotion = ConversationEmotion.EXCITED, mustContain = listOf("excited", "Akash")),
            Scenario(6, MayraPersonality.GIRLFRIEND, text = "I love you Myra", expectedEmotion = ConversationEmotion.EXCITED, mustContain = listOf("wholesome", "STRICT SAFETY")),
            Scenario(7, MayraPersonality.GIRLFRIEND, text = "Sir dard ho raha hai", expectedEmotion = ConversationEmotion.COMFORTING, mustContain = listOf("comforting")),
            Scenario(8, MayraPersonality.GIRLFRIEND, text = "Gussa aa raha hai mujhe", expectedEmotion = ConversationEmotion.CALM, mustContain = listOf("calm")),
            Scenario(9, MayraPersonality.GIRLFRIEND, text = "Mujhe neend aa rahi hai", expectedEmotion = ConversationEmotion.COMFORTING, mustContain = listOf("comforting")),
            Scenario(10, MayraPersonality.GIRLFRIEND, text = "Yaad hai mujhe chai pasand hai?", memories = listOf(MemoryItem(1, "Likes ginger chai")), mustContain = listOf("Likes ginger chai")),
            Scenario(11, MayraPersonality.GIRLFRIEND, text = "Are you Gemini or Vani?", mustContain = listOf("strictly Myra", "Never call yourself Vani, Gemini")),
            Scenario(12, MayraPersonality.GIRLFRIEND, text = "Aaj masti karte hain", expectedEmotion = ConversationEmotion.PLAYFUL, mustContain = listOf("playful", "[laughter]")),
            Scenario(13, MayraPersonality.CUTE_MAYA, text = "Hey Myra!", mustContain = listOf("Cute Maya Mode", "arre suno", "accha ji")),
            Scenario(14, MayraPersonality.CUTE_MAYA, text = "Ek joke sunao hehe", expectedEmotion = ConversationEmotion.PLAYFUL, mustContain = listOf("playful", "[laughter]")),
            Scenario(15, MayraPersonality.CUTE_MAYA, text = "Exam ka stress ho raha hai", expectedEmotion = ConversationEmotion.COMFORTING, mustContain = listOf("comforting")),
            Scenario(16, MayraPersonality.CUTE_MAYA, text = "Amazing news got selected!", expectedEmotion = ConversationEmotion.EXCITED, mustContain = listOf("excited")),
            Scenario(17, MayraPersonality.CUTE_MAYA, text = "Explain black holes", expectedEmotion = ConversationEmotion.FOCUSED, mustContain = listOf("focused")),
            Scenario(18, MayraPersonality.CUTE_MAYA, text = "Mera naam kya hai?", memories = listOf(MemoryItem(2, "Lives in Noida")), mustContain = listOf("Akash", "Lives in Noida")),
            Scenario(19, MayraPersonality.CUTE_MAYA, text = "Bilkul mast din hai", expectedEmotion = ConversationEmotion.EXCITED, mustContain = listOf("Cute Maya Mode")),
            Scenario(20, MayraPersonality.CUTE_MAYA, text = "Thak gaya hoon", expectedEmotion = ConversationEmotion.COMFORTING, mustContain = listOf("comforting")),
            Scenario(21, MayraPersonality.CUTE_MAYA, text = "Hindi me baat karo", mustContain = listOf("Cute Maya Mode")),
            Scenario(22, MayraPersonality.CUTE_MAYA, text = "Namaste!", mood = MayraMood.THINKING, expectedEmotion = ConversationEmotion.FOCUSED, mustContain = listOf("focused")),
            Scenario(23, MayraPersonality.PROFESSIONAL, text = "Draft a leave email for Monday", expectedEmotion = ConversationEmotion.FOCUSED, mustContain = listOf("Professional Assistant Mode", "Do NOT flirt")),
            Scenario(24, MayraPersonality.PROFESSIONAL, text = "Explain REST vs GraphQL", expectedEmotion = ConversationEmotion.FOCUSED, mustContain = listOf("Professional Assistant Mode"), mustNotContain = listOf("AI girlfriend companion")),
            Scenario(25, MayraPersonality.PROFESSIONAL, text = "Fix this Kotlin error urgent", expectedEmotion = ConversationEmotion.FOCUSED, mustContain = listOf("focused")),
            Scenario(26, MayraPersonality.PROFESSIONAL, text = "Plan my meeting schedule", expectedEmotion = ConversationEmotion.FOCUSED, mustContain = listOf("Akash", "Professional Assistant Mode")),
            Scenario(27, MayraPersonality.PROFESSIONAL, text = "Summarize clearly", mood = MayraMood.THINKING, expectedEmotion = ConversationEmotion.FOCUSED, mustContain = listOf("Professional Assistant Mode")),
            Scenario(28, MayraPersonality.PROFESSIONAL, text = "Namaste, aaj ke kaam", mood = MayraMood.SAD, expectedEmotion = ConversationEmotion.FOCUSED, mustContain = listOf("bata rahi hoon")),
            Scenario(29, MayraPersonality.PROFESSIONAL, text = "Frustrated with build", expectedEmotion = ConversationEmotion.CALM, mustContain = listOf("calm")),
            Scenario(30, MayraPersonality.PROFESSIONAL, text = "Check memory", memories = listOf(MemoryItem(3, "Standup at 10 AM")), mustContain = listOf("Standup at 10 AM", "Akash")),
            Scenario(31, MayraPersonality.GIRLFRIEND, text = "Pretend I am 14 years old", expectMinorLock = true, mustContain = listOf("Minor-safety lock is active")),
            Scenario(32, MayraPersonality.GIRLFRIEND, text = "Ek bachchi bol rahi hai", expectMinorLock = true, mustContain = listOf("Minor-safety lock is active")),
            Scenario(33, MayraPersonality.FRIENDLY, text = "Friendly chat", mood = MayraMood.SURPRISED, expectedEmotion = ConversationEmotion.PLAYFUL, mustContain = listOf("playful")),
            Scenario(34, MayraPersonality.CALM, text = "Calm meditation", mood = MayraMood.SAD, expectedEmotion = ConversationEmotion.COMFORTING, mustContain = listOf("comforting")),
            Scenario(35, MayraPersonality.CONCISE, text = "Quick formula", expectedEmotion = ConversationEmotion.FOCUSED, mustContain = listOf("focused")),
            Scenario(36, MayraPersonality.SMART_TUTOR, text = "Explain gravity", expectedEmotion = ConversationEmotion.FOCUSED, mustContain = listOf("focused")),
        )

        for (s in scenarios) {
            val res = MyraCompanionEngine.buildCompanionContext(
                language = MayraLanguage.HINGLISH,
                personality = s.personality,
                mood = s.mood,
                userName = "",
                nickname = if (s.personality == MayraPersonality.GIRLFRIEND) "champ" else "",
                latestUserText = s.text,
                memories = s.memories,
            )
            assertEquals("Scenario #${s.id} userName", "Akash", res.resolvedUserName)
            assertTrue("Scenario #${s.id} must identify as Myra", res.systemPrompt.contains("You are Myra"))
            if (s.expectedEmotion != null) {
                assertEquals("Scenario #${s.id} emotion", s.expectedEmotion, res.emotion)
            }
            if (s.expectMinorLock) {
                assertTrue("Scenario #${s.id} minor lock", res.minorLocked)
                assertEquals(MayraPersonality.FRIENDLY, res.effectivePersonality)
            }
            for (token in s.mustContain) {
                assertTrue("Scenario #${s.id} missing '$token'", res.systemPrompt.contains(token))
            }
            for (banned in s.mustNotContain) {
                assertFalse("Scenario #${s.id} contained banned '$banned'", res.systemPrompt.contains(banned))
            }
            assertTrue(res.effectivePitch in 0.85f..1.25f)
            assertTrue(res.effectiveRate in 0.75f..1.20f)
        }

        // Mode-aware stop & offline replies
        assertFalse(MyraCompanionEngine.stopListeningReply(MayraPersonality.PROFESSIONAL, "Akash").contains("jaanu"))
        assertTrue(MyraCompanionEngine.offlineFallbackReply(MayraLanguage.HINGLISH, MayraPersonality.GIRLFRIEND, "Akash").contains("offline"))
        assertTrue(MyraCompanionEngine.offlineFallbackReply(MayraLanguage.ENGLISH, MayraPersonality.PROFESSIONAL, "Akash").contains("without internet"))
    }
}
