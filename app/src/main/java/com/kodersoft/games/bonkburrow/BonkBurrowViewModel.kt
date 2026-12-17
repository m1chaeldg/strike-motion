package com.kodersoft.games.bonkburrow

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kodersoft.core.audio.ArcadeSoundEngine
import com.kodersoft.core.audio.ArcadeVoiceAnnouncer
import com.kodersoft.core.data.SettingsRepository
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.PostGameGestureTracker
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

class BonkBurrowViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val voiceAnnouncer = ArcadeVoiceAnnouncer(application)
    private val gestureProcessor = BonkBurrowGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val random = Random(System.currentTimeMillis())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings()
    )

    private val _uiState = MutableStateFlow(BonkBurrowUiState())
    val uiState: StateFlow<BonkBurrowUiState> = _uiState.asStateFlow()

    private val _liveArFrame = MutableStateFlow<ImageBitmap?>(null)
    val liveArFrame: StateFlow<ImageBitmap?> = _liveArFrame.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var gameLoopJob: Job? = null
    private var countdownJob: Job? = null
    private var nextBurstId: Long = 1L
    private var spawnAccumulatorSec: Float = 0f
    private var touchMallet: MalletCursor? = null
    private var touchExpireMs: Long = 0L

    fun updateSetup(transform: (BonkBurrowSetupConfig) -> BonkBurrowSetupConfig) {
        _uiState.update { it.copy(setup = transform(it.setup)) }
    }

    fun setArenaAspectRatio(widthPx: Int, heightPx: Int) {
        if (widthPx > 0 && heightPx > 0) {
            val ratio = (widthPx.toFloat() / heightPx.toFloat()).coerceIn(0.45f, 2.5f)
            _uiState.update { it.copy(aspectRatio = ratio) }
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
            val mode = if (names.size >= 2) BonkBurrowGameMode.COMPETITIVE_2P else state.setup.gameMode
            state.copy(
                setup = state.setup.copy(
                    player1Name = p1,
                    player2Name = p2,
                    gameMode = mode
                )
            )
        }
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        stopGameLoop()
        gestureProcessor.resetAll()
        postGameTracker.reset()
        spawnAccumulatorSec = 0.6f
        touchMallet = null

        val setup = _uiState.value.setup
        val is2P = setup.gameMode == BonkBurrowGameMode.COMPETITIVE_2P
        val holes = BonkBurrowPhysics.buildHoles(setup.gridSize, is2P)
        val initialDuration = setup.gameMode.durationSec?.toFloat() ?: 0f

        viewModelScope.launch {
            val best = settingsRepository.getGameBestScore(GameId.BONK_BURROW, setup.gameMode.name)
            _uiState.update {
                it.copy(
                    phase = if (skipCalibration) BonkBurrowPhase.COUNTDOWN else BonkBurrowPhase.CALIBRATING,
                    countdownSec = 3,
                    elapsedSec = 0f,
                    timeRemainingSec = initialDuration,
                    p1Score = 0,
                    p2Score = 0,
                    p1Combo = 0,
                    p2Combo = 0,
                    p1BestCombo = 0,
                    p2BestCombo = 0,
                    p1Bonks = 0,
                    p2Bonks = 0,
                    misses = 0,
                    bestScore = best,
                    holes = holes,
                    mallets = emptyList(),
                    bursts = emptyList(),
                    screenShake = 0f,
                    calibrationProgress = if (skipCalibration) 1f else 0f,
                    calibrationHint = "Stand back so both wrists are clearly visible",
                    bannerText = null
                )
            }
            if (skipCalibration) {
                beginCountdown()
            } else {
                startSimulationLoop()
            }
        }
    }

    fun skipCalibration() {
        if (_uiState.value.phase == BonkBurrowPhase.CALIBRATING) {
            beginCountdown()
        }
    }

    fun togglePause() {
        _uiState.update { state ->
            when (state.phase) {
                BonkBurrowPhase.PLAYING -> state.copy(phase = BonkBurrowPhase.PAUSED)
                BonkBurrowPhase.PAUSED -> state.copy(phase = BonkBurrowPhase.PLAYING)
                else -> state
            }
        }
    }

    fun toggleSound() {
        _uiState.update { it.copy(setup = it.setup.copy(soundEnabled = !it.setup.soundEnabled)) }
    }

    fun toggleBackdrop() {
        _uiState.update { state ->
            val next = if (state.setup.backdrop == BonkBurrowBackdrop.MEADOW_BURROW) {
                BonkBurrowBackdrop.LIVE_AR
            } else {
                BonkBurrowBackdrop.MEADOW_BURROW
            }
            state.copy(setup = state.setup.copy(backdrop = next))
        }
    }

    fun stopGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = null
        countdownJob?.cancel()
        countdownJob = null
        _liveArFrame.value = null
    }

    fun onTouchBonk(normX: Float, normY: Float) {
        val state = _uiState.value
        val ownerSlot = if (state.setup.gameMode == BonkBurrowGameMode.COMPETITIVE_2P && normX >= 0.5f) 1 else 0
        touchMallet = MalletCursor(
            id = "touch",
            ownerSlot = ownerSlot,
            x = normX.coerceIn(0.02f, 0.98f),
            y = normY.coerceIn(0.02f, 0.98f),
            radiusSh = BonkBurrowPhysics.MALLET_RADIUS_SH,
            active = true
        )
        touchExpireMs = System.currentTimeMillis() + 180L
        if (state.phase == BonkBurrowPhase.PLAYING) {
            evaluateCollisions(listOf(touchMallet!!))
        }
    }

    fun onPoseDetected(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot? = null) {
        val state = _uiState.value
        val nowMs = System.currentTimeMillis()
        val is2P = state.setup.gameMode == BonkBurrowGameMode.COMPETITIVE_2P
        val mallets = gestureProcessor.extractMallets(p1Pose, p2Pose, is2P, nowMs)

        if (state.phase == BonkBurrowPhase.CALIBRATING) {
            val calib = gestureProcessor.updateCalibration(
                p1Pose = p1Pose,
                p2Pose = p2Pose,
                requireTwoPlayers = is2P,
                nowMs = nowMs
            )
            _uiState.update {
                it.copy(
                    p1Pose = p1Pose,
                    p2Pose = p2Pose,
                    mallets = mallets,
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

        if (state.phase == BonkBurrowPhase.GAME_OVER && state.setup.handsFreeMenuNav) {
            val post = postGameTracker.update(
                pose = p1Pose,
                nowMs = nowMs,
                allowOverhead = true,
                allowExitHome = true,
                handsFreeMode = true
            )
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

        _uiState.update { it.copy(p1Pose = p1Pose, p2Pose = p2Pose, mallets = mallets) }
    }

    private fun beginCountdown() {
        countdownJob?.cancel()
        if (gameLoopJob == null) startSimulationLoop()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(phase = BonkBurrowPhase.COUNTDOWN, countdownSec = 3) }
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(countdownSec = sec) }
                if (_uiState.value.setup.soundEnabled) soundEngine.playCountdownTick(sec <= 1)
                delay(850L)
            }
            _uiState.update { it.copy(phase = BonkBurrowPhase.PLAYING, countdownSec = 0, bannerText = "BONK!") }
            delay(450L)
            _uiState.update { it.copy(bannerText = null) }
        }
    }

    private fun startSimulationLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            var lastTickNs = System.nanoTime()
            while (isActive) {
                delay(16L) // ~60 FPS physics loop
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTickNs) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
                lastTickNs = nowNs

                val state = _uiState.value
                if (state.phase != BonkBurrowPhase.PLAYING) continue

                stepPhysics(dt)
            }
        }
    }

    private fun stepPhysics(dt: Float) {
        val current = _uiState.value
        val nowMs = System.currentTimeMillis()
        val activeMallets = buildList {
            addAll(current.mallets)
            val tm = touchMallet
            if (tm != null && nowMs <= touchExpireMs) add(tm)
        }

        var nextElapsed = current.elapsedSec + dt
        var nextRemaining = if (current.setup.gameMode.durationSec != null) {
            (current.timeRemainingSec - dt).coerceAtLeast(0f)
        } else {
            current.timeRemainingSec
        }
        var nextMisses = current.misses

        val updatedHoles = current.holes.map { hole ->
            when (hole.state) {
                HoleCritterState.EMPTY -> hole
                HoleCritterState.RISING -> {
                    val t = hole.stateElapsedSec + dt
                    val p = (t / BonkBurrowPhysics.RISE_DURATION_SEC).coerceIn(0f, 1f)
                    if (p >= 1f) {
                        hole.copy(state = HoleCritterState.EXPOSED, stateElapsedSec = 0f, popProgress = 1f)
                    } else {
                        hole.copy(stateElapsedSec = t, popProgress = p)
                    }
                }
                HoleCritterState.EXPOSED -> {
                    val t = hole.stateElapsedSec + dt
                    if (t >= hole.exposedDurationSec) {
                        hole.copy(state = HoleCritterState.RETREATING, stateElapsedSec = 0f)
                    } else {
                        hole.copy(stateElapsedSec = t, popProgress = 1f)
                    }
                }
                HoleCritterState.RETREATING -> {
                    val t = hole.stateElapsedSec + dt
                    val p = (1f - t / BonkBurrowPhysics.RETREAT_DURATION_SEC).coerceIn(0f, 1f)
                    if (p <= 0f) {
                        if (hole.critterType != CritterType.SPIKED &&
                            current.setup.gameMode == BonkBurrowGameMode.ENDLESS_SURVIVAL
                        ) {
                            nextMisses++
                        }
                        hole.copy(state = HoleCritterState.EMPTY, stateElapsedSec = 0f, popProgress = 0f)
                    } else {
                        hole.copy(stateElapsedSec = t, popProgress = p)
                    }
                }
                HoleCritterState.BONKED -> {
                    val t = hole.stateElapsedSec + dt
                    if (t >= BonkBurrowPhysics.BONKED_DURATION_SEC) {
                        hole.copy(state = HoleCritterState.EMPTY, stateElapsedSec = 0f, popProgress = 0f)
                    } else {
                        hole.copy(stateElapsedSec = t, popProgress = 0.35f)
                    }
                }
            }
        }.toMutableList()

        // Spawn new critters up to maxSimultaneousPopups
        spawnAccumulatorSec += dt
        val spawnInterval = BonkBurrowPhysics.spawnIntervalForElapsed(nextElapsed)
        val maxActive = BonkBurrowPhysics.maxSimultaneousPopups(nextElapsed)
        val is2P = current.setup.gameMode == BonkBurrowGameMode.COMPETITIVE_2P

        if (spawnAccumulatorSec >= spawnInterval) {
            spawnAccumulatorSec = 0f
            val activeCount = updatedHoles.count { it.state != HoleCritterState.EMPTY }
            if (activeCount < maxActive) {
                val dwellSec = BonkBurrowPhysics.dwellDurationForElapsed(nextElapsed)
                if (is2P) {
                    // Spawn symmetrically or fairly across P1 & P2 sides
                    for (slot in 0..1) {
                        val emptySide = updatedHoles.indices.filter {
                            updatedHoles[it].ownerSlot == slot && updatedHoles[it].state == HoleCritterState.EMPTY
                        }
                        if (emptySide.isNotEmpty()) {
                            val idx = emptySide[random.nextInt(emptySide.size)]
                            val type = BonkBurrowPhysics.pickCritterType(nextElapsed, random)
                            updatedHoles[idx] = updatedHoles[idx].copy(
                                state = HoleCritterState.RISING,
                                critterType = type,
                                stateElapsedSec = 0f,
                                exposedDurationSec = dwellSec,
                                popProgress = 0.05f
                            )
                        }
                    }
                } else {
                    val emptyIndices = updatedHoles.indices.filter { updatedHoles[it].state == HoleCritterState.EMPTY }
                    if (emptyIndices.isNotEmpty()) {
                        val idx = emptyIndices[random.nextInt(emptyIndices.size)]
                        val type = BonkBurrowPhysics.pickCritterType(nextElapsed, random)
                        updatedHoles[idx] = updatedHoles[idx].copy(
                            state = HoleCritterState.RISING,
                            critterType = type,
                            stateElapsedSec = 0f,
                            exposedDurationSec = dwellSec,
                            popProgress = 0.05f
                        )
                    }
                }
            }
        }

        val updatedBursts = current.bursts.mapNotNull { burst ->
            val age = burst.ageSec + dt
            if (age >= burst.maxAgeSec) null else burst.copy(ageSec = age)
        }

        val decayedShake = (current.screenShake - dt * 3.5f).coerceAtLeast(0f)

        _uiState.update {
            it.copy(
                elapsedSec = nextElapsed,
                timeRemainingSec = nextRemaining,
                misses = nextMisses,
                holes = updatedHoles,
                bursts = updatedBursts,
                screenShake = decayedShake
            )
        }

        if (activeMallets.isNotEmpty()) {
            evaluateCollisions(activeMallets)
        }

        val latest = _uiState.value
        val timeOut = latest.setup.gameMode.durationSec != null && latest.timeRemainingSec <= 0f
        val survivalOver = latest.setup.gameMode == BonkBurrowGameMode.ENDLESS_SURVIVAL &&
            latest.misses >= latest.maxMisses

        if (timeOut || survivalOver) {
            finishMatch()
        }
    }

    private fun evaluateCollisions(mallets: List<MalletCursor>) {
        val state = _uiState.value
        if (state.phase != BonkBurrowPhase.PLAYING) return

        var p1Score = state.p1Score
        var p2Score = state.p2Score
        var p1Combo = state.p1Combo
        var p2Combo = state.p2Combo
        var p1Best = state.p1BestCombo
        var p2Best = state.p2BestCombo
        var p1Bonks = state.p1Bonks
        var p2Bonks = state.p2Bonks
        var timeRem = state.timeRemainingSec
        var shake = state.screenShake
        val newBursts = state.bursts.toMutableList()
        var anyHit = false

        val holes = state.holes.map { hole ->
            if (hole.state != HoleCritterState.EXPOSED) return@map hole
            val hitter = mallets.firstOrNull { mallet ->
                (state.setup.gameMode != BonkBurrowGameMode.COMPETITIVE_2P || mallet.ownerSlot == hole.ownerSlot) &&
                    BonkBurrowPhysics.isMalletOverlappingCritter(
                        malletX = mallet.x,
                        malletY = mallet.y,
                        malletRadiusSh = mallet.radiusSh,
                        holeX = hole.x,
                        holeY = hole.y,
                        aspectRatio = state.aspectRatio
                    )
            } ?: return@map hole

            anyHit = true
            val isSpike = hole.critterType == CritterType.SPIKED
            if (hitter.ownerSlot == 0) {
                if (isSpike) {
                    p1Combo = 0
                    p1Score = (p1Score + hole.critterType.basePoints).coerceAtLeast(0)
                    if (state.setup.gameMode.durationSec != null) {
                        timeRem = (timeRem - BonkBurrowPhysics.SPIKE_TIME_PENALTY_SEC).coerceAtLeast(0f)
                    }
                } else {
                    p1Combo++
                    p1Best = maxOf(p1Best, p1Combo)
                    p1Bonks++
                    p1Score += BonkBurrowPhysics.scoreForBonk(hole.critterType, p1Combo)
                }
            } else {
                if (isSpike) {
                    p2Combo = 0
                    p2Score = (p2Score + hole.critterType.basePoints).coerceAtLeast(0)
                    if (state.setup.gameMode.durationSec != null) {
                        timeRem = (timeRem - BonkBurrowPhysics.SPIKE_TIME_PENALTY_SEC).coerceAtLeast(0f)
                    }
                } else {
                    p2Combo++
                    p2Best = maxOf(p2Best, p2Combo)
                    p2Bonks++
                    p2Score += BonkBurrowPhysics.scoreForBonk(hole.critterType, p2Combo)
                }
            }

            shake = if (isSpike || hole.critterType == CritterType.GOLDEN) 0.9f else 0.45f
            val burstText = when (hole.critterType) {
                CritterType.NORMAL -> "BONK!"
                CritterType.GOLDEN -> "GOLDEN 2X!"
                CritterType.SPIKED -> "SPIKE! -3s"
            }
            val burstColor = when (hole.critterType) {
                CritterType.NORMAL -> ArcadeMint
                CritterType.GOLDEN -> ArcadeGold
                CritterType.SPIKED -> ArcadeCoral
            }
            newBursts.add(
                ComicBonkBurst(
                    id = nextBurstId++,
                    x = hole.x,
                    y = hole.y - 0.06f,
                    text = burstText,
                    color = burstColor
                )
            )
            if (state.setup.soundEnabled) {
                when (hole.critterType) {
                    CritterType.NORMAL -> soundEngine.playBalloonPop(maxOf(p1Combo, p2Combo))
                    CritterType.GOLDEN -> soundEngine.playBalloonGoldenPop()
                    CritterType.SPIKED -> soundEngine.playBalloonOops()
                }
            }

            hole.copy(state = HoleCritterState.BONKED, stateElapsedSec = 0f, popProgress = 0.35f)
        }

        if (anyHit) {
            _uiState.update {
                it.copy(
                    p1Score = p1Score,
                    p2Score = p2Score,
                    p1Combo = p1Combo,
                    p2Combo = p2Combo,
                    p1BestCombo = p1Best,
                    p2BestCombo = p2Best,
                    p1Bonks = p1Bonks,
                    p2Bonks = p2Bonks,
                    timeRemainingSec = timeRem,
                    holes = holes,
                    bursts = newBursts,
                    screenShake = shake
                )
            }
        }
    }

    private fun finishMatch() {
        stopGameLoop()
        val state = _uiState.value
        val topScore = maxOf(state.p1Score, state.p2Score)
        val best = maxOf(state.bestScore, topScore)
        _uiState.update { it.copy(phase = BonkBurrowPhase.GAME_OVER, bestScore = best) }
        if (state.setup.soundEnabled) {
            soundEngine.playBalloonVictory()
        }
        viewModelScope.launch {
            settingsRepository.updateGameBestScore(GameId.BONK_BURROW, state.setup.gameMode.name, topScore)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        soundEngine.release()
    }
}
