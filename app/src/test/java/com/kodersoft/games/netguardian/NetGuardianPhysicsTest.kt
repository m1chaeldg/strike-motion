package com.kodersoft.games.netguardian

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetGuardianPhysicsTest {

    @Test
    fun evaluateSave_detectsHandSaveAndTwoHandCatch() {
        val leftHand = LimbCapsule("p0_l_hand", 0, 0.48f, 0.50f, 0.48f, 0.50f, 0.055f, isHand = true)
        val rightHand = LimbCapsule("p0_r_hand", 0, 0.52f, 0.50f, 0.52f, 0.50f, 0.055f, isHand = true)

        val single = NetGuardianPhysics.evaluateSave(0.49f, 0.50f, listOf(leftHand), aspectRatio = 16f / 9f)
        assertTrue(single.saved)
        assertTrue(single.isHandSave)
        assertFalse(single.isTwoHandCatch)

        val twoHand = NetGuardianPhysics.evaluateSave(0.50f, 0.50f, listOf(leftHand, rightHand), aspectRatio = 16f / 9f)
        assertTrue(twoHand.saved)
        assertTrue(twoHand.isTwoHandCatch)
    }

    @Test
    fun evaluateSave_detectsBodyBlockAndMissesOutOfReach() {
        val torso = LimbCapsule("p0_torso", 0, 0.50f, 0.35f, 0.50f, 0.55f, 0.065f, isHand = false)
        val block = NetGuardianPhysics.evaluateSave(0.51f, 0.45f, listOf(torso), aspectRatio = 16f / 9f)
        assertTrue(block.saved)
        assertFalse(block.isHandSave)

        val miss = NetGuardianPhysics.evaluateSave(0.85f, 0.25f, listOf(torso), aspectRatio = 16f / 9f)
        assertFalse(miss.saved)
    }

    @Test
    fun advanceShot_movesFromZ10ToZ0WithCurveballOffset() {
        val shot = IncomingShot(
            id = 1L,
            startX = 0.5f,
            startY = 0.5f,
            targetX = 0.5f,
            targetY = 0.5f,
            z = 10f,
            speedZPerSec = 5f,
            spinType = ShotSpinType.CURVEBALL,
            curveAmplitude = 0.12f
        )
        val mid = NetGuardianPhysics.advanceShot(shot, dtSec = 1.0f)
        assertEquals(5.0f, mid.z, 0.01f)
        assertTrue("Curveball should bend laterally at mid-flight", mid.currentX > 0.58f)

        val end = NetGuardianPhysics.advanceShot(mid, dtSec = 1.0f)
        assertEquals(0.0f, end.z, 0.01f)
        assertEquals(0.50f, end.currentX, 0.01f)
    }

    @Test
    fun difficultyScaling_increasesSpeedAndReducesInterval() {
        assertTrue(NetGuardianPhysics.shotSpeedZForElapsed(50f) > NetGuardianPhysics.shotSpeedZForElapsed(0f))
        assertTrue(NetGuardianPhysics.spawnIntervalForElapsed(50f) < NetGuardianPhysics.spawnIntervalForElapsed(0f))
    }

    @Test
    fun calibration_requires3SecondsFullBodyConfidence() {
        val processor = NetGuardianGestureProcessor()
        val pose = PoseSnapshot(
            timestampMs = 0L,
            nose = JointPoint(0.5f, 0.2f, 0.9f),
            leftShoulder = JointPoint(0.4f, 0.3f, 0.9f),
            rightShoulder = JointPoint(0.6f, 0.3f, 0.9f),
            leftWrist = JointPoint(0.35f, 0.5f, 0.9f),
            rightWrist = JointPoint(0.65f, 0.5f, 0.9f)
        )
        var res = processor.updateCalibration(pose, null, requireTwoPlayers = false, nowMs = 1000L)
        assertFalse(res.completed)
        var t = 1100L
        while (t <= 4500L && !res.completed) {
            res = processor.updateCalibration(pose, null, requireTwoPlayers = false, nowMs = t)
            t += 100L
        }
        assertTrue(res.completed)
    }
}
