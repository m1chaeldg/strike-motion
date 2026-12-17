package com.kodersoft.games.courtkings

import com.kodersoft.core.model.PoseSnapshot

enum class CourtKingsPhase {
    CALIBRATING,
    COUNTDOWN,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class CourtKingsMode(val label: String, val subtitle: String, val isTwoPlayer: Boolean) {
    FIRST_TO_11("First to 11", "Win by 2 or first to 11 points", false),
    TWO_MIN_QUARTER("2-Minute Quarter", "Highest score when the buzzer sounds", false),
    AI_LADDER("AI Ladder", "Beat 3 escalating streetball bosses", false),
    LOCAL_VERSUS("2P Local Versus", "Dual-pose or split-touch 1v1 duel", true)
}

data class CourtKingsSetupConfig(
    val mode: CourtKingsMode = CourtKingsMode.FIRST_TO_11,
    val soundEnabled: Boolean = true,
    val handsFreeMenuNav: Boolean = true
)

data class BallArcState(
    val active: Boolean = false,
    val shooterIndex: Int = 0,
    val x: Float = 0.5f,
    val y: Float = 0.65f,
    val startX: Float = 0.5f,
    val startY: Float = 0.65f,
    val progress: Float = 0f,
    val pointsValue: Int = 2,
    val willMake: Boolean = true
)

data class CourtKingsUiState(
    val setup: CourtKingsSetupConfig = CourtKingsSetupConfig(),
    val phase: CourtKingsPhase = CourtKingsPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val calibrationProgress: Float = 0f,
    val timeRemainingSec: Float = 120f,
    val shotClockSec: Float = 24f,
    val possessionIndex: Int = 0,
    val p1X: Float = 0.45f,
    val p2X: Float = 0.55f,
    val p1Y: Float = 0.66f,
    val p2Y: Float = 0.44f,
    val p1Score: Int = 0,
    val p2Score: Int = 0,
    val p1Heat: Float = 0f,
    val p2Heat: Float = 0f,
    val p1Contesting: Boolean = false,
    val p2Contesting: Boolean = false,
    val ankleBrokenTimer: Float = 0f,
    val ladderTier: Int = 1,
    val bestScore: Int = 0,
    val calloutText: String? = null,
    val ballArc: BallArcState = BallArcState(),
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null
)
