package com.kodersoft.games.skyglider

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter
import kotlin.math.atan2

data class SkyGliderCalibrationResult(val completed: Boolean, val progress: Float, val hint: String)

data class WingControlInput(
    val bankRad: Float,
    val pitchInput: Float
)

class SkyGliderGestureProcessor {
    companion object {
        const val CALIBRATION_CONFIDENCE = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
    }

    private val lwX = OneEuroFilter(1.6f, 0.14f)
    private val lwY = OneEuroFilter(1.6f, 0.14f)
    private val rwX = OneEuroFilter(1.6f, 0.14f)
    private val rwY = OneEuroFilter(1.6f, 0.14f)
    private val lsY = OneEuroFilter(1.4f, 0.12f)
    private val rsY = OneEuroFilter(1.4f, 0.12f)

    private var calibAccumMs = 0L
    private var lastCalibMs = 0L

    fun resetAll() {
        lwX.reset(); lwY.reset()
        rwX.reset(); rwY.reset()
        lsY.reset(); rsY.reset()
        calibAccumMs = 0L
        lastCalibMs = 0L
    }

    fun updateCalibration(pose: PoseSnapshot?, nowMs: Long): SkyGliderCalibrationResult {
        val ok = pose != null &&
            (pose.leftWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.rightWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.leftShoulder?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.rightShoulder?.confidence ?: 0f) > CALIBRATION_CONFIDENCE
        if (!ok) {
            lastCalibMs = nowMs
            calibAccumMs = (calibAccumMs - 150L).coerceAtLeast(0L)
            val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
            return SkyGliderCalibrationResult(false, prog, "Keep both shoulders & wrists in frame")
        }
        val dt = if (lastCalibMs == 0L) 33L else (nowMs - lastCalibMs).coerceIn(0L, 200L)
        lastCalibMs = nowMs
        calibAccumMs = (calibAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return SkyGliderCalibrationResult(
            completed = calibAccumMs >= CALIBRATION_DURATION_MS,
            progress = prog,
            hint = "Wings locked… ${(prog * 100).toInt()}%"
        )
    }

    fun extractWingControl(pose: PoseSnapshot?, nowMs: Long): WingControlInput? {
        if (pose == null) return null
        val lw = pose.leftWrist?.takeIf { it.confidence > 0.35f } ?: return null
        val rw = pose.rightWrist?.takeIf { it.confidence > 0.35f } ?: return null
        val ls = pose.leftShoulder?.takeIf { it.confidence > 0.35f }
        val rs = pose.rightShoulder?.takeIf { it.confidence > 0.35f }
        val ts = pose.timestampMs.takeIf { it > 0L } ?: nowMs

        val flwx = lwX.filter(lw.x, ts)
        val flwy = lwY.filter(lw.y, ts)
        val frwx = rwX.filter(rw.x, ts)
        val frwy = rwY.filter(rw.y, ts)

        val dx = (frwx - flwx).let { if (kotlin.math.abs(it) < 0.05f) 0.05f else it }
        val bankRad = atan2(frwy - flwy, dx).coerceIn(-0.9f, 0.9f)

        val avgWristY = (flwy + frwy) * 0.5f
        val avgShoulderY = if (ls != null && rs != null) {
            (lsY.filter(ls.y, ts) + rsY.filter(rs.y, ts)) * 0.5f
        } else {
            0.45f
        }
        val pitchInput = ((avgShoulderY - avgWristY) * 3.2f).coerceIn(-1f, 1f)
        return WingControlInput(bankRad = bankRad, pitchInput = pitchInput)
    }
}
