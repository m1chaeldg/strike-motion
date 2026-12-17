package com.kodersoft.games.stuntshotarena

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StuntShotArenaGestureProcessorTest {
    @Test
    fun `forward wrist snap triggers throw`() {
        val processor = StuntShotArenaGestureProcessor()
        val p1 = processor.processPose(
            PoseSnapshot(
                timestampMs = 1000L,
                rightShoulder = JointPoint(0.40f, 0.45f, 0.9f),
                rightWrist = JointPoint(0.45f, 0.40f, 0.9f)
            )
        )
        assertNotNull(p1)
        assertFalse(p1?.throwTriggered == true)

        val p2 = processor.processPose(
            PoseSnapshot(
                timestampMs = 1050L,
                rightShoulder = JointPoint(0.40f, 0.45f, 0.9f),
                rightWrist = JointPoint(0.68f, 0.30f, 0.95f)
            )
        )
        assertTrue(p2?.throwTriggered == true)
    }
}
