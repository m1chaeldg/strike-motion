package com.kodersoft.games.bonkburrow

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BonkBurrowPhysicsTest {

    @Test
    fun malletOverlap_detectsHitInsideRadiusInScreenHeightUnits() {
        val hit = BonkBurrowPhysics.isMalletOverlappingCritter(
            malletX = 0.50f,
            malletY = 0.50f,
            malletRadiusSh = BonkBurrowPhysics.MALLET_RADIUS_SH,
            holeX = 0.53f,
            holeY = 0.52f,
            aspectRatio = 16f / 9f
        )
        assertTrue("Mallet within 0.06+0.055 SH should bonk critter", hit)
    }

    @Test
    fun malletOverlap_missesOutsideRadius() {
        val hit = BonkBurrowPhysics.isMalletOverlappingCritter(
            malletX = 0.20f,
            malletY = 0.20f,
            malletRadiusSh = BonkBurrowPhysics.MALLET_RADIUS_SH,
            holeX = 0.65f,
            holeY = 0.65f,
            aspectRatio = 16f / 9f
        )
        assertFalse(hit)
    }

    @Test
    fun buildHoles_createsExpectedGridCounts() {
        assertEquals(9, BonkBurrowPhysics.buildHoles(BonkBurrowGridSize.GRID_3X3, isCompetitive2P = false).size)
        assertEquals(12, BonkBurrowPhysics.buildHoles(BonkBurrowGridSize.GRID_4X3, isCompetitive2P = false).size)
        val holes2p = BonkBurrowPhysics.buildHoles(BonkBurrowGridSize.GRID_3X3, isCompetitive2P = true)
        assertEquals(18, holes2p.size)
        assertEquals(9, holes2p.count { it.ownerSlot == 0 })
        assertEquals(9, holes2p.count { it.ownerSlot == 1 })
    }

    @Test
    fun difficultyProgression_shrinksDwellAndScalesSimultaneousPopups() {
        assertEquals(1.40f, BonkBurrowPhysics.dwellDurationForElapsed(0f), 0.01f)
        assertEquals(0.55f, BonkBurrowPhysics.dwellDurationForElapsed(80f), 0.01f)
        assertEquals(1, BonkBurrowPhysics.maxSimultaneousPopups(0f))
        assertEquals(2, BonkBurrowPhysics.maxSimultaneousPopups(15f))
        assertEquals(3, BonkBurrowPhysics.maxSimultaneousPopups(35f))
        assertEquals(4, BonkBurrowPhysics.maxSimultaneousPopups(55f))
    }

    @Test
    fun scoring_awardsDoubleForGoldenAndPenaltyForSpike() {
        assertEquals(10, BonkBurrowPhysics.scoreForBonk(CritterType.NORMAL, 1))
        assertEquals(20, BonkBurrowPhysics.scoreForBonk(CritterType.GOLDEN, 1))
        assertEquals(40, BonkBurrowPhysics.scoreForBonk(CritterType.GOLDEN, 5))
        assertEquals(-10, BonkBurrowPhysics.scoreForBonk(CritterType.SPIKED, 5))
    }

    @Test
    fun calibration_requires3SecondsWithHighConfidenceWrists() {
        val processor = BonkBurrowGestureProcessor()
        val goodPose = PoseSnapshot(
            timestampMs = 0L,
            leftWrist = JointPoint(0.35f, 0.5f, 0.9f),
            rightWrist = JointPoint(0.65f, 0.5f, 0.9f)
        )
        var res = processor.updateCalibration(goodPose, null, requireTwoPlayers = false, nowMs = 1000L)
        assertFalse(res.completed)

        var t = 1100L
        while (t <= 4500L && !res.completed) {
            res = processor.updateCalibration(goodPose, null, requireTwoPlayers = false, nowMs = t)
            t += 100L
        }
        assertTrue(res.completed)
        assertEquals(1f, res.progress, 0.01f)
    }

    @Test
    fun dwellSelection_confirmsAfter1200ms() {
        val processor = BonkBurrowGestureProcessor()
        val targets = listOf(BonkDwellTarget("rematch", 0.3f, 0.4f, 0.7f, 0.6f))
        val mallets = listOf(MalletCursor("p0_R", 0, 0.5f, 0.5f, active = true))

        val start = processor.updateDwell(mallets, targets, nowMs = 1000L)
        assertEquals("rematch", start.hoveredTargetId)
        assertNull(start.confirmedTargetId)

        val done = processor.updateDwell(mallets, targets, nowMs = 2250L)
        assertEquals("rematch", done.confirmedTargetId)
    }
}
