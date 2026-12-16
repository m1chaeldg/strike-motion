package com.kodersoft.games.paddlesmash

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.ui.theme.ArcadeAqua
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PaddleSmashPhysicsTest {

    @Test
    fun all30StagesAreValidAndProgressInSpeed() {
        var prevSpeed = 0f
        for (stage in 1..PaddleSmashLevels.TOTAL_STAGES) {
            val (def, _) = PaddleSmashLevels.buildStage(stage)
            assertEquals(stage, def.stageNumber)
            assertTrue("Stage $stage should have bricks", def.bricks.isNotEmpty())
            assertTrue("Stage $stage speed should not decrease", def.baseBallSpeed >= prevSpeed)
            if (stage >= 5) {
                assertTrue("Stage $stage should have moving bumpers", def.bumpers.isNotEmpty())
            }
            prevSpeed = def.baseBallSpeed
        }
    }

    @Test
    fun ballReflectsOffPaddleBasedOnHitOffset() {
        val paddle = PaddleSmashPaddle(
            playerIndex = 0,
            name = "P1",
            x = 0.50f,
            y = 0.875f,
            width = 0.20f,
            baseWidth = 0.20f,
            color = ArcadeAqua
        )
        // Hit left side of paddle -> vx should be negative, vy negative (upward)
        val leftBall = PaddleSmashBall(
            id = 1L,
            x = 0.42f,
            y = 0.858f,
            vx = 0f,
            vy = 0.60f,
            speed = 0.60f
        )
        val leftRes = PaddleSmashPhysics.step(
            dtSec = 0.016f,
            dtMs = 16L,
            paddlesIn = listOf(paddle),
            ballsIn = listOf(leftBall),
            bricksIn = emptyList(),
            bumpersIn = emptyList(),
            powerUpsIn = emptyList(),
            lasersIn = emptyList(),
            particlesIn = emptyList(),
            popupsIn = emptyList(),
            comboIn = 0,
            idStart = 10L
        )
        assertEquals(1, leftRes.paddleHitCount)
        assertTrue(leftRes.balls.first().vx < 0f)
        assertTrue(leftRes.balls.first().vy < 0f)

        // Hit right side of paddle -> vx should be positive, vy negative
        val rightBall = leftBall.copy(x = 0.58f)
        val rightRes = PaddleSmashPhysics.step(
            dtSec = 0.016f,
            dtMs = 16L,
            paddlesIn = listOf(paddle),
            ballsIn = listOf(rightBall),
            bricksIn = emptyList(),
            bumpersIn = emptyList(),
            powerUpsIn = emptyList(),
            lasersIn = emptyList(),
            particlesIn = emptyList(),
            popupsIn = emptyList(),
            comboIn = 0,
            idStart = 10L
        )
        assertEquals(1, rightRes.paddleHitCount)
        assertTrue(rightRes.balls.first().vx > 0f)
        assertTrue(rightRes.balls.first().vy < 0f)
    }

    @Test
    fun armoredBrickDecrementsHpBeforeBreaking() {
        val brick = PaddleSmashBrick(
            id = 5L,
            row = 0,
            col = 0,
            x = 0.50f,
            y = 0.30f,
            width = 0.10f,
            height = 0.04f,
            hp = 2,
            maxHp = 2,
            color = ArcadeAqua,
            isArmored = true
        )
        val ball = PaddleSmashBall(
            id = 1L,
            x = 0.50f,
            y = 0.33f,
            vx = 0f,
            vy = -0.60f,
            speed = 0.60f
        )
        val res = PaddleSmashPhysics.step(
            dtSec = 0.016f,
            dtMs = 16L,
            paddlesIn = emptyList(),
            ballsIn = listOf(ball),
            bricksIn = listOf(brick),
            bumpersIn = emptyList(),
            powerUpsIn = emptyList(),
            lasersIn = emptyList(),
            particlesIn = emptyList(),
            popupsIn = emptyList(),
            comboIn = 0,
            idStart = 10L,
            random = Random(42)
        )
        assertEquals(1, res.brickHitCount)
        assertEquals(0, res.brickBreakCount)
        assertEquals(1, res.bricks.size)
        assertEquals(1, res.bricks.first().hp)
    }

    @Test
    fun catchingPowerUpsActivatesWideLaserAndMultiBall() {
        val paddle = PaddleSmashPaddle(
            playerIndex = 0,
            name = "P1",
            x = 0.50f,
            y = 0.875f,
            width = 0.20f,
            baseWidth = 0.20f,
            color = ArcadeAqua
        )
        val ball = PaddleSmashBall(id = 1L, x = 0.50f, y = 0.50f, vx = 0.2f, vy = -0.5f, speed = 0.55f)
        val powerUps = listOf(
            PaddleSmashFallingPowerUp(id = 2L, type = PaddleSmashPowerUpType.MULTI_BALL, x = 0.50f, y = 0.86f),
            PaddleSmashFallingPowerUp(id = 3L, type = PaddleSmashPowerUpType.WIDE_PADDLE, x = 0.50f, y = 0.86f),
            PaddleSmashFallingPowerUp(id = 4L, type = PaddleSmashPowerUpType.LASER, x = 0.50f, y = 0.86f)
        )
        val res = PaddleSmashPhysics.step(
            dtSec = 0.016f,
            dtMs = 16L,
            paddlesIn = listOf(paddle),
            ballsIn = listOf(ball),
            bricksIn = emptyList(),
            bumpersIn = emptyList(),
            powerUpsIn = powerUps,
            lasersIn = emptyList(),
            particlesIn = emptyList(),
            popupsIn = emptyList(),
            comboIn = 0,
            idStart = 100L
        )
        assertEquals(3, res.powerUpsCaughtDelta)
        assertEquals(3, res.balls.size)
        assertTrue(res.paddles.first().wideTimerMs > 0L)
        assertTrue(res.paddles.first().laserTimerMs > 0L)
    }

    @Test
    fun poseProcessorTracksHipMidpointAndDominantWrist() {
        val processor = PaddleSmashPoseProcessor()
        val pose = PoseSnapshot(
            timestampMs = 1000L,
            leftHip = JointPoint(0.40f, 0.60f, 0.9f),
            rightHip = JointPoint(0.60f, 0.60f, 0.9f),
            rightWrist = JointPoint(0.775f, 0.50f, 0.9f)
        )
        val hipRes = processor.processSingle(
            pose = pose,
            controlMode = PaddleControlMode.FULL_BODY_HIP,
            dominantHand = PaddleDominantHand.RIGHT,
            nowMs = 1000L
        )
        assertTrue(hipRes.isTracked)
        assertEquals(0.50f, hipRes.x ?: 0f, 0.03f)

        processor.reset()
        val wristRes = processor.processSingle(
            pose = pose,
            controlMode = PaddleControlMode.HAND_WRIST,
            dominantHand = PaddleDominantHand.RIGHT,
            nowMs = 1000L
        )
        assertTrue(wristRes.isTracked)
        assertTrue((wristRes.x ?: 0f) > 0.85f)
    }
}
