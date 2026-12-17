package com.kodersoft.games.rooftoprunner

import com.kodersoft.core.model.PoseSnapshot

enum class RooftopPhase {
    CALIBRATING,
    COUNTDOWN,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class RooftopMode(val label: String, val subtitle: String, val isTwoPlayer: Boolean) {
    ENDLESS_DASH("Endless Dash", "3-lane parkour over skyline rooftops", false),
    VILLAIN_CHASE("Villain Chase", "Catch the rooftop rival with grapple swings", false),
    TWO_PLAYER_COOP("2P Co-op", "Dual-pose or touch team rooftop dash", true)
}

data class RooftopSetupConfig(
    val mode: RooftopMode = RooftopMode.ENDLESS_DASH,
    val soundEnabled: Boolean = true,
    val handsFreeMenuNav: Boolean = true
)

data class RooftopObstacle(
    val id: Long,
    val lane: Int,
    val y: Float,
    val kind: String // "CHIMNEY", "CLOTHESLINE", "GRAPPLE", "TOKEN"
)

data class RooftopRunnerUiState(
    val setup: RooftopSetupConfig = RooftopSetupConfig(),
    val phase: RooftopPhase = RooftopPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val calibrationProgress: Float = 0f,
    val lane: Int = 1,
    val p2Lane: Int = 1,
    val airTimer: Float = 0f,
    val duckTimer: Float = 0f,
    val grappleTimer: Float = 0f,
    val distanceMeters: Int = 0,
    val tokens: Int = 0,
    val lives: Int = 3,
    val score: Int = 0,
    val bestScore: Int = 0,
    val speed: Float = 0.45f,
    val obstacles: List<RooftopObstacle> = emptyList(),
    val calloutText: String? = null,
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null
)
