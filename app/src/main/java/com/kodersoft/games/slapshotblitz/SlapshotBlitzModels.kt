package com.kodersoft.games.slapshotblitz

import com.kodersoft.core.model.PoseSnapshot

enum class SlapshotBlitzPhase {
    CALIBRATING,
    COUNTDOWN,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class SlapshotBlitzMode(val label: String, val subtitle: String, val isTwoPlayer: Boolean) {
    TARGET_SMASH("60s Target Smash", "Smash corner targets & one-timers", false),
    GOALIE_SHOOTOUT("Goalie Shootout", "Beat a faster goalie each wave", false),
    SPLIT_NET_RUSH("2P Split-Net Rush", "Dual-pose or P1 vs P2/AI shootout", true)
}

enum class SlapshotDifficulty(val label: String, val goalieSpeed: Float, val targetScale: Float) {
    ROOKIE("Rookie", 0.38f, 1.15f),
    PRO("Pro", 0.58f, 1.0f),
    ALL_STAR("All-Star", 0.82f, 0.82f)
}

data class SlapshotBlitzSetupConfig(
    val mode: SlapshotBlitzMode = SlapshotBlitzMode.TARGET_SMASH,
    val difficulty: SlapshotDifficulty = SlapshotDifficulty.PRO,
    val soundEnabled: Boolean = true,
    val handsFreeMenuNav: Boolean = true
)

data class RinkTarget(
    val id: Long,
    val x: Float,
    val y: Float,
    val radius: Float,
    val points: Int,
    val isBonus: Boolean = false,
    val vx: Float = 0f
)

data class ActivePuck(
    val id: Long,
    val playerIndex: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val vx: Float,
    val vy: Float,
    val vz: Float,
    val speedMph: Int,
    val isRebound: Boolean = false,
    val isOneTimerWindow: Boolean = false,
    val trail: List<Pair<Float, Float>> = emptyList()
)

data class GoalieState(
    val x: Float = 0.5f,
    val targetX: Float = 0.5f,
    val width: Float = 0.14f,
    val diveTimer: Float = 0f
)

data class RinkBlocker(
    val id: Long,
    val x: Float,
    val y: Float,
    val width: Float,
    val vx: Float
)

data class SlapshotBlitzUiState(
    val setup: SlapshotBlitzSetupConfig = SlapshotBlitzSetupConfig(),
    val phase: SlapshotBlitzPhase = SlapshotBlitzPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val calibrationProgress: Float = 0f,
    val timeRemainingSec: Float = 60f,
    val p1Score: Int = 0,
    val p2Score: Int = 0,
    val p1Goals: Int = 0,
    val p2Goals: Int = 0,
    val p1Combo: Int = 0,
    val p2Combo: Int = 0,
    val lastShotMph: Int = 0,
    val bestScore: Int = 0,
    val wave: Int = 1,
    val goalLightTimer: Float = 0f,
    val reboundBannerTimer: Float = 0f,
    val calloutText: String? = null,
    val goalie: GoalieState = GoalieState(),
    val pucks: List<ActivePuck> = emptyList(),
    val targets: List<RinkTarget> = emptyList(),
    val blockers: List<RinkBlocker> = emptyList(),
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null
)
