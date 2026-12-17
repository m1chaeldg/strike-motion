package com.kodersoft.games.jumptrivia

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kodersoft.core.audio.ArcadeSoundEngine
import com.kodersoft.core.data.SettingsRepository
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.PostGameGestureTracker
import com.kodersoft.games.registry.GameId
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class JumpTriviaViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = JumpTriviaGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    private val _uiState = MutableStateFlow(JumpTriviaUiState())
    val uiState: StateFlow<JumpTriviaUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var questionBank: List<TriviaQuestion> = emptyList()

    fun updateSetup(transform: (JumpTriviaSetupConfig) -> JumpTriviaSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        val setup = _uiState.value.setup
        questionBank = JumpTriviaPhysics.questionsForMode(setup.gameMode).take(setup.gameMode.questionCount)
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.JUMP_TRIVIA, setup.gameMode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) JumpTriviaPhase.COUNTDOWN else JumpTriviaPhase.CALIBRATING,
                    countdownSec = 3,
                    score = 0,
                    streak = 0,
                    correctCount = 0,
                    questionIndex = 0,
                    totalQuestions = questionBank.size,
                    currentQuestion = questionBank.first(),
                    selectedZone = 0,
                    buzzedIn = false,
                    timeRemainingSec = setup.gameMode.secondsPerQuestion,
                    bestScore = best,
                    calloutText = null,
                    calibrationProgress = if (skipCalibration) 1f else 0f
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == JumpTriviaPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == JumpTriviaPhase.PLAYING) _uiState.update { it.copy(phase = JumpTriviaPhase.PAUSED) }
        else if (current == JumpTriviaPhase.PAUSED) _uiState.update { it.copy(phase = JumpTriviaPhase.PLAYING) }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun onTouchAnswerZone(zone: Int) {
        if (_uiState.value.phase != JumpTriviaPhase.PLAYING) return
        _uiState.update { it.copy(selectedZone = zone.coerceIn(0, 3)) }
        lockAnswer(zone.coerceIn(0, 3))
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val nowMs = System.currentTimeMillis()
        val state = _uiState.value
        _uiState.update { it.copy(p1Pose = pose) }

        when (state.phase) {
            JumpTriviaPhase.CALIBRATING -> {
                val res = gestureProcessor.updateCalibration(pose, nowMs)
                _uiState.update { it.copy(calibrationProgress = res.progress, calibrationHint = res.hint) }
                if (res.completed) beginCountdown()
            }
            JumpTriviaPhase.PLAYING -> {
                val input = gestureProcessor.processInput(pose, nowMs) ?: return
                _uiState.update { it.copy(selectedZone = input.selectedZone) }
                if (input.jumpBuzzTriggered) lockAnswer(input.selectedZone)
            }
            JumpTriviaPhase.GAME_OVER -> {
                if (state.setup.handsFreeMenuNav) {
                    val post = postGameTracker.update(pose, nowMs, allowOverhead = true, allowExitHome = true, handsFreeMode = true)
                    if (post.overheadConfirmed) startNewMatch(skipCalibration = true)
                    else if (post.exitHomeConfirmed) {
                        stopGameLoop()
                        _exitHomeEvents.tryEmit(Unit)
                    }
                }
            }
            else -> Unit
        }
    }

    private fun lockAnswer(zone: Int) {
        val s = _uiState.value
        if (s.phase != JumpTriviaPhase.PLAYING) return
        val isCorrect = zone == s.currentQuestion.correctIndex
        val nextStreak = if (isCorrect) s.streak + 1 else 0
        val isFinal = s.questionIndex == s.totalQuestions - 1
        val pts = JumpTriviaPhysics.scoreAnswer(isCorrect, nextStreak, isFinal, s.timeRemainingSec)
        val nextScore = s.score + pts
        val nextCorrect = s.correctCount + if (isCorrect) 1 else 0
        if (s.setup.soundEnabled) {
            if (isCorrect) soundEngine.playStrikeFanfare() else soundEngine.playGutterWhomp()
        }
        advanceQuestion(
            score = nextScore,
            streak = nextStreak,
            correctCount = nextCorrect,
            callout = if (isCorrect) "CORRECT! +$pts" else "WRONG! (${s.currentQuestion.options[s.currentQuestion.correctIndex]})"
        )
    }

    private fun advanceQuestion(score: Int, streak: Int, correctCount: Int, callout: String) {
        val s = _uiState.value
        val nextIndex = s.questionIndex + 1
        if (nextIndex >= questionBank.size) {
            val best = maxOf(s.bestScore, score)
            _uiState.update {
                it.copy(
                    phase = JumpTriviaPhase.GAME_OVER,
                    score = score,
                    streak = streak,
                    correctCount = correctCount,
                    bestScore = best,
                    calloutText = callout
                )
            }
            if (s.setup.soundEnabled) soundEngine.playCourtMatchVictory()
            viewModelScope.launch {
                settingsRepository.updateGameBestScore(GameId.JUMP_TRIVIA, s.setup.gameMode.name, score)
            }
        } else {
            _uiState.update {
                it.copy(
                    score = score,
                    streak = streak,
                    correctCount = correctCount,
                    questionIndex = nextIndex,
                    currentQuestion = questionBank[nextIndex],
                    timeRemainingSec = s.setup.gameMode.secondsPerQuestion,
                    calloutText = callout
                )
            }
        }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        _uiState.update { it.copy(phase = JumpTriviaPhase.COUNTDOWN, countdownSec = 3) }
        countdownJob = viewModelScope.launch {
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec == 1)
                delay(850L)
            }
            _uiState.update { it.copy(phase = JumpTriviaPhase.PLAYING, calloutText = "STEP & JUMP TO BUZZ!") }
            startLoop()
        }
    }

    private fun startLoop() {
        if (loopJob?.isActive == true) return
        loopJob = viewModelScope.launch {
            while (isActive) {
                delay(50L)
                val s = _uiState.value
                if (s.phase != JumpTriviaPhase.PLAYING) continue
                val nextTime = (s.timeRemainingSec - 0.05f).coerceAtLeast(0f)
                if (nextTime <= 0f) {
                    lockAnswer(s.selectedZone)
                } else {
                    _uiState.update { it.copy(timeRemainingSec = nextTime) }
                }
            }
        }
    }

    fun stopGameLoop() {
        loopJob?.cancel(); loopJob = null
        countdownJob?.cancel(); countdownJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        soundEngine.release()
    }
}
