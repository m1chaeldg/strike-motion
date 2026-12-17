package com.kodersoft.games.clankbrawlers

import com.kodersoft.core.model.PoseSnapshot

enum class ClankGameMode(val label: String, val subtitle: String, val winsToCrown: Int) {
    ARENA_BRAWL_1V1("1v1 Arena Brawl", "Smash your opponent's head button to score a KO!", 2),
    BOT_SOCCER("Bot Soccer", "Knock the cyber-ball into your rival's goal!", 3),
    BEST_OF_5("Best-of-5 Championship", "First robot to 3 KO wins across hazard stages", 3)
}

enum class ClankHazard(val label: String) {
    NONE("Standard Arena"),
    CONVEYOR("Conveyor Floor"),
    LOW_GRAVITY("Low-Gravity Arena")
}

enum class ClankPhase { CALIBRATING, COUNTDOWN, PLAYING, KO_SLOWMO, PAUSED, GAME_OVER }

data class ClankRobot(
    val slot: Int,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val leftArmAngleRad: Float = 0f,
    val rightArmAngleRad: Float = 0f,
    val targetLeftAngleRad: Float = 0f,
    val targetRightAngleRad: Float = 0f,
    val leanVx: Float = 0f,
    val hp: Int = 100
)

data class ClankSpark(
    val id: Long,
    val x: Float,
    val y: Float,
    val ageSec: Float = 0f
)

data class ClankSetupConfig(
    val gameMode: ClankGameMode = ClankGameMode.ARENA_BRAWL_1V1,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true,
    val player1Name: String = "Bot Blue",
    val player2Name: String = "Bot Red"
)

data class ClankUiState(
    val setup: ClankSetupConfig = ClankSetupConfig(),
    val phase: ClankPhase = ClankPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val round: Int = 1,
    val hazard: ClankHazard = ClankHazard.NONE,
    val p1Wins: Int = 0,
    val p2Wins: Int = 0,
    val bestScore: Int = 0,
    val bot1: ClankRobot = ClankRobot(0, 0.28f, 0.65f),
    val bot2: ClankRobot = ClankRobot(1, 0.72f, 0.65f),
    val ballX: Float = 0.5f,
    val ballY: Float = 0.55f,
    val ballVx: Float = 0f,
    val ballVy: Float = 0f,
    val sparks: List<ClankSpark> = emptyList(),
    val koBanner: String? = null,
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Step into view with shoulders & wrists visible",
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null,
    val aspectRatio: Float = 16f / 9f
)
