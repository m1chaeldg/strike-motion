package com.kodersoft.games.turbosprint

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TurboSprintGestureProcessorTest {
    @Test
    fun `raised wrist above shoulder triggers turbo and torso selects lane`() {
        val processor = TurboSprintGestureProcessor()
        val out = processor.processPose(
            PoseSnapshot(
                timestampMs = 1000L,
                leftShoulder = JointPoint(0.72f, 0.35f, 0.9f),
                rightShoulder = JointPoint(0.84f, 0.35f, 0.9f),
                rightWrist = JointPoint(0.80f, 0.20f, 0.95f)
            )
        )
        assertEquals(2, out?.lane)
        assertTrue(out?.triggerTurbo == true)
    }
}
