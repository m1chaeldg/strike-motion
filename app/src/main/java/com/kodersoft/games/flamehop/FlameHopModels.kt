package com.kodersoft.games.flamehop

import com.kodersoft.core.model.PoseSnapshot

enum class FlameHopMode(val label: String, val subtitle: String) {
    LAST_JUMPER("Last Jumper Standing", "1–4P survival — don't get clipped by sweeping flame bars"),
    ENDLESS_COOP("Endless Co-op Jump Counter", "Rack up a team jump-streak as sweeper speed escalates")
}

enum class FlameHopPhase { CALIBRATING, COUNTDOWN, PLAYING, PAUSED, GAME_OVER }

data class FlameSweeper(
    val id: Long,
    val x: Float,
    val vx: Float,
    val isDoubleBar: Boolean = false
)

data class JumperSlot(
    val index: Int,
    val name: String,
    val x: Float,
    val alive: Boolean = true,
    val isJumping: Boolean = false,
    val jumpHeightSh: Float = 0f,
    val jumpsCleared: Int = 0
)

data class FlameHopSetupConfig(
    val gameMode: FlameHopMode = FlameHopMode.LAST_JUMPER,
    val playerCount: Int = 2,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true
)

data class FlameHopUiState(
    val setup: FlameHopSetupConfig = FlameHopSetupConfig(),
    val phase: FlameHopPhase = FlameHopPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val score: Int = 0,
    val jumpStreak: Int = 0,
    val bestScore: Int = 0,
    val players: List<JumperSlot> = emptyList(),
    val sweepers: List<FlameSweeper> = emptyList(),
    val calloutText: String? = null,
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Stand tall in frame to calibrate jump baseline",
    val p1Pose: PoseSnapshot? = null
)
