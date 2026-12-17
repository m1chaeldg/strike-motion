package com.kodersoft.games.mazechomper

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MazeChomperPhysicsTest {

    @Test
    fun quantizeArmDirection_mapsCardinalsAndDeadzone() {
        assertEquals(MazeDirection.RIGHT, MazeChomperPhysics.quantizeArmDirection(0.25f, 0.0f))
        assertEquals(MazeDirection.LEFT, MazeChomperPhysics.quantizeArmDirection(-0.25f, 0.0f))
        assertEquals(MazeDirection.DOWN, MazeChomperPhysics.quantizeArmDirection(0.0f, 0.25f))
        assertEquals(MazeDirection.UP, MazeChomperPhysics.quantizeArmDirection(0.0f, -0.25f))
        // 45-degree diagonal falls inside 15-degree deadzone
        assertNull(MazeChomperPhysics.quantizeArmDirection(0.20f, 0.20f))
    }

    @Test
    fun defaultMaze_containsWallsPelletsAnd4PowerPellets() {
        val (walls, pellets, power) = MazeChomperPhysics.buildDefaultMaze()
        assertTrue(walls.isNotEmpty())
        assertTrue(pellets.isNotEmpty())
        assertEquals(4, power.size)
    }

    @Test
    fun levelProgression_increasesGhostSpeedAndShortensPowerDuration() {
        assertTrue(MazeChomperPhysics.ghostSpeedForLevel(3) > MazeChomperPhysics.ghostSpeedForLevel(1))
        assertTrue(MazeChomperPhysics.powerDurationForLevel(3) < MazeChomperPhysics.powerDurationForLevel(1))
    }

    @Test
    fun calibration_requires3Seconds() {
        val processor = MazeChomperGestureProcessor()
        val pose = PoseSnapshot(
            timestampMs = 0L,
            rightShoulder = JointPoint(0.5f, 0.35f, 0.9f),
            rightWrist = JointPoint(0.75f, 0.35f, 0.9f)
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
