package com.kodersoft.games.chompfrenzy

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter
import kotlin.math.abs

data class ChompFrenzyCalibrationResult(val completed: Boolean, val progress: Float, val hint: String)

class ChompFrenzyGestureProcessor {
    companion object {
        const val CALIBRATION_CONFIDENCE = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
    }

    private val wristSepFilter = OneEuroFilter(2.0f, 0.18f)
    private var wasOpen = false
    private var lastChompMs = 0L
    private var calibAccumMs = 0L
    private var lastCalibMs = 0L

    fun resetAll() {
        wristSepFilter.reset()
        wasOpen = false
        lastChompMs = 0L
        calibAccumMs = 0L
        lastCalibMs = 0L
    }

    fun updateCalibration(pose: PoseSnapshot?, nowMs: Long): ChompFrenzyCalibrationResult {
        val ok = pose != null &&
            (pose.leftWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.rightWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE
        if (!ok) {
            lastCalibMs = nowMs
            calibAccumMs = (calibAccumMs - 150L).coerceAtLeast(0L)
            val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
            return ChompFrenzyCalibrationResult(false, prog, "Hold both wrists visible to chomp!")
        }
        val dt = if (lastCalibMs == 0L) 33L else (nowMs - lastCalibMs).coerceIn(0L, 200L)
        lastCalibMs = nowMs
        calibAccumMs = (calibAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return ChompFrenzyCalibrationResult(calibAccumMs >= CALIBRATION_DURATION_MS, prog, "Hippo ready… ${(prog * 100).toInt()}%")
    }

    fun detectChompCycle(pose: PoseSnapshot?, nowMs: Long): Boolean {
        if (pose == null) return false
        val lw = pose.leftWrist?.takeIf { it.confidence > 0.35f } ?: return false
        val rw = pose.rightWrist?.takeIf { it.confidence > 0.35f } ?: return false
        val ts = pose.timestampMs.takeIf { it > 0L } ?: nowMs
        val rawSep = abs(lw.y - rw.y) + abs(lw.x - rw.x) * 0.5f
        val sep = wristSepFilter.filter(rawSep, ts)

        if (sep > 0.24f) {
            wasOpen = true
        } else if (wasOpen && sep < 0.14f && nowMs - lastChompMs >= 200L) {
            wasOpen = false
            lastChompMs = nowMs
            return true
        }
        return false
    }
}
