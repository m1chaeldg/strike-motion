package com.kodersoft.games.quiverquest

import kotlin.math.hypot

object QuiverQuestPhysics {
    const val DURATION_SEC = 60f
    const val ARROW_START_Z = 10f

    fun tensionFromHandDistance(distSh: Float): Float {
        return ((distSh - 0.08f) / 0.28f).coerceIn(0f, 1f)
    }

    fun arrowSpeedZForTension(tension: Float): Float {
        return 10f + tension.coerceIn(0f, 1f) * 14f
    }

    fun targetRadiusForElapsed(elapsedSec: Float, isBalloon: Boolean): Float {
        val base = if (isBalloon) 0.068f else 0.078f
        val shrink = (elapsedSec / 60f).coerceIn(0f, 1f) * 0.022f
        return (base - shrink).coerceAtLeast(0.042f)
    }

    fun advanceArrow(arrow: FlyingArrow, dtSec: Float): FlyingArrow {
        val nextZ = arrow.z - arrow.speedZ * dtSec
        val nextX = (arrow.x + arrow.windDriftX * dtSec).coerceIn(0.02f, 0.98f)
        val nextY = (arrow.y + arrow.gravityDropY * dtSec).coerceIn(0.02f, 0.98f)
        return arrow.copy(x = nextX, y = nextY, z = nextZ)
    }

    fun evaluateHitScore(arrowX: Float, arrowY: Float, target: ArcheryTarget, aspectRatio: Float): Int {
        val dist = hypot((arrowX - target.x) * aspectRatio, arrowY - target.y)
        if (dist > target.radiusSh) return 0
        if (target.isBalloon) return 15
        val ratio = dist / target.radiusSh
        return when {
            ratio <= 0.30f -> 35 // Bullseye
            ratio <= 0.65f -> 20 // Inner ring
            else -> 10           // Outer ring
        }
    }
}
