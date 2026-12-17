package com.kodersoft.games.puddlehopper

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

class PuddleHopperViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = PuddleHopperGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    private val _uiState = MutableStateFlow(PuddleHopperUiState())
    val uiState: StateFlow<PuddleHopperUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var nextId = 1L
    private var bubbleSpawnTimer = 0f

    fun updateSetup(transform: (PuddleHopperSetupConfig) -> PuddleHopperSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        bubbleSpawnTimer = 0f
        val setup = _uiState.value.setup
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.PUDDLE_HOPPER, setup.gameMode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) PuddleHopperPhase.COUNTDOWN else PuddleHopperPhase.CALIBRATING,
                    countdownSec = 3,
                    score = 0,
                    splashCount = 0,
                    combo = 0,
                    rainbowProgress = 0f,
                    timeRemainingSec = 60f,
                    bubbles = List(4) { spawnBubble() },
                    splashes = emptyList(),
                    bestScore = best,
                    calloutText = null,
                    calibrationProgress = if (skipCalibration) 1f else 0f
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == PuddleHopperPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == PuddleHopperPhase.PLAYING) _uiState.update { it.copy(phase = PuddleHopperPhase.PAUSED) }
        else if (current == PuddleHopperPhase.PAUSED) _uiState.update { it.copy(phase = PuddleHopperPhase.PLAYING) }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun onTouchSplash(normX: Float, normY: Float) {
        if (_uiState.value.phase != PuddleHopperPhase.PLAYING) return
        triggerSplash()
        popBubblesAt(listOf(normX to normY))
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val nowMs = System.currentTimeMillis()
        val state = _uiState.value
        _uiState.update { it.copy(p1Pose = pose) }

        when (state.phase) {
            PuddleHopperPhase.CALIBRATING -> {
                val res = gestureProcessor.updateCalibration(pose, nowMs)
                _uiState.update { it.copy(calibrationProgress = res.progress, calibrationHint = res.hint) }
                if (res.completed) beginCountdown()
            }
            PuddleHopperPhase.PLAYING -> {
                val input = gestureProcessor.processInput(pose, nowMs) ?: return
                if (input.jumpTriggered) triggerSplash()
                val hands = listOfNotNull(input.leftHand, input.rightHand)
                if (hands.isNotEmpty()) popBubblesAt(hands)
            }
            PuddleHopperPhase.GAME_OVER -> {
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

    private fun triggerSplash() {
        val s = _uiState.value
        val nextCombo = s.combo + 1
        val pts = PuddleHopperPhysics.scoreSplash(nextCombo)
        val newParticles = List(8) {
            SplashParticle(
                id = nextId++,
                x = 0.5f,
                y = 0.78f,
                vx = (random.nextFloat() - 0.5f) * 0.7f,
                vy = -0.35f - random.nextFloat() * 0.4f
            )
        }
        if (s.setup.soundEnabled) soundEngine.playTennisHit(true)
        _uiState.update {
            it.copy(
                score = it.score + pts,
                splashCount = it.splashCount + 1,
                combo = nextCombo,
                rainbowProgress = (it.rainbowProgress + 0.08f).coerceAtMost(1f),
                splashes = it.splashes + newParticles,
                calloutText = "SPLASH! +$pts"
            )
        }
    }

    private fun popBubblesAt(hands: List<Pair<Float, Float>>) {
        val s = _uiState.value
        var poppedCount = 0
        val remaining = s.bubbles.filter { b ->
            val hit = hands.any { (hx, hy) -> PuddleHopperPhysics.isBubblePopped(b, hx, hy) }
            if (hit) poppedCount++
            !hit
        }
        if (poppedCount > 0) {
            if (s.setup.soundEnabled) soundEngine.playStrikeFanfare()
            _uiState.update {
                it.copy(
                    score = it.score + poppedCount * 60,
                    bubbles = remaining,
                    rainbowProgress = (it.rainbowProgress + poppedCount * 0.06f).coerceAtMost(1f),
                    calloutText = "POP! +${poppedCount * 60}"
                )
            }
        }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        _uiState.update { it.copy(phase = PuddleHopperPhase.COUNTDOWN, countdownSec = 3) }
        countdownJob = viewModelScope.launch {
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec == 1)
                delay(850L)
            }
            _uiState.update { it.copy(phase = PuddleHopperPhase.PLAYING, calloutText = "JUMP & SPLASH!") }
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
        if (s.phase != PuddleHopperPhase.PLAYING) return

        val movedBubbles = s.bubbles
            .map { PuddleHopperPhysics.stepBubble(it, dtSec) }
            .filter { it.y > -0.1f }
            .toMutableList()

        bubbleSpawnTimer += dtSec
        if (bubbleSpawnTimer >= 1.1f && movedBubbles.size < 7) {
            bubbleSpawnTimer = 0f
            movedBubbles.add(spawnBubble())
        }

        val nextSplashes = s.splashes.mapNotNull { sp ->
            if (sp.ageSec + dtSec > 0.7f) null
            else sp.copy(
                x = sp.x + sp.vx * dtSec,
                y = sp.y + sp.vy * dtSec,
                vy = sp.vy + 1.2f * dtSec,
                ageSec = sp.ageSec + dtSec
            )
        }

        val nextTime = (s.timeRemainingSec - dtSec).coerceAtLeast(0f)
        if (nextTime <= 0f) {
            val best = maxOf(s.bestScore, s.score)
            _uiState.update {
                it.copy(
                    phase = PuddleHopperPhase.GAME_OVER,
                    timeRemainingSec = 0f,
                    bubbles = emptyList(),
                    splashes = emptyList(),
                    bestScore = best,
                    calloutText = "SPLASH PARTY OVER!"
                )
            }
            if (s.setup.soundEnabled) soundEngine.playCourtMatchVictory()
            viewModelScope.launch {
                settingsRepository.updateGameBestScore(GameId.PUDDLE_HOPPER, s.setup.gameMode.name, s.score)
            }
        } else {
            _uiState.update {
                it.copy(
                    timeRemainingSec = nextTime,
                    bubbles = movedBubbles,
                    splashes = nextSplashes
                )
            }
        }
    }

    private fun spawnBubble(): FloatingBubble {
        return FloatingBubble(
            id = nextId++,
            x = 0.16f + random.nextFloat() * 0.68f,
            y = 0.85f,
            vy = -0.14f - random.nextFloat() * 0.10f
        )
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
