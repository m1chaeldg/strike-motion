package com.kodersoft.games.posemimic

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

class PoseMimicViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = PoseMimicGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    private val _uiState = MutableStateFlow(PoseMimicUiState())
    val uiState: StateFlow<PoseMimicUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var latestMatchRatio = 0f

    fun updateSetup(transform: (PoseMimicSetupConfig) -> PoseMimicSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        latestMatchRatio = 0f
        val setup = _uiState.value.setup
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.POSE_MIMIC, setup.gameMode.name)
            val firstTarget = PoseMimicPhysics.targetPoses.random(random)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) PoseMimicPhase.COUNTDOWN else PoseMimicPhase.CALIBRATING,
                    countdownSec = 3,
                    score = 0,
                    p2Score = 0,
                    clearedCount = 0,
                    misses = 0,
                    timeRemainingSec = 60f,
                    poseTimerSec = 6f,
                    poseMaxTimerSec = 6f,
                    targetPose = firstTarget,
                    matchRatio = 0f,
                    holdProgressSec = 0f,
                    bestScore = best,
                    calloutText = null,
                    calibrationProgress = if (skipCalibration) 1f else 0f
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == PoseMimicPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == PoseMimicPhase.PLAYING) _uiState.update { it.copy(phase = PoseMimicPhase.PAUSED) }
        else if (current == PoseMimicPhase.PAUSED) _uiState.update { it.copy(phase = PoseMimicPhase.PLAYING) }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun onTouchMatch() {
        if (_uiState.value.phase == PoseMimicPhase.PLAYING) {
            latestMatchRatio = 0.95f
        }
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val nowMs = System.currentTimeMillis()
        val state = _uiState.value
        _uiState.update { it.copy(p1Pose = pose) }

        when (state.phase) {
            PoseMimicPhase.CALIBRATING -> {
                val res = gestureProcessor.updateCalibration(pose, nowMs)
                _uiState.update { it.copy(calibrationProgress = res.progress, calibrationHint = res.hint) }
                if (res.completed) beginCountdown()
            }
            PoseMimicPhase.PLAYING -> {
                latestMatchRatio = gestureProcessor.computeMatchRatio(pose, state.targetPose, nowMs)
            }
            PoseMimicPhase.GAME_OVER -> {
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
        _uiState.update { it.copy(phase = PoseMimicPhase.COUNTDOWN, countdownSec = 3) }
        countdownJob = viewModelScope.launch {
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec == 1)
                delay(850L)
            }
            _uiState.update { it.copy(phase = PoseMimicPhase.PLAYING, calloutText = "STRIKE THE POSE!") }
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
        if (s.phase != PoseMimicPhase.PLAYING) return

        val nextGlobalTime = if (s.setup.gameMode == PoseMimicMode.CLASSIC_WALL) s.timeRemainingSec else (s.timeRemainingSec - dtSec).coerceAtLeast(0f)
        val match = latestMatchRatio
        val nextHold = if (match >= PoseMimicPhysics.MATCH_THRESHOLD) s.holdProgressSec + dtSec else 0f

        if (nextHold >= PoseMimicPhysics.HOLD_DURATION_SEC) {
            val bonus = (s.poseTimerSec * 30f).toInt().coerceAtLeast(50)
            val pts = 150 + bonus
            val nextCleared = s.clearedCount + 1
            val nextMaxTimer = (6.0f - nextCleared * 0.2f).coerceAtLeast(3.0f)
            val nextPose = PoseMimicPhysics.targetPoses.filter { it.name != s.targetPose.name }.random(random)
            latestMatchRatio = 0f
            if (s.setup.soundEnabled) soundEngine.playStrikeFanfare()
            _uiState.update {
                it.copy(
                    score = it.score + pts,
                    p2Score = if (s.setup.gameMode == PoseMimicMode.MIRROR_DUEL_2P) it.p2Score + 120 else it.p2Score,
                    clearedCount = nextCleared,
                    poseTimerSec = nextMaxTimer,
                    poseMaxTimerSec = nextMaxTimer,
                    targetPose = nextPose,
                    matchRatio = 0f,
                    holdProgressSec = 0f,
                    timeRemainingSec = nextGlobalTime,
                    calloutText = "PERFECT! +$pts"
                )
            }
            return
        }

        val nextPoseTimer = s.poseTimerSec - dtSec
        if (nextPoseTimer <= 0f) {
            val nextMisses = s.misses + 1
            if (s.setup.soundEnabled) soundEngine.playGutterWhomp()
            if (s.setup.gameMode == PoseMimicMode.CLASSIC_WALL && nextMisses >= s.maxMisses) {
                finishMatch(s.score)
                return
            }
            val nextPose = PoseMimicPhysics.targetPoses.filter { it.name != s.targetPose.name }.random(random)
            latestMatchRatio = 0f
            _uiState.update {
                it.copy(
                    misses = nextMisses,
                    poseTimerSec = it.poseMaxTimerSec,
                    targetPose = nextPose,
                    matchRatio = 0f,
                    holdProgressSec = 0f,
                    timeRemainingSec = nextGlobalTime,
                    calloutText = "WALL HIT!"
                )
            }
            return
        }

        if (s.setup.gameMode != PoseMimicMode.CLASSIC_WALL && nextGlobalTime <= 0f) {
            finishMatch(s.score)
            return
        }

        _uiState.update {
            it.copy(
                matchRatio = match,
                holdProgressSec = nextHold,
                poseTimerSec = nextPoseTimer,
                timeRemainingSec = nextGlobalTime
            )
        }
    }

    private fun finishMatch(finalScore: Int) {
        stopGameLoop()
        val s = _uiState.value
        val best = maxOf(s.bestScore, finalScore)
        _uiState.update { it.copy(phase = PoseMimicPhase.GAME_OVER, bestScore = best, calloutText = "SHOWDOWN COMPLETE!") }
        if (s.setup.soundEnabled) soundEngine.playCourtMatchVictory()
        viewModelScope.launch {
            settingsRepository.updateGameBestScore(GameId.POSE_MIMIC, s.setup.gameMode.name, finalScore)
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
