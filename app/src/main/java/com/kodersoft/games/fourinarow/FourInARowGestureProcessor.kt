package com.kodersoft.games.fourinarow

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter

data class FourInARowCalibrationResult(val completed: Boolean, val progress: Float, val hint: String)

data class FourInARowInput(val selectedCol: Int, val tossTriggered: Boolean)

class FourInARowGestureProcessor {
    companion object {
        const val CALIBRATION_CONFIDENCE = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
    }

    private val torsoXFilter = OneEuroFilter(1.5f, 0.12f)
    private val wristYFilter = OneEuroFilter(1.8f, 0.16f)
    private var prevWristY: Float? = null
    private var prevTsMs: Long = 0L
    private var lastTossMs: Long = 0L
    private var calibAccumMs = 0L
    private var lastCalibMs = 0L

    fun resetAll() {
        torsoXFilter.reset(); wristYFilter.reset()
        prevWristY = null; prevTsMs = 0L; lastTossMs = 0L
        calibAccumMs = 0L; lastCalibMs = 0L
    }

    fun updateCalibration(pose: PoseSnapshot?, nowMs: Long): FourInARowCalibrationResult {
        val ok = pose != null &&
            (pose.leftShoulder?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.rightShoulder?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            ((pose.rightWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE || (pose.leftWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE)
        if (!ok) {
            lastCalibMs = nowMs
            calibAccumMs = (calibAccumMs - 150L).coerceAtLeast(0L)
            val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
            return FourInARowCalibrationResult(false, prog, "Keep shoulders & throwing wrist visible")
        }
        val dt = if (lastCalibMs == 0L) 33L else (nowMs - lastCalibMs).coerceIn(0L, 200L)
        lastCalibMs = nowMs
        calibAccumMs = (calibAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return FourInARowCalibrationResult(calibAccumMs >= CALIBRATION_DURATION_MS, prog, "Grid locked… ${(prog * 100).toInt()}%")
    }

    fun processInput(pose: PoseSnapshot?, nowMs: Long): FourInARowInput? {
        if (pose == null) return null
        val ls = pose.leftShoulder?.takeIf { it.confidence > 0.35f }
        val rs = pose.rightShoulder?.takeIf { it.confidence > 0.35f }
        val torsoX = if (ls != null && rs != null) (ls.x + rs.x) * 0.5f else return null
        val ts = pose.timestampMs.takeIf { it > 0L } ?: nowMs
        val fx = torsoXFilter.filter(torsoX, ts)
        val col = FourInARowPhysics.torsoXToColumn(fx)

        val wrist = pose.rightWrist?.takeIf { it.confidence > 0.35f } ?: pose.leftWrist?.takeIf { it.confidence > 0.35f }
        var tossed = false
        if (wrist != null) {
            val fy = wristYFilter.filter(wrist.y, ts)
            val py = prevWristY
            if (py != null && prevTsMs > 0L) {
                val dtSec = ((ts - prevTsMs).coerceAtLeast(1L)) / 1000f
                val vy = (fy - py) / dtSec
                if (vy <= -1.35f && nowMs - lastTossMs >= 650L) {
                    tossed = true
                    lastTossMs = nowMs
                }
            }
            prevWristY = fy
            prevTsMs = ts
        }
        return FourInARowInput(selectedCol = col, tossTriggered = tossed)
    }
}
