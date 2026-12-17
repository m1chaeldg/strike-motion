package com.kodersoft.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Semaphore
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class ArcadeSoundEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050
    private val pcmCache = ConcurrentHashMap<String, ShortArray>()
    private val lastPlayedAtMs = ConcurrentHashMap<String, Long>()
    private val activeTracks = Semaphore(6)
    private val isReleased = AtomicBoolean(false)

    @Volatile
    var sfxVolume: Float = 0.85f

    fun playRollRelease() = playCached("roll_whoosh") { generateRollWhoosh() }

    fun playBumperBoing() = playCached("bumper_boing") { generateBoing() }

    fun playPinCrash(pinCount: Int) {
        val bucket = pinCount.coerceIn(1, 10)
        val intensity = (bucket / 10f).coerceIn(0.35f, 1.0f)
        playCached("pin_crash_$bucket") { generatePinClatter(intensity) }
    }

    fun playStrikeFanfare() = playCached("strike_fanfare") {
        generateChime(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f), noteMs = 95)
    }

    fun playSpareChime() = playCached("spare_chime") {
        generateChime(floatArrayOf(659.25f, 987.77f), noteMs = 110)
    }

    fun playGutterWhomp() = playCached("gutter_whomp") {
        generateSlide(startFreq = 310f, endFreq = 140f, durationMs = 280)
    }

    fun playReadyLock() = playCached("ready_lock") {
        generateChime(floatArrayOf(587.33f, 880f), noteMs = 70)
    }

    fun playCountdownTick(finalThree: Boolean) {
        val key = if (finalThree) "tick_high" else "tick_low"
        val freq = if (finalThree) 880f else 523.25f
        playCached(key) { generateChime(floatArrayOf(freq), noteMs = 65) }
    }

    fun playCalibrationSuccess() = playCached("cal_success") {
        generateChime(floatArrayOf(523.25f, 659.25f, 1046.5f), noteMs = 85)
    }

    fun playPowerBoost() = playCached("power_boost") {
        generateSlide(startFreq = 360f, endFreq = 920f, durationMs = 210)
    }

    fun playCoinEarned() = playCached("coin_earned") {
        generateChime(floatArrayOf(987.77f, 1318.51f), noteMs = 75)
    }

    fun playGiftReveal() = playCached("gift_reveal") {
        generateChime(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f, 1318.51f), noteMs = 82)
    }

    fun playTennisHit(isSmash: Boolean = false) {
        val key = if (isSmash) "tennis_smash" else "tennis_hit"
        playCached(key) { generateRacketPop(isShuttle = false, isSmash = isSmash) }
    }

    fun playBadmintonHit(isSmash: Boolean = false) {
        val key = if (isSmash) "badminton_smash" else "badminton_hit"
        playCached(key) { generateRacketPop(isShuttle = true, isSmash = isSmash) }
    }

    fun playCourtBounce() = playCached("court_bounce") {
        generateSlide(startFreq = 210f, endFreq = 115f, durationMs = 75)
    }

    fun playNetCord() = playCached("net_cord") {
        generateChime(floatArrayOf(280f, 195f), noteMs = 65)
    }

    fun playCourtPointWon(isPlayer: Boolean) {
        if (isPlayer) {
            playCached("court_pt_win") {
                generateChime(floatArrayOf(587.33f, 783.99f, 1046.5f), noteMs = 75)
            }
        } else {
            playCached("court_pt_lose") {
                generateSlide(startFreq = 360f, endFreq = 210f, durationMs = 200)
            }
        }
    }

    fun playCourtMatchVictory() = playCached("court_victory") {
        generateChime(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f, 1318.51f), noteMs = 100)
    }

    fun playSoccerKick(isPower: Boolean = false) {
        val key = if (isPower) "soccer_power_kick" else "soccer_kick"
        playCached(key) { generateSoccerKickThump(isPower) }
    }

    fun playSoccerWhistle() = playCached("soccer_whistle") {
        generateSlide(startFreq = 2650f, endFreq = 2850f, durationMs = 190)
    }

    fun playSoccerGoal() = playCached("soccer_goal") {
        generateChime(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f, 1567.98f), noteMs = 88)
    }

    fun playSoccerSave() = playCached("soccer_save") {
        generateSlide(startFreq = 220f, endFreq = 95f, durationMs = 140)
    }

    fun playSoccerPostClang() = playCached("soccer_post") {
        generatePostClang()
    }

    fun playBalloonPop(comboLevel: Int = 1) {
        val noteIndex = (comboLevel - 1).coerceIn(0, 7)
        playCached("balloon_pop_$noteIndex") {
            generateBalloonPop(noteIndex)
        }
    }

    fun playBalloonGoldenPop() = playCached("balloon_golden") {
        generateChime(floatArrayOf(783.99f, 1046.5f, 1318.51f, 1567.98f), noteMs = 68)
    }

    fun playBalloonRainbowBurst() = playCached("balloon_rainbow") {
        generateChime(floatArrayOf(523.25f, 659.25f, 783.99f, 987.77f, 1174.66f, 1567.98f), noteMs = 55)
    }

    fun playBalloonFreeze() = playCached("balloon_freeze") {
        generateSlide(startFreq = 1120f, endFreq = 1860f, durationMs = 180)
    }

    fun playBalloonOops() = playCached("balloon_oops") {
        generateSlide(startFreq = 320f, endFreq = 135f, durationMs = 210)
    }

    fun playBalloonVictory() = playCached("balloon_victory") {
        generateChime(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f, 1318.51f, 1567.98f), noteMs = 92)
    }

    fun playJuglrBounce(multiplier: Int = 1, isHeavy: Boolean = false, isSuper: Boolean = false) {
        when {
            isHeavy -> playCached("juglr_heavy") {
                generateSoccerKickThump(isPower = true)
            }
            isSuper -> playCached("juglr_super") {
                generateSlide(startFreq = 540f, endFreq = 1280f, durationMs = 110)
            }
            multiplier >= 3 -> playCached("juglr_hacky") {
                generateChime(floatArrayOf(659.25f, 987.77f), noteMs = 55)
            }
            multiplier == 2 -> playCached("juglr_header") {
                generateChime(floatArrayOf(587.33f, 880.0f), noteMs = 52)
            }
            else -> playCached("juglr_hand") {
                generateBoing()
            }
        }
    }

    fun playJuglrStarPop() = playCached("juglr_star_pop") {
        generateChime(floatArrayOf(783.99f, 1046.5f, 1318.51f, 1567.98f), noteMs = 70)
    }

    fun playJuglrPowerUp() = playCached("juglr_powerup") {
        generateChime(floatArrayOf(523.25f, 659.25f, 783.99f, 1174.66f), noteMs = 64)
    }

    fun playJuglrFlowBonus() = playCached("juglr_flow") {
        generateChime(floatArrayOf(659.25f, 783.99f, 1046.5f), noteMs = 60)
    }

    fun playJuglrBombBoom() = playCached("juglr_bomb") {
        generateSlide(startFreq = 190f, endFreq = 58f, durationMs = 290)
    }

    fun playJuglrTrampoline() = playCached("juglr_trampoline") {
        generateSlide(startFreq = 220f, endFreq = 690f, durationMs = 150)
    }

    fun playPaddleBounce() = playCached("paddle_bounce") {
        generateChime(floatArrayOf(523.25f), noteMs = 70)
    }

    fun playBrickHit() = playCached("brick_hit") {
        generateChime(floatArrayOf(392.0f), noteMs = 55)
    }

    fun playBrickBreak(combo: Int = 1) {
        val pitchScale = 1f + (combo.coerceIn(1, 10) - 1) * 0.06f
        playCached("brick_break_${combo.coerceIn(1, 10)}") {
            generateChime(floatArrayOf(587.33f * pitchScale, 880.0f * pitchScale), noteMs = 45)
        }
    }

    fun playLaserShoot() = playCached("paddle_laser") {
        generateSlide(startFreq = 1150f, endFreq = 420f, durationMs = 80)
    }

    fun playPaddlePowerUp() = playCached("paddle_powerup") {
        generateChime(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f), noteMs = 55)
    }

    fun playPaddleLifeLost() = playCached("paddle_life_lost") {
        generateSlide(startFreq = 320f, endFreq = 95f, durationMs = 260)
    }

    fun playStageClear() = playCached("paddle_stage_clear") {
        generateChime(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f, 1318.5f), noteMs = 75)
    }

    fun release() {
        isReleased.set(true)
        scope.cancel()
        pcmCache.clear()
        lastPlayedAtMs.clear()
    }

    private fun playCached(key: String, generator: () -> ShortArray) {
        if (isReleased.get()) return
        val currentVol = sfxVolume.coerceIn(0f, 1f)
        if (currentVol <= 0.01f) return
        val nowMs = System.currentTimeMillis()
        val prevMs = lastPlayedAtMs[key] ?: 0L
        if (nowMs - prevMs < 28L) return
        lastPlayedAtMs[key] = nowMs

        if (!activeTracks.tryAcquire()) return

        scope.launch {
            try {
                if (isReleased.get()) return@launch
                val pcm = pcmCache.getOrPut(key) { generator() }
                if (pcm.isEmpty()) return@launch
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBuf <= 0) return@launch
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

                try {
                    if (track.state != AudioTrack.STATE_INITIALIZED) return@launch
                    val written = track.write(pcm, 0, pcm.size)
                    if (written <= 0) return@launch
                    track.setVolume(currentVol)
                    track.play()
                    val durationMs = (pcm.size * 1000L) / sampleRate + 60L
                    delay(durationMs)
                } finally {
                    try {
                        if (track.state == AudioTrack.STATE_INITIALIZED &&
                            track.playState == AudioTrack.PLAYSTATE_PLAYING
                        ) {
                            track.stop()
                        }
                    } catch (_: Throwable) {
                    }
                    try {
                        track.release()
                    } catch (_: Throwable) {
                    }
                }
            } catch (_: Throwable) {
            } finally {
                activeTracks.release()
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

    private fun generateRacketPop(isShuttle: Boolean, isSmash: Boolean): ShortArray {
        val durationSec = if (isSmash) 0.14f else 0.09f
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val baseFreq = if (isShuttle) {
            if (isSmash) 1180f else 940f
        } else {
            if (isSmash) 360f else 280f
        }
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * if (isSmash) 28f else 38f)
            val snap = sin(2.0 * PI * baseFreq * exp(-t * 14f) * t).toFloat()
            val transient = (Random.nextFloat() * 2f - 1f) * exp(-t * 75f) * 0.65f
            val gain = if (isSmash) 0.88f else 0.68f
            val mixed = ((snap * 0.65f + transient) * env * gain).coerceIn(-1f, 1f)
            out[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun generateSoccerKickThump(isPower: Boolean): ShortArray {
        val durationSec = if (isPower) 0.19f else 0.13f
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * if (isPower) 18f else 26f)
            val bassFreq = if (isPower) 165f * exp(-t * 10f) + 55f else 145f * exp(-t * 12f) + 50f
            val thump = sin(2.0 * PI * bassFreq * t).toFloat()
            val leatherSnap = (Random.nextFloat() * 2f - 1f) * exp(-t * 58f) * 0.55f
            val gain = if (isPower) 0.92f else 0.75f
            val mixed = ((thump * 0.80f + leatherSnap) * env * gain).coerceIn(-1f, 1f)
            out[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun generatePostClang(): ShortArray {
        val count = (sampleRate * 0.36f).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 9f) * 0.68f
            val metallic = sin(2.0 * PI * 640f * t).toFloat() * 0.55f +
                sin(2.0 * PI * 1490f * t).toFloat() * 0.35f +
                sin(2.0 * PI * 2410f * t).toFloat() * 0.20f
            out[i] = (metallic.coerceIn(-1f, 1f) * env * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun generateBalloonPop(noteIndex: Int): ShortArray {
        // Cheerful C-major pentatonic scale ascending with combo
        val scale = floatArrayOf(523.25f, 587.33f, 659.25f, 783.99f, 880.0f, 1046.5f, 1174.66f, 1318.51f)
        val noteFreq = scale[noteIndex.coerceIn(0, scale.lastIndex)]
        val count = (sampleRate * 0.13f).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val popSnap = (Random.nextFloat() * 2f - 1f) * exp(-t * 95f) * 0.68f
            val rubberBlip = sin(2.0 * PI * (240f + 560f * exp(-t * 32f)) * t).toFloat() * exp(-t * 48f) * 0.45f
            val musicalNote = (
                sin(2.0 * PI * noteFreq * t).toFloat() * 0.65f +
                    sin(2.0 * PI * noteFreq * 2.0 * t).toFloat() * 0.20f
                ) * exp(-t * 16f) * 0.42f
            val mixed = (popSnap + rubberBlip + musicalNote).coerceIn(-1f, 1f)
            out[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
