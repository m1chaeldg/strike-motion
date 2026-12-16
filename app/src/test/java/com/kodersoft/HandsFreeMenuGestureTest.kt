package com.kodersoft

import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.LobbyGestureTracker
import com.kodersoft.core.motion.PostGameGestureTracker
import com.kodersoft.core.motion.RacketGestureProcessor
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HandsFreeMenuGestureTest {

    private fun pose(
        t: Long,
        lwY: Float = 0.55f,
        rwY: Float = 0.55f,
        lwX: Float = 0.36f,
        rwX: Float = 0.64f,
        noseY: Float = 0.22f
    ) = PoseSnapshot(
        timestampMs = t,
        nose = JointPoint(0.5f, noseY, 0.95f),
        leftShoulder = JointPoint(0.42f, 0.35f, 0.95f),
        rightShoulder = JointPoint(0.58f, 0.35f, 0.95f),
        leftElbow = JointPoint(0.39f, 0.46f, 0.9f),
        rightElbow = JointPoint(0.61f, 0.46f, 0.9f),
        leftWrist = JointPoint(lwX, lwY, 0.95f),
        rightWrist = JointPoint(rwX, rwY, 0.95f)
    )

    @Test
    fun postGameTracker_bothHandsOverheadTriggersRematch() {
        val tracker = PostGameGestureTracker(holdDurationMs = 1300L)
        val first = tracker.update(
            pose = pose(1000L, lwY = 0.12f, rwY = 0.12f),
            nowMs = 1000L,
            allowOverhead = true,
            allowExitHome = true,
            handsFreeMode = true
        )
        assertFalse(first.overheadConfirmed)

        val done = tracker.update(
            pose = pose(2350L, lwY = 0.12f, rwY = 0.12f),
            nowMs = 2350L,
            allowOverhead = true,
            allowExitHome = true,
            handsFreeMode = true
        )
        assertTrue(done.overheadConfirmed)
        assertFalse(done.exitHomeConfirmed)
    }

    @Test
    fun postGameTracker_tPoseTriggersExitHome() {
        val tracker = PostGameGestureTracker(holdDurationMs = 1300L)
        tracker.update(
            pose = pose(1000L, lwY = 0.35f, rwY = 0.35f, lwX = 0.18f, rwX = 0.82f),
            nowMs = 1000L,
            allowOverhead = true,
            allowExitHome = true,
            handsFreeMode = true
        )
        val done = tracker.update(
            pose = pose(2350L, lwY = 0.35f, rwY = 0.35f, lwX = 0.18f, rwX = 0.82f),
            nowMs = 2350L,
            allowOverhead = true,
            allowExitHome = true,
            handsFreeMode = true
        )
        assertTrue(done.exitHomeConfirmed)
        assertFalse(done.overheadConfirmed)
    }

    @Test
    fun lobbyTracker_navigatesAndLaunchesHandsFree() {
        val tracker = LobbyGestureTracker(launchHoldMs = 1200L, navHoldMs = 600L, navCooldownMs = 500L)

        // Left hand alone -> prev game
        tracker.update(pose(1000L, lwY = 0.12f, rwY = 0.55f), nowMs = 1000L, isSetupScreen = false)
        val prevRes = tracker.update(pose(1650L, lwY = 0.12f, rwY = 0.55f), nowMs = 1650L, isSetupScreen = false)
        assertTrue(prevRes.prevGameTriggered)
        assertFalse(prevRes.launchTriggered)

        // Right hand alone after cooldown -> next game
        tracker.update(pose(2200L, lwY = 0.55f, rwY = 0.12f), nowMs = 2200L, isSetupScreen = false)
        val nextRes = tracker.update(pose(2850L, lwY = 0.55f, rwY = 0.12f), nowMs = 2850L, isSetupScreen = false)
        assertTrue(nextRes.nextGameTriggered)

        // Both hands overhead -> launch game
        tracker.update(pose(3000L, lwY = 0.12f, rwY = 0.12f), nowMs = 3000L, isSetupScreen = false)
        val launchRes = tracker.update(pose(4250L, lwY = 0.12f, rwY = 0.12f), nowMs = 4250L, isSetupScreen = false)
        assertTrue(launchRes.launchTriggered)
    }

    @Test
    fun racketProcessor_supportsPostGameOverheadRematch() {
        val processor = RacketGestureProcessor()
        processor.processFrame(
            pose = pose(1000L, lwY = 0.12f, rwY = 0.12f),
            handedness = Handedness.RIGHT,
            swingSensitivity = 1f,
            canHitNow = false,
            isSmashWindowOpen = false,
            isPreServe = false,
            isTouchFallback = false,
            allowOverheadAction = true,
            allowExitHomeGesture = true,
            handsFreeMode = true
        )
        val res = processor.processFrame(
            pose = pose(2350L, lwY = 0.12f, rwY = 0.12f),
            handedness = Handedness.RIGHT,
            swingSensitivity = 1f,
            canHitNow = false,
            isSmashWindowOpen = false,
            isPreServe = false,
            isTouchFallback = false,
            allowOverheadAction = true,
            allowExitHomeGesture = true,
            handsFreeMode = true
        )
        assertTrue(res.overheadConfirmed)
    }
}
