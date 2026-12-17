package com.kodersoft.games.swipe2048

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter
import kotlin.math.abs

data class Swipe2048CalibrationResult(val completed: Boolean, val progress: Float, val hint: String)

class Swipe2048GestureProcessor {
    companion object {
        const val CALIBRATION_CONFIDENCE = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
        const val SWIPE_DISPLACEMENT_SH = 0.25f
        const val SWIPE_WINDOW_MS = 300L
        const val SWIPE_COOLDOWN_MS = 400L
    }

    private val wristXFilter = OneEuroFilter(1.8f, 0.16f)
    private val wristYFilter = OneEuroFilter(1.8f, 0.16f)
    private var anchorX: Float? = null
    private var anchorY: Float? = null
    private var anchorTsMs = 0L
    private var lastSwipeMs = 0L
    private var calibAccumMs = 0L
    private var lastCalibMs = 0L

    fun resetAll() {
        wristXFilter.reset(); wristYFilter.reset()
        anchorX = null; anchorY = null; anchorTsMs = 0L; lastSwipeMs = 0L
        calibAccumMs = 0L; lastCalibMs = 0L
    }

    fun updateCalibration(pose: PoseSnapshot?, nowMs: Long): Swipe2048CalibrationResult {
        val ok = pose != null &&
            ((pose.rightWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE ||
                (pose.leftWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE)
        if (!ok) {
            lastCalibMs = nowMs
            calibAccumMs = (calibAccumMs - 150L).coerceAtLeast(0L)
            val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
            return Swipe2048CalibrationResult(false, prog, "Hold dominant wrist visible in frame")
        }
        val dt = if (lastCalibMs == 0L) 33L else (nowMs - lastCalibMs).coerceIn(0L, 200L)
        lastCalibMs = nowMs
        calibAccumMs = (calibAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return Swipe2048CalibrationResult(calibAccumMs >= CALIBRATION_DURATION_MS, prog, "Swipe pad locked… ${(prog * 100).toInt()}%")
    }

    fun detectSwipe(pose: PoseSnapshot?, nowMs: Long): SwipeDirection? {
        if (pose == null) return null
        val wrist = pose.rightWrist?.takeIf { it.confidence > 0.35f }
            ?: pose.leftWrist?.takeIf { it.confidence > 0.35f }
            ?: return null
        val ts = pose.timestampMs.takeIf { it > 0L } ?: nowMs
        val fx = wristXFilter.filter(wrist.x, ts)
        val fy = wristYFilter.filter(wrist.y, ts)

        val ax = anchorX
        val ay = anchorY
        if (ax == null || ay == null || ts - anchorTsMs > SWIPE_WINDOW_MS) {
            anchorX = fx
            anchorY = fy
            anchorTsMs = ts
            return null
        }

        if (nowMs - lastSwipeMs < SWIPE_COOLDOWN_MS) return null
        val dx = fx - ax
        val dy = fy - ay
        if (abs(dx) >= SWIPE_DISPLACEMENT_SH || abs(dy) >= SWIPE_DISPLACEMENT_SH) {
            lastSwipeMs = nowMs
            anchorX = fx
            anchorY = fy
            anchorTsMs = ts
            return if (abs(dx) >= abs(dy)) {
                if (dx > 0f) SwipeDirection.RIGHT else SwipeDirection.LEFT
            } else {
                if (dy > 0f) SwipeDirection.DOWN else SwipeDirection.UP
            }
        }
        return null
    }
}
