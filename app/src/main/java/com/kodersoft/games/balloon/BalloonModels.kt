package com.kodersoft.games.balloon

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeAquaDark
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeGoldDark
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.CelebrationCallout
import com.kodersoft.core.model.ConfettiParticle
import com.kodersoft.core.model.MatchRewardSummary
import com.kodersoft.core.model.PoseSnapshot

enum class BalloonPlayMode(
    val label: String,
    val subtitle: String,
    val durationSec: Int,
    val isMultiplayer: Boolean,
    val isTwoPlayerSplit: Boolean,
    val isKidsZen: Boolean
) {
    PARTY_BLITZ(
        label = "Party Pop Blitz",
        subtitle = "60s high-score waves • Combos & Rainbow Fever!",
        durationSec = 60,
        isMultiplayer = false,
        isTwoPlayerSplit = false,
        isKidsZen = false
    ),
    FAMILY_RELAY(
        label = "Family Relay (1–4P)",
        subtitle = "Each player gets a 30s round • Top score wins!",
        durationSec = 30,
        isMultiplayer = true,
        isTwoPlayerSplit = false,
        isKidsZen = false
    ),
    TWO_PLAYER_VERSUS(
        label = "2P Side-by-Side",
        subtitle = "Pop at the same time • Left vs Right showdown!",
        durationSec = 45,
        isMultiplayer = true,
        isTwoPlayerSplit = true,
        isKidsZen = false
    ),
    COOP_FEVER(
        label = "Family Co-Op Fever",
        subtitle = "Team up to unleash the Rainbow Balloon Shower!",
        durationSec = 60,
        isMultiplayer = false,
        isTwoPlayerSplit = false,
        isKidsZen = false
    ),
    KIDS_ZEN(
        label = "Little Kids Zen",
        subtitle = "No timer, no oops balloons • Endless musical pops!",
        durationSec = 0,
        isMultiplayer = false,
        isTwoPlayerSplit = false,
        isKidsZen = true
    )
}

enum class BalloonDifficulty(
    val label: String,
    val subtitle: String,
    val speedScale: Float,
    val spawnIntervalMs: Long,
    val allowOopsBalloons: Boolean,
    val balloonRadiusScale: Float
) {
    GENTLE(
        label = "Kids Gentle",
        subtitle = "Big slow balloons • No oops spikes",
        speedScale = 0.72f,
        spawnIntervalMs = 880L,
        allowOopsBalloons = false,
        balloonRadiusScale = 1.18f
    ),
    FUN(
        label = "Family Fun",
        subtitle = "Bouncy pace • Occasional oops balloons",
        speedScale = 1.0f,
        spawnIntervalMs = 670L,
        allowOopsBalloons = true,
        balloonRadiusScale = 1.0f
    ),
    TURBO(
        label = "Turbo Pro",
        subtitle = "Fast waves • Extra golden & rainbow rewards",
        speedScale = 1.28f,
        spawnIntervalMs = 500L,
        allowOopsBalloons = true,
        balloonRadiusScale = 0.90f
    )
}

enum class BalloonTheme(
    val displayName: String,
    val skyTop: Color,
    val skyBottom: Color,
    val groundTop: Color,
    val groundBottom: Color,
    val accentColor: Color,
    val isNightTheme: Boolean = false,
    val isLiveCameraAr: Boolean = false
) {
    LIVE_ROOM(
        displayName = "Live Room AR",
        skyTop = Color(0xFF0F172A),
        skyBottom = Color(0xFF1E293B),
        groundTop = Color(0xFF14B8A6),
        groundBottom = Color(0xFF0F172A),
        accentColor = ArcadeMint,
        isNightTheme = true,
        isLiveCameraAr = true
    ),
    SUNNY_BACKYARD(
        displayName = "Sunny Party",
        skyTop = Color(0xFF38BDF8),
        skyBottom = Color(0xFFBAE6FD),
        groundTop = Color(0xFF22C55E),
        groundBottom = Color(0xFF15803D),
        accentColor = ArcadeGold,
        isNightTheme = false
    ),
    CARNIVAL_FAIR(
        displayName = "Carnival Fair",
        skyTop = Color(0xFF7C3AED),
        skyBottom = Color(0xFFFB7185),
        groundTop = Color(0xFFEA580C),
        groundBottom = Color(0xFF9A3412),
        accentColor = ArcadeCoral,
        isNightTheme = false
    ),
    SPACE_GLOW(
        displayName = "Space Glow",
        skyTop = Color(0xFF070B24),
        skyBottom = Color(0xFF1E1B4B),
        groundTop = Color(0xFF312E81),
        groundBottom = Color(0xFF0F172A),
        accentColor = ArcadeAqua,
        isNightTheme = true
    ),
    UNDERSEA_REEF(
        displayName = "Bubble Reef",
        skyTop = Color(0xFF0284C7),
        skyBottom = Color(0xFF0F766E),
        groundTop = Color(0xFFF59E0B),
        groundBottom = Color(0xFFB45309),
        accentColor = ArcadeMint,
        isNightTheme = true
    )
}

enum class BalloonKind(
    val basePoints: Int,
    val label: String
) {
    CLASSIC(basePoints = 10, label = "Party"),
    GOLDEN_STAR(basePoints = 30, label = "Golden Star"),
    RAINBOW_PINATA(basePoints = 25, label = "Rainbow Burst"),
    CLOCK_FREEZE(basePoints = 15, label = "Freeze +5s"),
    MINI_BONUS(basePoints = 15, label = "Mini Confetti"),
    BOMB_OOPS(basePoints = -10, label = "Spiky Oops")
}

