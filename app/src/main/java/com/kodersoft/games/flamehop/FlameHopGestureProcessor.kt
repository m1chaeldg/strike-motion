package com.kodersoft.games.flamehop

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter

data class FlameHopCalibrationResult(val completed: Boolean, val progress: Float, val hint: String)

class FlameHopGestureProcessor {
    companion object {
        const val CALIBRATION_CONFIDENCE = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
    }

    private val hipYFilter = OneEuroFilter(1.8f, 0.16f)
    private var calibAccumMs = 0L
    private var lastCalibMs = 0L
    private var baselineSum = 0f
    private var baselineSamples = 0
    var baselineHipY: Float = 0.58f
        private set

    fun resetAll() {
        hipYFilter.reset()
        calibAccumMs = 0L
        lastCalibMs = 0L
        baselineSum = 0f
        baselineSamples = 0
        baselineHipY = 0.58f
    }

    fun updateCalibration(pose: PoseSnapshot?, nowMs: Long): FlameHopCalibrationResult {
        val hipY = extractRawHipY(pose, requireHighConfidence = true)
        if (hipY == null) {
            lastCalibMs = nowMs
            calibAccumMs = (calibAccumMs - 150L).coerceAtLeast(0L)
            val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
            return FlameHopCalibrationResult(false, prog, "Keep hips or shoulders visible in standing stance")
        }
        val dt = if (lastCalibMs == 0L) 33L else (nowMs - lastCalibMs).coerceIn(0L, 200L)
        lastCalibMs = nowMs
        calibAccumMs = (calibAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        baselineSum += hipY
        baselineSamples++
        baselineHipY = baselineSum / baselineSamples
        val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return FlameHopCalibrationResult(calibAccumMs >= CALIBRATION_DURATION_MS, prog, "Baseline locked… ${(prog * 100).toInt()}%")
    }

    fun measureJumpHeightSh(pose: PoseSnapshot?, nowMs: Long): Float {
        val rawY = extractRawHipY(pose, requireHighConfidence = false) ?: return 0f
        val ts = pose?.timestampMs?.takeIf { it > 0L } ?: nowMs
        val fy = hipYFilter.filter(rawY, ts)
        return (baselineHipY - fy).coerceAtLeast(0f)
    }

    private fun extractRawHipY(pose: PoseSnapshot?, requireHighConfidence: Boolean): Float? {
        if (pose == null) return null
        val minConf = if (requireHighConfidence) CALIBRATION_CONFIDENCE else 0.35f
        val lh = pose.leftHip?.takeIf { it.confidence > minConf }
        val rh = pose.rightHip?.takeIf { it.confidence > minConf }
        if (lh != null && rh != null) return (lh.y + rh.y) * 0.5f
        val ls = pose.leftShoulder?.takeIf { it.confidence > minConf }
        val rs = pose.rightShoulder?.takeIf { it.confidence > minConf }
        if (ls != null && rs != null) return (ls.y + rs.y) * 0.5f
        return null
    }
}
