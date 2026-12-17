package com.kodersoft.games.skyglider

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyGliderPhysicsTest {

    @Test
    fun stepGlider_banksAndClimbsAndBoostsSpeed() {
        val initial = GliderState(x = 0.5f, y = 0.5f, boostRemainingSec = 1.0f)
        val next = SkyGliderPhysics.stepGlider(
            glider = initial,
            bankRad = 0.6f,
            pitchInput = 0.8f,
            windX = 0f,
            dtSec = 0.1f
        )
        assertTrue(next.x > initial.x)
        assertTrue(next.y < initial.y)
        assertTrue(next.speedKts > SkyGliderPhysics.BASE_SPEED_KTS)
    }

    @Test
    fun checkRingPass_detectsHitAndScoresWithCombo() {
        val glider = GliderState(x = 0.5f, y = 0.5f)
        val hitRing = SkyRing(id = 1L, x = 0.52f, y = 0.48f, z = 0.05f, radius = 0.14f, isGolden = true)
        val missRing = SkyRing(id = 2L, x = 0.85f, y = 0.85f, z = 0.05f, radius = 0.12f)
        assertTrue(SkyGliderPhysics.checkRingPass(glider, hitRing))
        assertFalse(SkyGliderPhysics.checkRingPass(glider, missRing))
        assertTrue(SkyGliderPhysics.scoreForRing(combo = 4, isGolden = true) > SkyGliderPhysics.scoreForRing(combo = 0, isGolden = false))
    }

    @Test
    fun calibration_requires3SecondsAndExtractsWingControl() {
        val processor = SkyGliderGestureProcessor()
        val pose = PoseSnapshot(
            timestampMs = 0L,
            leftShoulder = JointPoint(0.42f, 0.40f, 0.9f),
            rightShoulder = JointPoint(0.58f, 0.40f, 0.9f),
            leftWrist = JointPoint(0.20f, 0.30f, 0.9f),
            rightWrist = JointPoint(0.80f, 0.45f, 0.9f)
        )
        var res = processor.updateCalibration(pose, 1000L)
        assertFalse(res.completed)
        var t = 1100L
        while (t <= 4500L && !res.completed) {
            res = processor.updateCalibration(pose, t)
            t += 100L
        }
        assertTrue(res.completed)
        val control = processor.extractWingControl(pose.copy(timestampMs = 4600L), 4600L)
        assertNotNull(control)
    }
}
