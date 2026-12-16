package com.kodersoft.games.netguardian

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.model.PoseSnapshot

enum class NetGuardianGameMode(
    val label: String,
    val subtitle: String
) {
    PENALTY_SHOOTOUT("Penalty Shootout", "10 incoming shots — save as many as you can"),
    ENDLESS_SWARM("Endless Swarm", "3 goals conceded ends the match • Speed ramps up"),
    SHARED_GOAL_2P("2P Shared Goal", "2 keepers defend the net together in co-op")
}

enum class NetGuardianBackdrop(
    val label: String,
    val subtitle: String
) {
    STADIUM_NET("Stadium Night", "Floodlit goalposts & glowing turf"),
    LIVE_AR("Live Room AR", "Mirrored room camera feed inside the goal")
}

enum class NetGuardianPhase {
    CALIBRATING,
    COUNTDOWN,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class ShotSpinType {
    STRAIGHT,
    CURVEBALL,
    KNUCKLEBALL
}

data class LimbCapsule(
    val id: String,
    val ownerSlot: Int,
    val x0: Float,
    val y0: Float,
    val x1: Float,
    val y1: Float,
    val radiusSh: Float,
    val isHand: Boolean = false
)

data class IncomingShot(
    val id: Long,
    val startX: Float,
    val startY: Float,
    val targetX: Float,
    val targetY: Float,
    val z: Float = 10f, // 10 -> 0
    val speedZPerSec: Float = 5.5f,
    val spinType: ShotSpinType = ShotSpinType.STRAIGHT,
    val curveAmplitude: Float = 0f,
    val elapsedSec: Float = 0f,
    val currentX: Float = startX,
    val currentY: Float = startY,
    val resolved: Boolean = false
)

data class DecoyStriker(
    val id: Long,
    val x: Float,
    val y: Float,
    val ttlSec: Float = 1.4f
)

data class NetCalloutBurst(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val ageSec: Float = 0f,
    val maxAgeSec: Float = 0.7f
)

data class NetGuardianSetupConfig(
    val gameMode: NetGuardianGameMode = NetGuardianGameMode.PENALTY_SHOOTOUT,
    val backdrop: NetGuardianBackdrop = NetGuardianBackdrop.STADIUM_NET,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true,
    val player1Name: String = "Keeper 1",
    val player2Name: String = "Keeper 2"
)

data class NetGuardianUiState(
    val setup: NetGuardianSetupConfig = NetGuardianSetupConfig(),
    val phase: NetGuardianPhase = NetGuardianPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val elapsedSec: Float = 0f,
    val score: Int = 0,
    val saves: Int = 0,
    val catches: Int = 0,
    val goalsConceded: Int = 0,
    val shotsFaced: Int = 0,
    val totalShootoutShots: Int = 10,
    val maxConcededEndless: Int = 3,
    val streak: Int = 0,
    val bestScore: Int = 0,
    val shots: List<IncomingShot> = emptyList(),
    val decoys: List<DecoyStriker> = emptyList(),
    val capsules: List<LimbCapsule> = emptyList(),
    val bursts: List<NetCalloutBurst> = emptyList(),
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Step back so your head, arms & legs are visible",
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null,
    val aspectRatio: Float = 16f / 9f,
    val bannerText: String? = null
)
