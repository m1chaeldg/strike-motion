package com.kodersoft.games.airslash

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.model.CameraLensOption
import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.MatchRewardSummary
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint

enum class AirSlashPlayMode(val label: String, val subtitle: String) {
    SLASH("Slash Mode", "3D highway — slice directional notes with fast swings"),
    CATCH("Catch Mode", "2D plane — place & trace hands on shrinking timing rings")
}

enum class AirSlashDifficulty(
    val label: String,
    val levelRange: String,
    val speedScale: Float,
    val densityStep: Int
) {
    EASY("Easy", "Lv. 1–3", 0.85f, 2),
    NORMAL("Normal", "Lv. 4–6", 1.0f, 1),
    HARD("Hard", "Lv. 7–10", 1.2f, 1)
}

enum class AirSlashStageTheme(
    val label: String,
    val subtitle: String,
    val bgTop: Color,
    val bgBottom: Color,
    val accent: Color
) {
    NEON_CYBER(
        "Neon Cyber",
        "Electric cyan & magenta highway",
        Color(0xFF0A0E24),
        Color(0xFF170B3B),
        ArcadeAqua
    ),
    STARLIGHT_ARENA(
        "Starlight Arena",
        "Golden stage spotlights & virtual crowd",
        Color(0xFF0D1B2A),
        Color(0xFF1B263B),
        ArcadeGold
    ),
    SOLAR_PULSE(
        "Solar Pulse",
        "High-energy coral & mint synthwave",
        Color(0xFF1F0B1B),
        Color(0xFF2D142C),
        ArcadeCoral
    )
}

enum class AirSlashNoteType(val label: String) {
    DIRECTIONAL_SLASH("Slash"),
    CROSS_SLASH("Cross-Slash"),
    CATCH_TAP("Catch"),
    SUSTAIN_SLIDE("Sustain"),
    WHEEL_SPIRAL("Wheel"),
    BIG_STAR_DRUM("Drum"),
    OBSTACLE_WALL("Wall")
}

enum class AirSlashHand {
    LEFT,
    RIGHT,
    BOTH
}

enum class AirSlashWallZone(val label: String) {
    LEFT_HALF("DODGE RIGHT"),
    RIGHT_HALF("DODGE LEFT"),
    TOP_BAR("DUCK!")
}

enum class AirSlashJudgment(
    val label: String,
    val weight: Float,
    val color: Color
) {
    PERFECT("PERFECT", 1.0f, ArcadeGold),
    GREAT("GREAT", 0.7f, ArcadeAqua),
    GOOD("GOOD", 0.4f, ArcadeMint),
    MISS("MISS", 0f, ArcadeCoral)
}

enum class AirSlashRank(val label: String, val minAccuracy: Float, val color: Color) {
    S_PLUS("S+", 98f, ArcadeGold),
    S("S", 95f, ArcadeAqua),
    A("A", 85f, ArcadeMint),
    B("B", 75f, ArcadeBerry),
    C("C", 0f, ArcadeCoral)
}

enum class AirSlashMatchPhase {
    CALIBRATING,
    COUNTDOWN,
    PLAYING,
    PAUSED,
    RESULTS
}

data class AirSlashTempoChange(
    val beat: Float,
    val bpm: Float
)

data class AirSlashBeatNote(
    val id: Long,
    val beat: Float,
    val type: AirSlashNoteType,
    val hand: AirSlashHand = AirSlashHand.RIGHT,
    val posX: Float = 0.5f,          // Normalized [0, 1] within calibrated 4x3 grid / 2D plane
    val posY: Float = 0.5f,
    val dirDeg: Float = 270f,        // 0 = East, 90 = South, 180 = West, 270 = North
    val durationBeats: Float = 0f,
    val wallZone: AirSlashWallZone = AirSlashWallZone.LEFT_HALF,
    val endPosX: Float = posX,
    val endPosY: Float = posY
)

data class AirSlashSongTrack(
    val id: String,
    val title: String,
    val artist: String,
    val bpm: Float,
    val offsetMs: Int,
    val durationSec: Float,
    val difficultyLevel: Int,
    val synthPreset: Int,
    val tempoChanges: List<AirSlashTempoChange> = emptyList(),
    val slashNotes: List<AirSlashBeatNote> = emptyList(),
    val catchNotes: List<AirSlashBeatNote> = emptyList()
)

