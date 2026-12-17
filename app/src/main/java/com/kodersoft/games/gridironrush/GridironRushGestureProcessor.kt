package com.kodersoft.games.gridironrush

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter
import kotlin.math.abs

data class GridironPoseAction(
    val jukeX: Float,
    val sprintBoost: Float,
    val throwTriggered: Boolean,
    val throwAimX: Float,
    val hurdleTriggered: Boolean
)

class GridironRushGestureProcessor {
    private val leanFilter = OneEuroFilter(minCutoff = 1.3f, beta = 0.04f)
    private val kneeFilter = OneEuroFilter(minCutoff = 1.5f, beta = 0.05f)
    private val wristFilter = OneEuroFilter(minCutoff = 1.5f, beta = 0.06f)

    private var prevKneeDiff: Float = 0f
    private var prevWristY: Float? = null
    private var prevTimeMs: Long = 0L
    private var lastActionMs: Long = 0L

    fun reset() {
        leanFilter.reset()
        kneeFilter.reset()
        wristFilter.reset()
        prevKneeDiff = 0f
        prevWristY = null
        prevTimeMs = 0L
        lastActionMs = 0L
    }

    fun processPose(pose: PoseSnapshot?): GridironPoseAction? {
        if (pose == null) return null
        val nowMs = pose.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()

        val lHip = pose.leftHip
        val rHip = pose.rightHip
        val hipX = when {
            lHip != null && rHip != null -> (lHip.x + rHip.x) * 0.5f
            lHip != null -> lHip.x
            rHip != null -> rHip.x
            else -> 0.5f
        }
        val jukeX = leanFilter.filter(hipX, nowMs).coerceIn(0.14f, 0.86f)

        val lKneeY = pose.leftKnee?.y ?: 0.72f
        val rKneeY = pose.rightKnee?.y ?: 0.72f
        val kneeDiff = kneeFilter.filter(abs(lKneeY - rKneeY), nowMs)
        val sprintBoost = ((kneeDiff + abs(kneeDiff - prevKneeDiff) * 3f) * 3.5f).coerceIn(0.25f, 1.0f)
        prevKneeDiff = kneeDiff

        val wrist = pose.rightWrist ?: pose.leftWrist
        val wy = wrist?.let { wristFilter.filter(it.y, nowMs) } ?: 0.5f
        val wx = wrist?.x ?: 0.5f

        var throwTriggered = false
        var hurdleTriggered = false
        val py = prevWristY
        if (py != null && nowMs - lastActionMs >= 380L) {
            val dt = ((nowMs - prevTimeMs).coerceAtLeast(8L)) / 1000f
            val vy = (wy - py) / dt
            if (vy < -0.95f) {
                throwTriggered = true
                lastActionMs = nowMs
            } else if ((pose.leftHip?.y ?: 0.55f) < 0.42f) {
                hurdleTriggered = true
                lastActionMs = nowMs
            }
        }
        prevWristY = wy
        prevTimeMs = nowMs
        return GridironPoseAction(
            jukeX = jukeX,
            sprintBoost = sprintBoost,
            throwTriggered = throwTriggered,
            throwAimX = wx.coerceIn(0.18f, 0.82f),
            hurdleTriggered = hurdleTriggered
        )
    }
}
