package com.kodersoft.games.juglr

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import kotlin.math.abs

/**
 * Full-body pose processor for Juglr.
 * Tracks Head/Shoulders (2x), Hands/Forearms (1x), and Knees/Feet (3x) with One-Euro smoothing
 * and per-joint velocity vectors so fast limb strikes launch Heavy Balls high.
 * Supports:
 * - Single-player full-screen (Endless, Time Attack)
 * - 2-Player Co-op (dual-zone camera tracking mapped with center overlap for passing!)
 * - 2-Player Versus (strict Left vs Right split-screen zones)
 */
class JuglrPoseProcessor {

    private class JointTracker {
        private val xFilter = OneEuroFilter(minCutoff = 2.8f, beta = 0.28f, dCutoff = 1.5f)
        private val yFilter = OneEuroFilter(minCutoff = 2.8f, beta = 0.28f, dCutoff = 1.5f)
        var x: Float = 0f
            private set
        var y: Float = 0f
            private set
        var vx: Float = 0f
            private set
        var vy: Float = 0f
            private set
        var isActive: Boolean = false
            private set
        private var prevTs: Long = 0L

        fun reset() {
            xFilter.reset()
            yFilter.reset()
            vx = 0f
            vy = 0f
            prevTs = 0L
            isActive = false
        }

        fun update(rawX: Float, rawY: Float, nowMs: Long): JuglrSilhouetteJoint {
            val sx = xFilter.filter(rawX, nowMs).coerceIn(0.01f, 0.99f)
            val sy = yFilter.filter(rawY, nowMs).coerceIn(0.02f, 0.99f)
            if (isActive && prevTs > 0L) {
                val dtSec = ((nowMs - prevTs).coerceIn(8L, 180L)) / 1000f
                val rawVx = ((sx - x) / dtSec).coerceIn(-3.5f, 3.5f)
                val rawVy = ((sy - y) / dtSec).coerceIn(-3.5f, 3.5f)
                vx = vx * 0.45f + rawVx * 0.55f
                vy = vy * 0.45f + rawVy * 0.55f
            } else {
                vx = 0f
                vy = 0f
            }
            x = sx
            y = sy
            prevTs = nowMs
            isActive = true
            return JuglrSilhouetteJoint(sx, sy)
        }
    }

    private class PlayerSkeletonTracker(val playerSlot: Int, val accentColor: Color) {
        val head = JointTracker()
        val leftShoulder = JointTracker()
        val rightShoulder = JointTracker()
        val leftElbow = JointTracker()
        val rightElbow = JointTracker()
        val leftHand = JointTracker()
        val rightHand = JointTracker()
        val leftHip = JointTracker()
        val rightHip = JointTracker()
        val leftKnee = JointTracker()
        val rightKnee = JointTracker()
        val leftFoot = JointTracker()
        val rightFoot = JointTracker()

        fun reset() {
            head.reset()
            leftShoulder.reset()
            rightShoulder.reset()
            leftElbow.reset()
            rightElbow.reset()
            leftHand.reset()
            rightHand.reset()
            leftHip.reset()
            rightHip.reset()
            leftKnee.reset()
            rightKnee.reset()
            leftFoot.reset()
            rightFoot.reset()
        }

