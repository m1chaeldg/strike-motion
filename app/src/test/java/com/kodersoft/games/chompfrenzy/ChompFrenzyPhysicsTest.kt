package com.kodersoft.games.chompfrenzy

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChompFrenzyPhysicsTest {

    @Test
    fun isSwallowed_detectsItemNearExtendedHippoMouth() {
        val hippo = HippoSlot(0, "P1", 0.14f, 0.86f, neckExtension = 1.0f, stunSec = 0f)
        val (mx, my) = ChompFrenzyPhysics.hippoMouthPosition(hippo)
        val golden = PitItem(1L, mx, my, 0f, 0f, PitItemType.GOLDEN)
        assertTrue(ChompFrenzyPhysics.isSwallowed(hippo, golden))
        assertEquals(3, ChompFrenzyPhysics.pointsForItem(PitItemType.GOLDEN))
    }

    @Test
    fun calibration_andChompCycleDetection() {
        val processor = ChompFrenzyGestureProcessor()
        val openPose = PoseSnapshot(
            timestampMs = 0L,
            leftWrist = JointPoint(0.30f, 0.30f, 0.9f),
            rightWrist = JointPoint(0.70f, 0.60f, 0.9f)
        )
        var res = processor.updateCalibration(openPose, 1000L)
        assertFalse(res.completed)
        var t = 1100L
        while (t <= 4500L && !res.completed) {
            res = processor.updateCalibration(openPose, t)
            t += 100L
        }
        assertTrue(res.completed)

        processor.detectChompCycle(openPose.copy(timestampMs = 4600L), 4600L)
        var chomped = false
        for (step in 1..10) {
            val ts = 4600L + step * 33L
            val closedPose = openPose.copy(
                timestampMs = ts,
                leftWrist = JointPoint(0.50f, 0.45f, 0.9f),
                rightWrist = JointPoint(0.52f, 0.46f, 0.9f)
            )
            if (processor.detectChompCycle(closedPose, ts)) {
                chomped = true
                break
            }
        }
        assertTrue(chomped)
    }
}
