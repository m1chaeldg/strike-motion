package com.kodersoft.games.reflexlab

import kotlin.math.abs
import kotlin.math.hypot

object ReflexLabPhysics {
    const val DURATION_SEC = 60f

    fun difficultyStepForElapsed(elapsedSec: Float): Int = (elapsedSec / 10f).toInt().coerceIn(0, 5)

    fun laserSpeedForElapsed(elapsedSec: Float): Float {
        return 0.24f + difficultyStepForElapsed(elapsedSec) * 0.06f
    }

    fun boxSpawnIntervalForElapsed(elapsedSec: Float): Float {
        return (1.10f - difficultyStepForElapsed(elapsedSec) * 0.12f).coerceAtLeast(0.45f)
    }

    fun drillForElapsed(mode: ReflexGameMode, selected: ReflexDrill, elapsedSec: Float): ReflexDrill {
        if (mode == ReflexGameMode.DRILL_60S) return selected
        val idx = ((elapsedSec / 20f).toInt()).coerceIn(0, ReflexDrill.entries.lastIndex)
        return ReflexDrill.entries[idx]
    }

    fun isPointInBox(px: Float, py: Float, box: ReflexBoxTarget, aspectRatio: Float): Boolean {
        return hypot((px - box.x) * aspectRatio, py - box.y) <= box.radiusSh + 0.04f
    }

    fun isBodyHitByLaser(headY: Float?, hipY: Float?, laser: ReflexLaser): Boolean {
        val tol = laser.thicknessSh + 0.045f
        val headHit = headY != null && abs(headY - laser.y) <= tol
        val hipHit = hipY != null && abs(hipY - laser.y) <= tol
        return headHit || hipHit
    }

    fun isInConeZone(hipX: Float, targetLeft: Boolean): Boolean {
        return if (targetLeft) hipX <= 0.36f else hipX >= 0.64f
    }
}
