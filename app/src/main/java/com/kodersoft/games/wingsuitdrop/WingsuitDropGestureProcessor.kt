package com.kodersoft.games.wingsuitdrop

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter
import kotlin.math.abs

data class WingsuitPoseAction(
    val steerX: Float,
    val isTucked: Boolean
)

class WingsuitDropGestureProcessor {
    private val steerFilter = OneEuroFilter(minCutoff = 1.2f, beta = 0.04f)
    private val spanFilter = OneEuroFilter(minCutoff = 1.2f, beta = 0.04f)

    fun reset() {
        steerFilter.reset()
        spanFilter.reset()
    }

    fun processPose(pose: PoseSnapshot?): WingsuitPoseAction? {
        if (pose == null) return null
        val nowMs = pose.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        val lSh = pose.leftShoulder
        val rSh = pose.rightShoulder
        val rawX = when {
            lSh != null && rSh != null -> ((lSh.x + rSh.x) * 0.5f) + (rSh.y - lSh.y) * 1.4f
            else -> pose.leftHip?.x ?: 0.5f
        }
        val steerX = steerFilter.filter(rawX, nowMs).coerceIn(0.15f, 0.85f)
        val lw = pose.leftWrist
        val rw = pose.rightWrist
        val span = if (lw != null && rw != null) spanFilter.filter(abs(rw.x - lw.x), nowMs) else 0.35f
        return WingsuitPoseAction(steerX = steerX, isTucked = span < 0.24f)
    }
}
