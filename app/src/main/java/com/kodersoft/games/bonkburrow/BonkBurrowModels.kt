package com.kodersoft.games.bonkburrow

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.model.PoseSnapshot

enum class BonkBurrowGameMode(
    val label: String,
    val subtitle: String,
    val durationSec: Int?
) {
    SCORE_ATTACK_60S(
        label = "60s Score Attack",
        subtitle = "Smack as many critters as possible in 60 seconds",
        durationSec = 60
    ),
    ENDLESS_SURVIVAL(
        label = "Endless Survival",
        subtitle = "Miss 5 normal/golden critters and the burrow closes",
        durationSec = null
    ),
    COMPETITIVE_2P(
        label = "2P Competitive",
        subtitle = "60s head-to-head • Left vs Right burrow showdown",
        durationSec = 60
    )
}

enum class BonkBurrowGridSize(
    val label: String,
    val cols: Int,
    val rows: Int
) {
    GRID_3X3("3×3 Classic", cols = 3, rows = 3),
    GRID_4X3("4×3 Wide", cols = 4, rows = 3)
}

enum class BonkBurrowBackdrop(
    val label: String,
    val subtitle: String
) {
    MEADOW_BURROW("Sunny Burrow", "Stylized cartoon meadow with wooden mallets"),
    LIVE_AR("Live Room AR", "Mirrored room camera feed behind the burrows")
}

enum class BonkBurrowPhase {
    CALIBRATING,
    COUNTDOWN,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class CritterType(
    val label: String,
    val basePoints: Int,
    val furColor: Color,
    val bellyColor: Color
) {
    NORMAL("Mole", 10, Color(0xFF8D5524), Color(0xFFF1C27D)),
    GOLDEN("Golden Mole", 20, Color(0xFFFFC107), Color(0xFFFFF59D)),
    SPIKED("Spiked Helmet", -10, Color(0xFF455A64), Color(0xFFCFD8DC))
}

enum class HoleCritterState {
    EMPTY,
    RISING,
    EXPOSED,
    BONKED,
    RETREATING
}

data class BurrowHole(
    val id: Int,
    val ownerSlot: Int, // 0 = shared/P1, 1 = P2
    val row: Int,
    val col: Int,
    val x: Float,
    val y: Float,
    val state: HoleCritterState = HoleCritterState.EMPTY,
    val critterType: CritterType = CritterType.NORMAL,
    val stateElapsedSec: Float = 0f,
    val exposedDurationSec: Float = 1.4f,
    val popProgress: Float = 0f // 0f = hidden, 1f = fully exposed
)

data class MalletCursor(
    val id: String,
    val ownerSlot: Int,
    val x: Float,
    val y: Float,
    val radiusSh: Float = 0.06f,
    val swingCooldownSec: Float = 0f,
    val active: Boolean = false
)

data class ComicBonkBurst(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val ageSec: Float = 0f,
    val maxAgeSec: Float = 0.55f
)

data class BonkBurrowSetupConfig(
    val gameMode: BonkBurrowGameMode = BonkBurrowGameMode.SCORE_ATTACK_60S,
    val gridSize: BonkBurrowGridSize = BonkBurrowGridSize.GRID_3X3,
    val backdrop: BonkBurrowBackdrop = BonkBurrowBackdrop.MEADOW_BURROW,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true,
    val player1Name: String = "Player 1",
    val player2Name: String = "Player 2"
)

data class BonkBurrowUiState(
    val setup: BonkBurrowSetupConfig = BonkBurrowSetupConfig(),
    val phase: BonkBurrowPhase = BonkBurrowPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val elapsedSec: Float = 0f,
    val timeRemainingSec: Float = 60f,
    val p1Score: Int = 0,
    val p2Score: Int = 0,
    val p1Combo: Int = 0,
    val p2Combo: Int = 0,
    val p1BestCombo: Int = 0,
    val p2BestCombo: Int = 0,
    val p1Bonks: Int = 0,
    val p2Bonks: Int = 0,
    val misses: Int = 0,
    val maxMisses: Int = 5,
    val bestScore: Int = 0,
    val holes: List<BurrowHole> = emptyList(),
    val mallets: List<MalletCursor> = emptyList(),
    val bursts: List<ComicBonkBurst> = emptyList(),
    val screenShake: Float = 0f,
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Stand back so both wrists are clearly visible",
    val dwellTargetId: String? = null,
    val dwellProgress: Float = 0f,
    val p1Pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null,
    val aspectRatio: Float = 16f / 9f,
    val bannerText: String? = null
)
