package com.kodersoft.games.soccer

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import com.kodersoft.core.model.CelebrationCallout
import com.kodersoft.core.model.ConfettiParticle
import com.kodersoft.core.model.DifficultyLevel
import com.kodersoft.core.model.MatchRewardSummary
import com.kodersoft.core.model.PoseSnapshot

enum class SoccerPlayMode(
    val label: String,
    val subtitle: String,
    val isTwoPlayer: Boolean
) {
    SHOOTOUT_SOLO(
        label = "5-Kick Shootout",
        subtitle = "Beat the Keeper • Rd 5 Golden Ball (x2)",
        isTwoPlayer = false
    ),
    TWO_PLAYER_DUEL(
        label = "2P Penalty Duel",
        subtitle = "2 Players alternate 5 kicks vs Keeper",
        isTwoPlayer = true
    ),
    TARGET_RUSH(
        label = "Target Rush",
        subtitle = "Smash corner targets & Keeper for bonus pts",
        isTwoPlayer = false
    )
}

enum class PreferredFoot(val label: String, val shortLabel: String) {
    AUTO("Auto (Both Feet)", "Auto"),
    RIGHT("Right Foot", "R"),
    LEFT("Left Foot", "L")
}

enum class SoccerStadiumTheme(
    val displayName: String,
    val skyTop: Color,
    val skyBottom: Color,
    val pitchLight: Color,
    val pitchDark: Color,
    val trackApron: Color,
    val stadiumAccent: Color
) {
    CHAMPION_TURF(
        displayName = "Champion Night",
        skyTop = Color(0xFF071329),
        skyBottom = Color(0xFF14305E),
        pitchLight = Color(0xFF28964B),
        pitchDark = Color(0xFF207E3E),
        trackApron = Color(0xFF164F2C),
        stadiumAccent = ArcadeAqua
    ),
    SUNSET_CUP(
        displayName = "Sunset Cup",
        skyTop = Color(0xFF2E123B),
        skyBottom = Color(0xFFB3473C),
        pitchLight = Color(0xFF2EA04E),
        pitchDark = Color(0xFF248540),
        trackApron = Color(0xFF1A572E),
        stadiumAccent = ArcadeGold
    ),
    NEON_DOME(
        displayName = "Cyber Stadium",
        skyTop = Color(0xFF05081A),
        skyBottom = Color(0xFF191247),
        pitchLight = Color(0xFF146F6B),
        pitchDark = Color(0xFF0E5754),
        trackApron = Color(0xFF09363D),
        stadiumAccent = ArcadeBerry
    )
}

enum class SoccerBallStyle(
    val displayName: String,
    val baseColor: Color,
    val panelColor: Color,
    val trailColor: Color
) {
    CLASSIC_STAR("Classic Match", Color(0xFFF8FAFC), Color(0xFF1E293B), ArcadeAqua),
    CORAL_STRIKER("Coral Blazer", Color(0xFFFFEDE8), ArcadeCoral, ArcadeCoral),
    GOLD_CUP("Championship Gold", Color(0xFFFFF5CC), ArcadeGold, ArcadeGold),
    MINT_TURBO("Mint Velocity", Color(0xFFE6FFF6), ArcadeMint, ArcadeMint)
}

enum class SoccerShotOutcome(
    val title: String,
    val isGoal: Boolean,
    val accentColor: Color
) {
    GOAL("GOAL!", true, ArcadeMint),
    TOP_BIN_GOAL("TOP BIN!", true, ArcadeGold),
    POWER_GOAL("POWER GOAL!", true, ArcadeCoral),
    GOLDEN_GOAL("GOLDEN GOAL! x2", true, ArcadeGold),
    SAVED("SAVED!", false, ArcadeCoral),
    POST_HIT("OFF THE POST!", false, ArcadeGold),
    CROSSBAR_HIT("CROSSBAR!", false, ArcadeGold),
    WIDE_MISS("WIDE!", false, Color(0xFFCBD5E1))
}

enum class SoccerMatchPhase {
    READY_TO_KICK,
    BALL_IN_FLIGHT,
    ROUND_RESULT,
    MATCH_COMPLETE
}

data class SoccerSetupConfig(
    val playMode: SoccerPlayMode = SoccerPlayMode.SHOOTOUT_SOLO,
    val difficulty: DifficultyLevel = DifficultyLevel.NORMAL,
    val stadiumTheme: SoccerStadiumTheme = SoccerStadiumTheme.CHAMPION_TURF,
    val ballStyle: SoccerBallStyle = SoccerBallStyle.CLASSIC_STAR,
    val player1Name: String = "Player 1",
    val player2Name: String = "Player 2",
    val preferredFoot: PreferredFoot = PreferredFoot.AUTO
)

