package com.kodersoft.games.stuntshotarena

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StuntShotArenaPhysicsTest {
    @Test
    fun `trajectory preview returns 16 points`() {
        val pts = StuntShotArenaPhysics.computeTrajectoryPreview(-45f, 0.8f, StuntProjectileType.BASKETBALL)
        assertEquals(16, pts.size)
    }

    @Test
    fun `projectile hitting target advances stage and awards points`() {
        val proj = StuntProjectileState(
            playerIndex = 0,
            x = 0.78f,
            y = 0.36f,
            vx = 0.2f,
            vy = 0f,
            active = true,
            bounces = 2
        )
        val state = StuntShotUiState(
            stageNumber = 1,
            targetX = 0.78f,
            targetY = 0.36f,
            projectile = proj
        )
        val (next, result) = StuntShotArenaPhysics.stepFrame(state, 0.016f)
        assertTrue(result.scoredTarget)
        assertTrue(next.p1Score > 0)
        assertEquals(2, next.stageNumber)
        assertFalse(next.projectile.active)
    }

    @Test
    fun `trampoline bounce increments bounce count`() {
        val obs = listOf(StuntObstacle(1L, 0.5f, 0.78f, 0.2f, "TRAMPOLINE"))
        val proj = StuntProjectileState(x = 0.5f, y = 0.77f, vx = 0.1f, vy = 0.8f, active = true)
        val state = StuntShotUiState(obstacles = obs, projectile = proj)
        val (next, result) = StuntShotArenaPhysics.stepFrame(state, 0.016f)
        assertTrue(result.bounced)
        assertEquals(1, next.projectile.bounces)
        assertTrue(next.projectile.vy < 0f)
    }
}
