package com.kodersoft.games.courtkings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CourtKingsPhysicsTest {
    @Test
    fun `attemptShot from corner yields 3 points`() {
        val state = CourtKingsUiState(p1Y = 0.78f)
        val arc = CourtKingsPhysics.attemptShot(
            state = state,
            shooterIndex = 0,
            shooterX = 0.20f,
            heat = 0.5f,
            defenderX = 0.5f,
            defenderContesting = false,
            random = Random(1)
        )
        assertTrue(arc.active)
        assertEquals(3, arc.pointsValue)
    }

    @Test
    fun `shot clock violation switches possession`() {
        val state = CourtKingsUiState(possessionIndex = 0, shotClockSec = 0.01f)
        val (next, result) = CourtKingsPhysics.stepFrame(state, 0.05f, Random(1))
        assertTrue(result.turnover)
        assertEquals(1, next.possessionIndex)
        assertEquals(24f, next.shotClockSec, 0.01f)
    }
}
