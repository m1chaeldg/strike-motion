package com.kodersoft.games.sluggerderby

import com.kodersoft.core.model.PoseSnapshot

enum class SluggerGameMode(val label: String, val subtitle: String) {
    HOME_RUN_DERBY("10-Out Home Run Derby", "Crush homers before you record 10 outs"),
    ARCADE_TARGET_BASH("Arcade Target Bash", "60s target-hitting slugfest in the stadium"),
    TURN_BASED_2P("2P Turn-Based Derby", "Head-to-head 10-out home run showdown")
}

enum class PitchType(val label: String, val speedZ: Float, val curveAmp: Float) {
    FASTBALL("Fastball", 8.5f, 0f),
    CURVEBALL("Curveball", 6.5f, 0.14f),
    CHANGEUP("Changeup", 5.2f, 0.04f)
}

enum class SluggerPhase { CALIBRATING, COUNTDOWN, PLAYING, PAUSED, GAME_OVER }

data class IncomingPitch(
    val id: Long,
    val type: PitchType,
    val z: Float = 10f,
    val x: Float = 0.50f,
    val y: Float = 0.55f,
    val elapsedSec: Float = 0f
)

data class HitBallTrail(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val isHomeRun: Boolean,
    val ageSec: Float = 0f
)

data class SluggerSetupConfig(
    val gameMode: SluggerGameMode = SluggerGameMode.HOME_RUN_DERBY,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true,
    val player1Name: String = "Slugger 1",
    val player2Name: String = "Slugger 2"
)

data class SluggerUiState(
    val setup: SluggerSetupConfig = SluggerSetupConfig(),
    val phase: SluggerPhase = SluggerPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val score: Int = 0,
    val homeRuns: Int = 0,
    val outs: Int = 0,
    val maxOuts: Int = 10,
    val lastDistanceFt: Int = 0,
    val longestHrFt: Int = 0,
    val bestScore: Int = 0,
    val windX: Float = 0f,
    val pitch: IncomingPitch? = null,
    val hitTrails: List<HitBallTrail> = emptyList(),
    val calloutText: String? = null,
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Hold both hands together at batting stance, then sweep across!",
    val p1Pose: PoseSnapshot? = null
)
