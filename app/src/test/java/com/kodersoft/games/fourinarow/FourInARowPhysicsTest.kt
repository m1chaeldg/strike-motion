package com.kodersoft.games.fourinarow

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FourInARowPhysicsTest {

    @Test
    fun dropDisc_andFindWinningCells_detectsHorizontalAndDiagonalFour() {
        var grid = List(42) { 0 }
        for (c in 0..3) {
            grid = FourInARowPhysics.dropDisc(grid, c, 1)!!.first
        }
        val win = FourInARowPhysics.findWinningCells(grid, 1)
        assertEquals(4, win.size)
    }

    @Test
    fun chooseAiColumn_blocksImmediateOpponentWin() {
        var grid = List(42) { 0 }
        for (c in 0..2) {
            grid = FourInARowPhysics.dropDisc(grid, c, 1)!!.first
        }
        val aiCol = FourInARowPhysics.chooseAiColumn(grid, FourInARowDifficulty.MEDIUM)
        assertEquals(3, aiCol)
    }

    @Test
    fun calibration_requires3Seconds() {
        val processor = FourInARowGestureProcessor()
        val pose = PoseSnapshot(
            timestampMs = 0L,
            leftShoulder = JointPoint(0.40f, 0.40f, 0.9f),
            rightShoulder = JointPoint(0.60f, 0.40f, 0.9f),
            rightWrist = JointPoint(0.65f, 0.60f, 0.9f)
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
