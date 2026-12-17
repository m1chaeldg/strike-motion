package com.kodersoft.games.rooftoprunner

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter

data class RooftopPoseAction(
    val lane: Int,
    val jump: Boolean,
    val duck: Boolean,
    val grapple: Boolean
)

class RooftopRunnerGestureProcessor {
    private val hipXFilter = OneEuroFilter(minCutoff = 1.3f, beta = 0.04f)
    private val hipYFilter = OneEuroFilter(minCutoff = 1.4f, beta = 0.05f)
    private val wristYFilter = OneEuroFilter(minCutoff = 1.5f, beta = 0.06f)

    private var prevHipY: Float? = null
    private var prevWristY: Float? = null
    private var prevTimeMs: Long = 0L
    private var lastActionMs: Long = 0L

    fun reset() {
        hipXFilter.reset()
        hipYFilter.reset()
        wristYFilter.reset()
        prevHipY = null
        prevWristY = null
        prevTimeMs = 0L
        lastActionMs = 0L
    }

    fun processPose(pose: PoseSnapshot?): RooftopPoseAction? {
        if (pose == null) return null
        val nowMs = pose.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        val lHip = pose.leftHip
        val rHip = pose.rightHip
        val rawX = when {
            lHip != null && rHip != null -> (lHip.x + rHip.x) * 0.5f
            lHip != null -> lHip.x
            rHip != null -> rHip.x
            else -> 0.5f
        }
        val sx = hipXFilter.filter(rawX, nowMs).coerceIn(0f, 1f)
        val lane = when {
            sx < 0.36f -> 0
            sx > 0.64f -> 2
            else -> 1
        }
        val hipY = hipYFilter.filter(lHip?.y ?: rHip?.y ?: 0.55f, nowMs)
        val wy = (pose.rightWrist ?: pose.leftWrist)?.let { wristYFilter.filter(it.y, nowMs) } ?: 0.5f

        var jump = false
        var duck = false
        var grapple = false
        val py = prevHipY
        val pwy = prevWristY
        if (py != null && pwy != null && nowMs - lastActionMs >= 380L) {
            val dt = ((nowMs - prevTimeMs).coerceAtLeast(8L)) / 1000f
            val wristVy = (wy - pwy) / dt
            if (wristVy < -0.95f) {
                grapple = true
                lastActionMs = nowMs
            } else if (py - hipY > 0.055f) {
                jump = true
                lastActionMs = nowMs
            } else if (hipY - py > 0.055f || hipY > 0.68f) {
                duck = true
                lastActionMs = nowMs
            }
        }
        prevHipY = hipY
        prevWristY = wy
        prevTimeMs = nowMs
        return RooftopPoseAction(lane = lane, jump = jump, duck = duck, grapple = grapple)
    }
}
