package com.kodersoft.games.court

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import com.kodersoft.core.model.AiSkillLevel
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.CelebrationCallout
import com.kodersoft.core.model.ConfettiParticle
import com.kodersoft.core.model.DifficultyLevel
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.MatchRewardSummary
import com.kodersoft.core.model.PoseSnapshot

enum class CourtSport(
    val label: String,
    val subtitle: String
) {
    TENNIS("Tennis", "Topspin rallies, bounces & ace serves"),
    BADMINTON("Badminton", "Fast feather-shuttle clears, drops & smashes")
}

enum class CourtPlayMode(
    val label: String,
    val subtitle: String,
    val isDoubles: Boolean,
    val humanCount: Int
) {
    SINGLES_VS_AI("1v1 Singles", "You vs AI Rival", isDoubles = false, humanCount = 1),
    VERSUS_2P("1v1 Local PvP", "P1 vs P2 • Split-Screen TV", isDoubles = false, humanCount = 2),
    DOUBLES_SOLO("2v2 Doubles", "You + AI Partner vs 2 AI Rivals", isDoubles = true, humanCount = 1),
    DOUBLES_COOP("2P Co-op Doubles", "2 Players side-by-side vs 2 AI Rivals", isDoubles = true, humanCount = 2);

    val isTwoPlayer: Boolean get() = humanCount >= 2
    val isLocalPvp: Boolean get() = this == VERSUS_2P
}

enum class CourtCameraPerspective {
    NEAR_PLAYER,
    FAR_PLAYER
}

enum class CourtMatchLength(
    val label: String,
    val subtitle: String,
    val tennisGamesToWin: Int,
    val badmintonPointsToWin: Int
) {
    QUICK("Quick Match", "Tennis: 1 Game • Badminton: 7 Pts", tennisGamesToWin = 1, badmintonPointsToWin = 7),
    STANDARD("Standard", "Tennis: Best of 3 Games • Badminton: 11 Pts", tennisGamesToWin = 2, badmintonPointsToWin = 11),
    PRO("Championship", "Tennis: First to 3 Games • Badminton: 21 Pts", tennisGamesToWin = 3, badmintonPointsToWin = 21)
}

enum class CourtSurfaceTheme(
    val displayName: String,
    val courtPrimary: Color,
    val courtApron: Color,
    val lineColor: Color,
    val stadiumTop: Color,
    val stadiumMid: Color,
    val netAccent: Color
) {
    TOURNAMENT_BLUE(
        displayName = "Melbourne Blue",
        courtPrimary = Color(0xFF1D6FA5),
        courtApron = Color(0xFF144A73),
        lineColor = Color(0xFFFDFEFF),
        stadiumTop = Color(0xFF0E1D38),
        stadiumMid = Color(0xFF17315E),
        netAccent = ArcadeAqua
    ),
    WIMBLEDON_GRASS(
        displayName = "Championship Grass",
        courtPrimary = Color(0xFF2B8A4E),
        courtApron = Color(0xFF1C6136),
        lineColor = Color(0xFFF9FBF7),
        stadiumTop = Color(0xFF10281E),
        stadiumMid = Color(0xFF184231),
        netAccent = ArcadeMint
    ),
    ROLAND_CLAY(
        displayName = "Grand Clay",
        courtPrimary = Color(0xFFC95B36),
        courtApron = Color(0xFF8E391E),
        lineColor = Color(0xFFFFF8F0),
        stadiumTop = Color(0xFF2B1712),
        stadiumMid = Color(0xFF47241A),
        netAccent = ArcadeGold
    ),
    EMERALD_ARENA(
        displayName = "Emerald Shuttle",
        courtPrimary = Color(0xFF0F825A),
        courtApron = Color(0xFF09593E),
        lineColor = Color(0xFFF3FFF9),
        stadiumTop = Color(0xFF0C1E26),
        stadiumMid = Color(0xFF133642),
        netAccent = ArcadeMint
    ),
    NEON_DOME(
        displayName = "Cosmic UV Dome",
        courtPrimary = Color(0xFF211B52),
        courtApron = Color(0xFF130F36),
        lineColor = Color(0xFF00F0FF),
        stadiumTop = Color(0xFF07091C),
        stadiumMid = Color(0xFF14113B),
        netAccent = ArcadeBerry
    )
}

