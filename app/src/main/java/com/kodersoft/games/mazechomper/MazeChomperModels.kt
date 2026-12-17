package com.kodersoft.games.mazechomper

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.model.PoseSnapshot

enum class MazeGameMode(val label: String, val subtitle: String) {
    CLASSIC("Classic Maze", "Clear pellets, chomp power orbs & leap over ghosts"),
    BATTLE_ROYALE("2P Battle Royale", "Chomp more pellets than your rival in the neon maze")
}

enum class MazeDirection(val dx: Int, val dy: Int) {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0)
}

enum class MazePhase { CALIBRATING, COUNTDOWN, PLAYING, PAUSED, GAME_OVER }

data class MazeChomperPlayer(
    val slot: Int,
    val x: Float,
    val y: Float,
    val dir: MazeDirection = MazeDirection.RIGHT,
    val jumpRemainingSec: Float = 0f,
    val jumpCooldownSec: Float = 0f,
    val score: Int = 0
)

data class MazeGhost(
    val id: Int,
    val x: Float,
    val y: Float,
    val dir: MazeDirection,
    val color: Color,
    val vulnerableSec: Float = 0f
)

data class MazeSetupConfig(
    val gameMode: MazeGameMode = MazeGameMode.CLASSIC,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true
)

data class MazeUiState(
    val setup: MazeSetupConfig = MazeSetupConfig(),
    val phase: MazePhase = MazePhase.CALIBRATING,
    val countdownSec: Int = 3,
    val level: Int = 1,
    val lives: Int = 3,
    val bestScore: Int = 0,
    val cols: Int = 13,
    val rows: Int = 9,
    val walls: Set<Pair<Int, Int>> = emptySet(),
    val pellets: Set<Pair<Int, Int>> = emptySet(),
    val powerPellets: Set<Pair<Int, Int>> = emptySet(),
    val players: List<MazeChomperPlayer> = listOf(MazeChomperPlayer(0, 1.5f, 1.5f)),
    val ghosts: List<MazeGhost> = emptyList(),
    val activeIndicatorDir: MazeDirection? = null,
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Point your right arm Up/Down/Left/Right to steer; jump to hop!",
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null
)
