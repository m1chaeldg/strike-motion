package com.kodersoft.games.rooftoprunner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RooftopRunnerPhysicsTest {
    @Test
    fun `collecting token increments tokens and score`() {
        var nextId = 10L
        val token = RooftopObstacle(id = 1L, lane = 1, y = 0.77f, kind = "TOKEN")
        val state = RooftopRunnerUiState(lane = 1, obstacles = listOf(token))
        val (next, result) = RooftopRunnerPhysics.stepFrame(state, 0.016f, Random(1)) { nextId++ }
        assertTrue(result.collectedToken)
        assertEquals(1, next.tokens)
        assertTrue(next.score >= 50)
    }

    @Test
    fun `jumping over chimney avoids losing life`() {
        var nextId = 10L
        val chimney = RooftopObstacle(id = 2L, lane = 1, y = 0.77f, kind = "CHIMNEY")
        val state = RooftopRunnerUiState(lane = 1, airTimer = 0.4f, lives = 3, obstacles = listOf(chimney))
        val (next, result) = RooftopRunnerPhysics.stepFrame(state, 0.016f, Random(1)) { nextId++ }
        assertEquals(false, result.hitObstacle)
        assertEquals(3, next.lives)
    }
}
