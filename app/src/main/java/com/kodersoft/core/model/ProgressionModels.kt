package com.kodersoft.core.model

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.ui.theme.AlleyWallDark
import com.kodersoft.core.ui.theme.AlleyWallMid
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import com.kodersoft.core.ui.theme.GutterSlate
import com.kodersoft.core.ui.theme.LaneMapleDeep
import com.kodersoft.core.ui.theme.LaneMapleLight
import com.kodersoft.core.ui.theme.LaneMapleMid
import com.kodersoft.core.ui.theme.PinRedStripe
import com.kodersoft.core.ui.theme.PinWhite

enum class GameMode(
    val label: String,
    val subtitle: String,
    val frameCount: Int
) {
    STANDARD("Standard", "10 frames, official rules, 1–6 players", 10),
    SPECIAL("Special Lane", "10 frames on a chosen obstacle lane", 10),
    QUICK_5("Quick 5", "Fast 5-frame party match", 5),
    PRACTICE("Practice", "Unlimited throws, ghost line & spare drills", 10),
    KNOCKOUT("Knockout", "2–6P • Lowest out every 3 frames", 12),
    CHALLENGE("Challenge", "Beat skill goals for Stars & unlocks", 10)
}

enum class ObstacleTier(
    val label: String,
    val shortLabel: String,
    val description: String,
    val requiredStars: Int
) {
    NONE("Open Lane", "Open", "Classic 18.29 m lane with realistic oil hook", 0),
    BEGINNER("Beginner", "Beginner", "1–2 blocks or sliders with wide 40+ cm gaps", 0),
    INTERMEDIATE("Intermediate", "Interm.", "Sliders, gates & conveyors (25–35 cm gaps)", 10),
    ADVANCED("Advanced", "Advanced", "3+ obstacles, posts & spinners (18–25 cm gaps)", 25)
}

enum class ObstacleType {
    BLOCK,
    SLIDER,
    GATE_PAIR,
    SPINNER,
    POST,
    CONVEYOR,
    BOOST_PAD
}

enum class TrajectoryPreviewMode(val label: String) {
    FULL("Full Lane"),
    SHORT_3M("First 3 m"),
    NONE("None")
}

data class AssistConfig(
    val aimMagnetEnabled: Boolean = true,
    val aimMagnetMaxDeg: Float = 0.8f,
    val releaseForgivenessEnabled: Boolean = true,
    val releaseWindowMs: Long = 80L,
    val trackingGraceEnabled: Boolean = true,
    val trackingGraceMs: Long = 300L,
    val spinDampingEnabled: Boolean = true,
    val spinScale: Float = 0.8f
) {
    val effectiveAimMagnetDeg: Float get() = if (aimMagnetEnabled) aimMagnetMaxDeg else 0f
    val effectiveReleaseWindowMs: Long get() = if (releaseForgivenessEnabled) releaseWindowMs else 20L
    val effectiveTrackingGraceMs: Long get() = if (trackingGraceEnabled) trackingGraceMs else 0L
    val effectiveSpinScale: Float get() = if (spinDampingEnabled) spinScale else 1.0f
}

