package com.kodersoft.games.skyalphabet

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter

data class SkyAlphabetCalibrationResult(val completed: Boolean, val progress: Float, val hint: String)

data class SkyAlphabetInput(val steerX: Float, val flapped: Boolean)

class SkyAlphabetGestureProcessor {
    companion object {
        const val CALIBRATION_CONFIDENCE = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
    }

    private val torsoXFilter = OneEuroFilter(1.5f, 0.12f)
    private val wristYFilter = OneEuroFilter(1.8f, 0.16f)
    private var prevWristY: Float? = null
    private var prevTsMs = 0L
    private var lastFlapMs = 0L
    private var calibAccumMs = 0L
    private var lastCalibMs = 0L

    fun resetAll() {
        torsoXFilter.reset(); wristYFilter.reset()
        prevWristY = null; prevTsMs = 0L; lastFlapMs = 0L
        calibAccumMs = 0L; lastCalibMs = 0L
    }

    fun updateCalibration(pose: PoseSnapshot?, nowMs: Long): SkyAlphabetCalibrationResult {
        val ok = pose != null &&
            (pose.leftWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.rightWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE
        if (!ok) {
            lastCalibMs = nowMs
            calibAccumMs = (calibAccumMs - 150L).coerceAtLeast(0L)
            val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
            return SkyAlphabetCalibrationResult(false, prog, "Hold both wrists visible to flap!")
        }
        val dt = if (lastCalibMs == 0L) 33L else (nowMs - lastCalibMs).coerceIn(0L, 200L)
        lastCalibMs = nowMs
        calibAccumMs = (calibAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return SkyAlphabetCalibrationResult(calibAccumMs >= CALIBRATION_DURATION_MS, prog, "Wings ready… ${(prog * 100).toInt()}%")
    }

    fun processInput(pose: PoseSnapshot?, nowMs: Long): SkyAlphabetInput? {
        if (pose == null) return null
        val lw = pose.leftWrist?.takeIf { it.confidence > 0.35f } ?: return null
        val rw = pose.rightWrist?.takeIf { it.confidence > 0.35f } ?: return null
        val ts = pose.timestampMs.takeIf { it > 0L } ?: nowMs

        val ls = pose.leftShoulder?.takeIf { it.confidence > 0.35f }
        val rs = pose.rightShoulder?.takeIf { it.confidence > 0.35f }
        val rawX = if (ls != null && rs != null) (ls.x + rs.x) * 0.5f else (lw.x + rw.x) * 0.5f
        val steerX = torsoXFilter.filter(rawX, ts).coerceIn(0.12f, 0.88f)

        val avgY = wristYFilter.filter((lw.y + rw.y) * 0.5f, ts)
        var flapped = false
        val py = prevWristY
        if (py != null && prevTsMs > 0L) {
            val dtSec = ((ts - prevTsMs).coerceAtLeast(1L)) / 1000f
            val vy = (avgY - py) / dtSec
            if (vy > 0.55f && nowMs - lastFlapMs >= 260L) {
                flapped = true
                lastFlapMs = nowMs
            }
        }
        prevWristY = avgY
        prevTsMs = ts
        return SkyAlphabetInput(steerX = steerX, flapped = flapped)
    }
}
