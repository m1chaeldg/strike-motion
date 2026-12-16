package com.kodersoft.games.netguardian

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter

data class NetCalibrationResult(
    val completed: Boolean,
    val progress: Float,
    val hint: String
)

class NetGuardianGestureProcessor {

    companion object {
        const val CALIBRATION_CONFIDENCE_THRESHOLD = 0.7f
        const val CALIBRATION_DURATION_MS = 3000L
        const val TRACKING_CONFIDENCE_THRESHOLD = 0.30f
    }

    private class JointFilterPair {
        val x = OneEuroFilter(minCutoff = 1.5f, beta = 0.12f)
        val y = OneEuroFilter(minCutoff = 1.5f, beta = 0.12f)
        fun reset() { x.reset(); y.reset() }
        fun filter(j: JointPoint, ts: Long): Pair<Float, Float> = x.filter(j.x, ts) to y.filter(j.y, ts)
    }

    private class KeeperFilters {
        val nose = JointFilterPair()
        val lShoulder = JointFilterPair()
        val rShoulder = JointFilterPair()
        val lElbow = JointFilterPair()
        val rElbow = JointFilterPair()
        val lWrist = JointFilterPair()
        val rWrist = JointFilterPair()
        val lHip = JointFilterPair()
        val rHip = JointFilterPair()
        val lKnee = JointFilterPair()
        val rKnee = JointFilterPair()
        val lAnkle = JointFilterPair()
        val rAnkle = JointFilterPair()

        fun reset() {
            nose.reset(); lShoulder.reset(); rShoulder.reset()
            lElbow.reset(); rElbow.reset(); lWrist.reset(); rWrist.reset()
            lHip.reset(); rHip.reset(); lKnee.reset(); rKnee.reset()
            lAnkle.reset(); rAnkle.reset()
        }
    }

    private val p1Filters = KeeperFilters()
    private val p2Filters = KeeperFilters()
    private var calibrationAccumMs: Long = 0L
    private var lastCalibTimestampMs: Long = 0L

    fun resetAll() {
        p1Filters.reset()
        p2Filters.reset()
        calibrationAccumMs = 0L
        lastCalibTimestampMs = 0L
    }

