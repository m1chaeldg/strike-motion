package com.kodersoft.games.slapshotblitz

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SlapshotBlitzGestureProcessorTest {
    @Test
    fun `fast upward wrist sweep triggers slapshot action`() {
        val processor = SlapshotBlitzGestureProcessor()
        val p1 = PoseSnapshot(
            timestampMs = 1000L,
            rightWrist = JointPoint(0.55f, 0.78f, 0.9f),
            leftShoulder = JointPoint(0.42f, 0.35f, 0.9f),
            rightShoulder = JointPoint(0.58f, 0.35f, 0.9f)
        )
        assertNull(processor.processPose(p1))

        val p2 = PoseSnapshot(
            timestampMs = 1050L,
            rightWrist = JointPoint(0.45f, 0.42f, 0.95f),
            leftShoulder = JointPoint(0.42f, 0.34f, 0.9f),
            rightShoulder = JointPoint(0.58f, 0.36f, 0.9f)
        )
        val action = processor.processPose(p2)
        assertNotNull(action)
        assertTrue((action?.power ?: 0f) >= 0.25f)
    }

    @Test
    fun `reset clears prior wrist history`() {
        val processor = SlapshotBlitzGestureProcessor()
        processor.processPose(
            PoseSnapshot(timestampMs = 1000L, rightWrist = JointPoint(0.5f, 0.8f, 0.9f))
        )
        processor.reset()
        val afterReset = processor.processPose(
            PoseSnapshot(timestampMs = 1050L, rightWrist = JointPoint(0.5f, 0.3f, 0.9f))
        )
        assertNull(afterReset)
    }
}