enum class RacketTheme(
    val displayName: String,
    val frameColor: Color,
    val gripColor: Color,
    val trailColor: Color
) {
    CORAL_STRIKE("Coral Blaze", ArcadeCoral, ArcadeNavy, ArcadeCoral),
    AQUA_SPEED("Aqua Aero", ArcadeAqua, Color(0xFF102038), ArcadeAqua),
    GOLD_CROWN("Royal Gold", ArcadeGold, Color(0xFF3E2723), ArcadeGold),
    MINT_FEATHER("Mint Feather", ArcadeMint, Color(0xFF0D2E25), ArcadeMint),
    BERRY_PULSE("Berry Smash", ArcadeBerry, Color(0xFF231338), ArcadeBerry)
}

enum class ShotType(val label: String, val accentColor: Color) {
    FOREHAND("Forehand", ArcadeAqua),
    BACKHAND("Backhand", ArcadeMint),
    DROP_SHOT("Drop Shot!", ArcadeGold),
    LOB_CLEAR("High Clear", Color(0xFF90CAF9)),
    SMASH("POWER SMASH!", ArcadeCoral),
    SERVE("Serve", ArcadeAqua)
}

enum class ShotSpinType(val label: String, val accentColor: Color) {
    FLAT("Flat", ArcadeAqua),
    TOPSPIN("Topspin!", ArcadeGold),
    SLICE("Slice!", Color(0xFF7DD3FC)),
    KICK("Kick!", ArcadeMint)
}

enum class SwingTimingRating(val label: String, val color: Color, val speedMultiplier: Float) {
    EARLY("EARLY", ArcadeGold, 0.88f),
    NICE("NICE!", ArcadeAqua, 1.0f),
    PERFECT("PERFECT!", ArcadeMint, 1.14f),
    LATE("LATE", ArcadeCoral, 0.90f)
}

enum class CourtTeam {
    PLAYER,
    OPPONENT
}

data class CourtPlayerState(
    val id: Int,
    val name: String,
    val team: CourtTeam,
    val isHuman: Boolean,
    val isFrontNetPlayer: Boolean,
    val loadout: BowlerLoadout = BowlerLoadout(),
    val racketTheme: RacketTheme = RacketTheme.CORAL_STRIKE,
    val handedness: Handedness = Handedness.RIGHT,
    val aiSkill: AiSkillLevel = AiSkillLevel.NORMAL,
    val x: Float = 0f,
    val z: Float = 0.08f,
    val targetX: Float = 0f,
    val targetZ: Float = 0.08f,
    val swingAnimProgress: Float = 0f,
    val lastShotType: ShotType = ShotType.FOREHAND,
    val isSmashPose: Boolean = false
)

data class ProjectileState(
    val x: Float = 0f,
    val y: Float = 1.0f,
    val z: Float = 0.08f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val vz: Float = 0f,
    val spinX: Float = 0f,
    val spinY: Float = 0f, // -1.0 (heavy slice/backspin) to +1.0 (heavy topspin)
    val spinType: ShotSpinType = ShotSpinType.FLAT,
    val ballRotationDeg: Float = 0f,
    val isInFlight: Boolean = false,
    val lastHitterTeam: CourtTeam = CourtTeam.PLAYER,
    val lastShotType: ShotType = ShotType.SERVE,
    val bounceCountOnSide: Int = 0,
    val hasCrossedNet: Boolean = false,
    val isSmashChance: Boolean = false,
    val isServeShot: Boolean = false,
    val predictedLandingX: Float = 0f,
    val predictedLandingZ: Float = 0.78f,
    val trail: List<Triple<Float, Float, Float>> = emptyList()
)

data class CourtImpactEffect(
    val x: Float,
    val z: Float,
    val label: String,
    val color: Color,
    val progress: Float = 0f
)

