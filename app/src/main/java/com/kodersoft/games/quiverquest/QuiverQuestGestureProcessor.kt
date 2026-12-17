package com.kodersoft.games.quiverquest

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter
import kotlin.math.hypot

data class QuiverCalibrationResult(val completed: Boolean, val progress: Float, val hint: String)

class QuiverQuestGestureProcessor {
    companion object {
        const val CALIBRATION_CONFIDENCE = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
    }

    private class BowTracker {
        val lwX = OneEuroFilter(1.5f, 0.12f)
        val lwY = OneEuroFilter(1.5f, 0.12f)
        val rwX = OneEuroFilter(1.5f, 0.12f)
        val rwY = OneEuroFilter(1.5f, 0.12f)
        var peakTension = 0f
        var lastFireMs = 0L

        fun reset() {
            lwX.reset(); lwY.reset(); rwX.reset(); rwY.reset()
            peakTension = 0f; lastFireMs = 0L
        }
    }

    private val p1 = BowTracker()
    private val p2 = BowTracker()
    private var calibAccumMs = 0L
    private var lastCalibMs = 0L

    fun resetAll() {
        p1.reset(); p2.reset()
        calibAccumMs = 0L; lastCalibMs = 0L
    }

    fun updateCalibration(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot?, requireTwo: Boolean, nowMs: Long): QuiverCalibrationResult {
        val p1Ok = hasBowWrists(p1Pose)
        val p2Ok = !requireTwo || hasBowWrists(p2Pose)
        if (!p1Ok || !p2Ok) {
            lastCalibMs = nowMs
            calibAccumMs = (calibAccumMs - 150L).coerceAtLeast(0L)
            return QuiverCalibrationResult(false, (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f), "Hold both wrists clearly in view")
        }
        val dt = if (lastCalibMs == 0L) 33L else (nowMs - lastCalibMs).coerceIn(0L, 200L)
        lastCalibMs = nowMs
        calibAccumMs = (calibAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return QuiverCalibrationResult(calibAccumMs >= CALIBRATION_DURATION_MS, prog, "Bow ready… ${(prog * 100).toInt()}%")
    }

    private fun hasBowWrists(pose: PoseSnapshot?): Boolean {
        if (pose == null) return false
        return (pose.leftWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.rightWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE
    }

    data class BowUpdate(val reticle: QuiverReticle?, val releasedTension: Float? = null)

    fun processBow(pose: PoseSnapshot?, slot: Int, aspectRatio: Float, nowMs: Long): BowUpdate {
        if (pose == null) return BowUpdate(null)
        val lw = pose.leftWrist?.takeIf { it.confidence > 0.35f } ?: return BowUpdate(null)
        val rw = pose.rightWrist?.takeIf { it.confidence > 0.35f } ?: return BowUpdate(null)
        val t = if (slot == 0) p1 else p2
        val ts = pose.timestampMs.takeIf { it > 0L } ?: nowMs

        val lx = t.lwX.filter(lw.x, ts).coerceIn(0.05f, 0.95f)
        val ly = t.lwY.filter(lw.y, ts).coerceIn(0.08f, 0.92f)
        val rx = t.rwX.filter(rw.x, ts).coerceIn(0.05f, 0.95f)
        val ry = t.rwY.filter(rw.y, ts).coerceIn(0.08f, 0.92f)

        val distSh = hypot((lx - rx) * aspectRatio, ly - ry)
        val tension = QuiverQuestPhysics.tensionFromHandDistance(distSh)
        if (tension > t.peakTension) t.peakTension = tension

        var firedTension: Float? = null
        if (t.peakTension >= 0.35f && tension <= t.peakTension - 0.22f && nowMs - t.lastFireMs >= 320L) {
            firedTension = t.peakTension
            t.peakTension = 0f
            t.lastFireMs = nowMs
        }
        return BowUpdate(QuiverReticle(slot, lx, ly, tension), firedTension)
    }
}
