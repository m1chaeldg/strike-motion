package com.kodersoft.core.model

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeAquaDark
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeGoldDark
import com.kodersoft.core.ui.theme.ArcadeMint

enum class CameraLensOption(val label: String, val subtitle: String) {
    BACK("Back Camera", "Best below TV • Wider living-room view"),
    FRONT("Front Camera", "Best standalone • Face-to-screen play")
}

enum class ScreenOrientationOption(val label: String, val subtitle: String) {
    AUTO("Auto Rotate", "Follows phone & TV cast orientation"),
    LANDSCAPE_TV("TV Widescreen", "Locked 16:9 landscape for big screens"),
    PORTRAIT("Portrait Phone", "Locked upright handheld view")
}

enum class Handedness(val label: String, val shortLabel: String) {
    RIGHT("Right-Handed", "R"),
    LEFT("Left-Handed", "L")
}

enum class ThemeMode(val label: String, val subtitle: String) {
    SYSTEM("System", "Follows device light or dark theme"),
    LIGHT("Sunlit Arcade", "Bright living-room console palette"),
    DARK("Cosmic Night", "Deep midnight alley high-contrast theme")
}

enum class BallTheme(
    val displayName: String,
    val primaryColor: Color,
    val accentColor: Color,
    val highlightColor: Color,
    val requiredStars: Int = 0
) {
    CORAL_SWIRL(
        displayName = "Coral Blast",
        primaryColor = ArcadeCoral,
        accentColor = ArcadeCoralDark,
        highlightColor = Color(0xFFFFB29E),
        requiredStars = 0
    ),
    AQUA_WAVE(
        displayName = "Aqua Surge",
        primaryColor = ArcadeAqua,
        accentColor = ArcadeAquaDark,
        highlightColor = Color(0xFF9AF2FF),
        requiredStars = 0
    ),
    SOLAR_GOLD(
        displayName = "Solar Spin",
        primaryColor = ArcadeGold,
        accentColor = ArcadeGoldDark,
        highlightColor = Color(0xFFFFE79A),
        requiredStars = 0
    ),
    BERRY_POP(
        displayName = "Berry Zing",
        primaryColor = ArcadeBerry,
        accentColor = Color(0xFF9C1F68),
        highlightColor = Color(0xFFFF9BD5),
        requiredStars = 0
    ),
    MINT_TURBO(
        displayName = "Mint Turbo",
        primaryColor = ArcadeMint,
        accentColor = Color(0xFF0A8F5E),
        highlightColor = Color(0xFF94F5D2),
        requiredStars = 0
    ),
    COSMIC_NEBULA(
        displayName = "Cosmic Nebula",
        primaryColor = Color(0xFF6C4DFF),
        accentColor = Color(0xFF2B1B80),
        highlightColor = Color(0xFFD2C4FF),
        requiredStars = 3
    ),
    MAGMA_CORE(
        displayName = "Magma Core",
        primaryColor = Color(0xFFE63900),
        accentColor = Color(0xFF2B0D09),
        highlightColor = Color(0xFFFFC15E),
        requiredStars = 8
    ),
    DIAMOND_PRISM(
        displayName = "Diamond Prism",
        primaryColor = Color(0xFF5CE1E6),
        accentColor = Color(0xFF1F5D7A),
        highlightColor = Color(0xFFFFFFFF),
        requiredStars = 15
    )
}

data class BodyCalibration(
    val isCalibrated: Boolean = false,
    val bodyHeightNorm: Float = 0f,
    val shoulderWidthNorm: Float = 0f,
    val standingHipYNorm: Float = 0f,
    val dominantHand: Handedness = Handedness.RIGHT,
    val fullBodyCaptured: Boolean = false,
    val shoulderToTorsoRatio: Float = 0f,
    val hipToShoulderRatio: Float = 0f,
    val armToTorsoRatio: Float = 0f,
    val torsoToLegRatio: Float = 0f,
    val headToShoulderRatio: Float = 0f,
    val torsoColorRgb: Int = 0,
    val hasColorSignature: Boolean = false,
    val memorizedAtMs: Long = 0L
) {
    val hasBiometricSignature: Boolean
        get() = isCalibrated && (shoulderToTorsoRatio > 0.05f || bodyHeightNorm > 0.10f)
}

