package com.kodersoft.games.courtswing

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CourtSwingGestureProcessorTest {
    @Test
    fun `lateral wrist swing across hip triggers backhand`() {
        val processor = CourtSwingGestureProcessor()
        processor.processPose(
            PoseSnapshot(
                timestampMs = 1000L,
                leftHip = JointPoint(0.55f, 0.55f, 0.9f),
                rightHip = JointPoint(0.65f, 0.55f, 0.9f),
                rightShoulder = JointPoint(0.62f, 0.35f, 0.9f),
                rightWrist = JointPoint(0.62f, 0.52f, 0.9f)
            )
        )
        val out = processor.processPose(
            PoseSnapshot(
                timestampMs = 1060L,
                leftHip = JointPoint(0.55f, 0.55f, 0.9f),
                rightHip = JointPoint(0.65f, 0.55f, 0.9f),
                rightShoulder = JointPoint(0.62f, 0.35f, 0.9f),
                rightWrist = JointPoint(0.42f, 0.50f, 0.95f)
            )
        )
        assertNotNull(out?.shotType)
        assertEquals(CourtSwingShotType.BACKHAND, out?.shotType)
    }

    @Test
    fun `reset clears swing velocity history`() {
        val processor = CourtSwingGestureProcessor()
        processor.processPose(
            PoseSnapshot(timestampMs = 1000L, rightWrist = JointPoint(0.7f, 0.5f, 0.9f))
        )
        processor.reset()
        val out = processor.processPose(
            PoseSnapshot(timestampMs = 1050L, rightWrist = JointPoint(0.3f, 0.5f, 0.9f))
        )
        assertNull(out?.shotType)
    }
}
