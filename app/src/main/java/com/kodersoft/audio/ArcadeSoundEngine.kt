package com.kodersoft.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class ArcadeSoundEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050

    fun playRollRelease() {
        playAsync(generateRollWhoosh())
    }

    fun playBumperBoing() {
        playAsync(generateBoing())
    }

    fun playPinCrash(pinCount: Int) {
        val intensity = (pinCount.coerceIn(1, 10) / 10f).coerceIn(0.35f, 1.0f)
        playAsync(generatePinClatter(intensity))
    }

    fun playStrikeFanfare() {
        playAsync(generateChime(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f), noteMs = 95))
    }

    fun playSpareChime() {
        playAsync(generateChime(floatArrayOf(659.25f, 987.77f), noteMs = 110))
    }

    fun playGutterWhomp() {
        playAsync(generateSlide(startFreq = 310f, endFreq = 140f, durationMs = 280))
    }

    fun playReadyLock() {
        playAsync(generateChime(floatArrayOf(587.33f, 880f), noteMs = 70))
    }

    fun playCountdownTick(finalThree: Boolean) {
        val freq = if (finalThree) 880f else 523.25f
        playAsync(generateChime(floatArrayOf(freq), noteMs = 65))
    }

    fun playCalibrationSuccess() {
        playAsync(generateChime(floatArrayOf(523.25f, 659.25f, 1046.5f), noteMs = 85))
    }

    fun playPowerBoost() {
        playAsync(generateSlide(startFreq = 360f, endFreq = 920f, durationMs = 210))
    }

    private fun playAsync(pcm: ShortArray) {
        scope.launch {
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val bufferBytes = maxOf(minBuf, pcm.size * 2)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val durationMs = (pcm.size * 1000L) / sampleRate + 60L
                kotlinx.coroutines.delay(durationMs)
                track.stop()
                track.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun generateRollWhoosh(): ShortArray {
        val count = (sampleRate * 0.24f).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = sin(PI * i / count).toFloat() * 0.35f
            val lowTone = sin(2.0 * PI * (115f + 95f * t) * t).toFloat()
            val noise = (Random.nextFloat() * 2f - 1f) * 0.35f
            out[i] = ((lowTone * 0.65f + noise) * env * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun generateBoing(): ShortArray {
        val count = (sampleRate * 0.22f).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val freq = 260f + 420f * (t / 0.22f)
            val env = exp(-t * 10f) * 0.55f
            val sample = sin(2.0 * PI * freq * t).toFloat()
            out[i] = (sample * env * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun generatePinClatter(intensity: Float): ShortArray {
        val count = (sampleRate * 0.32f).toInt()
        val out = ShortArray(count)
        val woodFreqs = floatArrayOf(820f, 1180f, 1640f, 2150f)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val decay = exp(-t * 14f)
            var wood = 0f
            for (f in woodFreqs) {
                wood += sin(2.0 * PI * f * t).toFloat() * 0.22f
            }
            val crack = (Random.nextFloat() * 2f - 1f) * exp(-t * 26f) * 0.55f
            val secondaryHit = if (t > 0.06f) {
                sin(2.0 * PI * 1420f * (t - 0.06f)).toFloat() * exp(-(t - 0.06f) * 18f) * 0.45f
            } else 0f
            val mixed = ((wood * decay + crack + secondaryHit) * intensity * 0.72f).coerceIn(-1f, 1f)
            out[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun generateChime(freqs: FloatArray, noteMs: Int): ShortArray {
        val samplesPerNote = (sampleRate * noteMs) / 1000
        val out = ShortArray(samplesPerNote * freqs.size)
        freqs.forEachIndexed { idx, freq ->
            for (i in 0 until samplesPerNote) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * 9.5f) * 0.52f
                val tone = sin(2.0 * PI * freq * t).toFloat() * 0.75f +
                    sin(2.0 * PI * freq * 2.0 * t).toFloat() * 0.25f
                out[idx * samplesPerNote + i] = (tone * env * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return out
    }

    private fun generateSlide(startFreq: Float, endFreq: Float, durationMs: Int): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val p = i.toFloat() / count
            val freq = startFreq + (endFreq - startFreq) * p
            phase += 2.0 * PI * freq / sampleRate
            val env = (1f - p) * 0.45f
            out[i] = (sin(phase).toFloat() * env * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
