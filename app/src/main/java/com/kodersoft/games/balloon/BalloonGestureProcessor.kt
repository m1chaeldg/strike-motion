package com.kodersoft.games.balloon

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import kotlin.math.hypot
import com.kodersoft.core.motion.OneEuroFilter
import com.kodersoft.core.motion.PoseCameraView

/**
 * Tracks left & right hands from ML Kit [PoseSnapshot] with One-Euro smoothing
 * and reach amplification so kids & families can pop balloons across the entire arena.
 * Supports both 1-player full-screen mode and 2-player side-by-side split-zone mode.
 */
class BalloonGestureProcessor {

    private class HandTracker {
        val xFilter = OneEuroFilter(minCutoff = 2.6f, beta = 0.25f, dCutoff = 1.4f)
        val yFilter = OneEuroFilter(minCutoff = 2.6f, beta = 0.25f, dCutoff = 1.4f)
        var prevX: Float? = null
        var prevY: Float? = null
        var prevTs: Long = 0L

        fun reset() {
            xFilter.reset()
            yFilter.reset()
            prevX = null
            prevY = null
            prevTs = 0L
        }

        fun update(rawX: Float, rawY: Float, nowMs: Long): Triple<Float, Float, Float> {
            val sx = xFilter.filter(rawX, nowMs)
            val sy = yFilter.filter(rawY, nowMs)
            val dtSec = ((nowMs - prevTs).coerceIn(8L, 250L)) / 1000f
            val speed = if (prevX != null && prevY != null && prevTs > 0L) {
                (hypot(sx - prevX!!, sy - prevY!!) / dtSec).coerceIn(0f, 6f)
            } else {
                0f
            }
            prevX = sx
            prevY = sy
            prevTs = nowMs
            return Triple(sx, sy, speed)
        }
    }

    private val p1Left = HandTracker()
    private val p1Right = HandTracker()
    private val p2Left = HandTracker()
    private val p2Right = HandTracker()

    fun reset() {
        p1Left.reset()
        p1Right.reset()
        p2Left.reset()
        p2Right.reset()
    }

    fun processSinglePlayerFrame(
        pose: PoseSnapshot?,
        swingSensitivity: Float,
        isTouchFallback: Boolean,
        isLiveRoomAr: Boolean = false
    ): BalloonMotionState {
        if (isTouchFallback) {
            return BalloonMotionState(
                isBodyFramed = true,
                framingHint = if (isLiveRoomAr) {
                    "Live Room AR • Tap balloons right in your room!"
                } else {
                    "Tap balloons with your fingers to pop!"
                },
                pose = null,
                isTouchFallback = true,
                cursors = emptyList()
            )
        }

        if (pose == null) {
            return BalloonMotionState(
                isBodyFramed = false,
                framingHint = "Step into camera view and wave your hands!",
                pose = null,
                isTouchFallback = false,
                cursors = emptyList()
            )
        }

        val now = pose.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        val reachGain = if (isLiveRoomAr) {
            1.0f
        } else {
            (1.28f + (swingSensitivity - 1f) * 0.25f).coerceIn(1.08f, 1.65f)
        }
        val cursors = buildList {
            extractHandPoint(pose.leftIndex, pose.leftWrist)?.let { pt ->
                val ax = (0.5f + (pt.x - 0.5f) * reachGain).coerceIn(0.03f, 0.97f)
                val ay = (0.46f + (pt.y - 0.46f) * reachGain).coerceIn(0.06f, 0.94f)
                val (sx, sy, spd) = p1Left.update(ax, ay, now)
                add(
                    BalloonHandCursor(
                        id = "p1_l",
                        playerSlot = 1,
                        isLeftHand = true,
                        x = sx,
                        y = sy,
                        speedNorm = spd,
                        color = ArcadeAqua
                    )
                )
            } ?: p1Left.reset()

            extractHandPoint(pose.rightIndex, pose.rightWrist)?.let { pt ->
                val ax = (0.5f + (pt.x - 0.5f) * reachGain).coerceIn(0.03f, 0.97f)
                val ay = (0.46f + (pt.y - 0.46f) * reachGain).coerceIn(0.06f, 0.94f)
                val (sx, sy, spd) = p1Right.update(ax, ay, now)
                add(
                    BalloonHandCursor(
                        id = "p1_r",
                        playerSlot = 1,
                        isLeftHand = false,
                        x = sx,
                        y = sy,
                        speedNorm = spd,
                        color = ArcadeCoral
                    )
                )
            } ?: p1Right.reset()
        }

        val framed = cursors.isNotEmpty() || pose.leftShoulder != null || pose.rightShoulder != null
        val hint = when {
            cursors.size == 2 -> "Both hands tracked! Swat balloons to pop!"
            cursors.size == 1 -> "Hand locked! Wave both hands to pop faster!"
            else -> "Raise your hands into view so we can track them!"
        }

        return BalloonMotionState(
            isBodyFramed = framed,
            framingHint = hint,
            pose = pose,
            isTouchFallback = false,
            cursors = cursors
        )
    }

