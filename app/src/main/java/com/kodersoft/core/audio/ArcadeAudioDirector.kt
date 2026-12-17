package com.kodersoft.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Manages continuous synthesized audio loops for StrikeMotion:
 * 1. Upbeat 120-BPM Arcade Background Music (with automatic ducking during voice callouts)
 * 2. Continuous Bowling Alley Room Ambience (active inside the Bowling Arena)
 * 3. Dynamic Ball-Rolling Loop (reacts to ball speed and gutter state in real time)
 */
class ArcadeAudioDirector {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050
    private val lock = Any()

    private var musicTrack: AudioTrack? = null
    private var ambienceTrack: AudioTrack? = null
    private var ballRollTrack: AudioTrack? = null

    @Volatile
    private var isReleased = false

    @Volatile
    private var isAppForeground = true

    @Volatile
    private var isInArena = false

    @Volatile
    private var isMusicEnabled = true

    @Volatile
    private var isAmbienceEnabled = true

    @Volatile
    private var isSfxEnabled = true

    @Volatile
    private var musicVolume = 0.65f

    @Volatile
    private var sfxVolume = 0.85f

    @Volatile
    private var isVoiceDucking = false

    @Volatile
    private var isBallRolling = false

    @Volatile
    private var lastBallSpeedMps = 6.5f

    @Volatile
    private var lastBallInGutter = false

    init {
        scope.launch {
            val musicPcm = generateArcadeLoungeMusic()
            val ambiencePcm = generateAlleyAmbience()
            val rollPcm = generateBallRollLoop()
            synchronized(lock) {
                if (isReleased) return@launch
                musicTrack = createLoopingTrack(
                    pcm = musicPcm,
                    contentType = AudioAttributes.CONTENT_TYPE_MUSIC
                )
                ambienceTrack = createLoopingTrack(
                    pcm = ambiencePcm,
                    contentType = AudioAttributes.CONTENT_TYPE_SONIFICATION
                )
                ballRollTrack = createLoopingTrack(
                    pcm = rollPcm,
                    contentType = AudioAttributes.CONTENT_TYPE_SONIFICATION
                )
                applyPlaybackStatesLocked()
            }
        }
    }

    fun updateSettings(
        musicEnabled: Boolean,
        ambienceEnabled: Boolean,
        sfxEnabled: Boolean,
        musicVol: Float,
        sfxVol: Float
    ) {
        synchronized(lock) {
            isMusicEnabled = musicEnabled
            isAmbienceEnabled = ambienceEnabled
            isSfxEnabled = sfxEnabled
            musicVolume = musicVol.coerceIn(0f, 1f)
            sfxVolume = sfxVol.coerceIn(0f, 1f)
            applyPlaybackStatesLocked()
        }
    }

    fun setInArena(inArena: Boolean) {
        synchronized(lock) {
            isInArena = inArena
            if (!inArena) {
                isBallRolling = false
            }
            applyPlaybackStatesLocked()
        }
    }

    fun setAppForeground(foreground: Boolean) {
        synchronized(lock) {
            isAppForeground = foreground
            if (!foreground) {
                isBallRolling = false
            }
            applyPlaybackStatesLocked()
        }
    }

    fun setVoiceDucking(ducking: Boolean) {
        synchronized(lock) {
            isVoiceDucking = ducking
            applyPlaybackStatesLocked()
        }
    }

    fun startBallRoll(speedMps: Float, inGutter: Boolean) {
        synchronized(lock) {
            isBallRolling = true
            lastBallSpeedMps = speedMps
            lastBallInGutter = inGutter
            applyBallRollStateLocked()
        }
    }

    fun updateBallRoll(speedMps: Float, inGutter: Boolean) {
        synchronized(lock) {
            if (!isBallRolling) return
            lastBallSpeedMps = speedMps
            lastBallInGutter = inGutter
            applyBallRollStateLocked()
        }
    }

    fun stopBallRoll() {
        synchronized(lock) {
            isBallRolling = false
            applyBallRollStateLocked()
        }
    }

    fun release() {
        synchronized(lock) {
            isReleased = true
            isBallRolling = false
            releaseTrackSafely(musicTrack)
            releaseTrackSafely(ambienceTrack)
            releaseTrackSafely(ballRollTrack)
            musicTrack = null
            ambienceTrack = null
            ballRollTrack = null
        }
        scope.cancel()
    }

