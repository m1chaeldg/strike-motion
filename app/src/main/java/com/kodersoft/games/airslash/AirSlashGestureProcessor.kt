package com.kodersoft.games.airslash

import com.kodersoft.games.airslash.AirSlashBodyCalibration
import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

data class AirSlashProcessedPose(
    val timestampMs: Long,
    val leftWristNorm: JointPoint? = null,
    val rightWristNorm: JointPoint? = null,
    val leftWristPrevNorm: JointPoint? = null,
    val rightWristPrevNorm: JointPoint? = null,
    val leftVxSw: Float = 0f,
    val leftVySw: Float = 0f,
    val rightVxSw: Float = 0f,
    val rightVySw: Float = 0f,
    val leftSpeedSw: Float = 0f,
    val rightSpeedSw: Float = 0f,
    val headCenterNorm: JointPoint? = null,
    val shoulderSpanNorm: Float = 0.24f
)

/**
 * Upper-body pose normalizer & velocity tracker for AirSlash.
 *
 * - Applies One-Euro filters with higher `beta` on wrists (fast slashes) than shoulders/head.
 * - Calibrates a body-relative 4x3 playspace scaled to shoulder width (SW) and 0.85 * arm reach
 *   during a 2-second ready pose.
 * - Computes distance-invariant wrist velocity in SW/s and 1-frame velocity extrapolation
 *   (~22 ms) during high-speed swings to offset camera + inference latency.
 */
class AirSlashGestureProcessor {

    private val wristFilters = mutableMapOf<String, Pair<OneEuroFilter, OneEuroFilter>>()
    private val bodyFilters = mutableMapOf<String, Pair<OneEuroFilter, OneEuroFilter>>()

    private var calibration = AirSlashBodyCalibration()
    private var steadyStartMs: Long = 0L
    private var prevChestX: Float = 0.5f
    private var prevChestY: Float = 0.44f
    private val swSamples = mutableListOf<Float>()
    private val chestXSamples = mutableListOf<Float>()
    private val chestYSamples = mutableListOf<Float>()
    private val reachSamples = mutableListOf<Float>()

    private var prevLeftRaw: JointPoint? = null
    private var prevRightRaw: JointPoint? = null
    private var prevLeftNorm: JointPoint? = null
    private var prevRightNorm: JointPoint? = null
    private var prevTimestampMs: Long = 0L

    fun reset() {
        wristFilters.clear()
        bodyFilters.clear()
        calibration = AirSlashBodyCalibration()
        steadyStartMs = 0L
        swSamples.clear()
        chestXSamples.clear()
        chestYSamples.clear()
        reachSamples.clear()
        prevLeftRaw = null
        prevRightRaw = null
        prevLeftNorm = null
        prevRightNorm = null
        prevTimestampMs = 0L
    }

    fun skipCalibration() {
        calibration = calibration.copy(
            isCalibrated = true,
            progress = 1f,
            hintText = "Ready! Slice & catch to the beat."
        )
    }

    fun getCalibration(): AirSlashBodyCalibration = calibration