enum class DifficultyLevel(
    val label: String,
    val subtitle: String,
    val defaultBumpers: Boolean,
    val aimMagnetMaxDeg: Float,
    val releaseWindowMs: Long,
    val trackingGraceMs: Long,
    val spinScale: Float,
    val pinMassKg: Float,
    val trajectoryPreview: TrajectoryPreviewMode,
    val maxSpecialTier: ObstacleTier,
    val aiAverageTarget: Int,
    val defaultAiSkill: AiSkillLevel,
    val trackingToleranceMultiplier: Float
) {
    EASY(
        label = "Easy",
        subtitle = "Bumpers ON • 2.0° magnet • Full guide • 1.2 kg pins",
        defaultBumpers = true,
        aimMagnetMaxDeg = 2.0f,
        releaseWindowMs = 150L,
        trackingGraceMs = 500L,
        spinScale = 0.5f,
        pinMassKg = 1.2f,
        trajectoryPreview = TrajectoryPreviewMode.FULL,
        maxSpecialTier = ObstacleTier.NONE,
        aiAverageTarget = 120,
        defaultAiSkill = AiSkillLevel.EASY,
        trackingToleranceMultiplier = 1.22f
    ),
    NORMAL(
        label = "Normal",
        subtitle = "Optional bumpers • 0.8° magnet • 3 m guide • 1.5 kg pins",
        defaultBumpers = false,
        aimMagnetMaxDeg = 0.8f,
        releaseWindowMs = 80L,
        trackingGraceMs = 300L,
        spinScale = 0.8f,
        pinMassKg = 1.5f,
        trajectoryPreview = TrajectoryPreviewMode.SHORT_3M,
        maxSpecialTier = ObstacleTier.INTERMEDIATE,
        aiAverageTarget = 170,
        defaultAiSkill = AiSkillLevel.NORMAL,
        trackingToleranceMultiplier = 1.0f
    ),
    HARD(
        label = "Hard",
        subtitle = "No bumpers • 0° assist • No guide • 1.7 kg pins",
        defaultBumpers = false,
        aimMagnetMaxDeg = 0f,
        releaseWindowMs = 40L,
        trackingGraceMs = 150L,
        spinScale = 1.0f,
        pinMassKg = 1.7f,
        trajectoryPreview = TrajectoryPreviewMode.NONE,
        maxSpecialTier = ObstacleTier.ADVANCED,
        aiAverageTarget = 220,
        defaultAiSkill = AiSkillLevel.HARD,
        trackingToleranceMultiplier = 0.90f
    );

    fun toDefaultAssistConfig(): AssistConfig = AssistConfig(
        aimMagnetEnabled = aimMagnetMaxDeg > 0f,
        aimMagnetMaxDeg = aimMagnetMaxDeg,
        releaseForgivenessEnabled = true,
        releaseWindowMs = releaseWindowMs,
        trackingGraceEnabled = true,
        trackingGraceMs = trackingGraceMs,
        spinDampingEnabled = spinScale < 0.99f,
        spinScale = spinScale
    )
}

enum class AiSkillLevel(
    val label: String,
    val shortLabel: String,
    val targetAverage: Int,
    val aimSigmaDeg: Float,
    val speedSigmaMps: Float
) {
    EASY("Easy Bot (~120)", "Easy", 120, 3.0f, 0.8f),
    NORMAL("Normal Bot (~170)", "Normal", 170, 1.8f, 0.5f),
    HARD("Hard Bot (~220)", "Hard", 220, 0.9f, 0.3f)
}

enum class SpareDrillPreset(
    val label: String,
    val subtitle: String,
    val standingPinNumbers: Set<Int>
) {
    FULL_RACK("Full Rack", "All 10 pins", setOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)),
    TEN_PIN("10-Pin", "Classic corner single", setOf(10)),
    SEVEN_PIN("7-Pin", "Left corner single", setOf(7)),
    CLUSTER_3_6_10("3-6-10", "Right-side spare cluster", setOf(3, 6, 10)),
    BABY_SPLIT("3-10 Baby", "Thread the needle split", setOf(3, 10)),
    BUCKET("2-4-5-8", "Diamond bucket spare", setOf(2, 4, 5, 8)),
    SEVEN_TEN("7-10 Split", "Legendary bedpost split", setOf(7, 10))
}

enum class ChallengeGoalType {
    TURKEY_STREAK,
    SPARES_IN_FIVE,
    SCORE_NO_BUMPERS,
    SPECIAL_LANE_SCORE,
    FIVE_STRIKES_MATCH
}

enum class ChallengeDef(
    val id: String,
    val title: String,
    val description: String,
    val frameCount: Int,
    val goalType: ChallengeGoalType,
    val targetValue: Int,
    val starsReward: Int,
    val specialLaneId: String? = null,
    val allowBumpers: Boolean = false
) {
    TURKEY_TIME(
        id = "CH_TURKEY",
        title = "Turkey Time",
        description = "Roll 3 strikes in a row within 10 frames",
        frameCount = 10,
        goalType = ChallengeGoalType.TURKEY_STREAK,
        targetValue = 3,
        starsReward = 5,
        allowBumpers = false
    ),
    SPARE_SHARK(
        id = "CH_SPARES",
        title = "Spare Specialist",
        description = "Pick up 3 spares in a 5-frame sprint",
        frameCount = 5,
        goalType = ChallengeGoalType.SPARES_IN_FIVE,
        targetValue = 3,
        starsReward = 4,
        allowBumpers = true
    ),
    CLEAN_140(
        id = "CH_CLEAN_140",
        title = "Clean 140 Club",
        description = "Score 140+ points with bumpers OFF",
        frameCount = 10,
        goalType = ChallengeGoalType.SCORE_NO_BUMPERS,
        targetValue = 140,
        starsReward = 4,
        allowBumpers = false
    ),
    SLIDER_ACE(
        id = "CH_SLIDER_ACE",
        title = "Slider Ace",
        description = "Score 100+ on Special Lane B2 (Slow Slider)",
        frameCount = 5,
        goalType = ChallengeGoalType.SPECIAL_LANE_SCORE,
        targetValue = 100,
        starsReward = 5,
        specialLaneId = "B2",
        allowBumpers = false
    ),
    STRIKE_STORM(
        id = "CH_STRIKE_STORM",
        title = "Strike Storm",
        description = "Land 5 total strikes in a single 10-frame game",
        frameCount = 10,
        goalType = ChallengeGoalType.FIVE_STRIKES_MATCH,
        targetValue = 5,
        starsReward = 6,
        allowBumpers = false
    )
}

