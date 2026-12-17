package com.kodersoft.games.courtkings

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CourtKingsGestureProcessorTest {
    @Test
    fun `upward wrist flick above shoulder triggers shot`() {
        val processor = CourtKingsGestureProcessor()
        processor.processPose(
            PoseSnapshot(
                timestampMs = 1000L,
                leftHip = JointPoint(0.45f, 0.6f, 0.9f),
                rightHip = JointPoint(0.55f, 0.6f, 0.9f),
                rightShoulder = JointPoint(0.52f, 0.35f, 0.9f),
                rightWrist = JointPoint(0.52f, 0.50f, 0.9f)
            )
        )
        val out = processor.processPose(
            PoseSnapshot(
                timestampMs = 1060L,
                leftHip = JointPoint(0.45f, 0.6f, 0.9f),
                rightHip = JointPoint(0.55f, 0.6f, 0.9f),
                rightShoulder = JointPoint(0.52f, 0.35f, 0.9f),
                rightWrist = JointPoint(0.52f, 0.22f, 0.95f)
            )
        )
        assertNotNull(out)
        assertTrue(out?.shotTriggered == true)
    }
}
