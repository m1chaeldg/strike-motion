package com.kodersoft.games.fourinarow

import com.kodersoft.core.model.PoseSnapshot

enum class FourInARowMode(val label: String, val subtitle: String) {
    VS_AI("1P vs AI", "Step left/right to aim and flick wrist to toss discs against AI"),
    TURN_BASED_2P("2P Turn-Based", "Alternating turns — first to connect 4 wins"),
    SPEED_BOUNCE_2P("2P Speed-Bounce", "Fast-paced simultaneous disc tossing frenzy")
}

enum class FourInARowDifficulty(val label: String) { EASY("Easy"), MEDIUM("Medium"), HARD("Hard") }

enum class FourInARowPhase { CALIBRATING, COUNTDOWN, PLAYING, PAUSED, GAME_OVER }

data class FourInARowSetupConfig(
    val gameMode: FourInARowMode = FourInARowMode.VS_AI,
    val aiDifficulty: FourInARowDifficulty = FourInARowDifficulty.MEDIUM,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true
)

data class FourInARowUiState(
    val setup: FourInARowSetupConfig = FourInARowSetupConfig(),
    val phase: FourInARowPhase = FourInARowPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val grid: List<Int> = List(42) { 0 },
    val selectedCol: Int = 3,
    val currentTurn: Int = 1,
    val winner: Int = 0,
    val winningCells: Set<Int> = emptySet(),
    val p1Wins: Int = 0,
    val p2Wins: Int = 0,
    val bestScore: Int = 0,
    val calloutText: String? = null,
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Stand facing camera with shoulders & wrist visible",
    val p1Pose: PoseSnapshot? = null
)
