package com.kodersoft.motion

import com.kodersoft.model.JointPoint
import com.kodersoft.model.PoseSnapshot
import com.kodersoft.model.PreferredFoot
import com.kodersoft.model.SoccerKickImpulse
import com.kodersoft.model.SoccerMotionState
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Real-time lower-body pose tracker for Soccer Penalty Shootout using ML Kit ankle & knee landmarks.
 *
 * Capabilities:
 * - Tracks left/right ankles and knees smoothed via OneEuroFilter.
 * - Real-time lateral aim steering from hip stance + kicking foot angle.
 * - Detects leg wind-up (knee lift / ankle cock) and rapid forward/upward kick snap.
 * - Derives shot loft (ground skimmer vs top-bin), shot power (including POWER KICK > 0.82),
 *   and lateral curl spin from foot whip.
 * - Falls back gracefully to knee-only kick detection if ankles momentarily leave the bottom frame.
 */
class SoccerGestureProcessor {

    private data class LegSample(
        val timestampMs: Long,
        val ankleX: Float,
        val ankleY: Float,
        val kneeX: Float,
        val kneeY: Float,
        val hipX: Float,
        val hipY: Float
    )

    private val leftAnkleXFilter = OneEuroFilter(minCutoff = 2.0f, beta = 0.18f, dCutoff = 1.2f)
    private val leftAnkleYFilter = OneEuroFilter(minCutoff = 2.0f, beta = 0.18f, dCutoff = 1.2f)
    private val rightAnkleXFilter = OneEuroFilter(minCutoff = 2.0f, beta = 0.18f, dCutoff = 1.2f)
    private val rightAnkleYFilter = OneEuroFilter(minCutoff = 2.0f, beta = 0.18f, dCutoff = 1.2f)

    private val leftKneeXFilter = OneEuroFilter(minCutoff = 1.8f, beta = 0.14f, dCutoff = 1.2f)
    private val leftKneeYFilter = OneEuroFilter(minCutoff = 1.8f, beta = 0.14f, dCutoff = 1.2f)
    private val rightKneeXFilter = OneEuroFilter(minCutoff = 1.8f, beta = 0.14f, dCutoff = 1.2f)
    private val rightKneeYFilter = OneEuroFilter(minCutoff = 1.8f, beta = 0.14f, dCutoff = 1.2f)

    private val aimFilter = OneEuroFilter(minCutoff = 1.4f, beta = 0.08f, dCutoff = 1.0f)
    private val loftFilter = OneEuroFilter(minCutoff = 1.4f, beta = 0.08f, dCutoff = 1.0f)

    private val leftHistory = ArrayDeque<LegSample>(12)
    private val rightHistory = ArrayDeque<LegSample>(12)

    private var cooldownUntilMs = 0L
    private var overheadHoldStartMs = 0L
    private var overheadTriggered = false

    private var baselineLeftAnkleY = 0f
    private var baselineRightAnkleY = 0f
    private var baselineSamples = 0

    data class ProcessResult(
        val motionState: SoccerMotionState,
        val kick: SoccerKickImpulse? = null,
        val overheadConfirmed: Boolean = false
    )

    fun reset(nowMs: Long = System.currentTimeMillis()) {
        leftHistory.clear()
        rightHistory.clear()
        leftAnkleXFilter.reset()
        leftAnkleYFilter.reset()
        rightAnkleXFilter.reset()
        rightAnkleYFilter.reset()
        leftKneeXFilter.reset()
        leftKneeYFilter.reset()
        rightKneeXFilter.reset()
        rightKneeYFilter.reset()
        aimFilter.reset()
        loftFilter.reset()
        cooldownUntilMs = nowMs + 420L
        overheadHoldStartMs = 0L
        overheadTriggered = false
        baselineLeftAnkleY = 0f
        baselineRightAnkleY = 0f
        baselineSamples = 0
    }

    fun resetForNextKick(nowMs: Long = System.currentTimeMillis()) {
        leftHistory.clear()
        rightHistory.clear()
        cooldownUntilMs = nowMs + 550L
    }

