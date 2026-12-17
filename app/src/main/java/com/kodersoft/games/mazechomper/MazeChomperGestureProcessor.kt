package com.kodersoft.games.mazechomper

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter

data class MazeCalibrationResult(val completed: Boolean, val progress: Float, val hint: String)

class MazeChomperGestureProcessor {
    companion object {
        const val CALIBRATION_CONFIDENCE = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
    }

    private val rsX = OneEuroFilter(1.5f, 0.12f)
    private val rsY = OneEuroFilter(1.5f, 0.12f)
    private val rwX = OneEuroFilter(1.5f, 0.12f)
    private val rwY = OneEuroFilter(1.5f, 0.12f)
    private val hipY = OneEuroFilter(1.5f, 0.12f)
    private var prevHipY: Float? = null
    private var calibAccumMs = 0L
    private var lastCalibMs = 0L

    fun resetAll() {
        rsX.reset(); rsY.reset(); rwX.reset(); rwY.reset(); hipY.reset()
        prevHipY = null; calibAccumMs = 0L; lastCalibMs = 0L
    }

    fun updateCalibration(pose: PoseSnapshot?, nowMs: Long): MazeCalibrationResult {
        val ok = pose != null &&
            (pose.rightShoulder?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.rightWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE
        if (!ok) {
            lastCalibMs = nowMs
            calibAccumMs = (calibAccumMs - 150L).coerceAtLeast(0L)
            return MazeCalibrationResult(false, (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f), "Keep right shoulder & wrist in view")
        }
        val dt = if (lastCalibMs == 0L) 33L else (nowMs - lastCalibMs).coerceIn(0L, 200L)
        lastCalibMs = nowMs
        calibAccumMs = (calibAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return MazeCalibrationResult(calibAccumMs >= CALIBRATION_DURATION_MS, prog, "Joystick locked… ${(prog * 100).toInt()}%")
    }

    data class MazeInput(val direction: MazeDirection?, val jumped: Boolean)

    fun processInput(pose: PoseSnapshot?, nowMs: Long): MazeInput {
        if (pose == null) return MazeInput(null, false)
        val ts = pose.timestampMs.takeIf { it > 0L } ?: nowMs
        val rs = pose.rightShoulder?.takeIf { it.confidence > 0.35f }
        val rw = pose.rightWrist?.takeIf { it.confidence > 0.35f }
        val dir = if (rs != null && rw != null) {
            val sx = rsX.filter(rs.x, ts)
            val sy = rsY.filter(rs.y, ts)
            val wx = rwX.filter(rw.x, ts)
            val wy = rwY.filter(rw.y, ts)
            MazeChomperPhysics.quantizeArmDirection(wx - sx, wy - sy)
        } else null

        val lh = pose.leftHip?.takeIf { it.confidence > 0.3f }
        val rh = pose.rightHip?.takeIf { it.confidence > 0.3f }
        var jumped = false
        if (lh != null && rh != null) {
            val hy = hipY.filter((lh.y + rh.y) * 0.5f, ts)
            prevHipY?.let { prev ->
                if (prev - hy > 0.045f) jumped = true
            }
            prevHipY = hy
        }
        return MazeInput(dir, jumped)
    }
}
