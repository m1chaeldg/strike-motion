package com.kodersoft.games.puddlehopper

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PuddleHopperPhysicsTest {

    @Test
    fun isBubblePopped_andScoreSplash_workAsExpected() {
        val bubble = FloatingBubble(1L, 0.50f, 0.50f, -0.15f)
        assertTrue(PuddleHopperPhysics.isBubblePopped(bubble, 0.52f, 0.48f))
        assertFalse(PuddleHopperPhysics.isBubblePopped(bubble, 0.85f, 0.85f))
        assertTrue(PuddleHopperPhysics.scoreSplash(3) > PuddleHopperPhysics.scoreSplash(0))
    }

    @Test
    fun calibration_requires3Seconds() {
        val processor = PuddleHopperGestureProcessor()
        val pose = PoseSnapshot(
            timestampMs = 0L,
            leftShoulder = JointPoint(0.42f, 0.40f, 0.9f),
            rightShoulder = JointPoint(0.58f, 0.40f, 0.9f)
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
