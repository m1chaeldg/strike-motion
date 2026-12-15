package com.kodersoft.motion

import com.kodersoft.model.Handedness
import com.kodersoft.model.JointPoint
import com.kodersoft.model.MotionTrackingState
import com.kodersoft.model.PoseSnapshot
import com.kodersoft.model.ThrowImpulse
import com.kodersoft.model.TrackingPhase
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin

class BowlingGestureProcessor {

    private data class WristSample(
        val timestampMs: Long,
        val x: Float,
        val y: Float,
        val spinAngle: Float
    )

    private val wristHistory = ArrayDeque<WristSample>(12)
    private var smoothedAimOffset = 0f
    private var smoothedSpin = 0f
    private var backswingActive = false
    private var backswingStartedMs = 0L
    private var peakBackswingDepth = 0f
    private var peakDownwardSpeed = 0f
    private var cooldownUntilMs = 0L
    private var overheadHoldStartMs = 0L
    private var overheadTriggered = false

    fun resetForNextThrow(nowMs: Long = System.currentTimeMillis()) {
        backswingActive = false
        peakBackswingDepth = 0f
        peakDownwardSpeed = 0f
        wristHistory.clear()
        cooldownUntilMs = nowMs + 350L
    }

    fun resetOverheadGesture() {
        overheadHoldStartMs = 0L
        overheadTriggered = false
    }

    data class ProcessOutput(
        val motionState: MotionTrackingState,
        val releasedThrow: ThrowImpulse? = null,
        val overheadConfirmed: Boolean = false
    )

