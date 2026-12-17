package com.kodersoft.games.slapshotblitz

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SlapshotBlitzPhysicsTest {
    @Test
    fun `launchPuck computes valid MPH and velocity toward net`() {
        val puck = SlapshotBlitzPhysics.launchPuck(
            id = 1L,
            playerIndex = 0,
            aimX = 0.35f,
            aimY = 0.22f,
            power = 0.8f,
            isOneTimer = false,
            isTwoPlayer = false
        )
        assertTrue(puck.speedMph in 60..120)
        assertTrue(puck.vy < 0f)
    }

    @Test
    fun `puck hitting corner target scores points and triggers goal light`() {
        var nextId = 10L
        val targets = SlapshotBlitzPhysics.createCornerTargets(1, SlapshotDifficulty.PRO) { nextId++ }
        val firstTarget = targets.first()
        val puck = ActivePuck(
            id = 1L,
            playerIndex = 0,
            x = firstTarget.x,
            y = firstTarget.y + 0.01f,
            z = 0.5f,
            vx = 0f,
            vy = -1.5f,
            vz = 0f,
            speedMph = 85
        )
        val state = SlapshotBlitzUiState(
            goalie = GoalieState(x = 0.72f),
            targets = targets,
            pucks = listOf(puck)
        )
        val (next, result) = SlapshotBlitzPhysics.stepFrame(state, 0.016f, Random(42)) { nextId++ }
        assertTrue(result.p1GoalScored)
        assertTrue(next.p1Score >= 100)
        assertTrue(next.goalLightTimer > 0f)
    }

    @Test
    fun `puck hitting goalie triggers rebound and resets combo`() {
        var nextId = 10L
        val puck = ActivePuck(
            id = 2L,
            playerIndex = 0,
            x = 0.5f,
            y = SlapshotBlitzPhysics.NET_BOTTOM - 0.02f,
            z = 0.5f,
            vx = 0f,
            vy = -1.0f,
            vz = 0f,
            speedMph = 75
        )
        val state = SlapshotBlitzUiState(
            p1Combo = 3,
            goalie = GoalieState(x = 0.5f, width = 0.2f),
            pucks = listOf(puck)
        )
        val (next, result) = SlapshotBlitzPhysics.stepFrame(state, 0.016f, Random(42)) { nextId++ }
        assertTrue(result.reboundTriggered)
        assertFalse(result.p1GoalScored)
        assertEquals(0, next.p1Combo)
        assertTrue(next.pucks.first().isRebound)
    }
}
