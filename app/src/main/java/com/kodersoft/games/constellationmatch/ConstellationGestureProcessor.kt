package com.kodersoft.games.constellationmatch

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter

data class ConstellationCalibrationResult(val completed: Boolean, val progress: Float, val hint: String)

data class ConstellationAnchors(
    val leftWrist: Pair<Float, Float>,
    val rightWrist: Pair<Float, Float>,
    val head: Pair<Float, Float>?
)

class ConstellationGestureProcessor {
    companion object {
        const val CALIBRATION_CONFIDENCE = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
    }

    private val lwX = OneEuroFilter(1.8f, 0.16f)
    private val lwY = OneEuroFilter(1.8f, 0.16f)
    private val rwX = OneEuroFilter(1.8f, 0.16f)
    private val rwY = OneEuroFilter(1.8f, 0.16f)
    private var calibAccumMs = 0L
    private var lastCalibMs = 0L

    fun resetAll() {
        lwX.reset(); lwY.reset(); rwX.reset(); rwY.reset()
        calibAccumMs = 0L; lastCalibMs = 0L
    }

    fun updateCalibration(pose: PoseSnapshot?, nowMs: Long): ConstellationCalibrationResult {
        val ok = pose != null &&
            (pose.leftWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.rightWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE
        if (!ok) {
            lastCalibMs = nowMs
            calibAccumMs = (calibAccumMs - 150L).coerceAtLeast(0L)
            val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
            return ConstellationCalibrationResult(false, prog, "Hold both wrists visible in starfield")
        }
        val dt = if (lastCalibMs == 0L) 33L else (nowMs - lastCalibMs).coerceIn(0L, 200L)
        lastCalibMs = nowMs
        calibAccumMs = (calibAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return ConstellationCalibrationResult(calibAccumMs >= CALIBRATION_DURATION_MS, prog, "Stars aligned… ${(prog * 100).toInt()}%")
    }

    fun extractAnchors(pose: PoseSnapshot?, nowMs: Long): ConstellationAnchors? {
        if (pose == null) return null
        val lw = pose.leftWrist?.takeIf { it.confidence > 0.35f } ?: return null
        val rw = pose.rightWrist?.takeIf { it.confidence > 0.35f } ?: return null
        val ts = pose.timestampMs.takeIf { it > 0L } ?: nowMs
        val head = pose.nose?.takeIf { it.confidence > 0.35f }?.let { it.x to it.y }
        return ConstellationAnchors(
            leftWrist = lwX.filter(lw.x, ts) to lwY.filter(lw.y, ts),
            rightWrist = rwX.filter(rw.x, ts) to rwY.filter(rw.y, ts),
            head = head
        )
    }
}
