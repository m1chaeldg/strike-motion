package com.kodersoft.motion

import com.kodersoft.model.CourtMotionState
import com.kodersoft.model.CourtSport
import com.kodersoft.model.Handedness
import com.kodersoft.model.JointPoint
import com.kodersoft.model.PoseSnapshot
import com.kodersoft.model.RacketSwingImpulse
import com.kodersoft.model.ShotSpinType
import com.kodersoft.model.ShotType
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

/**
 * Tracks live ML Kit [PoseSnapshot] joints for Tennis and Badminton racket swings:
 * - Peak wrist-whip speed across recent frames so fast forearm acceleration drives shot pace
 * - Vertical swing plane extraction: low-to-high upward brush -> Topspin, high-to-low chop -> Slice,
 *   level drive -> Flat, overhead downward snap -> Smash/Serve
 * - Forehand vs Backhand lateral sweep detection across the torso
 * - Cooldown gating so a follow-through never double-triggers a swing
 */
class RacketGestureProcessor {

    private data class Sample(
        val timestampMs: Long,
        val x: Float,
        val y: Float
    )

    private val wristXFilter = OneEuroFilter(minCutoff = 2.2f, beta = 0.22f, dCutoff = 1.4f)
    private val wristYFilter = OneEuroFilter(minCutoff = 2.2f, beta = 0.22f, dCutoff = 1.4f)
    private val history = ArrayDeque<Sample>(10)

    private var cooldownUntilMs = 0L
    private var overheadHoldStartMs = 0L

    data class ProcessResult(
        val motionState: CourtMotionState,
        val swing: RacketSwingImpulse? = null,
        val overheadServeReady: Boolean = false,
        val overheadConfirmed: Boolean = false,
        val exitHomeConfirmed: Boolean = false,
        val bodyCenterXNorm: Float = 0.5f
    )

    private val postGameTracker = PostGameGestureTracker(holdDurationMs = 1300L)

    fun reset() {
        history.clear()
        wristXFilter.reset()
        wristYFilter.reset()
        cooldownUntilMs = 0L
        overheadHoldStartMs = 0L
        postGameTracker.reset()
    }

