package com.kodersoft.games.bladeorchard

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.model.CameraLensOption
import com.kodersoft.core.model.PoseSnapshot

enum class BladeOrchardGameMode(
    val label: String,
    val subtitle: String,
    val durationSec: Int? // null = endless until 3 misses or bomb
) {
    CLASSIC(
        label = "Classic",
        subtitle = "3 misses or 1 bomb ends the run",
        durationSec = null
    ),
    ZEN(
        label = "Zen",
        subtitle = "90s pure slicing • No bombs, no misses",
        durationSec = 90
    ),
    ARCADE(
        label = "Arcade",
        subtitle = "60s frenzy • Freeze, Frenzy & 2x Bananas • Bombs -10 pts",
        durationSec = 60
    )
}

enum class BladeOrchardPlayerMode(
    val label: String,
    val subtitle: String,
    val playerCount: Int,
    val isSplitScreen: Boolean
) {
    SOLO_1P(
        label = "1P Solo",
        subtitle = "Dual-wield both hands in the dojo",
        playerCount = 1,
        isSplitScreen = false
    ),
    COOP_2P(
        label = "2P Co-op",
        subtitle = "Shared dojo • Slice together for shared score",
        playerCount = 2,
        isSplitScreen = false
    ),
    SPLIT_2P(
        label = "2P Split-Screen",
        subtitle = "Head-to-head • Left vs Right dojo",
        playerCount = 2,
        isSplitScreen = true
    )
}

enum class BladeOrchardBackdrop(
    val label: String,
    val subtitle: String
) {
    DOJO(
        label = "Wooden Dojo",
        subtitle = "Stylized katana dojo with wood planks & lantern glow"
    ),
    LIVE_AR(
        label = "Live Room AR",
        subtitle = "Mirrored room camera feed behind the fruit"
    )
}

