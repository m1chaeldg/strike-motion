package com.kodersoft.games.neongrind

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

class NeonGrindViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val p1Processor = NeonGrindGestureProcessor()
    private val p2Processor = NeonGrindGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettings()
    )

    private val _uiState = MutableStateFlow(NeonGrindUiState())
    val uiState: StateFlow<NeonGrindUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var nextId = 1L

    fun updateSetup(transform: (NeonGrindSetupConfig) -> NeonGrindSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopLoop()
        p1Processor.reset()
        p2Processor.reset()
        postGameTracker.reset()
        val setup = _uiState.value.setup
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.NEON_GRIND, setup.mode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) NeonGrindPhase.COUNTDOWN else NeonGrindPhase.CALIBRATING,
                    countdownSec = 3,
                    calibrationProgress = if (skipCalibration) 1f else 0f,
                    timeRemainingSec = 60f,
                    p1X = 0.5f,
                    p2X = 0.5f,
                    p1AirTimer = 0f,
                    p1Grinding = false,
                    p1Score = 0,
                    p2Score = 0,
                    combo = 0,
                    paintCoveragePct = 0,
                    bestScore = best,
                    scrollSpeed = 0.42f,
                    rails = listOf(NeonGrindPhysics.spawnItem(nextId++, random)),
                    inkTrail = emptyList(),
                    calloutText = null
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == NeonGrindPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == NeonGrindPhase.PLAYING) {
            _uiState.update { it.copy(phase = NeonGrindPhase.PAUSED) }
        } else if (current == NeonGrindPhase.PAUSED) {
            _uiState.update { it.copy(phase = NeonGrindPhase.PLAYING) }
        }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun onTouchAction(normX: Float, normY: Float) {
        val state = _uiState.value
        if (state.phase != NeonGrindPhase.PLAYING) return
        val jumped = normY < 0.42f && state.p1AirTimer <= 0f
        if (jumped && state.setup.soundEnabled) soundEngine.playSwipe()
        _uiState.update {
            it.copy(
                p1X = normX.coerceIn(0.16f, 0.84f),
                p1AirTimer = if (jumped) 0.55f else it.p1AirTimer,
                p1Score = it.p1Score + if (jumped) 30 else 0,
                calloutText = if (jumped) "AIR GRAB +30!" else it.calloutText
            )
        }
    }

    fun onPoseFrame(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot? = null) {
        val state = _uiState.value
        _uiState.update { it.copy(p1Pose = p1Pose, p2Pose = p2Pose) }
        if (state.phase == NeonGrindPhase.CALIBRATING && p1Pose != null) {
            val ready = (p1Pose.leftShoulder?.confidence ?: 0f) > 0.65f ||
                (p1Pose.rightShoulder?.confidence ?: 0f) > 0.65f
            if (ready) {
                val nextProg = (state.calibrationProgress + 0.035f).coerceAtMost(1f)
                _uiState.update { it.copy(calibrationProgress = nextProg) }
                if (nextProg >= 1f) beginCountdown()
            }
            return
        }
        if (state.phase == NeonGrindPhase.GAME_OVER && state.setup.handsFreeMenuNav) {
            val res = postGameTracker.update(p1Pose, System.currentTimeMillis())
            if (res.replayTriggered) startNewMatch(skipCalibration = true)
            else if (res.exitTriggered) _exitHomeEvents.tryEmit(Unit)
            return
        }
        if (state.phase != NeonGrindPhase.PLAYING) return

        p1Processor.processPose(p1Pose)?.let { act ->
            val bonus = if (act.airGrab && _uiState.value.p1AirTimer > 0f) 25 else 0
            _uiState.update {
                it.copy(
                    p1X = act.steerX,
                    p1AirTimer = if (act.jumped && it.p1AirTimer <= 0f) 0.55f else it.p1AirTimer,
                    p1Score = it.p1Score + bonus
                )
            }
        }
        if (state.setup.mode.isTwoPlayer && p2Pose != null) {
            p2Processor.processPose(p2Pose)?.let { act ->
                _uiState.update { it.copy(p2X = act.steerX, p2Score = it.p2Score + if (act.jumped) 25 else 1) }
            }
        }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(phase = NeonGrindPhase.COUNTDOWN, countdownSec = 3) }
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick()
                delay(700L)
            }
            _uiState.update { it.copy(phase = NeonGrindPhase.PLAYING, calloutText = "DROP IN!") }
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
                if (state.phase != NeonGrindPhase.PLAYING) continue

                val (stepped, result) = NeonGrindPhysics.stepFrame(state, dt, random) { nextId++ }
                if (result.hitHazard && stepped.setup.soundEnabled) soundEngine.playPaddleHit()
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
        val top = maxOf(state.p1Score, state.p2Score)
        if (state.setup.soundEnabled) soundEngine.playGameOver()
        viewModelScope.launch {
            settingsRepository.saveGameBestScore(GameId.NEON_GRIND, state.setup.mode.name, top)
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