enum class PlayerIdentityStatus(val badgeLabel: String) {
    UNENROLLED("NEW PLAYER"),
    MEMORIZING("MEMORIZING"),
    MATCHED("VERIFIED"),
    MISMATCH("WRONG PLAYER")
}

data class AppSettings(
    val cameraLens: CameraLensOption = CameraLensOption.BACK,
    val mirrorTracking: Boolean = true,
    val screenOrientation: ScreenOrientationOption = ScreenOrientationOption.AUTO,
    val handsFreeMode: Boolean = true,
    val requireReadyPose: Boolean = true,
    val backCameraCountdownEnabled: Boolean = true,
    val lungeBoostEnabled: Boolean = true,
    val autoReplayOnStrike: Boolean = true,
    val bumperAutoDisableStreak: Boolean = true,
    val bumperAutoDisableTenthFrame: Boolean = false,
    val deadZoneRatio: Float = 0.15f,
    val swingSensitivity: Float = 1.0f,
    val spinSensitivity: Float = 1.0f,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val ambienceEnabled: Boolean = true,
    val musicVolume: Float = 0.65f,
    val sfxVolume: Float = 0.85f,
    val voiceVolume: Float = 0.90f,
    val hapticsEnabled: Boolean = true,
    val voiceAnnouncerEnabled: Boolean = true,
    val pinDeckRadarEnabled: Boolean = true,
    val externalTvModeEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val tutorialCompleted: Boolean = false,
    val selectedLaneTheme: LaneTheme = LaneTheme.SUNLIT_MAPLE,
    val selectedPinSetTheme: PinSetTheme = PinSetTheme.CLASSIC_RED,
    val calibration: BodyCalibration = BodyCalibration()
)

data class ExternalDisplayInfo(
    val displayId: Int,
    val name: String,
    val width: Int,
    val height: Int,
    val refreshRate: Float
)

data class ExternalTvState(
    val availableDisplays: List<ExternalDisplayInfo> = emptyList(),
    val isExternalDisplayConnected: Boolean = false,
    val isTvModeActive: Boolean = false,
    val activeDisplayName: String? = null
)

data class BowlerProfileStats(
    val matchesPlayed: Int = 0,
    val highScore: Int = 0,
    val totalPins: Int = 0,
    val totalStrikes: Int = 0,
    val totalSpares: Int = 0,
    val wins: Int = 0
) {
    val averageScore: Int
        get() = if (matchesPlayed > 0) totalPins / matchesPlayed else 0
}

data class PlayerSetupDraft(
    val id: Int,
    val name: String,
    val ballTheme: BallTheme,
    val avatar: PlayerAvatar = PlayerAvatar.STRIKER,
    val loadout: BowlerLoadout = BowlerLoadout(),
    val handedness: Handedness = Handedness.RIGHT,
    val bumpersEnabled: Boolean = false,
    val isAi: Boolean = false,
    val aiSkill: AiSkillLevel = AiSkillLevel.NORMAL,
    val profileStats: BowlerProfileStats = BowlerProfileStats(),
    val calibration: BodyCalibration = BodyCalibration()
)

data class PlayerScorecardEntry(
    val playerName: String,
    val ballTheme: BallTheme,
    val loadout: BowlerLoadout = BowlerLoadout(),
    val handedness: Handedness = Handedness.RIGHT,
    val finalScore: Int,
    val strikes: Int,
    val spares: Int,
    val bumpersUsed: Boolean,
    val isAi: Boolean = false,
    val frames: List<FrameScore> = emptyList()
) {
    val isPerfect300: Boolean
        get() = finalScore == 300 && frames.size == 10
}

