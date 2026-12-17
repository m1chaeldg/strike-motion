package com.kodersoft.games.hoopstreak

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

class HoopStreakViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = HoopStreakGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    private val _uiState = MutableStateFlow(HoopUiState())
    val uiState: StateFlow<HoopUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var nextId = 1L

    fun updateSetup(transform: (HoopSetupConfig) -> HoopSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        val setup = _uiState.value.setup
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.HOOP_STREAK, setup.gameMode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) HoopPhase.COUNTDOWN else HoopPhase.CALIBRATING,
                    countdownSec = 3,
                    elapsedSec = 0f,
                    timeRemainingSec = HoopStreakPhysics.DURATION_SEC,
                    shotsTaken = 0,
                    hoopX = 0.50f,
                    p1Score = 0,
                    p2Score = 0,
                    streak = 0,
                    isOnFire = false,
                    isPrimed = false,
                    bestScore = best,
                    balls = emptyList(),
                    calloutText = null,
                    calibrationProgress = if (skipCalibration) 1f else 0f
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == HoopPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        _uiState.update { s ->
            when (s.phase) {
                HoopPhase.PLAYING -> s.copy(phase = HoopPhase.PAUSED)
                HoopPhase.PAUSED -> s.copy(phase = HoopPhase.PLAYING)
                else -> s
            }
        }
    }

    fun toggleSound() { _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) } }

    fun stopGameLoop() {
        loopJob?.cancel(); loopJob = null
        countdownJob?.cancel(); countdownJob = null
    }

    fun onTouchShoot(normX: Float) {
        if (_uiState.value.phase != HoopPhase.PLAYING) return
        launchBall(slot = 0, aimX = normX.coerceIn(0.15f, 0.85f), power = 0.85f)
    }

    private fun launchBall(slot: Int, aimX: Float, power: Float) {
        val s = _uiState.value
        val nextShots = s.shotsTaken + 1
        val isMoney = HoopStreakPhysics.isMoneyBallShot(nextShots)
        val vx = (aimX - 0.50f) * 0.55f
        val vy = -0.95f * power - 0.25f
        val ball = HoopBall(nextId++, slot, x = 0.50f, y = 0.82f, z = 0f, vx = vx, vy = vy, isMoneyBall = isMoney)
        _uiState.update { it.copy(shotsTaken = nextShots, balls = it.balls + ball) }
        if (s.setup.soundEnabled) soundEngine.playRollRelease()
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val state = _uiState.value
        val nowMs = System.currentTimeMillis()
        if (state.phase == HoopPhase.CALIBRATING) {
            val calib = gestureProcessor.updateCalibration(pose, nowMs)
            _uiState.update { it.copy(p1Pose = pose, calibrationProgress = calib.progress, calibrationHint = calib.hint) }
            if (calib.completed) {
                if (state.setup.soundEnabled) soundEngine.playCalibrationSuccess()
                beginCountdown()
            }
            return
        }
        if (state.phase == HoopPhase.GAME_OVER && state.setup.handsFreeMenuNav) {
            val post = postGameTracker.update(pose, nowMs, allowOverhead = true, allowExitHome = true, handsFreeMode = true)
            if (post.overheadConfirmed) { startNewMatch(skipCalibration = true); return }
            if (post.exitHomeConfirmed) { stopGameLoop(); _exitHomeEvents.tryEmit(Unit); return }
        }
        val trig = gestureProcessor.processShot(pose, nowMs)
        _uiState.update { it.copy(p1Pose = pose, isPrimed = trig.isPrimed) }
        if (state.phase == HoopPhase.PLAYING && trig.fired) {
            launchBall(0, trig.aimX, trig.power)
        }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        if (loopJob == null) startLoop()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(phase = HoopPhase.COUNTDOWN, countdownSec = 3) }
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec <= 1)
                delay(750L)
            }
            _uiState.update { it.copy(phase = HoopPhase.PLAYING, countdownSec = 0) }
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
                if (_uiState.value.phase == HoopPhase.PLAYING) stepPhysics(dt)
            }
        }
    }

    private fun stepPhysics(dt: Float) {
        val s = _uiState.value
        val nextElapsed = s.elapsedSec + dt
        val nextRem = if (s.setup.gameMode == HoopGameMode.THREE_POINT_RACK) s.timeRemainingSec else (s.timeRemainingSec - dt).coerceAtLeast(0f)
        val hoopX = HoopStreakPhysics.hoopXForElapsed(nextElapsed)

        var score = s.p1Score
        var streak = s.streak
        var callout = s.calloutText
        val remainingBalls = mutableListOf<HoopBall>()

        for (b in s.balls) {
            val adv = HoopStreakPhysics.advanceBall(b, dt)
            if (adv.z >= 10f) {
                if (HoopStreakPhysics.isSwish(adv.x, adv.y, hoopX, s.hoopY)) {
                    streak++
                    val pts = HoopStreakPhysics.pointsForMake(adv.isMoneyBall, streak)
                    score += pts
                    callout = if (streak >= 3) "ON FIRE! +$pts" else "SWISH! +$pts"
                    if (s.setup.soundEnabled) soundEngine.playBalloonGoldenPop()
                } else {
                    streak = 0
                    callout = "RIM OUT!"
                    if (s.setup.soundEnabled) soundEngine.playPaddleBounce()
                }
            } else {
                remainingBalls.add(adv)
            }
        }

        _uiState.update {
            it.copy(
                elapsedSec = nextElapsed,
                timeRemainingSec = nextRem,
                hoopX = hoopX,
                p1Score = score,
                streak = streak,
                isOnFire = streak >= 3,
                balls = remainingBalls,
                calloutText = callout
            )
        }

        val timeOut = s.setup.gameMode != HoopGameMode.THREE_POINT_RACK && nextRem <= 0f
        val rackDone = s.setup.gameMode == HoopGameMode.THREE_POINT_RACK && s.shotsTaken >= s.rackTotalShots && remainingBalls.isEmpty()
        if (timeOut || rackDone) finishMatch()
    }

    private fun finishMatch() {
        stopGameLoop()
        val s = _uiState.value
        val best = maxOf(s.bestScore, s.p1Score)
        _uiState.update { it.copy(phase = HoopPhase.GAME_OVER, bestScore = best) }
        if (s.setup.soundEnabled) soundEngine.playCourtMatchVictory()
        viewModelScope.launch {
            settingsRepository.updateGameBestScore(GameId.HOOP_STREAK, s.setup.gameMode.name, s.p1Score)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        soundEngine.release()
    }
}
