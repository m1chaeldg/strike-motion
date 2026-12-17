package com.kodersoft.games.gridironrush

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

class GridironRushViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val p1Processor = GridironRushGestureProcessor()
    private val p2Processor = GridironRushGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettings()
    )

    private val _uiState = MutableStateFlow(GridironRushUiState())
    val uiState: StateFlow<GridironRushUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null

    fun updateSetup(transform: (GridironSetupConfig) -> GridironSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopLoop()
        p1Processor.reset()
        p2Processor.reset()
        postGameTracker.reset()
        val setup = _uiState.value.setup
        val (recs, defs) = GridironRushPhysics.buildPlayEntities(25, random)
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.GRIDIRON_RUSH, setup.mode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) GridironPhase.COUNTDOWN else GridironPhase.CALIBRATING,
                    playStage = GridironPlayStage.QB_PASS,
                    countdownSec = 3,
                    calibrationProgress = if (skipCalibration) 1f else 0f,
                    quarter = 1,
                    timeRemainingSec = 45f,
                    down = 1,
                    yardsToGo = 10,
                    ballOnYard = 25,
                    score = 0,
                    touchdowns = 0,
                    bestScore = best,
                    runnerX = 0.5f,
                    hurdleTimer = 0f,
                    receivers = recs,
                    defenders = defs,
                    calloutText = null
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == GridironPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == GridironPhase.PLAYING) {
            _uiState.update { it.copy(phase = GridironPhase.PAUSED) }
        } else if (current == GridironPhase.PAUSED) {
            _uiState.update { it.copy(phase = GridironPhase.PLAYING) }
        }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun onTouchAction(normX: Float, normY: Float) {
        val state = _uiState.value
        if (state.phase != GridironPhase.PLAYING) return
        when (state.playStage) {
            GridironPlayStage.QB_PASS -> {
                if (state.setup.soundEnabled) soundEngine.playSwipe()
                _uiState.update { GridironRushPhysics.launchPass(it, normX) }
            }
            GridironPlayStage.RUNNER_RUSH -> {
                val hurdle = normY < 0.35f && state.hurdleTimer <= 0f
                _uiState.update {
                    it.copy(
                        runnerX = normX.coerceIn(0.14f, 0.86f),
                        sprintBoost = 0.88f,
                        hurdleTimer = if (hurdle) 0.65f else it.hurdleTimer,
                        calloutText = if (hurdle) "HURDLE!" else it.calloutText
                    )
                }
            }
            GridironPlayStage.BALL_IN_AIR -> Unit
        }
    }

    fun onPoseFrame(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot? = null) {
        val state = _uiState.value
        _uiState.update { it.copy(p1Pose = p1Pose, p2Pose = p2Pose) }
        if (state.phase == GridironPhase.CALIBRATING && p1Pose != null) {
            val ready = (p1Pose.rightWrist?.confidence ?: 0f) > 0.65f ||
                (p1Pose.leftWrist?.confidence ?: 0f) > 0.65f
            if (ready) {
                val nextProg = (state.calibrationProgress + 0.035f).coerceAtMost(1f)
                _uiState.update { it.copy(calibrationProgress = nextProg) }
                if (nextProg >= 1f) beginCountdown()
            }
            return
        }
        if (state.phase == GridironPhase.GAME_OVER && state.setup.handsFreeMenuNav) {
            val res = postGameTracker.update(p1Pose, System.currentTimeMillis())
            if (res.replayTriggered) startNewMatch(skipCalibration = true)
            else if (res.exitTriggered) _exitHomeEvents.tryEmit(Unit)
            return
        }
        if (state.phase != GridironPhase.PLAYING) return

        p1Processor.processPose(p1Pose)?.let { act ->
            val current = _uiState.value
            if (current.playStage == GridironPlayStage.QB_PASS && act.throwTriggered) {
                if (current.setup.soundEnabled) soundEngine.playSwipe()
                _uiState.update { GridironRushPhysics.launchPass(it, act.throwAimX) }
            } else if (current.playStage == GridironPlayStage.RUNNER_RUSH && !current.setup.mode.isTwoPlayer) {
                _uiState.update {
                    it.copy(
                        runnerX = act.jukeX,
                        sprintBoost = act.sprintBoost,
                        hurdleTimer = if (act.hurdleTriggered && it.hurdleTimer <= 0f) 0.65f else it.hurdleTimer
                    )
                }
            }
        }
        if (state.setup.mode.isTwoPlayer && p2Pose != null) {
            p2Processor.processPose(p2Pose)?.let { act ->
                if (_uiState.value.playStage == GridironPlayStage.RUNNER_RUSH) {
                    _uiState.update {
                        it.copy(
                            runnerX = act.jukeX,
                            sprintBoost = act.sprintBoost,
                            hurdleTimer = if (act.hurdleTriggered && it.hurdleTimer <= 0f) 0.65f else it.hurdleTimer
                        )
                    }
                }
            }
        }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(phase = GridironPhase.COUNTDOWN, countdownSec = 3) }
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick()
                delay(700L)
            }
            _uiState.update { it.copy(phase = GridironPhase.PLAYING, calloutText = "SET... HUT!") }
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
                if (state.phase != GridironPhase.PLAYING) continue

                val (stepped, result) = GridironRushPhysics.stepFrame(state, dt, random)
                if (result.touchdown && stepped.setup.soundEnabled) soundEngine.playPinStrike()
                else if (result.flagPulled && stepped.setup.soundEnabled) soundEngine.playPaddleHit()
                _uiState.update { stepped }
                if (result.gameOver) {
                    onMatchEnded()
                    break
                }
            }
        }
    }

    private fun onMatchEnded() {
        val state = _uiState.value
        if (state.setup.soundEnabled) soundEngine.playGameOver()
        viewModelScope.launch {
            settingsRepository.saveGameBestScore(GameId.GRIDIRON_RUSH, state.setup.mode.name, state.score)
            _uiState.update { it.copy(bestScore = maxOf(it.bestScore, state.score)) }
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
