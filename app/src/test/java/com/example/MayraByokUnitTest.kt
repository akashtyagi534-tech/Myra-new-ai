package com.example

import com.example.ai.MayraAiRepository
import com.example.data.SecureKeyStore
import com.example.model.ChatMessage
import com.example.model.MayraLanguage
import com.example.model.MayraMood
import com.example.model.MayraPersonality
import com.example.model.MemoryItem
import com.example.model.MessageRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.test.core.app.ApplicationProvider
import android.content.Context

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MayraByokUnitTest {

    @Test
    fun `maskKey hides middle characters safely`() {
        assertEquals("", SecureKeyStore.maskKey(""))
        assertEquals("", SecureKeyStore.maskKey(null))
        assertEquals("••••••", SecureKeyStore.maskKey("123456"))
        assertEquals("AIza••••••9kQx", SecureKeyStore.maskKey("AIzaSyDummyKeyValue9kQx"))
        assertEquals("AIzaSyTest123", SecureKeyStore.sanitizeKey("  \"Bearer AIzaSyTest123\n\u200B\"  "))
    }

    @Test
    fun `extractGeminiTextDelta ignores thought parts and concatenates text`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = MayraAiRepository(context)
        val json = """
            {
              "candidates": [{
                "content": {
                  "parts": [
                    { "thought": true, "text": "internal thinking" },
                    { "text": "Hello " },
                    { "text": "Akash!" }
                  ]
                }
              }]
            }
        """.trimIndent()

        assertEquals("Hello Akash!", repo.extractGeminiTextDelta(json))
    }

    @Test
    fun `buildGeminiRequestBody maps roles and system instruction`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = MayraAiRepository(context)
        val history = listOf(
            ChatMessage(id = 1, role = MessageRole.USER, text = "Hi"),
            ChatMessage(id = 2, role = MessageRole.MAYRA, text = "Hello!"),
        )
        val body = repo.buildGeminiRequestBody(
            systemPrompt = "You are Myra.",
            history = history,
            userMessage = "How are you?",
        )

        val sysText = body.getJSONObject("systemInstruction")
            .getJSONArray("parts")
            .getJSONObject(0)
            .getString("text")
        assertEquals("You are Myra.", sysText)

        val contents = body.getJSONArray("contents")
        assertEquals(3, contents.length())
        assertEquals("user", contents.getJSONObject(0).getString("role"))
        assertEquals("model", contents.getJSONObject(1).getString("role"))
        assertEquals("user", contents.getJSONObject(2).getString("role"))
    }

    @Test
    fun `buildSystemPromptText includes brand mood and saved memories`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = MayraAiRepository(context)
        val prompt = repo.buildSystemPromptText(
            language = MayraLanguage.HINGLISH,
            personality = MayraPersonality.FRIENDLY,
            mood = MayraMood.HAPPY,
            userName = "Akash",
            conciseVoiceMode = false,
            memories = listOf(MemoryItem(id = 1, fact = "Likes space facts")),
        )
        assertTrue(prompt.contains("Myra"))
        assertTrue(prompt.contains("Akash"))
        assertTrue(prompt.contains("Happy"))
        assertTrue(prompt.contains("Likes space facts"))
        assertFalse(prompt.contains("You are Vani"))
    }

    @Test
    fun `formatGeminiHttpError returns friendly messages`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = MayraAiRepository(context)
        assertTrue(repo.formatGeminiHttpError(400, """{"error":{"message":"API key not valid"}}""", "gemini-2.5-flash").contains("Invalid Gemini API key"))
        assertTrue(repo.formatGeminiHttpError(429, "", "gemini-2.5-flash").contains("429"))
        assertTrue(repo.formatGeminiHttpError(404, "", "bad-model").contains("bad-model"))
    }

    @Test
    fun `buildSystemPromptText for Girlfriend mode includes affectionate soft voice rules`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = MayraAiRepository(context)
        val prompt = repo.buildSystemPromptText(
            language = MayraLanguage.HINGLISH,
            personality = MayraPersonality.GIRLFRIEND,
            mood = MayraMood.HAPPY,
            userName = "Akash",
            conciseVoiceMode = false,
            memories = emptyList(),
        )
        assertTrue(prompt.contains("girlfriend"))
        assertTrue(prompt.contains("jaanu"))
        assertTrue(prompt.contains("babu"))
        assertTrue(prompt.contains("shona"))
        assertTrue(prompt.contains("mera bachha"))
    }
}
