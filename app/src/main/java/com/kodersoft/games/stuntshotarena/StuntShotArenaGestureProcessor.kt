package com.kodersoft.games.stuntshotarena

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

data class StuntAimPoseOutput(
    val aimAngleDeg: Float,
    val aimPower: Float,
    val throwTriggered: Boolean
)

class StuntShotArenaGestureProcessor {
    private val wristXFilter = OneEuroFilter(minCutoff = 1.4f, beta = 0.05f)
    private val wristYFilter = OneEuroFilter(minCutoff = 1.4f, beta = 0.05f)

    private var prevX: Float? = null
    private var prevY: Float? = null
    private var prevTimeMs: Long = 0L
    private var lastThrowMs: Long = 0L

    fun reset() {
        wristXFilter.reset()
        wristYFilter.reset()
        prevX = null
        prevY = null
        prevTimeMs = 0L
        lastThrowMs = 0L
    }

    fun processPose(pose: PoseSnapshot?): StuntAimPoseOutput? {
        if (pose == null) return null
        val wrist = pose.rightWrist ?: pose.leftWrist ?: return null
        val shoulder = pose.rightShoulder ?: pose.leftShoulder ?: return null
        if (wrist.confidence < 0.4f) return null

        val nowMs = pose.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        val sx = wristXFilter.filter(wrist.x, nowMs)
        val sy = wristYFilter.filter(wrist.y, nowMs)

        val rawAngle = (atan2(sy - shoulder.y, absOrForward(sx - shoulder.x)) * (180f / PI.toFloat()))
            .coerceIn(-75f, -15f)
        val reach = hypot(sx - shoulder.x, sy - shoulder.y)
        val power = (reach / 0.35f).coerceIn(0.45f, 1.0f)

        var throwTriggered = false
        val px = prevX
        val py = prevY
        if (px != null && py != null && nowMs - lastThrowMs >= 500L) {
            val dt = ((nowMs - prevTimeMs).coerceAtLeast(8L)) / 1000f
            val speed = hypot(sx - px, sy - py) / dt
            if (speed > 1.25f && sx > px) {
                lastThrowMs = nowMs
                throwTriggered = true
            }
        }
        prevX = sx
        prevY = sy
        prevTimeMs = nowMs
        return StuntAimPoseOutput(aimAngleDeg = rawAngle, aimPower = power, throwTriggered = throwTriggered)
    }

    private fun absOrForward(dx: Float): Float = if (dx <= 0.05f) 0.18f else dx
}
