package com.kodersoft.games.wingsuitdrop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class WingsuitDropPhysicsTest {
    @Test
    fun `flying through hoop awards points and increments combo`() {
        var nextId = 10L
        val hoop = SkyHoopEntity(id = 1L, x = 0.5f, y = 0.55f, zDepth = 0.99f, radius = 0.1f, kind = "HOOP")
        val state = WingsuitDropUiState(p1X = 0.5f, p1Y = 0.55f, entities = listOf(hoop))
        val (next, result) = WingsuitDropPhysics.stepFrame(state, 0.05f, Random(1)) { nextId++ }
        assertTrue(result.hoopCleared)
        assertEquals(1, next.combo)
        assertTrue(next.p1Score >= 175)
    }

    @Test
    fun `tucked dive increases speed MPH`() {
        var nextId = 10L
        val state = WingsuitDropUiState(isTucked = true, altitudeMeters = 1000f)
        val (next, _) = WingsuitDropPhysics.stepFrame(state, 0.016f, Random(1)) { nextId++ }
        assertEquals(168, next.speedMph)
    }
}
