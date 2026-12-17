package com.kodersoft.games.puddlehopper

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter

data class PuddleHopperCalibrationResult(val completed: Boolean, val progress: Float, val hint: String)

data class PuddleHopperInput(
    val jumpTriggered: Boolean,
    val leftHand: Pair<Float, Float>?,
    val rightHand: Pair<Float, Float>?
)

class PuddleHopperGestureProcessor {
    companion object {
        const val CALIBRATION_CONFIDENCE = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
    }

    private val hipYFilter = OneEuroFilter(1.8f, 0.16f)
    private val lwXFilter = OneEuroFilter(1.8f, 0.16f)
    private val lwYFilter = OneEuroFilter(1.8f, 0.16f)
    private val rwXFilter = OneEuroFilter(1.8f, 0.16f)
    private val rwYFilter = OneEuroFilter(1.8f, 0.16f)

    private var prevHipY: Float? = null
    private var prevTsMs = 0L
    private var lastJumpMs = 0L
    private var calibAccumMs = 0L
    private var lastCalibMs = 0L

    fun resetAll() {
        hipYFilter.reset()
        lwXFilter.reset(); lwYFilter.reset()
        rwXFilter.reset(); rwYFilter.reset()
        prevHipY = null; prevTsMs = 0L; lastJumpMs = 0L
        calibAccumMs = 0L; lastCalibMs = 0L
    }

    fun updateCalibration(pose: PoseSnapshot?, nowMs: Long): PuddleHopperCalibrationResult {
        val ok = pose != null &&
            (pose.leftShoulder?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.rightShoulder?.confidence ?: 0f) > CALIBRATION_CONFIDENCE
        if (!ok) {
            lastCalibMs = nowMs
            calibAccumMs = (calibAccumMs - 150L).coerceAtLeast(0L)
            val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
            return PuddleHopperCalibrationResult(false, prog, "Stand in view with shoulders visible")
        }
        val dt = if (lastCalibMs == 0L) 33L else (nowMs - lastCalibMs).coerceIn(0L, 200L)
        lastCalibMs = nowMs
        calibAccumMs = (calibAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return PuddleHopperCalibrationResult(calibAccumMs >= CALIBRATION_DURATION_MS, prog, "Boots ready… ${(prog * 100).toInt()}%")
    }

    fun processInput(pose: PoseSnapshot?, nowMs: Long): PuddleHopperInput? {
        if (pose == null) return null
        val ts = pose.timestampMs.takeIf { it > 0L } ?: nowMs
        val lh = pose.leftHip?.takeIf { it.confidence > 0.35f }
        val rh = pose.rightHip?.takeIf { it.confidence > 0.35f }
        val ls = pose.leftShoulder?.takeIf { it.confidence > 0.35f }
        val rs = pose.rightShoulder?.takeIf { it.confidence > 0.35f }

        val rawHipY = when {
            lh != null && rh != null -> (lh.y + rh.y) * 0.5f
            ls != null && rs != null -> (ls.y + rs.y) * 0.5f
            else -> null
        }

        var jumped = false
        if (rawHipY != null) {
            val fy = hipYFilter.filter(rawHipY, ts)
            val py = prevHipY
            if (py != null && prevTsMs > 0L) {
                val dtSec = ((ts - prevTsMs).coerceAtLeast(1L)) / 1000f
                val vy = (fy - py) / dtSec
                if (vy <= -0.50f && nowMs - lastJumpMs >= 450L) {
                    jumped = true
                    lastJumpMs = nowMs
                }
            }
            prevHipY = fy
            prevTsMs = ts
        }

        val leftHand = pose.leftWrist?.takeIf { it.confidence > 0.35f }?.let {
            lwXFilter.filter(it.x, ts) to lwYFilter.filter(it.y, ts)
        }
        val rightHand = pose.rightWrist?.takeIf { it.confidence > 0.35f }?.let {
            rwXFilter.filter(it.x, ts) to rwYFilter.filter(it.y, ts)
        }
        return PuddleHopperInput(jumped, leftHand, rightHand)
    }
}
