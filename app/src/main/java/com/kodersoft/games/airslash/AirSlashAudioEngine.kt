package com.kodersoft.games.airslash

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Sample-accurate rhythm audio engine for AirSlash.
 *
 * Synthesizes a beat-locked EDM/arcade backing track into a static [AudioTrack]
 * and exposes [getSongTimeSec] directly from [AudioTrack.getPlaybackHeadPosition]
 * (hardware DSP sample clock) rather than frame delta time.
 */
class AirSlashAudioEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050
    private val lock = Any()
    private val sfxSemaphore = Semaphore(4)

    private var musicTrack: AudioTrack? = null
    private var totalFrames: Int = 0

    @Volatile
    private var isReleased = false

    @Volatile
    var soundEnabled: Boolean = true
        set(value) {
            field = value
            synchronized(lock) {
                runCatching {
                    val t = musicTrack
                    if (t != null && t.state == AudioTrack.STATE_INITIALIZED) {
                        t.setVolume(if (value) 0.72f else 0f)
                    }
                }
            }
        }

    fun prepareTrack(track: AirSlashSongTrack, onReady: () -> Unit = {}) {
        scope.launch {
            val pcm = synthesizeTrackPcm(track)
            synchronized(lock) {
                if (isReleased) return@launch
                releaseMusicTrackLocked()
                runCatching {
                    val minBuf = AudioTrack.getMinBufferSize(
                        sampleRate,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    )
                    if (minBuf <= 0) return@runCatching
                    val byteSize = maxOf(minBuf, pcm.size * 2)
                    val audioTrack = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setSampleRate(sampleRate)
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .setBufferSizeInBytes(byteSize)
                        .build()

                    if (audioTrack.state != AudioTrack.STATE_INITIALIZED) {
                        runCatching { audioTrack.release() }
                        return@runCatching
                    }

                    audioTrack.write(pcm, 0, pcm.size)
                    audioTrack.setVolume(if (soundEnabled) 0.72f else 0f)
                    totalFrames = pcm.size
                    musicTrack = audioTrack
                }
            }
            onReady()
        }
    }

    fun playMusic() {
        synchronized(lock) {
            val t = musicTrack ?: return
            if (t.state != AudioTrack.STATE_INITIALIZED) return
            runCatching {
                if (t.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    t.play()
                }
            }
        }
    }

    fun pauseMusic() {
        synchronized(lock) {
            val t = musicTrack ?: return
            if (t.state != AudioTrack.STATE_INITIALIZED) return
            runCatching {
                if (t.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    t.pause()
                }
            }
        }
    }

    fun stopAndResetMusic() {
        synchronized(lock) {
            val t = musicTrack ?: return
            if (t.state != AudioTrack.STATE_INITIALIZED) return
            runCatching {
                if (t.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    t.pause()
                }
                t.flush()
                t.setPlaybackHeadPosition(0)
            }
        }
    }

    /**
     * Returns the current playback time in seconds from the hardware AudioTrack DSP head.
     */
    fun getSongTimeSec(): Float {
        synchronized(lock) {
            val t = musicTrack ?: return 0f
            if (t.state != AudioTrack.STATE_INITIALIZED) return 0f
            val headFrames = runCatching { t.playbackHeadPosition }.getOrDefault(0)
                .coerceIn(0, totalFrames.coerceAtLeast(1))
            return headFrames.toFloat() / sampleRate.toFloat()
        }
    }

    fun isTrackFinished(): Boolean {
        synchronized(lock) {
            if (totalFrames <= 0) return false
            val t = musicTrack ?: return false
            if (t.state != AudioTrack.STATE_INITIALIZED) return false
            val head = runCatching { t.playbackHeadPosition }.getOrDefault(0)
            return head >= totalFrames - 256
        }
    }

    fun playHitSfx(type: AirSlashNoteType, judgment: AirSlashJudgment) {
        if (!soundEnabled || isReleased) return
        scope.launch {
            val pcm = when {
                judgment == AirSlashJudgment.MISS -> synthesizeMissSfx()
                type == AirSlashNoteType.BIG_STAR_DRUM -> synthesizeDrumHitSfx()
                type == AirSlashNoteType.CATCH_TAP || type == AirSlashNoteType.WHEEL_SPIRAL -> synthesizeChimeSfx(judgment)
                else -> synthesizeSlashSfx(judgment)
            }
            playOneShotPcm(pcm, volume = 0.85f)
        }
    }

    fun playCountdownTick(finalGo: Boolean) {
        if (!soundEnabled || isReleased) return
        scope.launch {
            val freq = if (finalGo) 880.0 else 523.25
            val dur = if (finalGo) 0.22 else 0.12
            val count = (sampleRate * dur).toInt()
            val pcm = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * 14.0)
                val s = sin(2.0 * PI * freq * t) * env * 0.45
                pcm[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playOneShotPcm(pcm, volume = 0.75f)
        }
    }

    fun release() {
        isReleased = true
        synchronized(lock) {
            releaseMusicTrackLocked()
        }
        scope.cancel()
    }

    private fun releaseMusicTrackLocked() {
        musicTrack?.let { t ->
            runCatching {
                if (t.state == AudioTrack.STATE_INITIALIZED && t.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    t.stop()
                }
            }
            runCatching {
                t.release()
            }
        }
        musicTrack = null
        totalFrames = 0
    }

    private suspend fun playOneShotPcm(pcm: ShortArray, volume: Float) {
        if (isReleased || pcm.isEmpty()) return
        if (!sfxSemaphore.tryAcquire()) return
        try {
            runCatching {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBuf <= 0) return@runCatching
                val byteSize = maxOf(minBuf, pcm.size * 2)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(byteSize)
                    .build()
                if (track.state != AudioTrack.STATE_INITIALIZED) {
                    runCatching { track.release() }
                    return@runCatching
                }
                try {
                    track.write(pcm, 0, pcm.size)
                    track.setVolume(volume)
                    track.play()
                    delay((pcm.size * 1000L / sampleRate) + 40L)
                } finally {
                    runCatching {
                        if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                            track.stop()
                        }
                    }
                    runCatching {
                        track.release()
                    }
                }
            }
        } finally {
            sfxSemaphore.release()
        }
    }

    private fun synthesizeTrackPcm(track: AirSlashSongTrack): ShortArray {
        val totalSamples = (track.durationSec * sampleRate).toInt().coerceAtLeast(sampleRate)
        val pcm = ShortArray(totalSamples)
        val secPerBeat = 60.0 / track.bpm.toDouble()
        val rng = Random(track.id.hashCode())

        // Chord progressions (MIDI roots) per preset
        val roots = when (track.synthPreset % 3) {
            0 -> intArrayOf(45, 41, 48, 43) // Am - F - C - G
            1 -> intArrayOf(48, 43, 45, 41) // C - G - Am - F
            else -> intArrayOf(40, 48, 43, 47) // Em - C - G - B
        }
        val arpOffsets = intArrayOf(0, 7, 12, 15, 12, 7, 19, 12)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val beat = t / secPerBeat
            val beatFrac = beat - kotlin.math.floor(beat)
            val beatTime = beatFrac * secPerBeat
            val barIdx = (beat / 4.0).toInt()
            val beatInBar = beat.toInt() % 4
            val step16 = ((beat * 4.0).toInt()) % 8
            val stepFrac = (beat * 4.0) - kotlin.math.floor(beat * 4.0)
            val stepTime = stepFrac * (secPerBeat / 4.0)

            var mix = 0.0

            // 1. Punchy 4-on-the-floor kick
            if (beatTime < 0.18) {
                val kickFreq = 48.0 + 110.0 * exp(-beatTime * 28.0)
                val kickEnv = exp(-beatTime * 16.0)
                mix += sin(2.0 * PI * kickFreq * beatTime) * kickEnv * 0.42
            }

            // 2. Snare/clap on beats 2 & 4
            if ((beatInBar == 1 || beatInBar == 3) && beatTime < 0.14) {
                val snareEnv = exp(-beatTime * 24.0)
                val noise = (rng.nextDouble() * 2.0 - 1.0) * snareEnv * 0.24
                val body = sin(2.0 * PI * 195.0 * beatTime) * snareEnv * 0.16
                mix += noise + body
            }

            // 3. Offbeat crisp hi-hat
            val halfBeatFrac = (beat * 2.0) - kotlin.math.floor(beat * 2.0)
            if (halfBeatFrac > 0.5 && stepTime < 0.05) {
                val hatEnv = exp(-stepTime * 65.0)
                mix += (rng.nextDouble() * 2.0 - 1.0) * hatEnv * 0.12
            }

            // 4. Driving offbeat synth bass
            val rootMidi = roots[barIdx % roots.size]
            val bassFreq = midiToFreq(rootMidi - 12)
            val bassEnv = exp(-stepTime * 9.0)
            val bassWave = sin(2.0 * PI * bassFreq * t) + 0.35 * sin(4.0 * PI * bassFreq * t)
            mix += bassWave * bassEnv * 0.22

            // 5. Melodic synth arpeggio (after 4-beat intro)
            if (beat >= 4.0) {
                val arpMidi = rootMidi + 12 + arpOffsets[step16 % arpOffsets.size]
                val arpFreq = midiToFreq(arpMidi)
                val arpEnv = exp(-stepTime * 11.0)
                val lead = sin(2.0 * PI * arpFreq * t) * 0.65 +
                    sin(2.0 * PI * arpFreq * 2.0 * t) * 0.25
                mix += lead * arpEnv * 0.18
            }

            // Fade out last 1.5s cleanly
            val remaining = track.durationSec - t
            val fadeOut = if (remaining < 1.5) (remaining / 1.5).coerceIn(0.0, 1.0) else 1.0
            val sample = (mix * fadeOut * 0.85 * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcm[i] = sample.toShort()
        }
        return pcm
    }

    private fun synthesizeSlashSfx(judgment: AirSlashJudgment): ShortArray {
        val count = (sampleRate * 0.14).toInt()
        val pcm = ShortArray(count)
        val rng = Random(42)
        val pitch = if (judgment == AirSlashJudgment.PERFECT) 1150.0 else 860.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 24.0)
            val sweep = sin(2.0 * PI * (pitch - t * 2800.0).coerceAtLeast(180.0) * t) * 0.45
            val air = (rng.nextDouble() * 2.0 - 1.0) * 0.28
            pcm[i] = ((sweep + air) * env * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return pcm
    }

    private fun synthesizeChimeSfx(judgment: AirSlashJudgment): ShortArray {
        val count = (sampleRate * 0.16).toInt()
        val pcm = ShortArray(count)
        val freq = if (judgment == AirSlashJudgment.PERFECT) 1046.5 else 784.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 18.0)
            val s = (sin(2.0 * PI * freq * t) + 0.4 * sin(2.0 * PI * freq * 1.5 * t)) * env * 0.4
            pcm[i] = (s * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return pcm
    }

    private fun synthesizeDrumHitSfx(): ShortArray {
        val count = (sampleRate * 0.11).toInt()
        val pcm = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 28.0)
            val f = 140.0 + 180.0 * exp(-t * 45.0)
            val s = sin(2.0 * PI * f * t) * env * 0.55
            pcm[i] = (s * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return pcm
    }

    private fun synthesizeMissSfx(): ShortArray {
        val count = (sampleRate * 0.14).toInt()
        val pcm = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 18.0)
            val s = sin(2.0 * PI * 145.0 * t) * env * 0.35
            pcm[i] = (s * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return pcm
    }

    private fun midiToFreq(midi: Int): Double {
        return 440.0 * 2.0.pow((midi - 69) / 12.0)
    }
}
