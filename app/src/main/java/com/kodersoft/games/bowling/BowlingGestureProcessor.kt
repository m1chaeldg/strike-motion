package com.kodersoft.games.bowling

import com.kodersoft.core.model.AssistConfig
import com.kodersoft.core.model.BodyCalibration
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.MotionTrackingState
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.ThrowImpulse
import com.kodersoft.core.model.TrackingPhase
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin
import com.kodersoft.core.motion.OneEuroFilter
import com.kodersoft.core.motion.applyDeadZone

class BowlingGestureProcessor {

    private data class WristSample(
        val timestampMs: Long,
        val x: Float,
        val y: Float,
        val spinAngle: Float
    )

    private val aimFilter = OneEuroFilter(minCutoff = 1.1f, beta = 0.05f, dCutoff = 1.0f)
    private val spinFilter = OneEuroFilter(minCutoff = 1.4f, beta = 0.07f, dCutoff = 1.0f)
    private val wristXFilter = OneEuroFilter(minCutoff = 1.8f, beta = 0.14f, dCutoff = 1.2f)
    private val wristYFilter = OneEuroFilter(minCutoff = 1.8f, beta = 0.14f, dCutoff = 1.2f)
    private val hipYFilter = OneEuroFilter(minCutoff = 1.0f, beta = 0.04f, dCutoff = 1.0f)

    private val wristHistory = ArrayDeque<WristSample>(16)
    private var smoothedAimMeters = 0f
    private var smoothedSpin = 0f

    // Tracking-loss grace buffer
    private var lastValidPose: PoseSnapshot? = null
    private var lastValidPoseMs = 0L

    private var readyPoseStartMs = 0L
    private var readyPoseLocked = false
    private var readyPoseJustLocked = false
    private var readyPoseLockedAtMs = 0L

    private var backswingActive = false
    private var backswingStartedMs = 0L
    private var peakBackswingDepth = 0f
    private var peakDownwardSpeed = 0f
    private var peakLungeRatio = 0f

    // Release forgiveness peak-wrist-speed window tracker
    private var peakUpwardSpeed = 0f
    private var peakUpwardSpeedMs = 0L
    private var peakUpwardVx = 0f

    private var cooldownUntilMs = 0L
    private var overheadHoldStartMs = 0L
    private var overheadTriggered = false

    fun resetForNextThrow(nowMs: Long = System.currentTimeMillis()) {
        backswingActive = false
        readyPoseStartMs = 0L
        readyPoseLocked = false
        readyPoseJustLocked = false
        peakBackswingDepth = 0f
        peakDownwardSpeed = 0f
        peakLungeRatio = 0f
        peakUpwardSpeed = 0f
        peakUpwardSpeedMs = 0L
        peakUpwardVx = 0f
        wristHistory.clear()
        wristXFilter.reset()
        wristYFilter.reset()
        cooldownUntilMs = nowMs + 380L
    }

    fun resetOverheadGesture() {
        overheadHoldStartMs = 0L
        overheadTriggered = false
    }

    data class ProcessOutput(
        val motionState: MotionTrackingState,
        val releasedThrow: ThrowImpulse? = null,
        val overheadConfirmed: Boolean = false,
        val readyPoseJustLocked: Boolean = false
    )