data class MatchScorecardDetail(
    val matchId: Long,
    val timestampMs: Long,
    val gameMode: GameMode,
    val frameCount: Int,
    val specialLaneId: String? = null,
    val winnerName: String,
    val winnerScore: Int,
    val players: List<PlayerScorecardEntry>
) {
    val hasPerfect300: Boolean
        get() = players.any { it.isPerfect300 } || (frameCount == 10 && winnerScore == 300)
}

data class FrameScore(
    val frameNumber: Int,
    val rolls: List<Int> = emptyList(),
    val cumulativeScore: Int? = null
)

data class PlayerMatchState(
    val id: Int,
    val name: String,
    val ballTheme: BallTheme,
    val avatar: PlayerAvatar = PlayerAvatar.STRIKER,
    val loadout: BowlerLoadout = BowlerLoadout(),
    val handedness: Handedness,
    val bumpersEnabled: Boolean,
    val usedBumpersInMatch: Boolean = bumpersEnabled,
    val isAi: Boolean = false,
    val aiSkill: AiSkillLevel = AiSkillLevel.NORMAL,
    val frames: List<FrameScore> = (1..10).map { FrameScore(it) },
    val totalScore: Int = 0,
    val strikes: Int = 0,
    val spares: Int = 0,
    val consecutiveStrikes: Int = 0,
    val consecutiveMarks: Int = 0,
    val isEliminated: Boolean = false,
    val calibration: BodyCalibration = BodyCalibration()
)

data class JointPoint(
    val x: Float,
    val y: Float,
    val confidence: Float
)

data class PoseSnapshot(
    val timestampMs: Long,
    val nose: JointPoint? = null,
    val leftEar: JointPoint? = null,
    val rightEar: JointPoint? = null,
    val leftShoulder: JointPoint? = null,
    val rightShoulder: JointPoint? = null,
    val leftElbow: JointPoint? = null,
    val rightElbow: JointPoint? = null,
    val leftWrist: JointPoint? = null,
    val rightWrist: JointPoint? = null,
    val leftHip: JointPoint? = null,
    val rightHip: JointPoint? = null,
    val leftKnee: JointPoint? = null,
    val rightKnee: JointPoint? = null,
    val leftAnkle: JointPoint? = null,
    val rightAnkle: JointPoint? = null,
    val leftIndex: JointPoint? = null,
    val rightIndex: JointPoint? = null,
    val leftPinky: JointPoint? = null,
    val rightPinky: JointPoint? = null,
    val imageAspectRatio: Float = 0.75f,
    val torsoColorRgb: Int? = null
)

enum class TrackingPhase(val badgeLabel: String) {
    NO_POSE("STEP IN VIEW"),
    AIMING("HOLD NEAR HIP"),
    READY_POSE("READY LOCKED"),
    BACKSWING("SWING READY!"),
    RELEASED("NICE ROLL!"),
    TOUCH_MODE("TOUCH MODE")
}

/**
 * Launch impulse in physical units:
 * - aimOffsetMeters: x at foul line in meters [-0.41, +0.41]
 * - launchAngleRad: horizontal yaw angle in radians (0 = straight down +Z)
 * - speedMps: ball forward speed in [4.0, 9.0] m/s (throws below 4 m/s clamped up to 4)
 * - spinNormalized: hook spin in [-1.0, +1.0]
 */
data class ThrowImpulse(
    val aimOffsetMeters: Float,
    val launchAngleRad: Float,
    val speedMps: Float,
    val spinNormalized: Float,
    val lungeBoostPercent: Int = 0
) {
    val speedMph: Float get() = speedMps * 2.23694f
}

