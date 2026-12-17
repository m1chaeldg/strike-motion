package com.kodersoft.games.reflexlab

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.model.PoseSnapshot

enum class ReflexDrill(val label: String, val subtitle: String, val accent: Color) {
    BOX_TOUCH("Box Touch", "Touch glowing neon tiles as fast as possible", Color(0xFF00E5FF)),
    LASER_DODGE("Laser Dodge", "Duck or jump to dodge sweeping red lasers", Color(0xFFFF5252)),
    CONE_SPRINT("Cone Sprint", "Shuffle laterally between left & right zones", Color(0xFF69F0AE))
}

enum class ReflexGameMode(val label: String, val subtitle: String) {
    DRILL_60S("60s High Score", "60-second sprint in your chosen reflex drill"),
    DAILY_MIX("Daily Mix Playlist", "Cycles all 3 drills every 20s for a 60s gauntlet")
}

enum class ReflexBackdrop(val label: String) {
    NEON_LAB("Neon Lab"),
    LIVE_AR("Live Room AR")
}

enum class ReflexPhase { CALIBRATING, COUNTDOWN, PLAYING, PAUSED, GAME_OVER }

data class ReflexBoxTarget(
    val id: Long,
    val x: Float,
    val y: Float,
    val radiusSh: Float = 0.065f,
    val ttlSec: Float = 2.5f
)

data class ReflexLaser(
    val id: Long,
    val y: Float,
    val vy: Float, // +down or -up
    val thicknessSh: Float = 0.03f,
    val scored: Boolean = false
)

data class ReflexSetupConfig(
    val gameMode: ReflexGameMode = ReflexGameMode.DRILL_60S,
    val selectedDrill: ReflexDrill = ReflexDrill.BOX_TOUCH,
    val backdrop: ReflexBackdrop = ReflexBackdrop.NEON_LAB,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true
)

data class ReflexUiState(
    val setup: ReflexSetupConfig = ReflexSetupConfig(),
    val phase: ReflexPhase = ReflexPhase.CALIBRATING,
    val activeDrill: ReflexDrill = ReflexDrill.BOX_TOUCH,
    val countdownSec: Int = 3,
    val elapsedSec: Float = 0f,
    val timeRemainingSec: Float = 60f,
    val score: Int = 0,
    val combo: Int = 0,
    val bestScore: Int = 0,
    val boxes: List<ReflexBoxTarget> = emptyList(),
    val lasers: List<ReflexLaser> = emptyList(),
    val coneTargetLeft: Boolean = true,
    val wristCursors: List<Pair<Float, Float>> = emptyList(),
    val hipMid: Pair<Float, Float>? = null,
    val headPos: Pair<Float, Float>? = null,
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Stand in view with wrists & torso visible",
    val p1Pose: PoseSnapshot? = null,
    val aspectRatio: Float = 16f / 9f
)
