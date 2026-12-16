package com.kodersoft.engine

import com.kodersoft.model.CourtMatchLength
import com.kodersoft.model.CourtScoreState
import com.kodersoft.model.CourtSport
import com.kodersoft.model.CourtTeam
import kotlin.math.abs

/**
 * Handles authentic Tennis (0-15-30-40-Deuce-Ad + Games) and Badminton (Rally-point to 7/11/21, win by 2)
 * scoring rules.
 */
object CourtRulesEngine {

    data class ScoreUpdateResult(
        val score: CourtScoreState,
        val gameJustWonBy: CourtTeam? = null,
        val matchWinner: CourtTeam? = null,
        val announcementText: String? = null
    )

    fun initialScore(sport: CourtSport, length: CourtMatchLength): CourtScoreState {
        return CourtScoreState(
            playerDisplayPoint = "0",
            opponentDisplayPoint = "0",
            servingTeam = CourtTeam.PLAYER,
            serveFromRight = true,
            matchStatusLabel = if (sport == CourtSport.TENNIS) {
                "First to ${length.tennisGamesToWin} ${if (length.tennisGamesToWin == 1) "Game" else "Games"}"
            } else {
                "First to ${length.badmintonPointsToWin} Pts"
            }
        )
    }

    fun recordPoint(
        current: CourtScoreState,
        winner: CourtTeam,
        sport: CourtSport,
        length: CourtMatchLength,
        wasAce: Boolean,
        wasSmash: Boolean,
        rallyCount: Int,
        player1Name: String = "Player 1",
        opponentName: String = "Opponent",
        isLocalPvp: Boolean = false,
        isDoublesCoop: Boolean = false
    ): ScoreUpdateResult {
        val nextWinners = current.playerWinners + if (winner == CourtTeam.PLAYER) 1 else 0
        val nextAces = current.playerAces + if (winner == CourtTeam.PLAYER && wasAce) 1 else 0
        val nextSmashes = current.playerSmashes + if (winner == CourtTeam.PLAYER && wasSmash) 1 else 0
        val nextBestRally = maxOf(current.bestRally, rallyCount)

        return if (sport == CourtSport.TENNIS) {
            recordTennisPoint(
                current.copy(
                    playerWinners = nextWinners,
                    playerAces = nextAces,
                    playerSmashes = nextSmashes,
                    bestRally = nextBestRally,
                    rallyCount = 0
                ),
                winner = winner,
                gamesToWin = length.tennisGamesToWin,
                player1Name = player1Name,
                opponentName = opponentName,
                isLocalPvp = isLocalPvp,
                isDoublesCoop = isDoublesCoop
            )
        } else {
            recordBadmintonPoint(
                current.copy(
                    playerWinners = nextWinners,
                    playerAces = nextAces,
                    playerSmashes = nextSmashes,
                    bestRally = nextBestRally,
                    rallyCount = 0
                ),
                winner = winner,
                targetPoints = length.badmintonPointsToWin,
                player1Name = player1Name,
                opponentName = opponentName,
                isLocalPvp = isLocalPvp,
                isDoublesCoop = isDoublesCoop
            )
        }
    }

    private fun recordTennisPoint(
        current: CourtScoreState,
        winner: CourtTeam,
        gamesToWin: Int,
        player1Name: String,
        opponentName: String,
        isLocalPvp: Boolean,
        isDoublesCoop: Boolean
    ): ScoreUpdateResult {
        var pPts = current.playerPoints
        var oPts = current.opponentPoints
        if (winner == CourtTeam.PLAYER) pPts++ else oPts++

        val pWonGame = pPts >= 4 && (pPts - oPts) >= 2
        val oWonGame = oPts >= 4 && (oPts - pPts) >= 2

        val pLabel = if (isLocalPvp) player1Name else "Team Player"
        val oLabel = if (isLocalPvp) opponentName else "Opponent"

        if (pWonGame || oWonGame) {
            val gameWinner = if (pWonGame) CourtTeam.PLAYER else CourtTeam.OPPONENT
            val pGames = current.playerGames + if (pWonGame) 1 else 0
            val oGames = current.opponentGames + if (oWonGame) 1 else 0
            val matchWinner = when {
                pGames >= gamesToWin -> CourtTeam.PLAYER
                oGames >= gamesToWin -> CourtTeam.OPPONENT
                else -> null
            }
            val nextServer = if (current.servingTeam == CourtTeam.PLAYER) CourtTeam.OPPONENT else CourtTeam.PLAYER
            val nextServeSlot = when {
                isLocalPvp -> if (nextServer == CourtTeam.PLAYER) 1 else 2
                isDoublesCoop && nextServer == CourtTeam.PLAYER -> if (current.servingPlayerSlot == 1) 2 else 1
                else -> current.servingPlayerSlot
            }
            val updated = current.copy(
                playerPoints = 0,
                opponentPoints = 0,
                playerGames = pGames,
                opponentGames = oGames,
                servingTeam = nextServer,
                servingPlayerSlot = nextServeSlot,
                serveFromRight = true,
                playerDisplayPoint = "0",
                opponentDisplayPoint = "0",
                matchStatusLabel = if (matchWinner != null) {
                    "FINAL $pGames - $oGames"
                } else {
                    "Games $pGames - $oGames"
                }
            )
            val speech = when (matchWinner) {
                CourtTeam.PLAYER -> "Game, set, and match! $pLabel wins!"
                CourtTeam.OPPONENT -> "Game and match to $oLabel!"
                null -> if (pWonGame) "Game to $pLabel!" else "Game to $oLabel!"
            }
            return ScoreUpdateResult(
                score = updated,
                gameJustWonBy = gameWinner,
                matchWinner = matchWinner,
                announcementText = speech
            )
        }

        val (pStr, oStr) = formatTennisPoints(pPts, oPts)
        val totalPts = pPts + oPts
        val serveRight = (totalPts % 2) == 0

        val callout = when {
            pPts >= 3 && oPts >= 3 && pPts == oPts -> "Deuce!"
            pPts >= 3 && oPts >= 3 && pPts > oPts -> "Advantage $pLabel!"
            pPts >= 3 && oPts >= 3 && oPts > pPts -> "Advantage $oLabel!"
            pPts >= 3 && (pPts - oPts) >= 1 && current.playerGames + 1 >= gamesToWin -> "Match point!"
            else -> "${speakTennisVal(pPts)} - ${speakTennisVal(oPts)}"
        }

        return ScoreUpdateResult(
            score = current.copy(
                playerPoints = pPts,
                opponentPoints = oPts,
                serveFromRight = serveRight,
                playerDisplayPoint = pStr,
                opponentDisplayPoint = oStr,
                matchStatusLabel = "Games ${current.playerGames} - ${current.opponentGames}"
            ),
            announcementText = callout
        )
    }

