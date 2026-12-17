package com.kodersoft.games.turbosprint

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TurboSprintPhysicsTest {
    @Test
    fun `collecting ring increments rings and fills boostMeter`() {
        var nextId = 10L
        val ring = TurboTrackItem(id = 1L, lane = 1, y = 0.77f, kind = "RING")
        val state = TurboSprintUiState(lane = 1, items = listOf(ring))
        val (next, result) = TurboSprintPhysics.stepFrame(state, 0.016f, Random(1)) { nextId++ }
        assertTrue(result.collectedRing)
        assertEquals(1, next.rings)
        assertTrue(next.boostMeter > 0f)
    }

    @Test
    fun `speed pad activates turboTimer`() {
        var nextId = 10L
        val pad = TurboTrackItem(id = 2L, lane = 1, y = 0.77f, kind = "SPEED_PAD")
        val state = TurboSprintUiState(lane = 1, items = listOf(pad))
        val (next, result) = TurboSprintPhysics.stepFrame(state, 0.016f, Random(1)) { nextId++ }
        assertTrue(result.hitSpeedPad)
        assertTrue(next.turboTimer > 0f)
    }
}
