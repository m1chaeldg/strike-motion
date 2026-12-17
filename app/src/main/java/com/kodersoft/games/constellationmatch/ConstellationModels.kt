package com.kodersoft.games.constellationmatch

import com.kodersoft.core.model.PoseSnapshot

enum class ConstellationMode(val label: String, val subtitle: String) {
    STAR_BLITZ("60s Star Blitz", "Connect as many constellations as you can in 60 seconds"),
    SPLIT_RACE_2P("2P Split-Screen Race", "Head-to-head star-linking race on TV")
}

enum class ConstellationPhase { CALIBRATING, COUNTDOWN, PLAYING, PAUSED, GAME_OVER }

data class StarNode(
    val index: Int,
    val x: Float,
    val y: Float,
    val connected: Boolean = false
)

data class ConstellationPattern(
    val name: String,
    val nodes: List<StarNode>
)

data class ConstellationSetupConfig(
    val gameMode: ConstellationMode = ConstellationMode.STAR_BLITZ,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true
)

data class ConstellationUiState(
    val setup: ConstellationSetupConfig = ConstellationSetupConfig(),
    val phase: ConstellationPhase = ConstellationPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val score: Int = 0,
    val p2Score: Int = 0,
    val patternsCleared: Int = 0,
    val timeRemainingSec: Float = 60f,
    val pattern: ConstellationPattern = ConstellationPattern("Orion", emptyList()),
    val leftHandX: Float = 0.35f,
    val leftHandY: Float = 0.5f,
    val rightHandX: Float = 0.65f,
    val rightHandY: Float = 0.5f,
    val bestScore: Int = 0,
    val calloutText: String? = null,
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Keep both wrists visible to touch star nodes",
    val p1Pose: PoseSnapshot? = null
)
