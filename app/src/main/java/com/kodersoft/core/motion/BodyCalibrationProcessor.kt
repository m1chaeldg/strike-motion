package com.kodersoft.core.motion

import com.kodersoft.core.model.BodyCalibration
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PoseSnapshot
import kotlin.math.abs
import kotlin.math.hypot

data class CalibrationLiveStatus(
    val hasHeadAndShoulders: Boolean = false,
    val hasArmsVisible: Boolean = false,
    val hasHipsVisible: Boolean = false,
    val hasLegsVisible: Boolean = false,
    val isDistanceGood: Boolean = false,
    val isSteady: Boolean = false,
    val captureProgress: Float = 0f,
    val detectedHand: Handedness = Handedness.RIGHT,
    val hintText: String = "Step 2–3 m back so your full body fits inside the frame",
    val completedCalibration: BodyCalibration? = null
) {
    val isFullBodyReady: Boolean
        get() = hasHeadAndShoulders && hasArmsVisible && hasHipsVisible && hasLegsVisible && isDistanceGood

    val isUpperBodyReady: Boolean
        get() = hasHeadAndShoulders && hasArmsVisible && hasHipsVisible && isDistanceGood
}

class BodyCalibrationProcessor(initialHand: Handedness = Handedness.RIGHT) {

    private var selectedHand: Handedness = initialHand
    private var steadyStartMs: Long = 0L
    private var prevCenterX: Float = 0.5f
    private var prevShoulderY: Float = 0.3f

    private val heightSamples = mutableListOf<Float>()
    private val shoulderSamples = mutableListOf<Float>()
    private val hipYSamples = mutableListOf<Float>()
    private val biometricSamples = mutableListOf<BiometricSample>()
    private var completed: BodyCalibration? = null

    fun setSelectedHand(hand: Handedness) {
        selectedHand = hand
    }

    fun reset() {
        steadyStartMs = 0L
        heightSamples.clear()
        shoulderSamples.clear()
        hipYSamples.clear()
        biometricSamples.clear()
        completed = null
    }

