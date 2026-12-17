package com.kodersoft.games.sluggerderby

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SluggerDerbyPhysicsTest {

    @Test
    fun evaluateSwing_crushesHomeRunOnGoodTimingAndBatSpeed() {
        val hr = SluggerDerbyPhysics.evaluateSwing(pitchZ = 1.2f, batSpeedShPerSec = 2.6f, windX = 0.2f)
        assertTrue(hr.contacted)
        assertTrue(hr.isHomeRun)
        assertTrue(hr.distanceFt >= SluggerDerbyPhysics.HOME_RUN_THRESHOLD_FT)

        val whiff = SluggerDerbyPhysics.evaluateSwing(pitchZ = 6.5f, batSpeedShPerSec = 2.6f, windX = 0f)
        assertFalse(whiff.contacted)
    }

    @Test
    fun advancePitch_movesPitchTowardPlateWithCurve() {
        val curve = IncomingPitch(1L, PitchType.CURVEBALL, z = 10f)
        val mid = SluggerDerbyPhysics.advancePitch(curve, 0.7f)
        assertTrue(mid.z < 10f)
        assertTrue(mid.x != 0.50f)
    }

    @Test
    fun calibration_requires3Seconds() {
        val processor = SluggerDerbyGestureProcessor()
        val pose = PoseSnapshot(
            timestampMs = 0L,
            leftWrist = JointPoint(0.45f, 0.50f, 0.9f),
            rightWrist = JointPoint(0.50f, 0.50f, 0.9f)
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
