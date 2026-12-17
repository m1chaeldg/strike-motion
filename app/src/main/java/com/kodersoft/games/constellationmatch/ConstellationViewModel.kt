package com.kodersoft.games.constellationmatch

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

class ConstellationViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = ConstellationGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    private val _uiState = MutableStateFlow(ConstellationUiState())
    val uiState: StateFlow<ConstellationUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var aiTimerSec = 0f

    fun updateSetup(transform: (ConstellationSetupConfig) -> ConstellationSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        aiTimerSec = 0f
        val setup = _uiState.value.setup
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.CONSTELLATION_MATCH, setup.gameMode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) ConstellationPhase.COUNTDOWN else ConstellationPhase.CALIBRATING,
                    countdownSec = 3,
                    score = 0,
                    p2Score = 0,
                    patternsCleared = 0,
                    timeRemainingSec = 60f,
                    pattern = ConstellationPhysics.generatePattern(0),
                    bestScore = best,
                    calloutText = null,
                    calibrationProgress = if (skipCalibration) 1f else 0f
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == ConstellationPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == ConstellationPhase.PLAYING) _uiState.update { it.copy(phase = ConstellationPhase.PAUSED) }
        else if (current == ConstellationPhase.PAUSED) _uiState.update { it.copy(phase = ConstellationPhase.PLAYING) }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun onTouchPoint(normX: Float, normY: Float) {
        if (_uiState.value.phase != ConstellationPhase.PLAYING) return
        applyAnchors(listOf(normX to normY), normX, normY, _uiState.value.rightHandX, _uiState.value.rightHandY)
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val nowMs = System.currentTimeMillis()
        val state = _uiState.value
        _uiState.update { it.copy(p1Pose = pose) }

        when (state.phase) {
            ConstellationPhase.CALIBRATING -> {
                val res = gestureProcessor.updateCalibration(pose, nowMs)
                _uiState.update { it.copy(calibrationProgress = res.progress, calibrationHint = res.hint) }
                if (res.completed) beginCountdown()
            }
            ConstellationPhase.PLAYING -> {
                val anchors = gestureProcessor.extractAnchors(pose, nowMs) ?: return
                val list = buildList {
                    add(anchors.leftWrist)
                    add(anchors.rightWrist)
                    anchors.head?.let { add(it) }
                }
                applyAnchors(list, anchors.leftWrist.first, anchors.leftWrist.second, anchors.rightWrist.first, anchors.rightWrist.second)
            }
            ConstellationPhase.GAME_OVER -> {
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

    private fun applyAnchors(anchors: List<Pair<Float, Float>>, lx: Float, ly: Float, rx: Float, ry: Float) {
        val s = _uiState.value
        val (updatedNodes, newlyConnected) = ConstellationPhysics.updateTouchedNodes(s.pattern.nodes, anchors)
        var score = s.score + newlyConnected * 50
        var cleared = s.patternsCleared
        var nextPattern = s.pattern.copy(nodes = updatedNodes)
        var callout = s.calloutText

        if (newlyConnected > 0 && s.setup.soundEnabled) soundEngine.playTennisHit(true)

        if (updatedNodes.all { it.connected }) {
            cleared++
            score += 200
            nextPattern = ConstellationPhysics.generatePattern(cleared)
            callout = "${s.pattern.name.uppercase()} COMPLETE! +200"
            if (s.setup.soundEnabled) soundEngine.playStrikeFanfare()
        }

        _uiState.update {
            it.copy(
                score = score,
                patternsCleared = cleared,
                pattern = nextPattern,
                leftHandX = lx,
                leftHandY = ly,
                rightHandX = rx,
                rightHandY = ry,
                calloutText = callout
            )
        }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        _uiState.update { it.copy(phase = ConstellationPhase.COUNTDOWN, countdownSec = 3) }
        countdownJob = viewModelScope.launch {
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec == 1)
                delay(850L)
            }
            _uiState.update { it.copy(phase = ConstellationPhase.PLAYING, calloutText = "CONNECT THE STARS!") }
            startLoop()
        }
    }

    private fun startLoop() {
        if (loopJob?.isActive == true) return
        loopJob = viewModelScope.launch {
            while (isActive) {
                delay(50L)
                val s = _uiState.value
                if (s.phase != ConstellationPhase.PLAYING) continue
                aiTimerSec += 0.05f
                val p2Add = if (s.setup.gameMode == ConstellationMode.SPLIT_RACE_2P && aiTimerSec >= 1.8f) {
                    aiTimerSec = 0f
                    100
                } else 0
                val nextTime = (s.timeRemainingSec - 0.05f).coerceAtLeast(0f)
                if (nextTime <= 0f) {
                    val best = maxOf(s.bestScore, s.score)
                    _uiState.update {
                        it.copy(
                            phase = ConstellationPhase.GAME_OVER,
                            timeRemainingSec = 0f,
                            p2Score = s.p2Score + p2Add,
                            bestScore = best,
                            calloutText = "STAR BLITZ COMPLETE!"
                        )
                    }
                    if (s.setup.soundEnabled) soundEngine.playCourtMatchVictory()
                    settingsRepository.updateGameBestScore(GameId.CONSTELLATION_MATCH, s.setup.gameMode.name, s.score)
                } else {
                    _uiState.update { it.copy(timeRemainingSec = nextTime, p2Score = s.p2Score + p2Add) }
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
