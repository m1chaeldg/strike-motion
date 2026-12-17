package com.kodersoft.games.clankbrawlers

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter
import kotlin.math.atan2

data class ClankCalibrationResult(val completed: Boolean, val progress: Float, val hint: String)

class ClankBrawlersGestureProcessor {
    companion object {
        const val CALIBRATION_CONFIDENCE = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
    }

    private class BotControllerFilters {
        val lAngle = OneEuroFilter(1.6f, 0.14f)
        val rAngle = OneEuroFilter(1.6f, 0.14f)
        val lean = OneEuroFilter(1.3f, 0.10f)
        fun reset() { lAngle.reset(); rAngle.reset(); lean.reset() }
    }

    private val p1 = BotControllerFilters()
    private val p2 = BotControllerFilters()
    private var calibAccumMs = 0L
    private var lastCalibMs = 0L

    fun resetAll() {
        p1.reset(); p2.reset()
        calibAccumMs = 0L; lastCalibMs = 0L
    }

    fun updateCalibration(p1Pose: PoseSnapshot?, nowMs: Long): ClankCalibrationResult {
        val ok = p1Pose != null &&
            (p1Pose.leftShoulder?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (p1Pose.rightShoulder?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (p1Pose.leftWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (p1Pose.rightWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE
        if (!ok) {
            lastCalibMs = nowMs
            calibAccumMs = (calibAccumMs - 150L).coerceAtLeast(0L)
            return ClankCalibrationResult(false, (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f), "Keep shoulders & both wrists in view")
        }
        val dt = if (lastCalibMs == 0L) 33L else (nowMs - lastCalibMs).coerceIn(0L, 200L)
        lastCalibMs = nowMs
        calibAccumMs = (calibAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return ClankCalibrationResult(calibAccumMs >= CALIBRATION_DURATION_MS, prog, "Bot servos synced… ${(prog * 100).toInt()}%")
    }

    data class BotControl(val leftAngleRad: Float, val rightAngleRad: Float, val leanVx: Float)

    fun extractControl(pose: PoseSnapshot?, slot: Int, nowMs: Long): BotControl? {
        if (pose == null) return null
        val ts = pose.timestampMs.takeIf { it > 0L } ?: nowMs
        val f = if (slot == 0) p1 else p2
        val ls = pose.leftShoulder?.takeIf { it.confidence > 0.35f }
        val rs = pose.rightShoulder?.takeIf { it.confidence > 0.35f }
        val lw = pose.leftWrist?.takeIf { it.confidence > 0.35f }
        val rw = pose.rightWrist?.takeIf { it.confidence > 0.35f }

        val lAng = if (ls != null && lw != null) {
            f.lAngle.filter(atan2((lw.y - ls.y).toDouble(), (lw.x - ls.x).toDouble()).toFloat(), ts)
        } else 0f
        val rAng = if (rs != null && rw != null) {
            f.rAngle.filter(atan2((rw.y - rs.y).toDouble(), (rw.x - rs.x).toDouble()).toFloat(), ts)
        } else 0f

        val nose = pose.nose?.takeIf { it.confidence > 0.35f }
        val leanVx = if (nose != null && ls != null && rs != null) {
            val shoulderMidX = (ls.x + rs.x) * 0.5f
            f.lean.filter(((nose.x - shoulderMidX) * 4.5f).coerceIn(-0.45f, 0.45f), ts)
        } else 0f

        return BotControl(lAng, rAng, leanVx)
    }
}