    fun processFrame(
        pose: PoseSnapshot?,
        handedness: Handedness,
        swingSensitivity: Float,
        canHitNow: Boolean,
        isSmashWindowOpen: Boolean,
        isPreServe: Boolean,
        isTouchFallback: Boolean,
        zoneCenterX: Float = 0.5f,
        zoneScaleX: Float = 1.0f,
        sport: CourtSport = CourtSport.TENNIS,
        allowOverheadAction: Boolean = false,
        allowExitHomeGesture: Boolean = false,
        handsFreeMode: Boolean = true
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
            postGameTracker.reset()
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
            val whipAnchor = history.elementAt(max(0, history.size - 3))

            val dtAllSec = ((newest.timestampMs - oldest.timestampMs).coerceAtLeast(25L)) / 1000f
            val dtWhipSec = ((newest.timestampMs - whipAnchor.timestampMs).coerceAtLeast(20L)) / 1000f
            val dxAll = newest.x - oldest.x
            val dyAll = newest.y - oldest.y
            val dxWhip = newest.x - whipAnchor.x
            val dyWhip = newest.y - whipAnchor.y

            val sens = swingSensitivity.coerceIn(0.6f, 1.8f)

            // Blend peak recent wrist-whip velocity with full stroke sweep
            val vxAllNorm = (dxAll / shoulderSpan) / dtAllSec
            val vyAllNorm = (dyAll / shoulderSpan) / dtAllSec
            val vxWhipNorm = (dxWhip / shoulderSpan) / dtWhipSec
            val vyWhipNorm = (dyWhip / shoulderSpan) / dtWhipSec

            val vxEff = vxWhipNorm * 0.65f + vxAllNorm * 0.35f
            val vyEff = vyWhipNorm * 0.65f + vyAllNorm * 0.35f
            val speedAll = hypot(vxAllNorm, vyAllNorm) * sens
            val speedWhip = hypot(vxWhipNorm, vyWhipNorm) * sens
            val speed = (speedWhip * 0.65f + speedAll * 0.35f)

            previewPower = (speed / 9.5f).coerceIn(0f, 1f)

            val isBadminton = sport == CourtSport.BADMINTON
            val swingThreshold = when {
                isPreServe -> if (isBadminton) 3.4f else 4.2f
                isBadminton -> 3.0f
                else -> 3.3f
            }
            if (speed >= swingThreshold) {
                val isWristAboveShoulder = oldest.y < dominantShoulder.y - shoulderSpan * 0.20f ||
                    newest.y < dominantShoulder.y - shoulderSpan * 0.25f
                val lateralDirection = if (abs(dxWhip) > 0.008f) dxWhip else dxAll

                val shotType: ShotType
                val spinY: Float
                val spinType: ShotSpinType

                if (isBadminton) {
                    val isOverheadFastSmash = !isPreServe && isWristAboveShoulder &&
                        ((vyEff > 0.95f && speed >= 5.1f) || (isSmashWindowOpen && speed >= 4.4f))
                    val isOverheadSoftDrop = !isPreServe && isWristAboveShoulder &&
                        !isOverheadFastSmash && speed < 5.1f
                    val isHighClear = !isPreServe && !isWristAboveShoulder && vyEff < -1.55f
                    val isNetDrop = !isPreServe && !isOverheadFastSmash && !isHighClear &&
                        (isOverheadSoftDrop || speed < 4.55f || (vyEff > 1.05f && speed < 6.0f))

                    shotType = when {
                        isPreServe -> ShotType.SERVE
                        isOverheadFastSmash -> ShotType.SMASH
                        isHighClear -> ShotType.LOB_CLEAR
                        isNetDrop -> ShotType.DROP_SHOT
                        else -> {
                            val movingRight = lateralDirection > 0f
                            if (handedness == Handedness.RIGHT) {
                                if (movingRight) ShotType.BACKHAND else ShotType.FOREHAND
                            } else {
                                if (movingRight) ShotType.FOREHAND else ShotType.BACKHAND
                            }
                        }
                    }

                    // For Badminton, spinY encodes shuttle tumble/slice feel:
                    // negative = slicing net/hairpin tumble; positive = deep lift/flick energy
                    val spinPair = when (shotType) {
                        ShotType.SERVE -> {
                            if (speed >= 5.4f || vyEff < -2.2f) {
                                0.35f to ShotSpinType.TOPSPIN // High/flick serve
                            } else {
                                -0.35f to ShotSpinType.SLICE // Low short serve
                            }
                        }
                        ShotType.SMASH -> 0.15f to ShotSpinType.FLAT
                        ShotType.LOB_CLEAR -> 0.32f to ShotSpinType.TOPSPIN
                        ShotType.DROP_SHOT -> -0.68f to ShotSpinType.SLICE
                        else -> (-vyEff * 0.12f).coerceIn(-0.25f, 0.25f) to ShotSpinType.FLAT
                    }
                    spinY = spinPair.first
                    spinType = spinPair.second
                } else {
                    // Camera y increases downward: vyEff < 0 is low-to-high upward brush (Topspin)
                    val isHighLob = !isPreServe && !isWristAboveShoulder &&
                        vyEff < -2.35f && speed < 5.6f && abs(vxEff) < 1.8f
                    val isOverheadSmash = !isPreServe && isWristAboveShoulder &&
                        (vyEff > 1.15f || isSmashWindowOpen)
                    val isDropShot = !isPreServe && !isOverheadSmash && !isHighLob && speed < 4.65f

                    shotType = when {
                        isPreServe -> ShotType.SERVE
                        isOverheadSmash -> ShotType.SMASH
                        isHighLob -> ShotType.LOB_CLEAR
                        isDropShot -> ShotType.DROP_SHOT
                        else -> {
                            val movingRight = lateralDirection > 0f
                            if (handedness == Handedness.RIGHT) {
                                if (movingRight) ShotType.BACKHAND else ShotType.FOREHAND
                            } else {
                                if (movingRight) ShotType.FOREHAND else ShotType.BACKHAND
                            }
                        }
                    }

                    // Derive spinY (-1 slice .. +1 topspin) and ShotSpinType from vertical swing plane
                    val spinPair = when (shotType) {
                        ShotType.SERVE -> {
                            if (abs(vxEff) > 2.2f) {
                                val kick = (0.32f + abs(vxEff) * 0.05f).coerceIn(0.32f, 0.72f)
                                kick to ShotSpinType.KICK
                            } else {
                                0.18f to ShotSpinType.FLAT
                            }
                        }
                        ShotType.SMASH -> 0.16f to ShotSpinType.FLAT
                        ShotType.LOB_CLEAR -> 0.28f to ShotSpinType.TOPSPIN
                        ShotType.DROP_SHOT -> -0.62f to ShotSpinType.SLICE
                        else -> when {
                            // Low-to-high upward brush -> Topspin
                            vyEff < -0.95f -> {
                                val topspinAmount = ((-vyEff - 0.45f) / 4.0f).coerceIn(0.35f, 1.0f)
                                topspinAmount to ShotSpinType.TOPSPIN
                            }
                            // High-to-low chop -> Slice / Backspin
                            vyEff > 0.90f -> {
                                val sliceAmount = (-((vyEff - 0.45f) / 3.8f)).coerceIn(-0.92f, -0.35f)
                                sliceAmount to ShotSpinType.SLICE
                            }
                            // Level drive -> Flat with subtle tilt
                            else -> {
                                (-vyEff * 0.14f).coerceIn(-0.22f, 0.22f) to ShotSpinType.FLAT
                            }
                        }
                    }
                    spinY = spinPair.first
                    spinType = spinPair.second
                }

                // Aim cross-court or down-the-line based on horizontal wrist vector + zone-relative body offset
                val relBodyOffset = ((bodyCenterX - zoneCenterX) / zoneScaleX.coerceAtLeast(0.2f))
                    .coerceIn(-0.5f, 0.5f)
                val aimX = ((-vxEff * 0.13f) + (relBodyOffset * 0.88f)).coerceIn(-0.92f, 0.92f)
                val speedNorm = (0.42f + (speed - swingThreshold) / 7.5f).coerceIn(0.42f, 1.14f)
                val slotHint = if (zoneCenterX < 0.5f) 1 else if (zoneCenterX > 0.5f) 2 else if (bodyCenterX <= 0.5f) 1 else 2

                detectedSwing = RacketSwingImpulse(
                    aimX = aimX,
                    speedNorm = speedNorm,
                    shotType = shotType,
                    isOverhead = isWristAboveShoulder,
                    playerSlotHint = slotHint,
                    spinY = spinY,
                    spinType = spinType
                )
                cooldownUntilMs = now + if (isBadminton) 340L else 380L
                history.clear()
            }
        }