    fun processCalibrationFrame(pose: PoseSnapshot?): AirSlashBodyCalibration {
        if (calibration.isCalibrated) return calibration
        if (pose == null) {
            steadyStartMs = 0L
            swSamples.clear()
            chestXSamples.clear()
            chestYSamples.clear()
            reachSamples.clear()
            calibration = calibration.copy(
                progress = 0f,
                hintText = "Step into camera view so shoulders & hands are visible"
            )
            return calibration
        }

        val ls = pose.leftShoulder?.takeIf { it.confidence > 0.35f }
        val rs = pose.rightShoulder?.takeIf { it.confidence > 0.35f }
        val lw = pose.leftWrist?.takeIf { it.confidence > 0.30f }
        val rw = pose.rightWrist?.takeIf { it.confidence > 0.30f }

        if (ls == null || rs == null || (lw == null && rw == null)) {
            steadyStartMs = 0L
            calibration = calibration.copy(
                progress = 0f,
                hintText = "Show both shoulders and at least one hand"
            )
            return calibration
        }

        val sw = hypot((ls.x - rs.x).toDouble(), (ls.y - rs.y).toDouble()).toFloat()
        val chestX = (ls.x + rs.x) * 0.5f
        val chestY = (ls.y + rs.y) * 0.5f + sw * 0.35f

        if (sw < 0.08f) {
            steadyStartMs = 0L
            calibration = calibration.copy(
                progress = 0f,
                hintText = "Step a bit closer to the camera"
            )
            return calibration
        }

        val motionDelta = hypot((chestX - prevChestX).toDouble(), (chestY - prevChestY).toDouble()).toFloat()
        prevChestX = chestX
        prevChestY = chestY

        if (motionDelta > 0.035f) {
            steadyStartMs = pose.timestampMs
            swSamples.clear()
            chestXSamples.clear()
            chestYSamples.clear()
            reachSamples.clear()
            calibration = calibration.copy(
                progress = 0f,
                hintText = "Hold steady for 2 seconds to calibrate reach..."
            )
            return calibration
        }

        if (steadyStartMs == 0L) steadyStartMs = pose.timestampMs
        val elapsedMs = (pose.timestampMs - steadyStartMs).coerceAtLeast(0L)

        swSamples.add(sw)
        chestXSamples.add(chestX)
        chestYSamples.add(chestY)
        val estReach = listOfNotNull(
            lw?.let { hypot((it.x - ls.x).toDouble(), (it.y - ls.y).toDouble()).toFloat() },
            rw?.let { hypot((it.x - rs.x).toDouble(), (it.y - rs.y).toDouble()).toFloat() }
        ).maxOrNull() ?: (sw * 1.45f)
        reachSamples.add(max(estReach, sw * 1.35f))

        val progress = (elapsedMs / 2000f).coerceIn(0f, 1f)
        if (progress >= 1f && swSamples.size >= 5) {
            val avgSw = swSamples.average().toFloat().coerceIn(0.12f, 0.45f)
            val avgCx = chestXSamples.average().toFloat().coerceIn(0.25f, 0.75f)
            val avgCy = chestYSamples.average().toFloat().coerceIn(0.25f, 0.72f)
            val avgReach = (reachSamples.average().toFloat() * 0.85f).coerceIn(avgSw * 1.15f, 0.48f)
            calibration = AirSlashBodyCalibration(
                isCalibrated = true,
                progress = 1f,
                shoulderWidthNorm = avgSw,
                chestCenterX = avgCx,
                chestCenterY = avgCy,
                armReachNorm = avgReach,
                hintText = "Calibrated! Get ready..."
            )
        } else {
            calibration = calibration.copy(
                progress = progress,
                hintText = "Hold steady... ${(progress * 100).toInt()}%"
            )
        }
        return calibration
    }

    fun processGameplayFrame(pose: PoseSnapshot?): AirSlashProcessedPose? {
        if (pose == null) return null
        val ts = pose.timestampMs
        val dtSec = if (prevTimestampMs > 0L && ts > prevTimestampMs) {
            ((ts - prevTimestampMs) / 1000f).coerceIn(0.008f, 0.12f)
        } else {
            1f / 30f
        }

        val ls = smoothBody("ls", pose.leftShoulder, ts)
        val rs = smoothBody("rs", pose.rightShoulder, ts)
        val nose = smoothBody("nose", pose.nose, ts)

        val liveSw = if (ls != null && rs != null) {
            hypot((ls.x - rs.x).toDouble(), (ls.y - rs.y).toDouble()).toFloat().coerceIn(0.10f, 0.50f)
        } else {
            calibration.shoulderWidthNorm
        }
        val sw = (calibration.shoulderWidthNorm * 0.7f + liveSw * 0.3f).coerceIn(0.12f, 0.45f)

        val rawLw = smoothWrist("lw", pose.leftWrist ?: pose.leftIndex, ts)
        val rawRw = smoothWrist("rw", pose.rightWrist ?: pose.rightIndex, ts)

        val (lVxSw, lVySw, lSpeedSw) = computeVelocitySw(prevLeftRaw, rawLw, sw, dtSec)
        val (rVxSw, rVySw, rSpeedSw) = computeVelocitySw(prevRightRaw, rawRw, sw, dtSec)

        // 1-frame velocity extrapolation (~22 ms) during high-speed swings to offset camera/inference latency
        val extrapSec = 0.022f
        val extrapLw = rawLw?.let { w ->
            if (lSpeedSw >= 1.8f) {
                w.copy(
                    x = (w.x + lVxSw * sw * extrapSec).coerceIn(0f, 1f),
                    y = (w.y + lVySw * sw * extrapSec).coerceIn(0f, 1f)
                )
            } else w
        }
        val extrapRw = rawRw?.let { w ->
            if (rSpeedSw >= 1.8f) {
                w.copy(
                    x = (w.x + rVxSw * sw * extrapSec).coerceIn(0f, 1f),
                    y = (w.y + rVySw * sw * extrapSec).coerceIn(0f, 1f)
                )
            } else w
        }

        val lwNorm = extrapLw?.let { toPlayspace(it) }
        val rwNorm = extrapRw?.let { toPlayspace(it) }
        val headNorm = nose?.let { toPlayspace(it) }

        val result = AirSlashProcessedPose(
            timestampMs = ts,
            leftWristNorm = lwNorm,
            rightWristNorm = rwNorm,
            leftWristPrevNorm = prevLeftNorm ?: lwNorm,
            rightWristPrevNorm = prevRightNorm ?: rwNorm,
            leftVxSw = lVxSw,
            leftVySw = lVySw,
            rightVxSw = rVxSw,
            rightVySw = rVySw,
            leftSpeedSw = lSpeedSw,
            rightSpeedSw = rSpeedSw,
            headCenterNorm = headNorm,
            shoulderSpanNorm = (sw / (calibration.armReachNorm * 2f)).coerceIn(0.16f, 0.42f)
        )

        prevLeftRaw = rawLw
        prevRightRaw = rawRw
        prevLeftNorm = lwNorm
        prevRightNorm = rwNorm
        prevTimestampMs = ts

        return result
    }