enum class BalloonColorPalette(
    val fill: Color,
    val highlight: Color,
    val rim: Color
) {
    CORAL(ArcadeCoral, Color(0xFFFFB29E), ArcadeCoralDark),
    AQUA(ArcadeAqua, Color(0xFFA5F3FC), ArcadeAquaDark),
    GOLD(ArcadeGold, Color(0xFFFEF08A), ArcadeGoldDark),
    BERRY(ArcadeBerry, Color(0xFFFBCFE8), Color(0xFF9D174D)),
    MINT(ArcadeMint, Color(0xFFA7F3D0), Color(0xFF047857)),
    LAVENDER(Color(0xFF8B5CF6), Color(0xFFDDD6FE), Color(0xFF5B21B6))
}

enum class BalloonMatchPhase {
    COUNTDOWN,
    PLAYING,
    TURN_TRANSITION,
    MATCH_COMPLETE
}

data class BalloonPlayerSlot(
    val slotNumber: Int,
    val name: String,
    val loadout: BowlerLoadout = BowlerLoadout(),
    val accentColor: Color = ArcadeCoral,
    val score: Int = 0,
    val poppedCount: Int = 0,
    val goldenPopped: Int = 0,
    val rainbowPopped: Int = 0,
    val bestCombo: Int = 0,
    val currentCombo: Int = 0
)

data class BalloonSetupConfig(
    val playMode: BalloonPlayMode = BalloonPlayMode.PARTY_BLITZ,
    val difficulty: BalloonDifficulty = BalloonDifficulty.FUN,
    val theme: BalloonTheme = BalloonTheme.SUNNY_BACKYARD,
    val lastVirtualTheme: BalloonTheme = BalloonTheme.SUNNY_BACKYARD,
    val relayPlayerCount: Int = 2,
    val playerNames: List<String> = listOf("Player 1", "Player 2", "Player 3", "Player 4"),
    val playerLoadouts: List<BowlerLoadout> = listOf(
        BowlerLoadout(),
        BowlerLoadout(skinToneIndex = 2, hairColorIndex = 1),
        BowlerLoadout(skinToneIndex = 0, hairColorIndex = 2),
        BowlerLoadout(skinToneIndex = 3, hairColorIndex = 3)
    )
)

data class BalloonEntity(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radiusNorm: Float,
    val kind: BalloonKind,
    val palette: BalloonColorPalette,
    val swayPhase: Float,
    val swaySpeed: Float,
    val swayAmp: Float,
    val spawnProgress: Float = 0f,
    val zoneOwner: Int = 0 // 0 = shared, 1 = left P1, 2 = right P2
)

data class PopParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val color: Color,
    val alpha: Float = 1f,
    val rotation: Float = 0f
)

data class PopRingEffect(
    val x: Float,
    val y: Float,
    val progress: Float = 0f,
    val maxRadiusNorm: Float,
    val color: Color
)

data class ScorePopupEffect(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val progress: Float = 0f
)

data class BalloonHandCursor(
    val id: String,
    val playerSlot: Int, // 1 or 2
    val isLeftHand: Boolean,
    val x: Float,
    val y: Float,
    val speedNorm: Float = 0f,
    val color: Color = ArcadeAqua
)

data class BalloonMotionState(
    val isBodyFramed: Boolean = false,
    val p2BodyFramed: Boolean = false,
    val framingHint: String = "Wave either hand in camera view to pop!",
    val pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null,
    val isTouchFallback: Boolean = false,
    val cursors: List<BalloonHandCursor> = emptyList()
)

data class BalloonUiState(
    val config: BalloonSetupConfig = BalloonSetupConfig(),
    val phase: BalloonMatchPhase = BalloonMatchPhase.PLAYING,
    val isPaused: Boolean = false,
    val countdownSeconds: Int = 3,
    val timeRemainingSec: Float = 60f,
    val totalElapsedSec: Float = 0f,
    val activeRelayIndex: Int = 0,
    val players: List<BalloonPlayerSlot> = listOf(BalloonPlayerSlot(slotNumber = 1, name = "Player 1")),
    val balloons: List<BalloonEntity> = emptyList(),
    val particles: List<PopParticle> = emptyList(),
    val rings: List<PopRingEffect> = emptyList(),
    val popups: List<ScorePopupEffect> = emptyList(),
    val confetti: List<ConfettiParticle> = emptyList(),
    val feverProgress: Float = 0f,
    val isFeverActive: Boolean = false,
    val feverRemainingSec: Float = 0f,
    val freezeRemainingSec: Float = 0f,
    val coopGoalScore: Int = 500,
    val coopFeverTriggeredCount: Int = 0,
    val motion: BalloonMotionState = BalloonMotionState(),
    val callout: CelebrationCallout? = null,
    val lastMatchReward: MatchRewardSummary? = null,
    val statusBanner: String = "Pop balloons with your hands or tap!",
    val overheadHoldProgress: Float = 0f,
    val exitHomeHoldProgress: Float = 0f
) {
    val activeRelayPlayer: BalloonPlayerSlot
        get() = players.getOrElse(activeRelayIndex) {
            players.firstOrNull() ?: BalloonPlayerSlot(1, "Player 1")
        }

    val totalTeamScore: Int
        get() = players.sumOf { it.score }

    val totalTeamPopped: Int
        get() = players.sumOf { it.poppedCount }
}