    fun processFrame(
        pose: PoseSnapshot?,
        handedness: Handedness,
        swingSensitivity: Float,
        spinSensitivity: Float,
        canThrow: Boolean,
        allowOverheadAction: Boolean,
        handsFreeMode: Boolean,
        isTouchFallback: Boolean
    ): ProcessOutput {
        if (isTouchFallback) {
            return ProcessOutput(
                motionState = MotionTrackingState(
                    phase = TrackingPhase.TOUCH_MODE,
                    isBodyFramed = true,
                    framingHint = "Drag to aim, swipe up to bowl",
                    pose = pose,
                    aimOffset = smoothedAimOffset,
                    spinPreview = smoothedSpin,
                    isTouchFallback = true
                )
            )
        }

        if (pose == null) {
            overheadHoldStartMs = 0L
            return ProcessOutput(
                motionState = MotionTrackingState(
                    phase = TrackingPhase.NO_POSE,
                    isBodyFramed = false,
                    framingHint = "Step into the camera view (6-8 ft from TV)",
                    pose = null,
                    aimOffset = smoothedAimOffset
                )
            )
        }

        val now = pose.timestampMs
        val leftShoulder = pose.leftShoulder
        val rightShoulder = pose.rightShoulder

        val activeShoulder = if (handedness == Handedness.RIGHT) rightShoulder else leftShoulder
        val activeElbow = if (handedness == Handedness.RIGHT) pose.rightElbow else pose.leftElbow
        val activeWrist = if (handedness == Handedness.RIGHT) pose.rightWrist else pose.leftWrist
        val activeIndex = if (handedness == Handedness.RIGHT) pose.rightIndex else pose.leftIndex
        val activePinky = if (handedness == Handedness.RIGHT) pose.rightPinky else pose.leftPinky

        val hasShoulders = leftShoulder != null && rightShoulder != null &&
            leftShoulder.confidence > 0.45f && rightShoulder.confidence > 0.45f
        val hasArm = activeShoulder != null && activeElbow != null && activeWrist != null &&
            activeShoulder.confidence > 0.45f && activeWrist.confidence > 0.35f

        if (!hasShoulders || !hasArm) {
            overheadHoldStartMs = 0L
            val hint = when {
                !hasShoulders -> "Step back so your upper body is visible"
                else -> "Keep your ${handedness.label.lowercase()} arm inside the frame"
            }
            return ProcessOutput(
                motionState = MotionTrackingState(
                    phase = TrackingPhase.NO_POSE,
                    isBodyFramed = false,
                    framingHint = hint,
                    pose = pose,
                    aimOffset = smoothedAimOffset
                )
            )
        }

        val torsoCenterX = (leftShoulder!!.x + rightShoulder!!.x) * 0.5f
        val shoulderWidth = hypot(
            (rightShoulder.x - leftShoulder.x).toDouble(),
            (rightShoulder.y - leftShoulder.y).toDouble()
        ).toFloat().coerceAtLeast(0.08f)

        val framingHint = when {
            torsoCenterX < 0.16f -> "Step slightly right into the lane"
            torsoCenterX > 0.84f -> "Step slightly left into the lane"
            shoulderWidth > 0.58f -> "Step back a little for full arm swing"
            else -> "Locked on! Swing arm back & through"
        }
        val isWellFramed = torsoCenterX in 0.12f..0.88f && shoulderWidth <= 0.65f

        val rawAim = ((torsoCenterX - 0.5f) / 0.28f).coerceIn(-0.82f, 0.82f)
        smoothedAimOffset += (rawAim - smoothedAimOffset) * 0.24f

        var overheadProgress = 0f
        var overheadConfirmed = false
        val nose = pose.nose
        if (allowOverheadAction && handsFreeMode && nose != null && activeWrist != null) {
            val isHandRaised = activeWrist.y < nose.y - 0.04f
            if (isHandRaised) {
                if (overheadHoldStartMs == 0L) {
                    overheadHoldStartMs = now
                }
                val heldMs = (now - overheadHoldStartMs).coerceAtLeast(0L)
                overheadProgress = (heldMs / 1350f).coerceIn(0f, 1f)
                if (overheadProgress >= 1f && !overheadTriggered) {
                    overheadTriggered = true
                    overheadConfirmed = true
                }
            } else {
                overheadHoldStartMs = 0L
                overheadTriggered = false
            }
        } else {
            overheadHoldStartMs = 0L
        }

        val handCenter = computeHandCenter(activeIndex, activePinky)
        val rawWristSpin = if (handCenter != null && activeElbow != null && activeWrist != null) {
            val forearmAngle = atan2(
                (activeWrist.y - activeElbow.y).toDouble(),
                (activeWrist.x - activeElbow.x).toDouble()
            )
            val handAngle = atan2(
                (handCenter.y - activeWrist.y).toDouble(),
                (handCenter.x - activeWrist.x).toDouble()
            )
            val delta = normalizeAngle(handAngle - forearmAngle)
            (sin(delta).toFloat() * 1.45f * spinSensitivity).coerceIn(-1f, 1f)
        } else {
            val relX = ((activeWrist!!.x - activeElbow!!.x) / shoulderWidth).coerceIn(-1f, 1f)
            (relX * 0.65f * spinSensitivity).coerceIn(-1f, 1f)
        }
        smoothedSpin += (rawWristSpin - smoothedSpin) * 0.28f

        wristHistory.addLast(WristSample(now, activeWrist!!.x, activeWrist.y, smoothedSpin))
        while (wristHistory.size > 8) {
            wristHistory.removeFirst()
        }

        val velocities = computeWristVelocity(shoulderWidth)
        val vxNorm = velocities.first
        val vyNorm = velocities.second

        val wristDropRatio = (activeWrist.y - activeShoulder!!.y) / shoulderWidth

        var releasedThrow: ThrowImpulse? = null
        val inCooldown = now < cooldownUntilMs

        if (canThrow && !inCooldown && isWellFramed) {
            val depthTrigger = (0.78f / swingSensitivity).coerceIn(0.48f, 1.15f)
            val releaseVelTrigger = (1.95f / swingSensitivity).coerceIn(1.15f, 3.0f)

            if (!backswingActive) {
                val isLowArm = wristDropRatio > depthTrigger
                val movingDown = vyNorm > 0.65f
                if (isLowArm && (movingDown || wristDropRatio > depthTrigger + 0.22f)) {
                    backswingActive = true
                    backswingStartedMs = now
                    peakBackswingDepth = wristDropRatio
                    peakDownwardSpeed = vyNorm.coerceAtLeast(0f)
                }
            } else {
                peakBackswingDepth = maxOf(peakBackswingDepth, wristDropRatio)
                peakDownwardSpeed = maxOf(peakDownwardSpeed, vyNorm)

                if (now - backswingStartedMs > 3500L) {
                    backswingActive = false
                    peakBackswingDepth = 0f
                } else {
                    val upwardSpeed = -vyNorm
                    val wristRising = wristDropRatio < (peakBackswingDepth - 0.16f)
                    if (upwardSpeed >= releaseVelTrigger && wristRising) {
                        val combinedEffort = (upwardSpeed * 0.68f + peakDownwardSpeed * 0.22f + (peakBackswingDepth - 0.6f).coerceAtLeast(0f) * 0.45f) * swingSensitivity
                        val speedMph = (10.5f + combinedEffort * 3.1f).coerceIn(10.0f, 22.5f)
                        val flickSpin = (vxNorm * 0.26f * spinSensitivity).coerceIn(-0.75f, 0.75f)
                        val totalSpin = (smoothedSpin * 0.55f + flickSpin * 0.65f).coerceIn(-1f, 1f)
                        val launchAngle = (vxNorm * 0.022f).coerceIn(-0.11f, 0.11f)

                        releasedThrow = ThrowImpulse(
                            aimOffset = smoothedAimOffset,
                            launchAngleRad = launchAngle,
                            speedMph = speedMph,
                            spinNormalized = totalSpin
                        )

                        backswingActive = false
                        peakBackswingDepth = 0f
                        cooldownUntilMs = now + 1500L
                    }
                }
            }
        } else if (!canThrow) {
            backswingActive = false
            peakBackswingDepth = 0f
        }

        val chargePower = if (backswingActive) {
            ((peakBackswingDepth - 0.45f) / 1.1f).coerceIn(0.18f, 1f)
        } else {
            0f
        }

        val currentPhase = when {
            releasedThrow != null || inCooldown -> TrackingPhase.RELEASED
            backswingActive -> TrackingPhase.BACKSWING
            else -> TrackingPhase.AIMING
        }

        return ProcessOutput(
            motionState = MotionTrackingState(
                phase = currentPhase,
                isBodyFramed = isWellFramed,
                framingHint = if (backswingActive) "Swing forward to release!" else framingHint,
                pose = pose,
                aimOffset = smoothedAimOffset,
                chargePower = chargePower,
                spinPreview = smoothedSpin,
                lastSpeedMph = releasedThrow?.speedMph ?: 0f,
                overheadHoldProgress = overheadProgress,
                isTouchFallback = false
            ),
            releasedThrow = releasedThrow,
            overheadConfirmed = overheadConfirmed
        )
    }

