package com.kodersoft.motion

import com.kodersoft.model.CourtMotionState
import com.kodersoft.model.Handedness
import com.kodersoft.model.JointPoint
import com.kodersoft.model.PoseSnapshot
import com.kodersoft.model.RacketSwingImpulse
import com.kodersoft.model.ShotType
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Tracks live ML Kit [PoseSnapshot] joints for Tennis and Badminton racket swings:
 * - Forehand vs Backhand lateral sweep detection across the torso
 * - Overhead Smash & Serve detection when the dominant wrist spikes above shoulder height
 * - Drop Shot vs Power Drive / High Clear classification from swing speed and vertical arc
 * - Cooldown gating so a follow-through never double-triggers a swing
 */
class RacketGestureProcessor {

    private data class Sample(
        val timestampMs: Long,
        val x: Float,
        val y: Float
    )

    private val wristXFilter = OneEuroFilter(minCutoff = 2.0f, beta = 0.16f, dCutoff = 1.2f)
    private val wristYFilter = OneEuroFilter(minCutoff = 2.0f, beta = 0.16f, dCutoff = 1.2f)
    private val history = ArrayDeque<Sample>(10)

    private var cooldownUntilMs = 0L
    private var overheadHoldStartMs = 0L

    data class ProcessResult(
        val motionState: CourtMotionState,
        val swing: RacketSwingImpulse? = null,
        val overheadServeReady: Boolean = false,
        val bodyCenterXNorm: Float = 0.5f
    )

    fun reset() {
        history.clear()
        wristXFilter.reset()
        wristYFilter.reset()
        cooldownUntilMs = 0L
        overheadHoldStartMs = 0L
    }