    fun processFrame(
        pose: PoseSnapshot?,
        preferredFoot: PreferredFoot,
        swingSensitivity: Float,
        canKickNow: Boolean,
        allowOverheadAction: Boolean,
        handsFreeMode: Boolean,
        isTouchFallback: Boolean
    ): ProcessResult {
        if (isTouchFallback) {
            return ProcessResult(
                motionState = SoccerMotionState(
                    isBodyFramed = true,
                    isLowerBodyVisible = true,
                    framingHint = "Drag & flick on the pitch to shoot!",
                    pose = null,
                    isTouchFallback = true
                )
            )
        }

        if (pose == null) {
            overheadHoldStartMs = 0L
            return ProcessResult(
                motionState = SoccerMotionState(
                    isBodyFramed = false,
                    isLowerBodyVisible = false,
                    framingHint = "Step 2–3 m back so your legs & ankles appear",
                    pose = null,
                    isTouchFallback = false
                )
            )
        }

        val now = pose.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        val lHip = pose.leftHip?.takeIf { it.confidence >= 0.32f }
        val rHip = pose.rightHip?.takeIf { it.confidence >= 0.32f }
        val lKnee = pose.leftKnee?.takeIf { it.confidence >= 0.30f }
        val rKnee = pose.rightKnee?.takeIf { it.confidence >= 0.30f }
        val lAnkle = pose.leftAnkle?.takeIf { it.confidence >= 0.28f }
        val rAnkle = pose.rightAnkle?.takeIf { it.confidence >= 0.28f }

        val hasHips = lHip != null || rHip != null
        val hasKnees = lKnee != null || rKnee != null
        val hasAnkles = lAnkle != null || rAnkle != null

        if (!hasHips || !hasKnees) {
            overheadHoldStartMs = 0L
            return ProcessResult(
                motionState = SoccerMotionState(
                    isBodyFramed = false,
                    isLowerBodyVisible = false,
                    framingHint = "Tilt phone slightly down so your hips, knees & ankles are visible",
                    pose = pose,
                    isTouchFallback = false
                )
            )
        }

        val hipCenterX = when {
            lHip != null && rHip != null -> (lHip.x + rHip.x) * 0.5f
            lHip != null -> lHip.x
            else -> rHip!!.x
        }
        val hipCenterY = when {
            lHip != null && rHip != null -> (lHip.y + rHip.y) * 0.5f
            lHip != null -> lHip.y
            else -> rHip!!.y
        }

        val shoulderSpan = if (pose.leftShoulder != null && pose.rightShoulder != null) {
            abs(pose.rightShoulder.x - pose.leftShoulder.x).coerceIn(0.09f, 0.45f)
        } else 0.20f

        val hipSpan = if (lHip != null && rHip != null) {
            abs(rHip.x - lHip.x).coerceIn(0.07f, 0.35f)
        } else shoulderSpan * 0.72f

        val legScale = computeLegScale(lHip, rHip, lKnee, rKnee, lAnkle, rAnkle, shoulderSpan)

        // Overhead gesture for hands-free rematch / action
        var overheadProgress = 0f
        var overheadConfirmed = false
        val nose = pose.nose
        val raisedWrist = listOfNotNull(pose.leftWrist, pose.rightWrist)
            .firstOrNull { it.confidence > 0.35f && nose != null && it.y < nose.y - 0.04f }
        if (allowOverheadAction && handsFreeMode && raisedWrist != null) {
            if (overheadHoldStartMs == 0L) overheadHoldStartMs = now
            val held = (now - overheadHoldStartMs).coerceAtLeast(0L)
            overheadProgress = (held / 1300f).coerceIn(0f, 1f)
            if (overheadProgress >= 1f && !overheadTriggered) {
                overheadTriggered = true
                overheadConfirmed = true
            }
        } else {
            overheadHoldStartMs = 0L
            overheadTriggered = false
        }

        // Filter left & right leg joints
        val fLAnkle = lAnkle?.let {
            JointPoint(leftAnkleXFilter.filter(it.x, now), leftAnkleYFilter.filter(it.y, now), it.confidence)
        }
        val fRAnkle = rAnkle?.let {
            JointPoint(rightAnkleXFilter.filter(it.x, now), rightAnkleYFilter.filter(it.y, now), it.confidence)
        }
        val fLKnee = lKnee?.let {
            JointPoint(leftKneeXFilter.filter(it.x, now), leftKneeYFilter.filter(it.y, now), it.confidence)
        }
        val fRKnee = rKnee?.let {
            JointPoint(rightKneeXFilter.filter(it.x, now), rightKneeYFilter.filter(it.y, now), it.confidence)
        }

        // Update resting ankle baseline when standing relatively still
        if (canKickNow && fLAnkle != null && fRAnkle != null && baselineSamples < 18) {
            val weight = 1f / (baselineSamples + 1)
            baselineLeftAnkleY = if (baselineSamples == 0) fLAnkle.y else baselineLeftAnkleY * (1f - weight) + fLAnkle.y * weight
            baselineRightAnkleY = if (baselineSamples == 0) fRAnkle.y else baselineRightAnkleY * (1f - weight) + fRAnkle.y * weight
            baselineSamples++
        }

        if (fLKnee != null) {
            val refAnkle = fLAnkle ?: fLKnee
            val refHip = lHip ?: JointPoint(hipCenterX - hipSpan * 0.5f, hipCenterY, 0.8f)
            leftHistory.addLast(
                LegSample(now, refAnkle.x, refAnkle.y, fLKnee.x, fLKnee.y, refHip.x, refHip.y)
            )
            while (leftHistory.size > 10) leftHistory.removeFirst()
        }
        if (fRKnee != null) {
            val refAnkle = fRAnkle ?: fRKnee
            val refHip = rHip ?: JointPoint(hipCenterX + hipSpan * 0.5f, hipCenterY, 0.8f)
            rightHistory.addLast(
                LegSample(now, refAnkle.x, refAnkle.y, fRKnee.x, fRKnee.y, refHip.x, refHip.y)
            )
            while (rightHistory.size > 10) rightHistory.removeFirst()
        }

        val leftEval = evaluateLeg(
            history = leftHistory,
            hasAnkle = fLAnkle != null,
            baselineAnkleY = baselineLeftAnkleY,
            legScale = legScale,
            sensitivity = swingSensitivity
        )
        val rightEval = evaluateLeg(
            history = rightHistory,
            hasAnkle = fRAnkle != null,
            baselineAnkleY = baselineRightAnkleY,
            legScale = legScale,
            sensitivity = swingSensitivity
        )

        val chosenFoot: PreferredFoot = when (preferredFoot) {
            PreferredFoot.RIGHT -> if (rightHistory.isNotEmpty()) PreferredFoot.RIGHT else PreferredFoot.LEFT
            PreferredFoot.LEFT -> if (leftHistory.isNotEmpty()) PreferredFoot.LEFT else PreferredFoot.RIGHT
            PreferredFoot.AUTO -> {
                if (rightEval.speed >= leftEval.speed) PreferredFoot.RIGHT else PreferredFoot.LEFT
            }
        }
        val activeEval = if (chosenFoot == PreferredFoot.RIGHT) rightEval else leftEval
        val activeAnkle = if (chosenFoot == PreferredFoot.RIGHT) fRAnkle else fLAnkle
        val activeKnee = if (chosenFoot == PreferredFoot.RIGHT) fRKnee else fLKnee
        val activeHip = if (chosenFoot == PreferredFoot.RIGHT) (rHip ?: lHip) else (lHip ?: rHip)

        // Real-time aim steering:
        // Moving your stance laterally + swinging/angling your kicking ankle steers across the goal [-0.95..0.95]
        val stanceAim = ((hipCenterX - 0.5f) / 0.24f).coerceIn(-0.75f, 0.75f)
        val footLateral = if (activeAnkle != null && activeHip != null) {
            ((activeAnkle.x - activeHip.x) / (legScale * 0.55f)).coerceIn(-0.65f, 0.65f)
        } else if (activeKnee != null && activeHip != null) {
            ((activeKnee.x - activeHip.x) / (legScale * 0.55f)).coerceIn(-0.55f, 0.55f)
        } else 0f

        val rawAim = (stanceAim * 0.72f + footLateral * 0.48f).coerceIn(-0.96f, 0.96f)
        val smoothedAim = aimFilter.filter(rawAim, now).coerceIn(-0.96f, 0.96f)

        val rawLoft = (0.35f + activeEval.kneeLiftRatio * 0.55f).coerceIn(0.18f, 0.92f)
        val smoothedLoft = loftFilter.filter(rawLoft, now).coerceIn(0.18f, 0.92f)

        val windup = maxOf(activeEval.kneeLiftRatio, (activeEval.speed / 4.2f).coerceIn(0f, 1f))
        val previewPower = (activeEval.speed / 5.4f).coerceIn(0f, 1f)

        // Kick Trigger Detection
        var detectedKick: SoccerKickImpulse? = null
        val kickThreshold = (2.85f / swingSensitivity.coerceIn(0.6f, 1.8f)).coerceIn(1.75f, 4.2f)

        if (canKickNow && now >= cooldownUntilMs && activeEval.sampleCount >= 3) {
            val isKickTriggered = activeEval.upwardOrSnapSpeed >= kickThreshold &&
                (activeEval.ankleLifted || activeEval.kneeLiftRatio > 0.22f || activeEval.speed > kickThreshold * 1.18f)

            if (isKickTriggered) {
                val speedFactor = ((activeEval.speed - kickThreshold * 0.75f) / 3.8f + 0.50f)
                    .coerceIn(0.48f, 1.0f)

                // Lateral foot whip steers & curls the ball
                val whipAim = (smoothedAim + activeEval.vxNorm * 0.20f).coerceIn(-1.08f, 1.08f)
                val curl = (activeEval.vxNorm * 0.42f).coerceIn(-1.0f, 1.0f)
                val kickLoft = (0.24f + activeEval.upwardFraction * 0.44f + activeEval.kneeLiftRatio * 0.34f)
                    .coerceIn(0.14f, 0.98f)

                detectedKick = SoccerKickImpulse(
                    aimX = whipAim,
                    loftNorm = kickLoft,
                    powerNorm = speedFactor,
                    curlSpin = curl,
                    kickingFoot = chosenFoot
                )
                cooldownUntilMs = now + 950L
                leftHistory.clear()
                rightHistory.clear()
            }
        }

        val usingKneeFallback = !hasAnkles && hasKnees
        val hint = when {
            !canKickNow -> "Watch the shot!"
            usingKneeFallback -> "Knee tracking active — lift & snap your knee to kick!"
            windup > 0.45f -> "Leg loaded! Snap foot toward the goal!"
            else -> "Step to aim • Swing foot forward & up to kick!"
        }

        return ProcessResult(
            motionState = SoccerMotionState(
                isBodyFramed = true,
                isLowerBodyVisible = hasAnkles || hasKnees,
                isUsingKneeFallback = usingKneeFallback,
                framingHint = hint,
                pose = pose,
                isTouchFallback = false,
                detectedFoot = chosenFoot,
                liveAimX = smoothedAim,
                liveLoftNorm = smoothedLoft,
                windupProgress = windup,
                kickPowerPreview = previewPower,
                kneeLiftRatio = activeEval.kneeLiftRatio,
                ankleSpeedNorm = (activeEval.speed / 5.4f).coerceIn(0f, 1f),
                overheadHoldProgress = overheadProgress
            ),
            kick = detectedKick,
            overheadConfirmed = overheadConfirmed
        )
    }