data class SoccerRoundRecord(
    val roundNumber: Int,
    val kickerSlot: Int,
    val isGoldenBall: Boolean,
    val outcome: SoccerShotOutcome,
    val pointsAwarded: Int,
    val speedKph: Int,
    val hitTargetBonus: Boolean = false
)

data class SoccerMotionState(
    val isBodyFramed: Boolean = false,
    val isLowerBodyVisible: Boolean = false,
    val isUsingKneeFallback: Boolean = false,
    val framingHint: String = "Step back so your knees & ankles are visible",
    val pose: PoseSnapshot? = null,
    val isTouchFallback: Boolean = false,
    val detectedFoot: PreferredFoot = PreferredFoot.RIGHT,
    val liveAimX: Float = 0f,
    val liveLoftNorm: Float = 0.45f,
    val windupProgress: Float = 0f,
    val kickPowerPreview: Float = 0f,
    val kneeLiftRatio: Float = 0f,
    val ankleSpeedNorm: Float = 0f,
    val overheadHoldProgress: Float = 0f,
    val exitHomeHoldProgress: Float = 0f
)

data class SoccerBallState(
    val x: Float = 0f,
    val y: Float = 0.11f,
    val z: Float = 0.08f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val vz: Float = 0f,
    val spinX: Float = 0f,
    val rollDeg: Float = 0f,
    val isInFlight: Boolean = false,
    val isPowerShot: Boolean = false,
    val isGoldenBall: Boolean = false,
    val trail: List<Triple<Float, Float, Float>> = emptyList()
)

data class GoalkeeperState(
    val x: Float = 0f,
    val y: Float = 0f,
    val targetX: Float = 0f,
    val targetY: Float = 0f,
    val diveProgress: Float = 0f,
    val diveDirection: Int = 0, // -1 left, 0 center, +1 right
    val diveReachY: Float = 1.0f,
    val idlePhase: Float = 0f,
    val reactionRemainingSec: Float = 0f,
    val hasCommittedDive: Boolean = false,
    val hasTouchedBall: Boolean = false,
    val jerseyColor: Color = ArcadeGold
)

data class GoalTargetZone(
    val id: Int,
    val x: Float, // -0.78..+0.78
    val y: Float, // 0.55..2.05 m
    val radius: Float = 0.28f,
    val bonusPoints: Int = 2,
    val isHit: Boolean = false
)

data class SoccerNetImpact(
    val x: Float,
    val y: Float,
    val strength: Float = 1f,
    val progress: Float = 0f
)

data class SoccerKickImpulse(
    val aimX: Float, // -1.0 (left post) to +1.0 (right post), can overshoot slightly
    val loftNorm: Float, // 0.0 (ground) to 1.0 (crossbar / high)
    val powerNorm: Float, // 0.45..1.0
    val curlSpin: Float, // -1.0..1.0
    val kickingFoot: PreferredFoot = PreferredFoot.AUTO
)

data class SoccerUiState(
    val config: SoccerSetupConfig = SoccerSetupConfig(),
    val phase: SoccerMatchPhase = SoccerMatchPhase.READY_TO_KICK,
    val currentRound: Int = 1,
    val totalRounds: Int = 5,
    val isSuddenDeath: Boolean = false,
    val activeKickerSlot: Int = 1, // 1 = P1, 2 = P2 (or CPU kicker round in 1P mode? We use 1 for human, 2 for P2)
    val player1Points: Int = 0,
    val player2Points: Int = 0,
    val player1Goals: Int = 0,
    val player2Goals: Int = 0,
    val player1Rounds: List<SoccerRoundRecord> = emptyList(),
    val player2Rounds: List<SoccerRoundRecord> = emptyList(),
    val ball: SoccerBallState = SoccerBallState(),
    val keeper: GoalkeeperState = GoalkeeperState(),
    val targets: List<GoalTargetZone> = emptyList(),
    val netImpact: SoccerNetImpact? = null,
    val kickerAnimProgress: Float = 0f,
    val kickerWindupAmount: Float = 0f,
    val lastShotSpeedKph: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val topBinGoals: Int = 0,
    val powerGoals: Int = 0,
    val motion: SoccerMotionState = SoccerMotionState(),
    val callout: CelebrationCallout? = null,
    val confetti: List<ConfettiParticle> = emptyList(),
    val cameraShake: Float = 0f,
    val isPaused: Boolean = false,
    val lastMatchReward: MatchRewardSummary? = null,
    val statusHint: String = "Line up your shot and kick toward the goal!",
    val isGoldenBallRound: Boolean = false,
    val targetWinScore: Int = 4
)
