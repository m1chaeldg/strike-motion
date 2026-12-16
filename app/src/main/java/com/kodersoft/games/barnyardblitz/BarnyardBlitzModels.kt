package com.kodersoft.games.barnyardblitz

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.model.PoseSnapshot

enum class BarnyardGameMode(
    val label: String,
    val subtitle: String,
    val winsToCrown: Int
) {
    QUICK_MATCH("Quick Match (Best of 5)", "First to 3 micro-game wins takes the crown", 3),
    TOURNAMENT("Tournament (Best of 9)", "First to 5 micro-game wins takes the crown", 5),
    PRACTICE("Practice Single Mini-Game", "15-second solo/2P warm-up round", 1)
}

enum class BarnyardMicroGame(
    val title: String,
    val instruction: String,
    val accent: Color
) {
    SQUAT_PUMP("Balloon Squat Pump", "Squat down & up fast to inflate your balloon!", Color(0xFFFF7043)),
    MUD_WIPE("Muddy Lens Wipe", "Wave both hands to scrub mud off the screen!", Color(0xFF8D6E63)),
    FLAMINGO_BALANCE("Rooster Balance", "Lift one foot & hold steady to balance!", Color(0xFF26A69A)),
    CHICKEN_FLAP("Barnyard Flap", "Flap both arms up & down as fast as you can!", Color(0xFFFFCA28))
}

enum class BarnyardBackdrop(val label: String) {
    BARN_PARTY("Barn Party"),
    LIVE_AR("Live Room AR")
}

enum class BarnyardPhase {
    CALIBRATING,
    INSTRUCTION_CARD,
    PLAYING,
    ROUND_RESULT,
    PAUSED,
    GAME_OVER
}

data class ConfettiParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val size: Float
)

data class BarnyardSetupConfig(
    val gameMode: BarnyardGameMode = BarnyardGameMode.QUICK_MATCH,
    val practiceGame: BarnyardMicroGame = BarnyardMicroGame.SQUAT_PUMP,
    val backdrop: BarnyardBackdrop = BarnyardBackdrop.BARN_PARTY,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true,
    val player1Name: String = "Player 1",
    val player2Name: String = "Player 2"
)

data class BarnyardUiState(
    val setup: BarnyardSetupConfig = BarnyardSetupConfig(),
    val phase: BarnyardPhase = BarnyardPhase.CALIBRATING,
    val currentMicroGame: BarnyardMicroGame = BarnyardMicroGame.SQUAT_PUMP,
    val roundNumber: Int = 1,
    val isTieBreaker: Boolean = false,
    val speedMultiplier: Float = 1f,
    val instructionSec: Int = 3,
    val roundTimeRemainingSec: Float = 15f,
    val p1RoundScore: Float = 0f,
    val p2RoundScore: Float = 0f,
    val p1Wins: Int = 0,
    val p2Wins: Int = 0,
    val bestScore: Int = 0,
    val roundWinnerText: String? = null,
    val confetti: List<ConfettiParticle> = emptyList(),
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Stand side-by-side in left & right zones",
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null
)
