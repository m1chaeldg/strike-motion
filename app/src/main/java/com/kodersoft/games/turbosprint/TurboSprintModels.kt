package com.kodersoft.games.turbosprint

import com.kodersoft.core.model.PoseSnapshot

enum class TurboSprintPhase {
    CALIBRATING,
    COUNTDOWN,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class TurboSprintMode(val label: String, val subtitle: String, val isTwoPlayer: Boolean) {
    RIVAL_RACE("Rival Race", "1,500m high-speed dash vs rival racer", false),
    ENDLESS_SPRINT("Endless Sprint", "Stack rings & dodge laser barriers", false),
    TWO_PLAYER_SPLIT("2P Split-Screen", "Dual-pose or touch turbo sprint", true)
}

data class TurboSetupConfig(
    val mode: TurboSprintMode = TurboSprintMode.RIVAL_RACE,
    val soundEnabled: Boolean = true,
    val handsFreeMenuNav: Boolean = true
)

data class TurboTrackItem(
    val id: Long,
    val lane: Int,
    val y: Float,
    val kind: String // "RING", "SPEED_PAD", "LASER", "RIVAL"
)

data class TurboSprintUiState(
    val setup: TurboSetupConfig = TurboSetupConfig(),
    val phase: TurboSprintPhase = TurboSprintPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val calibrationProgress: Float = 0f,
    val lane: Int = 1,
    val p2Lane: Int = 1,
    val airTimer: Float = 0f,
    val turboTimer: Float = 0f,
    val boostMeter: Float = 0f,
    val rings: Int = 0,
    val distanceMeters: Int = 0,
    val targetDistanceMeters: Int = 1500,
    val placement: Int = 2,
    val p1Score: Int = 0,
    val p2Score: Int = 0,
    val bestScore: Int = 0,
    val items: List<TurboTrackItem> = emptyList(),
    val calloutText: String? = null,
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null
)
