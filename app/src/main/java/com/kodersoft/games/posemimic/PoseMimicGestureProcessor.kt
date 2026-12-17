package com.kodersoft.games.posemimic

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter

data class PoseMimicCalibrationResult(val completed: Boolean, val progress: Float, val hint: String)

class PoseMimicGestureProcessor {
    companion object {
        const val CALIBRATION_CONFIDENCE = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
    }

    private val lwX = OneEuroFilter(1.6f, 0.14f)
    private val lwY = OneEuroFilter(1.6f, 0.14f)
    private val rwX = OneEuroFilter(1.6f, 0.14f)
    private val rwY = OneEuroFilter(1.6f, 0.14f)
    private val lsX = OneEuroFilter(1.4f, 0.12f)
    private val lsY = OneEuroFilter(1.4f, 0.12f)
    private val rsX = OneEuroFilter(1.4f, 0.12f)
    private val rsY = OneEuroFilter(1.4f, 0.12f)

    private var calibAccumMs = 0L
    private var lastCalibMs = 0L

    fun resetAll() {
        lwX.reset(); lwY.reset(); rwX.reset(); rwY.reset()
        lsX.reset(); lsY.reset(); rsX.reset(); rsY.reset()
        calibAccumMs = 0L; lastCalibMs = 0L
    }

    fun updateCalibration(pose: PoseSnapshot?, nowMs: Long): PoseMimicCalibrationResult {
        val ok = pose != null &&
            (pose.leftShoulder?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.rightShoulder?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.leftWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.rightWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE
        if (!ok) {
            lastCalibMs = nowMs
            calibAccumMs = (calibAccumMs - 150L).coerceAtLeast(0L)
            val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
            return PoseMimicCalibrationResult(false, prog, "Keep shoulders & wrists visible")
        }
        val dt = if (lastCalibMs == 0L) 33L else (nowMs - lastCalibMs).coerceIn(0L, 200L)
        lastCalibMs = nowMs
        calibAccumMs = (calibAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return PoseMimicCalibrationResult(calibAccumMs >= CALIBRATION_DURATION_MS, prog, "Silhouette locked… ${(prog * 100).toInt()}%")
    }

    fun computeMatchRatio(pose: PoseSnapshot?, target: TargetLimbVectors, nowMs: Long): Float {
        if (pose == null) return 0f
        val ls = pose.leftShoulder?.takeIf { it.confidence > 0.35f } ?: return 0f
        val rs = pose.rightShoulder?.takeIf { it.confidence > 0.35f } ?: return 0f
        val lw = pose.leftWrist?.takeIf { it.confidence > 0.35f } ?: return 0f
        val rw = pose.rightWrist?.takeIf { it.confidence > 0.35f } ?: return 0f
        val ts = pose.timestampMs.takeIf { it > 0L } ?: nowMs

        val ldx = lwX.filter(lw.x, ts) - lsX.filter(ls.x, ts)
        val ldy = lwY.filter(lw.y, ts) - lsY.filter(ls.y, ts)
        val rdx = rwX.filter(rw.x, ts) - rsX.filter(rs.x, ts)
        val rdy = rwY.filter(rw.y, ts) - rsY.filter(rs.y, ts)

        return PoseMimicPhysics.evaluatePoseMatch(ldx, ldy, rdx, rdy, target)
    }
}
