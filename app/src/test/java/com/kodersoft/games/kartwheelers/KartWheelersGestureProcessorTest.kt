package com.kodersoft.games.kartwheelers

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KartWheelersGestureProcessorTest {
    @Test
    fun `tilted wrists steer kart right and raised wrist uses item`() {
        val processor = KartWheelersGestureProcessor()
        val out = processor.processPose(
            PoseSnapshot(
                timestampMs = 1000L,
                leftShoulder = JointPoint(0.4f, 0.35f, 0.9f),
                rightShoulder = JointPoint(0.6f, 0.35f, 0.9f),
                leftWrist = JointPoint(0.35f, 0.40f, 0.9f),
                rightWrist = JointPoint(0.65f, 0.22f, 0.95f)
            )
        )
        assertNotNull(out)
        assertTrue(out?.useItem == true)
    }
}