data class AirSlashNoteRuntime(
    val note: AirSlashBeatNote,
    val hitTimeSec: Float,
    val endTimeSec: Float,
    val resolved: Boolean = false,
    val judgment: AirSlashJudgment? = null,
    val sustainActive: Boolean = false,
    val sustainProgress: Float = 0f,
    val sustainLastOverlapMs: Long = 0L,
    val wheelAccumDeg: Float = 0f,
    val wheelPrevAngleDeg: Float? = null,
    val drumReversals: Int = 0,
    val drumPrevVySign: Int = 0,
    val wallHit: Boolean = false
)

data class AirSlashBodyCalibration(
    val isCalibrated: Boolean = false,
    val progress: Float = 0f,
    val shoulderWidthNorm: Float = 0.24f,
    val chestCenterX: Float = 0.5f,
    val chestCenterY: Float = 0.44f,
    val armReachNorm: Float = 0.34f,
    val hintText: String = "Stand in view with arms relaxed for 2 seconds"
)

data class AirSlashFloatingFeedback(
    val id: Long,
    val text: String,
    val subText: String = "",
    val x: Float,
    val y: Float,
    val color: Color,
    val ageSec: Float = 0f
)

data class AirSlashPlayerState(
    val playerIndex: Int = 0,
    val playerName: String = "Player 1",
    val score: Int = 0,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val multiplier: Int = 1,
    val perfectCount: Int = 0,
    val greatCount: Int = 0,
    val goodCount: Int = 0,
    val missCount: Int = 0,
    val caloriesBurned: Float = 0f,
    val calibration: AirSlashBodyCalibration = AirSlashBodyCalibration(),
    val leftWristNorm: JointPoint? = null,
    val rightWristNorm: JointPoint? = null,
    val leftWristPrevNorm: JointPoint? = null,
    val rightWristPrevNorm: JointPoint? = null,
    val leftWristSpeedSw: Float = 0f,
    val rightWristSpeedSw: Float = 0f,
    val headBoxCenter: JointPoint? = null,
    val notes: List<AirSlashNoteRuntime> = emptyList(),
    val feedbacks: List<AirSlashFloatingFeedback> = emptyList()
) {
    val totalJudged: Int get() = perfectCount + greatCount + goodCount + missCount

    val accuracyPercent: Float
        get() {
            if (totalJudged == 0) return 100f
            val weighted = perfectCount * 1.0f + greatCount * 0.7f + goodCount * 0.4f
            return (weighted / totalJudged * 100f).coerceIn(0f, 100f)
        }

    val rank: AirSlashRank
        get() {
            val acc = accuracyPercent
            return when {
                missCount == 0 && greatCount == 0 && goodCount == 0 && perfectCount > 0 -> AirSlashRank.S_PLUS
                acc >= 98f -> AirSlashRank.S_PLUS
                acc >= 95f -> AirSlashRank.S
                acc >= 85f -> AirSlashRank.A
                acc >= 75f -> AirSlashRank.B
                else -> AirSlashRank.C
            }
        }
}

data class AirSlashSetupConfig(
    val selectedTrackId: String = "neon_overdrive",
    val playMode: AirSlashPlayMode = AirSlashPlayMode.SLASH,
    val difficulty: AirSlashDifficulty = AirSlashDifficulty.NORMAL,
    val playerCount: Int = 1,
    val player1Name: String = "Player 1",
    val player2Name: String = "Player 2",
    val noteSpeedMultiplier: Float = 1.0f,      // 0.6x .. 3.0x
    val noteDistanceMultiplier: Float = 1.0f,   // 0.4x .. 1.4x
    val avOffsetMs: Int = 0,                    // -150 .. +150 ms
    val stageTheme: AirSlashStageTheme = AirSlashStageTheme.NEON_CYBER,
    val stageLightsAndCrowd: Boolean = true,
    val highContrastNotes: Boolean = false,
    val showCalorieCounter: Boolean = true
)

data class AirSlashUiState(
    val setup: AirSlashSetupConfig = AirSlashSetupConfig(),
    val availableTracks: List<AirSlashSongTrack> = emptyList(),
    val activeTrack: AirSlashSongTrack? = null,
    val matchPhase: AirSlashMatchPhase = AirSlashMatchPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val songTimeSec: Float = 0f,
    val songDurationSec: Float = 60f,
    val p1: AirSlashPlayerState = AirSlashPlayerState(playerIndex = 0, playerName = "Player 1"),
    val p2: AirSlashPlayerState? = null,
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null,
    val cameraLens: CameraLensOption = CameraLensOption.FRONT,
    val mirrorTracking: Boolean = true,
    val soundEnabled: Boolean = true,
    val arenaAspectRatio: Float = 16f / 9f,
    val cameraError: String? = null,
    val hoveredMenuId: String? = null,
    val menuHoverProgress: Float = 0f,
    val lastMatchReward: MatchRewardSummary? = null
)
