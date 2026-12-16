package com.kodersoft.games.netguardian

import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * 3D-to-2D goal-keeping physics for Net Guardian.
 * Balls travel from Z=10 to Z=0; at Z<=0 we test intersection against player limb capsules
 * in aspect-corrected Screen-Height (SH) units.
 */
object NetGuardianPhysics {

    const val BALL_RADIUS_SH = 0.055f
    const val START_Z = 10f

    fun shotSpeedZForElapsed(elapsedSec: Float): Float {
        val ramp = (elapsedSec / 60f).coerceIn(0f, 1f)
        return 5.2f + 4.2f * ramp
    }

    fun spawnIntervalForElapsed(elapsedSec: Float): Float {
        val ramp = (elapsedSec / 60f).coerceIn(0f, 1f)
        return 1.85f - 0.85f * ramp
    }

    fun pickSpinType(elapsedSec: Float, random: Random): ShotSpinType {
        if (elapsedSec < 10f) return ShotSpinType.STRAIGHT
        val roll = random.nextFloat()
        return when {
            roll < 0.45f -> ShotSpinType.STRAIGHT
            roll < 0.78f -> ShotSpinType.CURVEBALL
            else -> ShotSpinType.KNUCKLEBALL
        }
    }

    fun advanceShot(shot: IncomingShot, dtSec: Float): IncomingShot {
        val nextElapsed = shot.elapsedSec + dtSec
        val nextZ = (shot.z - shot.speedZPerSec * dtSec)
        val progress = ((START_Z - nextZ.coerceAtLeast(0f)) / START_Z).coerceIn(0f, 1f)
        val baseX = shot.startX + (shot.targetX - shot.startX) * progress
        val baseY = shot.startY + (shot.targetY - shot.startY) * progress
        val lateralOffset = when (shot.spinType) {
            ShotSpinType.STRAIGHT -> 0f
            ShotSpinType.CURVEBALL -> sin(progress * Math.PI.toFloat()) * shot.curveAmplitude
            ShotSpinType.KNUCKLEBALL -> sin(progress * Math.PI.toFloat() * 3f) * shot.curveAmplitude * 0.7f
        }
        return shot.copy(
            z = nextZ,
            elapsedSec = nextElapsed,
            currentX = (baseX + lateralOffset).coerceIn(0.08f, 0.92f),
            currentY = baseY.coerceIn(0.14f, 0.88f)
        )
    }

    fun distancePointToSegmentSh(
        px: Float,
        py: Float,
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        aspectRatio: Float
    ): Float {
        val ax = x0 * aspectRatio
        val ay = y0
        val bx = x1 * aspectRatio
        val by = y1
        val cx = px * aspectRatio
        val cy = py

        val abx = bx - ax
        val aby = by - ay
        val lenSq = abx * abx + aby * aby
        if (lenSq <= 1e-6f) return hypot(cx - ax, cy - ay)

        val t = (((cx - ax) * abx + (cy - ay) * aby) / lenSq).coerceIn(0f, 1f)
        val projX = ax + t * abx
        val projY = ay + t * aby
        return hypot(cx - projX, cy - projY)
    }

    data class SaveEvaluation(
        val saved: Boolean,
        val isHandSave: Boolean,
        val isTwoHandCatch: Boolean
    )

    fun evaluateSave(
        ballX: Float,
        ballY: Float,
        capsules: List<LimbCapsule>,
        aspectRatio: Float = 16f / 9f
    ): SaveEvaluation {
        var handHits = 0
        var anyHit = false
        for (cap in capsules) {
            val dist = distancePointToSegmentSh(ballX, ballY, cap.x0, cap.y0, cap.x1, cap.y1, aspectRatio)
            if (dist <= BALL_RADIUS_SH + cap.radiusSh) {
                anyHit = true
                if (cap.isHand) handHits++
            }
        }
        return SaveEvaluation(
            saved = anyHit,
            isHandSave = handHits >= 1,
            isTwoHandCatch = handHits >= 2
        )
    }
}