enum class PlayerAvatar(
    val label: String,
    val badgeText: String,
    val badgeColor: Color
) {
    STRIKER("Striker", "S", ArcadeCoral),
    BOLT("Volt", "V", ArcadeGold),
    WAVE("Wave", "W", ArcadeAqua),
    MINT("Dash", "D", ArcadeMint),
    STAR("Nova", "N", ArcadeBerry),
    CROWN("King", "K", Color(0xFF7E57C2)),
    FLAME("Blaze", "B", Color(0xFFFF7043)),
    ROBO("AI Bot", "AI", ArcadeNavy)
}

enum class PinSetTheme(
    val displayName: String,
    val requiredStars: Int,
    val bodyLight: Color,
    val bodyShadow: Color,
    val stripeColor: Color
) {
    CLASSIC_RED(
        displayName = "Classic Maple",
        requiredStars = 0,
        bodyLight = PinWhite,
        bodyShadow = Color(0xFFCED8EB),
        stripeColor = PinRedStripe
    ),
    NEON_CYBER(
        displayName = "Neon Cyber",
        requiredStars = 4,
        bodyLight = Color(0xFF1F335E),
        bodyShadow = Color(0xFF101D38),
        stripeColor = Color(0xFF00F0FF)
    ),
    ROYAL_GOLD(
        displayName = "Royal Gold",
        requiredStars = 9,
        bodyLight = Color(0xFFFFF8E1),
        bodyShadow = Color(0xFFE5C878),
        stripeColor = ArcadeGold
    ),
    CANDY_ARCADE(
        displayName = "Berry Pop",
        requiredStars = 14,
        bodyLight = Color(0xFFFFF0F7),
        bodyShadow = Color(0xFFF6C2DF),
        stripeColor = ArcadeBerry
    )
}

enum class LaneTheme(
    val displayName: String,
    val requiredStars: Int,
    val wallTop: Color,
    val wallMid: Color,
    val laneLight: Color,
    val laneMid: Color,
    val laneDeep: Color,
    val gutterColor: Color,
    val boardLineColor: Color,
    val arrowAccent: Color,
    val pitGlow: Color
) {
    SUNLIT_MAPLE(
        displayName = "Sunlit Maple",
        requiredStars = 0,
        wallTop = AlleyWallDark,
        wallMid = AlleyWallMid,
        laneLight = LaneMapleLight,
        laneMid = LaneMapleMid,
        laneDeep = LaneMapleDeep,
        gutterColor = GutterSlate,
        boardLineColor = Color(0xFFAD6D29),
        arrowAccent = ArcadeCoral,
        pitGlow = ArcadeAqua
    ),
    COSMIC_GLOW(
        displayName = "Cosmic Glow",
        requiredStars = 6,
        wallTop = Color(0xFF090D24),
        wallMid = Color(0xFF1A1446),
        laneLight = Color(0xFF282262),
        laneMid = Color(0xFF1B1648),
        laneDeep = Color(0xFF120E33),
        gutterColor = Color(0xFF090C1E),
        boardLineColor = Color(0xFF00E5FF),
        arrowAccent = Color(0xFFFF40C5),
        pitGlow = Color(0xFF00F5D4)
    ),
    RETRO_MIAMI(
        displayName = "Retro Sunset",
        requiredStars = 11,
        wallTop = Color(0xFF24103B),
        wallMid = Color(0xFF4A1B54),
        laneLight = Color(0xFFFFB58A),
        laneMid = Color(0xFFF28B72),
        laneDeep = Color(0xFFC95C6E),
        gutterColor = Color(0xFF231338),
        boardLineColor = Color(0xFF5A1E46),
        arrowAccent = Color(0xFF00E5FF),
        pitGlow = ArcadeGold
    ),
    CHAMPION_WALNUT(
        displayName = "Pro Walnut",
        requiredStars = 16,
        wallTop = Color(0xFF101828),
        wallMid = Color(0xFF1E293B),
        laneLight = Color(0xFFD2A472),
        laneMid = Color(0xFFB17F4E),
        laneDeep = Color(0xFF8C5D33),
        gutterColor = Color(0xFF0F172A),
        boardLineColor = Color(0xFF5E3A1C),
        arrowAccent = ArcadeGold,
        pitGlow = ArcadeGold
    )
}

