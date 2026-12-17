package com.kodersoft.games.sketchinvaders

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter

data class SketchCalibrationResult(val completed: Boolean, val progress: Float, val hint: String)

class SketchInvadersGestureProcessor {
    companion object {
        const val CALIBRATION_CONFIDENCE = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
    }

    private class PilotTracker {
        val headX = OneEuroFilter(1.5f, 0.12f)
        fun reset() { headX.reset() }
    }

    private val p1 = PilotTracker()
    private val p2 = PilotTracker()
    private var calibAccumMs = 0L
    private var lastCalibMs = 0L

    fun resetAll() {
        p1.reset(); p2.reset()
        calibAccumMs = 0L; lastCalibMs = 0L
    }

    fun updateCalibration(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot?, requireTwo: Boolean, nowMs: Long): SketchCalibrationResult {
        val p1Ok = isFramed(p1Pose)
        val p2Ok = !requireTwo || isFramed(p2Pose)
        if (!p1Ok || !p2Ok) {
            lastCalibMs = nowMs
            calibAccumMs = (calibAccumMs - 150L).coerceAtLeast(0L)
            return SketchCalibrationResult(false, (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f), "Keep head, shoulders & wrists in view")
        }
        val dt = if (lastCalibMs == 0L) 33L else (nowMs - lastCalibMs).coerceIn(0L, 200L)
        lastCalibMs = nowMs
        calibAccumMs = (calibAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return SketchCalibrationResult(calibAccumMs >= CALIBRATION_DURATION_MS, prog, "Squadron ready… ${(prog * 100).toInt()}%")
    }

    private fun isFramed(pose: PoseSnapshot?): Boolean {
        if (pose == null) return false
        return (pose.nose?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.leftShoulder?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.rightShoulder?.confidence ?: 0f) > CALIBRATION_CONFIDENCE
    }

    fun extractShip(pose: PoseSnapshot?, slot: Int, is2P: Boolean, nowMs: Long): SketchShip? {
        if (pose == null) return null
        val ts = pose.timestampMs.takeIf { it > 0L } ?: nowMs
        val tracker = if (slot == 0) p1 else p2
        val rawX = pose.nose?.takeIf { it.confidence > 0.3f }?.x ?: 0.5f
        val fx = tracker.headX.filter(rawX, ts)
        val mappedX = if (!is2P) fx.coerceIn(0.08f, 0.92f)
        else if (slot == 0) (fx * 0.48f + 0.02f).coerceIn(0.06f, 0.46f)
        else (fx * 0.48f + 0.50f).coerceIn(0.54f, 0.94f)

        val lsY = pose.leftShoulder?.takeIf { it.confidence > 0.3f }?.y ?: 0.35f
        val rsY = pose.rightShoulder?.takeIf { it.confidence > 0.3f }?.y ?: 0.35f
        val lUp = pose.leftWrist?.takeIf { it.confidence > 0.35f }?.let { it.y < lsY } == true
        val rUp = pose.rightWrist?.takeIf { it.confidence > 0.35f }?.let { it.y < rsY } == true

        return SketchShip(
            slot = slot,
            x = mappedX,
            isFiring = lUp || rUp,
            isMegaBeam = lUp && rUp
        )
    }
}
