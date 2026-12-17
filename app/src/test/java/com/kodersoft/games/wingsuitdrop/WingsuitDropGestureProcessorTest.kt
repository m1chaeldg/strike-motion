package com.kodersoft.games.wingsuitdrop

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WingsuitDropGestureProcessorTest {
    @Test
    fun `narrow wrist span triggers tuck dive`() {
        val processor = WingsuitDropGestureProcessor()
        val tucked = processor.processPose(
            PoseSnapshot(
                timestampMs = 1000L,
                leftWrist = JointPoint(0.45f, 0.5f, 0.9f),
                rightWrist = JointPoint(0.55f, 0.5f, 0.9f)
            )
        )
        assertTrue(tucked?.isTucked == true)
    }

    @Test
    fun `wide wrist span triggers glide`() {
        val processor = WingsuitDropGestureProcessor()
        val glide = processor.processPose(
            PoseSnapshot(
                timestampMs = 1000L,
                leftWrist = JointPoint(0.20f, 0.5f, 0.9f),
                rightWrist = JointPoint(0.80f, 0.5f, 0.9f)
            )
        )
        assertFalse(glide?.isTucked == true)
    }
}
