package com.kodersoft.games.jumptrivia

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JumpTriviaPhysicsTest {

    @Test
    fun xToZoneIndex_andScoreAnswer_computeZonesAndDoubleFinalRound() {
        assertEquals(0, JumpTriviaPhysics.xToZoneIndex(0.10f))
        assertEquals(3, JumpTriviaPhysics.xToZoneIndex(0.90f))
        val normal = JumpTriviaPhysics.scoreAnswer(true, streak = 2, isFinalRound = false, remainingSec = 5f)
        val finalRound = JumpTriviaPhysics.scoreAnswer(true, streak = 2, isFinalRound = true, remainingSec = 5f)
        assertEquals(normal * 2, finalRound)
        assertEquals(0, JumpTriviaPhysics.scoreAnswer(false, streak = 2, isFinalRound = true, remainingSec = 5f))
    }

    @Test
    fun calibration_requires3Seconds() {
        val processor = JumpTriviaGestureProcessor()
        val pose = PoseSnapshot(
            timestampMs = 0L,
            leftShoulder = JointPoint(0.42f, 0.40f, 0.9f),
            rightShoulder = JointPoint(0.58f, 0.40f, 0.9f),
            leftHip = JointPoint(0.45f, 0.62f, 0.9f),
            rightHip = JointPoint(0.55f, 0.62f, 0.9f)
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
