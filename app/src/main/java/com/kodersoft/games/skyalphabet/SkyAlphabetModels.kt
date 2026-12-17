package com.kodersoft.games.skyalphabet

import com.kodersoft.core.model.PoseSnapshot

enum class SkyAlphabetMode(val label: String, val subtitle: String) {
    LETTER_HUNT("A–Z Letter Hunt", "Flap arms to fly and pop floating target letter clouds"),
    WORD_BUILDER("3-Letter Word Builder", "Spell CVC words (CAT, DOG, SUN) in the clouds")
}

enum class SkyAlphabetPhase { CALIBRATING, COUNTDOWN, PLAYING, PAUSED, GAME_OVER }

data class LetterCloud(
    val id: Long,
    val letter: Char,
    val x: Float,
    val y: Float,
    val vx: Float
)

data class SkyAlphabetSetupConfig(
    val gameMode: SkyAlphabetMode = SkyAlphabetMode.WORD_BUILDER,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true
)

data class SkyAlphabetUiState(
    val setup: SkyAlphabetSetupConfig = SkyAlphabetSetupConfig(),
    val phase: SkyAlphabetPhase = SkyAlphabetPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val flyerX: Float = 0.5f,
    val flyerY: Float = 0.55f,
    val flyerVy: Float = 0f,
    val targetWord: String = "CAT",
    val letterProgressIndex: Int = 0,
    val score: Int = 0,
    val wordsCleared: Int = 0,
    val timeRemainingSec: Float = 60f,
    val clouds: List<LetterCloud> = emptyList(),
    val bestScore: Int = 0,
    val calloutText: String? = null,
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Hold both arms visible to flap & fly!",
    val p1Pose: PoseSnapshot? = null
)
