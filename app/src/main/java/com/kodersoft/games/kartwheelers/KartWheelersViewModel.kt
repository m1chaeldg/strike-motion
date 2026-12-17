package com.kodersoft.games.kartwheelers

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

class KartWheelersViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val p1Processor = KartWheelersGestureProcessor()
    private val p2Processor = KartWheelersGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettings()
    )

    private val _uiState = MutableStateFlow(KartWheelersUiState())
    val uiState: StateFlow<KartWheelersUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var nextId = 1L

    fun updateSetup(transform: (KartSetupConfig) -> KartSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopLoop()
        p1Processor.reset()
        p2Processor.reset()
        postGameTracker.reset()
        val setup = _uiState.value.setup
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.KART_WHEELERS, setup.mode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) KartWheelersPhase.COUNTDOWN else KartWheelersPhase.CALIBRATING,
                    countdownSec = 3,
                    calibrationProgress = if (skipCalibration) 1f else 0f,
                    timeRemainingSec = 60f,
                    lap = 1,
                    lapProgress = 0f,
                    position = 4,
                    p1X = 0.5f,
                    p2X = 0.5f,
                    speedKmh = 125,
                    boostTimer = 0f,
                    heldItem = KartItem.NONE,
                    p1Score = 0,
                    p2Score = 0,
                    bestScore = best,
                    objects = listOf(KartWheelersPhysics.spawnObject(nextId++, random)),
                    calloutText = null
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == KartWheelersPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == KartWheelersPhase.PLAYING) {
            _uiState.update { it.copy(phase = KartWheelersPhase.PAUSED) }
        } else if (current == KartWheelersPhase.PAUSED) {
            _uiState.update { it.copy(phase = KartWheelersPhase.PLAYING) }
        }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun onTouchAction(normX: Float, normY: Float) {
        val state = _uiState.value
        if (state.phase != KartWheelersPhase.PLAYING) return
        if (normY < 0.35f && state.heldItem != KartItem.NONE) {
            activateHeldItem()
        } else {
            _uiState.update { it.copy(p1X = normX.coerceIn(0.16f, 0.84f)) }
        }
    }

    fun onPoseFrame(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot? = null) {
        val state = _uiState.value
        _uiState.update { it.copy(p1Pose = p1Pose, p2Pose = p2Pose) }
        if (state.phase == KartWheelersPhase.CALIBRATING && p1Pose != null) {
            val ready = (p1Pose.leftWrist?.confidence ?: 0f) > 0.65f &&
                (p1Pose.rightWrist?.confidence ?: 0f) > 0.65f
            if (ready) {
                val nextProg = (state.calibrationProgress + 0.035f).coerceAtMost(1f)
                _uiState.update { it.copy(calibrationProgress = nextProg) }
                if (nextProg >= 1f) beginCountdown()
            }
            return
        }
        if (state.phase == KartWheelersPhase.GAME_OVER && state.setup.handsFreeMenuNav) {
            val res = postGameTracker.update(p1Pose, System.currentTimeMillis())
            if (res.replayTriggered) startNewMatch(skipCalibration = true)
            else if (res.exitTriggered) _exitHomeEvents.tryEmit(Unit)
            return
        }
        if (state.phase != KartWheelersPhase.PLAYING) return

        p1Processor.processPose(p1Pose)?.let { act ->
            _uiState.update {
                it.copy(
                    p1X = act.steerX,
                    boostTimer = if (act.drifting && it.boostTimer <= 0f) 0.7f else it.boostTimer
                )
            }
            if (act.useItem && _uiState.value.heldItem != KartItem.NONE) activateHeldItem()
        }
        if (state.setup.mode.isTwoPlayer && p2Pose != null) {
            p2Processor.processPose(p2Pose)?.let { act ->
                _uiState.update { it.copy(p2X = act.steerX, p2Score = it.p2Score + 2) }
            }
        }
    }

    private fun activateHeldItem() {
        val state = _uiState.value
        if (state.setup.soundEnabled) soundEngine.playGo()
        _uiState.update {
            it.copy(
                boostTimer = 2.0f,
                p1Score = it.p1Score + 120,
                heldItem = KartItem.NONE,
                calloutText = "ITEM BOOST +120!"
            )
        }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(phase = KartWheelersPhase.COUNTDOWN, countdownSec = 3) }
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick()
                delay(700L)
            }
            _uiState.update { it.copy(phase = KartWheelersPhase.PLAYING, calloutText = "GREEN LIGHT!") }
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
                if (state.phase != KartWheelersPhase.PLAYING) continue

                val (stepped, result) = KartWheelersPhysics.stepFrame(state, dt, random) { nextId++ }
                if (result.pickedItem && stepped.setup.soundEnabled) soundEngine.playPinStrike()
                else if (result.hitHazard && stepped.setup.soundEnabled) soundEngine.playPaddleHit()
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
            settingsRepository.saveGameBestScore(GameId.KART_WHEELERS, state.setup.mode.name, top)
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
