package com.kodersoft.games.flamehop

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

class FlameHopViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = FlameHopGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    private val _uiState = MutableStateFlow(FlameHopUiState())
    val uiState: StateFlow<FlameHopUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var nextSweeperId = 1L
    private var spawnTimerSec = 0f
    private var elapsedSec = 0f
    private var p1JumpHeightSh = 0f
    private var touchJumpRemainingSec = 0f

    fun updateSetup(transform: (FlameHopSetupConfig) -> FlameHopSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        spawnTimerSec = 1.0f
        elapsedSec = 0f
        p1JumpHeightSh = 0f
        touchJumpRemainingSec = 0f
        val setup = _uiState.value.setup
        val count = setup.playerCount.coerceIn(1, 4)
        val players = List(count) { idx ->
            val laneX = (idx + 1f) / (count + 1f)
            JumperSlot(index = idx, name = "P${idx + 1}", x = laneX)
        }
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.FLAME_HOP, setup.gameMode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) FlameHopPhase.COUNTDOWN else FlameHopPhase.CALIBRATING,
                    countdownSec = 3,
                    score = 0,
                    jumpStreak = 0,
                    bestScore = best,
                    players = players,
                    sweepers = emptyList(),
                    calloutText = null,
                    calibrationProgress = if (skipCalibration) 1f else 0f
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == FlameHopPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == FlameHopPhase.PLAYING) _uiState.update { it.copy(phase = FlameHopPhase.PAUSED) }
        else if (current == FlameHopPhase.PAUSED) _uiState.update { it.copy(phase = FlameHopPhase.PLAYING) }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun onTouchJump() {
        if (_uiState.value.phase == FlameHopPhase.PLAYING) {
            touchJumpRemainingSec = 0.45f
        }
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val nowMs = System.currentTimeMillis()
        val state = _uiState.value
        _uiState.update { it.copy(p1Pose = pose) }

        when (state.phase) {
            FlameHopPhase.CALIBRATING -> {
                val res = gestureProcessor.updateCalibration(pose, nowMs)
                _uiState.update { it.copy(calibrationProgress = res.progress, calibrationHint = res.hint) }
                if (res.completed) beginCountdown()
            }
            FlameHopPhase.PLAYING -> {
                p1JumpHeightSh = gestureProcessor.measureJumpHeightSh(pose, nowMs)
            }
            FlameHopPhase.GAME_OVER -> {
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
        _uiState.update { it.copy(phase = FlameHopPhase.COUNTDOWN, countdownSec = 3) }
        countdownJob = viewModelScope.launch {
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec == 1)
                delay(850L)
            }
            _uiState.update { it.copy(phase = FlameHopPhase.PLAYING, calloutText = "HOP THE FLAMES!") }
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
        val s = _uiState.value
        if (s.phase != FlameHopPhase.PLAYING) return

        elapsedSec += dtSec
        touchJumpRemainingSec = (touchJumpRemainingSec - dtSec).coerceAtLeast(0f)
        val p1Jump = maxOf(p1JumpHeightSh, if (touchJumpRemainingSec > 0f) 0.14f else 0f)

        val updatedSweepers = mutableListOf<FlameSweeper>()
        var score = s.score
        var streak = s.jumpStreak
        var callout = s.calloutText

        val updatedPlayers = s.players.map { p ->
            if (!p.alive) p
            else {
                val jump = if (p.index == 0) p1Jump else if (s.sweepers.any { kotlin.math.abs(it.x - p.x) < 0.12f }) 0.13f else 0f
                p.copy(jumpHeightSh = jump, isJumping = jump >= FlameHopPhysics.JUMP_CLEAR_THRESHOLD_SH)
            }
        }.toMutableList()

        for (sw in s.sweepers) {
            val moved = FlameHopPhysics.advanceSweeper(sw, dtSec)
            var keep = moved.x in -0.1f..1.1f
            for (i in updatedPlayers.indices) {
                val p = updatedPlayers[i]
                if (p.alive && FlameHopPhysics.isHazardColliding(moved.x, p.x, p.jumpHeightSh)) {
                    if (s.setup.gameMode == FlameHopMode.LAST_JUMPER) {
                        updatedPlayers[i] = p.copy(alive = false)
                        callout = "${p.name} SCORCHED!"
                        if (s.setup.soundEnabled) soundEngine.playGutterWhomp()
                    } else {
                        streak = 0
                        callout = "STREAK RESET!"
                        if (s.setup.soundEnabled) soundEngine.playGutterWhomp()
                        keep = false
                    }
                }
            }
            if (!keep) {
                if (moved.x !in -0.1f..1.1f) {
                    streak++
                    val pts = 50 + streak * 10
                    score += pts
                    callout = "CLEARED! STREAK $streak"
                    if (s.setup.soundEnabled) soundEngine.playTennisHit(true)
                }
            } else {
                updatedSweepers.add(moved)
            }
        }

        spawnTimerSec += dtSec
        val interval = (2.1f - (elapsedSec / 45f)).coerceAtLeast(1.05f)
        if (spawnTimerSec >= interval) {
            spawnTimerSec = 0f
            val fromLeft = random.nextBoolean()
            val speed = (0.42f + (elapsedSec / 60f) * 0.35f).coerceAtMost(0.85f)
            updatedSweepers.add(
                FlameSweeper(
                    id = nextSweeperId++,
                    x = if (fromLeft) -0.05f else 1.05f,
                    vx = if (fromLeft) speed else -speed,
                    isDoubleBar = elapsedSec > 20f && random.nextFloat() < 0.25f
                )
            )
        }

        val aliveCount = updatedPlayers.count { it.alive }
        if (aliveCount == 0 || (s.setup.gameMode == FlameHopMode.LAST_JUMPER && updatedPlayers.size > 1 && aliveCount == 1)) {
            val best = maxOf(s.bestScore, score)
            _uiState.update {
                it.copy(
                    phase = FlameHopPhase.GAME_OVER,
                    score = score,
                    jumpStreak = streak,
                    bestScore = best,
                    players = updatedPlayers,
                    sweepers = emptyList(),
                    calloutText = "SURVIVAL COMPLETE!"
                )
            }
            if (s.setup.soundEnabled) soundEngine.playCourtMatchVictory()
            viewModelScope.launch {
                settingsRepository.updateGameBestScore(GameId.FLAME_HOP, s.setup.gameMode.name, score)
            }
        } else {
            _uiState.update {
                it.copy(
                    score = score,
                    jumpStreak = streak,
                    players = updatedPlayers,
                    sweepers = updatedSweepers,
                    calloutText = callout
                )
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
