package com.kodersoft.games.posemimic

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PoseMimicPhysicsTest {

    @Test
    fun evaluatePoseMatch_returnsHighScoreForMatchingVectors() {
        val tPose = PoseMimicPhysics.targetPoses.first { it.name == "T-Pose" }
        val exactMatch = PoseMimicPhysics.evaluatePoseMatch(-1f, 0f, 1f, 0f, tPose)
        val wrongMatch = PoseMimicPhysics.evaluatePoseMatch(0f, 1f, 0f, 1f, tPose)
        assertTrue(exactMatch >= PoseMimicPhysics.MATCH_THRESHOLD)
        assertFalse(wrongMatch >= PoseMimicPhysics.MATCH_THRESHOLD)
    }

    @Test
    fun calibration_requires3Seconds() {
        val processor = PoseMimicGestureProcessor()
        val pose = PoseSnapshot(
            timestampMs = 0L,
            leftShoulder = JointPoint(0.40f, 0.35f, 0.9f),
            rightShoulder = JointPoint(0.60f, 0.35f, 0.9f),
            leftWrist = JointPoint(0.20f, 0.35f, 0.9f),
            rightWrist = JointPoint(0.80f, 0.35f, 0.9f)
        )
        var res = processor.updateCalibration(pose, 1000L)
        assertFalse(res.completed)
        var t = 1100L
        while (t <= 4500L && !res.completed) {
            res = processor.updateCalibration(pose, t)
            t += 100L
        }
        assertTrue(res.completed)
        val ratio = processor.computeMatchRatio(pose.copy(timestampMs = 4600L), PoseMimicPhysics.targetPoses[0], 4600L)
        assertTrue(ratio >= PoseMimicPhysics.MATCH_THRESHOLD)
    }
}