enum class BladeOrchardPhase {
    CALIBRATING,
    COUNTDOWN,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class ProduceKind(
    val displayName: String,
    val basePoints: Int,
    val radiusSh: Float,
    val rindColor: Color,
    val fleshColor: Color,
    val juiceColor: Color,
    val isBomb: Boolean = false,
    val isSpecialBanana: Boolean = false
) {
    WATERMELON(
        displayName = "Watermelon",
        basePoints = 1,
        radiusSh = 0.068f,
        rindColor = Color(0xFF2E7D32),
        fleshColor = Color(0xFFFF3B5C),
        juiceColor = Color(0xFFFF4D6D)
    ),
    APPLE(
        displayName = "Apple",
        basePoints = 1,
        radiusSh = 0.052f,
        rindColor = Color(0xFFD32F2F),
        fleshColor = Color(0xFFFFF3E0),
        juiceColor = Color(0xFFFF5252)
    ),
    ORANGE(
        displayName = "Orange",
        basePoints = 1,
        radiusSh = 0.052f,
        rindColor = Color(0xFFFF6D00),
        fleshColor = Color(0xFFFFAB40),
        juiceColor = Color(0xFFFF9100)
    ),
    PINEAPPLE(
        displayName = "Pineapple",
        basePoints = 2,
        radiusSh = 0.064f,
        rindColor = Color(0xFFD49B00),
        fleshColor = Color(0xFFFFE57F),
        juiceColor = Color(0xFFFFD600)
    ),
    KIWI(
        displayName = "Kiwi",
        basePoints = 1,
        radiusSh = 0.046f,
        rindColor = Color(0xFF6D4C41),
        fleshColor = Color(0xFF76FF03),
        juiceColor = Color(0xFF64DD17)
    ),
    PLUM(
        displayName = "Plum",
        basePoints = 1,
        radiusSh = 0.048f,
        rindColor = Color(0xFF6A1B9A),
        fleshColor = Color(0xFFCE93D8),
        juiceColor = Color(0xFFAB47BC)
    ),
    FREEZE_BANANA(
        displayName = "Freeze Banana",
        basePoints = 3,
        radiusSh = 0.058f,
        rindColor = Color(0xFF00E5FF),
        fleshColor = Color(0xFFE0F7FA),
        juiceColor = Color(0xFF80DEEA),
        isSpecialBanana = true
    ),
    FRENZY_BANANA(
        displayName = "Frenzy Banana",
        basePoints = 3,
        radiusSh = 0.058f,
        rindColor = Color(0xFFFF3D00),
        fleshColor = Color(0xFFFFD180),
        juiceColor = Color(0xFFFF6E40),
        isSpecialBanana = true
    ),
    DOUBLE_BANANA(
        displayName = "2x Score Banana",
        basePoints = 3,
        radiusSh = 0.058f,
        rindColor = Color(0xFFFFD600),
        fleshColor = Color(0xFFFFFF8D),
        juiceColor = Color(0xFFFFEA00),
        isSpecialBanana = true
    ),
    BOMB(
        displayName = "Bomb",
        basePoints = 0,
        radiusSh = 0.058f,
        rindColor = Color(0xFF212121),
        fleshColor = Color(0xFFFF3D00),
        juiceColor = Color(0xFFFF6D00),
        isBomb = true
    )
}

/**
 * Active arcing item in normalized screen space [0..1] x [0..1].
 * [arenaSide]: 0 = full screen (1P / 2P Co-op), 1 = Left half (Split P1), 2 = Right half (Split P2).
 */
data class BladeEntity(
    val id: Long,
    val kind: ProduceKind,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val rotationDeg: Float,
    val angularVelDeg: Float,
    val arenaSide: Int = 0,
    val hasEnteredPlayableArea: Boolean = false
)

data class SlicedHalf(
    val id: Long,
    val kind: ProduceKind,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val rotationDeg: Float,
    val angularVelDeg: Float,
    val isLeftHalf: Boolean,
    val alpha: Float = 1f,
    val arenaSide: Int = 0
)

data class JuiceSplatter(
    val id: Long,
    val x: Float,
    val y: Float,
    val radiusSh: Float,
    val color: Color,
    val alpha: Float = 0.82f,
    val seed: Int = 0,
    val arenaSide: Int = 0
)

data class FloatingCallout(
    val id: Long,
    val text: String,
    val x: Float,
    val y: Float,
    val color: Color,
    val alpha: Float = 1f,
    val scale: Float = 1f,
    val arenaSide: Int = 0
)

data class BladeTrailPoint(
    val x: Float,
    val y: Float,
    val timestampMs: Long,
    val speedShPerSec: Float
)

data class BladeCursor(
    val handId: String,
    val playerIndex: Int, // 1 or 2
    val x: Float,
    val y: Float,
    val prevX: Float,
    val prevY: Float,
    val speedShPerSec: Float,
    val isActiveBlade: Boolean,
    val trail: List<BladeTrailPoint> = emptyList()
)

data class BladeOrchardSetupConfig(
    val gameMode: BladeOrchardGameMode = BladeOrchardGameMode.CLASSIC,
    val playerMode: BladeOrchardPlayerMode = BladeOrchardPlayerMode.SOLO_1P,
    val backdrop: BladeOrchardBackdrop = BladeOrchardBackdrop.DOJO,
    val player1Name: String = "Player 1",
    val player2Name: String = "Player 2"
)

data class BladeOrchardUiState(
    val setup: BladeOrchardSetupConfig = BladeOrchardSetupConfig(),
    val phase: BladeOrchardPhase = BladeOrchardPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val elapsedMatchSec: Float = 0f,
    val timeRemainingSec: Float = 0f,
    val p1Score: Int = 0,
    val p2Score: Int = 0,
    val p1Misses: Int = 0,
    val p2Misses: Int = 0,
    val p1BestCombo: Int = 0,
    val p2BestCombo: Int = 0,
    val p1FruitsSliced: Int = 0,
    val p2FruitsSliced: Int = 0,
    val bestScoreForMode: Int = 0,
    val freezeRemainingSec: Float = 0f,
    val frenzyRemainingSec: Float = 0f,
    val doubleScoreRemainingSec: Float = 0f,
    val bombFlashAlpha: Float = 0f,
    val screenShakeMagnitude: Float = 0f,
    val entities: List<BladeEntity> = emptyList(),
    val slicedHalves: List<SlicedHalf> = emptyList(),
    val splatters: List<JuiceSplatter> = emptyList(),
    val callouts: List<FloatingCallout> = emptyList(),
    val cursors: List<BladeCursor> = emptyList(),
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null,
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Step back so your shoulders & hands are visible (3s check)",
    val isFrontCamera: Boolean = false,
    val cameraLens: CameraLensOption = CameraLensOption.BACK,
    val mirrorTracking: Boolean = true,
    val touchFallbackEnabled: Boolean = false,
    val soundEnabled: Boolean = true,
    val hoveredButtonId: String? = null,
    val dwellProgress: Float = 0f,
    val overheadHoldProgress: Float = 0f,
    val exitHomeHoldProgress: Float = 0f,
    val gameOverReason: String = "",
    val winnerLabel: String = ""
) {
    val totalScore: Int
        get() = if (setup.playerMode.isSplitScreen) maxOf(p1Score, p2Score) else p1Score
}
