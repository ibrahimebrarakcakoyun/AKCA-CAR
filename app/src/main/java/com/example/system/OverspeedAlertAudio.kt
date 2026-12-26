package com.example.system

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * High-clarity dual-tone automotive overspeed warning chime.
 * Uses USAGE_ALARM with transient music ducking so it stays clearly audible
 * over music playback and road noise in car head units.
 */
object OverspeedAlertAudio {
    private const val SAMPLE_RATE = 44100
    private val isPlaying = AtomicBoolean(false)

    private val cachedPcm: ShortArray by lazy { buildChimePcm() }

    fun play(context: Context) {
        if (!isPlaying.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        Thread {
            var audioTrack: AudioTrack? = null
            var audioManager: AudioManager? = null
            var focusRequest: AudioFocusRequest? = null
            try {
                audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                // Briefly duck music so the chime cuts clearly through the cabin
                if (audioManager != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                            .setAudioAttributes(attrs)
                            .setOnAudioFocusChangeListener { }
                            .build()
                        focusRequest = req
                        audioManager.requestAudioFocus(req)
                    } else {
                        @Suppress("DEPRECATION")
                        audioManager.requestAudioFocus(
                            null,
                            AudioManager.STREAM_ALARM,
                            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                        )
                    }
                }

                val pcm = cachedPcm
                val byteSize = pcm.size * 2
                val format = AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(byteSize)
                    .build()

                audioTrack.write(pcm, 0, pcm.size)
                audioTrack.setVolume(AudioTrack.getMaxVolume())
                audioTrack.play()

                val durationMs = ((pcm.size.toDouble() / SAMPLE_RATE) * 1000.0).roundToInt() + 90
                Thread.sleep(durationMs.toLong())
            } catch (_: Throwable) {
                playToneFallback()
            } finally {
                runCatching { audioTrack?.stop() }
                runCatching { audioTrack?.release() }
                if (audioManager != null) {
                    runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
                        } else {
                            @Suppress("DEPRECATION")
                            audioManager.abandonAudioFocus(null)
                        }
                    }
                }
                isPlaying.set(false)
            }
        }.apply {
            name = "OverspeedAlertAudio"
            isDaemon = true
            start()
        }
    }

    private fun playToneFallback() {
        var tg: ToneGenerator? = null
        try {
            tg = ToneGenerator(AudioManager.STREAM_ALARM, 100)
            repeat(3) { idx ->
                tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 150)
                if (idx < 2) Thread.sleep(210)
            }
            Thread.sleep(190)
        } catch (_: Throwable) {
            // Audio hardware unavailable
        } finally {
            runCatching { tg?.release() }
        }
    }

    /**
     * Synthesizes a 3-pulse dual-harmonic automotive radar/overspeed chime (~0.64s):
     * 1320 Hz (E6) -> 1760 Hz (A6) -> 1320+1760 Hz chord with crisp fade envelopes.
     */
    private fun buildChimePcm(): ShortArray {
        val gapSamples = (SAMPLE_RATE * 0.075).roundToInt()
        val pulse1 = synthTone(freqA = 1320.0, freqB = 2640.0, mixB = 0.25, durationSec = 0.14)
        val pulse2 = synthTone(freqA = 1760.0, freqB = 3520.0, mixB = 0.22, durationSec = 0.14)
        val pulse3 = synthTone(freqA = 1320.0, freqB = 1760.0, mixB = 0.50, durationSec = 0.21)

        val total = pulse1.size + gapSamples + pulse2.size + gapSamples + pulse3.size
        val out = ShortArray(total)
        var offset = 0
        pulse1.copyInto(out, offset)
        offset += pulse1.size + gapSamples
        pulse2.copyInto(out, offset)
        offset += pulse2.size + gapSamples
        pulse3.copyInto(out, offset)
        return out
    }

    private fun synthTone(freqA: Double, freqB: Double, mixB: Double, durationSec: Double): ShortArray {
        val count = (SAMPLE_RATE * durationSec).roundToInt()
        val fadeIn = min(count / 4, (SAMPLE_RATE * 0.008).roundToInt())
        val fadeOut = min(count / 3, (SAMPLE_RATE * 0.016).roundToInt())
        val out = ShortArray(count)
        val norm = 1.0 + mixB
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val wave = (sin(2.0 * PI * freqA * t) + mixB * sin(2.0 * PI * freqB * t)) / norm
            val env = when {
                i < fadeIn -> i.toDouble() / fadeIn
                i > count - fadeOut -> (count - i).toDouble() / fadeOut
                else -> 1.0
            }
            val sample = (wave * env * 0.88 * Short.MAX_VALUE).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }
}
