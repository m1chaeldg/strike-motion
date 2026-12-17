package com.kodersoft.games.bowling

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.kodersoft.core.audio.ArcadeSoundEngine
import com.kodersoft.core.audio.ArcadeVoiceAnnouncer
import com.kodersoft.core.model.CelebrationCallout
import com.kodersoft.core.model.ConfettiParticle
import com.kodersoft.core.model.PinState
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import kotlin.random.Random

/**
 * Handles celebration callout construction, confetti particle physics, and device haptic feedback.
 */
object BowlingCelebrationHelper {

    private val confettiColors = listOf(
        ArcadeCoral,
        ArcadeAqua,
        ArcadeGold,
        ArcadeMint,
        ArcadeBerry
    )

    fun buildCallout(
        playerName: String,
        knockedThisRoll: Int,
        standingBeforeRoll: Int,
        pinsNow: List<PinState>,
        isStrike: Boolean,
        isSpare: Boolean,
        wasGutter: Boolean,
        streak: Int,
        soundEnabled: Boolean,
        canSpeak: Boolean,
        hapticsEnabled: Boolean,
        soundEngine: ArcadeSoundEngine,
        voiceAnnouncer: ArcadeVoiceAnnouncer,
        onHaptic: (Long) -> Unit
    ): CelebrationCallout {
        return when {
            isStrike -> {
                if (soundEnabled) soundEngine.playStrikeFanfare()
                if (canSpeak) voiceAnnouncer.announceStrike(streak, playerName)
                if (hapticsEnabled) onHaptic(85L)
                val streakLabel = when {
                    streak >= 4 -> "${streak}x STRIKE STREAK!"
                    streak == 3 -> "TURKEY!!"
                    streak == 2 -> "DOUBLE STRIKE!"
                    else -> "STRIKE!"
                }
                CelebrationCallout(
                    title = streakLabel,
                    subtitle = "$playerName crushed all 10 pins!",
                    accentColor = ArcadeCoral,
                    showConfetti = true
                )
            }
            isSpare -> {
                if (soundEnabled) soundEngine.playSpareChime()
                if (canSpeak) voiceAnnouncer.announceSpare(playerName)
                if (hapticsEnabled) onHaptic(60L)
                CelebrationCallout(
                    title = "SPARE!",
                    subtitle = "Clean pickup by $playerName!",
                    accentColor = ArcadeAqua,
                    showConfetti = true
                )
            }
            knockedThisRoll == 0 -> {
                if (wasGutter && canSpeak) voiceAnnouncer.announceGutter()
                CelebrationCallout(
                    title = if (wasGutter) "GUTTER BALL" else "MISS!",
                    subtitle = "Shake it off and dial in your aim!",
                    accentColor = ArcadeBerry,
                    showConfetti = false
                )
            }
            else -> {
                val isSplit = standingBeforeRoll == 10 && ArcadeVoiceAnnouncer.isSplitLeave(pinsNow)
                if (isSplit) {
                    if (canSpeak) {
                        voiceAnnouncer.announceSplit(pinsNow.filter { it.isStanding }.map { it.number })
                    }
                    CelebrationCallout(
                        title = "SPLIT!",
                        subtitle = "$knockedThisRoll down • Tricky spare ahead!",
                        accentColor = ArcadeCoral,
                        showConfetti = false
                    )
                } else {
                    val remaining = (standingBeforeRoll - knockedThisRoll).coerceAtLeast(0)
                    val pinWord = if (knockedThisRoll == 1) "PIN" else "PINS"
                    CelebrationCallout(
                        title = "$knockedThisRoll $pinWord!",
                        subtitle = "$remaining left standing",
                        accentColor = ArcadeGold,
                        showConfetti = false
                    )
                }
            }
        }
    }

    fun spawnConfettiBurst(count: Int): List<ConfettiParticle> {
        return List(count) { idx ->
            ConfettiParticle(
                x = 0.5f + (Random.nextFloat() - 0.5f) * 0.25f,
                y = 0.28f + (Random.nextFloat() - 0.5f) * 0.12f,
                vx = (Random.nextFloat() - 0.5f) * 1.15f,
                vy = -0.35f - Random.nextFloat() * 0.55f,
                size = 6f + Random.nextFloat() * 8f,
                color = confettiColors[idx % confettiColors.size],
                rotation = Random.nextFloat() * 360f
            )
        }
    }

    fun stepConfetti(particles: List<ConfettiParticle>, dt: Float): List<ConfettiParticle> {
        return particles.mapNotNull { particle ->
            val ny = particle.y + particle.vy * dt
            if (ny > 1.15f) {
                null
            } else {
                particle.copy(
                    x = particle.x + particle.vx * dt,
                    y = ny,
                    vy = particle.vy + 1.15f * dt,
                    rotation = (particle.rotation + 180f * dt) % 360f
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    fun triggerHaptic(context: Context, durationMs: Long) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                vibrator?.vibrate(durationMs)
            }
        } catch (_: Throwable) {
        }
    }
}