enum class AchievementId(
    val title: String,
    val description: String,
    val starsReward: Int
) {
    FIRST_STRIKE("First Strike", "Knock down all 10 pins on your first ball", 2),
    DOUBLE_STRIKE("Double Strike", "Roll two strikes in a row", 3),
    TURKEY("Turkey Master", "Roll three consecutive strikes!", 4),
    SPARE_PICKUP("Clean Pickup", "Score 3 spares in a single match", 2),
    OBSTACLE_CLEAR("Lane Runner", "Complete a Special Lane match", 3),
    BOT_VICTORY("Bot Slayer", "Defeat an AI opponent in a match", 3),
    SLIDE_STRIKE("Slide Boost Strike", "Score a strike using a Lunge/Slide Boost", 3),
    CLUB_150("150 Club", "Finish a match with 150+ points", 3),
    CLUB_200("200 Pro Club", "Finish a match with 200+ points", 5),
    KNOCKOUT_CHAMP("Knockout Survivor", "Win a party Knockout tournament", 4),
    CHALLENGE_TURKEY("Challenge: Turkey Time", "Complete the Turkey Time challenge", 5),
    CHALLENGE_SPARES("Challenge: Spare Shark", "Complete the Spare Specialist challenge", 4),
    CHALLENGE_CLEAN_140("Challenge: Clean 140", "Complete the Clean 140 challenge", 4),
    CHALLENGE_SLIDER("Challenge: Slider Ace", "Complete the Slider Ace challenge", 5),
    CHALLENGE_STORM("Challenge: Strike Storm", "Complete the Strike Storm challenge", 6)
}

/**
 * Deterministic meter-space lane obstacle.
 * Coordinates in meters: x in [-0.525, 0.525], z in [0, 19.5].
 */
data class LaneObstacle(
    val id: Int,
    val type: ObstacleType = ObstacleType.BLOCK,
    val x: Float = 0f,
    val z: Float = 7f,
    val halfWidth: Float = 0.14f,
    val halfDepth: Float = 0.15f,
    val baseX: Float = x,
    val amplitude: Float = 0f,
    val periodSec: Float = 3.0f,
    val phaseOffset: Float = 0f,
    val gapWidth: Float = 0.30f,
    val currentOpenGap: Float = 0.30f,
    val angleDeg: Float = 0f,
    val speedDegPerSec: Float = 90f,
    val radius: Float = 0.12f,
    val lateralVel: Float = 1.2f,
    val boostFactor: Float = 1.20f,
    val hitFlash: Float = 0f
)

data class SpecialLaneDef(
    val id: String,
    val name: String,
    val tier: ObstacleTier,
    val description: String,
    val obstacles: List<LaneObstacle>
)

data class ReplayFrame(
    val ball: BallState,
    val pins: List<PinState>,
    val obstacles: List<LaneObstacle>
)

data class MatchConfig(
    val mode: GameMode = GameMode.STANDARD,
    val difficulty: DifficultyLevel = DifficultyLevel.NORMAL,
    val assistConfig: AssistConfig = DifficultyLevel.NORMAL.toDefaultAssistConfig(),
    val obstacleTier: ObstacleTier = ObstacleTier.NONE,
    val selectedSpecialLaneId: String = "B1",
    val selectedChallenge: ChallengeDef = ChallengeDef.TURKEY_TIME,
    val laneTheme: LaneTheme = LaneTheme.SUNLIT_MAPLE,
    val pinSetTheme: PinSetTheme = PinSetTheme.CLASSIC_RED
)

data class ProgressionSummary(
    val totalStars: Int = 0,
    val unlockedAchievementIds: Set<String> = emptySet()
)