data class CourtScoreState(
    val playerPoints: Int = 0,
    val opponentPoints: Int = 0,
    val playerGames: Int = 0,
    val opponentGames: Int = 0,
    val servingTeam: CourtTeam = CourtTeam.PLAYER,
    val servingPlayerSlot: Int = 1,
    val serveFromRight: Boolean = true,
    val playerDisplayPoint: String = "0",
    val opponentDisplayPoint: String = "0",
    val rallyCount: Int = 0,
    val bestRally: Int = 0,
    val playerWinners: Int = 0,
    val playerAces: Int = 0,
    val playerSmashes: Int = 0,
    val matchStatusLabel: String = ""
)

enum class CourtMatchPhase {
    PRE_SERVE,
    RALLY,
    POINT_OVER,
    MATCH_COMPLETE
}

data class CourtSetupConfig(
    val sport: CourtSport = CourtSport.TENNIS,
    val playMode: CourtPlayMode = CourtPlayMode.SINGLES_VS_AI,
    val matchLength: CourtMatchLength = CourtMatchLength.STANDARD,
    val difficulty: DifficultyLevel = DifficultyLevel.NORMAL,
    val surfaceTheme: CourtSurfaceTheme = CourtSurfaceTheme.TOURNAMENT_BLUE,
    val player1Name: String = "Player 1",
    val player2Name: String = "Player 2",
    val player1Handedness: Handedness = Handedness.RIGHT,
    val player2Handedness: Handedness = Handedness.RIGHT,
    val player1Racket: RacketTheme = RacketTheme.CORAL_STRIKE,
    val player2Racket: RacketTheme = RacketTheme.AQUA_SPEED
)

data class CourtMotionState(
    val isBodyFramed: Boolean = false,
    val framingHint: String = "Stand in view and swing your arm!",
    val pose: PoseSnapshot? = null,
    val isTouchFallback: Boolean = false,
    val swingPowerPreview: Float = 0f,
    val lastTimingRating: SwingTimingRating? = null,
    val canHitNow: Boolean = false,
    val isSmashWindowOpen: Boolean = false,
    val readyServeProgress: Float = 0f,
    val overheadHoldProgress: Float = 0f,
    val exitHomeHoldProgress: Float = 0f,
    val isDualZoneMode: Boolean = false,
    val p2BodyFramed: Boolean = false,
    val p2Pose: PoseSnapshot? = null,
    val p2SwingPowerPreview: Float = 0f,
    val p2LastTimingRating: SwingTimingRating? = null,
    val p2CanHitNow: Boolean = false,
    val p2SmashWindowOpen: Boolean = false,
    val p2ReadyServeProgress: Float = 0f
)

data class CourtUiState(
    val config: CourtSetupConfig = CourtSetupConfig(),
    val phase: CourtMatchPhase = CourtMatchPhase.PRE_SERVE,
    val players: List<CourtPlayerState> = emptyList(),
    val projectile: ProjectileState = ProjectileState(),
    val score: CourtScoreState = CourtScoreState(),
    val motion: CourtMotionState = CourtMotionState(),
    val callout: CelebrationCallout? = null,
    val impacts: List<CourtImpactEffect> = emptyList(),
    val confetti: List<ConfettiParticle> = emptyList(),
    val netShake: Float = 0f,
    val cameraShake: Float = 0f,
    val isPaused: Boolean = false,
    val lastMatchReward: MatchRewardSummary? = null,
    val activeHitterHint: String = "Swing or tap Serve!"
)

data class RacketSwingImpulse(
    val aimX: Float, // -1 (left) to +1 (right)
    val speedNorm: Float, // 0.35..1.15
    val shotType: ShotType,
    val isOverhead: Boolean = false,
    val playerSlotHint: Int = 1, // 1 = left/P1, 2 = right/P2 for 2P Co-op or 1v1 PvP
    val spinY: Float = 0f, // -1.0 (slice/backspin) to +1.0 (topspin)
    val spinType: ShotSpinType = ShotSpinType.FLAT
)
