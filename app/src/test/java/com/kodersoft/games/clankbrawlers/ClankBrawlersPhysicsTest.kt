package com.kodersoft.games.clankbrawlers

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClankBrawlersPhysicsTest {

    @Test
    fun springArmController_convergesTowardTargetAngle() {
        val next = ClankBrawlersPhysics.stepSpringArmAngle(0f, 1.0f, 0.05f)
        assertTrue(next > 0.4f && next <= 1.0f)
    }

    @Test
    fun headButtonHitDetection_triggersWhenFistReachesOpponentHead() {
        val bot2 = ClankRobot(1, x = 0.60f, y = 0.65f)
        val headY = bot2.y - ClankBrawlersPhysics.HEAD_BUTTON_OFFSET_SH
        assertTrue(ClankBrawlersPhysics.hitsHeadButton(0.60f, headY, bot2, 16f / 9f))
        assertFalse(ClankBrawlersPhysics.hitsHeadButton(0.20f, headY, bot2, 16f / 9f))
    }

    @Test
    fun hazardCycle_rotatesAcrossRounds() {
        assertEquals(ClankHazard.NONE, ClankBrawlersPhysics.hazardForRound(1))
        assertEquals(ClankHazard.CONVEYOR, ClankBrawlersPhysics.hazardForRound(2))
        assertEquals(ClankHazard.LOW_GRAVITY, ClankBrawlersPhysics.hazardForRound(3))
    }

    @Test
    fun calibration_requires3Seconds() {
        val processor = ClankBrawlersGestureProcessor()
        val pose = PoseSnapshot(
            timestampMs = 0L,
            leftShoulder = JointPoint(0.4f, 0.35f, 0.9f),
            rightShoulder = JointPoint(0.6f, 0.35f, 0.9f),
            leftWrist = JointPoint(0.35f, 0.50f, 0.9f),
            rightWrist = JointPoint(0.65f, 0.50f, 0.9f)
        )
        var res = processor.updateCalibration(pose, 1000L)
        assertFalse(res.completed)
        var t = 1100L
        while (t <= 4500L && !res.completed) {
            res = processor.updateCalibration(pose, t)
            t += 100L
        }
        assertTrue(res.completed)
    }
}