    private fun computeHandCenter(index: JointPoint?, pinky: JointPoint?): JointPoint? {
        return when {
            index != null && pinky != null && index.confidence > 0.35f && pinky.confidence > 0.35f ->
                JointPoint(
                    x = (index.x + pinky.x) * 0.5f,
                    y = (index.y + pinky.y) * 0.5f,
                    confidence = minOf(index.confidence, pinky.confidence)
                )
            index != null && index.confidence > 0.4f -> index
            pinky != null && pinky.confidence > 0.4f -> pinky
            else -> null
        }
    }

    private fun computeWristVelocity(shoulderWidth: Float): Pair<Float, Float> {
        if (wristHistory.size < 3) return 0f to 0f
        val newest = wristHistory.last()
        val targetTime = newest.timestampMs - 90L
        val baseline = wristHistory.minByOrNull { abs(it.timestampMs - targetTime) } ?: wristHistory.first()
        val dtSec = ((newest.timestampMs - baseline.timestampMs).coerceAtLeast(16L)) / 1000f
        val vx = ((newest.x - baseline.x) / shoulderWidth) / dtSec
        val vy = ((newest.y - baseline.y) / shoulderWidth) / dtSec
        return vx to vy
    }

    private fun normalizeAngle(angleRad: Double): Double {
        var a = angleRad
        while (a > Math.PI) a -= 2.0 * Math.PI
        while (a < -Math.PI) a += 2.0 * Math.PI
        return a
    }
}