    private data class LegEval(
        val sampleCount: Int = 0,
        val speed: Float = 0f,
        val upwardOrSnapSpeed: Float = 0f,
        val vxNorm: Float = 0f,
        val upwardFraction: Float = 0f,
        val kneeLiftRatio: Float = 0f,
        val ankleLifted: Boolean = false
    )

    private fun evaluateLeg(
        history: ArrayDeque<LegSample>,
        hasAnkle: Boolean,
        baselineAnkleY: Float,
        legScale: Float,
        sensitivity: Float
    ): LegEval {
        if (history.size < 3) return LegEval(sampleCount = history.size)
        val newest = history.last()
        val targetBaselineMs = newest.timestampMs - 110L
        val baseline = history.minByOrNull { abs(it.timestampMs - targetBaselineMs) } ?: history.first()
        val dtSec = ((newest.timestampMs - baseline.timestampMs).coerceAtLeast(20L)) / 1000f

        // Use ankle displacement when available; blend/fallback to knee displacement
        val dxAnkle = (newest.ankleX - baseline.ankleX) / legScale
        val dyAnkle = (newest.ankleY - baseline.ankleY) / legScale
        val dxKnee = (newest.kneeX - baseline.kneeX) / legScale
        val dyKnee = (newest.kneeY - baseline.kneeY) / legScale

        val vx = if (hasAnkle) dxAnkle / dtSec else (dxKnee * 1.35f) / dtSec
        val vy = if (hasAnkle) dyAnkle / dtSec else (dyKnee * 1.35f) / dtSec

        val sens = sensitivity.coerceIn(0.6f, 1.8f)
        val mag = hypot(vx, vy) * sens
        // Upward motion in screen coordinates has negative vy; also allow fast lateral sweep kick
        val upwardSpeed = (-vy).coerceAtLeast(0f) * sens
        val snapScore = maxOf(upwardSpeed * 1.15f, mag * 0.85f)

        // Knee lift: how close knee Y is to hip Y compared to full leg scale
        val kneeToHipDist = (newest.kneeY - newest.hipY) / legScale
        val kneeLiftRatio = ((0.56f - kneeToHipDist) / 0.30f).coerceIn(0f, 1f)

        val ankleLifted = if (hasAnkle && baselineAnkleY > 0.2f) {
            (baselineAnkleY - newest.ankleY) / legScale > 0.08f
        } else {
            upwardSpeed > 1.2f
        }

        val upwardFrac = if (mag > 0.05f) (upwardSpeed / mag).coerceIn(0f, 1f) else 0f

        return LegEval(
            sampleCount = history.size,
            speed = mag,
            upwardOrSnapSpeed = snapScore,
            vxNorm = vx,
            upwardFraction = upwardFrac,
            kneeLiftRatio = kneeLiftRatio,
            ankleLifted = ankleLifted
        )
    }

    private fun computeLegScale(
        lHip: JointPoint?,
        rHip: JointPoint?,
        lKnee: JointPoint?,
        rKnee: JointPoint?,
        lAnkle: JointPoint?,
        rAnkle: JointPoint?,
        shoulderSpan: Float
    ): Float {
        val leftLen = if (lHip != null && lAnkle != null) abs(lAnkle.y - lHip.y) else 0f
        val rightLen = if (rHip != null && rAnkle != null) abs(rAnkle.y - rHip.y) else 0f
        val bestFull = maxOf(leftLen, rightLen)
        if (bestFull > 0.16f) return bestFull.coerceIn(0.18f, 0.70f)

        val leftThigh = if (lHip != null && lKnee != null) abs(lKnee.y - lHip.y) else 0f
        val rightThigh = if (rHip != null && rKnee != null) abs(rKnee.y - rHip.y) else 0f
        val bestThigh = maxOf(leftThigh, rightThigh)
        if (bestThigh > 0.09f) return (bestThigh * 1.95f).coerceIn(0.18f, 0.70f)

        return (shoulderSpan * 1.85f).coerceIn(0.18f, 0.65f)
    }
}
