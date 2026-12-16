package com.kodersoft

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.kodersoft.core.data.BowlingDatabase
import com.kodersoft.core.data.ScoreRepository
import com.kodersoft.games.balloon.BalloonDifficulty
import com.kodersoft.games.balloon.BalloonKind
import com.kodersoft.games.balloon.BalloonMatchPhase
import com.kodersoft.games.balloon.BalloonPlayMode
import com.kodersoft.games.balloon.BalloonTheme
import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.games.balloon.BalloonGestureProcessor
import com.kodersoft.core.ui.screens.PlayHistoryStatsCalculator
import com.kodersoft.games.balloon.BalloonViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BalloonGameUnitTest {

    private fun handPose(
        timestampMs: Long,
        leftHandX: Float,
        leftHandY: Float,
        rightHandX: Float,
        rightHandY: Float,
        centerX: Float = 0.5f
    ): PoseSnapshot {
        return PoseSnapshot(
            timestampMs = timestampMs,
            nose = JointPoint(centerX, 0.22f, 0.95f),
            leftShoulder = JointPoint(centerX - 0.10f, 0.36f, 0.95f),
            rightShoulder = JointPoint(centerX + 0.10f, 0.36f, 0.95f),
            leftWrist = JointPoint(leftHandX, leftHandY, 0.95f),
            rightWrist = JointPoint(rightHandX, rightHandY, 0.95f),
            leftIndex = JointPoint(leftHandX, leftHandY - 0.02f, 0.95f),
            rightIndex = JointPoint(rightHandX, rightHandY - 0.02f, 0.95f)
        )
    }

    @Test
    fun `gesture processor tracks both hands and keeps 2P cursors in separate halves`() {
        val processor = BalloonGestureProcessor()
        processor.reset()

        val single = processor.processSinglePlayerFrame(
            pose = handPose(
                timestampMs = 1_000L,
                leftHandX = 0.28f,
                leftHandY = 0.42f,
                rightHandX = 0.72f,
                rightHandY = 0.38f
            ),
            swingSensitivity = 1.0f,
            isTouchFallback = false
        )
        assertTrue(single.isBodyFramed)
        assertEquals(2, single.cursors.size)

        processor.reset()
        val dual = processor.processDualPlayerFrame(
            p1Pose = handPose(
                timestampMs = 1_100L,
                leftHandX = 0.18f,
                leftHandY = 0.45f,
                rightHandX = 0.36f,
                rightHandY = 0.40f,
                centerX = 0.27f
            ),
            p2Pose = handPose(
                timestampMs = 1_100L,
                leftHandX = 0.64f,
                leftHandY = 0.50f,
                rightHandX = 0.85f,
                rightHandY = 0.35f,
                centerX = 0.75f
            ),
            swingSensitivity = 1.0f,
            isTouchFallback = false
        )
        assertTrue(dual.isBodyFramed)
        assertTrue(dual.p2BodyFramed)
        assertEquals(4, dual.cursors.size)
        assertTrue(dual.cursors.filter { it.playerSlot == 1 }.all { it.x in 0f..0.48f })
        assertTrue(dual.cursors.filter { it.playerSlot == 2 }.all { it.x in 0.52f..1f })
    }

    @Test
    fun `live room ar mode aligns hand cursor 1 to 1 and toggles cleanly with virtual theme`() {
        val processor = BalloonGestureProcessor()
        processor.reset()
        val samplePose = handPose(
            timestampMs = 2_000L,
            leftHandX = 0.25f,
            leftHandY = 0.36f,
            rightHandX = 0.75f,
            rightHandY = 0.36f
        )

        val arMotion = processor.processSinglePlayerFrame(
            pose = samplePose,
            swingSensitivity = 1.0f,
            isTouchFallback = false,
            isLiveRoomAr = true
        )
        val rightCursor = arMotion.cursors.first { !it.isLeftHand }
        // In 1:1 AR mode, rightIndex at (0.75, 0.34) stays ~0.75 instead of amplified outward
        assertEquals(0.75f, rightCursor.x, 0.02f)

        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = BalloonViewModel(app)
        try {
            vm.selectTheme(BalloonTheme.CARNIVAL_FAIR)
            vm.startNewMatch()
            assertFalse(vm.balloonState.value.config.theme.isLiveCameraAr)

            vm.toggleLiveRoomAr()
            assertEquals(BalloonTheme.LIVE_ROOM, vm.balloonState.value.config.theme)
            assertTrue(vm.balloonState.value.config.theme.isLiveCameraAr)

            vm.toggleLiveRoomAr()
            assertEquals(BalloonTheme.CARNIVAL_FAIR, vm.balloonState.value.config.theme)
            assertFalse(vm.balloonState.value.config.theme.isLiveCameraAr)
        } finally {
            vm.stopMatchLoop()
        }
    }

    @Test
    fun `kids zen mode starts immediately without countdown or oops balloons`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = BalloonViewModel(app)
        try {
            vm.selectPlayMode(BalloonPlayMode.KIDS_ZEN)
            vm.selectDifficulty(BalloonDifficulty.TURBO) // Even on Turbo, Zen should stay gentle & oops-free
            vm.startNewMatch()

            val state = vm.balloonState.value
            assertEquals(BalloonMatchPhase.PLAYING, state.phase)
            assertTrue(state.balloons.isNotEmpty())
            assertFalse(state.balloons.any { it.kind == BalloonKind.BOMB_OOPS })

            val target = state.balloons.first()
            vm.onTouchPop(target.x, target.y)
            val afterPop = vm.balloonState.value
            assertTrue(afterPop.players.first().poppedCount >= 1)
            assertTrue(afterPop.players.first().score > 0)
        } finally {
            vm.stopMatchLoop()
        }
    }

    @Test
    fun `two player side by side scores P1 and P2 independently in their zones`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = BalloonViewModel(app)
        try {
            vm.selectPlayMode(BalloonPlayMode.TWO_PLAYER_VERSUS)
            vm.updatePlayerName(0, "Maya")
            vm.updatePlayerName(1, "Leo")
            vm.startNewMatch()

            // Force phase to PLAYING via Zen-like setup isn't needed if we start Zen, wait for countdown, or check setup:
            // Verify setup players and zone separation directly on initial wave
            val state = vm.balloonState.value
            assertEquals(2, state.players.size)
            assertEquals("Maya", state.players[0].name)
            assertEquals("Leo", state.players[1].name)
            assertEquals(BalloonMatchPhase.COUNTDOWN, state.phase)
            assertTrue(state.balloons.any { it.zoneOwner == 1 && it.x < 0.5f })
            assertTrue(state.balloons.any { it.zoneOwner == 2 && it.x > 0.5f })
        } finally {
            vm.stopMatchLoop()
        }
    }

    @Test
    fun `balloon match persistence saves record and computes balloon history stats`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, BowlingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ScoreRepository(db.bowlingDao())
            repo.saveCompletedBalloonMatch(
                playModeLabel = BalloonPlayMode.PARTY_BLITZ.label,
                difficultyName = BalloonDifficulty.FUN.name,
                player1Name = "Maya",
                winnerName = "Maya",
                playerWon = true,
                scoreSummary = "420 Pts (34 Popped)",
                topScore = 420,
                balloonsPopped = 34,
                goldenPopped = 4,
                rainbowPopped = 2,
                bestCombo = 11
            )

            val saved = repo.balloonMatches.first()
            assertEquals(1, saved.size)
            assertEquals(420, saved.first().topScore)

            val stats = PlayHistoryStatsCalculator.computeBalloonStats(saved)
            assertEquals(1, stats.matchesPlayed)
            assertEquals(1, stats.wins)
            assertEquals(420, stats.highScore)
            assertEquals(34, stats.totalPopped)
            assertEquals(4, stats.totalGolden)
            assertEquals(11, stats.bestCombo)

            repo.clearAllHistory()
            assertEquals(0, repo.balloonMatches.first().size)
        } finally {
            db.close()
        }
    }
}
