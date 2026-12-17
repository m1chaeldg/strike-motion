package com.kodersoft.games.reflexlab

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReflexLabPhysicsTest {

    @Test
    fun difficultyRamp_increasesEvery10Seconds() {
        assertEquals(0, ReflexLabPhysics.difficultyStepForElapsed(5f))
        assertEquals(2, ReflexLabPhysics.difficultyStepForElapsed(25f))
        assertTrue(ReflexLabPhysics.laserSpeedForElapsed(35f) > ReflexLabPhysics.laserSpeedForElapsed(5f))
        assertTrue(ReflexLabPhysics.boxSpawnIntervalForElapsed(35f) < ReflexLabPhysics.boxSpawnIntervalForElapsed(5f))
    }

    @Test
    fun dailyMix_cyclesThroughAllThreeDrills() {
        assertEquals(ReflexDrill.BOX_TOUCH, ReflexLabPhysics.drillForElapsed(ReflexGameMode.DAILY_MIX, ReflexDrill.BOX_TOUCH, 5f))
        assertEquals(ReflexDrill.LASER_DODGE, ReflexLabPhysics.drillForElapsed(ReflexGameMode.DAILY_MIX, ReflexDrill.BOX_TOUCH, 25f))
        assertEquals(ReflexDrill.CONE_SPRINT, ReflexLabPhysics.drillForElapsed(ReflexGameMode.DAILY_MIX, ReflexDrill.BOX_TOUCH, 45f))
    }

    @Test
    fun boxLaserAndConeChecks_workAsExpected() {
        val box = ReflexBoxTarget(1L, 0.5f, 0.5f)
        assertTrue(ReflexLabPhysics.isPointInBox(0.51f, 0.51f, box, 16f / 9f))
        assertFalse(ReflexLabPhysics.isPointInBox(0.85f, 0.85f, box, 16f / 9f))

        val laser = ReflexLaser(1L, y = 0.50f, vy = 0.3f)
        assertTrue(ReflexLabPhysics.isBodyHitByLaser(headY = 0.50f, hipY = 0.70f, laser = laser))
        assertFalse(ReflexLabPhysics.isBodyHitByLaser(headY = 0.25f, hipY = 0.75f, laser = laser))

        assertTrue(ReflexLabPhysics.isInConeZone(0.25f, targetLeft = true))
        assertFalse(ReflexLabPhysics.isInConeZone(0.50f, targetLeft = true))
        assertTrue(ReflexLabPhysics.isInConeZone(0.75f, targetLeft = false))
    }

    @Test
    fun calibration_requires3Seconds() {
        val processor = ReflexLabGestureProcessor()
        val pose = PoseSnapshot(
            timestampMs = 0L,
            nose = JointPoint(0.5f, 0.2f, 0.9f),
            leftWrist = JointPoint(0.35f, 0.5f, 0.9f),
            rightWrist = JointPoint(0.65f, 0.5f, 0.9f)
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
