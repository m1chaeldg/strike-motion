package com.kodersoft.games.jumptrivia

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter

data class JumpTriviaCalibrationResult(val completed: Boolean, val progress: Float, val hint: String)

data class JumpTriviaInput(val selectedZone: Int, val jumpBuzzTriggered: Boolean)

class JumpTriviaGestureProcessor {
    companion object {
        const val CALIBRATION_CONFIDENCE = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
    }

    private val torsoXFilter = OneEuroFilter(1.6f, 0.14f)
    private val hipYFilter = OneEuroFilter(1.8f, 0.16f)
    private var prevHipY: Float? = null
    private var prevTsMs = 0L
    private var lastBuzzMs = 0L
    private var calibAccumMs = 0L
    private var lastCalibMs = 0L

    fun resetAll() {
        torsoXFilter.reset(); hipYFilter.reset()
        prevHipY = null; prevTsMs = 0L; lastBuzzMs = 0L
        calibAccumMs = 0L; lastCalibMs = 0L
    }

    fun updateCalibration(pose: PoseSnapshot?, nowMs: Long): JumpTriviaCalibrationResult {
        val ok = pose != null &&
            (pose.leftShoulder?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.rightShoulder?.confidence ?: 0f) > CALIBRATION_CONFIDENCE
        if (!ok) {
            lastCalibMs = nowMs
            calibAccumMs = (calibAccumMs - 150L).coerceAtLeast(0L)
            val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
            return JumpTriviaCalibrationResult(false, prog, "Stand in center frame with shoulders visible")
        }
        val dt = if (lastCalibMs == 0L) 33L else (nowMs - lastCalibMs).coerceIn(0L, 200L)
        lastCalibMs = nowMs
        calibAccumMs = (calibAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return JumpTriviaCalibrationResult(calibAccumMs >= CALIBRATION_DURATION_MS, prog, "Stage locked… ${(prog * 100).toInt()}%")
    }

    fun processInput(pose: PoseSnapshot?, nowMs: Long): JumpTriviaInput? {
        if (pose == null) return null
        val ls = pose.leftShoulder?.takeIf { it.confidence > 0.35f }
        val rs = pose.rightShoulder?.takeIf { it.confidence > 0.35f }
        val rawX = if (ls != null && rs != null) (ls.x + rs.x) * 0.5f else return null
        val ts = pose.timestampMs.takeIf { it > 0L } ?: nowMs
        val fx = torsoXFilter.filter(rawX, ts)
        val zone = JumpTriviaPhysics.xToZoneIndex(fx)

        val lh = pose.leftHip?.takeIf { it.confidence > 0.35f }
        val rh = pose.rightHip?.takeIf { it.confidence > 0.35f }
        val rawY = when {
            lh != null && rh != null -> (lh.y + rh.y) * 0.5f
            else -> (ls.y + rs.y) * 0.5f
        }
        val fy = hipYFilter.filter(rawY, ts)
        var buzzed = false
        val py = prevHipY
        if (py != null && prevTsMs > 0L) {
            val dtSec = ((ts - prevTsMs).coerceAtLeast(1L)) / 1000f
            val vy = (fy - py) / dtSec
            if (vy <= -0.55f && nowMs - lastBuzzMs >= 800L) {
                buzzed = true
                lastBuzzMs = nowMs
            }
        }
        prevHipY = fy
        prevTsMs = ts
        return JumpTriviaInput(selectedZone = zone, jumpBuzzTriggered = buzzed)
    }
}