data class MotionTrackingState(
    val phase: TrackingPhase = TrackingPhase.NO_POSE,
    val isBodyFramed: Boolean = false,
    val isFullBodyVisible: Boolean = false,
    val framingHint: String = "Stand 2–3 m away so your full body is visible",
    val pose: PoseSnapshot? = null,
    val poseConfidence: Float = 1f,
    val showLowConfidenceWarning: Boolean = false,
    val isHoldingGracePose: Boolean = false,
    val aimOffsetMeters: Float = 0f,
    val chargePower: Float = 0f,
    val spinPreview: Float = 0f,
    val readyPoseProgress: Float = 0f,
    val isLungeBoostActive: Boolean = false,
    val lastLungeBoostPercent: Int = 0,
    val lastSpeedMps: Float = 0f,
    val overheadHoldProgress: Float = 0f,
    val exitHomeHoldProgress: Float = 0f,
    val isTouchFallback: Boolean = false,
    val identityStatus: PlayerIdentityStatus = PlayerIdentityStatus.UNENROLLED,
    val identityConfidence: Float = 0f,
    val recognizedPlayerName: String? = null,
    val isWrongPlayerBlocked: Boolean = false,
    val memorizeProgress: Float = 0f
)

/**
 * Ball physical state in meters (Y up, Z toward pins: 0..19.5 m).
 */
data class BallState(
    val x: Float = 0f,
    val y: Float = 0.108f,
    val z: Float = 0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val vz: Float = 0f,
    val spin: Float = 0f,
    val rollAngleDeg: Float = 0f,
    val isRolling: Boolean = false,
    val inGutter: Boolean = false,
    val bumperFlashSide: Int = 0,
    val boostedObstacleIds: Set<Int> = emptySet(),
    val trail: List<Pair<Float, Float>> = emptyList()
)

/**
 * Pin physical state in meters (height 0.38 m, spacing 0.30 m triangle at z = 18.29 m).
 */
data class PinState(
    val number: Int,
    val x: Float,
    val z: Float,
    val vx: Float = 0f,
    val vz: Float = 0f,
    val isStanding: Boolean = true,
    val fallProgress: Float = 0f,
    val fallAngleDeg: Float = 0f,
    val wobblePhase: Float = 0f,
    val wasAlreadyDown: Boolean = false
)

data class ConfettiParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val color: Color,
    val rotation: Float
)

data class CelebrationCallout(
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val showConfetti: Boolean = false
)

enum class MatchPhase {
    READY_CHECK,
    LANE_PREVIEW,
    ACTIVE_TURN,
    ROLLING,
    REPLAYING,
    TURN_TRANSITION,
    MATCH_COMPLETE
}

data class BowlingUiState(
    val matchPhase: MatchPhase = MatchPhase.READY_CHECK,
    val matchConfig: MatchConfig = MatchConfig(),
    val players: List<PlayerMatchState> = emptyList(),
    val activePlayerIndex: Int = 0,
    val currentFrameIndex: Int = 0,
    val ballInFrame: Int = 1,
    val practiceRollsCount: Int = 0,
    val selectedSpareDrill: SpareDrillPreset = SpareDrillPreset.FULL_RACK,
    val activeSpecialLane: SpecialLaneDef? = null,
    val lanePreviewCountdownSec: Int = 0,
    val lastThrowTrail: List<Pair<Float, Float>> = emptyList(),
    val knockoutRound: Int = 1,
    val knockoutEliminatedBanner: String? = null,
    val challengeStatusText: String? = null,
    val challengeCompleted: Boolean = false,
    val ball: BallState = BallState(),
    val pins: List<PinState> = emptyList(),
    val obstacles: List<LaneObstacle> = emptyList(),
    val motion: MotionTrackingState = MotionTrackingState(),
    val celebration: CelebrationCallout? = null,
    val achievementToast: String? = null,
    val confetti: List<ConfettiParticle> = emptyList(),
    val transitionCountdownSec: Int = 0,
    val readyCountdownSec: Int = 0,
    val isReadyCountdownActive: Boolean = false,
    val isAiThinking: Boolean = false,
    val cameraFollowProgress: Float = 0f,
    val isPinDeckCloseUp: Boolean = false,
    val hasLastReplay: Boolean = false,
    val replayProgress: Float = 0f,
    val cameraShake: Float = 0f,
    val isPaused: Boolean = false,
    val matchSaved: Boolean = false,
    val lastMatchReward: MatchRewardSummary? = null
) {
    val activePlayer: PlayerMatchState?
        get() = players.getOrNull(activePlayerIndex)
}
