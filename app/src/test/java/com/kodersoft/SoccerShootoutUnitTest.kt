package com.kodersoft

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.kodersoft.core.data.BowlingDatabase
import com.kodersoft.core.data.ScoreRepository
import com.kodersoft.games.soccer.SoccerPhysicsEngine
import com.kodersoft.core.model.DifficultyLevel
import com.kodersoft.games.soccer.GoalkeeperState
import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.games.soccer.PreferredFoot
import com.kodersoft.games.soccer.SoccerKickImpulse
import com.kodersoft.games.soccer.SoccerPlayMode
import com.kodersoft.games.soccer.SoccerShotOutcome
import com.kodersoft.games.soccer.SoccerGestureProcessor
import com.kodersoft.core.ui.screens.PlayHistoryStatsCalculator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SoccerShootoutUnitTest {

    private fun standingPose(
        timestampMs: Long,
        hipCenterX: Float = 0.5f,
        rightKneeY: Float = 0.72f,
        rightAnkleY: Float = 0.89f,
        rightAnkleX: Float = 0.55f,
        includeAnkles: Boolean = true
    ): PoseSnapshot {
        val lHip = JointPoint(hipCenterX - 0.05f, 0.52f, 0.95f)
        val rHip = JointPoint(hipCenterX + 0.05f, 0.52f, 0.95f)
        val lKnee = JointPoint(hipCenterX - 0.05f, 0.72f, 0.95f)
        val rKnee = JointPoint(hipCenterX + 0.05f, rightKneeY, 0.95f)
        val lAnkle = if (includeAnkles) JointPoint(hipCenterX - 0.05f, 0.89f, 0.95f) else null
        val rAnkle = if (includeAnkles) JointPoint(rightAnkleX, rightAnkleY, 0.95f) else null
        return PoseSnapshot(
            timestampMs = timestampMs,
            nose = JointPoint(hipCenterX, 0.16f, 0.95f),
            leftShoulder = JointPoint(hipCenterX - 0.09f, 0.28f, 0.95f),
            rightShoulder = JointPoint(hipCenterX + 0.09f, 0.28f, 0.95f),
            leftHip = lHip,
            rightHip = rHip,
            leftKnee = lKnee,
            rightKnee = rKnee,
            leftAnkle = lAnkle,
            rightAnkle = rAnkle
        )
    }

    @Test
    fun `ankle and knee tracking detects rapid kick with aim steering`() {
        val processor = SoccerGestureProcessor()
        processor.reset(nowMs = 1_000L)

        // Feed standing stance frames after cooldown (cooldown ends at 1420ms)
        var t = 1_500L
        repeat(6) {
            val res = processor.processFrame(
                pose = standingPose(timestampMs = t, hipCenterX = 0.62f, rightAnkleX = 0.69f),
                preferredFoot = PreferredFoot.AUTO,
                swingSensitivity = 1.0f,
                canKickNow = true,
                allowOverheadAction = false,
                handsFreeMode = false,
                isTouchFallback = false
            )
            assertTrue(res.motionState.isBodyFramed)
            assertTrue(res.motionState.isLowerBodyVisible)
            assertFalse(res.motionState.isUsingKneeFallback)
            t += 30L
        }

        // Simulate rapid upward ankle + knee snap kicking toward the right side
        var detectedKick: SoccerKickImpulse? = null
        val kickFrames = listOf(
            Pair(0.68f, 0.80f),
            Pair(0.62f, 0.66f),
            Pair(0.57f, 0.56f),
            Pair(0.54f, 0.49f)
        )
        for ((kneeY, ankleY) in kickFrames) {
            t += 30L
            val res = processor.processFrame(
                pose = standingPose(
                    timestampMs = t,
                    hipCenterX = 0.62f,
                    rightKneeY = kneeY,
                    rightAnkleY = ankleY,
                    rightAnkleX = 0.72f
                ),
                preferredFoot = PreferredFoot.AUTO,
                swingSensitivity = 1.0f,
                canKickNow = true,
                allowOverheadAction = false,
                handsFreeMode = false,
                isTouchFallback = false
            )
            if (res.kick != null) {
                detectedKick = res.kick
                break
            }
        }

        assertNotNull("Expected ankle/knee snap to trigger a kick impulse", detectedKick)
        assertEquals(PreferredFoot.RIGHT, detectedKick!!.kickingFoot)
        assertTrue("Expected positive right aim from stance & foot offset", detectedKick.aimX > 0.1f)
        assertTrue("Expected valid power range", detectedKick.powerNorm in 0.48f..1.0f)
    }

    @Test
    fun `knee only fallback detects kick when ankles are out of frame`() {
        val processor = SoccerGestureProcessor()
        processor.reset(nowMs = 1_000L)

        var t = 1_550L
        repeat(5) {
            val res = processor.processFrame(
                pose = standingPose(timestampMs = t, includeAnkles = false),
                preferredFoot = PreferredFoot.RIGHT,
                swingSensitivity = 1.0f,
                canKickNow = true,
                allowOverheadAction = false,
                handsFreeMode = false,
                isTouchFallback = false
            )
            assertTrue(res.motionState.isUsingKneeFallback)
            t += 30L
        }

        var detectedKick: SoccerKickImpulse? = null
        val kneeHeights = listOf(0.67f, 0.59f, 0.53f, 0.49f)
        for (ky in kneeHeights) {
            t += 30L
            val res = processor.processFrame(
                pose = standingPose(timestampMs = t, rightKneeY = ky, includeAnkles = false),
                preferredFoot = PreferredFoot.RIGHT,
                swingSensitivity = 1.0f,
                canKickNow = true,
                allowOverheadAction = false,
                handsFreeMode = false,
                isTouchFallback = false
            )
            if (res.kick != null) {
                detectedKick = res.kick
                break
            }
        }

        assertNotNull("Expected knee-only fallback to trigger kick", detectedKick)
    }

    @Test
    fun `physics engine scores top bin and target hit when keeper dives away`() {
        val impulse = SoccerKickImpulse(
            aimX = 0.72f,
            loftNorm = 0.76f,
            powerNorm = 0.88f,
            curlSpin = 0f,
            kickingFoot = PreferredFoot.RIGHT
        )
        val launch = SoccerPhysicsEngine.launchPenaltyKick(
            impulse = impulse,
            difficulty = DifficultyLevel.EASY,
            isGoldenBall = false,
            currentKeeper = GoalkeeperState()
        )
        // Force keeper to dive to opposite post so shot is guaranteed unblocked
        var keeper = launch.keeper.copy(targetX = -0.8f, diveDirection = -1)
        var ball = launch.ball
        var targets = SoccerPhysicsEngine.buildTargetRushZones()
        var resolved: SoccerPhysicsEngine.StepEvent.ShotResolved? = null

        var steps = 0
        while (ball.isInFlight && steps < 180) {
            val step = SoccerPhysicsEngine.step(
                ball = ball,
                keeper = keeper,
                targets = targets,
                difficulty = DifficultyLevel.EASY,
                isGoldenBall = false,
                dtSec = 1f / 60f
            )
            ball = step.ball
            keeper = step.keeper
            targets = step.targets
            val hit = step.events.filterIsInstance<SoccerPhysicsEngine.StepEvent.ShotResolved>().firstOrNull()
            if (hit != null) resolved = hit
            steps++
        }

        assertNotNull("Expected shot to resolve at goal line", resolved)
        assertTrue("Expected goal outcome, got ${resolved?.outcome}", resolved!!.outcome.isGoal)
        assertEquals(SoccerShotOutcome.TOP_BIN_GOAL, resolved.outcome)
        assertTrue("Expected top-right target bonus hit", resolved.hitTargetBonus)
    }

    @Test
    fun `soccer match persistence stores record and computes history stats`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, BowlingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ScoreRepository(db.bowlingDao())
            repo.saveCompletedSoccerMatch(
                playModeLabel = SoccerPlayMode.SHOOTOUT_SOLO.label,
                difficultyName = DifficultyLevel.NORMAL.name,
                player1Name = "Jordan",
                opponentLabel = "Keeper (Normal)",
                playerWon = true,
                scoreSummary = "6 pts (4/5)",
                goalsScored = 4,
                shotsTaken = 5,
                topBinGoals = 2,
                powerGoals = 1,
                bestStreak = 3
            )

            val saved = repo.soccerMatches.first()
            assertEquals(1, saved.size)
            assertEquals("Jordan", saved.first().player1Name)

            val stats = PlayHistoryStatsCalculator.computeSoccerStats(saved)
            assertEquals(1, stats.matchesPlayed)
            assertEquals(1, stats.wins)
            assertEquals(100, stats.winRatePercent)
            assertEquals(4, stats.totalGoals)
            assertEquals(2, stats.topBinGoals)
            assertEquals(1, stats.powerGoals)
            assertEquals(3, stats.bestStreak)
        } finally {
            db.close()
        }
    }
}