    fun processFrame(
        pose: PoseSnapshot?,
        allowUpperBodyOnly: Boolean = false,
        canCapture: Boolean = true
    ): CalibrationLiveStatus {
        completed?.let { saved ->
            return CalibrationLiveStatus(
                hasHeadAndShoulders = true,
                hasArmsVisible = true,
                hasHipsVisible = true,
                hasLegsVisible = saved.fullBodyCaptured,
                isDistanceGood = true,
                isSteady = true,
                captureProgress = 1f,
                detectedHand = saved.dominantHand,
                hintText = "Calibration locked in! You're ready to bowl.",
                completedCalibration = saved
            )
        }

        if (pose == null) {
            resetSamples()
            return CalibrationLiveStatus(
                detectedHand = selectedHand,
                hintText = "Step into the camera view (2–3 m away)"
            )
        }

        val nose = pose.nose?.takeIf { it.confidence > 0.45f }
        val ls = pose.leftShoulder?.takeIf { it.confidence > 0.45f }
        val rs = pose.rightShoulder?.takeIf { it.confidence > 0.45f }
        val lw = pose.leftWrist?.takeIf { it.confidence > 0.35f }
        val rw = pose.rightWrist?.takeIf { it.confidence > 0.35f }
        val lh = pose.leftHip?.takeIf { it.confidence > 0.40f }
        val rh = pose.rightHip?.takeIf { it.confidence > 0.40f }
        val lk = pose.leftKnee?.takeIf { it.confidence > 0.35f }
        val rk = pose.rightKnee?.takeIf { it.confidence > 0.35f }
        val la = pose.leftAnkle?.takeIf { it.confidence > 0.35f }
        val ra = pose.rightAnkle?.takeIf { it.confidence > 0.35f }

        val hasHeadAndShoulders = nose != null && ls != null && rs != null
        val hasArms = lw != null && rw != null
        val hasHips = lh != null && rh != null
        val hasAnkles = la != null && ra != null
        val hasKnees = lk != null && rk != null
        val hasLegs = hasAnkles || hasKnees

        if (!hasHeadAndShoulders) {
            resetSamples()
            return CalibrationLiveStatus(
                hasHeadAndShoulders = false,
                hasArmsVisible = hasArms,
                hasHipsVisible = hasHips,
                hasLegsVisible = hasLegs,
                detectedHand = selectedHand,
                hintText = "Center your head and shoulders inside the guide"
            )
        }

        val shoulderWidth = hypot(
            (rs!!.x - ls!!.x).toDouble(),
            (rs.y - ls.y).toDouble()
        ).toFloat().coerceAtLeast(0.06f)
        val centerX = (ls.x + rs.x) * 0.5f
        val shoulderY = (ls.y + rs.y) * 0.5f

        // Hands-free dominant hand selection: briefly raise one hand above shoulder height
        if (rw != null && lw != null) {
            val rightRaised = rw.y < rs.y - 0.05f && lw.y > ls.y + 0.03f
            val leftRaised = lw.y < ls.y - 0.05f && rw.y > rs.y + 0.03f
            if (rightRaised) selectedHand = Handedness.RIGHT
            else if (leftRaised) selectedHand = Handedness.LEFT
        }

        val isCentered = centerX in 0.20f..0.80f
        val isDistanceGood = shoulderWidth in 0.10f..0.46f && isCentered

        val movement = hypot(
            (centerX - prevCenterX).toDouble(),
            (shoulderY - prevShoulderY).toDouble()
        ).toFloat()
        prevCenterX = centerX
        prevShoulderY = shoulderY
        val isSteady = movement < 0.035f

        val framingReady = hasHeadAndShoulders && hasArms && hasHips && isDistanceGood &&
            (hasLegs || allowUpperBodyOnly)

        val hint = when {
            !isCentered && centerX < 0.20f -> "Step slightly right toward the center"
            !isCentered && centerX > 0.80f -> "Step slightly left toward the center"
            shoulderWidth > 0.46f -> "Step back a little (2–3 m from camera)"
            shoulderWidth < 0.10f -> "Step slightly closer to the camera"
            !hasHips -> "Tilt camera slightly down so your hips are visible"
            !hasLegs && !allowUpperBodyOnly -> "Step back until knees & feet appear (or tap Upper Body)"
            !hasArms -> "Keep both arms visible at your sides"
            !canCapture -> "Walk into position — countdown running..."
            !isSteady -> "Hold still for 1.5 seconds to measure your stance..."
            else -> "Measuring your height & stance..."
        }

        if (!framingReady || !canCapture || !isSteady) {
            if (!framingReady || !canCapture) {
                resetSamples()
            }
            return CalibrationLiveStatus(
                hasHeadAndShoulders = true,
                hasArmsVisible = hasArms,
                hasHipsVisible = hasHips,
                hasLegsVisible = hasLegs,
                isDistanceGood = isDistanceGood,
                isSteady = isSteady,
                captureProgress = 0f,
                detectedHand = selectedHand,
                hintText = hint
            )
        }

        val now = pose.timestampMs
        if (steadyStartMs == 0L) {
            steadyStartMs = now
        }

        val hipY = (lh!!.y + rh!!.y) * 0.5f
        val measuredHeight = when {
            hasAnkles -> (((la!!.y + ra!!.y) * 0.5f) - nose!!.y) * 1.08f
            hasKnees -> (((lk!!.y + rk!!.y) * 0.5f) - nose!!.y) * 1.42f
            else -> shoulderWidth * 4.2f
        }.coerceIn(0.32f, 0.96f)

        heightSamples.add(measuredHeight)
        shoulderSamples.add(shoulderWidth)
        hipYSamples.add(hipY)
        PlayerBiometricMatcher.extractSample(pose)?.let { biometricSamples.add(it) }

        val elapsed = (now - steadyStartMs).coerceAtLeast(0L)
        val progress = (elapsed / 1600f).coerceIn(0f, 1f)

        if (progress >= 1f && heightSamples.size >= 5) {
            val baseCal = if (biometricSamples.isNotEmpty()) {
                PlayerBiometricMatcher.buildCalibration(
                    samples = biometricSamples,
                    dominantHand = selectedHand,
                    fullBodyCaptured = hasLegs,
                    nowMs = now
                )
            } else {
                BodyCalibration(memorizedAtMs = now)
            }
            val cal = baseCal.copy(
                isCalibrated = true,
                bodyHeightNorm = median(heightSamples),
                shoulderWidthNorm = median(shoulderSamples),
                standingHipYNorm = median(hipYSamples),
                dominantHand = selectedHand,
                fullBodyCaptured = hasLegs
            )
            completed = cal
            return CalibrationLiveStatus(
                hasHeadAndShoulders = true,
                hasArmsVisible = true,
                hasHipsVisible = true,
                hasLegsVisible = hasLegs,
                isDistanceGood = true,
                isSteady = true,
                captureProgress = 1f,
                detectedHand = selectedHand,
                hintText = "Calibration locked in! Player profile memorized.",
                completedCalibration = cal
            )
        }

        return CalibrationLiveStatus(
            hasHeadAndShoulders = true,
            hasArmsVisible = true,
            hasHipsVisible = true,
            hasLegsVisible = hasLegs,
            isDistanceGood = true,
            isSteady = true,
            captureProgress = progress,
            detectedHand = selectedHand,
            hintText = hint
        )
    }

    private fun resetSamples() {
        steadyStartMs = 0L
        heightSamples.clear()
        shoulderSamples.clear()
        hipYSamples.clear()
        biometricSamples.clear()
    }

    private fun median(values: List<Float>): Float {
        if (values.isEmpty()) return 0f
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 0) (sorted[mid - 1] + sorted[mid]) * 0.5f else sorted[mid]
    }
}
