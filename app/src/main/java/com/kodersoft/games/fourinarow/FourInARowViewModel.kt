package com.kodersoft.games.fourinarow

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
import kotlinx.coroutines.launch

class FourInARowViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = FourInARowGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    private val _uiState = MutableStateFlow(FourInARowUiState())
    val uiState: StateFlow<FourInARowUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var countdownJob: Job? = null
    private var aiJob: Job? = null

    fun updateSetup(transform: (FourInARowSetupConfig) -> FourInARowSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        val setup = _uiState.value.setup
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.FOUR_IN_A_ROW, setup.gameMode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) FourInARowPhase.COUNTDOWN else FourInARowPhase.CALIBRATING,
                    countdownSec = 3,
                    grid = List(42) { 0 },
                    selectedCol = 3,
                    currentTurn = 1,
                    winner = 0,
                    winningCells = emptySet(),
                    bestScore = best,
                    calloutText = null,
                    calibrationProgress = if (skipCalibration) 1f else 0f
                )
            }
            if (skipCalibration) beginCountdown()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == FourInARowPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == FourInARowPhase.PLAYING) _uiState.update { it.copy(phase = FourInARowPhase.PAUSED) }
        else if (current == FourInARowPhase.PAUSED) _uiState.update { it.copy(phase = FourInARowPhase.PLAYING) }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun onTouchColumnToss(col: Int) {
        if (_uiState.value.phase != FourInARowPhase.PLAYING) return
        _uiState.update { it.copy(selectedCol = col.coerceIn(0, 6)) }
        performToss(col.coerceIn(0, 6))
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val nowMs = System.currentTimeMillis()
        val state = _uiState.value
        _uiState.update { it.copy(p1Pose = pose) }

        when (state.phase) {
            FourInARowPhase.CALIBRATING -> {
                val res = gestureProcessor.updateCalibration(pose, nowMs)
                _uiState.update { it.copy(calibrationProgress = res.progress, calibrationHint = res.hint) }
                if (res.completed) beginCountdown()
            }
            FourInARowPhase.PLAYING -> {
                val input = gestureProcessor.processInput(pose, nowMs) ?: return
                _uiState.update { it.copy(selectedCol = input.selectedCol) }
                if (input.tossTriggered) performToss(input.selectedCol)
            }
            FourInARowPhase.GAME_OVER -> {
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

    private fun performToss(col: Int) {
        val s = _uiState.value
        if (s.phase != FourInARowPhase.PLAYING) return
        if (s.setup.gameMode == FourInARowMode.VS_AI && s.currentTurn != 1) return

        val player = s.currentTurn
        val res = FourInARowPhysics.dropDisc(s.grid, col, player) ?: return
        val nextGrid = res.first
        if (s.setup.soundEnabled) soundEngine.playTennisHit(true)

        val winCells = FourInARowPhysics.findWinningCells(nextGrid, player)
        if (winCells.isNotEmpty()) {
            finishWithWinner(nextGrid, player, winCells)
            return
        }
        if (nextGrid.none { it == 0 }) {
            finishWithWinner(nextGrid, 0, emptySet())
            return
        }

        val nextTurn = if (player == 1) 2 else 1
        _uiState.update {
            it.copy(
                grid = nextGrid,
                currentTurn = nextTurn,
                calloutText = if (s.setup.gameMode == FourInARowMode.VS_AI && nextTurn == 2) "AI THINKING..." else "PLAYER $nextTurn TURN"
            )
        }

        if (s.setup.gameMode == FourInARowMode.VS_AI && nextTurn == 2) {
            aiJob?.cancel()
            aiJob = viewModelScope.launch {
                delay(550L)
                val cur = _uiState.value
                if (cur.phase != FourInARowPhase.PLAYING) return@launch
                val aiCol = FourInARowPhysics.chooseAiColumn(cur.grid, cur.setup.aiDifficulty)
                val aiRes = FourInARowPhysics.dropDisc(cur.grid, aiCol, 2) ?: return@launch
                val aiGrid = aiRes.first
                if (cur.setup.soundEnabled) soundEngine.playTennisHit(false)
                val aiWins = FourInARowPhysics.findWinningCells(aiGrid, 2)
                if (aiWins.isNotEmpty()) {
                    finishWithWinner(aiGrid, 2, aiWins)
                } else if (aiGrid.none { it == 0 }) {
                    finishWithWinner(aiGrid, 0, emptySet())
                } else {
                    _uiState.update { it.copy(grid = aiGrid, currentTurn = 1, calloutText = "YOUR TURN!") }
                }
            }
        }
    }

    private fun finishWithWinner(grid: List<Int>, winner: Int, winCells: Set<Int>) {
        val s = _uiState.value
        val nextP1Wins = s.p1Wins + if (winner == 1) 1 else 0
        val nextP2Wins = s.p2Wins + if (winner == 2) 1 else 0
        val score = nextP1Wins * 100
        val best = maxOf(s.bestScore, score)
        _uiState.update {
            it.copy(
                phase = FourInARowPhase.GAME_OVER,
                grid = grid,
                winner = winner,
                winningCells = winCells,
                p1Wins = nextP1Wins,
                p2Wins = nextP2Wins,
                bestScore = best,
                calloutText = when (winner) {
                    1 -> "PLAYER 1 CONNECTS 4!"
                    2 -> if (s.setup.gameMode == FourInARowMode.VS_AI) "AI WINS!" else "PLAYER 2 CONNECTS 4!"
                    else -> "DRAW GAME!"
                }
            )
        }
        if (s.setup.soundEnabled) {
            if (winner == 1) soundEngine.playCourtMatchVictory() else soundEngine.playGutterWhomp()
        }
        viewModelScope.launch {
            settingsRepository.updateGameBestScore(GameId.FOUR_IN_A_ROW, s.setup.gameMode.name, score)
        }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        _uiState.update { it.copy(phase = FourInARowPhase.COUNTDOWN, countdownSec = 3) }
        countdownJob = viewModelScope.launch {
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec == 1)
                delay(850L)
            }
            _uiState.update { it.copy(phase = FourInARowPhase.PLAYING, calloutText = "FLICK WRIST TO TOSS!") }
        }
    }

    fun stopGameLoop() {
        countdownJob?.cancel(); countdownJob = null
        aiJob?.cancel(); aiJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        soundEngine.release()
    }
}
