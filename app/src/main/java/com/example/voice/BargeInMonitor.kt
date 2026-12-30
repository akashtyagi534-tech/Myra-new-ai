package com.example.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt

private const val TAG = "BargeInMonitor"
private const val SAMPLE_RATE = 16_000
private const val GRACE_PERIOD_MS = 450L
private const val SPEECH_RMS_THRESHOLD = 0.085f // ~2780/32768 normalized with AEC active
private const val REQUIRED_CONSECUTIVE_FRAMES = 3

/**
 * Lightweight barge-in energy monitor active only while Myra is speaking in hands-free mode.
 * Uses VOICE_COMMUNICATION + hardware AcousticEchoCanceler (when available) so Myra's own
 * TTS playback is suppressed while user speech interrupts her immediately.
 */
class BargeInMonitor(
    private val scope: CoroutineScope,
    private val onBargeInDetected: () -> Unit,
) {
    private var monitorJob: Job? = null

    @SuppressLint("MissingPermission")
    fun start() {
        stop()
        monitorJob = scope.launch(Dispatchers.IO) {
            var recorder: AudioRecord? = null
            var aec: AcousticEchoCanceler? = null
            var ns: NoiseSuppressor? = null
            try {
                val minBuf = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                )
                if (minBuf <= 0) return@launch

                val bufferSize = maxOf(minBuf, SAMPLE_RATE / 10 * 2) // >= 100ms
                recorder = try {
                    AudioRecord(
                        MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        bufferSize,
                    )
                } catch (_: Exception) {
                    AudioRecord(
                        MediaRecorder.AudioSource.MIC,
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        bufferSize,
                    )
                }

                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    Log.w(TAG, "AudioRecord failed to initialize for barge-in")
                    return@launch
                }

                if (AcousticEchoCanceler.isAvailable()) {
                    try {
                        aec = AcousticEchoCanceler.create(recorder.audioSessionId)?.apply {
                            enabled = true
                        }
                    } catch (_: Exception) {
                    }
                }
                if (NoiseSuppressor.isAvailable()) {
                    try {
                        ns = NoiseSuppressor.create(recorder.audioSessionId)?.apply {
                            enabled = true
                        }
                    } catch (_: Exception) {
                    }
                }

                recorder.startRecording()
                val startMs = System.currentTimeMillis()
                val frame = ShortArray(640) // 40ms @ 16kHz
                var consecutiveLoud = 0

                while (isActive) {
                    val read = recorder.read(frame, 0, frame.size)
                    if (read <= 0) continue

                    // Wait out speaker start pop/initial bleed
                    if (System.currentTimeMillis() - startMs < GRACE_PERIOD_MS) continue

                    var sumSq = 0.0
                    for (i in 0 until read) {
                        val s = frame[i] / 32768.0
                        sumSq += s * s
                    }
                    val rms = sqrt(sumSq / read).toFloat()

                    // Higher bar when hardware AEC isn't available so TTS doesn't self-interrupt
                    val threshold = if (aec?.enabled == true) SPEECH_RMS_THRESHOLD else 0.16f
                    if (rms >= threshold) {
                        consecutiveLoud++
                        if (consecutiveLoud >= REQUIRED_CONSECUTIVE_FRAMES) {
                            Log.d(TAG, "Barge-in triggered (rms=$rms, aec=${aec?.enabled == true})")
                            onBargeInDetected()
                            break
                        }
                    } else {
                        consecutiveLoud = 0
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Barge-in monitor stopped: ${e.message}")
            } finally {
                try { aec?.release() } catch (_: Exception) {}
                try { ns?.release() } catch (_: Exception) {}
                try { recorder?.stop() } catch (_: Exception) {}
                try { recorder?.release() } catch (_: Exception) {}
            }
        }
    }

    fun stop() {
        monitorJob?.cancel()
        monitorJob = null
    }
}