    fun processFrame(
        pose: PoseSnapshot?,
        handedness: Handedness,
        swingSensitivity: Float,
        canHitNow: Boolean,
        isSmashWindowOpen: Boolean,
        isPreServe: Boolean,
        isTouchFallback: Boolean
    ): ProcessResult {
        if (isTouchFallback) {
            return ProcessResult(
                motionState = CourtMotionState(
                    isBodyFramed = true,
                    framingHint = "Swipe on court or tap controls to swing",
                    pose = null,
                    isTouchFallback = true,
                    canHitNow = canHitNow,
                    isSmashWindowOpen = isSmashWindowOpen
                )
            )
        }

        if (pose == null) {
            overheadHoldStartMs = 0L
            return ProcessResult(
                motionState = CourtMotionState(
                    isBodyFramed = false,
                    framingHint = "Step into camera view with your upper body visible",
                    pose = null,
                    isTouchFallback = false,
                    canHitNow = canHitNow,
                    isSmashWindowOpen = isSmashWindowOpen
                )
            )
        }

        val dominantWrist: JointPoint? = when (handedness) {
            Handedness.RIGHT -> pose.rightWrist ?: pose.leftWrist
            Handedness.LEFT -> pose.leftWrist ?: pose.rightWrist
        }
        val dominantShoulder: JointPoint? = when (handedness) {
            Handedness.RIGHT -> pose.rightShoulder ?: pose.leftShoulder
            Handedness.LEFT -> pose.leftShoulder ?: pose.rightShoulder
        }

        val ls = pose.leftShoulder
        val rs = pose.rightShoulder
        val bodyCenterX = when {
            ls != null && rs != null -> (ls.x + rs.x) * 0.5f
            dominantShoulder != null -> dominantShoulder.x
            else -> 0.5f
        }
        val shoulderSpan = if (ls != null && rs != null) {
            abs(rs.x - ls.x).coerceIn(0.10f, 0.45f)
        } else {
            0.20f
        }

        if (dominantWrist == null || dominantWrist.confidence < 0.35f || dominantShoulder == null) {
            overheadHoldStartMs = 0L
            return ProcessResult(
                motionState = CourtMotionState(
                    isBodyFramed = false,
                    framingHint = "Keep your swinging arm & shoulders inside the frame",
                    pose = pose,
                    isTouchFallback = false,
                    canHitNow = canHitNow,
                    isSmashWindowOpen = isSmashWindowOpen
                ),
                bodyCenterXNorm = bodyCenterX
            )
        }

        val now = pose.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        val fx = wristXFilter.filter(dominantWrist.x, now)
        val fy = wristYFilter.filter(dominantWrist.y, now)

        history.addLast(Sample(now, fx, fy))
        while (history.size > 8) {
            history.removeFirst()
        }

        var overheadTriggered = false
        var overheadProgress = 0f
        if (isPreServe) {
            val isRaised = fy < dominantShoulder.y - shoulderSpan * 0.45f
            if (isRaised) {
                if (overheadHoldStartMs == 0L) overheadHoldStartMs = now
                val heldMs = (now - overheadHoldStartMs).coerceAtLeast(0L)
                overheadProgress = (heldMs / 650f).coerceIn(0f, 1f)
                if (heldMs >= 650L && now >= cooldownUntilMs) {
                    overheadTriggered = true
                    overheadHoldStartMs = 0L
                    cooldownUntilMs = now + 500L
                }
            } else {
                overheadHoldStartMs = 0L
            }
        } else {
            overheadHoldStartMs = 0L
        }

        var detectedSwing: RacketSwingImpulse? = null
        var previewPower = 0f

        if (history.size >= 3 && now >= cooldownUntilMs) {
            val oldest = history.first()
            val newest = history.last()
            val dtSec = ((newest.timestampMs - oldest.timestampMs).coerceAtLeast(25L)) / 1000f
            val dx = newest.x - oldest.x
            val dy = newest.y - oldest.y

            // Normalize displacement by shoulder span so distance from camera doesn't break swing speed
            val vxNorm = (dx / shoulderSpan) / dtSec
            val vyNorm = (dy / shoulderSpan) / dtSec
            val speed = hypot(vxNorm, vyNorm) * swingSensitivity.coerceIn(0.6f, 1.8f)

            previewPower = (speed / 9.0f).coerceIn(0f, 1f)

            val swingThreshold = if (isPreServe) 4.2f else 3.4f
            if (speed >= swingThreshold) {
                val isWristAboveShoulder = oldest.y < dominantShoulder.y - shoulderSpan * 0.20f ||
                    newest.y < dominantShoulder.y - shoulderSpan * 0.25f

                val shotType = when {
                    isPreServe -> ShotType.SERVE
                    isWristAboveShoulder && (vyNorm > 1.2f || isSmashWindowOpen) -> ShotType.SMASH
                    vyNorm < -2.2f && speed < 6.2f -> ShotType.LOB_CLEAR
                    speed < 4.7f -> ShotType.DROP_SHOT
                    else -> {
                        val movingRight = dx > 0f
                        if (handedness == Handedness.RIGHT) {
                            if (movingRight) ShotType.BACKHAND else ShotType.FOREHAND
                        } else {
                            if (movingRight) ShotType.FOREHAND else ShotType.BACKHAND
                        }
                    }
                }

                // Aim cross-court or down-the-line based on horizontal wrist vector + body offset
                val aimX = ((-vxNorm * 0.14f) + ((bodyCenterX - 0.5f) * 0.9f)).coerceIn(-0.92f, 0.92f)
                val speedNorm = (0.45f + (speed - 3.4f) / 8.0f).coerceIn(0.45f, 1.0f)
                val slotHint = if (bodyCenterX <= 0.5f) 1 else 2

                detectedSwing = RacketSwingImpulse(
                    aimX = aimX,
                    speedNorm = speedNorm,
                    shotType = shotType,
                    isOverhead = isWristAboveShoulder,
                    playerSlotHint = slotHint
                )
                cooldownUntilMs = now + 380L
                history.clear()
            }
        }

        val hint = when {
            isPreServe -> "Swing arm or raise hand overhead to serve!"
            isSmashWindowOpen -> "SMASH CHANCE! Swing overhead!"
            canHitNow -> "Swing Forehand, Backhand, or Drop!"
            else -> "Ready stance • Track the incoming shot"
        }

        return ProcessResult(
            motionState = CourtMotionState(
                isBodyFramed = true,
                framingHint = hint,
                pose = pose,
                isTouchFallback = false,
                swingPowerPreview = previewPower,
                canHitNow = canHitNow,
                isSmashWindowOpen = isSmashWindowOpen,
                readyServeProgress = overheadProgress
            ),
            swing = detectedSwing,
            overheadServeReady = overheadTriggered,
            bodyCenterXNorm = bodyCenterX
        )
    }
}
