package com.kodersoft.games.barnyardblitz

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kodersoft.core.audio.ArcadeSoundEngine
import com.kodersoft.core.data.SettingsRepository
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.PostGameGestureTracker
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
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

class BarnyardBlitzViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = BarnyardBlitzGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    private val _uiState = MutableStateFlow(BarnyardUiState())
    val uiState: StateFlow<BarnyardUiState> = _uiState.asStateFlow()

    private val _liveArFrame = MutableStateFlow<ImageBitmap?>(null)
    val liveArFrame: StateFlow<ImageBitmap?> = _liveArFrame.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var cardJob: Job? = null

    fun updateSetup(transform: (BarnyardSetupConfig) -> BarnyardSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun updateLiveArFrame(frame: ImageBitmap?) { _liveArFrame.value = frame }

    fun applyLobbyCheckedInPlayers(names: List<String>) {
        if (names.isEmpty()) return
        _uiState.update { s ->
            s.copy(
                setup = s.setup.copy(
                    player1Name = names.firstOrNull()?.takeIf { it.isNotBlank() } ?: s.setup.player1Name,
                    player2Name = names.getOrNull(1)?.takeIf { it.isNotBlank() } ?: s.setup.player2Name
                )
            )
        }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        val setup = _uiState.value.setup
        val firstGame = BarnyardBlitzPhysics.nextMicroGame(1, setup.gameMode, setup.practiceGame)

        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.BARNYARD_BLITZ, setup.gameMode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) BarnyardPhase.INSTRUCTION_CARD else BarnyardPhase.CALIBRATING,
                    currentMicroGame = firstGame,
                    roundNumber = 1,
                    isTieBreaker = false,
                    speedMultiplier = 1f,
                    instructionSec = 3,
                    roundTimeRemainingSec = BarnyardBlitzPhysics.ROUND_DURATION_SEC,
                    p1RoundScore = 0f,
                    p2RoundScore = 0f,
                    p1Wins = 0,
                    p2Wins = 0,
                    bestScore = best,
                    roundWinnerText = null,
                    confetti = emptyList(),
                    calibrationProgress = if (skipCalibration) 1f else 0f
                )
            }
            if (skipCalibration) showInstructionCard() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == BarnyardPhase.CALIBRATING) showInstructionCard()
    }

    fun togglePause() {
        _uiState.update { s ->
            when (s.phase) {
                BarnyardPhase.PLAYING -> s.copy(phase = BarnyardPhase.PAUSED)
                BarnyardPhase.PAUSED -> s.copy(phase = BarnyardPhase.PLAYING)
                else -> s
            }
        }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun toggleBackdrop() {
        _uiState.update { s ->
            val next = if (s.setup.backdrop == BarnyardBackdrop.BARN_PARTY) BarnyardBackdrop.LIVE_AR else BarnyardBackdrop.BARN_PARTY
            s.copy(setup = s.setup.copy(backdrop = next))
        }
    }

    fun stopGameLoop() {
        loopJob?.cancel(); loopJob = null
        cardJob?.cancel(); cardJob = null
        _liveArFrame.value = null
    }

    fun onTouchBoost(normX: Float) {
        if (_uiState.value.phase != BarnyardPhase.PLAYING) return
        val isP2 = normX >= 0.5f
        _uiState.update { s ->
            val delta = 8f * s.speedMultiplier
            if (isP2) s.copy(p2RoundScore = s.p2RoundScore + delta) else s.copy(p1RoundScore = s.p1RoundScore + delta)
        }
        if (_uiState.value.setup.soundEnabled) soundEngine.playBumperBoing()
    }

    fun onPoseDetected(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot? = null) {
        val state = _uiState.value
        val nowMs = System.currentTimeMillis()
        if (state.phase == BarnyardPhase.CALIBRATING) {
            val calib = gestureProcessor.updateCalibration(p1Pose, p2Pose, nowMs)
            _uiState.update { it.copy(p1Pose = p1Pose, p2Pose = p2Pose, calibrationProgress = calib.progress, calibrationHint = calib.hint) }
            if (calib.completed) {
                if (state.setup.soundEnabled) soundEngine.playCalibrationSuccess()
                showInstructionCard()
            }
            return
        }
        if (state.phase == BarnyardPhase.GAME_OVER && state.setup.handsFreeMenuNav) {
            val post = postGameTracker.update(p1Pose, nowMs, allowOverhead = true, allowExitHome = true, handsFreeMode = true)
            if (post.overheadConfirmed) { startNewMatch(skipCalibration = true); return }
            if (post.exitHomeConfirmed) { stopGameLoop(); _exitHomeEvents.tryEmit(Unit); return }
        }
        _uiState.update { it.copy(p1Pose = p1Pose, p2Pose = p2Pose) }
    }

    private fun showInstructionCard() {
        cardJob?.cancel()
        if (loopJob == null) startLoop()
        gestureProcessor.resetRoundTrackers()
        cardJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    phase = BarnyardPhase.INSTRUCTION_CARD,
                    instructionSec = 3,
                    p1RoundScore = 0f,
                    p2RoundScore = 0f,
                    roundTimeRemainingSec = BarnyardBlitzPhysics.ROUND_DURATION_SEC,
                    roundWinnerText = null
                )
            }
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(instructionSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec <= 1)
                delay(850L)
            }
            _uiState.update { it.copy(phase = BarnyardPhase.PLAYING) }
        }
    }

    private fun startLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                delay(16L)
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
                lastNs = nowNs
                val s = _uiState.value
                if (s.phase == BarnyardPhase.PLAYING) {
                    val d1 = gestureProcessor.evaluateMicroGameDelta(s.p1Pose, 0, s.currentMicroGame, dt, s.speedMultiplier)
                    val d2 = gestureProcessor.evaluateMicroGameDelta(s.p2Pose, 1, s.currentMicroGame, dt, s.speedMultiplier)
                    val rem = (s.roundTimeRemainingSec - dt).coerceAtLeast(0f)
                    _uiState.update {
                        it.copy(
                            roundTimeRemainingSec = rem,
                            p1RoundScore = it.p1RoundScore + d1,
                            p2RoundScore = it.p2RoundScore + d2
                        )
                    }
                    if (rem <= 0f) completeRound()
                } else if (s.phase == BarnyardPhase.ROUND_RESULT || s.phase == BarnyardPhase.GAME_OVER) {
                    stepConfetti(dt)
                }
            }
        }
    }

    private fun stepConfetti(dt: Float) {
        _uiState.update { s ->
            val next = s.confetti.map { c ->
                val ny = (c.y + c.vy * dt).let { if (it > 1.05f) -0.05f else it }
                c.copy(x = (c.x + c.vx * dt).coerceIn(0f, 1f), y = ny)
            }
            s.copy(confetti = next)
        }
    }

    private fun spawnConfetti(): List<ConfettiParticle> {
        val colors = listOf(ArcadeGold, ArcadeMint, ArcadeAqua, ArcadeCoral)
        return List(40) {
            ConfettiParticle(
                x = random.nextFloat(),
                y = random.nextFloat() * 0.4f,
                vx = (random.nextFloat() - 0.5f) * 0.25f,
                vy = 0.25f + random.nextFloat() * 0.35f,
                color = colors[it % colors.size],
                size = 6f + random.nextFloat() * 8f
            )
        }
    }

    private fun completeRound() {
        val s = _uiState.value
        val winnerSlot = BarnyardBlitzPhysics.roundWinnerSlot(s.p1RoundScore, s.p2RoundScore)
        val nextP1Wins = s.p1Wins + if (winnerSlot == 1) 1 else 0
        val nextP2Wins = s.p2Wins + if (winnerSlot == 2) 1 else 0
        val winnerLabel = when (winnerSlot) {
            1 -> "${s.setup.player1Name} Wins Round ${s.roundNumber}!"
            2 -> "${s.setup.player2Name} Wins Round ${s.roundNumber}!"
            else -> "Round ${s.roundNumber} Tie!"
        }
        val crowned = nextP1Wins >= s.setup.gameMode.winsToCrown || nextP2Wins >= s.setup.gameMode.winsToCrown

        if (s.setup.soundEnabled) {
            if (crowned) soundEngine.playCourtMatchVictory() else soundEngine.playStrikeFanfare()
        }

        _uiState.update {
            it.copy(
                phase = if (crowned) BarnyardPhase.GAME_OVER else BarnyardPhase.ROUND_RESULT,
                p1Wins = nextP1Wins,
                p2Wins = nextP2Wins,
                roundWinnerText = winnerLabel,
                confetti = spawnConfetti()
            )
        }

        if (crowned) {
            val scoreMetric = maxOf(nextP1Wins, nextP2Wins) * 100 + maxOf(s.p1RoundScore.toInt(), s.p2RoundScore.toInt())
            viewModelScope.launch {
                settingsRepository.updateGameBestScore(GameId.BARNYARD_BLITZ, s.setup.gameMode.name, scoreMetric)
            }
        } else {
            cardJob?.cancel()
            cardJob = viewModelScope.launch {
                delay(2400L)
                val nextRound = s.roundNumber + 1
                val tieBreaker = BarnyardBlitzPhysics.isTieBreakerRound(nextP1Wins, nextP2Wins, s.setup.gameMode.winsToCrown)
                val nextMult = BarnyardBlitzPhysics.speedMultiplierForRound(nextP1Wins, nextP2Wins, s.setup.gameMode.winsToCrown)
                val nextGame = BarnyardBlitzPhysics.nextMicroGame(nextRound, s.setup.gameMode, s.setup.practiceGame)
                _uiState.update {
                    it.copy(
                        roundNumber = nextRound,
                        isTieBreaker = tieBreaker,
                        speedMultiplier = nextMult,
                        currentMicroGame = nextGame,
                        confetti = emptyList()
                    )
                }
                showInstructionCard()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        soundEngine.release()
    }
}
