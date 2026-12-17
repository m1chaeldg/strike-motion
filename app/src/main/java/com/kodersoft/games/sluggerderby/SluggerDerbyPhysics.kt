package com.kodersoft.games.sluggerderby

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

object SluggerDerbyPhysics {
    const val HOME_RUN_THRESHOLD_FT = 350

    fun advancePitch(pitch: IncomingPitch, dtSec: Float): IncomingPitch {
        val nextZ = pitch.z - pitch.type.speedZ * dtSec
        val progress = ((10f - nextZ.coerceAtLeast(0f)) / 10f).coerceIn(0f, 1f)
        val nextX = (0.50f + sin(progress * PI.toFloat()) * pitch.type.curveAmp).coerceIn(0.25f, 0.75f)
        val nextY = 0.42f + 0.16f * progress
        return pitch.copy(z = nextZ, x = nextX, y = nextY, elapsedSec = pitch.elapsedSec + dtSec)
    }

    data class SwingOutcome(
        val contacted: Boolean,
        val distanceFt: Int,
        val isHomeRun: Boolean,
        val exitVx: Float
    )

    fun evaluateSwing(pitchZ: Float, batSpeedShPerSec: Float, windX: Float): SwingOutcome {
        val timingError = abs(pitchZ - 1.2f)
        if (timingError > 1.8f) {
            return SwingOutcome(contacted = false, distanceFt = 0, isHomeRun = false, exitVx = 0f)
        }
        val timingQuality = (1f - timingError / 1.8f).coerceIn(0.2f, 1f)
        val powerScale = (batSpeedShPerSec / 2.2f).coerceIn(0.55f, 1.35f)
        val distanceFt = (240f + 195f * timingQuality * powerScale + windX * 25f).toInt().coerceIn(120, 520)
        val isHr = distanceFt >= HOME_RUN_THRESHOLD_FT
        val exitVx = ((pitchZ - 1.2f) * 0.25f).coerceIn(-0.4f, 0.4f)
        return SwingOutcome(contacted = true, distanceFt = distanceFt, isHomeRun = isHr, exitVx = exitVx)
    }
}
