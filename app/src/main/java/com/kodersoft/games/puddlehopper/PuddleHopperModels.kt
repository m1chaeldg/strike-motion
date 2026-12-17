package com.kodersoft.games.puddlehopper

import com.kodersoft.core.model.PoseSnapshot

enum class PuddleHopperMode(val label: String, val subtitle: String) {
    PUDDLE_SPLASH("Puddle Splash", "Jump to make big muddy puddle splashes & combos"),
    BUBBLE_POP("Bubble Pop", "Wave both hands to pop floating rainbow bubbles"),
    RAINBOW_WAVE("Rainbow Wave", "Jump and wave to paint the sky rainbow")
}

enum class PuddleHopperPhase { CALIBRATING, COUNTDOWN, PLAYING, PAUSED, GAME_OVER }

data class FloatingBubble(
    val id: Long,
    val x: Float,
    val y: Float,
    val vy: Float,
    val radius: Float = 0.06f
)

data class SplashParticle(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val ageSec: Float = 0f
)

data class PuddleHopperSetupConfig(
    val gameMode: PuddleHopperMode = PuddleHopperMode.PUDDLE_SPLASH,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true
)

data class PuddleHopperUiState(
    val setup: PuddleHopperSetupConfig = PuddleHopperSetupConfig(),
    val phase: PuddleHopperPhase = PuddleHopperPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val score: Int = 0,
    val splashCount: Int = 0,
    val combo: Int = 0,
    val rainbowProgress: Float = 0f,
    val timeRemainingSec: Float = 60f,
    val bubbles: List<FloatingBubble> = emptyList(),
    val splashes: List<SplashParticle> = emptyList(),
    val bestScore: Int = 0,
    val calloutText: String? = null,
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Stand in view with shoulders & hands visible",
    val p1Pose: PoseSnapshot? = null
)
