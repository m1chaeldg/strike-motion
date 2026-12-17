package com.kodersoft.games.skyalphabet

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyAlphabetPhysicsTest {

    @Test
    fun stepFlyer_liftsOnFlapAndDetectsCloudHit() {
        val (_, yFlapped, vyFlapped) = SkyAlphabetPhysics.stepFlyer(0.5f, 0.5f, 0.2f, 0.5f, flapped = true, dtSec = 0.05f)
        assertTrue(vyFlapped < 0f)
        assertTrue(yFlapped < 0.5f)
        val cloud = LetterCloud(1L, 'C', 0.52f, yFlapped, 0f)
        assertTrue(SkyAlphabetPhysics.isCloudHit(0.5f, yFlapped, cloud))
    }

    @Test
    fun calibration_requires3Seconds() {
        val processor = SkyAlphabetGestureProcessor()
        val pose = PoseSnapshot(
            timestampMs = 0L,
            leftWrist = JointPoint(0.30f, 0.50f, 0.9f),
            rightWrist = JointPoint(0.70f, 0.50f, 0.9f)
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