    private fun toPlayspace(pt: JointPoint): JointPoint {
        val halfW = max(calibration.armReachNorm, calibration.shoulderWidthNorm * 1.25f)
        val halfH = halfW * 0.75f // 4x3 grid centered on chest
        val nx = ((pt.x - calibration.chestCenterX) / (2f * halfW) + 0.5f).coerceIn(0.02f, 0.98f)
        val ny = ((pt.y - calibration.chestCenterY) / (2f * halfH) + 0.5f).coerceIn(0.02f, 0.98f)
        return pt.copy(x = nx, y = ny)
    }

    private fun computeVelocitySw(
        prev: JointPoint?,
        curr: JointPoint?,
        sw: Float,
        dtSec: Float
    ): Triple<Float, Float, Float> {
        if (prev == null || curr == null || sw <= 0.01f || dtSec <= 0f) {
            return Triple(0f, 0f, 0f)
        }
        val vx = (curr.x - prev.x) / (sw * dtSec)
        val vy = (curr.y - prev.y) / (sw * dtSec)
        val speed = hypot(vx.toDouble(), vy.toDouble()).toFloat()
        return Triple(vx, vy, speed)
    }

    private fun smoothWrist(key: String, pt: JointPoint?, ts: Long): JointPoint? {
        if (pt == null) return null
        val (fx, fy) = wristFilters.getOrPut(key) {
            OneEuroFilter(minCutoff = 1.6f, beta = 0.28f) to OneEuroFilter(minCutoff = 1.6f, beta = 0.28f)
        }
        return pt.copy(x = fx.filter(pt.x, ts), y = fy.filter(pt.y, ts))
    }

    private fun smoothBody(key: String, pt: JointPoint?, ts: Long): JointPoint? {
        if (pt == null) return null
        val (fx, fy) = bodyFilters.getOrPut(key) {
            OneEuroFilter(minCutoff = 1.0f, beta = 0.05f) to OneEuroFilter(minCutoff = 1.0f, beta = 0.05f)
        }
        return pt.copy(x = fx.filter(pt.x, ts), y = fy.filter(pt.y, ts))
    }

    companion object {
        const val MIN_SLASH_SPEED_SW_PER_SEC = 2.2f
        const val MAX_SLASH_SPEED_SW_PER_SEC = 6.5f
        const val DIRECTION_COS_THRESHOLD = 0.70f // <= 45 deg tolerance

        /**
         * Swept segment-circle intersection so fast swings never tunnel between pose frames.
         */
        fun segmentIntersectsCircle(
            ax: Float,
            ay: Float,
            bx: Float,
            by: Float,
            cx: Float,
            cy: Float,
            radius: Float
        ): Boolean {
            val dx = bx - ax
            val dy = by - ay
            val lenSq = dx * dx + dy * dy
            if (lenSq < 1e-7f) {
                return hypot((cx - ax).toDouble(), (cy - ay).toDouble()) <= radius
            }
            val t = (((cx - ax) * dx + (cy - ay) * dy) / lenSq).coerceIn(0f, 1f)
            val closestX = ax + t * dx
            val closestY = ay + t * dy
            return hypot((cx - closestX).toDouble(), (cy - closestY).toDouble()) <= radius
        }

        /**
         * Returns true if velocity vector (vx, vy) matches target arrow direction (dirDeg)
         * within cos(theta) >= 0.70 (45 degrees).
         */
        fun matchesSlashDirection(vx: Float, vy: Float, dirDeg: Float): Boolean {
            val speed = hypot(vx.toDouble(), vy.toDouble()).toFloat()
            if (speed < 1e-4f) return false
            val rad = dirDeg * PI.toFloat() / 180f
            val tx = kotlin.math.cos(rad.toDouble()).toFloat()
            val ty = kotlin.math.sin(rad.toDouble()).toFloat()
            val dot = (vx / speed) * tx + (vy / speed) * ty
            return dot >= DIRECTION_COS_THRESHOLD
        }

        fun angleDeg(dx: Float, dy: Float): Float {
            return (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
        }

        fun shortestAngleDeltaDeg(fromDeg: Float, toDeg: Float): Float {
            var delta = (toDeg - fromDeg) % 360f
            if (delta > 180f) delta -= 360f
            if (delta < -180f) delta += 360f
            return delta
        }
    }
}
