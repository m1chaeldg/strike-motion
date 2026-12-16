package com.kodersoft

import com.kodersoft.core.audio.ArcadeVoiceAnnouncer
import com.kodersoft.core.data.SpecialLaneRepository
import com.kodersoft.games.bowling.AiBowlerEngine
import com.kodersoft.games.bowling.BowlingPhysicsEngine
import com.kodersoft.games.bowling.BowlingRulesEngine
import com.kodersoft.core.model.AiSkillLevel
import com.kodersoft.core.model.AssistConfig
import com.kodersoft.core.model.BallTheme
import com.kodersoft.core.model.BodyCalibration
import com.kodersoft.core.model.CosmeticCatalog
import com.kodersoft.core.model.DifficultyLevel
import com.kodersoft.core.model.FrameScore
import com.kodersoft.core.model.GameMode
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.LaneObstacle
import com.kodersoft.core.model.ObstacleType
import com.kodersoft.core.model.PlayerIdentityStatus
import com.kodersoft.core.model.PlayerMatchState
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.RewardCalculator
import com.kodersoft.core.model.SpareDrillPreset
import com.kodersoft.core.model.ThrowImpulse
import com.kodersoft.core.motion.AutoEnrollmentTracker
import com.kodersoft.core.motion.BodyCalibrationProcessor
import com.kodersoft.games.bowling.BowlingGestureProcessor
import com.kodersoft.core.motion.OneEuroFilter
import com.kodersoft.core.motion.PlayerBiometricMatcher
import com.kodersoft.core.motion.applyDeadZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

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
        assertTrue(player.consecutiveMarks >= 10)
        assertTrue(BowlingRulesEngine.isFrameComplete(10, player.frames[9].rolls))
    }

    @Test
    fun spareFollowedByFiveScoresFifteenInFrame1AndTracksMarks() {
        var player = PlayerMatchState(
            id = 1,
            name = "Alex",
            ballTheme = BallTheme.AQUA_WAVE,
            handedness = Handedness.LEFT,
            bumpersEnabled = true
        )
        player = BowlingRulesEngine.recordRoll(player, 0, 6)
        player = BowlingRulesEngine.recordRoll(player, 0, 4)
        assertEquals(1, player.consecutiveMarks)

        player = BowlingRulesEngine.recordRoll(player, 1, 5)
        player = BowlingRulesEngine.recordRoll(player, 1, 2)

        assertEquals(15, player.frames[0].cumulativeScore)
        assertEquals(22, player.frames[1].cumulativeScore)
        assertEquals(1, player.spares)
        assertEquals(0, player.consecutiveMarks)
    }

    @Test
    fun oilFactorAndHookCurveLateInDryZone() {
        assertEquals(0.15f, BowlingPhysicsEngine.oilFactor(0f), 0.0001f)
        assertEquals(0.15f, BowlingPhysicsEngine.oilFactor(11.9f), 0.0001f)
        assertEquals(0.575f, BowlingPhysicsEngine.oilFactor(13.5f), 0.001f)
        assertEquals(1.0f, BowlingPhysicsEngine.oilFactor(15.0f), 0.0001f)
        assertEquals(1.0f, BowlingPhysicsEngine.oilFactor(18.29f), 0.0001f)

        // Speed below 4 m/s must be clamped up to 4 m/s
        val slowBall = BowlingPhysicsEngine.launchBall(
            ThrowImpulse(aimOffsetMeters = 0f, launchAngleRad = 0f, speedMps = 2.0f, spinNormalized = 0f)
        )
        assertEquals(4.0f, slowBall.vz, 0.01f)
    }

    @Test
    fun bumperBouncesWithRestitution035Loses4PercentSpeedAndCapsSpinAtZero() {
        val pins = BowlingPhysicsEngine.createFreshPinRack()
        var ball = BowlingPhysicsEngine.launchBall(
            ThrowImpulse(
                aimOffsetMeters = 0.36f,
                launchAngleRad = 0.20f,
                speedMps = 7.0f,
                spinNormalized = 0.6f
            )
        )
        var bounced = false
        var speedBeforeBounce = ball.vz
        for (step in 0 until 120) {
            val prevVz = ball.vz
            val res = BowlingPhysicsEngine.step(
                ball = ball,
                pins = pins,
                bumpersEnabled = true,
                dt = 1f / 60f,
                settleTimerSec = 0f
            )
            ball = res.ball
            if (res.events.bumperBounce) {
                bounced = true
                speedBeforeBounce = prevVz
                assertEquals("Bumper contact must cap spin at 0", 0f, ball.spin, 0.0001f)
                assertTrue("Bumper hit should reflect x velocity inward", ball.vx < 0f)
                assertTrue("Bumper hit should reduce forward speed by ~4%", ball.vz < speedBeforeBounce)
                break
            }
            assertFalse("Ball should never enter gutter when bumpers are active", ball.inGutter)
        }
        assertTrue("Ball angled into rail should bounce off bumper", bounced)
    }

    @Test
    fun centerPocketRollKnocksDownPinsInMeterSpace() {
        var pins = BowlingPhysicsEngine.createFreshPinRack()
        assertEquals(10, pins.size)
        assertEquals(BowlingPhysicsEngine.HEAD_PIN_Z, pins.first { it.number == 1 }.z, 0.001f)

        var ball = BowlingPhysicsEngine.launchBall(
            ThrowImpulse(
                aimOffsetMeters = 0.05f,
                launchAngleRad = 0f,
                speedMps = 8.0f,
                spinNormalized = -0.10f
            )
        )
        var settle = 0f
        for (i in 0 until 320) {
            val res = BowlingPhysicsEngine.step(
                ball = ball,
                pins = pins,
                bumpersEnabled = false,
                dt = 1f / 60f,
                settleTimerSec = settle,
                pinMassKg = DifficultyLevel.NORMAL.pinMassKg
            )
            ball = res.ball
            pins = res.pins
            if (ball.z >= BowlingPhysicsEngine.PIT_Z) settle += 1f / 60f
            if (res.events.rollFinished) break
        }
        val knocked = pins.count { !it.isStanding }
        assertTrue("Strong pocket roll should knock down at least 6 pins, got $knocked", knocked >= 6)
    }

    @Test
    fun aimMagnetNudgesNearPocketThrowWithinDifficultyCap() {
        // Aim slightly off the right pocket (+0.075m) at head pin z=18.29m, within 6 cm window
        val raw = ThrowImpulse(
            aimOffsetMeters = 0.115f, // 4 cm right of +0.075 m pocket
            launchAngleRad = 0f,
            speedMps = 7.2f,
            spinNormalized = 0f
        )
        val nudgedNormal = BowlingPhysicsEngine.applyAimMagnet(raw, maxCorrectionDeg = 0.8f, bumpersEnabled = false)
        assertTrue("Aim magnet should steer slightly left toward +0.075 m pocket", nudgedNormal.launchAngleRad < 0f)

        val unnudgedHard = BowlingPhysicsEngine.applyAimMagnet(raw, maxCorrectionDeg = 0f, bumpersEnabled = false)
        assertEquals("Hard mode (0 deg) must not modify launch angle", 0f, unnudgedHard.launchAngleRad, 0.00001f)
    }

    @Test
    fun spareDrillPresetsSetExactStandingPins() {
        val tenPin = BowlingPhysicsEngine.createFreshPinRack(SpareDrillPreset.TEN_PIN)
        assertEquals(listOf(10), tenPin.filter { it.isStanding }.map { it.number })

        val split = BowlingPhysicsEngine.createFreshPinRack(SpareDrillPreset.SEVEN_TEN)
        assertEquals(listOf(7, 10), split.filter { it.isStanding }.map { it.number })
    }

    @Test
    fun armSwingGestureReleasesThrowInMeterPerSecondRangeAndSupportsGraceHold() {
        val processor = BowlingGestureProcessor()
        fun makePose(ts: Long, wristY: Float, wristX: Float, hipY: Float = 0.60f, conf: Float = 0.95f): PoseSnapshot =
            PoseSnapshot(
                timestampMs = ts,
                nose = JointPoint(0.50f, 0.22f, conf),
                leftShoulder = JointPoint(0.40f, 0.35f, conf),
                rightShoulder = JointPoint(0.60f, 0.35f, conf),
                rightElbow = JointPoint(0.62f, 0.50f, conf),
                rightWrist = JointPoint(wristX, wristY, conf),
                leftHip = JointPoint(0.43f, hipY, conf),
                rightHip = JointPoint(0.57f, hipY, conf),
                rightIndex = JointPoint(wristX + 0.03f, wristY + 0.04f, conf),
                rightPinky = JointPoint(wristX + 0.01f, wristY + 0.04f, conf)
            )

        val assist = DifficultyLevel.NORMAL.toDefaultAssistConfig()

        // Feed valid pose then test 200ms drop (< 300ms grace) holds pose
        processor.processFrame(
            pose = makePose(900L, 0.56f, 0.63f),
            handedness = Handedness.RIGHT,
            swingSensitivity = 1.0f,
            spinSensitivity = 1.0f,
            deadZoneRatio = 0.15f,
            requireReadyPose = false,
            lungeBoostEnabled = true,
            calibration = BodyCalibration(),
            canThrow = true,
            allowOverheadAction = false,
            handsFreeMode = true,
            isTouchFallback = false,
            assistConfig = assist,
            frameTimestampMs = 900L
        )
        val graceOut = processor.processFrame(
            pose = null,
            handedness = Handedness.RIGHT,
            swingSensitivity = 1.0f,
            spinSensitivity = 1.0f,
            deadZoneRatio = 0.15f,
            requireReadyPose = false,
            lungeBoostEnabled = true,
            calibration = BodyCalibration(),
            canThrow = true,
            allowOverheadAction = false,
            handsFreeMode = true,
            isTouchFallback = false,
            assistConfig = assist,
            frameTimestampMs = 1050L
        )
        assertTrue("Short landmark drop within 300 ms should hold grace pose", graceOut.motionState.isHoldingGracePose)
        assertTrue("Grace pose should show low-confidence warning", graceOut.motionState.showLowConfidenceWarning)

        val frames = listOf(
            1100L to 0.56f,
            1150L to 0.64f,
            1200L to 0.72f,
            1250L to 0.78f,
            1300L to 0.66f,
            1350L to 0.48f,
            1400L to 0.34f
        )

        var released: ThrowImpulse? = null
        for ((ts, wy) in frames) {
            val out = processor.processFrame(
                pose = makePose(ts, wy, 0.63f),
                handedness = Handedness.RIGHT,
                swingSensitivity = 1.0f,
                spinSensitivity = 1.0f,
                deadZoneRatio = 0.15f,
                requireReadyPose = false,
                lungeBoostEnabled = true,
                calibration = BodyCalibration(),
                canThrow = true,
                allowOverheadAction = false,
                handsFreeMode = true,
                isTouchFallback = false,
                assistConfig = assist,
                frameTimestampMs = ts
            )
            if (out.releasedThrow != null) {
                released = out.releasedThrow
                break
            }
        }
        assertNotNull("Backswing followed by rapid upward swing must release a throw", released)
        assertTrue("Release speed must be within [4, 9] m/s", released!!.speedMps in 4.0f..9.0f)
    }

    @Test
    fun readyPoseRequiresHalfSecondHipHoldBeforeReleaseAndDetectsLungeBoost() {
        val processor = BowlingGestureProcessor()
        val cal = BodyCalibration(
            isCalibrated = true,
            bodyHeightNorm = 0.72f,
            shoulderWidthNorm = 0.20f,
            standingHipYNorm = 0.58f,
            dominantHand = Handedness.RIGHT,
            fullBodyCaptured = true
        )

        fun makePose(ts: Long, wristY: Float, hipY: Float): PoseSnapshot = PoseSnapshot(
            timestampMs = ts,
            nose = JointPoint(0.50f, 0.18f, 0.95f),
            leftShoulder = JointPoint(0.40f, 0.32f, 0.95f),
            rightShoulder = JointPoint(0.60f, 0.32f, 0.95f),
            rightElbow = JointPoint(0.61f, 0.46f, 0.95f),
            rightWrist = JointPoint(0.59f, wristY, 0.95f),
            leftHip = JointPoint(0.43f, hipY, 0.95f),
            rightHip = JointPoint(0.57f, hipY, 0.95f),
            leftKnee = JointPoint(0.42f, 0.76f, 0.95f),
            rightKnee = JointPoint(0.58f, 0.76f, 0.95f),
            leftAnkle = JointPoint(0.42f, 0.92f, 0.95f),
            rightAnkle = JointPoint(0.58f, 0.92f, 0.95f)
        )

        var readyLocked = false
        for (t in 1000L..1600L step 100L) {
            val out = processor.processFrame(
                pose = makePose(t, wristY = 0.58f, hipY = 0.58f),
                handedness = Handedness.RIGHT,
                swingSensitivity = 1.0f,
                spinSensitivity = 1.0f,
                deadZoneRatio = 0.15f,
                requireReadyPose = true,
                lungeBoostEnabled = true,
                calibration = cal,
                canThrow = true,
                allowOverheadAction = false,
                handsFreeMode = true,
                isTouchFallback = false,
                frameTimestampMs = t
            )
            if (out.readyPoseJustLocked) readyLocked = true
        }
        assertTrue("Holding wrist near hip for 0.5s should lock ready pose", readyLocked)

        val swingFrames = listOf(
            Triple(1650L, 0.66f, 0.60f),
            Triple(1700L, 0.76f, 0.64f),
            Triple(1750L, 0.80f, 0.67f),
            Triple(1800L, 0.66f, 0.67f),
            Triple(1850L, 0.48f, 0.66f),
            Triple(1900L, 0.34f, 0.64f)
        )

        var released: ThrowImpulse? = null
        for ((ts, wy, hy) in swingFrames) {
            val out = processor.processFrame(
                pose = makePose(ts, wristY = wy, hipY = hy),
                handedness = Handedness.RIGHT,
                swingSensitivity = 1.0f,
                spinSensitivity = 1.0f,
                deadZoneRatio = 0.15f,
                requireReadyPose = true,
                lungeBoostEnabled = true,
                calibration = cal,
                canThrow = true,
                allowOverheadAction = false,
                handsFreeMode = true,
                isTouchFallback = false,
                frameTimestampMs = ts
            )
            if (out.releasedThrow != null) {
                released = out.releasedThrow
                break
            }
        }
        assertNotNull("Armed throw after ready pose should release", released)
        assertTrue("Lunge drop should award a power boost", released!!.lungeBoostPercent >= 10)
    }

    @Test
    fun oneEuroFilterAndDeadZoneSuppressSmallJitter() {
        assertEquals(0f, applyDeadZone(0.12f, 0.15f), 0.0001f)
        assertEquals(0f, applyDeadZone(-0.14f, 0.15f), 0.0001f)
        assertTrue(applyDeadZone(0.50f, 0.15f) > 0.35f)

        val filter = OneEuroFilter()
        val first = filter.filter(0.50f, 1000L)
        val jitter = filter.filter(0.53f, 1033L)
        assertEquals(0.50f, first, 0.0001f)
        assertTrue("One-Euro filter should damp small jitter spikes", jitter < 0.525f)
    }

    @Test
    fun bodyCalibrationCapturesMedianHeightAndHandedness() {
        val calProcessor = BodyCalibrationProcessor()
        var finalCal: BodyCalibration? = null
        for (t in 1000L..2900L step 100L) {
            val pose = PoseSnapshot(
                timestampMs = t,
                nose = JointPoint(0.50f, 0.16f, 0.95f),
                leftShoulder = JointPoint(0.41f, 0.29f, 0.95f),
                rightShoulder = JointPoint(0.59f, 0.29f, 0.95f),
                leftWrist = JointPoint(0.38f, 0.18f, 0.92f),
                rightWrist = JointPoint(0.62f, 0.54f, 0.92f),
                leftHip = JointPoint(0.44f, 0.54f, 0.95f),
                rightHip = JointPoint(0.56f, 0.54f, 0.95f),
                leftKnee = JointPoint(0.44f, 0.74f, 0.95f),
                rightKnee = JointPoint(0.56f, 0.74f, 0.95f),
                leftAnkle = JointPoint(0.44f, 0.90f, 0.95f),
                rightAnkle = JointPoint(0.56f, 0.90f, 0.95f)
            )
            val status = calProcessor.processFrame(pose)
            if (status.completedCalibration != null) {
                finalCal = status.completedCalibration
                break
            }
        }
        assertNotNull("Steady full-body frames should complete calibration", finalCal)
        assertTrue(finalCal!!.isCalibrated)
        assertTrue(finalCal.fullBodyCaptured)
        assertEquals(Handedness.LEFT, finalCal.dominantHand)
        assertTrue("Height scale should be reasonable", finalCal.bodyHeightNorm in 0.65f..0.90f)
    }

    @Test
    fun quickFiveFramePerfectGameScores150() {
        var player = PlayerMatchState(
            id = 1,
            name = "QuickPro",
            ballTheme = BallTheme.SOLAR_GOLD,
            handedness = Handedness.RIGHT,
            bumpersEnabled = false,
            frames = (1..5).map { FrameScore(it) }
        )
        for (frame in 0 until 4) {
            player = BowlingRulesEngine.recordRoll(player, frame, 10)
        }
        player = BowlingRulesEngine.recordRoll(player, 4, 10)
        player = BowlingRulesEngine.recordRoll(player, 4, 10)
        player = BowlingRulesEngine.recordRoll(player, 4, 10)

        assertEquals(150, player.totalScore)
        assertEquals(7, player.strikes)
        assertTrue(BowlingRulesEngine.isFrameComplete(5, player.frames[4].rolls, totalFrames = 5))
        assertEquals("X", BowlingRulesEngine.formatRollSymbol(5, 2, player.frames[4].rolls, totalFrames = 5))
    }

    @Test
    fun deterministicObstaclesBlockBounceConveyorAndBoostPadWorkAsSpecified() {
        val pins = BowlingPhysicsEngine.createFreshPinRack()

        // 1. Static Block collision
        val block = listOf(
            LaneObstacle(id = 1, type = ObstacleType.BLOCK, x = 0f, z = 6.0f, halfWidth = 0.16f, halfDepth = 0.16f)
        )
        var ball = BowlingPhysicsEngine.launchBall(
            ThrowImpulse(aimOffsetMeters = 0f, launchAngleRad = 0f, speedMps = 6.5f, spinNormalized = 0f)
        )
        var blockHit = false
        for (i in 0 until 120) {
            val res = BowlingPhysicsEngine.step(ball, pins, false, 1f / 60f, 0f, block, i / 60f)
            ball = res.ball
            if (res.events.obstacleHit) {
                blockHit = true
                break
            }
        }
        assertTrue("Ball rolled straight at center block should trigger obstacleHit", blockHit)

        // 2. Boost pad adds +20% speed
        val boostPad = listOf(
            LaneObstacle(id = 2, type = ObstacleType.BOOST_PAD, x = 0f, z = 4.0f, halfWidth = 0.25f, halfDepth = 0.50f, boostFactor = 1.20f)
        )
        var boostBall = BowlingPhysicsEngine.launchBall(
            ThrowImpulse(aimOffsetMeters = 0f, launchAngleRad = 0f, speedMps = 5.0f, spinNormalized = 0f)
        )
        var boosted = false
        for (i in 0 until 90) {
            val res = BowlingPhysicsEngine.step(boostBall, pins, false, 1f / 60f, 0f, boostPad, i / 60f)
            boostBall = res.ball
            if (res.events.boostTriggered) {
                boosted = true
                assertTrue("Boost pad should increase ball speed by ~20%", boostBall.vz >= 5.8f)
                break
            }
        }
        assertTrue("Ball crossing boost pad should trigger boostTriggered", boosted)

        // 3. Conveyor shifts lateral velocity
        val conveyor = listOf(
            LaneObstacle(id = 3, type = ObstacleType.CONVEYOR, x = 0f, z = 5.0f, halfWidth = 0.50f, halfDepth = 0.60f, lateralVel = 1.2f)
        )
        var convBall = BowlingPhysicsEngine.launchBall(
            ThrowImpulse(aimOffsetMeters = 0f, launchAngleRad = 0f, speedMps = 6.0f, spinNormalized = 0f)
        )
        for (i in 0 until 80) {
            convBall = BowlingPhysicsEngine.step(convBall, pins, false, 1f / 60f, 0f, conveyor, i / 60f).ball
        }
        assertTrue("Positive conveyor should drift ball to +X", convBall.x > 0.08f)

        // 4. Deterministic slider & gate timing
        val slider = LaneObstacle(id = 4, type = ObstacleType.SLIDER, x = 0f, z = 6f, halfWidth = 0.15f, halfDepth = 0.12f, baseX = 0f, amplitude = 0.30f, periodSec = 3.0f)
        val atQuarter = BowlingPhysicsEngine.stepObstacles(listOf(slider), elapsedSec = 0.75f, dt = 0.016f).first()
        assertEquals(0.30f, atQuarter.x, 0.01f)

        val gate = LaneObstacle(id = 5, type = ObstacleType.GATE_PAIR, x = 0f, z = 7f, halfWidth = 0.525f, halfDepth = 0.12f, periodSec = 2.5f, gapWidth = 0.34f)
        val openSample = BowlingPhysicsEngine.stepObstacles(listOf(gate), elapsedSec = 0.5f, dt = 0.016f).first()
        assertEquals("Gate must be fully open in first 40%+ of cycle", 0.34f, openSample.currentOpenGap, 0.01f)

        // 5. Fallback special lanes exist
        assertTrue(SpecialLaneRepository.loadAllLanes(null).isNotEmpty())
    }

    @Test
    fun gaussianAiGeneratesBoundedMeterSpaceThrowsAndHooksAroundCenterPost() {
        val fullRack = BowlingPhysicsEngine.createFreshPinRack()
        val centerPost = listOf(
            LaneObstacle(id = 1, type = ObstacleType.POST, x = 0f, z = 8.0f, halfWidth = 0.14f, halfDepth = 0.14f, radius = 0.14f)
        )
        val rng = Random(42)

        for (skill in AiSkillLevel.entries) {
            val impulse = AiBowlerEngine.computeThrow(skill, fullRack, emptyList(), random = rng)
            assertTrue("Aim should stay on lane in meters", impulse.aimOffsetMeters in -0.45f..0.45f)
            assertTrue("Speed should stay in [4, 9] m/s", impulse.speedMps in 4.0f..9.0f)
            assertTrue("Spin should stay bounded in [-1, 1]", impulse.spinNormalized in -1f..1f)
        }

        val hardCurve = AiBowlerEngine.computeThrow(
            skill = AiSkillLevel.HARD,
            standingPins = fullRack,
            obstacles = centerPost,
            elapsedSec = 0f,
            random = Random(7)
        )
        assertTrue("Hard AI should apply strong hook spin around center obstacle", abs(hardCurve.spinNormalized) >= 0.45f)
    }

    @Test
    fun liveTotalScoreCountsUnresolvedStrikesAndSparesForFairKnockoutComparison() {
        var striker = PlayerMatchState(
            id = 1,
            name = "Striker",
            ballTheme = BallTheme.CORAL_SWIRL,
            handedness = Handedness.RIGHT,
            bumpersEnabled = false
        )
        striker = BowlingRulesEngine.recordRoll(striker, 0, 10)
        striker = BowlingRulesEngine.recordRoll(striker, 1, 10)
        striker = BowlingRulesEngine.recordRoll(striker, 2, 10)

        var openBowler = PlayerMatchState(
            id = 2,
            name = "Open",
            ballTheme = BallTheme.AQUA_WAVE,
            handedness = Handedness.RIGHT,
            bumpersEnabled = false
        )
        openBowler = BowlingRulesEngine.recordRoll(openBowler, 0, 8)
        openBowler = BowlingRulesEngine.recordRoll(openBowler, 0, 1)
        openBowler = BowlingRulesEngine.recordRoll(openBowler, 1, 8)
        openBowler = BowlingRulesEngine.recordRoll(openBowler, 1, 1)
        openBowler = BowlingRulesEngine.recordRoll(openBowler, 2, 8)
        openBowler = BowlingRulesEngine.recordRoll(openBowler, 2, 1)

        // Frame 1 resolved = 30, Frame 2 unresolved = 10, Frame 3 unresolved = 10 -> 50 live score > 27
        assertEquals(50, striker.totalScore)
        assertEquals(27, openBowler.totalScore)
        assertTrue("Striker with turkey must outscore open-frame bowler at round 3", striker.totalScore > openBowler.totalScore)
    }

    @Test
    fun aiCompensatesForConveyorDriftWhenThrowing() {
        val fullRack = BowlingPhysicsEngine.createFreshPinRack()
        val strongRightConveyor = listOf(
            LaneObstacle(
                id = 10,
                type = ObstacleType.CONVEYOR,
                x = 0f,
                z = 8.0f,
                halfWidth = 0.50f,
                halfDepth = 1.0f,
                lateralVel = 1.4f
            )
        )
        val noConveyorAim = AiBowlerEngine.computeThrow(AiSkillLevel.HARD, fullRack, emptyList(), elapsedSec = 0f, random = Random(11)).aimOffsetMeters
        val withConveyorAim = AiBowlerEngine.computeThrow(AiSkillLevel.HARD, fullRack, strongRightConveyor, elapsedSec = 0f, random = Random(11)).aimOffsetMeters
        assertTrue("Hard AI should aim further left to counter rightward conveyor drift", withConveyorAim < noConveyorAim)
    }

    @Test
    fun rewardCalculatorAwardsCoinsDailyStreakAndGiftTokenRollover() {
        val summary = RewardCalculator.calculateMatchReward(
            mode = GameMode.STANDARD,
            bestHumanScore = 180,
            strikes = 4,
            spares = 3,
            challengeCompleted = false,
            previousRewardPoints = 60,
            previousDailyStreak = 2,
            lastPlayEpochDay = 100L,
            currentEpochDay = 101L
        )
        assertEquals(3, summary.newDailyStreak)
        assertTrue(summary.isFirstMatchToday)
        assertTrue("Daily streak bonus must be awarded on first match of day", summary.dailyStreakBonusCoins > 0)
        assertTrue("Total coins should include base + score + marks + streak", summary.totalCoinsEarned >= 150)
        assertTrue("Starting at 60 pts with a 180 game + first match must award >=1 Gift Token", summary.giftTokensEarned >= 1)
        assertTrue("Remainder meter points must stay within 0..99", summary.rewardPointsAfter in 0 until RewardCalculator.POINTS_PER_GIFT_TOKEN)
    }

    @Test
    fun mysteryGiftBoardNeverDuplicatesAndUnlocksGrandPrizeAtNineOfNine() {
        val board = CosmeticCatalog.giftBoards.first()
        val opened = mutableSetOf<String>()
        var grandPrizeId: String? = null

        repeat(board.itemIds.size) { idx ->
            val result = RewardCalculator.pickNextBoardGift(board, opened, Random(idx + 5))
            assertNotNull("Tile ${idx + 1} must pick an unopened item", result)
            assertFalse("Board pull must never duplicate an already opened tile", opened.contains(result!!.item.id))
            opened.add(result.item.id)
            if (idx < board.itemIds.size - 1) {
                assertEquals(null, result.grandPrizeUnlocked)
            } else {
                grandPrizeId = result.grandPrizeUnlocked?.id
            }
        }

        assertEquals(9, opened.size)
        assertEquals(board.grandPrizeItemId, grandPrizeId)
        assertEquals(null, RewardCalculator.pickNextBoardGift(board, opened, Random(99)))
    }

    @Test
    fun splitLeaveDetectionIdentifiesClassicSplitsAndIgnoresNormalLeaves() {
        val sevenTen = BowlingPhysicsEngine.createFreshPinRack(SpareDrillPreset.SEVEN_TEN)
        assertTrue("7-10 must be detected as a split", ArcadeVoiceAnnouncer.isSplitLeave(sevenTen))

        val babySplit = BowlingPhysicsEngine.createFreshPinRack(SpareDrillPreset.BABY_SPLIT)
        assertTrue("3-10 baby split must be detected as a split", ArcadeVoiceAnnouncer.isSplitLeave(babySplit))

        val singleTen = BowlingPhysicsEngine.createFreshPinRack(SpareDrillPreset.TEN_PIN)
        assertFalse("Single pin is not a split", ArcadeVoiceAnnouncer.isSplitLeave(singleTen))

        val fullRack = BowlingPhysicsEngine.createFreshPinRack(SpareDrillPreset.FULL_RACK)
        assertFalse("Full rack with headpin up is not a split", ArcadeVoiceAnnouncer.isSplitLeave(fullRack))
    }

    @Test
    fun playerBiometricMatcherRecognizesEnrolledBowlerAndBlocksWrongPlayer() {
        fun poseForPlayer(
            ts: Long,
            shoulderHalfW: Float,
            torsoLen: Float,
            hipHalfW: Float,
            shirtRgb: Int
        ): PoseSnapshot {
            val shoulderY = 0.28f
            val hipY = shoulderY + torsoLen
            return PoseSnapshot(
                timestampMs = ts,
                nose = JointPoint(0.50f, shoulderY - 0.12f, 0.95f),
                leftShoulder = JointPoint(0.50f - shoulderHalfW, shoulderY, 0.95f),
                rightShoulder = JointPoint(0.50f + shoulderHalfW, shoulderY, 0.95f),
                leftElbow = JointPoint(0.50f - shoulderHalfW - 0.03f, shoulderY + 0.13f, 0.95f),
                rightElbow = JointPoint(0.50f + shoulderHalfW + 0.03f, shoulderY + 0.13f, 0.95f),
                leftWrist = JointPoint(0.50f - shoulderHalfW - 0.03f, shoulderY + 0.26f, 0.95f),
                rightWrist = JointPoint(0.50f + shoulderHalfW + 0.03f, shoulderY + 0.26f, 0.95f),
                leftHip = JointPoint(0.50f - hipHalfW, hipY, 0.95f),
                rightHip = JointPoint(0.50f + hipHalfW, hipY, 0.95f),
                leftKnee = JointPoint(0.45f, hipY + 0.20f, 0.95f),
                rightKnee = JointPoint(0.55f, hipY + 0.20f, 0.95f),
                leftAnkle = JointPoint(0.45f, hipY + 0.38f, 0.95f),
                rightAnkle = JointPoint(0.55f, hipY + 0.38f, 0.95f),
                torsoColorRgb = shirtRgb
            )
        }

        val p1Samples = (1..5).mapNotNull { idx ->
            PlayerBiometricMatcher.extractSample(
                poseForPlayer(
                    ts = 1000L + idx * 50L,
                    shoulderHalfW = 0.13f,
                    torsoLen = 0.23f,
                    hipHalfW = 0.07f,
                    shirtRgb = 0xFF2055DD.toInt()
                )
            )
        }
        val p2Samples = (1..5).mapNotNull { idx ->
            PlayerBiometricMatcher.extractSample(
                poseForPlayer(
                    ts = 2000L + idx * 50L,
                    shoulderHalfW = 0.08f,
                    torsoLen = 0.30f,
                    hipHalfW = 0.09f,
                    shirtRgb = 0xFFE84228.toInt()
                )
            )
        }

        val p1Cal = PlayerBiometricMatcher.buildCalibration(p1Samples, Handedness.RIGHT, fullBodyCaptured = true)
        val p2Cal = PlayerBiometricMatcher.buildCalibration(p2Samples, Handedness.LEFT, fullBodyCaptured = true)

        val player1 = PlayerMatchState(
            id = 1,
            name = "Player 1",
            ballTheme = BallTheme.CORAL_SWIRL,
            handedness = Handedness.RIGHT,
            bumpersEnabled = false,
            calibration = p1Cal
        )
        val player2 = PlayerMatchState(
            id = 2,
            name = "Player 2",
            ballTheme = BallTheme.AQUA_WAVE,
            handedness = Handedness.LEFT,
            bumpersEnabled = false,
            calibration = p2Cal
        )
        val allPlayers = listOf(player1, player2)

        // Player 1 in front of camera during Player 1's turn -> MATCHED
        val p1MatchEval = PlayerBiometricMatcher.evaluateIdentity(
            pose = poseForPlayer(3000L, 0.13f, 0.23f, 0.07f, 0xFF2258DE.toInt()),
            activePlayer = player1,
            allHumanPlayers = allPlayers,
            isTouchFallback = false
        )
        assertEquals(PlayerIdentityStatus.MATCHED, p1MatchEval.status)
        assertFalse(p1MatchEval.isWrongPlayerBlocked)

        // Player 2 steps in front of camera during Player 1's turn -> MISMATCH & identifies Player 2
        val wrongPlayerEval = PlayerBiometricMatcher.evaluateIdentity(
            pose = poseForPlayer(3100L, 0.08f, 0.30f, 0.09f, 0xFFE84228.toInt()),
            activePlayer = player1,
            allHumanPlayers = allPlayers,
            isTouchFallback = false
        )
        assertEquals(PlayerIdentityStatus.MISMATCH, wrongPlayerEval.status)
        assertTrue(wrongPlayerEval.isWrongPlayerBlocked)
        assertEquals("Player 2", wrongPlayerEval.recognizedPlayerName)

        // Even if Player 3 is unenrolled yet, Player 1 stepping in front must be blocked
        val player3Unenrolled = PlayerMatchState(
            id = 3,
            name = "Player 3",
            ballTheme = BallTheme.SOLAR_GOLD,
            handedness = Handedness.RIGHT,
            bumpersEnabled = false
        )
        val bystanderEval = PlayerBiometricMatcher.evaluateIdentity(
            pose = poseForPlayer(3200L, 0.13f, 0.23f, 0.07f, 0xFF2055DD.toInt()),
            activePlayer = player3Unenrolled,
            allHumanPlayers = allPlayers + player3Unenrolled,
            isTouchFallback = false
        )
        assertEquals(PlayerIdentityStatus.MISMATCH, bystanderEval.status)
        assertTrue(bystanderEval.isWrongPlayerBlocked)
        assertEquals("Player 1", bystanderEval.recognizedPlayerName)
    }

    @Test
    fun autoEnrollmentTrackerMemorizesBowlerAfterSteadyHold() {
        val tracker = AutoEnrollmentTracker()
        var memorized: BodyCalibration? = null
        for (t in 1000L..2100L step 100L) {
            val pose = PoseSnapshot(
                timestampMs = t,
                nose = JointPoint(0.50f, 0.18f, 0.95f),
                leftShoulder = JointPoint(0.40f, 0.30f, 0.95f),
                rightShoulder = JointPoint(0.60f, 0.30f, 0.95f),
                rightElbow = JointPoint(0.62f, 0.44f, 0.95f),
                rightWrist = JointPoint(0.62f, 0.56f, 0.95f),
                leftHip = JointPoint(0.44f, 0.54f, 0.95f),
                rightHip = JointPoint(0.56f, 0.54f, 0.95f),
                leftAnkle = JointPoint(0.44f, 0.90f, 0.95f),
                rightAnkle = JointPoint(0.56f, 0.90f, 0.95f),
                torsoColorRgb = 0xFF33AA66.toInt()
            )
            val (_, completed) = tracker.addSample(
                sample = PlayerBiometricMatcher.extractSample(pose),
                dominantHand = Handedness.RIGHT
            )
            if (completed != null) {
                memorized = completed
                break
            }
        }
        assertNotNull("Steady stance >= 850ms should auto-memorize bowler profile", memorized)
        assertTrue(memorized!!.hasBiometricSignature)
        assertTrue(memorized.hasColorSignature)
    }

    @Test
    fun gestureProcessorBlocksTrackingAndReleaseWhenWrongPlayerDetected() {
        val processor = BowlingGestureProcessor()
        fun makePose(ts: Long, wristY: Float): PoseSnapshot = PoseSnapshot(
            timestampMs = ts,
            nose = JointPoint(0.50f, 0.22f, 0.95f),
            leftShoulder = JointPoint(0.40f, 0.35f, 0.95f),
            rightShoulder = JointPoint(0.60f, 0.35f, 0.95f),
            rightElbow = JointPoint(0.62f, 0.50f, 0.95f),
            rightWrist = JointPoint(0.62f, wristY, 0.95f),
            leftHip = JointPoint(0.43f, 0.60f, 0.95f),
            rightHip = JointPoint(0.57f, 0.60f, 0.95f)
        )

        val swingFrames = listOf(
            1000L to 0.56f,
            1050L to 0.65f,
            1100L to 0.74f,
            1150L to 0.80f,
            1200L to 0.66f,
            1250L to 0.45f,
            1300L to 0.30f
        )
        for ((ts, wy) in swingFrames) {
            val out = processor.processFrame(
                pose = makePose(ts, wy),
                handedness = Handedness.RIGHT,
                swingSensitivity = 1.0f,
                spinSensitivity = 1.0f,
                deadZoneRatio = 0.15f,
                requireReadyPose = false,
                lungeBoostEnabled = true,
                calibration = BodyCalibration(),
                canThrow = true,
                allowOverheadAction = true,
                handsFreeMode = true,
                isTouchFallback = false,
                allowTrackingAndThrow = false,
                frameTimestampMs = ts
            )
            assertFalse("Wrong player must never lock ready pose", out.readyPoseJustLocked)
            assertEquals("Wrong player must never release a throw", null, out.releasedThrow)
            assertFalse("Wrong player must never trigger overhead confirm", out.overheadConfirmed)
        }
    }
}
