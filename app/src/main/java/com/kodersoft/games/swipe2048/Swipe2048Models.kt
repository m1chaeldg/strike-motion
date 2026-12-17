package com.kodersoft.games.swipe2048

import com.kodersoft.core.model.PoseSnapshot

enum class Swipe2048Mode(val label: String, val subtitle: String) {
    CLASSIC("Classic 4x4", "Slide and merge tiles to reach 2048+"),
    SPEED_2048("Speed 2048 (3-Min)", "Score as high as possible before the 3-minute clock expires"),
    ZEN("Zen Mode", "Relaxed endless sliding puzzle with undo")
}

enum class Swipe2048Phase { CALIBRATING, COUNTDOWN, PLAYING, PAUSED, GAME_OVER }

enum class SwipeDirection { UP, DOWN, LEFT, RIGHT }

data class Swipe2048SetupConfig(
    val gameMode: Swipe2048Mode = Swipe2048Mode.CLASSIC,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true
)

data class Swipe2048UiState(
    val setup: Swipe2048SetupConfig = Swipe2048SetupConfig(),
    val phase: Swipe2048Phase = Swipe2048Phase.CALIBRATING,
    val countdownSec: Int = 3,
    val grid: List<Int> = List(16) { 0 },
    val previousGrid: List<Int>? = null,
    val previousScore: Int = 0,
    val score: Int = 0,
    val maxTile: Int = 2,
    val timeRemainingSec: Float = 180f,
    val lastDirection: SwipeDirection? = null,
    val bestScore: Int = 0,
    val calloutText: String? = null,
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Hold dominant wrist in center frame",
    val p1Pose: PoseSnapshot? = null
)
