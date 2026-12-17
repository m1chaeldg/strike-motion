package com.kodersoft.games.neongrind

import com.kodersoft.core.model.PoseSnapshot

enum class NeonGrindPhase {
    CALIBRATING,
    COUNTDOWN,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class NeonGrindMode(val label: String, val subtitle: String, val isTwoPlayer: Boolean) {
    TURF_PAINT_RACE("Turf Paint Race", "Paint the urban course & grind rails", false),
    TRICK_ATTACK("Trick Attack", "Chain mid-air grabs & rail grinds", false),
    PAINT_CLASH_2P("2P Paint Clash", "Dual-pose or touch ink battle", true)
}

data class NeonGrindSetupConfig(
    val mode: NeonGrindMode = NeonGrindMode.TURF_PAINT_RACE,
    val soundEnabled: Boolean = true,
    val handsFreeMenuNav: Boolean = true
)

data class GrindRailItem(
    val id: Long,
    val x: Float,
    val y: Float,
    val length: Float,
    val isHazard: Boolean = false
)

data class NeonGrindUiState(
    val setup: NeonGrindSetupConfig = NeonGrindSetupConfig(),
    val phase: NeonGrindPhase = NeonGrindPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val calibrationProgress: Float = 0f,
    val timeRemainingSec: Float = 60f,
    val p1X: Float = 0.5f,
    val p2X: Float = 0.5f,
    val p1AirTimer: Float = 0f,
    val p1Grinding: Boolean = false,
    val p1Score: Int = 0,
    val p2Score: Int = 0,
    val combo: Int = 0,
    val paintCoveragePct: Int = 0,
    val bestScore: Int = 0,
    val scrollSpeed: Float = 0.42f,
    val rails: List<GrindRailItem> = emptyList(),
    val inkTrail: List<Pair<Float, Float>> = emptyList(),
    val calloutText: String? = null,
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null
)
