package com.kodersoft

import com.kodersoft.engine.BowlingPhysicsEngine
import com.kodersoft.engine.BowlingRulesEngine
import com.kodersoft.model.BallTheme
import com.kodersoft.model.Handedness
import com.kodersoft.model.JointPoint
import com.kodersoft.model.PlayerMatchState
import com.kodersoft.model.PoseSnapshot
import com.kodersoft.model.ThrowImpulse
import com.kodersoft.motion.BowlingGestureProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BowlingEngineUnitTest {

    @Test
    fun perfectGameScores300() {
        var player = PlayerMatchState(
            id = 1,
            name = "Champ",
            ballTheme = BallTheme.CORAL_SWIRL,
            handedness = Handedness.RIGHT,
            bumpersEnabled = false
        )
        for (frame in 0 until 9) {
            player = BowlingRulesEngine.recordRoll(player, frame, 10)
        }
        player = BowlingRulesEngine.recordRoll(player, 9, 10)
        player = BowlingRulesEngine.recordRoll(player, 9, 10)
        player = BowlingRulesEngine.recordRoll(player, 9, 10)

        assertEquals(300, player.totalScore)
        assertEquals(12, player.strikes)
        assertEquals(0, player.spares)
        assertTrue(BowlingRulesEngine.isFrameComplete(10, player.frames[9].rolls))
    }

    @Test
    fun spareFollowedByFiveScoresFifteenInFrame1() {
        var player = PlayerMatchState(
            id = 1,
            name = "Alex",
            ballTheme = BallTheme.AQUA_WAVE,
            handedness = Handedness.LEFT,
            bumpersEnabled = true
        )
        player = BowlingRulesEngine.recordRoll(player, 0, 6)
        player = BowlingRulesEngine.recordRoll(player, 0, 4)
        player = BowlingRulesEngine.recordRoll(player, 1, 5)
        player = BowlingRulesEngine.recordRoll(player, 1, 2)

        assertEquals(15, player.frames[0].cumulativeScore)
        assertEquals(22, player.frames[1].cumulativeScore)
        assertEquals(1, player.spares)
    }

    @Test
    fun bumperBouncesBallInsteadOfGutter() {
        val pins = BowlingPhysicsEngine.createFreshPinRack()
        var ball = BowlingPhysicsEngine.launchBall(
            ThrowImpulse(
                aimOffset = 0.72f,
                launchAngleRad = 0.14f,
                speedMph = 16f,
                spinNormalized = 0.5f
            )
        )
        var bounced = false
        for (step in 0 until 120) {
            val res = BowlingPhysicsEngine.step(ball, pins, bumpersEnabled = true, dt = 1f / 60f, settleTimerSec = 0f)
            ball = res.ball
            if (res.events.bumperBounce) bounced = true
            assertFalse("Ball should never enter gutter when bumpers are active", ball.inGutter)
        }
        assertTrue("Ball angled into rail should bounce off bumper", bounced)
    }

    @Test
    fun centerPocketRollKnocksDownPins() {
        var pins = BowlingPhysicsEngine.createFreshPinRack()
        var ball = BowlingPhysicsEngine.launchBall(
            ThrowImpulse(
                aimOffset = 0.04f,
                launchAngleRad = 0f,
                speedMph = 18.5f,
                spinNormalized = -0.15f
            )
        )
        var settle = 0f
        for (i in 0 until 240) {
            val res = BowlingPhysicsEngine.step(ball, pins, bumpersEnabled = false, dt = 1f / 60f, settleTimerSec = settle)
            ball = res.ball
            pins = res.pins
            if (ball.z >= 1.04f) settle += 1f / 60f
            if (res.events.rollFinished) break
        }
        val knocked = pins.count { !it.isStanding }
        assertTrue("Strong pocket roll should knock down at least 6 pins, got $knocked", knocked >= 6)
    }

    @Test
    fun armSwingGestureReleasesThrowWithPower() {
        val processor = BowlingGestureProcessor()
        fun makePose(ts: Long, wristY: Float, wristX: Float): PoseSnapshot = PoseSnapshot(
            timestampMs = ts,
            nose = JointPoint(0.50f, 0.22f, 0.95f),
            leftShoulder = JointPoint(0.40f, 0.35f, 0.95f),
            rightShoulder = JointPoint(0.60f, 0.35f, 0.95f),
            rightElbow = JointPoint(0.62f, 0.50f, 0.95f),
            rightWrist = JointPoint(wristX, wristY, 0.95f),
            rightIndex = JointPoint(wristX + 0.03f, wristY + 0.04f, 0.90f),
            rightPinky = JointPoint(wristX + 0.01f, wristY + 0.04f, 0.90f)
        )

        val frames = listOf(
            1000L to 0.56f,
            1050L to 0.62f,
            1100L to 0.68f,
            1150L to 0.72f,
            1200L to 0.64f,
            1250L to 0.48f,
            1300L to 0.36f
        )

        var released: ThrowImpulse? = null
        for ((ts, wy) in frames) {
            val out = processor.processFrame(
                pose = makePose(ts, wy, 0.63f),
                handedness = Handedness.RIGHT,
                swingSensitivity = 1.0f,
                spinSensitivity = 1.0f,
                canThrow = true,
                allowOverheadAction = false,
                handsFreeMode = true,
                isTouchFallback = false
            )
            if (out.releasedThrow != null) {
                released = out.releasedThrow
                break
            }
        }
        assertNotNull("Backswing followed by rapid upward swing must release a throw", released)
        assertTrue("Release speed should be realistic MPH", released!!.speedMph in 10.0f..22.5f)
    }
}
