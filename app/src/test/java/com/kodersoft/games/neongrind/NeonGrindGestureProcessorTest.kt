package com.kodersoft.games.neongrind

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NeonGrindGestureProcessorTest {
    @Test
    fun `upward hip lift triggers jump`() {
        val processor = NeonGrindGestureProcessor()
        processor.processPose(
            PoseSnapshot(
                timestampMs = 1000L,
                leftShoulder = JointPoint(0.42f, 0.35f, 0.9f),
                rightShoulder = JointPoint(0.58f, 0.35f, 0.9f),
                leftHip = JointPoint(0.45f, 0.62f, 0.9f)
            )
        )
        val out = processor.processPose(
            PoseSnapshot(
                timestampMs = 1080L,
                leftShoulder = JointPoint(0.42f, 0.25f, 0.9f),
                rightShoulder = JointPoint(0.58f, 0.25f, 0.9f),
                leftHip = JointPoint(0.45f, 0.48f, 0.95f)
            )
        )
        assertNotNull(out)
        assertTrue(out?.jumped == true)
    }
}
