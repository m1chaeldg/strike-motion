package com.kodersoft.games.hoopstreak

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter

data class HoopCalibrationResult(val completed: Boolean, val progress: Float, val hint: String)

class HoopStreakGestureProcessor {
    companion object {
        const val CALIBRATION_CONFIDENCE = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
    }

    private val rwX = OneEuroFilter(1.6f, 0.14f)
    private val rwY = OneEuroFilter(1.6f, 0.14f)
    private var prevWy: Float? = null
    private var prevTsMs: Long = 0L
    private var primed: Boolean = false
    private var lastShotMs: Long = 0L
    private var calibAccumMs = 0L
    private var lastCalibMs = 0L

    fun resetAll() {
        rwX.reset(); rwY.reset()
        prevWy = null; prevTsMs = 0L; primed = false; lastShotMs = 0L
        calibAccumMs = 0L; lastCalibMs = 0L
    }

    fun updateCalibration(pose: PoseSnapshot?, nowMs: Long): HoopCalibrationResult {
        val ok = pose != null &&
            (pose.rightWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.rightShoulder?.confidence ?: 0f) > CALIBRATION_CONFIDENCE
        if (!ok) {
            lastCalibMs = nowMs
            calibAccumMs = (calibAccumMs - 150L).coerceAtLeast(0L)
            return HoopCalibrationResult(false, (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f), "Keep shooting shoulder & wrist in view")
        }
        val dt = if (lastCalibMs == 0L) 33L else (nowMs - lastCalibMs).coerceIn(0L, 200L)
        lastCalibMs = nowMs
        calibAccumMs = (calibAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return HoopCalibrationResult(calibAccumMs >= CALIBRATION_DURATION_MS, prog, "Shooter ready… ${(prog * 100).toInt()}%")
    }

    data class ShotTrigger(val isPrimed: Boolean, val aimX: Float, val power: Float, val fired: Boolean)

    fun processShot(pose: PoseSnapshot?, nowMs: Long): ShotTrigger {
        if (pose == null) return ShotTrigger(primed, 0.5f, 0f, false)
        val rw = pose.rightWrist?.takeIf { it.confidence > 0.35f } ?: return ShotTrigger(primed, 0.5f, 0f, false)
        val rs = pose.rightShoulder?.takeIf { it.confidence > 0.35f }
        val ts = pose.timestampMs.takeIf { it > 0L } ?: nowMs
        val fx = rwX.filter(rw.x, ts)
        val fy = rwY.filter(rw.y, ts)

        val shoulderY = rs?.y ?: 0.36f
        if (fy >= shoulderY - 0.04f && fy <= shoulderY + 0.18f) {
            primed = true
        }

        var fired = false
        var power = 0f
        val prev = prevWy
        if (primed && prev != null && prevTsMs > 0L) {
            val dtSec = ((ts - prevTsMs).coerceAtLeast(1L)) / 1000f
            val upwardVel = (prev - fy) / dtSec
            if (upwardVel >= 1.1f && fy < shoulderY - 0.06f && nowMs - lastShotMs >= 450L) {
                fired = true
                primed = false
                lastShotMs = nowMs
                power = (upwardVel / 2.6f).coerceIn(0.45f, 1.0f)
            }
        }
        prevWy = fy
        prevTsMs = ts
        return ShotTrigger(primed, fx.coerceIn(0.15f, 0.85f), power, fired)
    }
}
