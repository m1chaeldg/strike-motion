package com.kodersoft.games.rooftoprunner

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RooftopRunnerGestureProcessorTest {
    @Test
    fun `upward wrist flick triggers grapple swing`() {
        val processor = RooftopRunnerGestureProcessor()
        processor.processPose(
            PoseSnapshot(
                timestampMs = 1000L,
                leftHip = JointPoint(0.25f, 0.55f, 0.9f),
                rightWrist = JointPoint(0.5f, 0.55f, 0.9f)
            )
        )
        val out = processor.processPose(
            PoseSnapshot(
                timestampMs = 1060L,
                leftHip = JointPoint(0.25f, 0.55f, 0.9f),
                rightWrist = JointPoint(0.5f, 0.22f, 0.95f)
            )
        )
        assertEquals(0, out?.lane)
        assertTrue(out?.grapple == true)
    }
}
