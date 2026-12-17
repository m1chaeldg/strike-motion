package com.kodersoft.games.slapshotblitz

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter
import kotlin.math.abs
import kotlin.math.hypot

data class SlapshotShotAction(
    val aimX: Float,
    val aimY: Float,
    val power: Float
)

class SlapshotBlitzGestureProcessor {
    private val wristXFilter = OneEuroFilter(minCutoff = 1.4f, beta = 0.06f)
    private val wristYFilter = OneEuroFilter(minCutoff = 1.4f, beta = 0.06f)
    private val shoulderTwistFilter = OneEuroFilter(minCutoff = 1.2f, beta = 0.03f)

    private var prevWristX: Float? = null
    private var prevWristY: Float? = null
    private var prevTimeMs: Long = 0L
    private var lastShotMs: Long = 0L

    fun reset() {
        wristXFilter.reset()
        wristYFilter.reset()
        shoulderTwistFilter.reset()
        prevWristX = null
        prevWristY = null
        prevTimeMs = 0L
        lastShotMs = 0L
    }

    fun processPose(pose: PoseSnapshot?): SlapshotShotAction? {
        if (pose == null) return null
        val rightWrist = pose.rightWrist
        val leftWrist = pose.leftWrist
        val activeWrist = when {
            rightWrist != null && leftWrist != null ->
                if (rightWrist.confidence >= leftWrist.confidence) rightWrist else leftWrist
            rightWrist != null -> rightWrist
            else -> leftWrist
        } ?: return null

        if (activeWrist.confidence < 0.4f) return null

        val nowMs = pose.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        val sx = wristXFilter.filter(activeWrist.x, nowMs)
        val sy = wristYFilter.filter(activeWrist.y, nowMs)

        val lSh = pose.leftShoulder
        val rSh = pose.rightShoulder
        val twistBias = if (lSh != null && rSh != null) {
            shoulderTwistFilter.filter((rSh.y - lSh.y) * 1.4f, nowMs)
        } else {
            0f
        }

        val action = evaluateSwing(sx, sy, twistBias, nowMs)
        prevWristX = sx
        prevWristY = sy
        prevTimeMs = nowMs
        return action
    }

    private fun evaluateSwing(
        sx: Float,
        sy: Float,
        twistBias: Float,
        nowMs: Long
    ): SlapshotShotAction? {
        val px = prevWristX ?: return null
        val py = prevWristY ?: return null
        val dtSec = ((nowMs - prevTimeMs).coerceAtLeast(8L)) / 1000f
        if (nowMs - lastShotMs < 360L) return null

        val vx = (sx - px) / dtSec
        val vy = (sy - py) / dtSec
        val speed = hypot(vx, vy)
        val upwardSweep = vy < -0.55f
        val crossSweep = abs(vx) > 0.75f && py > 0.45f

        if ((upwardSweep || crossSweep) && speed > 0.95f) {
            lastShotMs = nowMs
            val aimX = (sx + vx * 0.14f + twistBias * 0.25f).coerceIn(0.18f, 0.82f)
            val aimY = (0.32f - (-vy).coerceIn(0f, 2.2f) * 0.07f)
                .coerceIn(SlapshotBlitzPhysics.NET_TOP, SlapshotBlitzPhysics.NET_BOTTOM)
            val power = ((speed - 0.9f) / 2.2f).coerceIn(0.25f, 1.0f)
            return SlapshotShotAction(aimX = aimX, aimY = aimY, power = power)
        }
        return null
    }
}
