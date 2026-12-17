package com.kodersoft.games.turbosprint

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

class TurboSprintViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val p1Processor = TurboSprintGestureProcessor()
    private val p2Processor = TurboSprintGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettings()
    )

    private val _uiState = MutableStateFlow(TurboSprintUiState())
    val uiState: StateFlow<TurboSprintUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var nextId = 1L

    fun updateSetup(transform: (TurboSetupConfig) -> TurboSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopLoop()
        p1Processor.reset()
        p2Processor.reset()
        postGameTracker.reset()
        val setup = _uiState.value.setup
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.TURBO_SPRINT, setup.mode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) TurboSprintPhase.COUNTDOWN else TurboSprintPhase.CALIBRATING,
                    countdownSec = 3,
                    calibrationProgress = if (skipCalibration) 1f else 0f,
                    lane = 1,
                    p2Lane = 1,
                    airTimer = 0f,
                    turboTimer = 0f,
                    boostMeter = 0f,
                    rings = 3,
                    distanceMeters = 0,
                    placement = 2,
                    p1Score = 0,
                    p2Score = 0,
                    bestScore = best,
                    items = listOf(TurboSprintPhysics.spawnItem(nextId++, random)),
                    calloutText = null
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == TurboSprintPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == TurboSprintPhase.PLAYING) {
            _uiState.update { it.copy(phase = TurboSprintPhase.PAUSED) }
        } else if (current == TurboSprintPhase.PAUSED) {
            _uiState.update { it.copy(phase = TurboSprintPhase.PLAYING) }
        }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun onTouchAction(normX: Float, normY: Float) {
        val state = _uiState.value
        if (state.phase != TurboSprintPhase.PLAYING) return
        if (normY < 0.30f && state.boostMeter >= 0.8f) {
            activateTurbo()
            return
        }
        val newLane = when {
            normX < 0.34f -> 0
            normX > 0.66f -> 2
            else -> 1
        }
        val jump = normY < 0.45f
        if (jump && state.setup.soundEnabled) soundEngine.playSwipe()
        _uiState.update {
            it.copy(
                lane = newLane,
                airTimer = if (jump && it.airTimer <= 0f) 0.55f else it.airTimer
            )
        }
    }

    fun onPoseFrame(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot? = null) {
        val state = _uiState.value
        _uiState.update { it.copy(p1Pose = p1Pose, p2Pose = p2Pose) }
        if (state.phase == TurboSprintPhase.CALIBRATING && p1Pose != null) {
            val ready = (p1Pose.leftShoulder?.confidence ?: 0f) > 0.65f ||
                (p1Pose.rightShoulder?.confidence ?: 0f) > 0.65f
            if (ready) {
                val nextProg = (state.calibrationProgress + 0.035f).coerceAtMost(1f)
                _uiState.update { it.copy(calibrationProgress = nextProg) }
                if (nextProg >= 1f) beginCountdown()
            }
            return
        }
        if (state.phase == TurboSprintPhase.GAME_OVER && state.setup.handsFreeMenuNav) {
            val res = postGameTracker.update(p1Pose, System.currentTimeMillis())
            if (res.replayTriggered) startNewMatch(skipCalibration = true)
            else if (res.exitTriggered) _exitHomeEvents.tryEmit(Unit)
            return
        }
        if (state.phase != TurboSprintPhase.PLAYING) return

        p1Processor.processPose(p1Pose)?.let { act ->
            _uiState.update {
                it.copy(
                    lane = act.lane,
                    airTimer = if (act.jump && it.airTimer <= 0f) 0.55f else it.airTimer
                )
            }
            if (act.triggerTurbo && _uiState.value.boostMeter >= 0.8f) activateTurbo()
        }
        if (state.setup.mode.isTwoPlayer && p2Pose != null) {
            p2Processor.processPose(p2Pose)?.let { act ->
                _uiState.update { it.copy(p2Lane = act.lane, p2Score = it.p2Score + 2) }
            }
        }
    }

    private fun activateTurbo() {
        val state = _uiState.value
        if (state.setup.soundEnabled) soundEngine.playGo()
        _uiState.update {
            it.copy(
                turboTimer = 2.4f,
                boostMeter = 0f,
                p1Score = it.p1Score + 150,
                calloutText = "TURBO DASH!"
            )
        }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(phase = TurboSprintPhase.COUNTDOWN, countdownSec = 3) }
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick()
                delay(700L)
            }
            _uiState.update { it.copy(phase = TurboSprintPhase.PLAYING, calloutText = "GO! GO! GO!") }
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
                if (state.phase != TurboSprintPhase.PLAYING) continue

                val (stepped, result) = TurboSprintPhysics.stepFrame(state, dt, random) { nextId++ }
                if (result.collectedRing && stepped.setup.soundEnabled) soundEngine.playPinStrike()
                else if (result.hitLaser && stepped.setup.soundEnabled) soundEngine.playPaddleHit()
                _uiState.update { stepped }
                if (result.raceFinished) {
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
            settingsRepository.saveGameBestScore(GameId.TURBO_SPRINT, state.setup.mode.name, top)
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
