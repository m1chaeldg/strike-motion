package com.kodersoft.games.paddlesmash

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter

data class PaddleTrackResult(
    val x: Float?,
    val isTracked: Boolean,
    val statusText: String
)

/**
 * Extracts and smooths lateral X position for Paddle Smash:
 * - Full-Body Mode: Hip midpoint X (landmarks 23, 24)
 * - Hand Mode: Dominant Wrist X (landmarks 15 or 16)
 * Maps the center 55% of the camera frame [0.225..0.775] onto [0.06..0.94] of the playfield
 * so lateral living-room movement feels crisp and effortless.
 */
class PaddleSmashPoseProcessor {

    private val p1Filter = OneEuroFilter(minCutoff = 2.6f, beta = 0.35f, dCutoff = 1.5f)
    private val p2Filter = OneEuroFilter(minCutoff = 2.6f, beta = 0.35f, dCutoff = 1.5f)

    fun reset() {
        p1Filter.reset()
        p2Filter.reset()
    }

    fun processSingle(
        pose: PoseSnapshot?,
        controlMode: PaddleControlMode,
        dominantHand: PaddleDominantHand,
        nowMs: Long
    ): PaddleTrackResult {
        if (pose == null) {
            return PaddleTrackResult(x = null, isTracked = false, statusText = "Step into camera view")
        }
        val rawX = extractRawX(pose, controlMode, dominantHand)
            ?: return PaddleTrackResult(
                x = null,
                isTracked = false,
                statusText = if (controlMode == PaddleControlMode.FULL_BODY_HIP) {
                    "Show hips in frame"
                } else {
                    "Show ${dominantHand.label.lowercase()} in frame"
                }
            )
        val amplified = mapActiveZone(rawX)
        val smoothed = p1Filter.filter(amplified, nowMs).coerceIn(0.05f, 0.95f)
        return PaddleTrackResult(
            x = smoothed,
            isTracked = true,
            statusText = if (controlMode == PaddleControlMode.FULL_BODY_HIP) "Hip Tracked" else "${dominantHand.label} Tracked"
        )
    }

    fun processDual(
        pose1: PoseSnapshot?,
        pose2: PoseSnapshot?,
        controlMode: PaddleControlMode,
        dominantHand: PaddleDominantHand,
        nowMs: Long
    ): Pair<PaddleTrackResult, PaddleTrackResult> {
        // Order poses left-to-right when both are present so P1 is left and P2 is right
        val ordered = orderLeftToRight(pose1, pose2, controlMode, dominantHand)
        val leftPose = ordered.first
        val rightPose = ordered.second

        val r1 = if (leftPose != null) {
            val raw = extractRawX(leftPose, controlMode, dominantHand)
            if (raw != null) {
                val mapped = mapDualZone(raw, isLeftPlayer = true)
                val sx = p1Filter.filter(mapped, nowMs).coerceIn(0.06f, 0.94f)
                PaddleTrackResult(sx, true, "P1 Locked")
            } else {
                PaddleTrackResult(null, false, "P1 step in view")
            }
        } else {
            PaddleTrackResult(null, false, "P1 step in view")
        }

        val r2 = if (rightPose != null) {
            val raw = extractRawX(rightPose, controlMode, dominantHand)
            if (raw != null) {
                val mapped = mapDualZone(raw, isLeftPlayer = false)
                val sx = p2Filter.filter(mapped, nowMs).coerceIn(0.06f, 0.94f)
                PaddleTrackResult(sx, true, "P2 Locked")
            } else {
                PaddleTrackResult(null, false, "P2 step in view")
            }
        } else {
            PaddleTrackResult(null, false, "P2 step in view")
        }

        return r1 to r2
    }

    private fun orderLeftToRight(
        p1: PoseSnapshot?,
        p2: PoseSnapshot?,
        controlMode: PaddleControlMode,
        dominantHand: PaddleDominantHand
    ): Pair<PoseSnapshot?, PoseSnapshot?> {
        if (p1 != null && p2 != null) {
            val x1 = extractRawX(p1, controlMode, dominantHand) ?: 0.25f
            val x2 = extractRawX(p2, controlMode, dominantHand) ?: 0.75f
            return if (x1 <= x2) p1 to p2 else p2 to p1
        }
        return p1 to p2
    }

    private fun extractRawX(
        pose: PoseSnapshot,
        controlMode: PaddleControlMode,
        dominantHand: PaddleDominantHand
    ): Float? {
        return when (controlMode) {
            PaddleControlMode.FULL_BODY_HIP -> {
                val lh = pose.leftHip.valid()
                val rh = pose.rightHip.valid()
                when {
                    lh != null && rh != null -> (lh.x + rh.x) * 0.5f
                    lh != null -> lh.x
                    rh != null -> rh.x
                    else -> {
                        val ls = pose.leftShoulder.valid()
                        val rs = pose.rightShoulder.valid()
                        if (ls != null && rs != null) (ls.x + rs.x) * 0.5f else null
                    }
                }
            }
            PaddleControlMode.HAND_WRIST -> {
                val primary = if (dominantHand == PaddleDominantHand.RIGHT) {
                    pose.rightWrist.valid()
                } else {
                    pose.leftWrist.valid()
                }
                primary?.x ?: if (dominantHand == PaddleDominantHand.RIGHT) {
                    pose.leftWrist.valid()?.x
                } else {
                    pose.rightWrist.valid()?.x
                }
            }
        }
    }

    private fun JointPoint?.valid(minConf: Float = 0.28f): JointPoint? =
        if (this != null && confidence >= minConf) this else null

    /**
     * Maps center 55% [0.225..0.775] -> [0.06..0.94] for 1P.
     */
    private fun mapActiveZone(rawX: Float): Float {
        val minCam = 0.225f
        val maxCam = 0.775f
        val norm = ((rawX - minCam) / (maxCam - minCam)).coerceIn(0f, 1f)
        return 0.06f + norm * 0.88f
    }

    /**
     * Maps each player's half of the camera (with generous center overlap) to the playfield
     * so 2P Co-op players can cover their side and reach across the center to save balls.
     */
    private fun mapDualZone(rawX: Float, isLeftPlayer: Boolean): Float {
        return if (isLeftPlayer) {
            val norm = ((rawX - 0.12f) / (0.62f - 0.12f)).coerceIn(0f, 1f)
            0.06f + norm * 0.62f
        } else {
            val norm = ((rawX - 0.38f) / (0.88f - 0.38f)).coerceIn(0f, 1f)
            0.32f + norm * 0.62f
        }
    }
}
