package com.kodersoft.games.stuntshotarena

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
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

class StuntShotArenaViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = StuntShotArenaGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettings()
    )

    private val _uiState = MutableStateFlow(StuntShotUiState())
    val uiState: StateFlow<StuntShotUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var activePlayerTurn = 0

    fun updateSetup(transform: (StuntShotSetupConfig) -> StuntShotSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopLoop()
        gestureProcessor.reset()
        postGameTracker.reset()
        activePlayerTurn = 0
        val setup = _uiState.value.setup
        val (tx, ty, obs) = StuntShotArenaPhysics.buildStage(1)
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.STUNT_SHOT_ARENA, setup.mode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) StuntShotPhase.COUNTDOWN else StuntShotPhase.CALIBRATING,
                    countdownSec = 3,
                    calibrationProgress = if (skipCalibration) 1f else 0f,
                    stageNumber = 1,
                    shotsRemaining = 12,
                    p1Score = 0,
                    p2Score = 0,
                    bestScore = best,
                    targetX = tx,
                    targetY = ty,
                    obstacles = obs,
                    projectile = StuntProjectileState(active = false),
                    calloutText = null
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == StuntShotPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == StuntShotPhase.PLAYING) {
            _uiState.update { it.copy(phase = StuntShotPhase.PAUSED) }
        } else if (current == StuntShotPhase.PAUSED) {
            _uiState.update { it.copy(phase = StuntShotPhase.PLAYING) }
        }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun onTouchThrow(normX: Float, normY: Float) {
        val state = _uiState.value
        if (state.phase != StuntShotPhase.PLAYING || state.projectile.active) return
        val dx = (normX - StuntShotArenaPhysics.LAUNCH_X).coerceAtLeast(0.08f)
        val dy = normY - StuntShotArenaPhysics.LAUNCH_Y
        val angleDeg = (atan2(dy, dx) * (180f / PI.toFloat())).coerceIn(-75f, -15f)
        val power = (hypot(dx, dy) / 0.7f).coerceIn(0.45f, 1.0f)
        launchShot(angleDeg, power)
    }

    fun onPoseFrame(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot? = null) {
        val state = _uiState.value
        _uiState.update { it.copy(p1Pose = p1Pose, p2Pose = p2Pose) }
        if (state.phase == StuntShotPhase.CALIBRATING && p1Pose != null) {
            val ready = (p1Pose.rightWrist?.confidence ?: 0f) > 0.65f ||
                (p1Pose.leftWrist?.confidence ?: 0f) > 0.65f
            if (ready) {
                val nextProg = (state.calibrationProgress + 0.035f).coerceAtMost(1f)
                _uiState.update { it.copy(calibrationProgress = nextProg) }
                if (nextProg >= 1f) beginCountdown()
            }
            return
        }
        if (state.phase == StuntShotPhase.GAME_OVER && state.setup.handsFreeMenuNav) {
            val res = postGameTracker.update(p1Pose, System.currentTimeMillis())
            if (res.replayTriggered) startNewMatch(skipCalibration = true)
            else if (res.exitTriggered) _exitHomeEvents.tryEmit(Unit)
            return
        }
        if (state.phase != StuntShotPhase.PLAYING || state.projectile.active) return

        val activePose = if (state.setup.mode.isTwoPlayer && activePlayerTurn == 1 && p2Pose != null) p2Pose else p1Pose
        gestureProcessor.processPose(activePose)?.let { aim ->
            _uiState.update { it.copy(aimAngleDeg = aim.aimAngleDeg, aimPower = aim.aimPower) }
            if (aim.throwTriggered) launchShot(aim.aimAngleDeg, aim.aimPower)
        }
    }

    private fun launchShot(angleDeg: Float, power: Float) {
        val state = _uiState.value
        val proj = StuntShotArenaPhysics.launchProjectile(activePlayerTurn, angleDeg, power)
        if (state.setup.soundEnabled) soundEngine.playSwipe()
        _uiState.update { it.copy(aimAngleDeg = angleDeg, aimPower = power, projectile = proj, calloutText = null) }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(phase = StuntShotPhase.COUNTDOWN, countdownSec = 3) }
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick()
                delay(700L)
            }
            _uiState.update { it.copy(phase = StuntShotPhase.PLAYING, calloutText = "AIM & THROW!") }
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
                if (state.phase != StuntShotPhase.PLAYING) continue

                val (stepped, result) = StuntShotArenaPhysics.stepFrame(state, dt)
                if (result.bounced && stepped.setup.soundEnabled) soundEngine.playPaddleHit()
                if (result.scoredTarget && stepped.setup.soundEnabled) soundEngine.playPinStrike()
                if ((result.scoredTarget || result.missed) && stepped.setup.mode.isTwoPlayer) {
                    activePlayerTurn = 1 - activePlayerTurn
                }
                _uiState.update { stepped }
                if (stepped.phase == StuntShotPhase.GAME_OVER) {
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
            settingsRepository.saveGameBestScore(GameId.STUNT_SHOT_ARENA, state.setup.mode.name, top)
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
