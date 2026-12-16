package com.kodersoft

import com.kodersoft.games.court.CourtRulesEngine
import com.kodersoft.games.court.CourtMatchLength
import com.kodersoft.games.court.CourtSport
import com.kodersoft.games.court.CourtTeam
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.games.court.RacketGestureProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CourtSplitPvpUnitTest {

    @Test
    fun tennisLocalPvp_alternatesServerAndUsesPlayerNames() {
        var score = CourtRulesEngine.initialScore(CourtSport.TENNIS, CourtMatchLength.STANDARD)
        assertEquals(CourtTeam.PLAYER, score.servingTeam)
        assertEquals(1, score.servingPlayerSlot)

        // Player 2 wins 4 straight points to take game 1
        var lastResult: CourtRulesEngine.ScoreUpdateResult? = null
        repeat(4) {
            val res = CourtRulesEngine.recordPoint(
                current = score,
                winner = CourtTeam.OPPONENT,
                sport = CourtSport.TENNIS,
                length = CourtMatchLength.STANDARD,
                wasAce = false,
                wasSmash = false,
                rallyCount = 3,
                player1Name = "Alex",
                opponentName = "Sam",
                isLocalPvp = true
            )
            lastResult = res
            score = res.score
        }

        assertEquals(1, score.opponentGames)
        assertEquals(CourtTeam.OPPONENT, score.servingTeam)
        assertEquals(2, score.servingPlayerSlot)
        assertTrue(lastResult?.announcementText?.contains("Sam") == true)
    }

    @Test
    fun badmintonCoop_rotatesServingPlayerSlotOnServeChange() {
        var score = CourtRulesEngine.initialScore(CourtSport.BADMINTON, CourtMatchLength.QUICK)
        assertEquals(1, score.servingPlayerSlot)

        // Opponent wins rally -> takes serve
        score = CourtRulesEngine.recordPoint(
            current = score,
            winner = CourtTeam.OPPONENT,
            sport = CourtSport.BADMINTON,
            length = CourtMatchLength.QUICK,
            wasAce = false,
            wasSmash = false,
            rallyCount = 2,
            isDoublesCoop = true
        ).score
        assertEquals(CourtTeam.OPPONENT, score.servingTeam)

        // Player team wins rally -> regains serve, slot rotates to Player 2
        score = CourtRulesEngine.recordPoint(
            current = score,
            winner = CourtTeam.PLAYER,
            sport = CourtSport.BADMINTON,
            length = CourtMatchLength.QUICK,
            wasAce = false,
            wasSmash = false,
            rallyCount = 4,
            isDoublesCoop = true
        ).score
        assertEquals(CourtTeam.PLAYER, score.servingTeam)
        assertEquals(2, score.servingPlayerSlot)
    }

    @Test
    fun racketGestureProcessor_assignsZoneSlotHintForLeftAndRightPlayers() {
        val leftProcessor = RacketGestureProcessor()
        val rightProcessor = RacketGestureProcessor()

        fun frame(t: Long, centerX: Float, wristX: Float, wristY: Float): PoseSnapshot = PoseSnapshot(
            timestampMs = t,
            leftShoulder = JointPoint(centerX - 0.05f, 0.45f, 0.95f),
            rightShoulder = JointPoint(centerX + 0.05f, 0.45f, 0.95f),
            rightWrist = JointPoint(wristX, wristY, 0.95f)
        )

        // Feed fast forehand sweep inside left zone (center = 0.25)
        var p1Res = leftProcessor.processFrame(
            pose = frame(100L, 0.25f, 0.31f, 0.50f),
            handedness = Handedness.RIGHT,
            swingSensitivity = 1.0f,
            canHitNow = true,
            isSmashWindowOpen = false,
            isPreServe = false,
            isTouchFallback = false,
            zoneCenterX = 0.25f,
            zoneScaleX = 0.50f
        )
        leftProcessor.processFrame(
            pose = frame(135L, 0.25f, 0.25f, 0.49f),
            handedness = Handedness.RIGHT,
            swingSensitivity = 1.0f,
            canHitNow = true,
            isSmashWindowOpen = false,
            isPreServe = false,
            isTouchFallback = false,
            zoneCenterX = 0.25f,
            zoneScaleX = 0.50f
        )
        p1Res = leftProcessor.processFrame(
            pose = frame(170L, 0.25f, 0.14f, 0.48f),
            handedness = Handedness.RIGHT,
            swingSensitivity = 1.0f,
            canHitNow = true,
            isSmashWindowOpen = false,
            isPreServe = false,
            isTouchFallback = false,
            zoneCenterX = 0.25f,
            zoneScaleX = 0.50f
        )
        assertNotNull(p1Res.swing)
        assertEquals(1, p1Res.swing?.playerSlotHint)

        // Feed fast sweep inside right zone (center = 0.75)
        rightProcessor.processFrame(
            pose = frame(100L, 0.75f, 0.81f, 0.50f),
            handedness = Handedness.RIGHT,
            swingSensitivity = 1.0f,
            canHitNow = true,
            isSmashWindowOpen = false,
            isPreServe = false,
            isTouchFallback = false,
            zoneCenterX = 0.75f,
            zoneScaleX = 0.50f
        )
        rightProcessor.processFrame(
            pose = frame(135L, 0.75f, 0.75f, 0.49f),
            handedness = Handedness.RIGHT,
            swingSensitivity = 1.0f,
            canHitNow = true,
            isSmashWindowOpen = false,
            isPreServe = false,
            isTouchFallback = false,
            zoneCenterX = 0.75f,
            zoneScaleX = 0.50f
        )
        val p2Res = rightProcessor.processFrame(
            pose = frame(170L, 0.75f, 0.64f, 0.48f),
            handedness = Handedness.RIGHT,
            swingSensitivity = 1.0f,
            canHitNow = true,
            isSmashWindowOpen = false,
            isPreServe = false,
            isTouchFallback = false,
            zoneCenterX = 0.75f,
            zoneScaleX = 0.50f
        )
        assertNotNull(p2Res.swing)
        assertEquals(2, p2Res.swing?.playerSlotHint)
    }
}
