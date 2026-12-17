package com.kodersoft.games.netguardian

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

class NetGuardianViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = NetGuardianGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings()
    )

    private val _uiState = MutableStateFlow(NetGuardianUiState())
    val uiState: StateFlow<NetGuardianUiState> = _uiState.asStateFlow()

    private val _liveArFrame = MutableStateFlow<ImageBitmap?>(null)
    val liveArFrame: StateFlow<ImageBitmap?> = _liveArFrame.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var gameLoopJob: Job? = null
    private var countdownJob: Job? = null
    private var nextId: Long = 1L
    private var spawnAccumulatorSec: Float = 0f
    private var touchCapsule: LimbCapsule? = null
    private var touchExpireMs: Long = 0L

    fun updateSetup(transform: (NetGuardianSetupConfig) -> NetGuardianSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun setArenaAspectRatio(widthPx: Int, heightPx: Int) {
        if (widthPx > 0 && heightPx > 0) {
            _uiState.update { it.copy(aspectRatio = (widthPx.toFloat() / heightPx.toFloat()).coerceIn(0.45f, 2.5f)) }
        }
    }

    fun updateLiveArFrame(frame: ImageBitmap?) {
        _liveArFrame.value = frame
    }

    fun applyLobbyCheckedInPlayers(names: List<String>) {
        if (names.isEmpty()) return
        _uiState.update { state ->
            val p1 = names.firstOrNull()?.takeIf { it.isNotBlank() } ?: state.setup.player1Name
            val p2 = names.getOrNull(1)?.takeIf { it.isNotBlank() } ?: state.setup.player2Name
            val mode = if (names.size >= 2) NetGuardianGameMode.SHARED_GOAL_2P else state.setup.gameMode
            state.copy(setup = state.setup.copy(player1Name = p1, player2Name = p2, gameMode = mode))
        }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        spawnAccumulatorSec = 1.0f
        touchCapsule = null

        val mode = _uiState.value.setup.gameMode
        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.NET_GUARDIAN, mode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) NetGuardianPhase.COUNTDOWN else NetGuardianPhase.CALIBRATING,
                    countdownSec = 3,
                    elapsedSec = 0f,
                    score = 0,
                    saves = 0,
                    catches = 0,
                    goalsConceded = 0,
                    shotsFaced = 0,
                    streak = 0,
                    bestScore = best,
                    shots = emptyList(),
                    decoys = emptyList(),
                    capsules = emptyList(),
                    bursts = emptyList(),
                    calibrationProgress = if (skipCalibration) 1f else 0f,
                    bannerText = null
                )
            }
            if (skipCalibration) beginCountdown() else startSimulationLoop()
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == NetGuardianPhase.CALIBRATING) beginCountdown()
    }

    fun togglePause() {
        _uiState.update { s ->
            when (s.phase) {
                NetGuardianPhase.PLAYING -> s.copy(phase = NetGuardianPhase.PAUSED)
                NetGuardianPhase.PAUSED -> s.copy(phase = NetGuardianPhase.PLAYING)
                else -> s
            }
        }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun toggleBackdrop() {
        _uiState.update { s ->
            val next = if (s.setup.backdrop == NetGuardianBackdrop.STADIUM_NET) NetGuardianBackdrop.LIVE_AR else NetGuardianBackdrop.STADIUM_NET
            s.copy(setup = s.setup.copy(backdrop = next))
        }
    }

    fun stopGameLoop() {
        gameLoopJob?.cancel(); gameLoopJob = null
        countdownJob?.cancel(); countdownJob = null
        _liveArFrame.value = null
    }

    fun onTouchDive(normX: Float, normY: Float) {
        touchCapsule = LimbCapsule(
            id = "touch_glove",
            ownerSlot = 0,
            x0 = normX.coerceIn(0.05f, 0.95f),
            y0 = normY.coerceIn(0.10f, 0.90f),
            x1 = normX.coerceIn(0.05f, 0.95f),
            y1 = normY.coerceIn(0.10f, 0.90f),
            radiusSh = 0.08f,
            isHand = true
        )
        touchExpireMs = System.currentTimeMillis() + 300L
    }

    fun onPoseDetected(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot? = null) {
        val state = _uiState.value
        val nowMs = System.currentTimeMillis()
        val is2P = state.setup.gameMode == NetGuardianGameMode.SHARED_GOAL_2P
        val capsules = gestureProcessor.extractCapsules(p1Pose, p2Pose, is2P, nowMs)

        if (state.phase == NetGuardianPhase.CALIBRATING) {
            val calib = gestureProcessor.updateCalibration(p1Pose, p2Pose, is2P, nowMs)
            _uiState.update {
                it.copy(
                    p1Pose = p1Pose,
                    p2Pose = p2Pose,
                    capsules = capsules,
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

        if (state.phase == NetGuardianPhase.GAME_OVER && state.setup.handsFreeMenuNav) {
            val post = postGameTracker.update(p1Pose, nowMs, allowOverhead = true, allowExitHome = true, handsFreeMode = true)
            if (post.overheadConfirmed) {
                startNewMatch(skipCalibration = true)
                return
            }
            if (post.exitHomeConfirmed) {
                stopGameLoop()
                _exitHomeEvents.tryEmit(Unit)
                return
            }
        }

        _uiState.update { it.copy(p1Pose = p1Pose, p2Pose = p2Pose, capsules = capsules) }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        if (gameLoopJob == null) startSimulationLoop()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(phase = NetGuardianPhase.COUNTDOWN, countdownSec = 3) }
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec <= 1)
                delay(800L)
            }
            if (_uiState.value.setup.soundEnabled) soundEngine.playSoccerWhistle()
            _uiState.update { it.copy(phase = NetGuardianPhase.PLAYING, countdownSec = 0, bannerText = "DEFEND!") }
            delay(450L)
            _uiState.update { it.copy(bannerText = null) }
        }
    }

    private fun startSimulationLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            var lastTickNs = System.nanoTime()
            while (isActive) {
                delay(16L)
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTickNs) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
                lastTickNs = nowNs
                if (_uiState.value.phase == NetGuardianPhase.PLAYING) {
                    stepPhysics(dt)
                }
            }
        }
    }

    private fun stepPhysics(dt: Float) {
        val current = _uiState.value
        val nowMs = System.currentTimeMillis()
        val activeCapsules = buildList {
            addAll(current.capsules)
            val tc = touchCapsule
            if (tc != null && nowMs <= touchExpireMs) add(tc)
        }

        val nextElapsed = current.elapsedSec + dt
        var score = current.score
        var saves = current.saves
        var catches = current.catches
        var conceded = current.goalsConceded
        var shotsFaced = current.shotsFaced
        var streak = current.streak
        val newBursts = current.bursts.mapNotNull { b ->
            val age = b.ageSec + dt
            if (age >= b.maxAgeSec) null else b.copy(ageSec = age)
        }.toMutableList()

        val remainingShots = mutableListOf<IncomingShot>()
        for (shot in current.shots) {
            val advanced = NetGuardianPhysics.advanceShot(shot, dt)
            if (advanced.z <= 0f) {
                shotsFaced++
                val eval = NetGuardianPhysics.evaluateSave(advanced.currentX, advanced.currentY, activeCapsules, current.aspectRatio)
                if (eval.saved) {
                    saves++
                    streak++
                    val pts = when {
                        eval.isTwoHandCatch -> { catches++; 25 }
                        eval.isHandSave -> 15
                        else -> 10
                    } + (streak.coerceAtMost(5) * 2)
                    score += pts
                    val label = when {
                        eval.isTwoHandCatch -> "CLEAN CATCH! +$pts"
                        eval.isHandSave -> "FINGERTIP SAVE! +$pts"
                        else -> "BODY BLOCK! +$pts"
                    }
                    newBursts.add(NetCalloutBurst(nextId++, advanced.currentX, advanced.currentY, label, if (eval.isTwoHandCatch) ArcadeGold else ArcadeMint))
                    if (current.setup.soundEnabled) soundEngine.playSoccerSave()
                } else {
                    conceded++
                    streak = 0
                    newBursts.add(NetCalloutBurst(nextId++, advanced.currentX, advanced.currentY, "GOAL CONCEDED!", ArcadeCoral))
                    if (current.setup.soundEnabled) soundEngine.playSoccerGoal()
                }
            } else {
                remainingShots.add(advanced)
            }
        }

        val remainingDecoys = current.decoys.mapNotNull { d ->
            val ttl = d.ttlSec - dt
            if (ttl <= 0f) null else d.copy(ttlSec = ttl)
        }.toMutableList()

        val canSpawnMore = current.setup.gameMode != NetGuardianGameMode.PENALTY_SHOOTOUT ||
            (shotsFaced + remainingShots.size) < current.totalShootoutShots

        spawnAccumulatorSec += dt
        val interval = NetGuardianPhysics.spawnIntervalForElapsed(nextElapsed)
        if (canSpawnMore && spawnAccumulatorSec >= interval) {
            spawnAccumulatorSec = 0f
            val spin = NetGuardianPhysics.pickSpinType(nextElapsed, random)
            val startX = 0.35f + random.nextFloat() * 0.30f
            val startY = 0.38f + random.nextFloat() * 0.14f
            val targetX = 0.16f + random.nextFloat() * 0.68f
            val targetY = 0.22f + random.nextFloat() * 0.58f
            val curveAmp = if (spin == ShotSpinType.STRAIGHT) 0f else (random.nextFloat() * 0.18f - 0.09f)
            remainingShots.add(
                IncomingShot(
                    id = nextId++,
                    startX = startX,
                    startY = startY,
                    targetX = targetX,
                    targetY = targetY,
                    z = NetGuardianPhysics.START_Z,
                    speedZPerSec = NetGuardianPhysics.shotSpeedZForElapsed(nextElapsed),
                    spinType = spin,
                    curveAmplitude = curveAmp
                )
            )
            if (nextElapsed > 14f && random.nextFloat() < 0.35f) {
                remainingDecoys.add(DecoyStriker(nextId++, 0.20f + random.nextFloat() * 0.60f, 0.42f))
            }
        }

        _uiState.update {
            it.copy(
                elapsedSec = nextElapsed,
                score = score,
                saves = saves,
                catches = catches,
                goalsConceded = conceded,
                shotsFaced = shotsFaced,
                streak = streak,
                shots = remainingShots,
                decoys = remainingDecoys,
                bursts = newBursts
            )
        }

        val isShootoutDone = current.setup.gameMode == NetGuardianGameMode.PENALTY_SHOOTOUT &&
            shotsFaced >= current.totalShootoutShots && remainingShots.isEmpty()
        val isEndlessOver = current.setup.gameMode == NetGuardianGameMode.ENDLESS_SWARM &&
            conceded >= current.maxConcededEndless

        if (isShootoutDone || isEndlessOver) {
            finishMatch()
        }
    }

    private fun finishMatch() {
        stopGameLoop()
        val state = _uiState.value
        val best = maxOf(state.bestScore, state.score)
        _uiState.update { it.copy(phase = NetGuardianPhase.GAME_OVER, bestScore = best) }
        if (state.setup.soundEnabled) soundEngine.playCourtMatchVictory()
        viewModelScope.launch {
            settingsRepository.updateGameBestScore(GameId.NET_GUARDIAN, state.setup.gameMode.name, state.score)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        soundEngine.release()
    }
}
