package com.kodersoft.games.posemimic

import com.kodersoft.core.model.PoseSnapshot

enum class PoseMimicMode(val label: String, val subtitle: String) {
    CLASSIC_WALL("Classic Wall", "Clear incoming silhouette walls before 3 misses"),
    POSE_BLITZ("60s Pose Blitz", "Match as many poses as you can in 60 seconds"),
    MIRROR_DUEL_2P("2P Mirror Duel", "Head-to-head pose matching showdown on TV")
}

enum class PoseMimicPhase { CALIBRATING, COUNTDOWN, PLAYING, PAUSED, GAME_OVER }

data class TargetLimbVectors(
    val name: String,
    val leftArmDx: Float,
    val leftArmDy: Float,
    val rightArmDx: Float,
    val rightArmDy: Float
)

data class PoseMimicSetupConfig(
    val gameMode: PoseMimicMode = PoseMimicMode.CLASSIC_WALL,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true
)

data class PoseMimicUiState(
    val setup: PoseMimicSetupConfig = PoseMimicSetupConfig(),
    val phase: PoseMimicPhase = PoseMimicPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val score: Int = 0,
    val p2Score: Int = 0,
    val clearedCount: Int = 0,
    val misses: Int = 0,
    val maxMisses: Int = 3,
    val timeRemainingSec: Float = 60f,
    val poseTimerSec: Float = 6f,
    val poseMaxTimerSec: Float = 6f,
    val targetPose: TargetLimbVectors = TargetLimbVectors("T-Pose", -1f, 0f, 1f, 0f),
    val matchRatio: Float = 0f,
    val holdProgressSec: Float = 0f,
    val bestScore: Int = 0,
    val calloutText: String? = null,
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Stand in view with both shoulders & wrists visible",
    val p1Pose: PoseSnapshot? = null
)
