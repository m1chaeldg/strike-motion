package com.kodersoft.games.neongrind

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class NeonGrindPhysicsTest {
    @Test
    fun `skater overlapping rail triggers grind and increments combo`() {
        var nextId = 10L
        val rail = GrindRailItem(id = 1L, x = 0.50f, y = 0.75f, length = 0.16f, isHazard = false)
        val state = NeonGrindUiState(p1X = 0.50f, rails = listOf(rail))
        val (next, result) = NeonGrindPhysics.stepFrame(state, 0.016f, Random(1)) { nextId++ }
        assertTrue(result.grindScored)
        assertTrue(next.p1Grinding)
        assertEquals(1, next.combo)
    }

    @Test
    fun `skater jumping over hazard avoids wipeout`() {
        var nextId = 10L
        val hazard = GrindRailItem(id = 2L, x = 0.50f, y = 0.75f, length = 0.16f, isHazard = true)
        val state = NeonGrindUiState(p1X = 0.50f, p1AirTimer = 0.4f, combo = 3, rails = listOf(hazard))
        val (next, result) = NeonGrindPhysics.stepFrame(state, 0.016f, Random(1)) { nextId++ }
        assertEquals(false, result.hitHazard)
        assertEquals(3, next.combo)
    }
}