        fun updateFromPose(
            pose: PoseSnapshot?,
            nowMs: Long,
            mapX: (Float) -> Float,
            mapY: (Float) -> Float,
            giantHands: Boolean,
            forgiveness: Float
        ): Pair<JuglrSilhouetteRig?, List<JuglrBodyCollider>> {
            if (pose == null) {
                reset()
                return null to emptyList()
            }

            fun JointPoint?.track(tracker: JointTracker, minConf: Float = 0.35f): JuglrSilhouetteJoint? {
                if (this == null || confidence < minConf) {
                    tracker.reset()
                    return null
                }
                return tracker.update(mapX(x), mapY(y), nowMs)
            }

            val ls = pose.leftShoulder.track(leftShoulder, 0.35f)
            val rs = pose.rightShoulder.track(rightShoulder, 0.35f)
            val le = pose.leftElbow.track(leftElbow, 0.32f)
            val re = pose.rightElbow.track(rightElbow, 0.32f)
            val lh = bestHandPoint(pose.leftIndex, pose.leftWrist).track(leftHand, 0.32f)
            val rh = bestHandPoint(pose.rightIndex, pose.rightWrist).track(rightHand, 0.32f)
            val lHip = pose.leftHip.track(leftHip, 0.32f)
            val rHip = pose.rightHip.track(rightHip, 0.32f)
            val lk = pose.leftKnee.track(leftKnee, 0.34f)
            val rk = pose.rightKnee.track(rightKnee, 0.34f)
            val lf = pose.leftAnkle.track(leftFoot, 0.32f)
            val rf = pose.rightAnkle.track(rightFoot, 0.32f)

            // Offset head center slightly upward from nose so forehead/crown bounces naturally
            val shoulderSpan = if (ls != null && rs != null) {
                abs(ls.x - rs.x).coerceIn(0.08f, 0.32f)
            } else 0.14f
            val headJoint = pose.nose?.takeIf { it.confidence >= 0.35f }?.let { nose ->
                head.update(mapX(nose.x), mapY((nose.y - shoulderSpan * 0.18f).coerceAtLeast(0.03f)), nowMs)
            } ?: run {
                head.reset()
                null
            }

            val headR = (shoulderSpan * 0.34f).coerceIn(0.036f, 0.062f) * forgiveness
            val handScale = if (giantHands) 2.0f else 1.0f
            val handR = 0.044f * handScale * forgiveness
            val forearmR = 0.026f * handScale * forgiveness
            val shoulderR = 0.034f * forgiveness
            val kneeR = 0.042f * forgiveness
            val footR = 0.044f * forgiveness

            val colliders = mutableListOf<JuglrBodyCollider>()

            // 1. Head & Shoulders (2x "Header!")
            if (headJoint != null) {
                colliders.add(
                    JuglrBodyCollider(
                        id = "p${playerSlot}_head",
                        playerSlot = playerSlot,
                        bodyPart = JuglrBodyPart.HEAD_SHOULDER,
                        x1 = headJoint.x,
                        y1 = headJoint.y,
                        x2 = headJoint.x,
                        y2 = headJoint.y,
                        radiusNorm = headR,
                        vx = head.vx,
                        vy = head.vy
                    )
                )
            }
            if (ls != null && rs != null) {
                colliders.add(
                    JuglrBodyCollider(
                        id = "p${playerSlot}_shoulders",
                        playerSlot = playerSlot,
                        bodyPart = JuglrBodyPart.HEAD_SHOULDER,
                        x1 = ls.x,
                        y1 = ls.y,
                        x2 = rs.x,
                        y2 = rs.y,
                        radiusNorm = shoulderR,
                        vx = (leftShoulder.vx + rightShoulder.vx) * 0.5f,
                        vy = (leftShoulder.vy + rightShoulder.vy) * 0.5f
                    )
                )
            } else {
                ls?.let {
                    colliders.add(
                        JuglrBodyCollider(
                            id = "p${playerSlot}_l_shoulder",
                            playerSlot = playerSlot,
                            bodyPart = JuglrBodyPart.HEAD_SHOULDER,
                            x1 = it.x, y1 = it.y, x2 = it.x, y2 = it.y,
                            radiusNorm = shoulderR,
                            vx = leftShoulder.vx, vy = leftShoulder.vy
                        )
                    )
                }
                rs?.let {
                    colliders.add(
                        JuglrBodyCollider(
                            id = "p${playerSlot}_r_shoulder",
                            playerSlot = playerSlot,
                            bodyPart = JuglrBodyPart.HEAD_SHOULDER,
                            x1 = it.x, y1 = it.y, x2 = it.x, y2 = it.y,
                            radiusNorm = shoulderR,
                            vx = rightShoulder.vx, vy = rightShoulder.vy
                        )
                    )
                }
            }

            // 2. Hands & Forearms (1x Base, 2x radius with Giant Hands)
            lh?.let {
                colliders.add(
                    JuglrBodyCollider(
                        id = "p${playerSlot}_l_hand",
                        playerSlot = playerSlot,
                        bodyPart = JuglrBodyPart.HAND_FOREARM,
                        x1 = it.x, y1 = it.y, x2 = it.x, y2 = it.y,
                        radiusNorm = handR,
                        vx = leftHand.vx, vy = leftHand.vy
                    )
                )
                if (le != null) {
                    colliders.add(
                        JuglrBodyCollider(
                            id = "p${playerSlot}_l_forearm",
                            playerSlot = playerSlot,
                            bodyPart = JuglrBodyPart.HAND_FOREARM,
                            x1 = le.x, y1 = le.y, x2 = it.x, y2 = it.y,
                            radiusNorm = forearmR,
                            vx = (leftElbow.vx + leftHand.vx) * 0.5f,
                            vy = (leftElbow.vy + leftHand.vy) * 0.5f
                        )
                    )
                }
            }
            rh?.let {
                colliders.add(
                    JuglrBodyCollider(
                        id = "p${playerSlot}_r_hand",
                        playerSlot = playerSlot,
                        bodyPart = JuglrBodyPart.HAND_FOREARM,
                        x1 = it.x, y1 = it.y, x2 = it.x, y2 = it.y,
                        radiusNorm = handR,
                        vx = rightHand.vx, vy = rightHand.vy
                    )
                )
                if (re != null) {
                    colliders.add(
                        JuglrBodyCollider(
                            id = "p${playerSlot}_r_forearm",
                            playerSlot = playerSlot,
                            bodyPart = JuglrBodyPart.HAND_FOREARM,
                            x1 = re.x, y1 = re.y, x2 = it.x, y2 = it.y,
                            radiusNorm = forearmR,
                            vx = (rightElbow.vx + rightHand.vx) * 0.5f,
                            vy = (rightElbow.vy + rightHand.vy) * 0.5f
                        )
                    )
                }
            }

            // 3. Knees & Feet (3x "Hacky Sack!")
            lk?.let {
                colliders.add(
                    JuglrBodyCollider(
                        id = "p${playerSlot}_l_knee",
                        playerSlot = playerSlot,
                        bodyPart = JuglrBodyPart.KNEE_FOOT,
                        x1 = it.x, y1 = it.y, x2 = it.x, y2 = it.y,
                        radiusNorm = kneeR,
                        vx = leftKnee.vx, vy = leftKnee.vy
                    )
                )
            }
            rk?.let {
                colliders.add(
                    JuglrBodyCollider(
                        id = "p${playerSlot}_r_knee",
                        playerSlot = playerSlot,
                        bodyPart = JuglrBodyPart.KNEE_FOOT,
                        x1 = it.x, y1 = it.y, x2 = it.x, y2 = it.y,
                        radiusNorm = kneeR,
                        vx = rightKnee.vx, vy = rightKnee.vy
                    )
                )
            }
            lf?.let {
                colliders.add(
                    JuglrBodyCollider(
                        id = "p${playerSlot}_l_foot",
                        playerSlot = playerSlot,
                        bodyPart = JuglrBodyPart.KNEE_FOOT,
                        x1 = it.x, y1 = it.y, x2 = it.x, y2 = it.y,
                        radiusNorm = footR,
                        vx = leftFoot.vx, vy = leftFoot.vy
                    )
                )
            }
            rf?.let {
                colliders.add(
                    JuglrBodyCollider(
                        id = "p${playerSlot}_r_foot",
                        playerSlot = playerSlot,
                        bodyPart = JuglrBodyPart.KNEE_FOOT,
                        x1 = it.x, y1 = it.y, x2 = it.x, y2 = it.y,
                        radiusNorm = footR,
                        vx = rightFoot.vx, vy = rightFoot.vy
                    )
                )
            }

            val rig = JuglrSilhouetteRig(
                playerSlot = playerSlot,
                accentColor = accentColor,
                head = headJoint,
                headRadius = (shoulderSpan * 0.30f).coerceIn(0.032f, 0.056f),
                leftShoulder = ls,
                rightShoulder = rs,
                leftElbow = le,
                rightElbow = re,
                leftHand = lh,
                rightHand = rh,
                leftHip = lHip,
                rightHip = rHip,
                leftKnee = lk,
                rightKnee = rk,
                leftFoot = lf,
                rightFoot = rf,
                giantHandsActive = giantHands
            )

            return rig to colliders
        }

