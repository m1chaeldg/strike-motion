package com.kodersoft.model

import androidx.compose.ui.graphics.Color
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeAquaDark
import com.kodersoft.ui.theme.ArcadeBerry
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeCoralDark
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.ArcadeGoldDark
import com.kodersoft.ui.theme.ArcadeMint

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

enum class BallTheme(
    val displayName: String,
    val primaryColor: Color,
    val accentColor: Color,
    val highlightColor: Color
) {
    CORAL_SWIRL(
        displayName = "Coral Blast",
        primaryColor = ArcadeCoral,
        accentColor = ArcadeCoralDark,
        highlightColor = Color(0xFFFFB29E)
    ),
    AQUA_WAVE(
        displayName = "Aqua Surge",
        primaryColor = ArcadeAqua,
        accentColor = ArcadeAquaDark,
        highlightColor = Color(0xFF9AF2FF)
    ),
    SOLAR_GOLD(
        displayName = "Solar Spin",
        primaryColor = ArcadeGold,
        accentColor = ArcadeGoldDark,
        highlightColor = Color(0xFFFFE79A)
    ),
    BERRY_POP(
        displayName = "Berry Zing",
        primaryColor = ArcadeBerry,
        accentColor = Color(0xFF9C1F68),
        highlightColor = Color(0xFFFF9BD5)
    ),
    MINT_TURBO(
        displayName = "Mint Turbo",
        primaryColor = ArcadeMint,
        accentColor = Color(0xFF0A8F5E),
        highlightColor = Color(0xFF94F5D2)
    )
}

data class AppSettings(
    val cameraLens: CameraLensOption = CameraLensOption.BACK,
    val mirrorTracking: Boolean = true,
    val screenOrientation: ScreenOrientationOption = ScreenOrientationOption.AUTO,
    val handsFreeMode: Boolean = true,
    val swingSensitivity: Float = 1.0f,
    val spinSensitivity: Float = 1.0f,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
)

data class PlayerSetupDraft(
    val id: Int,
    val name: String,
    val ballTheme: BallTheme,
    val handedness: Handedness = Handedness.RIGHT,
    val bumpersEnabled: Boolean = false
)

data class FrameScore(
    val frameNumber: Int,
    val rolls: List<Int> = emptyList(),
    val cumulativeScore: Int? = null
)

data class PlayerMatchState(
    val id: Int,
    val name: String,
    val ballTheme: BallTheme,
    val handedness: Handedness,
    val bumpersEnabled: Boolean,
    val frames: List<FrameScore> = (1..10).map { FrameScore(it) },
    val totalScore: Int = 0,
    val strikes: Int = 0,
    val spares: Int = 0,
    val consecutiveStrikes: Int = 0
)

data class JointPoint(
    val x: Float,
    val y: Float,
    val confidence: Float
)

data class PoseSnapshot(
    val timestampMs: Long,
    val nose: JointPoint? = null,
    val leftShoulder: JointPoint? = null,
    val rightShoulder: JointPoint? = null,
    val leftElbow: JointPoint? = null,
    val rightElbow: JointPoint? = null,
    val leftWrist: JointPoint? = null,
    val rightWrist: JointPoint? = null,
    val leftHip: JointPoint? = null,
    val rightHip: JointPoint? = null,
    val leftIndex: JointPoint? = null,
    val rightIndex: JointPoint? = null,
    val leftPinky: JointPoint? = null,
    val rightPinky: JointPoint? = null
)

enum class TrackingPhase(val badgeLabel: String) {
    NO_POSE("STEP IN VIEW"),
    AIMING("AIM & SWING"),
    BACKSWING("SWING READY!"),
    RELEASED("NICE ROLL!"),
    TOUCH_MODE("TOUCH MODE")
}

data class ThrowImpulse(
    val aimOffset: Float,
    val launchAngleRad: Float,
    val speedMph: Float,
    val spinNormalized: Float
)

data class MotionTrackingState(
    val phase: TrackingPhase = TrackingPhase.NO_POSE,
    val isBodyFramed: Boolean = false,
    val framingHint: String = "Stand 6-8 ft away so your throwing arm is visible",
    val pose: PoseSnapshot? = null,
    val aimOffset: Float = 0f,
    val chargePower: Float = 0f,
    val spinPreview: Float = 0f,
    val lastSpeedMph: Float = 0f,
    val overheadHoldProgress: Float = 0f,
    val isTouchFallback: Boolean = false
)

data class BallState(
    val x: Float = 0f,
    val z: Float = 0f,
    val vx: Float = 0f,
    val vz: Float = 0f,
    val spin: Float = 0f,
    val rollAngleDeg: Float = 0f,
    val isRolling: Boolean = false,
    val inGutter: Boolean = false,
    val bumperFlashSide: Int = 0,
    val trail: List<Pair<Float, Float>> = emptyList()
)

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
    ACTIVE_TURN,
    ROLLING,
    TURN_TRANSITION,
    MATCH_COMPLETE
}

data class BowlingUiState(
    val matchPhase: MatchPhase = MatchPhase.READY_CHECK,
    val players: List<PlayerMatchState> = emptyList(),
    val activePlayerIndex: Int = 0,
    val currentFrameIndex: Int = 0,
    val ballInFrame: Int = 1,
    val ball: BallState = BallState(),
    val pins: List<PinState> = emptyList(),
    val motion: MotionTrackingState = MotionTrackingState(),
    val celebration: CelebrationCallout? = null,
    val confetti: List<ConfettiParticle> = emptyList(),
    val transitionCountdownSec: Int = 0,
    val cameraShake: Float = 0f,
    val isPaused: Boolean = false,
    val matchSaved: Boolean = false
) {
    val activePlayer: PlayerMatchState?
        get() = players.getOrNull(activePlayerIndex)
}