    private fun applyPlaybackStatesLocked() {
        if (isReleased) return

        // 1. Background music
        val shouldPlayMusic = isAppForeground && isMusicEnabled && musicVolume > 0.01f
        musicTrack?.let { track ->
            try {
                if (shouldPlayMusic) {
                    val arenaFactor = if (isInArena) 0.78f else 1.0f
                    val duckFactor = if (isVoiceDucking) 0.38f else 1.0f
                    val gain = (musicVolume * 0.44f * arenaFactor * duckFactor).coerceIn(0f, 1f)
                    track.setVolume(gain)
                    if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                        track.play()
                    }
                } else if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                }
            } catch (_: Throwable) {
            }
        }

        // 2. Alley room ambience (active in Bowling Arena)
        val shouldPlayAmbience = isAppForeground && isInArena && isAmbienceEnabled && isSfxEnabled && sfxVolume > 0.01f
        ambienceTrack?.let { track ->
            try {
                if (shouldPlayAmbience) {
                    val duckFactor = if (isVoiceDucking) 0.55f else 1.0f
                    val gain = (sfxVolume * 0.28f * duckFactor).coerceIn(0f, 1f)
                    track.setVolume(gain)
                    if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                        track.play()
                    }
                } else if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                }
            } catch (_: Throwable) {
            }
        }

        // 3. Ball-rolling loop
        applyBallRollStateLocked()
    }

    private fun applyBallRollStateLocked() {
        val track = ballRollTrack ?: return
        val shouldPlayRoll = isAppForeground && isInArena && isBallRolling &&
            isAmbienceEnabled && isSfxEnabled && sfxVolume > 0.01f
        try {
            if (shouldPlayRoll) {
                val speedNorm = ((lastBallSpeedMps - 3.5f) / 6.0f).coerceIn(0f, 1f)
                val gutterFactor = if (lastBallInGutter) 0.62f else 1.0f
                val gain = (sfxVolume * (0.34f + 0.42f * speedNorm) * gutterFactor).coerceIn(0f, 1f)
                val targetRate = (sampleRate * (if (lastBallInGutter) 0.80f else (0.82f + 0.38f * speedNorm))).toInt()
                    .coerceIn(14000, 36000)
                track.setVolume(gain)
                track.playbackRate = targetRate
                if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    track.play()
                }
            } else if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.pause()
            }
        } catch (_: Throwable) {
        }
    }

    private fun createLoopingTrack(pcm: ShortArray, contentType: Int): AudioTrack? {
        return try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) return null
            val bufferBytes = maxOf(minBuf, pcm.size * 2)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(contentType)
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
            if (track.state != AudioTrack.STATE_INITIALIZED) {
                runCatching { track.release() }
                return null
            }
            track.write(pcm, 0, pcm.size)
            track.setLoopPoints(0, pcm.size, -1)
            track
        } catch (_: Throwable) {
            null
        }
    }

    private fun releaseTrackSafely(track: AudioTrack?) {
        if (track == null) return
        try {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.stop()
            }
        } catch (_: Throwable) {
        }
        try {
            track.release()
        } catch (_: Throwable) {
        }
    }

    /**
     * Synthesizes a 16-second (8-bar @ 120 BPM) upbeat sunlit arcade bowling groove:
     * Chord progression: Cmaj7 -> Am7 -> Fmaj7 -> G6 (repeated twice with bright synth melody).
     */
    private fun generateArcadeLoungeMusic(): ShortArray {
        val bpm = 120.0
        val beatSec = 60.0 / bpm // 0.5s
        val totalBeats = 32 // 8 bars of 4/4
        val totalSec = beatSec * totalBeats
        val totalSamples = (sampleRate * totalSec).toInt()
        val out = ShortArray(totalSamples)

        // Chord roots (Hz) per 4-beat bar (8 bars)
        val bassRoots = doubleArrayOf(
            130.81, 110.00, 87.31, 98.00,
            130.81, 110.00, 87.31, 98.00
        )
        // Warm electric piano chord voicings per bar
        val chords = arrayOf(
            doubleArrayOf(261.63, 329.63, 392.00, 493.88), // Cmaj7
            doubleArrayOf(220.00, 261.63, 329.63, 392.00), // Am7
            doubleArrayOf(174.61, 220.00, 261.63, 329.63), // Fmaj7
            doubleArrayOf(196.00, 246.94, 293.66, 329.63), // G6
            doubleArrayOf(261.63, 329.63, 392.00, 493.88), // Cmaj7
            doubleArrayOf(220.00, 261.63, 329.63, 392.00), // Am7
            doubleArrayOf(174.61, 220.00, 261.63, 329.63), // Fmaj7
            doubleArrayOf(196.00, 246.94, 293.66, 392.00)  // G6
        )
        // Cheerful 8th-note arcade lead pattern (0.0 = rest), 64 eighth-notes across 8 bars
        val melodyNotes = doubleArrayOf(
            // Bar 1 (Cmaj7)
            523.25, 0.0, 659.25, 0.0, 783.99, 659.25, 587.33, 0.0,
            // Bar 2 (Am7)
            523.25, 0.0, 440.00, 523.25, 659.25, 0.0, 587.33, 523.25,
            // Bar 3 (Fmaj7)
            440.00, 0.0, 523.25, 659.25, 698.46, 0.0, 659.25, 523.25,
            // Bar 4 (G6)
            587.33, 0.0, 659.25, 783.99, 659.25, 0.0, 587.33, 0.0,
            // Bar 5 (Cmaj7 - upbeat variation)
            783.99, 0.0, 659.25, 783.99, 1046.50, 0.0, 783.99, 659.25,
            // Bar 6 (Am7)
            659.25, 0.0, 523.25, 659.25, 783.99, 659.25, 523.25, 0.0,
            // Bar 7 (Fmaj7)
            523.25, 659.25, 698.46, 0.0, 880.00, 0.0, 783.99, 659.25,
            // Bar 8 (G6 turnaround)
            587.33, 659.25, 783.99, 0.0, 659.25, 587.33, 523.25, 0.0
        )

        val rng = Random(4242)
        val fadeSamples = (sampleRate * 0.04f).toInt()

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val beatPos = t / beatSec
            val barIdx = (beatPos / 4.0).toInt().coerceIn(0, 7)
            val beatInBar = beatPos - barIdx * 4.0
            val fracBeat = beatPos - beatPos.toInt()
            val eighthIdx = (beatPos * 2.0).toInt().coerceIn(0, melodyNotes.lastIndex)
            val fracEighth = (beatPos * 2.0) - eighthIdx

            // 1. Warm bouncy synth bass on beats 1, 2.5, 3, 4
            val bassRoot = bassRoots[barIdx]
            val bassNoteFreq = if (beatInBar >= 3.0) bassRoot * 1.5 else bassRoot
            val bassTrig = when {
                beatInBar < 1.0 -> beatInBar
                beatInBar < 2.5 -> (beatInBar - 1.5).coerceAtLeast(0.0)
                beatInBar < 3.0 -> beatInBar - 2.5
                else -> beatInBar - 3.0
            }
            val bassEnv = if (beatInBar in 1.0..1.5) 0.15 else exp(-bassTrig * 5.2)
            val bass = (sin(2.0 * PI * bassNoteFreq * t) * 0.72 +
                sin(2.0 * PI * bassNoteFreq * 2.0 * t) * 0.18) * bassEnv * 0.30

            // 2. Electric piano pad chords (gentle pulse on every beat)
            val chord = chords[barIdx]
            val chordEnv = (0.35 + 0.65 * exp(-fracBeat * 3.8)) * 0.068
            var pad = 0.0
            for (f in chord) {
                pad += sin(2.0 * PI * f * t) + 0.15 * sin(2.0 * PI * f * 2.0 * t)
            }
            pad *= chordEnv

            // 3. Bright arcade bell lead melody
            val melFreq = melodyNotes[eighthIdx]
            val lead = if (melFreq > 0.0) {
                val leadEnv = exp(-fracEighth * 6.5) * (1.0 - exp(-fracEighth * 45.0))
                (sin(2.0 * PI * melFreq * t) * 0.78 +
                    sin(2.0 * PI * melFreq * 2.0 * t) * 0.16) * leadEnv * 0.16
            } else 0.0

            // 4. Soft arcade rhythm: kick on beats 1 & 3, subtle shaker/hat on off-beats
            val isKickBeat = (beatInBar < 0.25) || (beatInBar in 2.0..2.25)
            val kick = if (isKickBeat) {
                val kt = if (beatInBar < 1.0) beatInBar * beatSec else (beatInBar - 2.0) * beatSec
                val kickFreq = 52.0 + 75.0 * exp(-kt * 28.0)
                sin(2.0 * PI * kickFreq * kt) * exp(-kt * 18.0) * 0.20
            } else 0.0

            val hat = if (fracEighth < 0.14 && eighthIdx % 2 == 1) {
                (rng.nextDouble() * 2.0 - 1.0) * exp(-fracEighth * 38.0) * 0.045
            } else 0.0

            // Seamless crossfade envelope at loop edges
            val edgeEnv = when {
                i < fadeSamples -> i.toDouble() / fadeSamples
                i > totalSamples - fadeSamples -> (totalSamples - i).toDouble() / fadeSamples
                else -> 1.0
            }

            val mixed = ((bass + pad + lead + kick + hat) * edgeEnv * 0.85).coerceIn(-0.98, 0.98)
            out[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    /**
     * Synthesizes a 6-second warm bowling alley room ambience loop:
     * low-frequency wood/HVAC room tone + subtle distant bowling alley activity.
     */
    private fun generateAlleyAmbience(): ShortArray {
        val count = sampleRate * 6
        val out = ShortArray(count)
        val rng = Random(9001)
        var lp1 = 0f
        var lp2 = 0f
        var lp3 = 0f
        val fadeSamples = (sampleRate * 0.12f).toInt()

        // Two subtle distant pin clacks baked into the 6s room bed
        val distantHits = floatArrayOf(1.65f, 4.25f)

        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val white = rng.nextFloat() * 2f - 1f
            // Cascaded low-pass filter for warm pink-brown room warmth
            lp1 += 0.035f * (white - lp1)
            lp2 += 0.022f * (lp1 - lp2)
            lp3 += 0.012f * (lp2 - lp3)

            // Gentle distant ball return & HVAC hum
            val roomHum = (sin(2.0 * PI * 64.0 * t).toFloat() * 0.06f +
                sin(2.0 * PI * 128.0 * t).toFloat() * 0.03f) *
                (0.85f + 0.15f * sin(2.0 * PI * 0.33 * t).toFloat())

            // Subtle distant lane pin clatter
            var distantPins = 0f
            for (hitTime in distantHits) {
                val dt = t - hitTime
                if (dt in 0f..0.28f) {
                    val env = exp(-dt * 16f) * 0.09f
                    distantPins += (sin(2.0 * PI * 940.0 * dt).toFloat() * 0.5f +
                        sin(2.0 * PI * 1380.0 * dt).toFloat() * 0.35f +
                        (rng.nextFloat() * 2f - 1f) * 0.35f) * env
                }
            }

            val edgeEnv = when {
                i < fadeSamples -> i.toFloat() / fadeSamples
                i > count - fadeSamples -> (count - i).toFloat() / fadeSamples
                else -> 1f
            }

            val sample = ((lp2 * 0.85f + lp3 * 0.95f + roomHum + distantPins) * edgeEnv * 0.72f)
                .coerceIn(-0.95f, 0.95f)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    /**
     * Synthesizes a 1.6-second seamless maple-lane ball rolling sound:
     * deep wood rumble + textured contact grain + subtle rotational pulsation.
     */
    private fun generateBallRollLoop(): ShortArray {
        val count = (sampleRate * 1.6f).toInt()
        val out = ShortArray(count)
        val rng = Random(3003)
        var lpLow = 0f
        var lpMid = 0f
        var hpPrev = 0f
        val fadeSamples = (sampleRate * 0.06f).toInt()

        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val white = rng.nextFloat() * 2f - 1f

            // Low maple-floor rumble (~60-150Hz)
            lpLow += 0.055f * (white - lpLow)
            // Mid wood-board texture (~200-550Hz bandpass-ish)
            lpMid += 0.16f * (white - lpMid)
            val midGrain = lpMid - hpPrev * 0.85f
            hpPrev = lpMid

            // Ball rotation thrum (subtle periodic modulation)
            val rotMod = 0.82f + 0.18f * sin(2.0 * PI * 7.5 * t).toFloat()
            val woodResonance = (sin(2.0 * PI * 74.0 * t).toFloat() * 0.24f +
                sin(2.0 * PI * 118.0 * t).toFloat() * 0.14f) * rotMod

            val edgeEnv = when {
                i < fadeSamples -> i.toFloat() / fadeSamples
                i > count - fadeSamples -> (count - i).toFloat() / fadeSamples
                else -> 1f
            }

            val mixed = ((lpLow * 1.35f + midGrain * 0.30f + woodResonance) * rotMod * edgeEnv * 0.78f)
                .coerceIn(-0.95f, 0.95f)
            out[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
