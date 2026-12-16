package com.kodersoft

import com.kodersoft.engine.JuglrPhysicsEngine
import com.kodersoft.model.JointPoint
import com.kodersoft.model.JuglrCollider
import com.kodersoft.model.JuglrLimbKind
import com.kodersoft.model.JuglrObject
import com.kodersoft.model.JuglrObjectKind
import com.kodersoft.model.JuglrPhase
import com.kodersoft.model.PoseSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JuglrPhysicsUnitTest {

    @Test
    fun progressionPhasesAndChaosGravityScaleCorrectly() {
        assertEquals(JuglrPhase.WARM_UP, JuglrPhysicsEngine.phaseForTime(0f))
        assertEquals(JuglrPhase.RHYTHM, JuglrPhysicsEngine.phaseForTime(25f))
        assertEquals(JuglrPhase.JUGGLER, JuglrPhysicsEngine.phaseForTime(75f))
        assertEquals(JuglrPhase.CHAOS, JuglrPhysicsEngine.phaseForTime(125f))

        assertEquals(1.0f, JuglrPhysicsEngine.gravityMultiplierForTime(119f), 0.001f)
        assertEquals(1.0f, JuglrPhysicsEngine.gravityMultiplierForTime(125f), 0.001f)
        assertTrue(JuglrPhysicsEngine.gravityMultiplierForTime(155f) > 1.0f)
        assertTrue(
            JuglrPhysicsEngine.gravityMultiplierForTime(1000f) <= JuglrPhysicsEngine.MAX_GRAVITY_SCALE
        )
    }

    @Test
    fun buildCollidersCreatesHeadTorsoHandsAndKnees() {
        val pose = PoseSnapshot(
            timestampMs = 1000L,
            nose = JointPoint(0.5f, 0.2f, 0.9f),
            leftEar = JointPoint(0.47f, 0.2f, 0.9f),
            rightEar = JointPoint(0.53f, 0.2f, 0.9f),
            leftShoulder = JointPoint(0.42f, 0.32f, 0.9f),
            rightShoulder = JointPoint(0.58f, 0.32f, 0.9f),
            leftElbow = JointPoint(0.36f, 0.44f, 0.9f),
            rightElbow = JointPoint(0.64f, 0.44f, 0.9f),
            leftWrist = JointPoint(0.32f, 0.52f, 0.9f),
            rightWrist = JointPoint(0.68f, 0.52f, 0.9f),
            leftHip = JointPoint(0.44f, 0.56f, 0.9f),
            rightHip = JointPoint(0.56f, 0.56f, 0.9f),
            leftKnee = JointPoint(0.44f, 0.74f, 0.9f),
            rightKnee = JointPoint(0.56f, 0.74f, 0.9f)
        )
        val colliders = JuglrPhysicsEngine.buildColliders(pose, null, 1f / 60f, 16f / 9f)
        assertTrue(colliders.any { it.limb == JuglrLimbKind.HEAD })
        assertTrue(colliders.any { it.limb == JuglrLimbKind.TORSO && it.limb.isPassive })
        assertTrue(colliders.any {
            it is JuglrCollider.Circle &&
                it.limb == JuglrLimbKind.HAND_RIGHT &&
                it.radius == JuglrPhysicsEngine.HAND_RADIUS_SH
        })
        assertTrue(colliders.any { it.limb == JuglrLimbKind.KNEE_LEFT })
    }

    @Test
    fun handHitAppliesUpwardPopAndDoubleHitCooldown() {
        val hand = JuglrCollider.Circle(
            limb = JuglrLimbKind.HAND_RIGHT,
            x = 0.5f,
            y = 0.6f,
            radius = 0.045f,
            vx = 0f,
            vy = -0.5f
        )
        val ball = JuglrObject(
            id = 1L,
            kind = JuglrObjectKind.STANDARD_BALL,
            x = 0.5f,
            y = 0.54f,
            vx = 0.8f,
            vy = 0.6f,
            spawnGraceSec = 0f
        )

        val res = JuglrPhysicsEngine.step(
            objects = listOf(ball),
            colliders = listOf(hand),
            dtSec = 1f / 60f,
            gravityScale = 1.0f,
            aspectRatio = 16f / 9f,
            combo = 0,
            feverActive = false
        )

        assertEquals(1, res.events.size)
        assertTrue(res.events.first() is JuglrPhysicsEngine.StepEvent.ObjectHit)
        val bounced = res.objects.first()
        assertTrue("Expected upward vy < 0, got ${bounced.vy}", bounced.vy < 0f)
        assertTrue(bounced.limbCooldowns.containsKey(JuglrLimbKind.HAND_RIGHT))
    }

    @Test
    fun openTopAllowsHighArcAndBombTriggersHazardHit() {
        val highBall = JuglrObject(
            id = 2L,
            kind = JuglrObjectKind.STANDARD_BALL,
            x = 0.5f,
            y = -0.15f,
            vx = 0f,
            vy = -0.4f,
            spawnGraceSec = 0f
        )
        val highRes = JuglrPhysicsEngine.step(
            objects = listOf(highBall),
            colliders = emptyList(),
            dtSec = 1f / 60f,
            gravityScale = 1.0f,
            aspectRatio = 16f / 9f,
            combo = 0,
            feverActive = false
        )
        assertEquals(1, highRes.objects.size)
        assertTrue(highRes.events.isEmpty())

        val hand = JuglrCollider.Circle(JuglrLimbKind.HAND_LEFT, 0.4f, 0.5f, 0.045f)
        val bomb = JuglrObject(
            id = 3L,
            kind = JuglrObjectKind.BOMB,
            x = 0.4f,
            y = 0.48f,
            vx = 0f,
            vy = 0.2f,
            spawnGraceSec = 0f
        )
        val bombRes = JuglrPhysicsEngine.step(
            objects = listOf(bomb),
            colliders = listOf(hand),
            dtSec = 1f / 60f,
            gravityScale = 1.0f,
            aspectRatio = 16f / 9f,
            combo = 3,
            feverActive = false
        )
        assertTrue(bombRes.objects.isEmpty())
        assertTrue(bombRes.events.firstOrNull() is JuglrPhysicsEngine.StepEvent.HazardHit)
    }
}
