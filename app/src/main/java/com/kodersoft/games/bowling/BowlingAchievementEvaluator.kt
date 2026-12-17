package com.kodersoft.games.bowling

import com.kodersoft.core.data.ScoreRepository
import com.kodersoft.core.model.AchievementId
import com.kodersoft.core.model.ChallengeDef
import com.kodersoft.core.model.ChallengeGoalType
import com.kodersoft.core.model.GameMode
import com.kodersoft.core.model.MatchConfig
import com.kodersoft.core.model.PlayerMatchState

/**
 * Evaluates bowling achievements and challenge goals without coupling scoring rules to the ViewModel.
 */
class BowlingAchievementEvaluator(
    private val scoreRepository: ScoreRepository
) {

    fun isChallengeGoalMet(challenge: ChallengeDef, player: PlayerMatchState): Boolean {
        if (!challenge.allowBumpers && player.usedBumpersInMatch) return false
        return when (challenge.goalType) {
            ChallengeGoalType.TURKEY_STREAK ->
                player.consecutiveStrikes >= challenge.targetValue
            ChallengeGoalType.SPARES_IN_FIVE ->
                player.spares >= challenge.targetValue
            ChallengeGoalType.SCORE_NO_BUMPERS ->
                !player.usedBumpersInMatch && player.totalScore >= challenge.targetValue
            ChallengeGoalType.SPECIAL_LANE_SCORE ->
                player.totalScore >= challenge.targetValue
            ChallengeGoalType.FIVE_STRIKES_MATCH ->
                player.strikes >= challenge.targetValue
        }
    }

    fun buildChallengeStatusText(challenge: ChallengeDef, player: PlayerMatchState): String {
        return when (challenge.goalType) {
            ChallengeGoalType.TURKEY_STREAK ->
                "Goal: ${player.consecutiveStrikes}/${challenge.targetValue} Strikes in a row"
            ChallengeGoalType.SPARES_IN_FIVE ->
                "Goal: ${player.spares}/${challenge.targetValue} Spares"
            ChallengeGoalType.SCORE_NO_BUMPERS ->
                "Goal: ${player.totalScore}/${challenge.targetValue} pts (No Bumpers)"
            ChallengeGoalType.SPECIAL_LANE_SCORE ->
                "Goal: ${player.totalScore}/${challenge.targetValue} pts on ${challenge.specialLaneId}"
            ChallengeGoalType.FIVE_STRIKES_MATCH ->
                "Goal: ${player.strikes}/${challenge.targetValue} Total Strikes"
        }
    }

    fun challengeToAchievement(challenge: ChallengeDef): AchievementId = when (challenge) {
        ChallengeDef.TURKEY_TIME -> AchievementId.CHALLENGE_TURKEY
        ChallengeDef.SPARE_SHARK -> AchievementId.CHALLENGE_SPARES
        ChallengeDef.CLEAN_140 -> AchievementId.CHALLENGE_CLEAN_140
        ChallengeDef.SLIDER_ACE -> AchievementId.CHALLENGE_SLIDER
        ChallengeDef.STRIKE_STORM -> AchievementId.CHALLENGE_STORM
    }

    suspend fun evaluateRollAchievements(
        streak: Int,
        hadSlideBoost: Boolean
    ): List<AchievementId> {
        val newlyUnlocked = mutableListOf<AchievementId>()
        if (scoreRepository.unlockAchievementIfNew(AchievementId.FIRST_STRIKE)) {
            newlyUnlocked.add(AchievementId.FIRST_STRIKE)
        }
        if (streak >= 2 && scoreRepository.unlockAchievementIfNew(AchievementId.DOUBLE_STRIKE)) {
            newlyUnlocked.add(AchievementId.DOUBLE_STRIKE)
        }
        if (streak >= 3 && scoreRepository.unlockAchievementIfNew(AchievementId.TURKEY)) {
            newlyUnlocked.add(AchievementId.TURKEY)
        }
        if (hadSlideBoost && scoreRepository.unlockAchievementIfNew(AchievementId.SLIDE_STRIKE)) {
            newlyUnlocked.add(AchievementId.SLIDE_STRIKE)
        }
        return newlyUnlocked
    }

    suspend fun evaluateMatchCompleteAchievements(
        players: List<PlayerMatchState>,
        config: MatchConfig
    ): List<AchievementId> {
        val humans = players.filter { !it.isAi }
        val bots = players.filter { it.isAi }
        val bestHuman = humans.maxByOrNull { it.totalScore } ?: return emptyList()
        val newlyUnlocked = mutableListOf<AchievementId>()

        if (bestHuman.spares >= 3 &&
            scoreRepository.unlockAchievementIfNew(AchievementId.SPARE_PICKUP)
        ) {
            newlyUnlocked.add(AchievementId.SPARE_PICKUP)
        }
        if (config.mode == GameMode.SPECIAL &&
            scoreRepository.unlockAchievementIfNew(AchievementId.OBSTACLE_CLEAR)
        ) {
            newlyUnlocked.add(AchievementId.OBSTACLE_CLEAR)
        }
        if (config.mode == GameMode.KNOCKOUT &&
            players.firstOrNull { !it.isEliminated }?.isAi == false &&
            scoreRepository.unlockAchievementIfNew(AchievementId.KNOCKOUT_CHAMP)
        ) {
            newlyUnlocked.add(AchievementId.KNOCKOUT_CHAMP)
        }
        val bestBotScore = bots.maxOfOrNull { it.totalScore } ?: 0
        if (bots.isNotEmpty() &&
            bestHuman.totalScore > bestBotScore &&
            scoreRepository.unlockAchievementIfNew(AchievementId.BOT_VICTORY)
        ) {
            newlyUnlocked.add(AchievementId.BOT_VICTORY)
        }
        if (bestHuman.totalScore >= 150 &&
            scoreRepository.unlockAchievementIfNew(AchievementId.CLUB_150)
        ) {
            newlyUnlocked.add(AchievementId.CLUB_150)
        }
        if (bestHuman.totalScore >= 200 &&
            scoreRepository.unlockAchievementIfNew(AchievementId.CLUB_200)
        ) {
            newlyUnlocked.add(AchievementId.CLUB_200)
        }
        return newlyUnlocked
    }
}
