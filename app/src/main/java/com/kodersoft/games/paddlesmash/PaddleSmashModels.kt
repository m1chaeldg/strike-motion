package com.kodersoft.games.paddlesmash

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.CelebrationCallout
import com.kodersoft.core.model.ConfettiParticle
import com.kodersoft.core.model.MatchRewardSummary
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint

enum class PaddleSmashMode(
    val label: String,
    val subtitle: String,
    val isTwoPlayer: Boolean,
    val isEndless: Boolean
) {
    STAGE_PROGRESSION(
        label = "Stage Progression",
        subtitle = "30 neon brick stages • Armored bricks & moving bumpers",
        isTwoPlayer = false,
        isEndless = false
    ),
    ENDLESS_WALL(
        label = "Endless Wall",
        subtitle = "Descending brick waves • Survive & rack up combos",
        isTwoPlayer = false,
        isEndless = true
    ),
    COOP_2P(
        label = "2P Co-op Dual Paddle",
        subtitle = "Side-by-side paddles • Shared lives, power-ups & score",
        isTwoPlayer = true,
        isEndless = false
    )
}

enum class PaddleControlMode(
    val label: String,
    val subtitle: String
) {
    FULL_BODY_HIP(
        label = "Full-Body (Hip X)",
        subtitle = "Strafe left & right — tracks hip midpoint (23, 24)"
    ),
    HAND_WRIST(
        label = "Hand Mode (Wrist X)",
        subtitle = "Wave hand left & right — tracks dominant wrist (15/16)"
    )
}

enum class PaddleDominantHand(val label: String) {
    RIGHT("Right Hand"),
    LEFT("Left Hand")
}

enum class PaddleSmashArenaTheme(
    val displayName: String,
    val bgTop: Color,
    val bgBottom: Color,
    val gridColor: Color,
    val accentColor: Color,
    val isLiveCameraAr: Boolean = false
) {
    RETRO_NEON(
        displayName = "Retro Neon Grid",
        bgTop = Color(0xFF070B19),
        bgBottom = Color(0xFF130B2E),
        gridColor = Color(0xFF22D3EE),
        accentColor = ArcadeAqua
    ),
    CYBER_SYNTH(
        displayName = "Cyber Synthwave",
        bgTop = Color(0xFF140724),
        bgBottom = Color(0xFF2B0B3F),
        gridColor = Color(0xFFF43F5E),
        accentColor = ArcadeCoral
    ),
    LIVE_ROOM(
        displayName = "Live Room AR",
        bgTop = Color(0xFF0F172A),
        bgBottom = Color(0xFF1E293B),
        gridColor = Color(0xFF34D399),
        accentColor = ArcadeMint,
        isLiveCameraAr = true
    )
}

enum class PaddleSmashPowerUpType(
    val badge: String,
    val label: String,
    val color: Color
) {
    MULTI_BALL("×3", "Multi-Ball", ArcadeAqua),
    WIDE_PADDLE("WIDE", "Wide Paddle", ArcadeMint),
    LASER("LASER", "Twin Lasers", ArcadeCoral)
}

enum class PaddleSmashMatchPhase {
    CALIBRATING,
    COUNTDOWN,
    PLAYING,
    STAGE_CLEAR,
    PAUSED,
    GAME_OVER,
    VICTORY
}

data class PaddleSmashBrick(
    val id: Long,
    val row: Int,
    val col: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val hp: Int,
    val maxHp: Int,
    val color: Color,
    val isArmored: Boolean = maxHp > 1,
    val points: Int = 50,
    val hitFlashMs: Long = 0L
)

data class PaddleSmashBumper(
    val id: Long,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val vx: Float,
    val minX: Float,
    val maxX: Float,
    val color: Color = ArcadeGold,
    val hitFlashMs: Long = 0L
)

data class PaddleSmashBall(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float = 0.015f,
    val speed: Float = 0.58f,
    val color: Color = Color.White,
    val attachedToPlayer: Int? = null,
    val launchTimerMs: Long = 0L,
    val trail: List<Pair<Float, Float>> = emptyList()
)

data class PaddleSmashPaddle(
    val playerIndex: Int,
    val name: String,
    val x: Float,
    val y: Float = 0.875f,
    val width: Float,
    val baseWidth: Float,
    val height: Float = 0.024f,
    val color: Color,
    val wideTimerMs: Long = 0L,
    val laserTimerMs: Long = 0L,
    val laserCooldownMs: Long = 0L,
    val hitGlowMs: Long = 0L,
    val isTracked: Boolean = false
)

data class PaddleSmashFallingPowerUp(
    val id: Long,
    val type: PaddleSmashPowerUpType,
    val x: Float,
    val y: Float,
    val vy: Float = 0.24f,
    val radius: Float = 0.024f
)

data class PaddleSmashLaserBolt(
    val id: Long,
    val x: Float,
    val y: Float,
    val vy: Float = -1.15f,
    val color: Color = ArcadeCoral
)

data class PaddleSmashParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val radius: Float,
    val alpha: Float = 1f,
    val lifeMs: Long,
    val maxLifeMs: Long
)

data class PaddleSmashScorePopup(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val lifeMs: Long
)

data class PaddleSmashSetupConfig(
    val mode: PaddleSmashMode = PaddleSmashMode.STAGE_PROGRESSION,
    val controlMode: PaddleControlMode = PaddleControlMode.FULL_BODY_HIP,
    val dominantHand: PaddleDominantHand = PaddleDominantHand.RIGHT,
    val theme: PaddleSmashArenaTheme = PaddleSmashArenaTheme.RETRO_NEON,
    val startStage: Int = 1,
    val highestUnlockedStage: Int = 1,
    val playerNames: List<String> = listOf("Player 1", "Player 2"),
    val playerLoadouts: List<BowlerLoadout> = listOf(
        BowlerLoadout(),
        BowlerLoadout()
    )
)

data class PaddleSmashUiState(
    val config: PaddleSmashSetupConfig = PaddleSmashSetupConfig(),
    val matchPhase: PaddleSmashMatchPhase = PaddleSmashMatchPhase.CALIBRATING,
    val stageNumber: Int = 1,
    val stageName: String = "1. Neon Gate",
    val waveNumber: Int = 1,
    val score: Int = 0,
    val lives: Int = 3,
    val maxLives: Int = 3,
    val combo: Int = 0,
    val bestCombo: Int = 0,
    val bricksBroken: Int = 0,
    val powerUpsCaught: Int = 0,
    val countdownSeconds: Int = 3,
    val paddles: List<PaddleSmashPaddle> = emptyList(),
    val balls: List<PaddleSmashBall> = emptyList(),
    val bricks: List<PaddleSmashBrick> = emptyList(),
    val bumpers: List<PaddleSmashBumper> = emptyList(),
    val fallingPowerUps: List<PaddleSmashFallingPowerUp> = emptyList(),
    val laserBolts: List<PaddleSmashLaserBolt> = emptyList(),
    val particles: List<PaddleSmashParticle> = emptyList(),
    val popups: List<PaddleSmashScorePopup> = emptyList(),
    val latestPose: PoseSnapshot? = null,
    val latestSecondPose: PoseSnapshot? = null,
    val activeCallout: CelebrationCallout? = null,
    val confetti: List<ConfettiParticle> = emptyList(),
    val isTouchFallback: Boolean = false,
    val soundEnabled: Boolean = true,
    val trackingStatus: String = "Step into camera view",
    val rewardSummary: MatchRewardSummary? = null,
    val stageClearCountdownMs: Long = 0L,
    val overheadHoldProgress: Float = 0f,
    val exitHomeHoldProgress: Float = 0f
)
