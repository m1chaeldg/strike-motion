package com.kodersoft.games.constellationmatch

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConstellationPhysicsTest {

    @Test
    fun updateTouchedNodes_connectsNodesWithinRadius() {
        val pattern = ConstellationPhysics.generatePattern(0)
        val first = pattern.nodes.first()
        val (updated, count) = ConstellationPhysics.updateTouchedNodes(pattern.nodes, listOf(first.x to first.y))
        assertEquals(1, count)
        assertTrue(updated.first().connected)
    }

    @Test
    fun calibration_requires3Seconds() {
        val processor = ConstellationGestureProcessor()
        val pose = PoseSnapshot(
            timestampMs = 0L,
            leftWrist = JointPoint(0.30f, 0.50f, 0.9f),
            rightWrist = JointPoint(0.70f, 0.50f, 0.9f)
        )
        var res = processor.updateCalibration(pose, 1000L)
        assertFalse(res.completed)
        var t = 1100L
        while (t <= 4500L && !res.completed) {
            res = processor.updateCalibration(pose, t)
            t += 100L
        }
        assertTrue(res.completed)
    }
}
