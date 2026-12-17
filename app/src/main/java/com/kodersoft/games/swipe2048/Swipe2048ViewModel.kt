package com.kodersoft.games.swipe2048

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

class Swipe2048ViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = Swipe2048GestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    private val _uiState = MutableStateFlow(Swipe2048UiState())
    val uiState: StateFlow<Swipe2048UiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null

    fun updateSetup(transform: (Swipe2048SetupConfig) -> Swipe2048SetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        val setup = _uiState.value.setup
        var g = List(16) { 0 }
        g = Swipe2048Physics.spawnRandomTile(g, random)
        g = Swipe2048Physics.spawnRandomTile(g, random)
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.SWIPE_2048, setup.gameMode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) Swipe2048Phase.COUNTDOWN else Swipe2048Phase.CALIBRATING,
                    countdownSec = 3,
                    grid = g,
                    previousGrid = null,
                    previousScore = 0,
                    score = 0,
                    maxTile = g.maxOrNull() ?: 2,
                    timeRemainingSec = 180f,
                    lastDirection = null,
                    bestScore = best,
                    calloutText = null,
                    calibrationProgress = if (skipCalibration) 1f else 0f
                )
            }
            if (skipCalibration) beginCountdown() else if (setup.gameMode == Swipe2048Mode.SPEED_2048) startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == Swipe2048Phase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == Swipe2048Phase.PLAYING) _uiState.update { it.copy(phase = Swipe2048Phase.PAUSED) }
        else if (current == Swipe2048Phase.PAUSED) _uiState.update { it.copy(phase = Swipe2048Phase.PLAYING) }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun undoLastMove() {
        val s = _uiState.value
        val prev = s.previousGrid ?: return
        if (s.phase != Swipe2048Phase.PLAYING) return
        _uiState.update { it.copy(grid = prev, score = s.previousScore, previousGrid = null, calloutText = "UNDO!") }
    }

    fun onSwipe(direction: SwipeDirection) {
        val s = _uiState.value
        if (s.phase != Swipe2048Phase.PLAYING) return
        val res = Swipe2048Physics.move(s.grid, direction)
        if (!res.moved) return
        val withSpawn = Swipe2048Physics.spawnRandomTile(res.grid, random)
        val nextScore = s.score + res.pointsEarned
        val nextMax = withSpawn.maxOrNull() ?: s.maxTile
        if (s.setup.soundEnabled) {
            if (res.pointsEarned >= 64) soundEngine.playStrikeFanfare() else soundEngine.playTennisHit(res.pointsEarned > 0)
        }
        if (!Swipe2048Physics.canMove(withSpawn)) {
            finishMatch(withSpawn, nextScore, nextMax)
        } else {
            _uiState.update {
                it.copy(
                    previousGrid = s.grid,
                    previousScore = s.score,
                    grid = withSpawn,
                    score = nextScore,
                    maxTile = nextMax,
                    lastDirection = direction,
                    calloutText = if (res.pointsEarned > 0) "${direction.name} +${res.pointsEarned}" else direction.name
                )
            }
        }
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val nowMs = System.currentTimeMillis()
        val state = _uiState.value
        _uiState.update { it.copy(p1Pose = pose) }

        when (state.phase) {
            Swipe2048Phase.CALIBRATING -> {
                val res = gestureProcessor.updateCalibration(pose, nowMs)
                _uiState.update { it.copy(calibrationProgress = res.progress, calibrationHint = res.hint) }
                if (res.completed) beginCountdown()
            }
            Swipe2048Phase.PLAYING -> {
                val dir = gestureProcessor.detectSwipe(pose, nowMs)
                if (dir != null) onSwipe(dir)
            }
            Swipe2048Phase.GAME_OVER -> {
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

    private fun finishMatch(grid: List<Int>, finalScore: Int, maxTile: Int) {
        stopGameLoop()
        val s = _uiState.value
        val best = maxOf(s.bestScore, finalScore)
        _uiState.update {
            it.copy(
                phase = Swipe2048Phase.GAME_OVER,
                grid = grid,
                score = finalScore,
                maxTile = maxTile,
                bestScore = best,
                calloutText = "NO MOVES LEFT!"
            )
        }
        if (s.setup.soundEnabled) soundEngine.playCourtMatchVictory()
        viewModelScope.launch {
            settingsRepository.updateGameBestScore(GameId.SWIPE_2048, s.setup.gameMode.name, finalScore)
        }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        _uiState.update { it.copy(phase = Swipe2048Phase.COUNTDOWN, countdownSec = 3) }
        countdownJob = viewModelScope.launch {
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec == 1)
                delay(850L)
            }
            _uiState.update { it.copy(phase = Swipe2048Phase.PLAYING, calloutText = "SWIPE TO MERGE!") }
            if (_uiState.value.setup.gameMode == Swipe2048Mode.SPEED_2048) startLoop()
        }
    }

    private fun startLoop() {
        if (loopJob?.isActive == true) return
        loopJob = viewModelScope.launch {
            while (isActive) {
                delay(100L)
                val s = _uiState.value
                if (s.phase != Swipe2048Phase.PLAYING || s.setup.gameMode != Swipe2048Mode.SPEED_2048) continue
                val nextTime = (s.timeRemainingSec - 0.1f).coerceAtLeast(0f)
                if (nextTime <= 0f) {
                    finishMatch(s.grid, s.score, s.maxTile)
                } else {
                    _uiState.update { it.copy(timeRemainingSec = nextTime) }
                }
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
