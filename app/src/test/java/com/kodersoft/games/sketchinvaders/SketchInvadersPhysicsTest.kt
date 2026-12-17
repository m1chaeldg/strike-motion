package com.kodersoft.games.sketchinvaders

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SketchInvadersPhysicsTest {

    @Test
    fun buildWave_spawnsSquadronAndBossesOnWave3() {
        val w1 = SketchInvadersPhysics.buildWave(1, bossRush = false)
        assertTrue(w1.size >= 10)
        assertFalse(w1.first().isBoss)

        val w3 = SketchInvadersPhysics.buildWave(3, bossRush = false)
        assertEquals(1, w3.size)
        assertTrue(w3.first().isBoss)
    }

    @Test
    fun gestureProcessor_detectsStandardBlasterAndMegaBeam() {
        val processor = SketchInvadersGestureProcessor()
        val oneHandUp = PoseSnapshot(
            timestampMs = 1000L,
            nose = JointPoint(0.45f, 0.2f, 0.9f),
            leftShoulder = JointPoint(0.40f, 0.35f, 0.9f),
            rightShoulder = JointPoint(0.50f, 0.35f, 0.9f),
            leftWrist = JointPoint(0.35f, 0.50f, 0.9f),
            rightWrist = JointPoint(0.55f, 0.20f, 0.9f)
        )
        val ship1 = processor.extractShip(oneHandUp, 0, is2P = false, nowMs = 1000L)
        assertNotNull(ship1)
        assertTrue(ship1!!.isFiring)
        assertFalse(ship1.isMegaBeam)

        val bothHandsUp = oneHandUp.copy(
            timestampMs = 1050L,
            leftWrist = JointPoint(0.35f, 0.20f, 0.9f)
        )
        val ship2 = processor.extractShip(bothHandsUp, 0, is2P = false, nowMs = 1050L)
        assertTrue(ship2!!.isFiring)
        assertTrue(ship2.isMegaBeam)
    }

    @Test
    fun calibration_requires3Seconds() {
        val processor = SketchInvadersGestureProcessor()
        val pose = PoseSnapshot(
            timestampMs = 0L,
            nose = JointPoint(0.5f, 0.2f, 0.9f),
            leftShoulder = JointPoint(0.4f, 0.35f, 0.9f),
            rightShoulder = JointPoint(0.6f, 0.35f, 0.9f)
        )
        var res = processor.updateCalibration(pose, null, requireTwo = false, nowMs = 1000L)
        assertFalse(res.completed)
        var t = 1100L
        while (t <= 4500L && !res.completed) {
            res = processor.updateCalibration(pose, null, requireTwo = false, nowMs = t)
            t += 100L
        }
        assertTrue(res.completed)
    }
}
