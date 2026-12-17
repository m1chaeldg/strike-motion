package com.kodersoft.core.motion

import kotlin.math.PI
import kotlin.math.abs

/**
 * Adaptive One-Euro low-pass filter (Casiez et al.) for real-time pose landmark smoothing.
 * Smooths low-speed jitter strongly while keeping high-speed bowling swings responsive.
 */
class OneEuroFilter(
    private val minCutoff: Float = 1.2f,
    private val beta: Float = 0.08f,
    private val dCutoff: Float = 1.0f
) {
    private var prevTimestampMs: Long? = null
    private var prevFilteredX: Float = 0f
    private var prevFilteredDx: Float = 0f

    fun reset() {
        prevTimestampMs = null
        prevFilteredX = 0f
        prevFilteredDx = 0f
    }

    fun filter(value: Float, timestampMs: Long): Float {
        if (!value.isFinite()) {
            return if (prevFilteredX.isFinite()) prevFilteredX else 0f
        }
        val lastTime = prevTimestampMs
        if (lastTime == null || !prevFilteredX.isFinite() || !prevFilteredDx.isFinite()) {
            prevTimestampMs = timestampMs
            prevFilteredX = value
            prevFilteredDx = 0f
            return value
        }

        val dtSec = ((timestampMs - lastTime).coerceAtLeast(1L)) / 1000f
        // If frames paused for more than 0.6s, re-seed cleanly to prevent spikes.
        if (dtSec > 0.6f) {
            prevTimestampMs = timestampMs
            prevFilteredX = value
            prevFilteredDx = 0f
            return value
        }

        val rawDx = (value - prevFilteredX) / dtSec
        val alphaD = smoothingAlpha(dtSec, dCutoff)
        val filteredDx = lowPass(rawDx, prevFilteredDx, alphaD)

        val adaptiveCutoff = minCutoff + beta * abs(filteredDx)
        val alphaX = smoothingAlpha(dtSec, adaptiveCutoff)
        val filteredX = lowPass(value, prevFilteredX, alphaX)

        if (!filteredX.isFinite() || !filteredDx.isFinite()) {
            prevTimestampMs = timestampMs
            prevFilteredX = value
            prevFilteredDx = 0f
            return value
        }

        prevTimestampMs = timestampMs
        prevFilteredX = filteredX
        prevFilteredDx = filteredDx
        return filteredX
    }

    private fun smoothingAlpha(dtSec: Float, cutoffHz: Float): Float {
        val tau = (1.0 / (2.0 * PI * cutoffHz.coerceAtLeast(0.05f))).toFloat()
        return (1f / (1f + tau / dtSec)).coerceIn(0.01f, 1f)
    }

    private fun lowPass(current: Float, previous: Float, alpha: Float): Float {
        return alpha * current + (1f - alpha) * previous
    }
}

/**
 * Applies a centered dead zone and smoothly rescales the remaining range back to [-1, 1]
 * so small pose jitter does not cause unintended aim drift or hook spin.
 */
fun applyDeadZone(value: Float, deadZone: Float = 0.15f): Float {
    if (!value.isFinite()) return 0f
    val clampedDz = deadZone.coerceIn(0f, 0.45f)
    val absVal = abs(value)
    if (absVal <= clampedDz) return 0f
    val sign = if (value >= 0f) 1f else -1f
    val rescaled = ((absVal - clampedDz) / (1f - clampedDz)).coerceIn(0f, 1f)
    return sign * rescaled
}
