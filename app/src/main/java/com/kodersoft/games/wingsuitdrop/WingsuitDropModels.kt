package com.kodersoft.games.wingsuitdrop

import com.kodersoft.core.model.PoseSnapshot

enum class WingsuitDropPhase {
    CALIBRATING,
    COUNTDOWN,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class WingsuitDropMode(val label: String, val subtitle: String, val isTwoPlayer: Boolean) {
    VERTICAL_GRAND_PRIX("Vertical Grand Prix", "Dive 3,000m through sky hoops & wind tunnels", false),
    HOOP_SLALOM("Hoop Slalom", "60s precision hoop chain & boost", false),
    TWO_PLAYER_SPLIT("2P Split-Screen", "Dual-pose or touch skydiving race", true)
}

data class WingsuitSetupConfig(
    val mode: WingsuitDropMode = WingsuitDropMode.VERTICAL_GRAND_PRIX,
    val soundEnabled: Boolean = true,
    val handsFreeMenuNav: Boolean = true
)

data class SkyHoopEntity(
    val id: Long,
    val x: Float,
    val y: Float,
    val zDepth: Float,
    val radius: Float,
    val kind: String // "HOOP", "BOOST", "HAZARD"
)

data class WingsuitDropUiState(
    val setup: WingsuitSetupConfig = WingsuitSetupConfig(),
    val phase: WingsuitDropPhase = WingsuitDropPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val calibrationProgress: Float = 0f,
    val timeRemainingSec: Float = 60f,
    val altitudeMeters: Float = 3000f,
    val p1X: Float = 0.5f,
    val p2X: Float = 0.5f,
    val p1Y: Float = 0.72f,
    val isTucked: Boolean = false,
    val speedMph: Int = 110,
    val p1Score: Int = 0,
    val p2Score: Int = 0,
    val combo: Int = 0,
    val bestScore: Int = 0,
    val entities: List<SkyHoopEntity> = emptyList(),
    val calloutText: String? = null,
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null
)
