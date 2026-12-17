package com.kodersoft.games.gridironrush

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GridironRushGestureProcessorTest {
    @Test
    fun `upward wrist snap triggers QB throw`() {
        val processor = GridironRushGestureProcessor()
        processor.processPose(
            PoseSnapshot(timestampMs = 1000L, rightWrist = JointPoint(0.6f, 0.55f, 0.9f))
        )
        val out = processor.processPose(
            PoseSnapshot(timestampMs = 1060L, rightWrist = JointPoint(0.62f, 0.25f, 0.95f))
        )
        assertNotNull(out)
        assertTrue(out?.throwTriggered == true)
    }
}