    private fun recordBadmintonPoint(
        current: CourtScoreState,
        winner: CourtTeam,
        targetPoints: Int,
        player1Name: String,
        opponentName: String,
        isLocalPvp: Boolean,
        isDoublesCoop: Boolean
    ): ScoreUpdateResult {
        val pPts = current.playerPoints + if (winner == CourtTeam.PLAYER) 1 else 0
        val oPts = current.opponentPoints + if (winner == CourtTeam.OPPONENT) 1 else 0
        val cap = targetPoints + 9

        val pWon = (pPts >= targetPoints && (pPts - oPts) >= 2) || pPts >= cap
        val oWon = (oPts >= targetPoints && (oPts - pPts) >= 2) || oPts >= cap
        val matchWinner = when {
            pWon -> CourtTeam.PLAYER
            oWon -> CourtTeam.OPPONENT
            else -> null
        }
        val serveRight = ((if (winner == CourtTeam.PLAYER) pPts else oPts) % 2) == 0
        val nextServeSlot = when {
            isLocalPvp -> if (winner == CourtTeam.PLAYER) 1 else 2
            isDoublesCoop && current.servingTeam == CourtTeam.OPPONENT && winner == CourtTeam.PLAYER ->
                if (current.servingPlayerSlot == 1) 2 else 1
            else -> current.servingPlayerSlot
        }

        val pLabel = if (isLocalPvp) player1Name else "Player"
        val oLabel = if (isLocalPvp) opponentName else "Opponent"

        val speech = when (matchWinner) {
            CourtTeam.PLAYER -> "Match point converted! $pLabel wins $pPts to $oPts!"
            CourtTeam.OPPONENT -> "Match over! $oLabel wins $oPts to $pPts!"
            null -> when {
                (pPts == targetPoints - 1 || oPts == targetPoints - 1) && abs(pPts - oPts) >= 1 ->
                    "Match point! $pPts to $oPts!"
                else -> "$pPts to $oPts"
            }
        }

        return ScoreUpdateResult(
            score = current.copy(
                playerPoints = pPts,
                opponentPoints = oPts,
                servingTeam = winner,
                servingPlayerSlot = nextServeSlot,
                serveFromRight = serveRight,
                playerDisplayPoint = pPts.toString(),
                opponentDisplayPoint = oPts.toString(),
                matchStatusLabel = if (matchWinner != null) "FINAL $pPts - $oPts" else "First to $targetPoints"
            ),
            matchWinner = matchWinner,
            announcementText = speech
        )
    }

    private fun formatTennisPoints(p: Int, o: Int): Pair<String, String> {
        if (p >= 3 && o >= 3) {
            return when {
                p == o -> "40" to "40"
                p > o -> "AD" to "40"
                else -> "40" to "AD"
            }
        }
        return pointLabel(p) to pointLabel(o)
    }

    private fun pointLabel(p: Int): String = when (p) {
        0 -> "0"
        1 -> "15"
        2 -> "30"
        else -> "40"
    }

    private fun speakTennisVal(p: Int): String = when (p) {
        0 -> "love"
        1 -> "fifteen"
        2 -> "thirty"
        else -> "forty"
    }
}
