package com.kodersoft.games.reflexlab

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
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

class ReflexLabViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = ReflexLabGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings()
    )

    private val _uiState = MutableStateFlow(ReflexUiState())
    val uiState: StateFlow<ReflexUiState> = _uiState.asStateFlow()

    private val _liveArFrame = MutableStateFlow<ImageBitmap?>(null)
    val liveArFrame: StateFlow<ImageBitmap?> = _liveArFrame.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var countdownJob: Job? = null
    private var nextId = 1L
    private var spawnAcc = 0f
    private var touchPoint: Pair<Float, Float>? = null
    private var touchExpireMs = 0L

    fun updateSetup(transform: (ReflexSetupConfig) -> ReflexSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun setArenaAspectRatio(w: Int, h: Int) {
        if (w > 0 && h > 0) _uiState.update { it.copy(aspectRatio = (w.toFloat() / h.toFloat()).coerceIn(0.45f, 2.5f)) }
    }

    fun updateLiveArFrame(frame: ImageBitmap?) { _liveArFrame.value = frame }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        spawnAcc = 0.8f
        touchPoint = null
        val setup = _uiState.value.setup
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.REFLEX_LAB, setup.gameMode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) ReflexPhase.COUNTDOWN else ReflexPhase.CALIBRATING,
                    activeDrill = setup.selectedDrill,
                    countdownSec = 3,
                    elapsedSec = 0f,
                    timeRemainingSec = ReflexLabPhysics.DURATION_SEC,
                    score = 0,
                    combo = 0,
                    bestScore = best,
                    boxes = emptyList(),
                    lasers = emptyList(),
                    coneTargetLeft = true,
                    calibrationProgress = if (skipCalibration) 1f else 0f
                )
            }
            if (skipCalibration) beginCountdown() else startLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == ReflexPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        _uiState.update { s ->
            when (s.phase) {
                ReflexPhase.PLAYING -> s.copy(phase = ReflexPhase.PAUSED)
                ReflexPhase.PAUSED -> s.copy(phase = ReflexPhase.PLAYING)
                else -> s
            }
        }
    }

    fun toggleSound() { _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) } }

    fun toggleBackdrop() {
        _uiState.update { s ->
            val next = if (s.setup.backdrop == ReflexBackdrop.NEON_LAB) ReflexBackdrop.LIVE_AR else ReflexBackdrop.NEON_LAB
            s.copy(setup = s.setup.copy(backdrop = next))
        }
    }

    fun stopGameLoop() {
        loopJob?.cancel(); loopJob = null
        countdownJob?.cancel(); countdownJob = null
        _liveArFrame.value = null
    }

    fun onTouchInput(normX: Float, normY: Float) {
        touchPoint = normX.coerceIn(0.05f, 0.95f) to normY.coerceIn(0.05f, 0.95f)
        touchExpireMs = System.currentTimeMillis() + 250L
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val state = _uiState.value
        val nowMs = System.currentTimeMillis()
        val body = gestureProcessor.extractBody(pose, nowMs)

        if (state.phase == ReflexPhase.CALIBRATING) {
            val calib = gestureProcessor.updateCalibration(pose, nowMs)
            _uiState.update {
                it.copy(
                    p1Pose = pose,
                    wristCursors = body.wrists,
                    hipMid = body.hipMid,
                    headPos = body.headPos,
                    calibrationProgress = calib.progress,
                    calibrationHint = calib.hint
                )
            }
            if (calib.completed) {
                if (state.setup.soundEnabled) soundEngine.playCalibrationSuccess()
                beginCountdown()
            }
            return
        }

        if (state.phase == ReflexPhase.GAME_OVER && state.setup.handsFreeMenuNav) {
            val post = postGameTracker.update(pose, nowMs, allowOverhead = true, allowExitHome = true, handsFreeMode = true)
            if (post.overheadConfirmed) { startNewMatch(skipCalibration = true); return }
            if (post.exitHomeConfirmed) { stopGameLoop(); _exitHomeEvents.tryEmit(Unit); return }
        }

        _uiState.update {
            it.copy(p1Pose = pose, wristCursors = body.wrists, hipMid = body.hipMid, headPos = body.headPos)
        }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        if (loopJob == null) startLoop()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(phase = ReflexPhase.COUNTDOWN, countdownSec = 3) }
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec <= 1)
                delay(750L)
            }
            _uiState.update { it.copy(phase = ReflexPhase.PLAYING, countdownSec = 0) }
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
                if (_uiState.value.phase == ReflexPhase.PLAYING) stepPhysics(dt)
            }
        }
    }

    private fun stepPhysics(dt: Float) {
        val current = _uiState.value
        val nowMs = System.currentTimeMillis()
        val nextElapsed = current.elapsedSec + dt
        val nextRem = (current.timeRemainingSec - dt).coerceAtLeast(0f)
        val drill = ReflexLabPhysics.drillForElapsed(current.setup.gameMode, current.setup.selectedDrill, nextElapsed)

        val tp = touchPoint?.takeIf { nowMs <= touchExpireMs }
        val activeCursors = buildList {
            addAll(current.wristCursors)
            if (tp != null) add(tp)
        }
        val activeHipX = tp?.first ?: current.hipMid?.first
        val activeHeadY = tp?.second ?: current.headPos?.second
        val activeHipY = tp?.second ?: current.hipMid?.second

        var score = current.score
        var combo = current.combo
        var coneLeft = current.coneTargetLeft
        var boxes = current.boxes
        var lasers = current.lasers

        when (drill) {
            ReflexDrill.BOX_TOUCH -> {
                lasers = emptyList()
                val kept = mutableListOf<ReflexBoxTarget>()
                for (b in boxes) {
                    val ttl = b.ttlSec - dt
                    if (ttl <= 0f) continue
                    val hit = activeCursors.any { (cx, cy) -> ReflexLabPhysics.isPointInBox(cx, cy, b, current.aspectRatio) }
                    if (hit) {
                        combo++
                        score += 10 + (combo.coerceAtMost(10))
                        if (current.setup.soundEnabled) soundEngine.playBalloonPop(combo)
                    } else {
                        kept.add(b.copy(ttlSec = ttl))
                    }
                }
                spawnAcc += dt
                if (spawnAcc >= ReflexLabPhysics.boxSpawnIntervalForElapsed(nextElapsed) && kept.size < 4) {
                    spawnAcc = 0f
                    kept.add(ReflexBoxTarget(nextId++, 0.16f + random.nextFloat() * 0.68f, 0.22f + random.nextFloat() * 0.58f))
                }
                boxes = kept
            }
            ReflexDrill.LASER_DODGE -> {
                boxes = emptyList()
                val kept = mutableListOf<ReflexLaser>()
                for (l in lasers) {
                    val ny = l.y + l.vy * dt
                    if (ny < 0.05f || ny > 0.95f) {
                        if (!l.scored) {
                            combo++
                            score += 15
                            if (current.setup.soundEnabled) soundEngine.playPowerBoost()
                        }
                        continue
                    }
                    val hit = ReflexLabPhysics.isBodyHitByLaser(activeHeadY, activeHipY, l)
                    if (hit) {
                        combo = 0
                        if (current.setup.soundEnabled) soundEngine.playBalloonOops()
                    } else {
                        kept.add(l.copy(y = ny))
                    }
                }
                spawnAcc += dt
                if (spawnAcc >= 1.5f && kept.size < 2) {
                    spawnAcc = 0f
                    val fromTop = random.nextBoolean()
                    val spd = ReflexLabPhysics.laserSpeedForElapsed(nextElapsed)
                    kept.add(ReflexLaser(nextId++, y = if (fromTop) 0.12f else 0.88f, vy = if (fromTop) spd else -spd))
                }
                lasers = kept
            }
            ReflexDrill.CONE_SPRINT -> {
                boxes = emptyList()
                lasers = emptyList()
                if (activeHipX != null && ReflexLabPhysics.isInConeZone(activeHipX, coneLeft)) {
                    combo++
                    score += 20
                    coneLeft = !coneLeft
                    if (current.setup.soundEnabled) soundEngine.playBrickBreak(combo)
                }
            }
        }

        _uiState.update {
            it.copy(
                activeDrill = drill,
                elapsedSec = nextElapsed,
                timeRemainingSec = nextRem,
                score = score,
                combo = combo,
                boxes = boxes,
                lasers = lasers,
                coneTargetLeft = coneLeft
            )
        }

        if (nextRem <= 0f) finishMatch()
    }

    private fun finishMatch() {
        stopGameLoop()
        val s = _uiState.value
        val best = maxOf(s.bestScore, s.score)
        _uiState.update { it.copy(phase = ReflexPhase.GAME_OVER, bestScore = best) }
        if (s.setup.soundEnabled) soundEngine.playCourtMatchVictory()
        viewModelScope.launch {
            settingsRepository.updateGameBestScore(GameId.REFLEX_LAB, s.setup.gameMode.name, s.score)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        soundEngine.release()
    }
}
