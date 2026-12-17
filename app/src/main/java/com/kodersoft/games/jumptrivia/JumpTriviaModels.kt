package com.kodersoft.games.jumptrivia

import com.kodersoft.core.model.PoseSnapshot

enum class JumpTriviaMode(val label: String, val subtitle: String, val questionCount: Int, val secondsPerQuestion: Float) {
    FAMILY_TRIVIA("Family Trivia", "10 classic questions with double-point final round", 10, 10f),
    KIDS_EDITION("Kids Edition", "8 fun science, animal & space questions", 8, 12f),
    LIGHTNING_ROUND("Lightning Round", "12 rapid-fire 6-second trivia sprints", 12, 6f)
}

enum class JumpTriviaPhase { CALIBRATING, COUNTDOWN, PLAYING, PAUSED, GAME_OVER }

data class TriviaQuestion(
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int
)

data class JumpTriviaSetupConfig(
    val gameMode: JumpTriviaMode = JumpTriviaMode.FAMILY_TRIVIA,
    val handsFreeMenuNav: Boolean = true,
    val soundEnabled: Boolean = true
)

data class JumpTriviaUiState(
    val setup: JumpTriviaSetupConfig = JumpTriviaSetupConfig(),
    val phase: JumpTriviaPhase = JumpTriviaPhase.CALIBRATING,
    val countdownSec: Int = 3,
    val score: Int = 0,
    val streak: Int = 0,
    val correctCount: Int = 0,
    val questionIndex: Int = 0,
    val totalQuestions: Int = 10,
    val currentQuestion: TriviaQuestion = TriviaQuestion("Loading...", listOf("A", "B", "C", "D"), 0),
    val selectedZone: Int = 0,
    val buzzedIn: Boolean = false,
    val timeRemainingSec: Float = 10f,
    val bestScore: Int = 0,
    val calloutText: String? = null,
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Stand in view with shoulders & hips visible",
    val p1Pose: PoseSnapshot? = null
)