    fun processFrame(
        pose: PoseSnapshot?,
        handedness: Handedness,
        swingSensitivity: Float,
        spinSensitivity: Float,
        deadZoneRatio: Float,
        requireReadyPose: Boolean,
        lungeBoostEnabled: Boolean,
        calibration: BodyCalibration,
        canThrow: Boolean,
        allowOverheadAction: Boolean,
        handsFreeMode: Boolean,
        isTouchFallback: Boolean,
        assistConfig: AssistConfig = AssistConfig(),
        frameTimestampMs: Long = pose?.timestampMs ?: System.currentTimeMillis(),
        allowTrackingAndThrow: Boolean = true
    ): ProcessOutput {
        readyPoseJustLocked = false

        if (isTouchFallback) {
            return ProcessOutput(
                motionState = MotionTrackingState(
                    phase = TrackingPhase.TOUCH_MODE,
                    isBodyFramed = true,
                    isFullBodyVisible = true,
                    framingHint = "Drag to aim, swipe up to bowl",
                    pose = pose,
                    poseConfidence = 1f,
                    showLowConfidenceWarning = false,
                    aimOffsetMeters = smoothedAimMeters,
                    spinPreview = smoothedSpin,
                    isTouchFallback = true
                )
            )
        }

        // Evaluate whether the incoming pose has usable upper body + throwing arm
        val incomingHasValidCore = pose != null && hasCoreLandmarks(pose, handedness)
        val graceMs = assistConfig.effectiveTrackingGraceMs
        val effectivePose: PoseSnapshot?
        val isHoldingGracePose: Boolean

        if (incomingHasValidCore && pose != null) {
            lastValidPose = pose
            lastValidPoseMs = pose.timestampMs
            effectivePose = pose
            isHoldingGracePose = false
        } else if (lastValidPose != null && graceMs > 0L && (frameTimestampMs - lastValidPoseMs) in 0L..graceMs) {
            // Tracking-loss grace: hold last valid pose for up to 150 / 300 / 500 ms
            effectivePose = lastValidPose!!.copy(timestampMs = frameTimestampMs)
            isHoldingGracePose = true
        } else {
            effectivePose = null
            isHoldingGracePose = false
        }

        if (effectivePose == null) {
            overheadHoldStartMs = 0L
            readyPoseStartMs = 0L
            val hint = if (pose == null) {
                "Step into camera view (2–3 m away)"
            } else {
                "Keep shoulders & ${handedness.label.lowercase()} arm in view"
            }
            return ProcessOutput(
                motionState = MotionTrackingState(
                    phase = TrackingPhase.NO_POSE,
                    isBodyFramed = false,
                    isFullBodyVisible = false,
                    framingHint = hint,
                    pose = pose,
                    poseConfidence = 0f,
                    showLowConfidenceWarning = pose != null,
                    isHoldingGracePose = false,
                    aimOffsetMeters = smoothedAimMeters
                )
            )
        }

        val now = effectivePose.timestampMs
        val leftShoulder = effectivePose.leftShoulder!!
        val rightShoulder = effectivePose.rightShoulder!!
        val leftHip = effectivePose.leftHip
        val rightHip = effectivePose.rightHip
        val leftKnee = effectivePose.leftKnee
        val rightKnee = effectivePose.rightKnee
        val leftAnkle = effectivePose.leftAnkle
        val rightAnkle = effectivePose.rightAnkle

        val activeShoulder = if (handedness == Handedness.RIGHT) rightShoulder else leftShoulder
        val activeElbow = (if (handedness == Handedness.RIGHT) effectivePose.rightElbow else effectivePose.leftElbow)!!
        val activeWrist = (if (handedness == Handedness.RIGHT) effectivePose.rightWrist else effectivePose.leftWrist)!!
        val activeHip = if (handedness == Handedness.RIGHT) rightHip else leftHip
        val activeIndex = if (handedness == Handedness.RIGHT) effectivePose.rightIndex else effectivePose.leftIndex
        val activePinky = if (handedness == Handedness.RIGHT) effectivePose.rightPinky else effectivePose.leftPinky

        // Compute pose confidence for on-screen warning (< 0.5)
        val rawConfidence = if (isHoldingGracePose) {
            0.35f
        } else {
            val joints = listOf(leftShoulder, rightShoulder, activeElbow, activeWrist)
            (joints.minOf { it.confidence } * 0.55f + joints.map { it.confidence }.average().toFloat() * 0.45f)
                .coerceIn(0f, 1f)
        }
        val showLowConfidenceWarning = rawConfidence < 0.50f || isHoldingGracePose

        val hasHips = leftHip != null && rightHip != null &&
            leftHip.confidence > 0.40f && rightHip.confidence > 0.40f
        val hasAnkles = leftAnkle != null && rightAnkle != null &&
            leftAnkle.confidence > 0.35f && rightAnkle.confidence > 0.35f
        val hasKnees = leftKnee != null && rightKnee != null &&
            leftKnee.confidence > 0.35f && rightKnee.confidence > 0.35f
        val isFullBodyVisible = hasHips && (hasAnkles || hasKnees) &&
            effectivePose.nose != null && effectivePose.nose.confidence > 0.40f

        val torsoCenterX = (leftShoulder.x + rightShoulder.x) * 0.5f
        val shoulderWidth = hypot(
            (rightShoulder.x - leftShoulder.x).toDouble(),
            (rightShoulder.y - leftShoulder.y).toDouble()
        ).toFloat().coerceAtLeast(0.08f)

        val liveBodyHeight = estimateBodyHeight(effectivePose, shoulderWidth)
        val effectiveBodyHeight = if (calibration.isCalibrated && calibration.bodyHeightNorm > 0.25f) {
            calibration.bodyHeightNorm
        } else {
            liveBodyHeight
        }.coerceIn(0.32f, 0.96f)

        val rawHipY = when {
            activeHip != null && activeHip.confidence > 0.38f -> activeHip.y
            hasHips -> (leftHip!!.y + rightHip!!.y) * 0.5f
            else -> activeShoulder.y + shoulderWidth * 1.48f
        }
        val filteredHipY = hipYFilter.filter(rawHipY, now)
        val hipLineY = filteredHipY

        val footLineX = when {
            hasAnkles -> (leftAnkle!!.x + rightAnkle!!.x) * 0.5f
            hasHips -> (leftHip!!.x + rightHip!!.x) * 0.5f
            else -> torsoCenterX
        }
        val bodyLateralAim = ((footLineX - 0.5f) / 0.28f).coerceIn(-1f, 1f)

        val filteredWristX = wristXFilter.filter(activeWrist.x, now)
        val filteredWristY = wristYFilter.filter(activeWrist.y, now)

        val armYawRaw = ((filteredWristX - activeShoulder.x) / (shoulderWidth * 1.15f)).coerceIn(-0.85f, 0.85f)
        val blendedAimRaw = (bodyLateralAim * 0.78f + armYawRaw * 0.22f).coerceIn(-1f, 1f)
        val filteredAim = aimFilter.filter(blendedAimRaw, now)
        val maxAimM = BowlingPhysicsEngine.BUMPER_RAIL_X * 0.96f // ~0.40 m
        smoothedAimMeters = (applyDeadZone(filteredAim, deadZoneRatio) * maxAimM).coerceIn(-maxAimM, maxAimM)

        val isWellFramed = torsoCenterX in 0.12f..0.88f && shoulderWidth <= 0.65f

        // Hands-free overhead hold action
        var overheadProgress = 0f
        var overheadConfirmed = false
        val nose = effectivePose.nose
        if (allowTrackingAndThrow && allowOverheadAction && handsFreeMode && nose != null) {
            val isHandRaised = filteredWristY < nose.y - 0.04f
            if (isHandRaised) {
                if (overheadHoldStartMs == 0L) overheadHoldStartMs = now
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

        // Spin estimation with One-Euro filter, dead zone & Spin Damping assist (0.5 / 0.8 / 1.0)
        val handCenter = computeHandCenter(activeIndex, activePinky)
        val rawWristSpin = if (handCenter != null) {
            val forearmAngle = atan2(
                (filteredWristY - activeElbow.y).toDouble(),
                (filteredWristX - activeElbow.x).toDouble()
            )
            val handAngle = atan2(
                (handCenter.y - filteredWristY).toDouble(),
                (handCenter.x - filteredWristX).toDouble()
            )
            val delta = normalizeAngle(handAngle - forearmAngle)
            (sin(delta).toFloat() * 1.45f * spinSensitivity).coerceIn(-1f, 1f)
        } else {
            val relX = ((filteredWristX - activeElbow.x) / shoulderWidth).coerceIn(-1f, 1f)
            (relX * 0.65f * spinSensitivity).coerceIn(-1f, 1f)
        }
        val filteredSpin = spinFilter.filter(rawWristSpin, now)
        val spinScale = assistConfig.effectiveSpinScale
        smoothedSpin = (applyDeadZone(filteredSpin, deadZoneRatio) * spinScale).coerceIn(-1f, 1f)

        wristHistory.addLast(WristSample(now, filteredWristX, filteredWristY, smoothedSpin))
        while (wristHistory.size > 12) {
            wristHistory.removeFirst()
        }

        val (vxBodyPerSec, vyBodyPerSec) = computeWristVelocityByBodyHeight(effectiveBodyHeight)

        val currentLungeRatio = if (lungeBoostEnabled) {
            computeLungeRatio(
                pose = effectivePose,
                filteredHipY = filteredHipY,
                effectiveBodyHeight = effectiveBodyHeight,
                shoulderWidth = shoulderWidth,
                calibration = calibration
            )
        } else 0f
        val lungeActiveNow = currentLungeRatio > 0.35f

        val wristToHipDistY = abs(filteredWristY - hipLineY) / effectiveBodyHeight
        val wristToHipDistX = if (activeHip != null && activeHip.confidence > 0.35f) {
            abs(filteredWristX - activeHip.x) / shoulderWidth
        } else {
            abs(filteredWristX - activeShoulder.x) / shoulderWidth
        }
        val isWristNearHip = wristToHipDistY < 0.16f && wristToHipDistX < 1.35f
        val wristSpeedMag = hypot(vxBodyPerSec.toDouble(), vyBodyPerSec.toDouble()).toFloat()

        val wristDropHeightRatio = (filteredWristY - activeShoulder.y) / effectiveBodyHeight
        val wristPastHipLine = filteredWristY <= hipLineY + effectiveBodyHeight * 0.05f

        var releasedThrow: ThrowImpulse? = null
        val inCooldown = now < cooldownUntilMs
        val effectiveCanThrow = canThrow && allowTrackingAndThrow

        if (effectiveCanThrow && !inCooldown && isWellFramed) {
            if (requireReadyPose && !readyPoseLocked && !backswingActive) {
                if (isWristNearHip && wristSpeedMag < 0.95f) {
                    if (readyPoseStartMs == 0L) readyPoseStartMs = now
                    if (now - readyPoseStartMs >= 500L) {
                        readyPoseLocked = true
                        readyPoseJustLocked = true
                        readyPoseLockedAtMs = now
                    }
                } else {
                    readyPoseStartMs = 0L
                }
            } else if (readyPoseLocked && !backswingActive && now - readyPoseLockedAtMs > 9000L) {
                readyPoseLocked = false
                readyPoseStartMs = 0L
            }

            val armedForBackswing = !requireReadyPose || readyPoseLocked

            if (armedForBackswing) {
                val depthTrigger = (0.20f / swingSensitivity).coerceIn(0.13f, 0.28f)
                val releaseVelTrigger = (0.46f / swingSensitivity).coerceIn(0.28f, 0.72f)
                val releaseWindowMs = assistConfig.effectiveReleaseWindowMs

                if (!backswingActive) {
                    val isLowBackswing = wristDropHeightRatio > depthTrigger ||
                        filteredWristY > hipLineY + effectiveBodyHeight * 0.03f
                    val movingDown = vyBodyPerSec > 0.18f
                    if (isLowBackswing && (movingDown || wristDropHeightRatio > depthTrigger + 0.06f)) {
                        backswingActive = true
                        backswingStartedMs = now
                        peakBackswingDepth = wristDropHeightRatio
                        peakDownwardSpeed = vyBodyPerSec.coerceAtLeast(0f)
                        peakLungeRatio = currentLungeRatio
                        peakUpwardSpeed = 0f
                        peakUpwardSpeedMs = 0L
                        peakUpwardVx = 0f
                    }
                } else {
                    peakBackswingDepth = maxOf(peakBackswingDepth, wristDropHeightRatio)
                    peakDownwardSpeed = maxOf(peakDownwardSpeed, vyBodyPerSec)
                    peakLungeRatio = maxOf(peakLungeRatio, currentLungeRatio)

                    val upwardSpeed = -vyBodyPerSec
                    if (upwardSpeed > peakUpwardSpeed) {
                        peakUpwardSpeed = upwardSpeed
                        peakUpwardSpeedMs = now
                        peakUpwardVx = vxBodyPerSec
                    }

                    if (now - backswingStartedMs > 3500L) {
                        backswingActive = false
                        peakBackswingDepth = 0f
                        peakLungeRatio = 0f
                        peakUpwardSpeed = 0f
                        peakUpwardSpeedMs = 0L
                    } else {
                        val wristRising = wristDropHeightRatio < (peakBackswingDepth - 0.04f) || wristPastHipLine
                        val directRelease = upwardSpeed >= releaseVelTrigger && wristRising
                        // Release forgiveness: accept release within ±(150/80/40 ms) around peak wrist speed
                        val forgivenRelease = peakUpwardSpeed >= (releaseVelTrigger * 0.85f) &&
                            peakUpwardSpeedMs > 0L &&
                            (now - peakUpwardSpeedMs) in 0L..releaseWindowMs &&
                            wristRising

                        if (directRelease || forgivenRelease) {
                            val effectiveUpward = maxOf(upwardSpeed, peakUpwardSpeed)
                            val effectiveVx = if (forgivenRelease && !directRelease) peakUpwardVx else vxBodyPerSec
                            val combinedEffort = (
                                effectiveUpward * 1.15f +
                                    peakDownwardSpeed * 0.35f +
                                    (peakBackswingDepth - 0.14f).coerceAtLeast(0f) * 1.1f
                                ) * swingSensitivity

                            val lungeBoostPct = if (lungeBoostEnabled && peakLungeRatio > 0.35f) {
                                (10 + (peakLungeRatio * 8f).toInt()).coerceIn(10, 18)
                            } else {
                                0
                            }
                            val boostMultiplier = 1f + (lungeBoostPct / 100f)
                            // Ball speed in [4.0, 9.0] m/s, anything below 4 m/s clamped up to 4.0 m/s
                            val speedMps = ((3.4f + combinedEffort * 1.65f) * boostMultiplier)
                                .coerceIn(BowlingPhysicsEngine.MIN_SPEED_MPS, BowlingPhysicsEngine.MAX_SPEED_MPS)

                            val flickSpin = applyDeadZone(
                                (effectiveVx * 0.78f * spinSensitivity).coerceIn(-1f, 1f),
                                deadZoneRatio * 0.8f
                            ) * 0.75f
                            val dampedSpin = ((smoothedSpin * 0.55f + flickSpin * 0.65f * spinScale))
                                .coerceIn(-1f, 1f)
                            val launchAngle = (effectiveVx * 0.055f + armYawRaw * 0.032f).coerceIn(-0.11f, 0.11f)

                            releasedThrow = ThrowImpulse(
                                aimOffsetMeters = smoothedAimMeters,
                                launchAngleRad = launchAngle,
                                speedMps = speedMps,
                                spinNormalized = dampedSpin,
                                lungeBoostPercent = lungeBoostPct
                            )

                            backswingActive = false
                            readyPoseLocked = false
                            readyPoseStartMs = 0L
                            peakBackswingDepth = 0f
                            peakLungeRatio = 0f
                            peakUpwardSpeed = 0f
                            peakUpwardSpeedMs = 0L
                            cooldownUntilMs = now + 1500L
                        }
                    }
                }
            }
        } else if (!effectiveCanThrow) {
            backswingActive = false
            readyPoseStartMs = 0L
            readyPoseLocked = false
            peakBackswingDepth = 0f
            peakLungeRatio = 0f
            peakUpwardSpeed = 0f
            peakUpwardSpeedMs = 0L
        }

        val readyProgress = when {
            !requireReadyPose || readyPoseLocked || backswingActive -> 1f
            readyPoseStartMs > 0L -> ((now - readyPoseStartMs) / 500f).coerceIn(0f, 1f)
            else -> 0f
        }

        val chargePower = if (backswingActive) {
            ((peakBackswingDepth - 0.12f) / 0.28f).coerceIn(0.20f, 1f)
        } else {
            0f
        }

        val currentPhase = when {
            releasedThrow != null || inCooldown -> TrackingPhase.RELEASED
            backswingActive -> TrackingPhase.BACKSWING
            requireReadyPose && readyPoseLocked -> TrackingPhase.READY_POSE
            else -> TrackingPhase.AIMING
        }

        val dynamicHint = when {
            isHoldingGracePose -> "Tracking low — holding last pose"
            showLowConfidenceWarning -> "Low pose confidence — improve lighting or step back"
            torsoCenterX < 0.16f -> "Step slightly right into the lane"
            torsoCenterX > 0.84f -> "Step slightly left into the lane"
            shoulderWidth > 0.58f -> "Step back a little for full arm swing"
            currentPhase == TrackingPhase.BACKSWING && lungeActiveNow -> "SLIDE BOOST primed! Swing forward!"
            currentPhase == TrackingPhase.BACKSWING -> "Swing forward past hip to release!"
            currentPhase == TrackingPhase.READY_POSE -> "Ready locked! Swing back & through"
            requireReadyPose && readyProgress > 0.05f -> "Hold steady near hip..."
            requireReadyPose -> "Hold throwing hand near hip (0.5s) to ready"
            else -> "Aim by stepping & swing arm through!"
        }

        return ProcessOutput(
            motionState = MotionTrackingState(
                phase = currentPhase,
                isBodyFramed = isWellFramed,
                isFullBodyVisible = isFullBodyVisible,
                framingHint = dynamicHint,
                pose = effectivePose,
                poseConfidence = rawConfidence,
                showLowConfidenceWarning = showLowConfidenceWarning,
                isHoldingGracePose = isHoldingGracePose,
                aimOffsetMeters = smoothedAimMeters,
                chargePower = chargePower,
                spinPreview = smoothedSpin,
                readyPoseProgress = readyProgress,
                isLungeBoostActive = lungeActiveNow || (releasedThrow?.lungeBoostPercent ?: 0) > 0,
                lastLungeBoostPercent = releasedThrow?.lungeBoostPercent ?: 0,
                lastSpeedMps = releasedThrow?.speedMps ?: 0f,
                overheadHoldProgress = overheadProgress,
                isTouchFallback = false
            ),
            releasedThrow = releasedThrow,
            overheadConfirmed = overheadConfirmed,
            readyPoseJustLocked = readyPoseJustLocked
        )
    }

    private fun hasCoreLandmarks(pose: PoseSnapshot, handedness: Handedness): Boolean {
        val ls = pose.leftShoulder
        val rs = pose.rightShoulder
        val activeShoulder = if (handedness == Handedness.RIGHT) rs else ls
        val activeElbow = if (handedness == Handedness.RIGHT) pose.rightElbow else pose.leftElbow
        val activeWrist = if (handedness == Handedness.RIGHT) pose.rightWrist else pose.leftWrist

        val hasShoulders = ls != null && rs != null && ls.confidence > 0.35f && rs.confidence > 0.35f
        val hasArm = activeShoulder != null && activeElbow != null && activeWrist != null &&
            activeShoulder.confidence > 0.35f && activeWrist.confidence > 0.30f
        return hasShoulders && hasArm
    }

    private fun estimateBodyHeight(pose: PoseSnapshot, shoulderWidth: Float): Float {
        val topY = pose.nose?.takeIf { it.confidence > 0.4f }?.y
            ?: pose.leftShoulder?.y?.let { it - shoulderWidth * 0.45f }
            ?: return shoulderWidth * 4.2f

        val leftAnkle = pose.leftAnkle?.takeIf { it.confidence > 0.35f }
        val rightAnkle = pose.rightAnkle?.takeIf { it.confidence > 0.35f }
        if (leftAnkle != null && rightAnkle != null) {
            val ankleY = (leftAnkle.y + rightAnkle.y) * 0.5f
            val fullH = (ankleY - topY) * 1.08f
            if (fullH > 0.25f) return fullH
        }

        val leftKnee = pose.leftKnee?.takeIf { it.confidence > 0.35f }
        val rightKnee = pose.rightKnee?.takeIf { it.confidence > 0.35f }
        if (leftKnee != null && rightKnee != null) {
            val kneeY = (leftKnee.y + rightKnee.y) * 0.5f
            val estH = (kneeY - topY) * 1.42f
            if (estH > 0.25f) return estH
        }

        return (shoulderWidth * 4.2f).coerceIn(0.35f, 0.92f)
    }

    private fun computeLungeRatio(
        pose: PoseSnapshot,
        filteredHipY: Float,
        effectiveBodyHeight: Float,
        shoulderWidth: Float,
        calibration: BodyCalibration
    ): Float {
        var score = 0f
        if (calibration.isCalibrated && calibration.standingHipYNorm > 0.1f) {
            val hipDrop = (filteredHipY - calibration.standingHipYNorm) / effectiveBodyHeight
            if (hipDrop > 0.045f) {
                score = maxOf(score, ((hipDrop - 0.045f) / 0.08f).coerceIn(0f, 1f))
            }
        }
        val lk = pose.leftKnee?.takeIf { it.confidence > 0.35f }
        val rk = pose.rightKnee?.takeIf { it.confidence > 0.35f }
        val lh = pose.leftHip?.takeIf { it.confidence > 0.35f }
        val rh = pose.rightHip?.takeIf { it.confidence > 0.35f }
        if (lk != null && rk != null && lh != null && rh != null) {
            val kneeSpread = abs(lk.x - rk.x) / shoulderWidth
            val thighDrop = (((lk.y + rk.y) * 0.5f) - ((lh.y + rh.y) * 0.5f)) / effectiveBodyHeight
            if (kneeSpread > 1.08f) {
                score = maxOf(score, ((kneeSpread - 1.08f) / 0.55f).coerceIn(0f, 1f))
            }
            if (thighDrop < 0.155f) {
                score = maxOf(score, ((0.155f - thighDrop) / 0.065f).coerceIn(0f, 1f))
            }
        }
        return score.coerceIn(0f, 1f)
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

    private fun computeWristVelocityByBodyHeight(bodyHeight: Float): Pair<Float, Float> {
        if (wristHistory.size < 3) return 0f to 0f
        val newest = wristHistory.last()
        val targetTime = newest.timestampMs - 90L
        val baseline = wristHistory.minByOrNull { abs(it.timestampMs - targetTime) } ?: wristHistory.first()
        val dtSec = ((newest.timestampMs - baseline.timestampMs).coerceAtLeast(16L)) / 1000f
        val vx = ((newest.x - baseline.x) / bodyHeight) / dtSec
        val vy = ((newest.y - baseline.y) / bodyHeight) / dtSec
        return vx to vy
    }

    private fun normalizeAngle(angleRad: Double): Double {
        var a = angleRad
        while (a > Math.PI) a -= 2.0 * Math.PI
        while (a < -Math.PI) a += 2.0 * Math.PI
        return a
    }
}
