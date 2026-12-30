package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

private const val TAG = "CartesiaTtsClient"
private const val CARTESIA_TTS_URL = "https://api.cartesia.ai/tts/bytes"
private const val CARTESIA_VERSION = "2024-06-10"
private const val CARTESIA_MODEL = "sonic-multilingual"

/**
 * Optional BYOK Cartesia Sonic Neural Female Voice client.
 * Whenever no API key is set, offline, or synthesis fails, callers fall back
 * seamlessly to Myra's offline female Android TextToSpeech engine.
 */
class CartesiaTtsClient(private val appContext: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val seq = AtomicInteger(0)

    @Volatile
    private var activeCall: Call? = null

    @Volatile
    private var activePlayer: MediaPlayer? = null

    @Volatile
    private var activeFile: File? = null

    fun stop() {
        seq.incrementAndGet()
        try {
            activeCall?.cancel()
        } catch (_: Exception) {
        } finally {
            activeCall = null
        }
        try {
            activePlayer?.apply {
                setOnCompletionListener(null)
                setOnErrorListener(null)
                if (isPlaying) stop()
                release()
            }
        } catch (_: Exception) {
        } finally {
            activePlayer = null
        }
        try {
            activeFile?.delete()
        } catch (_: Exception) {
        } finally {
            activeFile = null
        }
    }

    /**
     * Blocking helper (call from Dispatchers.IO).
     * Returns true if playback started cleanly; false if caller should fall back to offline TTS.
     */
    fun trySynthesizeAndPlay(
        text: String,
        apiKey: String,
        voiceId: String,
        languageCode: String,
        onStarted: () -> Unit,
        onFinished: () -> Unit,
    ): Boolean {
        val cleanKey = apiKey.trim()
        val cleanVoice = voiceId.trim()
        if (cleanKey.isEmpty() || cleanVoice.isEmpty() || text.isBlank()) return false

        stop()
        val mySeq = seq.get()

        return try {
            val payload = JSONObject().apply {
                put("model_id", CARTESIA_MODEL)
                put("transcript", text)
                put("voice", JSONObject().apply {
                    put("mode", "id")
                    put("id", cleanVoice)
                })
                put("language", languageCode.lowercase().substringBefore('-').ifEmpty { "hi" })
                put("output_format", JSONObject().apply {
                    put("container", "mp3")
                    put("encoding", "mp3")
                    put("sample_rate", 44100)
                })
            }
            val req = Request.Builder()
                .url(CARTESIA_TTS_URL)
                .addHeader("X-API-Key", cleanKey)
                .addHeader("Cartesia-Version", CARTESIA_VERSION)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            val call = client.newCall(req)
            activeCall = call
            val bytes = call.execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "Cartesia HTTP ${resp.code}; falling back to offline TTS")
                    return false
                }
                resp.body?.bytes() ?: return false
            }
            if (seq.get() != mySeq || bytes.isEmpty()) return false
            activeCall = null

            val tmpFile = File.createTempFile("myra_cartesia_", ".mp3", appContext.cacheDir)
            tmpFile.writeBytes(bytes)
            activeFile = tmpFile

            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(tmpFile.absolutePath)
                setOnCompletionListener {
                    if (seq.get() == mySeq) {
                        stop()
                        onFinished()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (seq.get() == mySeq) {
                        stop()
                        onFinished()
                    }
                    true
                }
                prepare()
            }
            if (seq.get() != mySeq) {
                player.release()
                tmpFile.delete()
                return false
            }
            activePlayer = player
            onStarted()
            player.start()
            true
        } catch (e: Exception) {
            if (seq.get() == mySeq) {
                Log.w(TAG, "Cartesia synthesis/playback failed; falling back to offline TTS", e)
                stop()
            }
            false
        }
    }
}
