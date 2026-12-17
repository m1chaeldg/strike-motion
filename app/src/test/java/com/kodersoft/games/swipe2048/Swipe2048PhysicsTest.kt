package com.kodersoft.games.swipe2048

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Swipe2048PhysicsTest {

    @Test
    fun slideLine_mergesAdjacentPairsAndScores() {
        val (slid, pts) = Swipe2048Physics.slideLine(listOf(2, 2, 4, 4))
        assertEquals(listOf(4, 8, 0, 0), slid)
        assertEquals(12, pts)
    }

    @Test
    fun move_andCanMove_detectsValidAndFullBoards() {
        val grid = listOf(
            2, 2, 0, 0,
            0, 0, 0, 0,
            0, 0, 0, 0,
            0, 0, 0, 0
        )
        val res = Swipe2048Physics.move(grid, SwipeDirection.LEFT)
        assertTrue(res.moved)
        assertEquals(4, res.grid[0])
        assertEquals(4, res.pointsEarned)

        val locked = listOf(
            2, 4, 2, 4,
            4, 2, 4, 2,
            2, 4, 2, 4,
            4, 2, 4, 2
        )
        assertFalse(Swipe2048Physics.canMove(locked))
    }

    @Test
    fun calibration_requires3Seconds() {
        val processor = Swipe2048GestureProcessor()
        val pose = PoseSnapshot(timestampMs = 0L, rightWrist = JointPoint(0.50f, 0.50f, 0.9f))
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
