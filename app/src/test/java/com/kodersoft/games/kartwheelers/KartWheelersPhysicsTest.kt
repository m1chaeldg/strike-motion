package com.kodersoft.games.kartwheelers

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class KartWheelersPhysicsTest {
    @Test
    fun `hitting boost pad activates boostTimer and increases speed`() {
        var nextId = 10L
        val pad = TrackObject(id = 1L, x = 0.5f, y = 0.77f, kind = "BOOST_PAD")
        val state = KartWheelersUiState(p1X = 0.5f, objects = listOf(pad))
        val (next, result) = KartWheelersPhysics.stepFrame(state, 0.016f, Random(1)) { nextId++ }
        assertTrue(result.hitBoost)
        assertTrue(next.boostTimer > 0f)
    }

    @Test
    fun `collecting item box populates heldItem`() {
        var nextId = 10L
        val box = TrackObject(id = 2L, x = 0.5f, y = 0.77f, kind = "ITEM_BOX")
        val state = KartWheelersUiState(p1X = 0.5f, objects = listOf(box))
        val (next, result) = KartWheelersPhysics.stepFrame(state, 0.016f, Random(1)) { nextId++ }
        assertTrue(result.pickedItem)
        assertTrue(next.heldItem != KartItem.NONE)
    }
}
