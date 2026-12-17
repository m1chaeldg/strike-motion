package com.kodersoft.games.bowling

import com.kodersoft.core.audio.ArcadeSoundEngine
import com.kodersoft.core.data.ScoreRepository
import com.kodersoft.core.model.CosmeticCatalog
import com.kodersoft.core.model.GameMode
import com.kodersoft.core.model.GiftRevealResult
import com.kodersoft.core.model.MatchRewardSummary
import com.kodersoft.core.model.PlayerMatchState
import com.kodersoft.core.model.RewardCalculator
import com.kodersoft.core.model.WalletUiState

/**
 * Handles post-match coin/token rewards, Pro Shop purchases, and mystery gift board reveals.
 */
class BowlingEconomyDelegate(
    private val scoreRepository: ScoreRepository,
    private val soundEngine: ArcadeSoundEngine
) {

    suspend fun awardPostMatchRewards(
        players: List<PlayerMatchState>,
        mode: GameMode,
        challengeWon: Boolean,
        soundEnabled: Boolean
    ): MatchRewardSummary {
        val humans = players.filter { !it.isAi }.ifEmpty { players }
        val bestHuman = humans.maxByOrNull { it.totalScore } ?: players.first()
        val currentEpochDay = System.currentTimeMillis() / 86_400_000L
        val currentWallet = scoreRepository.ensureWalletInitialized()

        val summary = RewardCalculator.calculateMatchReward(
            mode = mode,
            bestHumanScore = bestHuman.totalScore,
            strikes = bestHuman.strikes,
            spares = bestHuman.spares,
            challengeCompleted = challengeWon,
            previousRewardPoints = currentWallet.rewardMeterPoints,
            previousDailyStreak = currentWallet.dailyStreak,
            lastPlayEpochDay = currentWallet.lastPlayEpochDay,
            currentEpochDay = currentEpochDay
        )

        scoreRepository.updateWallet { wallet ->
            wallet.copy(
                strikeCoins = wallet.strikeCoins + summary.totalCoinsEarned,
                giftTokens = wallet.giftTokens + summary.giftTokensEarned,
                rewardMeterPoints = summary.rewardPointsAfter,
                dailyStreak = summary.newDailyStreak,
                lastPlayEpochDay = maxOf(wallet.lastPlayEpochDay, currentEpochDay)
            )
        }

        if (soundEnabled && summary.totalCoinsEarned > 0) {
            soundEngine.playCoinEarned()
        }
        return summary
    }

    suspend fun trySpendCoinsForUnlock(key: String, price: Int): Boolean {
        var purchased = false
        scoreRepository.updateWallet { wallet ->
            if (wallet.strikeCoins >= price) {
                purchased = true
                wallet.copy(strikeCoins = wallet.strikeCoins - price)
            } else {
                wallet
            }
        }
        if (purchased) {
            scoreRepository.grantCosmetic(key)
        }
        return purchased
    }

    suspend fun openMysteryGift(
        boardId: String,
        useCoinsFallback: Boolean,
        currentWallet: WalletUiState
    ): GiftRevealResult? {
        val board = CosmeticCatalog.boardById(boardId) ?: return null
        val alreadyOnBoard = currentWallet.boardUnlockedItems[boardId].orEmpty()
        val hasTokens = currentWallet.giftTokens >= board.tokenCost
        val canPayCoins = useCoinsFallback && currentWallet.strikeCoins >= board.coinFallbackCost
        if (!hasTokens && !canPayCoins) return null

        val reveal = RewardCalculator.pickNextBoardGift(board, alreadyOnBoard) ?: return null
        val wasAlreadyOwned = currentWallet.owns(reveal.item.id)
        val duplicateBonus = if (wasAlreadyOwned) {
            (reveal.item.coinPrice / 2).coerceAtLeast(35)
        } else {
            0
        }

        var paid = false
        scoreRepository.updateWallet { wallet ->
            when {
                !useCoinsFallback && wallet.giftTokens >= board.tokenCost -> {
                    paid = true
                    wallet.copy(
                        giftTokens = wallet.giftTokens - board.tokenCost,
                        strikeCoins = wallet.strikeCoins + duplicateBonus
                    )
                }
                useCoinsFallback && wallet.strikeCoins >= board.coinFallbackCost -> {
                    paid = true
                    wallet.copy(
                        strikeCoins = wallet.strikeCoins - board.coinFallbackCost + duplicateBonus
                    )
                }
                else -> wallet
            }
        }
        if (!paid) return null

        scoreRepository.recordGiftBoardUnlock(boardId, reveal.item.id)
        reveal.grandPrizeUnlocked?.let { grandPrize ->
            scoreRepository.grantCosmetic(grandPrize.id)
        }
        return reveal.copy(bonusDuplicateCoins = duplicateBonus)
    }
}
