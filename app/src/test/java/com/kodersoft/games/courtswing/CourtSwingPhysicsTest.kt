package com.kodersoft.games.courtswing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CourtSwingPhysicsTest {
    @Test
    fun `serveBall launches ball toward opponent side`() {
        val ball = CourtSwingPhysics.serveBall(0, 0.5f, 0.65f, CourtSwingShotType.SERVE)
        assertTrue(ball.inPlay)
        assertTrue(ball.movingTowardTop)
        assertTrue(ball.vy < 0f)
    }

    @Test
    fun `tryReturnShot succeeds when ball is within reach on player side`() {
        val ball = TennisBallState(
            x = 0.52f,
            y = 0.72f,
            movingTowardTop = false,
            inPlay = true
        )
        val state = CourtSwingUiState(p1X = 0.50f, ball = ball)
        val returned = CourtSwingPhysics.tryReturnShot(state, 0, 0.35f, CourtSwingShotType.FOREHAND)
        assertNotNull(returned)
        assertTrue(returned?.movingTowardTop == true)
    }

    @Test
    fun `ball past top baseline awards point to P1`() {
        val ball = TennisBallState(
            x = 0.5f,
            y = CourtSwingPhysics.TOP_BASELINE - 0.08f,
            movingTowardTop = true,
            inPlay = true
        )
        val state = CourtSwingUiState(ball = ball)
        val (next, result) = CourtSwingPhysics.stepFrame(state, 0.016f, Random(7))
        assertEquals(0, result.pointWinner)
        assertEquals(1, next.p1Points)
        assertFalse(next.ball.inPlay)
    }
}