        private fun bestHandPoint(indexFinger: JointPoint?, wrist: JointPoint?): JointPoint? {
            return when {
                wrist != null && indexFinger != null && indexFinger.confidence >= 0.42f ->
                    JointPoint(
                        x = wrist.x * 0.5f + indexFinger.x * 0.5f,
                        y = wrist.y * 0.5f + indexFinger.y * 0.5f,
                        confidence = minOf(wrist.confidence, indexFinger.confidence)
                    )
                wrist != null && wrist.confidence >= 0.32f -> wrist
                indexFinger != null && indexFinger.confidence >= 0.38f -> indexFinger
                else -> null
            }
        }
    }

    private val p1Tracker = PlayerSkeletonTracker(1, ArcadeAqua)
    private val p2Tracker = PlayerSkeletonTracker(2, ArcadeCoral)

    fun reset() {
        p1Tracker.reset()
        p2Tracker.reset()
    }

    fun processSinglePlayerFrame(
        pose: PoseSnapshot?,
        swingSensitivity: Float,
        isTouchFallback: Boolean,
        isLiveRoomAr: Boolean,
        giantHandsActive: Boolean,
        colliderForgiveness: Float
    ): JuglrMotionState {
        if (isTouchFallback) {
            return JuglrMotionState(
                isBodyFramed = true,
                isFullBodyVisible = true,
                framingHint = if (isLiveRoomAr) {
                    "Live Room AR • Tap or swipe up under objects to juggle!"
                } else {
                    "Tap or swipe up under objects to bounce! Low=3x Knee, High=2x Head"
                },
                isTouchFallback = true
            )
        }

        if (pose == null) {
            p1Tracker.reset()
            return JuglrMotionState(
                isBodyFramed = false,
                isFullBodyVisible = false,
                framingHint = "Step into camera view so your body silhouette appears!",
                isTouchFallback = false
            )
        }

        val now = pose.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        val reachGain = if (isLiveRoomAr) 1.0f else (1.16f + (swingSensitivity - 1f) * 0.16f).coerceIn(1.02f, 1.38f)

        val (rig, colliders) = p1Tracker.updateFromPose(
            pose = pose,
            nowMs = now,
            mapX = { rawX -> (0.5f + (rawX - 0.5f) * reachGain).coerceIn(0.03f, 0.97f) },
            mapY = { rawY -> (0.5f + (rawY - 0.5f) * reachGain).coerceIn(0.04f, 0.97f) },
            giantHands = giantHandsActive,
            forgiveness = colliderForgiveness
        )

        val hasUpper = colliders.any { it.bodyPart == JuglrBodyPart.HAND_FOREARM || it.bodyPart == JuglrBodyPart.HEAD_SHOULDER }
        val hasLower = colliders.any { it.bodyPart == JuglrBodyPart.KNEE_FOOT }
        val hint = when {
            hasUpper && hasLower -> "Full body locked! Use Hands (1x), Head (2x) & Knees (3x)!"
            hasUpper -> "Tracked! Step back slightly to bring Knees & Feet into view for 3x!"
            else -> "Stand in front of camera so your arms & head are visible!"
        }

        return JuglrMotionState(
            isBodyFramed = hasUpper,
            isFullBodyVisible = hasUpper && hasLower,
            framingHint = hint,
            pose = pose,
            isTouchFallback = false,
            colliders = colliders,
            silhouettes = listOfNotNull(rig)
        )
    }

