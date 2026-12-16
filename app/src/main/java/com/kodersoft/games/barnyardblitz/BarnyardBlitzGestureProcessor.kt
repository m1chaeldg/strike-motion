package com.kodersoft.games.barnyardblitz

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter
import kotlin.math.abs
import kotlin.math.hypot

data class BarnyardCalibrationResult(val completed: Boolean, val progress: Float, val hint: String)

class BarnyardBlitzGestureProcessor {
    companion object {
        const val CALIBRATION_CONFIDENCE = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
    }

    private class PlayerTracker {
        val lwX = OneEuroFilter(1.5f, 0.12f)
        val lwY = OneEuroFilter(1.5f, 0.12f)
        val rwX = OneEuroFilter(1.5f, 0.12f)
        val rwY = OneEuroFilter(1.5f, 0.12f)
        val hipY = OneEuroFilter(1.4f, 0.10f)

        var prevLwX: Float? = null
        var prevLwY: Float? = null
        var prevRwX: Float? = null
        var prevRwY: Float? = null
        var squatDown: Boolean = false
        var flapUp: Boolean = false

        fun reset() {
            lwX.reset(); lwY.reset(); rwX.reset(); rwY.reset(); hipY.reset()
            prevLwX = null; prevLwY = null; prevRwX = null; prevRwY = null
            squatDown = false; flapUp = false
        }
    }

    private val p1 = PlayerTracker()
    private val p2 = PlayerTracker()
    private var calibAccumMs = 0L
    private var lastCalibMs = 0L

    fun resetAll() {
        p1.reset(); p2.reset()
        calibAccumMs = 0L; lastCalibMs = 0L
    }

    fun resetRoundTrackers() {
        p1.squatDown = false; p1.flapUp = false
        p2.squatDown = false; p2.flapUp = false
        p1.prevLwX = null; p1.prevRwX = null
        p2.prevLwX = null; p2.prevRwX = null
    }

    fun updateCalibration(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot?, nowMs: Long): BarnyardCalibrationResult {
        val p1Ok = hasUpperBody(p1Pose)
        val p2Ok = p2Pose == null || hasUpperBody(p2Pose)
        if (!p1Ok || !p2Ok) {
            lastCalibMs = nowMs
            calibAccumMs = (calibAccumMs - 150L).coerceAtLeast(0L)
            return BarnyardCalibrationResult(
                false,
                (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f),
                if (p1Pose == null) "Step into camera view" else "Keep shoulders & wrists clearly visible"
            )
        }
        val dt = if (lastCalibMs == 0L) 33L else (nowMs - lastCalibMs).coerceIn(0L, 200L)
        lastCalibMs = nowMs
        calibAccumMs = (calibAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val prog = (calibAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return BarnyardCalibrationResult(calibAccumMs >= CALIBRATION_DURATION_MS, prog, "Hold steady… ${(prog * 100).toInt()}%")
    }

    private fun hasUpperBody(pose: PoseSnapshot?): Boolean {
        if (pose == null) return false
        return (pose.leftShoulder?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.rightShoulder?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.leftWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE &&
            (pose.rightWrist?.confidence ?: 0f) > CALIBRATION_CONFIDENCE
    }

    fun evaluateMicroGameDelta(
        pose: PoseSnapshot?,
        slot: Int,
        microGame: BarnyardMicroGame,
        dtSec: Float,
        speedMult: Float
    ): Float {
        if (pose == null) return 0f
        val tracker = if (slot == 0) p1 else p2
        val ts = pose.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()

        val lw = pose.leftWrist?.takeIf { it.confidence > 0.3f }
        val rw = pose.rightWrist?.takeIf { it.confidence > 0.3f }
        val ls = pose.leftShoulder?.takeIf { it.confidence > 0.3f }
        val rs = pose.rightShoulder?.takeIf { it.confidence > 0.3f }
        val lh = pose.leftHip?.takeIf { it.confidence > 0.3f }
        val rh = pose.rightHip?.takeIf { it.confidence > 0.3f }
        val la = pose.leftAnkle?.takeIf { it.confidence > 0.28f }
        val ra = pose.rightAnkle?.takeIf { it.confidence > 0.28f }

        return when (microGame) {
            BarnyardMicroGame.SQUAT_PUMP -> {
                val rawHipY = when {
                    lh != null && rh != null -> (lh.y + rh.y) * 0.5f
                    lh != null -> lh.y
                    rh != null -> rh.y
                    else -> return 0f
                }
                val hy = tracker.hipY.filter(rawHipY, ts)
                val shoulderY = when {
                    ls != null && rs != null -> (ls.y + rs.y) * 0.5f
                    else -> 0.30f
                }
                val torso = (hy - shoulderY).coerceAtLeast(0.10f)
                if (!tracker.squatDown && hy > shoulderY + torso * 0.85f && hy > 0.62f) {
                    tracker.squatDown = true
                    0f
                } else if (tracker.squatDown && hy < 0.55f) {
                    tracker.squatDown = false
                    12f * speedMult
                } else 0f
            }
            BarnyardMicroGame.MUD_WIPE -> {
                var dist = 0f
                if (lw != null) {
                    val x = tracker.lwX.filter(lw.x, ts)
                    val y = tracker.lwY.filter(lw.y, ts)
                    tracker.prevLwX?.let { px -> dist += hypot(x - px, y - (tracker.prevLwY ?: y)) }
                    tracker.prevLwX = x; tracker.prevLwY = y
                }
                if (rw != null) {
                    val x = tracker.rwX.filter(rw.x, ts)
                    val y = tracker.rwY.filter(rw.y, ts)
                    tracker.prevRwX?.let { px -> dist += hypot(x - px, y - (tracker.prevRwY ?: y)) }
                    tracker.prevRwX = x; tracker.prevRwY = y
                }
                (dist * 45f * speedMult).coerceAtMost(10f)
            }
            BarnyardMicroGame.FLAMINGO_BALANCE -> {
                if (la != null && ra != null) {
                    val diff = abs(la.y - ra.y)
                    if (diff > 0.07f) 20f * dtSec * speedMult else 2f * dtSec
                } else if (lw != null && rw != null && ls != null && rs != null) {
                    // Fallback: T-pose balance if ankles out of frame
                    val armsOut = abs(lw.y - ls.y) < 0.09f && abs(rw.y - rs.y) < 0.09f
                    if (armsOut) 18f * dtSec * speedMult else 0f
                } else 0f
            }
            BarnyardMicroGame.CHICKEN_FLAP -> {
                if (lw == null || rw == null || ls == null || rs == null) return 0f
                val ly = tracker.lwY.filter(lw.y, ts)
                val ry = tracker.rwY.filter(rw.y, ts)
                val shoulderMidY = (ls.y + rs.y) * 0.5f
                val wristsAbove = ly < shoulderMidY - 0.04f && ry < shoulderMidY - 0.04f
                val wristsBelow = ly > shoulderMidY + 0.06f && ry > shoulderMidY + 0.06f
                if (!tracker.flapUp && wristsAbove) {
                    tracker.flapUp = true
                    5f * speedMult
                } else if (tracker.flapUp && wristsBelow) {
                    tracker.flapUp = false
                    5f * speedMult
                } else 0f
            }
        }
    }
}
