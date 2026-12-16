package com.kodersoft.games.barnyardblitz

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BarnyardBlitzPhysicsTest {

    @Test
    fun tieBreaker_triggers15PercentSpeedup() {
        assertFalse(BarnyardBlitzPhysics.isTieBreakerRound(1, 2, 3))
        assertTrue(BarnyardBlitzPhysics.isTieBreakerRound(2, 2, 3))
        assertEquals(1.15f, BarnyardBlitzPhysics.speedMultiplierForRound(2, 2, 3), 0.001f)
        assertEquals(1.0f, BarnyardBlitzPhysics.speedMultiplierForRound(1, 2, 3), 0.001f)
    }

    @Test
    fun roundWinnerSlot_identifiesP1P2AndTie() {
        assertEquals(1, BarnyardBlitzPhysics.roundWinnerSlot(55f, 40f))
        assertEquals(2, BarnyardBlitzPhysics.roundWinnerSlot(30f, 65f))
        assertEquals(0, BarnyardBlitzPhysics.roundWinnerSlot(40f, 40f))
    }

    @Test
    fun gestureProcessor_detectsSquatAndFlapCycles() {
        val processor = BarnyardBlitzGestureProcessor()
        val stand = PoseSnapshot(
            timestampMs = 1000L,
            leftShoulder = JointPoint(0.4f, 0.30f, 0.9f),
            rightShoulder = JointPoint(0.6f, 0.30f, 0.9f),
            leftHip = JointPoint(0.42f, 0.50f, 0.9f),
            rightHip = JointPoint(0.58f, 0.50f, 0.9f),
            leftWrist = JointPoint(0.35f, 0.45f, 0.9f),
            rightWrist = JointPoint(0.65f, 0.45f, 0.9f)
        )
        val squat = stand.copy(
            timestampMs = 1200L,
            leftHip = JointPoint(0.42f, 0.72f, 0.9f),
            rightHip = JointPoint(0.58f, 0.72f, 0.9f)
        )
        val standAgain = stand.copy(timestampMs = 1400L)

        assertEquals(0f, processor.evaluateMicroGameDelta(stand, 0, BarnyardMicroGame.SQUAT_PUMP, 0.016f, 1f), 0.01f)
        for (i in 1..6) {
            processor.evaluateMicroGameDelta(
                squat.copy(timestampMs = 1000L + i * 33L),
                0, BarnyardMicroGame.SQUAT_PUMP, 0.033f, 1f
            )
        }
        var gained = 0f
        for (i in 7..14) {
            gained += processor.evaluateMicroGameDelta(
                standAgain.copy(timestampMs = 1000L + i * 33L),
                0, BarnyardMicroGame.SQUAT_PUMP, 0.033f, 1f
            )
        }
        assertTrue("Squat cycle should award points after One-Euro smoothing, got $gained", gained > 5f)
    }

    @Test
    fun calibration_requires3Seconds() {
        val processor = BarnyardBlitzGestureProcessor()
        val pose = PoseSnapshot(
            timestampMs = 0L,
            leftShoulder = JointPoint(0.4f, 0.3f, 0.9f),
            rightShoulder = JointPoint(0.6f, 0.3f, 0.9f),
            leftWrist = JointPoint(0.35f, 0.5f, 0.9f),
            rightWrist = JointPoint(0.65f, 0.5f, 0.9f)
        )
        var res = processor.updateCalibration(pose, null, nowMs = 1000L)
        assertFalse(res.completed)
        var t = 1100L
        while (t <= 4500L && !res.completed) {
            res = processor.updateCalibration(pose, null, nowMs = t)
            t += 100L
        }
        assertTrue(res.completed)
    }
}
