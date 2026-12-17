package com.kodersoft.games.flamehop

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlameHopPhysicsTest {

    @Test
    fun isHazardColliding_clearsWhenJumpExceedsThreshold() {
        assertFalse(FlameHopPhysics.isHazardColliding(sweeperX = 0.50f, playerX = 0.51f, playerJumpSh = 0.11f))
        assertTrue(FlameHopPhysics.isHazardColliding(sweeperX = 0.50f, playerX = 0.51f, playerJumpSh = 0.02f))
        assertFalse(FlameHopPhysics.isHazardColliding(sweeperX = 0.20f, playerX = 0.51f, playerJumpSh = 0.00f))
    }

    @Test
    fun calibration_requires3SecondsAndMeasuresJump() {
        val processor = FlameHopGestureProcessor()
        val standPose = PoseSnapshot(
            timestampMs = 0L,
            leftHip = JointPoint(0.45f, 0.60f, 0.9f),
            rightHip = JointPoint(0.55f, 0.60f, 0.9f)
        )
        var res = processor.updateCalibration(standPose, 1000L)
        assertFalse(res.completed)
        var t = 1100L
        while (t <= 4500L && !res.completed) {
            res = processor.updateCalibration(standPose, t)
            t += 100L
        }
        assertTrue(res.completed)

        val jumpPose = standPose.copy(
            timestampMs = 4600L,
            leftHip = JointPoint(0.45f, 0.45f, 0.9f),
            rightHip = JointPoint(0.55f, 0.45f, 0.9f)
        )
        val jumpHeight = processor.measureJumpHeightSh(jumpPose, 4600L)
        assertTrue(jumpHeight >= FlameHopPhysics.JUMP_CLEAR_THRESHOLD_SH)
    }
}
