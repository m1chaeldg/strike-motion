package com.kodersoft.games.hoopstreak

import com.kodersoft.core.model.PoseSnapshot

enum class HoopGameMode(val label: String, val subtitle: String) {
    SHOOTOUT_60S("60s Shootout", "Sink as many buckets as you can in 60 seconds"),
    KNOCKOUT_2P("Knockout (2P)", "Beat your opponent's score in a 60s shootout"),
    THREE_POINT_RACK("3-Point Rack", "15 shots across 3 racks with money-balls")
}

enum class HoopPhase { CALIBRATING, COUNTDOWN, PLAYING, PAUSED, GAME_OVER }

data class HoopBall(
    val id: Long,
    val ownerSlot: Int,
    val x: Float,
    val y: Float,
    val z: Float = 0f, // 0 = shooter -> 10 = hoop
    val vx: Float,
    val vy: Float,
    val vz: Float = 11f,
    val isMoneyBall: Boolean = false
)

data class HoopSetupConfig(
    val gameMode: HoopGameMode = HoopGameMode.SHOOTOUT_60S,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true,
    val player1Name: String = "Shooter 1",
    val player2Name: String = "Shooter 2"
)

data class HoopUiState(
    val setup: HoopSetupConfig = HoopSetupConfig(),
    val phase: HoopPhase = HoopPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val elapsedSec: Float = 0f,
    val timeRemainingSec: Float = 60f,
    val shotsTaken: Int = 0,
    val rackTotalShots: Int = 15,
    val hoopX: Float = 0.50f,
    val hoopY: Float = 0.28f,
    val p1Score: Int = 0,
    val p2Score: Int = 0,
    val streak: Int = 0,
    val isOnFire: Boolean = false,
    val isPrimed: Boolean = false,
    val bestScore: Int = 0,
    val balls: List<HoopBall> = emptyList(),
    val calloutText: String? = null,
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Bring hands to chest, then flick upward to shoot!",
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null
)
