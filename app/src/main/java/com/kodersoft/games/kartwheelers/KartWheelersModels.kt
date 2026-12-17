package com.kodersoft.games.kartwheelers

import com.kodersoft.core.model.PoseSnapshot

enum class KartWheelersPhase {
    CALIBRATING,
    COUNTDOWN,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class KartWheelersMode(val label: String, val subtitle: String, val isTwoPlayer: Boolean) {
    GRAND_PRIX("Grand Prix", "3-lap championship vs 7 AI racers", false),
    TIME_TRIAL("Time Trial", "60s solo speedrun with drift boosts", false),
    TWO_PLAYER_SPLIT("2P Split-Screen", "Dual-pose or touch kart duel", true)
}

enum class KartItem(val label: String) {
    NONE("Empty"),
    TURBO("Turbo Boost"),
    SHIELD("Star Shield"),
    ZAP("Shockwave")
}

data class KartSetupConfig(
    val mode: KartWheelersMode = KartWheelersMode.GRAND_PRIX,
    val soundEnabled: Boolean = true,
    val handsFreeMenuNav: Boolean = true
)

data class TrackObject(
    val id: Long,
    val x: Float,
    val y: Float,
    val kind: String // "BOOST_PAD", "ITEM_BOX", "OIL_SLICK", "RIVAL"
)

data class KartWheelersUiState(
    val setup: KartSetupConfig = KartSetupConfig(),
    val phase: KartWheelersPhase = KartWheelersPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val calibrationProgress: Float = 0f,
    val timeRemainingSec: Float = 60f,
    val lap: Int = 1,
    val maxLaps: Int = 3,
    val lapProgress: Float = 0f,
    val position: Int = 4,
    val p1X: Float = 0.5f,
    val p2X: Float = 0.5f,
    val speedKmh: Int = 110,
    val boostTimer: Float = 0f,
    val heldItem: KartItem = KartItem.NONE,
    val p1Score: Int = 0,
    val p2Score: Int = 0,
    val bestScore: Int = 0,
    val objects: List<TrackObject> = emptyList(),
    val calloutText: String? = null,
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null
)