    fun processDualPlayerFrame(
        p1Pose: PoseSnapshot?,
        p2Pose: PoseSnapshot?,
        swingSensitivity: Float,
        isTouchFallback: Boolean,
        isLiveRoomAr: Boolean = false
    ): BalloonMotionState {
        if (isTouchFallback) {
            return BalloonMotionState(
                isBodyFramed = true,
                p2BodyFramed = true,
                framingHint = "Left Player taps Left • Right Player taps Right!",
                isTouchFallback = true,
                cursors = emptyList()
            )
        }

        val now = System.currentTimeMillis()
        val reachGain = if (isLiveRoomAr) {
            1.0f
        } else {
            (1.25f + (swingSensitivity - 1f) * 0.22f).coerceIn(1.08f, 1.55f)
        }
        val cursors = mutableListOf<BalloonHandCursor>()

        if (p1Pose != null) {
            extractHandPoint(p1Pose.leftIndex, p1Pose.leftWrist)?.let { pt ->
                // p1Pose.x is already in [0.0..0.5] from PoseCameraView dual split
                val localX = ((pt.x / 0.5f) - 0.5f) * reachGain + 0.5f
                val ax = (localX.coerceIn(0.04f, 0.96f)) * 0.48f + 0.01f
                val ay = (0.46f + (pt.y - 0.46f) * reachGain).coerceIn(0.06f, 0.94f)
                val (sx, sy, spd) = p1Left.update(ax, ay, now)
                cursors.add(BalloonHandCursor("p1_l", 1, true, sx, sy, spd, ArcadeAqua))
            } ?: p1Left.reset()

            extractHandPoint(p1Pose.rightIndex, p1Pose.rightWrist)?.let { pt ->
                val localX = ((pt.x / 0.5f) - 0.5f) * reachGain + 0.5f
                val ax = (localX.coerceIn(0.04f, 0.96f)) * 0.48f + 0.01f
                val ay = (0.46f + (pt.y - 0.46f) * reachGain).coerceIn(0.06f, 0.94f)
                val (sx, sy, spd) = p1Right.update(ax, ay, now)
                cursors.add(BalloonHandCursor("p1_r", 1, false, sx, sy, spd, ArcadeAqua))
            } ?: p1Right.reset()
        } else {
            p1Left.reset()
            p1Right.reset()
        }

        if (p2Pose != null) {
            extractHandPoint(p2Pose.leftIndex, p2Pose.leftWrist)?.let { pt ->
                // p2Pose.x is in [0.5..1.0]
                val localX = (((pt.x - 0.5f) / 0.5f) - 0.5f) * reachGain + 0.5f
                val ax = 0.51f + (localX.coerceIn(0.04f, 0.96f)) * 0.48f
                val ay = (0.46f + (pt.y - 0.46f) * reachGain).coerceIn(0.06f, 0.94f)
                val (sx, sy, spd) = p2Left.update(ax, ay, now)
                cursors.add(BalloonHandCursor("p2_l", 2, true, sx, sy, spd, ArcadeGold))
            } ?: p2Left.reset()

            extractHandPoint(p2Pose.rightIndex, p2Pose.rightWrist)?.let { pt ->
                val localX = (((pt.x - 0.5f) / 0.5f) - 0.5f) * reachGain + 0.5f
                val ax = 0.51f + (localX.coerceIn(0.04f, 0.96f)) * 0.48f
                val ay = (0.46f + (pt.y - 0.46f) * reachGain).coerceIn(0.06f, 0.94f)
                val (sx, sy, spd) = p2Right.update(ax, ay, now)
                cursors.add(BalloonHandCursor("p2_r", 2, false, sx, sy, spd, ArcadeMint))
            } ?: p2Right.reset()
        } else {
            p2Left.reset()
            p2Right.reset()
        }

        val p1Framed = p1Pose != null
        val p2Framed = p2Pose != null
        val hint = when {
            p1Framed && p2Framed -> "Both players locked in! Pop your side!"
            p1Framed -> "P2 step into Right side of camera!"
            p2Framed -> "P1 step into Left side of camera!"
            else -> "Stand side-by-side: P1 Left • P2 Right"
        }

        return BalloonMotionState(
            isBodyFramed = p1Framed,
            p2BodyFramed = p2Framed,
            framingHint = hint,
            pose = p1Pose,
            p2Pose = p2Pose,
            isTouchFallback = false,
            cursors = cursors
        )
    }

    private fun extractHandPoint(indexFinger: JointPoint?, wrist: JointPoint?): JointPoint? {
        return when {
            indexFinger != null && indexFinger.confidence >= 0.42f -> indexFinger
            wrist != null && wrist.confidence >= 0.35f -> wrist
            else -> null
        }
    }
}
