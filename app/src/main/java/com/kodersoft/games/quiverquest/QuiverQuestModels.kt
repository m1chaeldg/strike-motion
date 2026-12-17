package com.kodersoft.games.quiverquest

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.model.PoseSnapshot

enum class QuiverGameMode(val label: String, val subtitle: String) {
    TARGET_RANGE("Target Range", "60s bullseye archery with crosswinds & shields"),
    BALLOON_BLITZ("Balloon Pop Blitz", "60s rapid-fire floating balloon gallery"),
    BULLSEYE_DUEL_2P("Moving Bullseye Duel (2P)", "60s head-to-head archery duel")
}

enum class QuiverBackdrop(val label: String) {
    FOREST_RANGE("Woodland Range"),
    LIVE_AR("Live Room AR")
}

enum class QuiverPhase { CALIBRATING, COUNTDOWN, PLAYING, PAUSED, GAME_OVER }

data class ArcheryTarget(
    val id: Long,
    val ownerSlot: Int,
    val x: Float,
    val y: Float,
    val vx: Float,
    val radiusSh: Float,
    val isBalloon: Boolean = false,
    val hasShield: Boolean = false,
    val color: Color = Color(0xFFE53935)
)

data class FlyingArrow(
    val id: Long,
    val ownerSlot: Int,
    val x: Float,
    val y: Float,
    val z: Float = 10f,
    val speedZ: Float = 14f,
    val windDriftX: Float = 0f,
    val gravityDropY: Float = 0.08f
)

data class QuiverReticle(
    val ownerSlot: Int,
    val x: Float,
    val y: Float,
    val tension: Float // 0..1
)

data class QuiverSetupConfig(
    val gameMode: QuiverGameMode = QuiverGameMode.TARGET_RANGE,
    val backdrop: QuiverBackdrop = QuiverBackdrop.FOREST_RANGE,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true,
    val player1Name: String = "Archer 1",
    val player2Name: String = "Archer 2"
)

data class QuiverUiState(
    val setup: QuiverSetupConfig = QuiverSetupConfig(),
    val phase: QuiverPhase = QuiverPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val elapsedSec: Float = 0f,
    val timeRemainingSec: Float = 60f,
    val windX: Float = 0f, // -1..+1
    val p1Score: Int = 0,
    val p2Score: Int = 0,
    val p1Hits: Int = 0,
    val bestScore: Int = 0,
    val targets: List<ArcheryTarget> = emptyList(),
    val arrows: List<FlyingArrow> = emptyList(),
    val reticles: List<QuiverReticle> = emptyList(),
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Hold both hands up as if holding a bow",
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null,
    val aspectRatio: Float = 16f / 9f
)
