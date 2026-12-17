package com.kodersoft.games.bowling

import com.kodersoft.core.data.BowlingDao
import com.kodersoft.core.data.ScoreRepository
import com.kodersoft.core.model.AchievementId
import com.kodersoft.core.model.BallTheme
import com.kodersoft.core.model.ChallengeDef
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PlayerMatchState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class BowlingAchievementEvaluatorTest {

    private val dummyDao: BowlingDao = Proxy.newProxyInstance(
        BowlingDao::class.java.classLoader,
        arrayOf(BowlingDao::class.java)
    ) { _, _, _ -> null } as BowlingDao

    private val evaluator = BowlingAchievementEvaluator(ScoreRepository(dummyDao))

    @Test
    fun isChallengeGoalMet_rejectsBumpersWhenDisallowed() {
        val player = PlayerMatchState(
            id = 1,
            name = "P1",
            ballTheme = BallTheme.CORAL_SWIRL,
            handedness = Handedness.RIGHT,
            bumpersEnabled = true,
            totalScore = 180,
            usedBumpersInMatch = true
        )
        assertFalse(evaluator.isChallengeGoalMet(ChallengeDef.CLEAN_140, player))
    }

    @Test
    fun isChallengeGoalMet_acceptsTurkeyStreak() {
        val player = PlayerMatchState(
            id = 1,
            name = "P1",
            ballTheme = BallTheme.CORAL_SWIRL,
            handedness = Handedness.RIGHT,
            bumpersEnabled = false,
            consecutiveStrikes = 3
        )
        assertTrue(evaluator.isChallengeGoalMet(ChallengeDef.TURKEY_TIME, player))
        assertEquals(
            AchievementId.CHALLENGE_TURKEY,
            evaluator.challengeToAchievement(ChallengeDef.TURKEY_TIME)
        )
    }

    @Test
    fun buildChallengeStatusText_formatsProgressCorrectly() {
        val player = PlayerMatchState(
            id = 1,
            name = "P1",
            ballTheme = BallTheme.CORAL_SWIRL,
            handedness = Handedness.RIGHT,
            bumpersEnabled = false,
            spares = 2
        )
        val text = evaluator.buildChallengeStatusText(ChallengeDef.SPARE_SHARK, player)
        assertTrue(text.contains("2/"))
        assertTrue(text.contains("Spares"))
    }
}
