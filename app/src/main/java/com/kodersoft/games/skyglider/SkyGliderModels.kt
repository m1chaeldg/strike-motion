package com.kodersoft.games.skyglider

import com.kodersoft.core.model.PoseSnapshot

enum class SkyGliderMode(val label: String, val subtitle: String) {
    TIME_TRIAL("Time Trial", "Race through 18 canyon rings as fast as you can"),
    RING_RUSH("Ring Rush", "60s endless ring-chasing frenzy with combo multipliers"),
    SPLIT_RACE_2P("2P Split-Screen Race", "Head-to-head aerial ring duel on TV")
}

enum class SkyGliderPhase { CALIBRATING, COUNTDOWN, PLAYING, PAUSED, GAME_OVER }

data class SkyRing(
    val id: Long,
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float = 0.14f,
    val moveAmpX: Float = 0f,
    val movePhase: Float = 0f,
    val isGolden: Boolean = false
)

data class GliderState(
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val bankRad: Float = 0f,
    val pitchInput: Float = 0f,
    val speedKts: Float = 140f,
    val score: Int = 0,
    val ringsCleared: Int = 0,
    val combo: Int = 0,
    val boostRemainingSec: Float = 0f
)

data class SkyGliderSetupConfig(
    val gameMode: SkyGliderMode = SkyGliderMode.RING_RUSH,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true,
    val player1Name: String = "Pilot 1",
    val player2Name: String = "Pilot 2"
)

data class SkyGliderUiState(
    val setup: SkyGliderSetupConfig = SkyGliderSetupConfig(),
    val phase: SkyGliderPhase = SkyGliderPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val timeRemainingSec: Float = 60f,
    val elapsedSec: Float = 0f,
    val windX: Float = 0f,
    val p1: GliderState = GliderState(),
    val p2: GliderState = GliderState(),
    val rings: List<SkyRing> = emptyList(),
    val bestScore: Int = 0,
    val calloutText: String? = null,
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Spread arms like wings with shoulders & wrists visible",
    val p1Pose: PoseSnapshot? = null
)