        val hint = when {
            isPreServe -> "Swing arm or raise hand overhead to serve!"
            isSmashWindowOpen -> "SMASH CHANCE! Swing overhead!"
            canHitNow -> "Swing Forehand, Backhand, or Drop!"
            else -> "Ready stance • Track the incoming shot"
        }

        val postGame = postGameTracker.update(
            pose = pose,
            nowMs = now,
            allowOverhead = allowOverheadAction && !isPreServe,
            allowExitHome = allowExitHomeGesture && !isPreServe,
            handsFreeMode = handsFreeMode
        )

        return ProcessResult(
            motionState = CourtMotionState(
                isBodyFramed = true,
                framingHint = hint,
                pose = pose,
                isTouchFallback = false,
                swingPowerPreview = previewPower,
                canHitNow = canHitNow,
                isSmashWindowOpen = isSmashWindowOpen,
                readyServeProgress = overheadProgress,
                overheadHoldProgress = postGame.overheadProgress,
                exitHomeHoldProgress = postGame.exitHomeProgress
            ),
            swing = detectedSwing,
            overheadServeReady = overheadTriggered,
            overheadConfirmed = postGame.overheadConfirmed,
            exitHomeConfirmed = postGame.exitHomeConfirmed,
            bodyCenterXNorm = bodyCenterX
        )
    }
}
