package com.kodersoft.games.courtswing

import com.kodersoft.core.model.PoseSnapshot

enum class CourtSwingPhase {
    CALIBRATING,
    COUNTDOWN,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class CourtSwingMode(val label: String, val subtitle: String, val isTwoPlayer: Boolean) {
    EXHIBITION("Exhibition Match", "15-30-40-Game tennis vs AI", false),
    RALLY_SURVIVAL("Rally Survival", "Keep the rally alive as speed climbs", false),
    TOURNAMENT_CUP("Tournament Cup", "3-match knockout bracket", false),
    TWO_PLAYER_SPLIT("2P Split-Screen", "Dual-pose or touch 1v1 court duel", true)
}

enum class CourtSwingShotType(val label: String, val speedMult: Float) {
    FOREHAND("FOREHAND", 1.0f),
    BACKHAND("BACKHAND", 0.96f),
    SMASH("SMASH!", 1.32f),
    SERVE("ACE SERVE!", 1.25f)
}

data class CourtSwingSetupConfig(
    val mode: CourtSwingMode = CourtSwingMode.EXHIBITION,
    val soundEnabled: Boolean = true,
    val handsFreeMenuNav: Boolean = true
)

data class TennisBallState(
    val x: Float = 0.5f,
    val y: Float = 0.72f,
    val z: Float = 0.3f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val vz: Float = 0f,
    val movingTowardTop: Boolean = true,
    val inPlay: Boolean = false,
    val bounceTargetX: Float = 0.5f,
    val bounceTargetY: Float = 0.32f,
    val trail: List<Pair<Float, Float>> = emptyList()
)

data class CourtSwingUiState(
    val setup: CourtSwingSetupConfig = CourtSwingSetupConfig(),
    val phase: CourtSwingPhase = CourtSwingPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val calibrationProgress: Float = 0f,
    val p1X: Float = 0.5f,
    val p2X: Float = 0.5f,
    val p1Points: Int = 0,
    val p2Points: Int = 0,
    val p1Games: Int = 0,
    val p2Games: Int = 0,
    val rallyCount: Int = 0,
    val bestRally: Int = 0,
    val roundNumber: Int = 1,
    val waitingForServe: Boolean = true,
    val serverIndex: Int = 0,
    val lastShotLabel: String? = null,
    val calloutText: String? = null,
    val ball: TennisBallState = TennisBallState(),
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null
) {
    fun tennisScoreLabel(points: Int): String = when (points) {
        0 -> "0"
        1 -> "15"
        2 -> "30"
        3 -> "40"
        else -> "AD"
    }
}
