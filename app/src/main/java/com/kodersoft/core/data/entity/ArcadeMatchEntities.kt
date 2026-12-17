package com.kodersoft.core.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "court_matches")
data class CourtMatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long = System.currentTimeMillis(),
    val sportName: String,
    val playModeLabel: String,
    val difficultyName: String,
    val player1Name: String,
    val opponentLabel: String,
    val playerWon: Boolean,
    val scoreSummary: String,
    val playerScoreValue: Int,
    val opponentScoreValue: Int,
    val winnersCount: Int,
    val acesCount: Int,
    val smashesCount: Int,
    val bestRally: Int
)

@Entity(tableName = "soccer_matches")
data class SoccerMatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long = System.currentTimeMillis(),
    val playModeLabel: String,
    val difficultyName: String,
    val player1Name: String,
    val opponentLabel: String,
    val playerWon: Boolean,
    val scoreSummary: String,
    val goalsScored: Int,
    val shotsTaken: Int,
    val topBinGoals: Int,
    val powerGoals: Int,
    val bestStreak: Int
)

@Entity(tableName = "balloon_matches")
data class BalloonMatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long = System.currentTimeMillis(),
    val playModeLabel: String,
    val difficultyName: String,
    val player1Name: String,
    val winnerName: String,
    val playerWon: Boolean,
    val scoreSummary: String,
    val topScore: Int,
    val balloonsPopped: Int,
    val goldenPopped: Int,
    val rainbowPopped: Int,
    val bestCombo: Int
)

@Entity(tableName = "juglr_matches")
data class JuglrMatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long = System.currentTimeMillis(),
    val playModeLabel: String,
    val difficultyName: String,
    val player1Name: String,
    val winnerName: String,
    val playerWon: Boolean,
    val scoreSummary: String,
    val topScore: Int,
    val totalBounces: Int,
    val bestCombo: Int,
    val flowBonuses: Int,
    val goldenStarsPopped: Int
)

@Entity(tableName = "paddle_smash_matches")
data class PaddleSmashMatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long = System.currentTimeMillis(),
    val playModeLabel: String,
    val controlModeLabel: String,
    val player1Name: String,
    val stageReached: Int,
    val score: Int,
    val bricksBroken: Int,
    val bestCombo: Int,
    val powerUpsCaught: Int,
    val won: Boolean
)

@Entity(tableName = "blade_orchard_matches")
data class BladeOrchardMatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long = System.currentTimeMillis(),
    val gameMode: String,
    val playerMode: String,
    val player1Name: String,
    val player2Name: String,
    val p1Score: Int,
    val p2Score: Int,
    val bestCombo: Int,
    val fruitsSliced: Int,
    val durationSec: Int,
    val winnerLabel: String
)
