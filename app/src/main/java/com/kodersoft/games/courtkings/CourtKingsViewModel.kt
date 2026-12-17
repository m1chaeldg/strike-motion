package com.kodersoft.games.courtkings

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
import kotlin.random.Random

class CourtKingsViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val p1Processor = CourtKingsGestureProcessor()
    private val p2Processor = CourtKingsGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettings()
    )

    private val _uiState = MutableStateFlow(CourtKingsUiState())
    val uiState: StateFlow<CourtKingsUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null

    fun updateSetup(transform: (CourtKingsSetupConfig) -> CourtKingsSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopLoop()
        p1Processor.reset()
        p2Processor.reset()
        postGameTracker.reset()
        val setup = _uiState.value.setup
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.COURT_KINGS, setup.mode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) CourtKingsPhase.COUNTDOWN else CourtKingsPhase.CALIBRATING,
                    countdownSec = 3,
                    calibrationProgress = if (skipCalibration) 1f else 0f,
                    timeRemainingSec = 120f,
                    shotClockSec = 24f,
                    possessionIndex = 0,
                    p1X = 0.45f,
                    p2X = 0.55f,
                    p1Score = 0,
                    p2Score = 0,
                    p1Heat = 0f,
                    p2Heat = 0f,
                    ankleBrokenTimer = 0f,
                    ladderTier = 1,
                    bestScore = best,
                    ballArc = BallArcState(),
                    calloutText = null
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == CourtKingsPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == CourtKingsPhase.PLAYING) {
            _uiState.update { it.copy(phase = CourtKingsPhase.PAUSED) }
        } else if (current == CourtKingsPhase.PAUSED) {
            _uiState.update { it.copy(phase = CourtKingsPhase.PLAYING) }
        }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun onTouchAction(normX: Float, normY: Float) {
        val state = _uiState.value
        if (state.phase != CourtKingsPhase.PLAYING) return
        val playerIndex = if (state.setup.mode.isTwoPlayer && normY < 0.42f) 1 else 0
        _uiState.update {
            if (playerIndex == 0) it.copy(p1X = normX.coerceIn(0.18f, 0.82f))
            else it.copy(p2X = normX.coerceIn(0.18f, 0.82f))
        }
        if (state.possessionIndex == playerIndex && !state.ballArc.active) {
            if (normY < 0.56f) {
                triggerShot(playerIndex)
            } else {
                triggerDribbleOrCrossover(playerIndex, isCrossover = kotlin.math.abs(normX - state.p1X) > 0.14f)
            }
        } else if (state.possessionIndex != playerIndex) {
            _uiState.update {
                if (playerIndex == 0) it.copy(p1Contesting = true) else it.copy(p2Contesting = true)
            }
        }
    }

    fun onPoseFrame(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot? = null) {
        val state = _uiState.value
        _uiState.update { it.copy(p1Pose = p1Pose, p2Pose = p2Pose) }
        if (state.phase == CourtKingsPhase.CALIBRATING && p1Pose != null) {
            val ready = (p1Pose.rightWrist?.confidence ?: 0f) > 0.65f ||
                (p1Pose.leftWrist?.confidence ?: 0f) > 0.65f
            if (ready) {
                val nextProg = (state.calibrationProgress + 0.035f).coerceAtMost(1f)
                _uiState.update { it.copy(calibrationProgress = nextProg) }
                if (nextProg >= 1f) beginCountdown()
            }
            return
        }
        if (state.phase == CourtKingsPhase.GAME_OVER && state.setup.handsFreeMenuNav) {
            val res = postGameTracker.update(p1Pose, System.currentTimeMillis())
            if (res.replayTriggered) startNewMatch(skipCalibration = true)
            else if (res.exitTriggered) _exitHomeEvents.tryEmit(Unit)
            return
        }
        if (state.phase != CourtKingsPhase.PLAYING) return

        p1Processor.processPose(p1Pose)?.let { act -> applyPoseAction(0, act) }
        if (state.setup.mode.isTwoPlayer && p2Pose != null) {
            p2Processor.processPose(p2Pose)?.let { act -> applyPoseAction(1, act) }
        }
    }

    private fun applyPoseAction(playerIndex: Int, act: CourtKingsPoseAction) {
        _uiState.update {
            if (playerIndex == 0) it.copy(p1X = act.playerX, p1Contesting = act.contesting)
            else it.copy(p2X = act.playerX, p2Contesting = act.contesting)
        }
        val state = _uiState.value
        if (state.possessionIndex == playerIndex && !state.ballArc.active) {
            when {
                act.shotTriggered -> triggerShot(playerIndex)
                act.crossover -> triggerDribbleOrCrossover(playerIndex, isCrossover = true)
                act.dribbled -> triggerDribbleOrCrossover(playerIndex, isCrossover = false)
            }
        }
    }

    private fun triggerDribbleOrCrossover(playerIndex: Int, isCrossover: Boolean) {
        val state = _uiState.value
        if (state.setup.soundEnabled) soundEngine.playPaddleHit()
        _uiState.update {
            if (playerIndex == 0) {
                it.copy(
                    p1Heat = (it.p1Heat + if (isCrossover) 0.35f else 0.16f).coerceAtMost(1f),
                    ankleBrokenTimer = if (isCrossover) 1.6f else it.ankleBrokenTimer,
                    calloutText = if (isCrossover) "ANKLE BREAKER!" else it.calloutText
                )
            } else {
                it.copy(
                    p2Heat = (it.p2Heat + if (isCrossover) 0.35f else 0.16f).coerceAtMost(1f),
                    ankleBrokenTimer = if (isCrossover) 1.6f else it.ankleBrokenTimer,
                    calloutText = if (isCrossover) "CROSSOVER!" else it.calloutText
                )
            }
        }
    }

    private fun triggerShot(playerIndex: Int) {
        val state = _uiState.value
        val shooterX = if (playerIndex == 0) state.p1X else state.p2X
        val heat = if (playerIndex == 0) state.p1Heat else state.p2Heat
        val defX = if (playerIndex == 0) state.p2X else state.p1X
        val defContest = if (playerIndex == 0) state.p2Contesting else state.p1Contesting
        val arc = CourtKingsPhysics.attemptShot(state, playerIndex, shooterX, heat, defX, defContest, random)
        if (state.setup.soundEnabled) soundEngine.playSwipe()
        _uiState.update {
            it.copy(
                ballArc = arc,
                p1Heat = if (playerIndex == 0) 0f else it.p1Heat,
                p2Heat = if (playerIndex == 1) 0f else it.p2Heat,
                calloutText = if (arc.pointsValue == 3) "DEEP THREE!" else "JUMPER!"
            )
        }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(phase = CourtKingsPhase.COUNTDOWN, countdownSec = 3) }
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick()
                delay(700L)
            }
            _uiState.update { it.copy(phase = CourtKingsPhase.PLAYING, calloutText = "CHECK BALL!") }
            if (_uiState.value.setup.soundEnabled) soundEngine.playGo()
            startLoop()
        }
    }

    private fun startLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            val dt = 0.016f
            while (isActive) {
                delay(16L)
                val state = _uiState.value
                if (state.phase != CourtKingsPhase.PLAYING) continue

                val (stepped, result) = CourtKingsPhysics.stepFrame(state, dt, random)
                if (result.shotMade && stepped.setup.soundEnabled) soundEngine.playPinStrike()
                _uiState.update { stepped }
                if (result.matchEnded) {
                    onMatchEnded()
                    break
                }
            }
        }
    }

    private fun onMatchEnded() {
        val state = _uiState.value
        val top = maxOf(state.p1Score, state.p2Score)
        if (state.setup.soundEnabled) soundEngine.playGameOver()
        viewModelScope.launch {
            settingsRepository.saveGameBestScore(GameId.COURT_KINGS, state.setup.mode.name, top)
            _uiState.update { it.copy(bestScore = maxOf(it.bestScore, top)) }
        }
    }

    private fun stopLoop() {
        loopJob?.cancel()
        countdownJob?.cancel()
    }

    override fun onCleared() {
        super.onCleared()
        stopLoop()
        soundEngine.release()
    }
}
