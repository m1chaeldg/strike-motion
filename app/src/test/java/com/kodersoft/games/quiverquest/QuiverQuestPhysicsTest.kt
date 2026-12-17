package com.kodersoft.games.quiverquest

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuiverQuestPhysicsTest {

    @Test
    fun bowTension_scalesWithHandSeparation() {
        assertEquals(0f, QuiverQuestPhysics.tensionFromHandDistance(0.05f), 0.001f)
        assertEquals(1f, QuiverQuestPhysics.tensionFromHandDistance(0.45f), 0.001f)
        assertTrue(QuiverQuestPhysics.arrowSpeedZForTension(1f) > QuiverQuestPhysics.arrowSpeedZForTension(0f))
    }

    @Test
    fun targetScoring_awardsBullseyeInnerOuterAndBalloon() {
        val target = ArcheryTarget(1L, 0, 0.5f, 0.5f, 0f, radiusSh = 0.08f, isBalloon = false)
        assertEquals(35, QuiverQuestPhysics.evaluateHitScore(0.50f, 0.50f, target, 16f / 9f))
        assertEquals(20, QuiverQuestPhysics.evaluateHitScore(0.50f, 0.54f, target, 16f / 9f))
        assertEquals(10, QuiverQuestPhysics.evaluateHitScore(0.50f, 0.57f, target, 16f / 9f))
        assertEquals(0, QuiverQuestPhysics.evaluateHitScore(0.50f, 0.70f, target, 16f / 9f))

        val balloon = target.copy(isBalloon = true)
        assertEquals(15, QuiverQuestPhysics.evaluateHitScore(0.50f, 0.50f, balloon, 16f / 9f))
    }

    @Test
    fun bowRelease_triggersArrowWhenDrawHandSnapsForward() {
        val processor = QuiverQuestGestureProcessor()
        val drawPose = PoseSnapshot(
            timestampMs = 1000L,
            leftWrist = JointPoint(0.50f, 0.50f, 0.9f),
            rightWrist = JointPoint(0.28f, 0.50f, 0.9f)
        )
        for (i in 0..5) {
            processor.processBow(drawPose.copy(timestampMs = 1000L + i * 33L), 0, 16f / 9f, 1000L + i * 33L)
        }
        val releasePose = drawPose.copy(rightWrist = JointPoint(0.49f, 0.50f, 0.9f))
        var released: Float? = null
        for (i in 6..12) {
            val u = processor.processBow(releasePose.copy(timestampMs = 1000L + i * 33L), 0, 16f / 9f, 1000L + i * 33L)
            if (u.releasedTension != null) released = u.releasedTension
        }
        assertNotNull("Snapping draw hand forward should fire arrow", released)
    }

    @Test
    fun calibration_requires3Seconds() {
        val processor = QuiverQuestGestureProcessor()
        val pose = PoseSnapshot(
            timestampMs = 0L,
            leftWrist = JointPoint(0.4f, 0.5f, 0.9f),
            rightWrist = JointPoint(0.6f, 0.5f, 0.9f)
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
