package com.kodersoft.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kodersoft.audio.ArcadeSoundEngine
import com.kodersoft.audio.ArcadeVoiceAnnouncer
import com.kodersoft.data.SettingsRepository
import com.kodersoft.engine.JuglrPhysicsEngine
import com.kodersoft.model.AppSettings
import com.kodersoft.model.BowlerLoadout
import com.kodersoft.model.CameraLensOption
import com.kodersoft.model.JointPoint
import com.kodersoft.model.JuglrArenaTheme
import com.kodersoft.model.JuglrCollider
import com.kodersoft.model.JuglrFloatingText
import com.kodersoft.model.JuglrLimbKind
import com.kodersoft.model.JuglrMatchPhase
import com.kodersoft.model.JuglrObjectKind
import com.kodersoft.model.JuglrParticle
import com.kodersoft.model.JuglrPhase
import com.kodersoft.model.JuglrSetupConfig
import com.kodersoft.model.JuglrUiState
import com.kodersoft.model.PoseSnapshot
import com.kodersoft.motion.OneEuroFilter
import com.kodersoft.motion.PostGameGestureTracker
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
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class JuglrViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val soundEngine = ArcadeSoundEngine()
    private val voiceAnnouncer = ArcadeVoiceAnnouncer(application)

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings()
    )

    val bowlerLoadout: StateFlow<BowlerLoadout> = settingsRepository.bowlerLoadoutFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BowlerLoadout()
    )

    private val _setupConfig = MutableStateFlow(JuglrSetupConfig())
    val setupConfig: StateFlow<JuglrSetupConfig> = _setupConfig.asStateFlow()

    private val _uiState = MutableStateFlow(JuglrUiState())
    val uiState: StateFlow<JuglrUiState> = _uiState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private val postGameTracker = PostGameGestureTracker(holdDurationMs = 1300L)

    private var loopJob: Job? = null
    private var nextEntityId = 1L
    private var spawnTimerSec = 0f
    private var calibrationHoldSec = 0f
    private var overheadPauseSec = 0f
    private var arenaAspectRatio = 16f / 9f

    private var prevSmoothedPose: PoseSnapshot? = null
    private var latestSmoothedPose: PoseSnapshot? = null
    private var lastPoseArriveMs = 0L
    private var prevLoopPose: PoseSnapshot? = null
    private var touchCollider: JuglrCollider.Circle? = null
    private var touchColliderLifeSec = 0f

    private val landmarkFilters = mutableMapOf<String, Pair<OneEuroFilter, OneEuroFilter>>()

    init {
        viewModelScope.launch {
            settings.collect { appSettings ->
                soundEngine.sfxVolume = if (appSettings.soundEnabled) 0.85f else 0f
                _uiState.update {
                    it.copy(
                        cameraLens = appSettings.cameraLens,
                        mirrorTracking = appSettings.mirrorTracking,
                        soundEnabled = appSettings.soundEnabled
                    )
                }
            }
        }
    }

    fun seedDefaultPlayerName(name: String) {
        if (name.isBlank()) return
        _setupConfig.update { cfg ->
            if (cfg.playerName == "Player 1") cfg.copy(playerName = name) else cfg
        }
    }

    fun selectArenaTheme(theme: JuglrArenaTheme) {
        _setupConfig.update { it.copy(arenaTheme = theme) }
    }

    fun updatePlayerName(name: String) {
        _setupConfig.update { it.copy(playerName = name.take(18)) }
    }

    fun applyLobbyCheckedInPlayers(names: List<String>) {
        val first = names.firstOrNull()?.take(18) ?: return
        _setupConfig.update { it.copy(playerName = first) }
    }

    fun toggleCalibrationStep() {
        _setupConfig.update { it.copy(startInCalibration = !it.startInCalibration) }
    }

    fun toggleSkeletonOverlay() {
        _setupConfig.update { it.copy(showSkeletonOverlay = !it.showSkeletonOverlay) }
    }

    fun setArenaAspectRatio(aspectRatio: Float) {
        arenaAspectRatio = aspectRatio.coerceIn(0.4f, 2.5f)
    }

    fun startNewSession() {
        val cfg = _setupConfig.value
        val startPhase = if (cfg.startInCalibration) {
            JuglrMatchPhase.CALIBRATING
        } else {
            JuglrMatchPhase.PLAYING
        }
        resetRuntimeState()
        _uiState.update { prev ->
            JuglrUiState(
                setup = cfg,
                matchPhase = startPhase,
                difficultyPhase = JuglrPhase.WARM_UP,
                bestScore = prev.bestScore,
                cameraLens = prev.cameraLens,
                mirrorTracking = prev.mirrorTracking,
                soundEnabled = prev.soundEnabled,
                touchFallbackEnabled = prev.touchFallbackEnabled,
                objects = if (startPhase == JuglrMatchPhase.PLAYING) {
                    listOf(JuglrPhysicsEngine.createSpawnedObject(nextId(), JuglrObjectKind.STANDARD_BALL))
                } else {
                    emptyList()
                }
            )
        }
        startGameLoop()
    }

    fun restartSession() {
        startNewSession()
    }

    fun skipCalibration() {
        _uiState.update { state ->
            if (state.matchPhase != JuglrMatchPhase.CALIBRATING) return@update state
            state.copy(
                matchPhase = JuglrMatchPhase.PLAYING,
                calibrationProgress = 1f,
                objects = listOf(JuglrPhysicsEngine.createSpawnedObject(nextId(), JuglrObjectKind.STANDARD_BALL))
            )
        }
        spawnTimerSec = 0f
    }

    fun togglePause() {
        _uiState.update { state ->
            when (state.matchPhase) {
                JuglrMatchPhase.PLAYING -> state.copy(matchPhase = JuglrMatchPhase.PAUSED, overheadPauseProgress = 0f)
                JuglrMatchPhase.PAUSED -> state.copy(matchPhase = JuglrMatchPhase.PLAYING, overheadPauseProgress = 0f)
                else -> state
            }
        }
        overheadPauseSec = 0f
    }

    fun flipCameraLens() {
        val next = if (_uiState.value.cameraLens == CameraLensOption.FRONT) {
            CameraLensOption.BACK
        } else {
            CameraLensOption.FRONT
        }
        viewModelScope.launch { settingsRepository.setCameraLens(next) }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        viewModelScope.launch { settingsRepository.setSoundEnabled(next) }
    }

    fun toggleTouchFallback() {
        _uiState.update { it.copy(touchFallbackEnabled = !it.touchFallbackEnabled) }
    }

    fun stopGameLoop() {
        loopJob?.cancel()
        loopJob = null
    }

    fun onPoseDetected(rawPose: PoseSnapshot?) {
        if (rawPose == null) {
            latestSmoothedPose = null
            _uiState.update { it.copy(poseSnapshot = null) }
            return
        }
        val smoothed = smoothPose(rawPose)
        prevSmoothedPose = latestSmoothedPose
        latestSmoothedPose = smoothed
        lastPoseArriveMs = System.currentTimeMillis()
        _uiState.update { it.copy(poseSnapshot = smoothed) }
    }

    fun onTouchBump(normX: Float, normY: Float) {
        if (_uiState.value.matchPhase != JuglrMatchPhase.PLAYING) return
        touchCollider = JuglrCollider.Circle(
            limb = JuglrLimbKind.HAND_RIGHT,
            x = normX.coerceIn(0.05f, 0.95f),
            y = normY.coerceIn(0.05f, 0.95f),
            radius = 0.075f,
            vx = 0f,
            vy = -1.1f
        )
        touchColliderLifeSec = 0.14f
    }

    fun updateMenuHover(
        hoverBounds: Map<String, Pair<Pair<Float, Float>, Pair<Float, Float>>>,
        onTriggered: (String) -> Unit
    ) {
        val pose = latestSmoothedPose ?: run {
            _uiState.update { it.copy(hoveredButtonId = null, hoverProgress = 0f) }
            return
        }
        val hands = listOfNotNull(
            pose.leftWrist?.takeIf { it.confidence >= JuglrPhysicsEngine.MIN_CONFIDENCE },
            pose.rightWrist?.takeIf { it.confidence >= JuglrPhysicsEngine.MIN_CONFIDENCE }
        )
        val matchedId = hoverBounds.entries.firstOrNull { (_, rect) ->
            val (minPt, maxPt) = rect
            hands.any { h -> h.x in minPt.first..maxPt.first && h.y in minPt.second..maxPt.second }
        }?.key

        if (matchedId == null) {
            _uiState.update { it.copy(hoveredButtonId = null, hoverProgress = 0f) }
            return
        }

        val current = _uiState.value
        val nextProgress = if (current.hoveredButtonId == matchedId) {
            (current.hoverProgress + (1f / 60f) / 1.2f).coerceAtMost(1f)
        } else {
            0.02f
        }
        _uiState.update { it.copy(hoveredButtonId = matchedId, hoverProgress = nextProgress) }
        if (nextProgress >= 1f) {
            _uiState.update { it.copy(hoveredButtonId = null, hoverProgress = 0f) }
            onTriggered(matchedId)
        }
    }

    private fun startGameLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            val dtSec = 1f / 60f
            while (isActive) {
                val frameStart = System.currentTimeMillis()
                tickFrame(dtSec, frameStart)
                val elapsed = System.currentTimeMillis() - frameStart
                delay((16L - elapsed).coerceAtLeast(1L))
            }
        }
    }

    private fun tickFrame(dtSec: Float, nowMs: Long) {
        val state = _uiState.value
        val alpha = ((nowMs - lastPoseArriveMs) / 33f).coerceIn(0f, 1f)
        val interpPose = JuglrPhysicsEngine.interpolatePose(prevSmoothedPose, latestSmoothedPose, alpha)
        val bodyColliders = JuglrPhysicsEngine.buildColliders(
            current = interpPose,
            previous = prevLoopPose,
            dtSec = dtSec,
            aspectRatio = arenaAspectRatio
        )
        prevLoopPose = interpPose

        val activeColliders = buildList {
            addAll(bodyColliders)
            if (touchColliderLifeSec > 0f) {
                touchCollider?.let { add(it) }
                touchColliderLifeSec -= dtSec
            } else {
                touchCollider = null
            }
        }

        when (state.matchPhase) {
            JuglrMatchPhase.CALIBRATING -> {
                handleCalibrationTick(interpPose, activeColliders, dtSec)
            }
            JuglrMatchPhase.PLAYING -> {
                handlePlayingTick(state, interpPose, activeColliders, dtSec)
            }
            JuglrMatchPhase.PAUSED, JuglrMatchPhase.GAME_OVER -> {
                val isGameOver = state.matchPhase == JuglrMatchPhase.GAME_OVER
                val postGame = postGameTracker.update(
                    pose = interpPose,
                    nowMs = nowMs,
                    allowOverhead = isGameOver,
                    allowExitHome = true,
                    handsFreeMode = settings.value.handsFreeMode
                )
                _uiState.update {
                    it.copy(
                        colliders = activeColliders,
                        overheadRematchProgress = postGame.overheadProgress,
                        exitHomeHoldProgress = postGame.exitHomeProgress
                    )
                }
                if (postGame.exitHomeConfirmed) {
                    postGameTracker.reset()
                    _exitHomeEvents.tryEmit(Unit)
                } else if (isGameOver && postGame.overheadConfirmed) {
                    postGameTracker.reset()
                    restartSession()
                }
            }
        }
    }

    private fun handleCalibrationTick(
        pose: PoseSnapshot?,
        colliders: List<JuglrCollider>,
        dtSec: Float
    ) {
        val nose = pose?.nose?.takeIf { it.confidence >= JuglrPhysicsEngine.MIN_CONFIDENCE }
        val lk = pose?.leftKnee?.takeIf { it.confidence >= JuglrPhysicsEngine.MIN_CONFIDENCE }
        val rk = pose?.rightKnee?.takeIf { it.confidence >= JuglrPhysicsEngine.MIN_CONFIDENCE }
        val framed = nose != null && (lk != null || rk != null) &&
            nose.y in 0.08f..0.42f &&
            ((lk?.y ?: rk?.y ?: 0f) in 0.50f..0.95f)

        val hint = when {
            pose == null -> "Step into the camera view"
            nose == null -> "Center your head inside the frame"
            lk == null && rk == null -> "Step back so your knees are visible"
            !framed -> "Step back until head & knees fit the silhouette"
            else -> "Hold steady! Starting..."
        }

        if (framed) {
            calibrationHoldSec += dtSec
        } else {
            calibrationHoldSec = (calibrationHoldSec - dtSec * 1.5f).coerceAtLeast(0f)
        }

        val progress = (calibrationHoldSec / 1.5f).coerceIn(0f, 1f)
        if (progress >= 1f) {
            if (_uiState.value.soundEnabled) soundEngine.playCalibrationSuccess()
            _uiState.update {
                it.copy(
                    matchPhase = JuglrMatchPhase.PLAYING,
                    calibrationProgress = 1f,
                    calibrationHint = "GO!",
                    colliders = colliders,
                    objects = listOf(JuglrPhysicsEngine.createSpawnedObject(nextId(), JuglrObjectKind.STANDARD_BALL))
                )
            }
            spawnTimerSec = 0f
        } else {
            _uiState.update {
                it.copy(
                    calibrationProgress = progress,
                    calibrationHint = hint,
                    colliders = colliders
                )
            }
        }
    }

    private fun handlePlayingTick(
        state: JuglrUiState,
        pose: PoseSnapshot?,
        colliders: List<JuglrCollider>,
        dtSec: Float
    ) {
        // Overhead pause gesture: hold both hands above nose for 2.0s
        val nose = pose?.nose?.takeIf { it.confidence >= JuglrPhysicsEngine.MIN_CONFIDENCE }
        val lw = pose?.leftWrist?.takeIf { it.confidence >= JuglrPhysicsEngine.MIN_CONFIDENCE }
        val rw = pose?.rightWrist?.takeIf { it.confidence >= JuglrPhysicsEngine.MIN_CONFIDENCE }
        val handsOverhead = nose != null && lw != null && rw != null &&
            lw.y < nose.y - 0.05f && rw.y < nose.y - 0.05f

        if (handsOverhead) {
            overheadPauseSec += dtSec
            if (overheadPauseSec >= 2.0f) {
                overheadPauseSec = 0f
                _uiState.update { it.copy(matchPhase = JuglrMatchPhase.PAUSED, overheadPauseProgress = 0f) }
                return
            }
        } else {
            overheadPauseSec = (overheadPauseSec - dtSec * 2f).coerceAtLeast(0f)
        }

        // Hit-stop micro-freeze for impact juice
        if (state.hitStopSec > 0f) {
            _uiState.update {
                it.copy(
                    hitStopSec = (it.hitStopSec - dtSec).coerceAtLeast(0f),
                    colliders = colliders,
                    overheadPauseProgress = (overheadPauseSec / 2.0f).coerceIn(0f, 1f)
                )
            }
            return
        }

        val newElapsed = state.elapsedSec + dtSec
        val phase = JuglrPhysicsEngine.phaseForTime(newElapsed)
        val gravScale = JuglrPhysicsEngine.gravityMultiplierForTime(newElapsed)
        val newFever = (state.feverRemainingSec - dtSec).coerceAtLeast(0f)

        // Spawning
        var currentObjects = state.objects
        spawnTimerSec += dtSec
        if (currentObjects.isEmpty() ||
            (spawnTimerSec >= phase.spawnIntervalSec && currentObjects.size < phase.maxActiveObjects)
        ) {
            val kind = JuglrPhysicsEngine.pickNextSpawnKind(phase)
            currentObjects = currentObjects + JuglrPhysicsEngine.createSpawnedObject(nextId(), kind)
            spawnTimerSec = 0f
        }

        val stepResult = JuglrPhysicsEngine.step(
            objects = currentObjects,
            colliders = colliders,
            dtSec = dtSec,
            gravityScale = gravScale,
            aspectRatio = arenaAspectRatio,
            combo = state.combo,
            feverActive = newFever > 0f
        )

        var score = state.score
        var combo = state.combo
        var maxCombo = state.maxCombo
        var lives = state.lives
        var totalHits = state.totalHits
        var feverRemaining = newFever
        var hitStop = 0f

        val newParticles = state.particles.mapNotNull { p ->
            val life = p.lifeSec - dtSec
            if (life <= 0f) null
            else p.copy(x = p.x + p.vx * dtSec, y = p.y + p.vy * dtSec, lifeSec = life)
        }.toMutableList()

        val newTexts = state.floatingTexts.mapNotNull { t ->
            val life = t.lifeSec - dtSec
            if (life <= 0f) null
            else t.copy(y = t.y - 0.14f * dtSec, lifeSec = life)
        }.toMutableList()

        for (event in stepResult.events) {
            when (event) {
                is JuglrPhysicsEngine.StepEvent.ObjectHit -> {
                    combo += 1
                    totalHits += 1
                    if (combo > maxCombo) maxCombo = combo
                    score += event.points
                    hitStop = 0.028f
                    if (state.soundEnabled) soundEngine.playJuglrComboBounce(combo)
                    newParticles += spawnParticles(event.contactX, event.contactY, 0xFF00E5FFL, 10)
                    newTexts += JuglrFloatingText(
                        id = nextId(),
                        text = "${event.limb.calloutTag} +${event.points}!",
                        x = event.contactX,
                        y = event.contactY - 0.04f,
                        colorHex = 0xFFFFD600L,
                        lifeSec = 0.85f,
                        maxLifeSec = 0.85f
                    )
                }
                is JuglrPhysicsEngine.StepEvent.HazardHit -> {
                    lives = (lives - 1).coerceAtLeast(0)
                    combo = 0
                    hitStop = 0.045f
                    if (state.soundEnabled) soundEngine.playJuglrBombExplosion()
                    newParticles += spawnParticles(event.contactX, event.contactY, 0xFFFF3D5AL, 16)
                    newTexts += JuglrFloatingText(
                        id = nextId(),
                        text = "BOOM! -1 HEART",
                        x = event.contactX,
                        y = event.contactY - 0.04f,
                        colorHex = 0xFFFF3D5AL,
                        lifeSec = 1.0f,
                        maxLifeSec = 1.0f
                    )
                }
                is JuglrPhysicsEngine.StepEvent.PowerUpCollected -> {
                    score += event.obj.kind.basePoints
                    if (state.soundEnabled) soundEngine.playJuglrPowerUp()
                    when (event.obj.kind) {
                        JuglrObjectKind.POWER_UP_HEART -> {
                            lives = (lives + 1).coerceAtMost(state.maxLives)
                            newTexts += JuglrFloatingText(
                                id = nextId(),
                                text = "+1 HEART!",
                                x = event.contactX,
                                y = event.contactY - 0.04f,
                                colorHex = 0xFF00E676L,
                                lifeSec = 1.0f,
                                maxLifeSec = 1.0f
                            )
                        }
                        JuglrObjectKind.POWER_UP_FEVER -> {
                            feverRemaining = 10f
                            newTexts += JuglrFloatingText(
                                id = nextId(),
                                text = "2X FEVER!",
                                x = event.contactX,
                                y = event.contactY - 0.04f,
                                colorHex = 0xFFE040FBL,
                                lifeSec = 1.0f,
                                maxLifeSec = 1.0f
                            )
                        }
                        else -> {}
                    }
                    newParticles += spawnParticles(event.contactX, event.contactY, 0xFF00E676L, 12)
                }
                is JuglrPhysicsEngine.StepEvent.ObjectDropped -> {
                    if (!event.obj.kind.isHazard && !event.obj.kind.isPowerUp) {
                        lives = (lives - 1).coerceAtLeast(0)
                        combo = 0
                        if (state.soundEnabled) soundEngine.playJuglrDrop()
                    }
                }
            }
        }

        val gameOver = lives <= 0
        val bestScore = maxOf(state.bestScore, score)
        if (gameOver && state.soundEnabled) {
            voiceAnnouncer.announce("Game over! Final score $score")
        }

        _uiState.update {
            it.copy(
                matchPhase = if (gameOver) JuglrMatchPhase.GAME_OVER else JuglrMatchPhase.PLAYING,
                difficultyPhase = phase,
                score = score,
                bestScore = bestScore,
                combo = combo,
                maxCombo = maxCombo,
                lives = lives,
                elapsedSec = newElapsed,
                feverRemainingSec = feverRemaining,
                gravityMultiplier = gravScale,
                objects = stepResult.objects,
                colliders = colliders,
                particles = newParticles,
                floatingTexts = newTexts,
                hitStopSec = hitStop,
                overheadPauseProgress = (overheadPauseSec / 2.0f).coerceIn(0f, 1f),
                totalHits = totalHits
            )
        }
    }

    private fun spawnParticles(x: Float, y: Float, colorHex: Long, count: Int): List<JuglrParticle> {
        return List(count) { i ->
            val angle = (i.toFloat() / count) * (2f * Math.PI.toFloat()) + Random.nextFloat() * 0.4f
            val speed = 0.22f + Random.nextFloat() * 0.38f
            JuglrParticle(
                id = nextId(),
                x = x,
                y = y,
                vx = cos(angle) * speed / arenaAspectRatio,
                vy = sin(angle) * speed,
                radius = 0.008f + Random.nextFloat() * 0.009f,
                colorHex = colorHex,
                lifeSec = 0.42f,
                maxLifeSec = 0.42f
            )
        }
    }

    private fun smoothPose(pose: PoseSnapshot): PoseSnapshot {
        val ts = pose.timestampMs
        fun smooth(key: String, jp: JointPoint?): JointPoint? {
            if (jp == null) return null
            val (fx, fy) = landmarkFilters.getOrPut(key) {
                OneEuroFilter(minCutoff = 1.4f, beta = 0.12f) to OneEuroFilter(minCutoff = 1.4f, beta = 0.12f)
            }
            return jp.copy(x = fx.filter(jp.x, ts), y = fy.filter(jp.y, ts))
        }
        return pose.copy(
            nose = smooth("nose", pose.nose),
            leftEar = smooth("le", pose.leftEar),
            rightEar = smooth("re", pose.rightEar),
            leftShoulder = smooth("ls", pose.leftShoulder),
            rightShoulder = smooth("rs", pose.rightShoulder),
            leftElbow = smooth("lel", pose.leftElbow),
            rightElbow = smooth("rel", pose.rightElbow),
            leftWrist = smooth("lw", pose.leftWrist),
            rightWrist = smooth("rw", pose.rightWrist),
            leftHip = smooth("lh", pose.leftHip),
            rightHip = smooth("rh", pose.rightHip),
            leftKnee = smooth("lk", pose.leftKnee),
            rightKnee = smooth("rk", pose.rightKnee),
            leftAnkle = smooth("la", pose.leftAnkle),
            rightAnkle = smooth("ra", pose.rightAnkle)
        )
    }

    private fun resetRuntimeState() {
        spawnTimerSec = 0f
        calibrationHoldSec = 0f
        overheadPauseSec = 0f
        prevSmoothedPose = null
        latestSmoothedPose = null
        prevLoopPose = null
        touchCollider = null
        touchColliderLifeSec = 0f
        landmarkFilters.values.forEach { (fx, fy) ->
            fx.reset()
            fy.reset()
        }
    }

    private fun nextId(): Long = nextEntityId++

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        soundEngine.release()
        voiceAnnouncer.shutdown()
    }
}
