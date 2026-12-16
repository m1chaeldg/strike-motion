package com.kodersoft.games.barnyardblitz

import kotlin.math.abs

/**
 * Core rules and scoring progression for Barnyard Blitz (15s micro-games,
 * 15% tie-breaker speedup, first to target wins).
 */
object BarnyardBlitzPhysics {
    const val ROUND_DURATION_SEC = 15f
    const val TIE_BREAKER_SPEED_MULT = 1.15f

    fun isTieBreakerRound(p1Wins: Int, p2Wins: Int, winsToCrown: Int): Boolean {
        return winsToCrown > 1 && p1Wins == winsToCrown - 1 && p2Wins == winsToCrown - 1
    }

    fun speedMultiplierForRound(p1Wins: Int, p2Wins: Int, winsToCrown: Int): Float {
        return if (isTieBreakerRound(p1Wins, p2Wins, winsToCrown)) TIE_BREAKER_SPEED_MULT else 1f
    }

    fun roundWinnerSlot(p1Score: Float, p2Score: Float): Int {
        return when {
            abs(p1Score - p2Score) < 0.01f -> 0 // tie
            p1Score > p2Score -> 1
            else -> 2
        }
    }

    fun nextMicroGame(roundIndex: Int, mode: BarnyardGameMode, practiceGame: BarnyardMicroGame): BarnyardMicroGame {
        if (mode == BarnyardGameMode.PRACTICE) return practiceGame
        val all = BarnyardMicroGame.entries
        return all[(roundIndex - 1).coerceAtLeast(0) % all.size]
    }
}
