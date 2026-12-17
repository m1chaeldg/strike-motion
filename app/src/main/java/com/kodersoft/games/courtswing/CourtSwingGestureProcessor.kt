package com.kodersoft.games.courtswing

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter
import kotlin.math.abs

data class CourtSwingPoseOutput(
    val courtX: Float,
    val shotType: CourtSwingShotType? = null,
    val aimX: Float = 0.5f
)

class CourtSwingGestureProcessor {
    private val hipXFilter = OneEuroFilter(minCutoff = 1.3f, beta = 0.04f)
    private val wristXFilter = OneEuroFilter(minCutoff = 1.5f, beta = 0.06f)
    private val wristYFilter = OneEuroFilter(minCutoff = 1.5f, beta = 0.06f)

    private var prevWristX: Float? = null
    private var prevWristY: Float? = null
    private var prevTimeMs: Long = 0L
    private var lastSwingMs: Long = 0L

    fun reset() {
        hipXFilter.reset()
        wristXFilter.reset()
        wristYFilter.reset()
        prevWristX = null
        prevWristY = null
        prevTimeMs = 0L
        lastSwingMs = 0L
    }

    fun processPose(pose: PoseSnapshot?): CourtSwingPoseOutput? {
        if (pose == null) return null
        val nowMs = pose.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        val lHip = pose.leftHip
        val rHip = pose.rightHip
        val rawHipX = when {
            lHip != null && rHip != null -> (lHip.x + rHip.x) * 0.5f
            lHip != null -> lHip.x
            rHip != null -> rHip.x
            else -> 0.5f
        }
        val courtX = hipXFilter.filter(rawHipX, nowMs).coerceIn(0.16f, 0.84f)

        val wrist = pose.rightWrist ?: pose.leftWrist
        if (wrist == null || wrist.confidence < 0.4f) {
            return CourtSwingPoseOutput(courtX = courtX)
        }
        val sx = wristXFilter.filter(wrist.x, nowMs)
        val sy = wristYFilter.filter(wrist.y, nowMs)
        val shot = detectShot(sx, sy, courtX, pose, nowMs)
        prevWristX = sx
        prevWristY = sy
        prevTimeMs = nowMs

        return CourtSwingPoseOutput(
            courtX = courtX,
            shotType = shot?.first,
            aimX = shot?.second ?: 0.5f
        )
    }

    private fun detectShot(
        sx: Float,
        sy: Float,
        hipX: Float,
        pose: PoseSnapshot,
        nowMs: Long
    ): Pair<CourtSwingShotType, Float>? {
        val px = prevWristX ?: return null
        val py = prevWristY ?: return null
        val dt = ((nowMs - prevTimeMs).coerceAtLeast(8L)) / 1000f
        if (nowMs - lastSwingMs < 350L) return null

        val vx = (sx - px) / dt
        val vy = (sy - py) / dt
        val shoulderY = pose.rightShoulder?.y ?: pose.leftShoulder?.y ?: 0.35f

        val overheadSmash = sy < shoulderY - 0.08f && vy < -0.55f
        val lateralSwing = abs(vx) > 0.85f

        if (overheadSmash || lateralSwing) {
            lastSwingMs = nowMs
            val shotType = when {
                overheadSmash -> CourtSwingShotType.SMASH
                sx < hipX - 0.04f -> CourtSwingShotType.BACKHAND
                else -> CourtSwingShotType.FOREHAND
            }
            val aimX = (0.5f + vx * 0.16f).coerceIn(0.20f, 0.80f)
            return shotType to aimX
        }
        return null
    }
}
