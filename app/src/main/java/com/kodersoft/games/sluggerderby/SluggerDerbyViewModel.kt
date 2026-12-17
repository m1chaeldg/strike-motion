package com.kodersoft.games.sluggerderby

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

class SluggerDerbyViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = SluggerDerbyGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    private val _uiState = MutableStateFlow(SluggerUiState())
    val uiState: StateFlow<SluggerUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var nextId = 1L
    private var pitchDelaySec = 0.6f

    fun updateSetup(transform: (SluggerSetupConfig) -> SluggerSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        pitchDelaySec = 0.6f
        val setup = _uiState.value.setup
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.SLUGGER_DERBY, setup.gameMode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) SluggerPhase.COUNTDOWN else SluggerPhase.CALIBRATING,
                    countdownSec = 3,
                    score = 0,
                    homeRuns = 0,
                    outs = 0,
                    lastDistanceFt = 0,
                    longestHrFt = 0,
                    bestScore = best,
                    windX = (random.nextFloat() - 0.5f) * 1.4f,
                    pitch = null,
                    hitTrails = emptyList(),
                    calloutText = null,
                    calibrationProgress = if (skipCalibration) 1f else 0f
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == SluggerPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        _uiState.update { s ->
            when (s.phase) {
                SluggerPhase.PLAYING -> s.copy(phase = SluggerPhase.PAUSED)
                SluggerPhase.PAUSED -> s.copy(phase = SluggerPhase.PLAYING)
                else -> s
            }
        }
    }

    fun toggleSound() { _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) } }

    fun stopGameLoop() {
        loopJob?.cancel(); loopJob = null
        countdownJob?.cancel(); countdownJob = null
    }

    fun onTouchSwing() {
        if (_uiState.value.phase == SluggerPhase.PLAYING) {
            performSwing(2.3f)
        }
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val state = _uiState.value
        val nowMs = System.currentTimeMillis()
        if (state.phase == SluggerPhase.CALIBRATING) {
            val calib = gestureProcessor.updateCalibration(pose, nowMs)
            _uiState.update { it.copy(p1Pose = pose, calibrationProgress = calib.progress, calibrationHint = calib.hint) }
            if (calib.completed) {
                if (state.setup.soundEnabled) soundEngine.playCalibrationSuccess()
                beginCountdown()
            }
            return
        }
        if (state.phase == SluggerPhase.GAME_OVER && state.setup.handsFreeMenuNav) {
            val post = postGameTracker.update(pose, nowMs, allowOverhead = true, allowExitHome = true, handsFreeMode = true)
            if (post.overheadConfirmed) { startNewMatch(skipCalibration = true); return }
            if (post.exitHomeConfirmed) { stopGameLoop(); _exitHomeEvents.tryEmit(Unit); return }
        }
        _uiState.update { it.copy(p1Pose = pose) }
        val swingSpeed = gestureProcessor.detectSwingSpeed(pose, nowMs)
        if (state.phase == SluggerPhase.PLAYING && swingSpeed != null) {
            performSwing(swingSpeed)
        }
    }

    private fun performSwing(batSpeedShPerSec: Float) {
        val s = _uiState.value
        val pitch = s.pitch ?: return
        val outcome = SluggerDerbyPhysics.evaluateSwing(pitch.z, batSpeedShPerSec, s.windX)
        if (!outcome.contacted) {
            if (s.setup.soundEnabled) soundEngine.playRollRelease()
            return
        }

        val nextHrs = s.homeRuns + if (outcome.isHomeRun) 1 else 0
        val nextOuts = s.outs + if (outcome.isHomeRun) 0 else 1
        val pts = if (outcome.isHomeRun) outcome.distanceFt else 25
        val trail = HitBallTrail(nextId++, pitch.x, pitch.y, outcome.exitVx, -0.75f, outcome.isHomeRun)
        if (s.setup.soundEnabled) {
            if (outcome.isHomeRun) soundEngine.playStrikeFanfare() else soundEngine.playTennisHit(true)
        }

        _uiState.update {
            it.copy(
                score = it.score + pts,
                homeRuns = nextHrs,
                outs = nextOuts,
                lastDistanceFt = outcome.distanceFt,
                longestHrFt = maxOf(it.longestHrFt, if (outcome.isHomeRun) outcome.distanceFt else 0),
                pitch = null,
                hitTrails = it.hitTrails + trail,
                calloutText = if (outcome.isHomeRun) "HOME RUN! ${outcome.distanceFt} FT!" else "OUT! (${outcome.distanceFt} FT)"
            )
        }
        pitchDelaySec = 0.85f
        if (nextOuts >= s.maxOuts) finishMatch()
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        if (loopJob == null) startLoop()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(phase = SluggerPhase.COUNTDOWN, countdownSec = 3) }
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec <= 1)
                delay(750L)
            }
            _uiState.update { it.copy(phase = SluggerPhase.PLAYING, countdownSec = 0) }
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
                if (_uiState.value.phase == SluggerPhase.PLAYING) stepPhysics(dt)
            }
        }
    }

    private fun stepPhysics(dt: Float) {
        val s = _uiState.value
        var pitch = s.pitch
        var outs = s.outs
        var callout = s.calloutText

        if (pitch != null) {
            val adv = SluggerDerbyPhysics.advancePitch(pitch, dt)
            if (adv.z <= -0.8f) {
                outs++
                callout = "STRIKE OUT!"
                pitch = null
                pitchDelaySec = 0.85f
                if (s.setup.soundEnabled) soundEngine.playGutterWhomp()
            } else {
                pitch = adv
            }
        } else {
            pitchDelaySec -= dt
            if (pitchDelaySec <= 0f) {
                val pType = PitchType.entries[random.nextInt(PitchType.entries.size)]
                pitch = IncomingPitch(nextId++, pType)
            }
        }

        val trails = s.hitTrails.mapNotNull { t ->
            if (t.ageSec + dt > 1.2f) null
            else t.copy(x = t.x + t.vx * dt, y = t.y + t.vy * dt, ageSec = t.ageSec + dt)
        }

        _uiState.update {
            it.copy(outs = outs, pitch = pitch, hitTrails = trails, calloutText = callout)
        }

        if (outs >= s.maxOuts) finishMatch()
    }

    private fun finishMatch() {
        stopGameLoop()
        val s = _uiState.value
        val best = maxOf(s.bestScore, s.score)
        _uiState.update { it.copy(phase = SluggerPhase.GAME_OVER, bestScore = best) }
        if (s.setup.soundEnabled) soundEngine.playCourtMatchVictory()
        viewModelScope.launch {
            settingsRepository.updateGameBestScore(GameId.SLUGGER_DERBY, s.setup.gameMode.name, s.score)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        soundEngine.release()
    }
}
