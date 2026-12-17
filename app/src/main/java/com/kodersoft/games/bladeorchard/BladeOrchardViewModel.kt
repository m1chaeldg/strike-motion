package com.kodersoft.games.bladeorchard

import android.app.Application
import android.os.SystemClock
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kodersoft.core.audio.ArcadeSoundEngine
import com.kodersoft.core.data.BowlerProfileEntity
import com.kodersoft.core.data.BowlingDatabase
import com.kodersoft.core.data.ScoreRepository
import com.kodersoft.core.data.SettingsRepository
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.CameraLensOption
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.PostGameGestureTracker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.random.Random

class BladeOrchardViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val bowlingRepository = ScoreRepository(BowlingDatabase.getInstance(application).bowlingDao())
    private val soundEngine = ArcadeSoundEngine()
    private val gestureProcessor = BladeOrchardGestureProcessor()
    private val postGameTracker = PostGameGestureTracker()

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings()
    )

    private val _setupConfig = MutableStateFlow(BladeOrchardSetupConfig())
    val setupConfig: StateFlow<BladeOrchardSetupConfig> = _setupConfig.asStateFlow()

    private val _uiState = MutableStateFlow(BladeOrchardUiState())
    val uiState: StateFlow<BladeOrchardUiState> = _uiState.asStateFlow()

    private val _liveArFrame = MutableStateFlow<ImageBitmap?>(null)
    val liveArFrame: StateFlow<ImageBitmap?> = _liveArFrame.asStateFlow()

    private var gameLoopJob: Job? = null
    private var nextEntityId = 1L
    private var arenaAspectRatio = 16f / 9f
    private var p1VolleyTimerSec = 0.6f
    private var p2VolleyTimerSec = 0.6f
    private var countdownAccumSec = 0f
    private var resultSavedForMatch = false

    // Combo Blitz tracking per handId
    private data class HandComboTracker(
        var count: Int = 0,
        var lastSliceMs: Long = 0L,
        var lastX: Float = 0.5f,
        var lastY: Float = 0.5f
    )
    private val handComboTrackers = mutableMapOf<String, HandComboTracker>()

    // Touch-drag fallback cursor
    private var touchPrevX = 0.5f
    private var touchPrevY = 0.5f
    private var touchLastMs = 0L
    private val touchTrail = ArrayDeque<BladeTrailPoint>()

    // Dwell button targets registered by ArenaScreen
    @Volatile
    private var dwellTargets: List<DwellButtonTarget> = emptyList()
    var onDwellExitToHome: (() -> Unit)? = null

    init {
        viewModelScope.launch {
            settings.collect { appSettings ->
                _uiState.update {
                    it.copy(
                        soundEnabled = appSettings.soundEnabled,
                        cameraLens = appSettings.cameraLens,
                        mirrorTracking = appSettings.mirrorTracking,
                        isFrontCamera = appSettings.cameraLens == CameraLensOption.FRONT
                    )
                }
            }
        }
    }

    fun seedFromSavedProfiles(profiles: List<BowlerProfileEntity>, defaultUserName: String?) {
        val p1 = profiles.getOrNull(0)?.name ?: defaultUserName?.takeIf { it.isNotBlank() } ?: "Player 1"
        val p2 = profiles.getOrNull(1)?.name ?: "Player 2"
        _setupConfig.update { current ->
            current.copy(
                player1Name = if (current.player1Name == "Player 1") p1 else current.player1Name,
                player2Name = if (current.player2Name == "Player 2") p2 else current.player2Name
            )
        }
    }

    fun applyLobbyCheckedInPlayers(names: List<String>) {
        if (names.isEmpty()) return
        _setupConfig.update { current ->
            current.copy(
                player1Name = names[0],
                player2Name = names.getOrNull(1) ?: current.player2Name,
                playerMode = if (names.size >= 2 && current.playerMode == BladeOrchardPlayerMode.SOLO_1P) {
                    BladeOrchardPlayerMode.COOP_2P
                } else current.playerMode
            )
        }
    }

    fun selectGameMode(mode: BladeOrchardGameMode) {
        _setupConfig.update { it.copy(gameMode = mode) }
    }

    fun selectPlayerMode(mode: BladeOrchardPlayerMode) {
        _setupConfig.update { it.copy(playerMode = mode) }
    }

    fun selectBackdrop(backdrop: BladeOrchardBackdrop) {
        _setupConfig.update { it.copy(backdrop = backdrop) }
    }

    fun updatePlayerName(index: Int, name: String) {
        val sanitized = name.take(18)
        _setupConfig.update {
            if (index == 1) it.copy(player1Name = sanitized) else it.copy(player2Name = sanitized)
        }
    }

    fun setArenaAspectRatio(aspectRatio: Float) {
        if (aspectRatio in 0.3f..3.0f) {
            arenaAspectRatio = aspectRatio
        }
    }

    fun setDwellTargets(targets: List<DwellButtonTarget>) {
        dwellTargets = targets
    }

    fun startNewMatch(skipCalibration: Boolean = false) {
        val cfg = _setupConfig.value
        gestureProcessor.resetAll()
        postGameTracker.reset()
        handComboTrackers.clear()
        touchTrail.clear()
        p1VolleyTimerSec = 0.5f
        p2VolleyTimerSec = 0.5f
        countdownAccumSec = 0f
        resultSavedForMatch = false

        val initialPhase = if (skipCalibration) BladeOrchardPhase.COUNTDOWN else BladeOrchardPhase.CALIBRATING
        val duration = cfg.gameMode.durationSec?.toFloat() ?: 0f

        viewModelScope.launch {
            val bestScore = settingsRepository.getBladeOrchardBestScore(cfg.gameMode.name)
            _uiState.update {
                BladeOrchardUiState(
                    setup = cfg,
                    phase = initialPhase,
                    countdownSec = 3,
                    timeRemainingSec = duration,
                    bestScoreForMode = bestScore,
                    isFrontCamera = it.isFrontCamera,
                    cameraLens = it.cameraLens,
                    mirrorTracking = it.mirrorTracking,
                    touchFallbackEnabled = it.touchFallbackEnabled,
                    soundEnabled = it.soundEnabled
                )
            }
            startGameLoop()
        }
    }

    fun skipCalibration() {
        _uiState.update {
            if (it.phase == BladeOrchardPhase.CALIBRATING) {
                it.copy(phase = BladeOrchardPhase.COUNTDOWN, countdownSec = 3, calibrationProgress = 1f)
            } else it
        }
        countdownAccumSec = 0f
    }

    fun rematch() {
        startNewMatch(skipCalibration = true)
    }

    fun togglePause() {
        _uiState.update { state ->
            when (state.phase) {
                BladeOrchardPhase.PLAYING -> {
                    gestureProcessor.resetDwell()
                    state.copy(phase = BladeOrchardPhase.PAUSED, hoveredButtonId = null, dwellProgress = 0f)
                }
                BladeOrchardPhase.PAUSED -> {
                    gestureProcessor.resetDwell()
                    state.copy(phase = BladeOrchardPhase.PLAYING, hoveredButtonId = null, dwellProgress = 0f)
                }
                else -> state
            }
        }
    }

    fun flipCameraLens() {
        viewModelScope.launch {
            settingsRepository.flipCameraLens()
        }
    }

    fun toggleTouchFallback() {
        _uiState.update { it.copy(touchFallbackEnabled = !it.touchFallbackEnabled) }
    }

    fun toggleLiveRoomAr() {
        val next = if (_setupConfig.value.backdrop == BladeOrchardBackdrop.DOJO) {
            BladeOrchardBackdrop.LIVE_AR
        } else {
            BladeOrchardBackdrop.DOJO
        }
        _setupConfig.update { it.copy(backdrop = next) }
        _uiState.update { it.copy(setup = it.setup.copy(backdrop = next)) }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        _uiState.update { it.copy(soundEnabled = next) }
        viewModelScope.launch { settingsRepository.setSoundEnabled(next) }
    }

    fun onLiveCameraFrame(bitmap: ImageBitmap?) {
        _liveArFrame.value = bitmap
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        onDualPoseDetected(pose, null)
    }

    fun onDualPoseDetected(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot?) {
        val state = _uiState.value
        val nowMs = SystemClock.elapsedRealtime()
        val twoPlayers = state.setup.playerMode.playerCount >= 2

        val cursors = gestureProcessor.processPoses(
            p1Pose = p1Pose,
            p2Pose = p2Pose,
            twoPlayers = twoPlayers,
            aspectRatio = arenaAspectRatio,
            nowMs = nowMs
        )

        if (state.phase == BladeOrchardPhase.CALIBRATING) {
            val cal = gestureProcessor.updateCalibration(
                p1Pose = p1Pose,
                p2Pose = p2Pose,
                requireTwoPlayers = twoPlayers,
                nowMs = nowMs
            )
            _uiState.update {
                it.copy(
                    p1Pose = p1Pose,
                    p2Pose = p2Pose,
                    cursors = cursors,
                    calibrationProgress = cal.progress,
                    calibrationHint = cal.hint,
                    phase = if (cal.completed) BladeOrchardPhase.COUNTDOWN else BladeOrchardPhase.CALIBRATING
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                p1Pose = p1Pose,
                p2Pose = p2Pose,
                cursors = if (it.touchFallbackEnabled) it.cursors else cursors
            )
        }

        if (state.phase == BladeOrchardPhase.PLAYING && !state.touchFallbackEnabled) {
            processCursorSlices(cursors, nowMs)
        } else if (state.phase == BladeOrchardPhase.PAUSED || state.phase == BladeOrchardPhase.GAME_OVER) {
            val dwell = gestureProcessor.updateDwellSelection(cursors, dwellTargets, nowMs)
            val post = if (state.phase == BladeOrchardPhase.GAME_OVER) {
                postGameTracker.update(
                    pose = p1Pose ?: p2Pose,
                    nowMs = nowMs,
                    allowOverhead = true,
                    allowExitHome = true,
                    handsFreeMode = settings.value.handsFreeMode
                )
            } else null
            _uiState.update {
                it.copy(
                    hoveredButtonId = dwell.hoveredButtonId,
                    dwellProgress = dwell.progress,
                    overheadHoldProgress = post?.overheadProgress ?: 0f,
                    exitHomeHoldProgress = post?.exitHomeProgress ?: 0f
                )
            }
            if (post?.overheadConfirmed == true) {
                rematch()
                return
            }
            if (post?.exitHomeConfirmed == true) {
                onDwellExitToHome?.invoke()
                return
            }
            when (dwell.triggeredButtonId) {
                "resume" -> togglePause()
                "rematch" -> rematch()
                "home" -> onDwellExitToHome?.invoke()
            }
        }
    }

    fun onTouchSliceStart(x: Float, y: Float) {
        touchPrevX = x.coerceIn(0f, 1f)
        touchPrevY = y.coerceIn(0f, 1f)
        touchLastMs = SystemClock.elapsedRealtime()
        touchTrail.clear()
        touchTrail.addLast(BladeTrailPoint(touchPrevX, touchPrevY, touchLastMs, 2.5f))
    }

    fun onTouchSliceMove(x: Float, y: Float) {
        val state = _uiState.value
        if (state.phase != BladeOrchardPhase.PLAYING) return
        val nowMs = SystemClock.elapsedRealtime()
        val nx = x.coerceIn(0f, 1f)
        val ny = y.coerceIn(0f, 1f)
        val dtSec = ((nowMs - touchLastMs).coerceAtLeast(1L)) / 1000f
        val speed = BladeOrchardPhysics.computeSpeedShPerSec(touchPrevX, touchPrevY, nx, ny, dtSec, arenaAspectRatio)
        val isActive = speed >= BladeOrchardPhysics.BLADE_ACTIVE_THRESHOLD_SH_PER_SEC ||
            hypot((nx - touchPrevX).toDouble(), (ny - touchPrevY).toDouble()) > 0.008

        touchTrail.addLast(BladeTrailPoint(nx, ny, nowMs, maxOf(speed, 2.0f)))
        while (touchTrail.isNotEmpty() && nowMs - touchTrail.first().timestampMs > 200L) {
            touchTrail.removeFirst()
        }

        val playerIndex = if (state.setup.playerMode.isSplitScreen && nx >= 0.5f) 2 else 1
        val cursor = BladeCursor(
            handId = "TOUCH_$playerIndex",
            playerIndex = playerIndex,
            x = nx,
            y = ny,
            prevX = touchPrevX,
            prevY = touchPrevY,
            speedShPerSec = maxOf(speed, 2.0f),
            isActiveBlade = isActive,
            trail = touchTrail.toList()
        )
        _uiState.update { it.copy(cursors = listOf(cursor)) }
        if (isActive) {
            processCursorSlices(listOf(cursor), nowMs)
        }
        touchPrevX = nx
        touchPrevY = ny
        touchLastMs = nowMs
    }

    fun onTouchSliceEnd() {
        touchTrail.clear()
        _uiState.update { it.copy(cursors = emptyList()) }
    }

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            var lastTickMs = SystemClock.elapsedRealtime()
            while (isActive) {
                delay(16L) // ~60 FPS physics loop
                val nowMs = SystemClock.elapsedRealtime()
                val dtSec = ((nowMs - lastTickMs).coerceIn(1L, 50L)) / 1000f
                lastTickMs = nowMs
                stepSimulation(dtSec, nowMs)
            }
        }
    }

    fun stopMatchLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = null
        _liveArFrame.value = null
    }

    private fun stepSimulation(dtSec: Float, nowMs: Long) {
        val state = _uiState.value
        when (state.phase) {
            BladeOrchardPhase.COUNTDOWN -> {
                countdownAccumSec += dtSec
                if (countdownAccumSec >= 1f) {
                    countdownAccumSec -= 1f
                    val nextCd = state.countdownSec - 1
                    if (nextCd <= 0) {
                        if (state.soundEnabled) soundEngine.playReadyLock()
                        _uiState.update { it.copy(phase = BladeOrchardPhase.PLAYING, countdownSec = 0) }
                    } else {
                        _uiState.update { it.copy(countdownSec = nextCd) }
                    }
                }
            }
            BladeOrchardPhase.PLAYING -> stepPlaying(state, dtSec, nowMs)
            else -> Unit
        }
    }

    private fun stepPlaying(state: BladeOrchardUiState, dtSec: Float, nowMs: Long) {
        val mode = state.setup.gameMode
        val isSplit = state.setup.playerMode.isSplitScreen

        val nextFreeze = (state.freezeRemainingSec - dtSec).coerceAtLeast(0f)
        val nextFrenzy = (state.frenzyRemainingSec - dtSec).coerceAtLeast(0f)
        val nextDouble = (state.doubleScoreRemainingSec - dtSec).coerceAtLeast(0f)
        val timeScale = if (nextFreeze > 0f) 0.42f else 1.0f

        val nextElapsed = state.elapsedMatchSec + dtSec
        val nextRemaining = if (mode.durationSec != null) {
            // Freeze banana pauses timer in Arcade!
            val timerDt = if (nextFreeze > 0f) 0f else dtSec
            (state.timeRemainingSec - timerDt).coerceAtLeast(0f)
        } else 0f

        // Check timer end for Zen / Arcade
        if (mode.durationSec != null && nextRemaining <= 0f) {
            finishMatch(state.copy(elapsedMatchSec = nextElapsed, timeRemainingSec = 0f), "Time's up!")
            return
        }

        // Flush expired combos
        handComboTrackers.values.forEach { tracker ->
            if (tracker.count > 0 && nowMs - tracker.lastSliceMs > 260L) {
                tracker.count = 0
            }
        }

        // Spawn volleys
        val spawned = mutableListOf<BladeEntity>()
        val isFrenzy = nextFrenzy > 0f
        p1VolleyTimerSec -= dtSec * timeScale
        if (p1VolleyTimerSec <= 0f) {
            p1VolleyTimerSec = BladeOrchardPhysics.volleyIntervalSec(nextElapsed, isFrenzy)
            val count = BladeOrchardPhysics.volleyCountForElapsed(nextElapsed, isFrenzy)
            val arenaSide = if (isSplit) 1 else 0
            repeat(count) {
                val kind = BladeOrchardPhysics.pickProduceKind(mode, nextElapsed)
                spawned.add(
                    BladeOrchardPhysics.spawnEntity(
                        id = nextEntityId++,
                        kind = kind,
                        arenaSide = arenaSide,
                        fromSideFrenzy = isFrenzy && Random.nextBoolean()
                    )
                )
            }
        }

        if (isSplit) {
            p2VolleyTimerSec -= dtSec * timeScale
            if (p2VolleyTimerSec <= 0f) {
                p2VolleyTimerSec = BladeOrchardPhysics.volleyIntervalSec(nextElapsed, isFrenzy)
                val count = BladeOrchardPhysics.volleyCountForElapsed(nextElapsed, isFrenzy)
                repeat(count) {
                    val kind = BladeOrchardPhysics.pickProduceKind(mode, nextElapsed)
                    spawned.add(
                        BladeOrchardPhysics.spawnEntity(
                            id = nextEntityId++,
                            kind = kind,
                            arenaSide = 2,
                            fromSideFrenzy = isFrenzy && Random.nextBoolean()
                        )
                    )
                }
            }
        }

        // Step active entities & detect misses
        var p1Misses = state.p1Misses
        var p2Misses = state.p2Misses
        val nextEntities = mutableListOf<BladeEntity>()
        val newCallouts = mutableListOf<FloatingCallout>()

        for (entity in state.entities + spawned) {
            val stepped = BladeOrchardPhysics.stepEntity(entity, dtSec, timeScale)
            if (stepped.y > 1.15f && stepped.vy > 0f) {
                if (mode == BladeOrchardGameMode.CLASSIC && !stepped.kind.isBomb && stepped.hasEnteredPlayableArea) {
                    if (stepped.arenaSide == 2) {
                        p2Misses += 1
                    } else {
                        p1Misses += 1
                    }
                    newCallouts.add(
                        FloatingCallout(
                            id = nextEntityId++,
                            text = "MISS!",
                            x = stepped.x.coerceIn(0.1f, 0.9f),
                            y = 0.88f,
                            color = Color(0xFFFF5252),
                            arenaSide = stepped.arenaSide
                        )
                    )
                }
            } else {
                nextEntities.add(stepped)
            }
        }

        // Step sliced halves
        val nextHalves = state.slicedHalves.mapNotNull { half ->
            val ny = half.y + half.vy * dtSec * timeScale
            if (ny > 1.2f) null else half.copy(
                x = half.x + half.vx * dtSec * timeScale,
                y = ny,
                vy = half.vy + BladeOrchardPhysics.GRAVITY_SH_PER_SEC2 * dtSec * timeScale,
                rotationDeg = (half.rotationDeg + half.angularVelDeg * dtSec) % 360f,
                alpha = (half.alpha - dtSec * 0.45f).coerceAtLeast(0f)
            )
        }

        // Fade splatters & callouts
        val nextSplatters = state.splatters.mapNotNull { splat ->
            val nextAlpha = splat.alpha - dtSec * 0.22f
            if (nextAlpha <= 0.02f) null else splat.copy(alpha = nextAlpha)
        }
        val nextCallouts = (state.callouts + newCallouts).mapNotNull { c ->
            val nextAlpha = c.alpha - dtSec * 0.85f
            if (nextAlpha <= 0.02f) null else c.copy(y = c.y - dtSec * 0.10f, alpha = nextAlpha)
        }

        val nextFlash = (state.bombFlashAlpha - dtSec * 2.4f).coerceAtLeast(0f)
        val nextShake = (state.screenShakeMagnitude - dtSec * 28f).coerceAtLeast(0f)

        val updated = state.copy(
            elapsedMatchSec = nextElapsed,
            timeRemainingSec = nextRemaining,
            p1Misses = p1Misses,
            p2Misses = p2Misses,
            freezeRemainingSec = nextFreeze,
            frenzyRemainingSec = nextFrenzy,
            doubleScoreRemainingSec = nextDouble,
            bombFlashAlpha = nextFlash,
            screenShakeMagnitude = nextShake,
            entities = nextEntities,
            slicedHalves = nextHalves,
            splatters = nextSplatters,
            callouts = nextCallouts
        )

        if (mode == BladeOrchardGameMode.CLASSIC) {
            if (!isSplit && p1Misses >= BladeOrchardPhysics.MAX_MISSES_CLASSIC) {
                finishMatch(updated, "3 fruits missed!")
                return
            }
            if (isSplit && (p1Misses >= BladeOrchardPhysics.MAX_MISSES_CLASSIC || p2Misses >= BladeOrchardPhysics.MAX_MISSES_CLASSIC)) {
                finishMatch(updated, "3 fruits missed!")
                return
            }
        }

        _uiState.value = updated
    }

    private fun processCursorSlices(cursors: List<BladeCursor>, nowMs: Long) {
        val state = _uiState.value
        if (state.phase != BladeOrchardPhase.PLAYING || state.entities.isEmpty()) return

        val isSplit = state.setup.playerMode.isSplitScreen
        val mode = state.setup.gameMode
        val activeCursors = cursors.filter { it.isActiveBlade }
        if (activeCursors.isEmpty()) return

        val remainingEntities = mutableListOf<BladeEntity>()
        val newHalves = mutableListOf<SlicedHalf>()
        val newSplatters = mutableListOf<JuiceSplatter>()
        val newCallouts = mutableListOf<FloatingCallout>()

        var p1Score = state.p1Score
        var p2Score = state.p2Score
        var p1Fruits = state.p1FruitsSliced
        var p2Fruits = state.p2FruitsSliced
        var p1BestCombo = state.p1BestCombo
        var p2BestCombo = state.p2BestCombo
        var freezeSec = state.freezeRemainingSec
        var frenzySec = state.frenzyRemainingSec
        var doubleSec = state.doubleScoreRemainingSec
        var bombFlash = state.bombFlashAlpha
        var shake = state.screenShakeMagnitude
        var classicBombTriggered = false
        var bombPlayerIdx = 1

        for (entity in state.entities) {
            var hitCursor: BladeCursor? = null
            for (cursor in activeCursors) {
                if (isSplit) {
                    if (entity.arenaSide == 1 && cursor.x >= 0.52f) continue
                    if (entity.arenaSide == 2 && cursor.x <= 0.48f) continue
                }
                if (BladeOrchardPhysics.segmentIntersectsCircle(
                        x0 = cursor.prevX,
                        y0 = cursor.prevY,
                        x1 = cursor.x,
                        y1 = cursor.y,
                        cx = entity.x,
                        cy = entity.y,
                        radiusSh = entity.kind.radiusSh * 1.12f,
                        aspectRatio = arenaAspectRatio
                    )
                ) {
                    hitCursor = cursor
                    break
                }
            }

            if (hitCursor == null) {
                remainingEntities.add(entity)
                continue
            }

            val scoringPlayer = if (isSplit) {
                if (entity.arenaSide == 2) 2 else 1
            } else {
                1 // Shared score in 1P and 2P Co-op
            }

            if (entity.kind.isBomb) {
                bombFlash = 0.9f
                shake = 18f
                if (state.soundEnabled) soundEngine.playJuglrBombBoom()
                if (mode == BladeOrchardGameMode.CLASSIC) {
                    classicBombTriggered = true
                    bombPlayerIdx = scoringPlayer
                } else {
                    if (scoringPlayer == 2) {
                        p2Score = (p2Score - BladeOrchardPhysics.ARCADE_BOMB_PENALTY).coerceAtLeast(0)
                    } else {
                        p1Score = (p1Score - BladeOrchardPhysics.ARCADE_BOMB_PENALTY).coerceAtLeast(0)
                    }
                    newCallouts.add(
                        FloatingCallout(
                            id = nextEntityId++,
                            text = "-10 BOMB!",
                            x = entity.x,
                            y = entity.y,
                            color = Color(0xFFFF3D00),
                            scale = 1.25f,
                            arenaSide = entity.arenaSide
                        )
                    )
                }
                continue
            }

            // Fruit sliced!
            val multiplier = if (doubleSec > 0f) 2 else 1
            val pts = entity.kind.basePoints * multiplier
            if (scoringPlayer == 2) {
                p2Score += pts
                p2Fruits += 1
            } else {
                p1Score += pts
                p1Fruits += 1
            }

            // Special Arcade Bananas
            when (entity.kind) {
                ProduceKind.FREEZE_BANANA -> {
                    freezeSec = 5.0f
                    newCallouts.add(FloatingCallout(nextEntityId++, "FREEZE!", entity.x, entity.y, Color(0xFF00E5FF), scale = 1.25f, arenaSide = entity.arenaSide))
                }
                ProduceKind.FRENZY_BANANA -> {
                    frenzySec = 6.0f
                    newCallouts.add(FloatingCallout(nextEntityId++, "FRENZY!", entity.x, entity.y, Color(0xFFFF6D00), scale = 1.25f, arenaSide = entity.arenaSide))
                }
                ProduceKind.DOUBLE_BANANA -> {
                    doubleSec = 8.0f
                    newCallouts.add(FloatingCallout(nextEntityId++, "2X SCORE!", entity.x, entity.y, Color(0xFFFFD600), scale = 1.25f, arenaSide = entity.arenaSide))
                }
                else -> {
                    newCallouts.add(FloatingCallout(nextEntityId++, "+$pts", entity.x, entity.y, Color.White, arenaSide = entity.arenaSide))
                }
            }

            // Combo Blitz check (3+ fruits in one continuous swipe)
            val tracker = handComboTrackers.getOrPut(hitCursor.handId) { HandComboTracker() }
            if (nowMs - tracker.lastSliceMs <= 260L) {
                tracker.count += 1
            } else {
                tracker.count = 1
            }
            tracker.lastSliceMs = nowMs
            tracker.lastX = entity.x
            tracker.lastY = entity.y

            if (tracker.count >= BladeOrchardPhysics.COMBO_MIN_FRUITS) {
                val bonus = tracker.count * multiplier
                if (scoringPlayer == 2) {
                    p2Score += bonus
                    p2BestCombo = maxOf(p2BestCombo, tracker.count)
                } else {
                    p1Score += bonus
                    p1BestCombo = maxOf(p1BestCombo, tracker.count)
                }
                newCallouts.add(
                    FloatingCallout(
                        id = nextEntityId++,
                        text = "${tracker.count}x COMBO BLITZ! +$bonus",
                        x = entity.x,
                        y = (entity.y - 0.08f).coerceAtLeast(0.12f),
                        color = Color(0xFFFFD600),
                        scale = 1.3f,
                        arenaSide = entity.arenaSide
                    )
                )
                if (state.soundEnabled) soundEngine.playStrikeFanfare()
            } else if (state.soundEnabled) {
                soundEngine.playBalloonPop(1)
            }

            newHalves.addAll(
                BladeOrchardPhysics.createSlicedHalves(
                    entity = entity,
                    nextIdBase = nextEntityId,
                    sliceVx = hitCursor.x - hitCursor.prevX,
                    sliceVy = hitCursor.y - hitCursor.prevY
                )
            )
            nextEntityId += 2

            newSplatters.add(
                JuiceSplatter(
                    id = nextEntityId++,
                    x = entity.x,
                    y = entity.y,
                    radiusSh = entity.kind.radiusSh * 1.45f,
                    color = entity.kind.juiceColor,
                    seed = (entity.id % 1000).toInt(),
                    arenaSide = entity.arenaSide
                )
            )
        }

        val updated = state.copy(
            p1Score = p1Score,
            p2Score = p2Score,
            p1FruitsSliced = p1Fruits,
            p2FruitsSliced = p2Fruits,
            p1BestCombo = p1BestCombo,
            p2BestCombo = p2BestCombo,
            freezeRemainingSec = freezeSec,
            frenzyRemainingSec = frenzySec,
            doubleScoreRemainingSec = doubleSec,
            bombFlashAlpha = bombFlash,
            screenShakeMagnitude = shake,
            entities = remainingEntities,
            slicedHalves = (state.slicedHalves + newHalves).takeLast(40),
            splatters = (state.splatters + newSplatters).takeLast(28),
            callouts = (state.callouts + newCallouts).takeLast(20)
        )

        if (classicBombTriggered) {
            val reason = if (isSplit) {
                val loser = if (bombPlayerIdx == 1) state.setup.player1Name else state.setup.player2Name
                "$loser sliced a bomb!"
            } else {
                "Sliced a bomb!"
            }
            finishMatch(updated, reason, classicBombLoser = if (isSplit) bombPlayerIdx else null)
        } else {
            _uiState.value = updated
        }
    }

    private fun finishMatch(
        state: BladeOrchardUiState,
        reason: String,
        classicBombLoser: Int? = null
    ) {
        gestureProcessor.resetDwell()
        val isSplit = state.setup.playerMode.isSplitScreen
        val winnerLabel = when {
            !isSplit -> "${state.setup.player1Name} • ${state.p1Score} pts"
            classicBombLoser == 1 -> "${state.setup.player2Name} Wins!"
            classicBombLoser == 2 -> "${state.setup.player1Name} Wins!"
            state.p1Score > state.p2Score -> "${state.setup.player1Name} Wins!"
            state.p2Score > state.p1Score -> "${state.setup.player2Name} Wins!"
            else -> "Draw Match!"
        }
        val finalScore = if (isSplit) maxOf(state.p1Score, state.p2Score) else state.p1Score
        val newBest = maxOf(state.bestScoreForMode, finalScore)

        _uiState.value = state.copy(
            phase = BladeOrchardPhase.GAME_OVER,
            bestScoreForMode = newBest,
            gameOverReason = reason,
            winnerLabel = winnerLabel
        )

        if (!resultSavedForMatch) {
            resultSavedForMatch = true
            viewModelScope.launch {
                settingsRepository.updateBladeOrchardBestScore(state.setup.gameMode.name, finalScore)
                bowlingRepository.saveCompletedBladeOrchardMatch(
                    gameMode = state.setup.gameMode.label,
                    playerMode = state.setup.playerMode.label,
                    player1Name = state.setup.player1Name,
                    player2Name = if (state.setup.playerMode.playerCount >= 2) state.setup.player2Name else "",
                    p1Score = state.p1Score,
                    p2Score = state.p2Score,
                    bestCombo = maxOf(state.p1BestCombo, state.p2BestCombo),
                    fruitsSliced = state.p1FruitsSliced + state.p2FruitsSliced,
                    durationSec = state.elapsedMatchSec.toInt(),
                    winnerLabel = winnerLabel
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopMatchLoop()
        soundEngine.release()
    }
}
