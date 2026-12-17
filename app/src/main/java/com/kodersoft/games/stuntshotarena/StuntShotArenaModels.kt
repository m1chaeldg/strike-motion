package com.kodersoft.games.stuntshotarena

import com.kodersoft.core.model.PoseSnapshot

enum class StuntShotPhase {
    CALIBRATING,
    COUNTDOWN,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class StuntShotMode(val label: String, val subtitle: String, val isTwoPlayer: Boolean) {
    STUNT_STAGES("30 Stunt Stages", "Trampolines, fans & trickshot courses", false),
    FREESTYLE_TRICK("Freestyle Trick", "Chain multi-bounce style combos", false),
    TWO_PLAYER_HORSE("2P HORSE", "1v1 trickshot duel (Dual-Pose or Touch)", true)
}

enum class StuntProjectileType(val label: String, val gravity: Float, val bounce: Float) {
    BASKETBALL("Basketball", 1.15f, 0.78f),
    FRISBEE("Frisbee", 0.35f, 0.55f),
    PING_PONG("Ping-Pong", 0.85f, 0.92f)
}

data class StuntShotSetupConfig(
    val mode: StuntShotMode = StuntShotMode.STUNT_STAGES,
    val projectile: StuntProjectileType = StuntProjectileType.BASKETBALL,
    val soundEnabled: Boolean = true,
    val handsFreeMenuNav: Boolean = true
)

data class StuntObstacle(
    val id: Long,
    val x: Float,
    val y: Float,
    val width: Float,
    val kind: String, // "TRAMPOLINE", "FAN", "RAMP"
    val vx: Float = 0f
)

data class StuntProjectileState(
    val playerIndex: Int = 0,
    val x: Float = 0.16f,
    val y: Float = 0.72f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val active: Boolean = false,
    val bounces: Int = 0,
    val trail: List<Pair<Float, Float>> = emptyList()
)

data class StuntShotUiState(
    val setup: StuntShotSetupConfig = StuntShotSetupConfig(),
    val phase: StuntShotPhase = StuntShotPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val calibrationProgress: Float = 0f,
    val stageNumber: Int = 1,
    val maxStages: Int = 30,
    val shotsRemaining: Int = 12,
    val p1Score: Int = 0,
    val p2Score: Int = 0,
    val p1HorseLetters: Int = 0,
    val p2HorseLetters: Int = 0,
    val bestScore: Int = 0,
    val aimAngleDeg: Float = -42f,
    val aimPower: Float = 0.78f,
    val targetX: Float = 0.82f,
    val targetY: Float = 0.44f,
    val obstacles: List<StuntObstacle> = emptyList(),
    val projectile: StuntProjectileState = StuntProjectileState(),
    val calloutText: String? = null,
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null
)
