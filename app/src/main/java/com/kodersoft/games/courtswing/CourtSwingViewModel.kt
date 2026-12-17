package com.kodersoft.games.courtswing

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

class CourtSwingViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val p1Processor = CourtSwingGestureProcessor()
    private val p2Processor = CourtSwingGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettings()
    )

    private val _uiState = MutableStateFlow(CourtSwingUiState())
    val uiState: StateFlow<CourtSwingUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null

    fun updateSetup(transform: (CourtSwingSetupConfig) -> CourtSwingSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopLoop()
        p1Processor.reset()
        p2Processor.reset()
        postGameTracker.reset()
        val setup = _uiState.value.setup
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.COURT_SWING, setup.mode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) CourtSwingPhase.COUNTDOWN else CourtSwingPhase.CALIBRATING,
                    countdownSec = 3,
                    calibrationProgress = if (skipCalibration) 1f else 0f,
                    p1X = 0.5f,
                    p2X = 0.5f,
                    p1Points = 0,
                    p2Points = 0,
                    p1Games = 0,
                    p2Games = 0,
                    rallyCount = 0,
                    bestRally = best,
                    roundNumber = 1,
                    waitingForServe = true,
                    serverIndex = 0,
                    lastShotLabel = null,
                    calloutText = null,
                    ball = TennisBallState()
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == CourtSwingPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == CourtSwingPhase.PLAYING) {
            _uiState.update { it.copy(phase = CourtSwingPhase.PAUSED) }
        } else if (current == CourtSwingPhase.PAUSED) {
            _uiState.update { it.copy(phase = CourtSwingPhase.PLAYING) }
        }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun onTouchAction(normX: Float, normY: Float) {
        val state = _uiState.value
        if (state.phase != CourtSwingPhase.PLAYING) return
        val playerIndex = if (state.setup.mode.isTwoPlayer && normY < 0.5f) 1 else 0
        val shotType = if (normY < 0.28f || normY > 0.85f) CourtSwingShotType.SMASH else CourtSwingShotType.FOREHAND
        _uiState.update {
            if (playerIndex == 0) it.copy(p1X = normX.coerceIn(0.16f, 0.84f))
            else it.copy(p2X = normX.coerceIn(0.16f, 0.84f))
        }
        handleSwing(playerIndex = playerIndex, aimX = normX, shotType = shotType)
    }

    fun onPoseFrame(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot? = null) {
        val state = _uiState.value
        _uiState.update { it.copy(p1Pose = p1Pose, p2Pose = p2Pose) }
        if (state.phase == CourtSwingPhase.CALIBRATING && p1Pose != null) {
            val ready = (p1Pose.rightWrist?.confidence ?: 0f) > 0.65f ||
                (p1Pose.leftWrist?.confidence ?: 0f) > 0.65f
            if (ready) {
                val nextProg = (state.calibrationProgress + 0.035f).coerceAtMost(1f)
                _uiState.update { it.copy(calibrationProgress = nextProg) }
                if (nextProg >= 1f) beginCountdown()
            }
            return
        }
        if (state.phase == CourtSwingPhase.GAME_OVER && state.setup.handsFreeMenuNav) {
            val res = postGameTracker.update(p1Pose, System.currentTimeMillis())
            if (res.replayTriggered) startNewMatch(skipCalibration = true)
            else if (res.exitTriggered) _exitHomeEvents.tryEmit(Unit)
            return
        }
        if (state.phase != CourtSwingPhase.PLAYING) return

        p1Processor.processPose(p1Pose)?.let { out ->
            _uiState.update { it.copy(p1X = out.courtX) }
            out.shotType?.let { shot -> handleSwing(0, out.aimX, shot) }
        }
        if (state.setup.mode.isTwoPlayer && p2Pose != null) {
            p2Processor.processPose(p2Pose)?.let { out ->
                _uiState.update { it.copy(p2X = out.courtX) }
                out.shotType?.let { shot -> handleSwing(1, out.aimX, shot) }
            }
        }
    }

    private fun handleSwing(playerIndex: Int, aimX: Float, shotType: CourtSwingShotType) {
        val state = _uiState.value
        if (state.waitingForServe) {
            if (state.serverIndex == playerIndex || !state.setup.mode.isTwoPlayer) {
                val px = if (playerIndex == 0) state.p1X else state.p2X
                val served = CourtSwingPhysics.serveBall(playerIndex, px, aimX, CourtSwingShotType.SERVE)
                if (state.setup.soundEnabled) soundEngine.playPaddleHit()
                _uiState.update {
                    it.copy(
                        waitingForServe = false,
                        ball = served,
                        lastShotLabel = CourtSwingShotType.SERVE.label,
                        calloutText = CourtSwingShotType.SERVE.label
                    )
                }
            }
            return
        }

        val returned = CourtSwingPhysics.tryReturnShot(state, playerIndex, aimX, shotType) ?: return
        if (state.setup.soundEnabled) soundEngine.playPaddleHit()
        val nextRally = state.rallyCount + 1
        _uiState.update {
            it.copy(
                ball = returned,
                rallyCount = nextRally,
                bestRally = maxOf(it.bestRally, nextRally),
                lastShotLabel = shotType.label,
                calloutText = shotType.label
            )
        }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(phase = CourtSwingPhase.COUNTDOWN, countdownSec = 3) }
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick()
                delay(700L)
            }
            _uiState.update { it.copy(phase = CourtSwingPhase.PLAYING, calloutText = "SWING TO SERVE!") }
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
                if (state.phase != CourtSwingPhase.PLAYING) continue

                if (state.waitingForServe && !state.setup.mode.isTwoPlayer && state.serverIndex == 1) {
                    val served = CourtSwingPhysics.serveBall(1, state.p2X, 0.5f, CourtSwingShotType.SERVE)
                    _uiState.update { it.copy(waitingForServe = false, ball = served) }
                    continue
                }

                val (stepped, result) = CourtSwingPhysics.stepFrame(_uiState.value, dt, random)
                if (result.pointWinner != null && stepped.setup.soundEnabled) {
                    soundEngine.playPinStrike()
                }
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
        if (state.setup.soundEnabled) soundEngine.playGameOver()
        val metric = if (state.setup.mode == CourtSwingMode.RALLY_SURVIVAL) state.bestRally else state.p1Games * 100 + state.bestRally
        viewModelScope.launch {
            settingsRepository.saveGameBestScore(GameId.COURT_SWING, state.setup.mode.name, metric)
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
