package com.kodersoft.games.neongrind

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter

data class NeonGrindPoseAction(
    val steerX: Float,
    val jumped: Boolean,
    val airGrab: Boolean
)

class NeonGrindGestureProcessor {
    private val leanFilter = OneEuroFilter(minCutoff = 1.3f, beta = 0.04f)
    private val hipYFilter = OneEuroFilter(minCutoff = 1.4f, beta = 0.05f)

    private var prevHipY: Float? = null
    private var lastJumpMs: Long = 0L

    fun reset() {
        leanFilter.reset()
        hipYFilter.reset()
        prevHipY = null
        lastJumpMs = 0L
    }

    fun processPose(pose: PoseSnapshot?): NeonGrindPoseAction? {
        if (pose == null) return null
        val nowMs = pose.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        val lSh = pose.leftShoulder
        val rSh = pose.rightShoulder
        val rawX = when {
            lSh != null && rSh != null -> (lSh.x + rSh.x) * 0.5f
            else -> pose.leftHip?.x ?: 0.5f
        }
        val steerX = leanFilter.filter(rawX, nowMs).coerceIn(0.16f, 0.84f)
        val hipY = hipYFilter.filter(pose.leftHip?.y ?: pose.rightHip?.y ?: 0.55f, nowMs)
        var jumped = false
        val py = prevHipY
        if (py != null && py - hipY > 0.055f && nowMs - lastJumpMs >= 450L) {
            jumped = true
            lastJumpMs = nowMs
        }
        prevHipY = hipY
        val airGrab = lSh != null && rSh != null && kotlin.math.abs(lSh.y - rSh.y) > 0.08f
        return NeonGrindPoseAction(steerX = steerX, jumped = jumped, airGrab = airGrab)
    }
}
