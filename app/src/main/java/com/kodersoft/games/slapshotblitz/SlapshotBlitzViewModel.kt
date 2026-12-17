package com.kodersoft.games.slapshotblitz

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

class SlapshotBlitzViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val p1Processor = SlapshotBlitzGestureProcessor()
    private val p2Processor = SlapshotBlitzGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettings()
    )

    private val _uiState = MutableStateFlow(SlapshotBlitzUiState())
    val uiState: StateFlow<SlapshotBlitzUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var nextId = 1L
    private var aiShotTimer = 0f

    fun updateSetup(transform: (SlapshotBlitzSetupConfig) -> SlapshotBlitzSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopLoop()
        p1Processor.reset()
        p2Processor.reset()
        postGameTracker.reset()
        aiShotTimer = 1.1f
        val setup = _uiState.value.setup
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.SLAPSHOT_BLITZ, setup.mode.name)
            val targets = SlapshotBlitzPhysics.createCornerTargets(1, setup.difficulty) { nextId++ }
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) SlapshotBlitzPhase.COUNTDOWN else SlapshotBlitzPhase.CALIBRATING,
                    countdownSec = 3,
                    calibrationProgress = if (skipCalibration) 1f else 0f,
                    timeRemainingSec = 60f,
                    p1Score = 0,
                    p2Score = 0,
                    p1Goals = 0,
                    p2Goals = 0,
                    p1Combo = 0,
                    p2Combo = 0,
                    lastShotMph = 0,
                    bestScore = best,
                    wave = 1,
                    goalLightTimer = 0f,
                    reboundBannerTimer = 0f,
                    calloutText = null,
                    goalie = GoalieState(),
                    pucks = emptyList(),
                    targets = targets,
                    blockers = emptyList()
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == SlapshotBlitzPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == SlapshotBlitzPhase.PLAYING) {
            _uiState.update { it.copy(phase = SlapshotBlitzPhase.PAUSED) }
        } else if (current == SlapshotBlitzPhase.PAUSED) {
            _uiState.update { it.copy(phase = SlapshotBlitzPhase.PLAYING) }
        }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun onTouchShot(normX: Float, normY: Float) {
        val state = _uiState.value
        if (state.phase != SlapshotBlitzPhase.PLAYING) return
        val playerIndex = if (state.setup.mode.isTwoPlayer && normX > 0.55f) 1 else 0
        fireShot(
            playerIndex = playerIndex,
            aimX = normX,
            aimY = normY.coerceIn(SlapshotBlitzPhysics.NET_TOP, SlapshotBlitzPhysics.NET_BOTTOM),
            power = 0.78f
        )
    }

    fun onPoseFrame(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot? = null) {
        val state = _uiState.value
        _uiState.update { it.copy(p1Pose = p1Pose, p2Pose = p2Pose) }
        if (state.phase == SlapshotBlitzPhase.CALIBRATING && p1Pose != null) {
            val ready = (p1Pose.rightWrist?.confidence ?: 0f) > 0.65f ||
                (p1Pose.leftWrist?.confidence ?: 0f) > 0.65f
            if (ready) {
                val nextProg = (state.calibrationProgress + 0.035f).coerceAtMost(1f)
                _uiState.update { it.copy(calibrationProgress = nextProg) }
                if (nextProg >= 1f) beginCountdown()
            }
            return
        }
        if (state.phase == SlapshotBlitzPhase.GAME_OVER && state.setup.handsFreeMenuNav) {
            val result = postGameTracker.update(p1Pose, System.currentTimeMillis())
            if (result.replayTriggered) startNewMatch(skipCalibration = true)
            else if (result.exitTriggered) _exitHomeEvents.tryEmit(Unit)
            return
        }
        if (state.phase != SlapshotBlitzPhase.PLAYING) return

        p1Processor.processPose(p1Pose)?.let { act ->
            fireShot(0, act.aimX, act.aimY, act.power)
        }
        if (state.setup.mode.isTwoPlayer && p2Pose != null) {
            p2Processor.processPose(p2Pose)?.let { act ->
                fireShot(1, act.aimX, act.aimY, act.power)
            }
        }
    }

    private fun fireShot(playerIndex: Int, aimX: Float, aimY: Float, power: Float) {
        val state = _uiState.value
        val isOneTimer = state.reboundBannerTimer > 0f
        val puck = SlapshotBlitzPhysics.launchPuck(
            id = nextId++,
            playerIndex = playerIndex,
            aimX = aimX,
            aimY = aimY,
            power = power,
            isOneTimer = isOneTimer,
            isTwoPlayer = state.setup.mode.isTwoPlayer
        )
        if (state.setup.soundEnabled) soundEngine.playSwipe()
        _uiState.update {
            it.copy(
                pucks = (it.pucks + puck).takeLast(12),
                lastShotMph = puck.speedMph,
                calloutText = if (isOneTimer) "ONE-TIMER ${puck.speedMph} MPH!" else "${puck.speedMph} MPH"
            )
        }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(phase = SlapshotBlitzPhase.COUNTDOWN, countdownSec = 3) }
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick()
                delay(700L)
            }
            _uiState.update { it.copy(phase = SlapshotBlitzPhase.PLAYING, calloutText = "DROP THE PUCK!") }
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
                if (state.phase != SlapshotBlitzPhase.PLAYING) continue

                if (state.setup.mode.isTwoPlayer && state.p2Pose == null) {
                    aiShotTimer -= dt
                    if (aiShotTimer <= 0f) {
                        aiShotTimer = (1.55f - state.wave * 0.12f).coerceAtLeast(0.75f)
                        fireShot(
                            playerIndex = 1,
                            aimX = 0.25f + random.nextFloat() * 0.5f,
                            aimY = SlapshotBlitzPhysics.NET_TOP + random.nextFloat() * 0.15f,
                            power = 0.55f + random.nextFloat() * 0.35f
                        )
                    }
                }

                val (stepped, result) = SlapshotBlitzPhysics.stepFrame(_uiState.value, dt, random) { nextId++ }
                val nextTime = (stepped.timeRemainingSec - dt).coerceAtLeast(0f)
                val finished = nextTime <= 0f
                if ((result.p1GoalScored || result.p2GoalScored) && stepped.setup.soundEnabled) {
                    soundEngine.playPinStrike()
                } else if (result.reboundTriggered && stepped.setup.soundEnabled) {
                    soundEngine.playPaddleHit()
                }
                _uiState.update {
                    stepped.copy(
                        timeRemainingSec = nextTime,
                        phase = if (finished) SlapshotBlitzPhase.GAME_OVER else SlapshotBlitzPhase.PLAYING,
                        calloutText = when {
                            result.targetsCleared -> "WAVE ${stepped.wave}!"
                            result.p1GoalScored || result.p2GoalScored -> "GOAL!"
                            result.reboundTriggered -> "REBOUND ONE-TIMER!"
                            else -> stepped.calloutText
                        }
                    )
                }
                if (finished) {
                    onMatchEnded()
                    break
                }
            }
        }
    }

    private fun onMatchEnded() {
        val state = _uiState.value
        val topScore = maxOf(state.p1Score, state.p2Score)
        if (state.setup.soundEnabled) soundEngine.playGameOver()
        viewModelScope.launch {
            settingsRepository.saveGameBestScore(GameId.SLAPSHOT_BLITZ, state.setup.mode.name, topScore)
            _uiState.update { it.copy(bestScore = maxOf(it.bestScore, topScore)) }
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
