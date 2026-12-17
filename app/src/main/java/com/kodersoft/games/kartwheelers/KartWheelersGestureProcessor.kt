package com.kodersoft.games.kartwheelers

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter
import kotlin.math.PI
import kotlin.math.atan2

data class KartPoseAction(
    val steerX: Float,
    val drifting: Boolean,
    val useItem: Boolean
)

class KartWheelersGestureProcessor {
    private val wheelFilter = OneEuroFilter(minCutoff = 1.3f, beta = 0.04f)
    private var lastItemMs: Long = 0L

    fun reset() {
        wheelFilter.reset()
        lastItemMs = 0L
    }

    fun processPose(pose: PoseSnapshot?): KartPoseAction? {
        if (pose == null) return null
        val lw = pose.leftWrist ?: return null
        val rw = pose.rightWrist ?: return null
        val nowMs = pose.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()

        val angleDeg = (atan2(rw.y - lw.y, (rw.x - lw.x).coerceAtLeast(0.05f)) * (180f / PI.toFloat()))
            .coerceIn(-45f, 45f)
        val rawSteer = (0.5f + angleDeg / 90f).coerceIn(0.16f, 0.84f)
        val steerX = wheelFilter.filter(rawSteer, nowMs).coerceIn(0.16f, 0.84f)

        val lSh = pose.leftShoulder
        val rSh = pose.rightShoulder
        val drifting = lSh != null && rSh != null && kotlin.math.abs(lSh.y - rSh.y) > 0.07f

        val shoulderY = lSh?.y ?: 0.35f
        val raised = rw.y < shoulderY - 0.08f || lw.y < shoulderY - 0.08f
        val useItem = if (raised && nowMs - lastItemMs >= 600L) {
            lastItemMs = nowMs
            true
        } else {
            false
        }
        return KartPoseAction(steerX = steerX, drifting = drifting, useItem = useItem)
    }
}
