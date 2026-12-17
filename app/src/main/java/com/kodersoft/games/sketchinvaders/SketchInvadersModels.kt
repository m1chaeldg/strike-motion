package com.kodersoft.games.sketchinvaders

import com.kodersoft.core.model.PoseSnapshot

enum class SketchGameMode(val label: String, val subtitle: String) {
    WAVE_SURVIVAL("Wave Survival", "Blast doodle waves & dive-bombers"),
    BOSS_RUSH("Boss Rush", "Face multi-phase notebook-doodle bosses"),
    COOP_2P("2P Co-op Squadron", "Two ships defend the notebook together")
}

enum class SketchBackdrop(val label: String) {
    NOTEBOOK("Notebook Paper"),
    LIVE_AR("Live Room AR")
}

enum class SketchPhase { CALIBRATING, COUNTDOWN, PLAYING, PAUSED, GAME_OVER }

data class SketchShip(
    val slot: Int,
    val x: Float,
    val y: Float = 0.86f,
    val isFiring: Boolean = false,
    val isMegaBeam: Boolean = false
)

data class SketchBullet(
    val id: Long,
    val ownerSlot: Int,
    val x: Float,
    val y: Float,
    val vy: Float,
    val isMega: Boolean = false,
    val isEnemy: Boolean = false
)

data class SketchEnemy(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float = 0f,
    val hp: Int = 1,
    val maxHp: Int = 1,
    val isBoss: Boolean = false,
    val isDiving: Boolean = false
)

data class SketchSetupConfig(
    val gameMode: SketchGameMode = SketchGameMode.WAVE_SURVIVAL,
    val backdrop: SketchBackdrop = SketchBackdrop.NOTEBOOK,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true
)

data class SketchUiState(
    val setup: SketchSetupConfig = SketchSetupConfig(),
    val phase: SketchPhase = SketchPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val wave: Int = 1,
    val lives: Int = 5,
    val score: Int = 0,
    val bestScore: Int = 0,
    val ships: List<SketchShip> = listOf(SketchShip(0, 0.5f)),
    val bullets: List<SketchBullet> = emptyList(),
    val enemies: List<SketchEnemy> = emptyList(),
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Stand in view; raise 1 hand to shoot, 2 hands for Mega Beam!",
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null,
    val aspectRatio: Float = 16f / 9f
)
