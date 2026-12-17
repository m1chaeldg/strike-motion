package com.kodersoft.games.chompfrenzy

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

class ChompFrenzyViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = ChompFrenzyGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    private val _uiState = MutableStateFlow(ChompFrenzyUiState())
    val uiState: StateFlow<ChompFrenzyUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var nextItemId = 1L
    private var p1ChompQueued = false
    private var aiTimerSec = 0f

    fun updateSetup(transform: (ChompFrenzySetupConfig) -> ChompFrenzySetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        p1ChompQueued = false
        aiTimerSec = 0f
        val setup = _uiState.value.setup
        val hippos = listOf(
            HippoSlot(0, "You", 0.14f, 0.86f),
            HippoSlot(1, "Bot Blue", 0.14f, 0.14f),
            HippoSlot(2, "Bot Gold", 0.86f, 0.14f),
            HippoSlot(3, "Bot Mint", 0.86f, 0.86f)
        )
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.CHOMP_FRENZY, setup.gameMode.name)
            val initialItems = List(14) { spawnItem(setup.gameMode) }
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) ChompFrenzyPhase.COUNTDOWN else ChompFrenzyPhase.CALIBRATING,
                    countdownSec = 3,
                    timeRemainingSec = 45f,
                    hippos = hippos,
                    items = initialItems,
                    bestScore = best,
                    calloutText = null,
                    calibrationProgress = if (skipCalibration) 1f else 0f
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == ChompFrenzyPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == ChompFrenzyPhase.PLAYING) _uiState.update { it.copy(phase = ChompFrenzyPhase.PAUSED) }
        else if (current == ChompFrenzyPhase.PAUSED) _uiState.update { it.copy(phase = ChompFrenzyPhase.PLAYING) }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun onTouchChomp() {
        if (_uiState.value.phase == ChompFrenzyPhase.PLAYING) {
            p1ChompQueued = true
        }
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val nowMs = System.currentTimeMillis()
        val state = _uiState.value
        _uiState.update { it.copy(p1Pose = pose) }

        when (state.phase) {
            ChompFrenzyPhase.CALIBRATING -> {
                val res = gestureProcessor.updateCalibration(pose, nowMs)
                _uiState.update { it.copy(calibrationProgress = res.progress, calibrationHint = res.hint) }
                if (res.completed) beginCountdown()
            }
            ChompFrenzyPhase.PLAYING -> {
                if (gestureProcessor.detectChompCycle(pose, nowMs)) {
                    p1ChompQueued = true
                }
            }
            ChompFrenzyPhase.GAME_OVER -> {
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
        _uiState.update { it.copy(phase = ChompFrenzyPhase.COUNTDOWN, countdownSec = 3) }
        countdownJob = viewModelScope.launch {
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec == 1)
                delay(850L)
            }
            _uiState.update { it.copy(phase = ChompFrenzyPhase.PLAYING, calloutText = "CHOMP THE PIT!") }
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
        if (s.phase != ChompFrenzyPhase.PLAYING) return

        aiTimerSec += dtSec
        val triggerAi = if (aiTimerSec >= 0.72f) { aiTimerSec = 0f; true } else false

        val hippos = s.hippos.mapIndexed { idx, h ->
            val stun = (h.stunSec - dtSec).coerceAtLeast(0f)
            var ext = (h.neckExtension - dtSec * 3.4f).coerceAtLeast(0f)
            if (stun <= 0f) {
                if (idx == 0 && p1ChompQueued) {
                    ext = 1f
                    p1ChompQueued = false
                } else if (idx > 0 && triggerAi && random.nextFloat() < 0.65f) {
                    ext = 1f
                }
            }
            h.copy(neckExtension = ext, stunSec = stun)
        }.toMutableList()

        var callout = s.calloutText
        val remainingItems = mutableListOf<PitItem>()
        for (item in s.items) {
            val moved = ChompFrenzyPhysics.stepItem(item, dtSec)
            var eaten = false
            for (i in hippos.indices) {
                if (ChompFrenzyPhysics.isSwallowed(hippos[i], moved)) {
                    eaten = true
                    if (moved.type == PitItemType.PEPPER) {
                        hippos[i] = hippos[i].copy(stunSec = ChompFrenzyPhysics.PEPPER_STUN_SEC, neckExtension = 0f)
                        if (i == 0) callout = "SPICY PEPPER! STUNNED!"
                        if (s.setup.soundEnabled && i == 0) soundEngine.playGutterWhomp()
                    } else {
                        val pts = ChompFrenzyPhysics.pointsForItem(moved.type)
                        hippos[i] = hippos[i].copy(score = hippos[i].score + pts)
                        if (i == 0) {
                            callout = if (moved.type == PitItemType.GOLDEN) "GOLDEN MARBLE +3!" else "CHOMP +1"
                            if (s.setup.soundEnabled) soundEngine.playTennisHit(moved.type == PitItemType.GOLDEN)
                        }
                    }
                    break
                }
            }
            if (!eaten) remainingItems.add(moved)
        }

        while (remainingItems.size < 14) {
            remainingItems.add(spawnItem(s.setup.gameMode))
        }

        val nextTime = (s.timeRemainingSec - dtSec).coerceAtLeast(0f)
        if (nextTime <= 0f) {
            val p1Score = hippos.firstOrNull()?.score ?: 0
            val best = maxOf(s.bestScore, p1Score)
            _uiState.update {
                it.copy(
                    phase = ChompFrenzyPhase.GAME_OVER,
                    timeRemainingSec = 0f,
                    hippos = hippos,
                    items = emptyList(),
                    bestScore = best,
                    calloutText = "CHOMP TIME UP!"
                )
            }
            if (s.setup.soundEnabled) soundEngine.playCourtMatchVictory()
            viewModelScope.launch {
                settingsRepository.updateGameBestScore(GameId.CHOMP_FRENZY, s.setup.gameMode.name, p1Score)
            }
        } else {
            _uiState.update {
                it.copy(
                    timeRemainingSec = nextTime,
                    hippos = hippos,
                    items = remainingItems,
                    calloutText = callout
                )
            }
        }
    }

    private fun spawnItem(mode: ChompFrenzyMode): PitItem {
        val roll = random.nextFloat()
        val type = when {
            roll < 0.14f -> PitItemType.PEPPER
            roll < (if (mode == ChompFrenzyMode.GOLDEN_RUSH) 0.55f else 0.30f) -> PitItemType.GOLDEN
            else -> PitItemType.MARBLE
        }
        return PitItem(
            id = nextItemId++,
            x = 0.35f + random.nextFloat() * 0.30f,
            y = 0.35f + random.nextFloat() * 0.30f,
            vx = (random.nextFloat() - 0.5f) * 0.38f,
            vy = (random.nextFloat() - 0.5f) * 0.38f,
            type = type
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
