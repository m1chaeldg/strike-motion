package com.kodersoft.games.gridironrush

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GridironRushPhysicsTest {
    @Test
    fun `launchPass transitions to BALL_IN_AIR toward nearest receiver`() {
        val (recs, defs) = GridironRushPhysics.buildPlayEntities(25, Random(1))
        val state = GridironRushUiState(receivers = recs, defenders = defs)
        val next = GridironRushPhysics.launchPass(state, 0.20f)
        assertEquals(GridironPlayStage.BALL_IN_AIR, next.playStage)
        assertEquals(0.22f, next.passTargetX, 0.01f)
    }

    @Test
    fun `runner reaching 100 yards scores touchdown`() {
        val (recs, defs) = GridironRushPhysics.buildPlayEntities(95, Random(1))
        val state = GridironRushUiState(
            playStage = GridironPlayStage.RUNNER_RUSH,
            ballOnYard = 99,
            sprintBoost = 1f,
            receivers = recs,
            defenders = defs
        )
        val (next, result) = GridironRushPhysics.stepFrame(state, 0.2f, Random(1))
        assertTrue(result.touchdown)
        assertEquals(7, next.score)
        assertEquals(1, next.touchdowns)
    }
}