    fun processDualPlayerFrame(
        p1Pose: PoseSnapshot?,
        p2Pose: PoseSnapshot?,
        isSplitScreenVersus: Boolean,
        swingSensitivity: Float,
        isTouchFallback: Boolean,
        isLiveRoomAr: Boolean,
        giantHandsActive: Boolean,
        colliderForgiveness: Float
    ): JuglrMotionState {
        if (isTouchFallback) {
            return JuglrMotionState(
                isBodyFramed = true,
                p2BodyFramed = true,
                isFullBodyVisible = true,
                framingHint = if (isSplitScreenVersus) {
                    "P1 taps Left half • P2 taps Right half!"
                } else {
                    "Co-op Touch: Left taps P1, Right taps P2 • Pass across center for 2x!"
                },
                isTouchFallback = true
            )
        }

        val now = System.currentTimeMillis()
        val reachGain = if (isLiveRoomAr) 1.0f else (1.14f + (swingSensitivity - 1f) * 0.14f).coerceIn(1.02f, 1.32f)

        // In Co-op, allow slightly wider reach toward the center so players can pass balls cleanly
        val p1MapX: (Float) -> Float = if (isSplitScreenVersus) {
            { rawX ->
                val local = ((rawX / 0.5f) - 0.5f) * reachGain + 0.5f
                (local.coerceIn(0.04f, 0.96f) * 0.48f + 0.01f)
            }
        } else {
            { rawX ->
                val local = ((rawX / 0.5f) - 0.5f) * reachGain + 0.5f
                (local.coerceIn(0.02f, 1.12f) * 0.52f + 0.02f).coerceIn(0.03f, 0.62f)
            }
        }

        val p2MapX: (Float) -> Float = if (isSplitScreenVersus) {
            { rawX ->
                val local = (((rawX - 0.5f) / 0.5f) - 0.5f) * reachGain + 0.5f
                (0.51f + local.coerceIn(0.04f, 0.96f) * 0.48f)
            }
        } else {
            { rawX ->
                val local = (((rawX - 0.5f) / 0.5f) - 0.5f) * reachGain + 0.5f
                (0.46f + local.coerceIn(-0.12f, 0.98f) * 0.52f).coerceIn(0.38f, 0.97f)
            }
        }

        val mapY: (Float) -> Float = { rawY ->
            (0.5f + (rawY - 0.5f) * reachGain).coerceIn(0.04f, 0.97f)
        }

        val (p1Rig, p1Colliders) = p1Tracker.updateFromPose(
            pose = p1Pose,
            nowMs = now,
            mapX = p1MapX,
            mapY = mapY,
            giantHands = giantHandsActive,
            forgiveness = colliderForgiveness
        )
        val (p2Rig, p2Colliders) = p2Tracker.updateFromPose(
            pose = p2Pose,
            nowMs = now,
            mapX = p2MapX,
            mapY = mapY,
            giantHands = giantHandsActive,
            forgiveness = colliderForgiveness
        )

        val p1Framed = p1Colliders.isNotEmpty()
        val p2Framed = p2Colliders.isNotEmpty()
        val fullVisible = p1Colliders.any { it.bodyPart == JuglrBodyPart.KNEE_FOOT } ||
            p2Colliders.any { it.bodyPart == JuglrBodyPart.KNEE_FOOT }

        val hint = when {
            p1Framed && p2Framed -> if (isSplitScreenVersus) {
                "Both players locked! Build a 10-hit combo to attack!"
            } else {
                "Co-op locked! Pass balls across the center for 2x Pass Bonus!"
            }
            p1Framed -> "P2 step into the Right side of camera!"
            p2Framed -> "P1 step into the Left side of camera!"
            else -> "Stand side-by-side: P1 Left • P2 Right"
        }

        return JuglrMotionState(
            isBodyFramed = p1Framed,
            p2BodyFramed = p2Framed,
            isFullBodyVisible = fullVisible,
            framingHint = hint,
            pose = p1Pose,
            p2Pose = p2Pose,
            isTouchFallback = false,
            colliders = p1Colliders + p2Colliders,
            silhouettes = listOfNotNull(p1Rig, p2Rig)
        )
    }
}
