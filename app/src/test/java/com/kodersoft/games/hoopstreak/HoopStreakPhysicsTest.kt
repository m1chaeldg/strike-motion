package com.kodersoft.games.hoopstreak

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HoopStreakPhysicsTest {

    @Test
    fun onFireAndMoneyBallScoring_applies2xMultipliers() {
        assertEquals(2, HoopStreakPhysics.pointsForMake(isMoneyBall = false, nextStreak = 1))
        assertEquals(4, HoopStreakPhysics.pointsForMake(isMoneyBall = true, nextStreak = 1))
        assertEquals(4, HoopStreakPhysics.pointsForMake(isMoneyBall = false, nextStreak = 3))
        assertEquals(8, HoopStreakPhysics.pointsForMake(isMoneyBall = true, nextStreak = 3))
        assertTrue(HoopStreakPhysics.isMoneyBallShot(5))
        assertFalse(HoopStreakPhysics.isMoneyBallShot(4))
    }

    @Test
    fun hoopMovement_startsAfter30Seconds() {
        assertEquals(0.50f, HoopStreakPhysics.hoopXForElapsed(10f), 0.001f)
        assertTrue(HoopStreakPhysics.hoopXForElapsed(31.2f) != 0.50f)
    }

    @Test
    fun swishDetection_matchesRimBounds() {
        assertTrue(HoopStreakPhysics.isSwish(0.52f, 0.28f, 0.50f, 0.28f))
        assertFalse(HoopStreakPhysics.isSwish(0.75f, 0.28f, 0.50f, 0.28f))
    }

    @Test
    fun calibration_requires3Seconds() {
        val processor = HoopStreakGestureProcessor()
        val pose = PoseSnapshot(
            timestampMs = 0L,
            rightShoulder = JointPoint(0.5f, 0.35f, 0.9f),
            rightWrist = JointPoint(0.55f, 0.45f, 0.9f)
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
