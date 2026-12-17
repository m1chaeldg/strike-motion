package com.kodersoft.games.sluggerderby

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter
import kotlin.math.abs

data class SluggerCalibrationResult(val completed: Boolean, val progress: Float, val hint: String)

class SluggerDerbyGestureProcessor {
    companion object {
        const val CALIBRATION_CONFIDENCE = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
    }

    private val midWristX = OneEuroFilter(1.8f, 0.16f)
    private var prevX: Float? = null
    private var prevTsMs: Long = 0L
    private var lastSwingMs: Long = 0L
    private var calibAccumMs = 0L
    private var lastCalibMs = 0L

    fun resetAll() {
        midWristX.reset()
        prevX = null; prevTsMs = 0L; lastSwingMs = 0L
        calibAccumMs = 0L; lastCalibMs = 0L
    }

    fun updateCalibration(pose: PoseSnapshot?, nowMs: Long): SluggerCalibrationResult {
        val ok = pose != null &&
            (pose.leftWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.rightWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE
        if (!ok) {
            lastCalibMs = nowMs
            calibAccumMs = (calibAccumMs - 150L).coerceAtLeast(0L)
            return SluggerCalibrationResult(false, (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f), "Keep both wrists visible in batting stance")
        }
        val dt = if (lastCalibMs == 0L) 33L else (nowMs - lastCalibMs).coerceIn(0L, 200L)
        lastCalibMs = nowMs
        calibAccumMs = (calibAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return SluggerCalibrationResult(calibAccumMs >= CALIBRATION_DURATION_MS, prog, "Bat locked… ${(prog * 100).toInt()}%")
    }

    fun detectSwingSpeed(pose: PoseSnapshot?, nowMs: Long): Float? {
        if (pose == null) return null
        val lw = pose.leftWrist?.takeIf { it.confidence > 0.35f }
        val rw = pose.rightWrist?.takeIf { it.confidence > 0.35f }
        val rawX = when {
            lw != null && rw != null -> (lw.x + rw.x) * 0.5f
            rw != null -> rw.x
            lw != null -> lw.x
            else -> return null
        }
        val ts = pose.timestampMs.takeIf { it > 0L } ?: nowMs
        val fx = midWristX.filter(rawX, ts)
        var swingSpeed: Float? = null
        val px = prevX
        if (px != null && prevTsMs > 0L) {
            val dtSec = ((ts - prevTsMs).coerceAtLeast(1L)) / 1000f
            val speed = abs(fx - px) / dtSec
            if (speed >= 1.35f && nowMs - lastSwingMs >= 420L) {
                swingSpeed = speed
                lastSwingMs = nowMs
            }
        }
        prevX = fx
        prevTsMs = ts
        return swingSpeed
    }
}
