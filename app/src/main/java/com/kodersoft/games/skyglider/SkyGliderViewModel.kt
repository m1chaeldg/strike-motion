package com.kodersoft.games.skyglider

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
import kotlin.math.sin
import kotlin.random.Random

class SkyGliderViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = SkyGliderGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    private val _uiState = MutableStateFlow(SkyGliderUiState())
    val uiState: StateFlow<SkyGliderUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var nextRingId = 1L
    private var spawnTimerSec = 0f
    private var totalSpawned = 0
    private var targetBank = 0f
    private var targetPitch = 0f

    fun updateSetup(transform: (SkyGliderSetupConfig) -> SkyGliderSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        spawnTimerSec = 0f
        totalSpawned = 0
        targetBank = 0f
        targetPitch = 0f
        val setup = _uiState.value.setup
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.SKY_GLIDER, setup.gameMode.name)
            val initialRings = List(4) { idx -> createRing(z = 0.35f + idx * 0.25f, difficulty = 0f) }
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) SkyGliderPhase.COUNTDOWN else SkyGliderPhase.CALIBRATING,
                    countdownSec = 3,
                    timeRemainingSec = 60f,
                    elapsedSec = 0f,
                    windX = 0f,
                    p1 = GliderState(),
                    p2 = GliderState(x = 0.5f, y = 0.5f),
                    rings = initialRings,
                    bestScore = best,
                    calloutText = null,
                    calibrationProgress = if (skipCalibration) 1f else 0f
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == SkyGliderPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == SkyGliderPhase.PLAYING) {
            _uiState.update { it.copy(phase = SkyGliderPhase.PAUSED) }
        } else if (current == SkyGliderPhase.PAUSED) {
            _uiState.update { it.copy(phase = SkyGliderPhase.PLAYING) }
        }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun onTouchSteer(normX: Float, normY: Float) {
        targetBank = ((normX - 0.5f) * 1.6f).coerceIn(-0.9f, 0.9f)
        targetPitch = ((0.5f - normY) * 1.8f).coerceIn(-1f, 1f)
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val nowMs = System.currentTimeMillis()
        val state = _uiState.value
        _uiState.update { it.copy(p1Pose = pose) }

        when (state.phase) {
            SkyGliderPhase.CALIBRATING -> {
                val res = gestureProcessor.updateCalibration(pose, nowMs)
                _uiState.update { it.copy(calibrationProgress = res.progress, calibrationHint = res.hint) }
                if (res.completed) beginCountdown()
            }
            SkyGliderPhase.PLAYING -> {
                val wing = gestureProcessor.extractWingControl(pose, nowMs)
                if (wing != null) {
                    targetBank = wing.bankRad
                    targetPitch = wing.pitchInput
                }
            }
            SkyGliderPhase.GAME_OVER -> {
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

    private fun beginCountdown() {
        countdownJob?.cancel()
        _uiState.update { it.copy(phase = SkyGliderPhase.COUNTDOWN, countdownSec = 3) }
        countdownJob = viewModelScope.launch {
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec == 1)
                delay(850L)
            }
            _uiState.update { it.copy(phase = SkyGliderPhase.PLAYING, calloutText = "SPREAD WINGS!") }
            startLoop()
        }
    }

    private fun startLoop() {
        if (loopJob?.isActive == true) return
        loopJob = viewModelScope.launch {
            while (isActive) {
                delay(16L)
                tick(0.016f)
            }
        }
    }

    private fun tick(dtSec: Float) {
        val state = _uiState.value
        if (state.phase != SkyGliderPhase.PLAYING) return

        val elapsed = state.elapsedSec + dtSec
        val difficulty = (elapsed / 60f).coerceIn(0f, 1f)
        val windX = sin(elapsed * 0.7f) * (0.35f + difficulty * 0.75f)

        var p1 = SkyGliderPhysics.stepGlider(state.p1, targetBank, targetPitch, windX, dtSec)
        var p2 = state.p2
        if (state.setup.gameMode == SkyGliderMode.SPLIT_RACE_2P) {
            val aiBank = sin(elapsed * 1.4f) * 0.45f
            val aiPitch = sin(elapsed * 0.9f) * 0.35f
            p2 = SkyGliderPhysics.stepGlider(p2, aiBank, aiPitch, windX, dtSec)
        }

        val remainingRings = mutableListOf<SkyRing>()
        var callout = state.calloutText

        for (ring in state.rings) {
            val moved = SkyGliderPhysics.advanceRing(ring, p1.speedKts, elapsed, dtSec)
            if (SkyGliderPhysics.checkRingPass(p1, moved)) {
                val nextCombo = p1.combo + 1
                val pts = SkyGliderPhysics.scoreForRing(nextCombo, moved.isGolden)
                p1 = p1.copy(
                    score = p1.score + pts,
                    ringsCleared = p1.ringsCleared + 1,
                    combo = nextCombo,
                    boostRemainingSec = 1.4f
                )
                callout = if (moved.isGolden) "GOLDEN RING +$pts!" else "BOOST x${1 + nextCombo.coerceAtMost(8) / 2}"
                if (state.setup.soundEnabled) {
                    if (moved.isGolden) soundEngine.playStrikeFanfare() else soundEngine.playTennisHit(true)
                }
                continue
            }
            if (state.setup.gameMode == SkyGliderMode.SPLIT_RACE_2P && SkyGliderPhysics.checkRingPass(p2, moved)) {
                val nextCombo = p2.combo + 1
                val pts = SkyGliderPhysics.scoreForRing(nextCombo, moved.isGolden)
                p2 = p2.copy(
                    score = p2.score + pts,
                    ringsCleared = p2.ringsCleared + 1,
                    combo = nextCombo,
                    boostRemainingSec = 1.2f
                )
                continue
            }
            if (moved.z < -0.08f) {
                p1 = p1.copy(combo = 0)
                continue
            }
            remainingRings.add(moved)
        }

        spawnTimerSec += dtSec
        val spawnInterval = (1.15f - difficulty * 0.42f).coerceAtLeast(0.65f)
        val maxTimeTrialRings = 18
        if (spawnTimerSec >= spawnInterval &&
            (state.setup.gameMode != SkyGliderMode.TIME_TRIAL || totalSpawned < maxTimeTrialRings)
        ) {
            spawnTimerSec = 0f
            remainingRings.add(createRing(z = 1.0f, difficulty = difficulty))
        }

        val nextTime = if (state.setup.gameMode == SkyGliderMode.TIME_TRIAL) {
            state.timeRemainingSec
        } else {
            (state.timeRemainingSec - dtSec).coerceAtLeast(0f)
        }

        val finished = when (state.setup.gameMode) {
            SkyGliderMode.TIME_TRIAL -> totalSpawned >= maxTimeTrialRings && remainingRings.isEmpty()
            else -> nextTime <= 0f
        }

        if (finished) {
            val finalScore = if (state.setup.gameMode == SkyGliderMode.TIME_TRIAL) {
                p1.score + (600 - (elapsed * 10f).toInt()).coerceAtLeast(0)
            } else {
                p1.score
            }
            p1 = p1.copy(score = finalScore)
            val newBest = maxOf(state.bestScore, finalScore)
            viewModelScope.launch {
                settingsRepository.updateGameBestScore(GameId.SKY_GLIDER, state.setup.gameMode.name, finalScore)
            }
            _uiState.update {
                it.copy(
                    phase = SkyGliderPhase.GAME_OVER,
                    p1 = p1,
                    p2 = p2,
                    rings = emptyList(),
                    timeRemainingSec = nextTime,
                    elapsedSec = elapsed,
                    bestScore = newBest,
                    calloutText = "FLIGHT COMPLETE!"
                )
            }
            if (state.setup.soundEnabled) soundEngine.playCourtMatchVictory()
        } else {
            _uiState.update {
                it.copy(
                    p1 = p1,
                    p2 = p2,
                    rings = remainingRings,
                    timeRemainingSec = nextTime,
                    elapsedSec = elapsed,
                    windX = windX,
                    calloutText = callout
                )
            }
        }
    }

    private fun createRing(z: Float, difficulty: Float): SkyRing {
        totalSpawned++
        val isGolden = totalSpawned % 5 == 0
        val radius = (0.15f - difficulty * 0.04f).coerceAtLeast(0.095f)
        val moveAmp = if (difficulty > 0.25f) 0.14f * difficulty else 0f
        return SkyRing(
            id = nextRingId++,
            x = 0.22f + random.nextFloat() * 0.56f,
            y = 0.22f + random.nextFloat() * 0.54f,
            z = z,
            radius = radius,
            moveAmpX = moveAmp,
            movePhase = random.nextFloat() * 6.28f,
            isGolden = isGolden
        )
    }

    fun stopGameLoop() {
        loopJob?.cancel()
        countdownJob?.cancel()
        loopJob = null
        countdownJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
    }
}
