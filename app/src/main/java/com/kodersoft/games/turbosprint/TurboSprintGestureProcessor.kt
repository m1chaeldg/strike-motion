package com.kodersoft.games.turbosprint

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter

data class TurboPoseAction(
    val lane: Int,
    val jump: Boolean,
    val triggerTurbo: Boolean
)

class TurboSprintGestureProcessor {
    private val torsoFilter = OneEuroFilter(minCutoff = 1.3f, beta = 0.04f)
    private val hipYFilter = OneEuroFilter(minCutoff = 1.4f, beta = 0.05f)

    private var prevHipY: Float? = null
    private var lastJumpMs: Long = 0L

    fun reset() {
        torsoFilter.reset()
        hipYFilter.reset()
        prevHipY = null
        lastJumpMs = 0L
    }

    fun processPose(pose: PoseSnapshot?): TurboPoseAction? {
        if (pose == null) return null
        val nowMs = pose.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        val lSh = pose.leftShoulder
        val rSh = pose.rightShoulder
        val rawX = when {
            lSh != null && rSh != null -> (lSh.x + rSh.x) * 0.5f
            else -> pose.leftHip?.x ?: 0.5f
        }
        val sx = torsoFilter.filter(rawX, nowMs).coerceIn(0f, 1f)
        val lane = when {
            sx < 0.36f -> 0
            sx > 0.64f -> 2
            else -> 1
        }
        val hipY = hipYFilter.filter(pose.leftHip?.y ?: pose.rightHip?.y ?: 0.55f, nowMs)
        var jump = false
        val py = prevHipY
        if (py != null && py - hipY > 0.055f && nowMs - lastJumpMs >= 420L) {
            jump = true
            lastJumpMs = nowMs
        }
        prevHipY = hipY

        val shoulderY = lSh?.y ?: rSh?.y ?: 0.35f
        val rw = pose.rightWrist
        val lw = pose.leftWrist
        val triggerTurbo = (rw != null && rw.y < shoulderY - 0.08f) || (lw != null && lw.y < shoulderY - 0.08f)
        return TurboPoseAction(lane = lane, jump = jump, triggerTurbo = triggerTurbo)
    }
}