    fun updateCalibration(
        p1Pose: PoseSnapshot?,
        p2Pose: PoseSnapshot?,
        requireTwoPlayers: Boolean,
        nowMs: Long
    ): NetCalibrationResult {
        val p1Ok = hasFullBody(p1Pose)
        val p2Ok = !requireTwoPlayers || hasFullBody(p2Pose)

        if (!p1Ok || !p2Ok) {
            lastCalibTimestampMs = nowMs
            calibrationAccumMs = (calibrationAccumMs - 150L).coerceAtLeast(0L)
            val hint = when {
                p1Pose == null -> "Step 2–3 m back so your whole body is in view"
                !p1Ok -> "Keep head, shoulders, wrists & hips clearly visible"
                else -> "Keeper 2: step into frame alongside Keeper 1"
            }
            return NetCalibrationResult(
                completed = false,
                progress = (calibrationAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f),
                hint = hint
            )
        }

        val dt = if (lastCalibTimestampMs == 0L) 33L else (nowMs - lastCalibTimestampMs).coerceIn(0L, 200L)
        lastCalibTimestampMs = nowMs
        calibrationAccumMs = (calibrationAccumMs + dt).coerceAtMost(CALIBRATION_DURATION_MS)
        val progress = (calibrationAccumMs.toFloat() / CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
        return NetCalibrationResult(
            completed = calibrationAccumMs >= CALIBRATION_DURATION_MS,
            progress = progress,
            hint = if (progress >= 1f) "Goalpost locked! Defend the net!" else "Hold steady… ${(progress * 100).toInt()}%"
        )
    }

    private fun hasFullBody(pose: PoseSnapshot?): Boolean {
        if (pose == null) return false
        val thr = CALIBRATION_CONFIDENCE_THRESHOLD
        return (pose.nose?.confidence ?: 0f) > thr &&
            (pose.leftShoulder?.confidence ?: 0f) > thr &&
            (pose.rightShoulder?.confidence ?: 0f) > thr &&
            (pose.leftWrist?.confidence ?: 0f) > thr &&
            (pose.rightWrist?.confidence ?: 0f) > thr
    }

    fun extractCapsules(
        p1Pose: PoseSnapshot?,
        p2Pose: PoseSnapshot?,
        is2P: Boolean,
        nowMs: Long
    ): List<LimbCapsule> {
        val out = mutableListOf<LimbCapsule>()
        if (p1Pose != null) buildPlayerCapsules(p1Pose, 0, p1Filters, is2P, nowMs, out)
        if (is2P && p2Pose != null) buildPlayerCapsules(p2Pose, 1, p2Filters, true, nowMs, out)
        return out
    }

    private fun buildPlayerCapsules(
        pose: PoseSnapshot,
        slot: Int,
        f: KeeperFilters,
        is2P: Boolean,
        nowMs: Long,
        out: MutableList<LimbCapsule>
    ) {
        val ts = pose.timestampMs.takeIf { it > 0L } ?: nowMs
        fun pt(j: JointPoint?, jf: JointFilterPair): Pair<Float, Float>? {
            if (j == null || j.confidence < TRACKING_CONFIDENCE_THRESHOLD) return null
            val (fx, fy) = jf.filter(j, ts)
            val mappedX = if (!is2P) fx.coerceIn(0.03f, 0.97f)
            else if (slot == 0) (fx * 0.48f + 0.02f).coerceIn(0.02f, 0.48f)
            else (fx * 0.48f + 0.50f).coerceIn(0.52f, 0.98f)
            return mappedX to fy.coerceIn(0.05f, 0.95f)
        }

        val nose = pt(pose.nose, f.nose)
        val ls = pt(pose.leftShoulder, f.lShoulder)
        val rs = pt(pose.rightShoulder, f.rShoulder)
        val le = pt(pose.leftElbow, f.lElbow)
        val re = pt(pose.rightElbow, f.rElbow)
        val lw = pt(pose.leftWrist, f.lWrist)
        val rw = pt(pose.rightWrist, f.rWrist)
        val lh = pt(pose.leftHip, f.lHip)
        val rh = pt(pose.rightHip, f.rHip)
        val lk = pt(pose.leftKnee, f.lKnee)
        val rk = pt(pose.rightKnee, f.rKnee)
        val la = pt(pose.leftAnkle, f.lAnkle)
        val ra = pt(pose.rightAnkle, f.rAnkle)

        fun addSeg(id: String, a: Pair<Float, Float>?, b: Pair<Float, Float>?, r: Float, hand: Boolean = false) {
            if (a != null && b != null) {
                out.add(LimbCapsule("p${slot}_$id", slot, a.first, a.second, b.first, b.second, r, hand))
            }
        }

        if (nose != null) {
            out.add(LimbCapsule("p${slot}_head", slot, nose.first, nose.second, nose.first, nose.second, 0.048f))
        }
        addSeg("shoulders", ls, rs, 0.038f)
        addSeg("l_upper_arm", ls, le, 0.032f)
        addSeg("r_upper_arm", rs, re, 0.032f)
        addSeg("l_forearm", le ?: ls, lw, 0.036f, hand = true)
        addSeg("r_forearm", re ?: rs, rw, 0.036f, hand = true)
        if (lw != null) out.add(LimbCapsule("p${slot}_l_hand", slot, lw.first, lw.second, lw.first, lw.second, 0.055f, isHand = true))
        if (rw != null) out.add(LimbCapsule("p${slot}_r_hand", slot, rw.first, rw.second, rw.first, rw.second, 0.055f, isHand = true))

        // Torso
        if (ls != null && rs != null && lh != null && rh != null) {
            val sMid = ((ls.first + rs.first) * 0.5f) to ((ls.second + rs.second) * 0.5f)
            val hMid = ((lh.first + rh.first) * 0.5f) to ((lh.second + rh.second) * 0.5f)
            addSeg("torso", sMid, hMid, 0.065f)
        }
        // Legs
        addSeg("l_thigh", lh, lk, 0.038f)
        addSeg("r_thigh", rh, rk, 0.038f)
        addSeg("l_shin", lk ?: lh, la, 0.036f)
        addSeg("r_shin", rk ?: rh, ra, 0.036f)
    }
}
