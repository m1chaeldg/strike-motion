package com.kodersoft.core.motion

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot

data class DashboardCursorFrame(
    val isHandTracked: Boolean = false,
    val cursorX: Float = 0.5f,
    val cursorY: Float = 0.5f,
    val isUsingLeftHand: Boolean = false,
    val bothHandsOverheadProgress: Float = 0f,
    val hint: String = "Raise one hand to aim cursor • Hold to select"
)

/**
 * Processes ML Kit [PoseSnapshot] frames for hands-free TV Game Dashboard navigation.
 * Tracks whichever hand is raised higher into an ergonomic, One-Euro-smoothed air cursor
 * that spans the full screen with comfortable living-room reach amplification.
 */
class DashboardMotionProcessor {

    private val xFilter = OneEuroFilter(minCutoff = 2.1f, beta = 0.22f, dCutoff = 1.2f)
    private val yFilter = OneEuroFilter(minCutoff = 2.1f, beta = 0.22f, dCutoff = 1.2f)

    private var lockedLeftHand: Boolean? = null
    private var overheadStartMs: Long? = null

    fun reset() {
        xFilter.reset()
        yFilter.reset()
        lockedLeftHand = null
        overheadStartMs = null
    }

    fun process(pose: PoseSnapshot?, sensitivity: Float = 1.0f): DashboardCursorFrame {
        if (pose == null) {
            overheadStartMs = null
            return DashboardCursorFrame(
                isHandTracked = false,
                hint = "Step into camera view and raise a hand to control TV cursor"
            )
        }

        val nowMs = pose.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        val leftPt = pickHandPoint(pose.leftIndex, pose.leftWrist)
        val rightPt = pickHandPoint(pose.rightIndex, pose.rightWrist)

        if (leftPt == null && rightPt == null) {
            overheadStartMs = null
            lockedLeftHand = null
            return DashboardCursorFrame(
                isHandTracked = false,
                hint = "Raise either hand in front of camera to move pointer"
            )
        }

        // Hysteresis so active hand does not flicker back and forth
        val useLeft = when {
            leftPt != null && rightPt == null -> true
            rightPt != null && leftPt == null -> false
            leftPt != null && rightPt != null -> {
                val current = lockedLeftHand
                if (current == true && leftPt.y <= rightPt.y + 0.08f) true
                else if (current == false && rightPt.y <= leftPt.y + 0.08f) false
                else leftPt.y < rightPt.y
            }
            else -> false
        }
        lockedLeftHand = useLeft

        val activePt = (if (useLeft) leftPt else rightPt)!!
        val reachGain = (1.55f + (sensitivity - 1f) * 0.35f).coerceIn(1.25f, 2.1f)

        // Anchor center slightly around upper torso / mid-chest if shoulders are visible
        val anchorX = if (pose.leftShoulder != null && pose.rightShoulder != null) {
            ((pose.leftShoulder.x + pose.rightShoulder.x) * 0.5f).coerceIn(0.32f, 0.68f)
        } else {
            0.5f
        }
        val anchorY = if (pose.leftShoulder != null && pose.rightShoulder != null) {
            ((pose.leftShoulder.y + pose.rightShoulder.y) * 0.5f - 0.04f).coerceIn(0.28f, 0.62f)
        } else {
            0.46f
        }

        val rawX = (0.5f + (activePt.x - anchorX) * reachGain).coerceIn(0.02f, 0.98f)
        val rawY = (0.5f + (activePt.y - anchorY) * reachGain).coerceIn(0.02f, 0.98f)

        val sx = xFilter.filter(rawX, nowMs).coerceIn(0.02f, 0.98f)
        val sy = yFilter.filter(rawY, nowMs).coerceIn(0.02f, 0.98f)

        // Quick-start gesture: raise BOTH hands above nose/shoulders for 1.1s
        val headRefY = pose.nose?.y ?: minOf(
            pose.leftShoulder?.y ?: 0.42f,
            pose.rightShoulder?.y ?: 0.42f
        )
        val bothOverhead = leftPt != null && rightPt != null &&
            leftPt.y < headRefY - 0.04f && rightPt.y < headRefY - 0.04f

        val overheadProgress = if (bothOverhead) {
            val start = overheadStartMs ?: nowMs.also { overheadStartMs = it }
            ((nowMs - start) / 1100f).coerceIn(0f, 1f)
        } else {
            overheadStartMs = null
            0f
        }

        val hint = if (bothOverhead && overheadProgress > 0.08f) {
            "Hold both hands up to Quick-Start #1 game (${(overheadProgress * 100).toInt()}%)"
        } else {
            "Aim at any tile, layout, or sort pill & hold 1s to select"
        }

        return DashboardCursorFrame(
            isHandTracked = true,
            cursorX = sx,
            cursorY = sy,
            isUsingLeftHand = useLeft,
            bothHandsOverheadProgress = overheadProgress,
            hint = hint
        )
    }

    private fun pickHandPoint(index: JointPoint?, wrist: JointPoint?): JointPoint? {
        val validIndex = index?.takeIf { it.confidence >= 0.35f }
        val validWrist = wrist?.takeIf { it.confidence >= 0.35f }
        return when {
            validIndex != null && validWrist != null -> JointPoint(
                x = validIndex.x * 0.65f + validWrist.x * 0.35f,
                y = validIndex.y * 0.65f + validWrist.y * 0.35f,
                confidence = minOf(validIndex.confidence, validWrist.confidence)
            )
            validIndex != null -> validIndex
            else -> validWrist
        }
    }
}
