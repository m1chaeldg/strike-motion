package com.kodersoft.games.chompfrenzy

import com.kodersoft.core.model.PoseSnapshot

enum class ChompFrenzyMode(val label: String, val subtitle: String) {
    CLASSIC_PIT("Classic Marble Pit", "45s frantic marble-gobbling frenzy against AI hippos"),
    GOLDEN_RUSH("Golden Rush", "High-value golden marbles & spicy peppers — watch your chomps!"),
    PARTY_4P("2–4P Party", "4-corner hippo pit showdown on TV")
}

enum class ChompFrenzyPhase { CALIBRATING, COUNTDOWN, PLAYING, PAUSED, GAME_OVER }

enum class PitItemType { MARBLE, GOLDEN, PEPPER }

data class PitItem(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val type: PitItemType
)

data class HippoSlot(
    val index: Int,
    val name: String,
    val cornerX: Float,
    val cornerY: Float,
    val neckExtension: Float = 0f,
    val stunSec: Float = 0f,
    val score: Int = 0
)

data class ChompFrenzySetupConfig(
    val gameMode: ChompFrenzyMode = ChompFrenzyMode.CLASSIC_PIT,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true
)

data class ChompFrenzyUiState(
    val setup: ChompFrenzySetupConfig = ChompFrenzySetupConfig(),
    val phase: ChompFrenzyPhase = ChompFrenzyPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val timeRemainingSec: Float = 45f,
    val hippos: List<HippoSlot> = emptyList(),
    val items: List<PitItem> = emptyList(),
    val bestScore: Int = 0,
    val calloutText: String? = null,
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Keep both wrists visible for chomp-clap motion",
    val p1Pose: PoseSnapshot? = null
)
