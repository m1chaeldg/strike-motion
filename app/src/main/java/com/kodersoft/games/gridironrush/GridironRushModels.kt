package com.kodersoft.games.gridironrush

import com.kodersoft.core.model.PoseSnapshot

enum class GridironPhase {
    CALIBRATING,
    COUNTDOWN,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class GridironPlayStage {
    QB_PASS,
    BALL_IN_AIR,
    RUNNER_RUSH
}

enum class GridironMode(val label: String, val subtitle: String, val isTwoPlayer: Boolean) {
    QUICK_DRIVE("Quick Drive", "4 downs to march 75 yards for a TD", false),
    FOUR_QUARTER("4-Quarter Game", "Full timed arcade flag football", false),
    TWO_PLAYER_COOP("2P Co-op", "Dual-pose QB + Runner teamwork", true)
}

data class GridironSetupConfig(
    val mode: GridironMode = GridironMode.QUICK_DRIVE,
    val soundEnabled: Boolean = true,
    val handsFreeMenuNav: Boolean = true
)

data class GridironReceiver(
    val id: Int,
    val x: Float,
    val y: Float,
    val label: String
)

data class GridironDefender(
    val id: Long,
    val x: Float,
    val y: Float,
    val speed: Float
)

data class GridironRushUiState(
    val setup: GridironSetupConfig = GridironSetupConfig(),
    val phase: GridironPhase = GridironPhase.CALIBRATING,
    val playStage: GridironPlayStage = GridironPlayStage.QB_PASS,
    val countdownSec: Int = 3,
    val calibrationProgress: Float = 0f,
    val quarter: Int = 1,
    val timeRemainingSec: Float = 90f,
    val down: Int = 1,
    val yardsToGo: Int = 10,
    val ballOnYard: Int = 25,
    val score: Int = 0,
    val touchdowns: Int = 0,
    val bestScore: Int = 0,
    val runnerX: Float = 0.5f,
    val runnerY: Float = 0.72f,
    val sprintBoost: Float = 0.4f,
    val hurdleTimer: Float = 0f,
    val passTargetX: Float = 0.5f,
    val passTargetY: Float = 0.35f,
    val passBallX: Float = 0.5f,
    val passBallY: Float = 0.80f,
    val passProgress: Float = 0f,
    val receivers: List<GridironReceiver> = emptyList(),
    val defenders: List<GridironDefender> = emptyList(),
    val calloutText: String? = null,
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null
)
