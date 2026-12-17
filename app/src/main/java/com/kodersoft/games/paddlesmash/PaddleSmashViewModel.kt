package com.kodersoft.games.paddlesmash

import android.app.Application
import com.kodersoft.core.util.HapticFeedbackHelper
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kodersoft.core.audio.ArcadeSoundEngine
import com.kodersoft.core.audio.ArcadeVoiceAnnouncer
import com.kodersoft.core.data.BowlerProfileEntity
import com.kodersoft.core.data.BowlingDatabase
import com.kodersoft.core.data.ScoreRepository
import com.kodersoft.core.data.SettingsRepository
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.CameraLensOption
import com.kodersoft.core.model.CelebrationCallout
import com.kodersoft.core.model.ConfettiParticle
import com.kodersoft.core.model.GameMode
import com.kodersoft.core.model.MatchRewardSummary
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.RewardCalculator
import com.kodersoft.core.motion.PostGameGestureTracker
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class PaddleSmashViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val scoreRepository = ScoreRepository(BowlingDatabase.getInstance(application).bowlingDao())
    private val poseProcessor = PaddleSmashPoseProcessor()
    private val postGameTracker = PostGameGestureTracker()
    private val soundEngine = ArcadeSoundEngine()
    private val voiceAnnouncer = ArcadeVoiceAnnouncer(application)

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings()
    )

    private val _setupConfig = MutableStateFlow(PaddleSmashSetupConfig())
    val setupConfig: StateFlow<PaddleSmashSetupConfig> = _setupConfig.asStateFlow()

    private val _uiState = MutableStateFlow(PaddleSmashUiState())
    val uiState: StateFlow<PaddleSmashUiState> = _uiState.asStateFlow()

    private val _liveArFrame = MutableStateFlow<ImageBitmap?>(null)
    val liveArFrame: StateFlow<ImageBitmap?> = _liveArFrame.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var calloutJob: Job? = null
    private var nextEntityId = 1000L
    private var endlessWaveAccumMs = 0L
    private var lastCountdownBeep = 0
    private var matchResultsPersisted = false
    private var currentBaseBallSpeed = 0.58f

    init {
        viewModelScope.launch {
            settings.collect { s ->
                soundEngine.sfxVolume = if (s.soundEnabled) s.sfxVolume else 0f
                voiceAnnouncer.voiceVolume = if (s.soundEnabled && s.voiceAnnouncerEnabled) s.voiceVolume else 0f
                _uiState.update { it.copy(soundEnabled = s.soundEnabled) }
            }
        }
        viewModelScope.launch {
            settingsRepository.paddleSmashHighestStageFlow.collect { unlocked ->
                _setupConfig.update { cfg ->
                    cfg.copy(
                        highestUnlockedStage = unlocked,
                        startStage = cfg.startStage.coerceIn(1, unlocked)
                    )
                }
            }
        }
    }

    fun seedFromSavedProfiles(profiles: List<BowlerProfileEntity>, signedInName: String?) {
        _setupConfig.update { cfg ->
            val currentNames = cfg.playerNames.toMutableList()
            val currentLoadouts = cfg.playerLoadouts.toMutableList()
            for (i in 0 until 2) {
                val prof = profiles.firstOrNull { it.slotIndex == i + 1 }
                if (prof != null) {
                    if (currentNames[i] == "Player ${i + 1}") {
                        currentNames[i] = prof.name
                    }
                    currentLoadouts[i] = prof.toLoadout()
                }
            }
            val clean = signedInName?.trim()?.take(16)
            if (!clean.isNullOrBlank() && currentNames[0] == "Player 1") {
                currentNames[0] = clean
            }
            cfg.copy(playerNames = currentNames, playerLoadouts = currentLoadouts)
        }
    }

    fun applyLobbyCheckedInPlayers(names: List<String>) {
        if (names.isEmpty()) return
        _setupConfig.update { cfg ->
            val updated = cfg.playerNames.toMutableList()
            names.take(2).forEachIndexed { idx, name ->
                updated[idx] = name
            }
            val mode = if (names.size >= 2) PaddleSmashMode.COOP_2P else cfg.mode
            cfg.copy(playerNames = updated, mode = mode)
        }
    }

    fun selectMode(mode: PaddleSmashMode) {
        _setupConfig.update { it.copy(mode = mode) }
    }

    fun selectControlMode(controlMode: PaddleControlMode) {
        _setupConfig.update { it.copy(controlMode = controlMode) }
    }

    fun selectDominantHand(hand: PaddleDominantHand) {
        _setupConfig.update { it.copy(dominantHand = hand) }
    }

    fun selectTheme(theme: PaddleSmashArenaTheme) {
        _setupConfig.update { it.copy(theme = theme) }
    }

    fun selectStartStage(stage: Int) {
        _setupConfig.update { cfg ->
            cfg.copy(startStage = stage.coerceIn(1, cfg.highestUnlockedStage.coerceAtLeast(1)))
        }
    }

    fun updatePlayerName(index: Int, name: String) {
        _setupConfig.update { cfg ->
            val list = cfg.playerNames.toMutableList()
            if (index in list.indices) {
                list[index] = name.take(16)
            }
            cfg.copy(playerNames = list)
        }
    }

    fun startNewSession() = startNewMatch()

    fun startNewMatch() {
        loopJob?.cancel()
        poseProcessor.reset()
        postGameTracker.reset()
        nextEntityId = 1000L
        endlessWaveAccumMs = 0L
        lastCountdownBeep = 0
        matchResultsPersisted = false

        val cfg = _setupConfig.value
        val paddles = buildInitialPaddles(cfg)
        val startStage = if (cfg.mode.isEndless) 1 else cfg.startStage

        val (bricks, bumpers, stageName, baseSpeed) = if (cfg.mode.isEndless) {
            val (b, nid) = PaddleSmashLevels.buildEndlessInitialBricks(nextEntityId)
            nextEntityId = nid
            Quad(b, emptyList(), "Endless Wall • Wave 1", 0.60f)
        } else {
            val (def, nid) = PaddleSmashLevels.buildStage(startStage, nextEntityId)
            nextEntityId = nid
            Quad(def.bricks, def.bumpers, def.name, def.baseBallSpeed)
        }
        currentBaseBallSpeed = baseSpeed

        val ball = createAttachedBall(paddles.first(), baseSpeed)

        _uiState.value = PaddleSmashUiState(
            config = cfg,
            matchPhase = PaddleSmashMatchPhase.COUNTDOWN,
            stageNumber = startStage,
            stageName = stageName,
            waveNumber = 1,
            score = 0,
            lives = 3,
            maxLives = 3,
            countdownSeconds = 3,
            paddles = paddles,
            balls = listOf(ball),
            bricks = bricks,
            bumpers = bumpers,
            soundEnabled = settings.value.soundEnabled,
            trackingStatus = if (cfg.controlMode == PaddleControlMode.FULL_BODY_HIP) {
                "Step into view — Hip X moves paddle"
            } else {
                "Show ${cfg.dominantHand.label.lowercase()} — Wrist X moves paddle"
            }
        )

        startGameLoop()
    }

    fun rematch() = startNewMatch()

    fun stopMatchLoop() {
        loopJob?.cancel()
        loopJob = null
        _liveArFrame.value = null
    }

    fun stopGameLoop() = stopMatchLoop()

    fun togglePause() {
        _uiState.update { state ->
            when (state.matchPhase) {
                PaddleSmashMatchPhase.PLAYING -> state.copy(matchPhase = PaddleSmashMatchPhase.PAUSED)
                PaddleSmashMatchPhase.PAUSED -> state.copy(matchPhase = PaddleSmashMatchPhase.PLAYING)
                else -> state
            }
        }
    }

    fun toggleTouchFallback() {
        _uiState.update { it.copy(isTouchFallback = !it.isTouchFallback) }
    }

    fun toggleLiveRoomAr() {
        _uiState.update { state ->
            val nextTheme = if (state.config.theme.isLiveCameraAr) {
                PaddleSmashArenaTheme.RETRO_NEON
            } else {
                PaddleSmashArenaTheme.LIVE_ROOM
            }
            val updatedCfg = state.config.copy(theme = nextTheme)
            _setupConfig.value = updatedCfg
            state.copy(config = updatedCfg)
        }
    }

    fun toggleSound() {
        val next = !settings.value.soundEnabled
        viewModelScope.launch {
            settingsRepository.setSoundEnabled(next)
        }
    }

    fun flipCameraLens() {
        viewModelScope.launch {
            settingsRepository.flipCameraLens()
        }
    }

    fun onLiveCameraFrame(bitmap: ImageBitmap?) {
        _liveArFrame.value = bitmap
    }

    fun onTouchDrag(normalizedX: Float) {
        val clamped = normalizedX.coerceIn(0.05f, 0.95f)
        _uiState.update { state ->
            if (!state.isTouchFallback && state.paddles.any { it.isTracked }) return@update state
            val paddles = state.paddles.mapIndexed { idx, p ->
                if (state.config.mode.isTwoPlayer) {
                    if (idx == 0 && clamped <= 0.55f) p.copy(x = clamped)
                    else if (idx == 1 && clamped > 0.45f) p.copy(x = clamped)
                    else p
                } else {
                    p.copy(x = clamped)
                }
            }
            state.copy(paddles = paddles)
        }
    }

    fun onTouchLaunch() {
        _uiState.update { state ->
            if (state.matchPhase != PaddleSmashMatchPhase.PLAYING) return@update state
            val updatedBalls = state.balls.map { ball ->
                if (ball.attachedToPlayer != null) {
                    val angle = (-15f + Random.nextFloat() * 30f) * (PI.toFloat() / 180f)
                    ball.copy(
                        vx = sin(angle) * ball.speed,
                        vy = -cos(angle) * ball.speed,
                        attachedToPlayer = null,
                        launchTimerMs = 0L
                    )
                } else {
                    ball
                }
            }
            state.copy(balls = updatedBalls)
        }
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val state = _uiState.value
        val now = System.currentTimeMillis()
        if (state.matchPhase == PaddleSmashMatchPhase.GAME_OVER || state.matchPhase == PaddleSmashMatchPhase.VICTORY) {
            val post = postGameTracker.update(
                pose = pose,
                nowMs = now,
                allowOverhead = true,
                allowExitHome = true,
                handsFreeMode = settings.value.handsFreeMode
            )
            _uiState.update {
                it.copy(
                    latestPose = pose,
                    overheadHoldProgress = post.overheadProgress,
                    exitHomeHoldProgress = post.exitHomeProgress
                )
            }
            if (post.overheadConfirmed) {
                rematch()
                return
            }
            if (post.exitHomeConfirmed) {
                stopMatchLoop()
                _exitHomeEvents.tryEmit(Unit)
                return
            }
            return
        }
        if (state.config.mode.isTwoPlayer || state.isTouchFallback) {
            _uiState.update { it.copy(latestPose = pose) }
            return
        }
        val result = poseProcessor.processSingle(
            pose = pose,
            controlMode = state.config.controlMode,
            dominantHand = state.config.dominantHand,
            nowMs = now
        )
        _uiState.update { current ->
            val updatedPaddles = current.paddles.map { p ->
                if (result.x != null) p.copy(x = result.x, isTracked = true)
                else p.copy(isTracked = false)
            }
            current.copy(
                latestPose = pose,
                paddles = updatedPaddles,
                trackingStatus = result.statusText
            )
        }
    }

    fun onDualPoseDetected(pose1: PoseSnapshot?, pose2: PoseSnapshot?) {
        val state = _uiState.value
        val now = System.currentTimeMillis()
        if (state.matchPhase == PaddleSmashMatchPhase.GAME_OVER || state.matchPhase == PaddleSmashMatchPhase.VICTORY) {
            val post = postGameTracker.update(
                pose = pose1 ?: pose2,
                nowMs = now,
                allowOverhead = true,
                allowExitHome = true,
                handsFreeMode = settings.value.handsFreeMode
            )
            _uiState.update {
                it.copy(
                    latestPose = pose1,
                    latestSecondPose = pose2,
                    overheadHoldProgress = post.overheadProgress,
                    exitHomeHoldProgress = post.exitHomeProgress
                )
            }
            if (post.overheadConfirmed) {
                rematch()
                return
            }
            if (post.exitHomeConfirmed) {
                stopMatchLoop()
                _exitHomeEvents.tryEmit(Unit)
                return
            }
            return
        }
        if (!state.config.mode.isTwoPlayer || state.isTouchFallback) {
            _uiState.update { it.copy(latestPose = pose1, latestSecondPose = pose2) }
            return
        }
        val (r1, r2) = poseProcessor.processDual(
            pose1 = pose1,
            pose2 = pose2,
            controlMode = state.config.controlMode,
            dominantHand = state.config.dominantHand,
            nowMs = now
        )
        _uiState.update { current ->
            val updatedPaddles = current.paddles.mapIndexed { idx, p ->
                val res = if (idx == 0) r1 else r2
                if (res.x != null) p.copy(x = res.x, isTracked = true)
                else p.copy(isTracked = false)
            }
            current.copy(
                latestPose = pose1,
                latestSecondPose = pose2,
                paddles = updatedPaddles,
                trackingStatus = "${r1.statusText} • ${r2.statusText}"
            )
        }
    }

    private fun startGameLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var countdownMs = 2600L
            var lastTickNs = System.nanoTime()

            while (isActive) {
                delay(16L)
                val nowNs = System.nanoTime()
                val dtMs = ((nowNs - lastTickNs) / 1_000_000L).coerceIn(8L, 48L)
                lastTickNs = nowNs
                val dtSec = dtMs / 1000f

                val current = _uiState.value
                when (current.matchPhase) {
                    PaddleSmashMatchPhase.COUNTDOWN -> {
                        countdownMs -= dtMs
                        val sec = ((countdownMs + 999L) / 1000L).toInt().coerceAtLeast(0)
                        if (sec in 1..3 && sec != lastCountdownBeep) {
                            lastCountdownBeep = sec
                            soundEngine.playCountdownTick(sec == 1)
                        }
                        if (countdownMs <= 0L) {
                            soundEngine.playCalibrationSuccess()
                            _uiState.update {
                                it.copy(
                                    matchPhase = PaddleSmashMatchPhase.PLAYING,
                                    countdownSeconds = 0
                                )
                            }
                            showCallout("SMASH!", "STAGE ${current.stageNumber}", ArcadeAqua)
                        } else {
                            _uiState.update { it.copy(countdownSeconds = sec) }
                        }
                    }

                    PaddleSmashMatchPhase.PLAYING -> {
                        stepPlaying(current, dtSec, dtMs)
                    }

                    PaddleSmashMatchPhase.STAGE_CLEAR -> {
                        val rem = (current.stageClearCountdownMs - dtMs).coerceAtLeast(0L)
                        if (rem == 0L) {
                            advanceToNextStage(current)
                        } else {
                            _uiState.update { it.copy(stageClearCountdownMs = rem) }
                        }
                    }

                    else -> Unit
                }
            }
        }
    }

    private fun stepPlaying(current: PaddleSmashUiState, dtSec: Float, dtMs: Long) {
        val result = PaddleSmashPhysics.step(
            dtSec = dtSec,
            dtMs = dtMs,
            paddlesIn = current.paddles,
            ballsIn = current.balls,
            bricksIn = current.bricks,
            bumpersIn = current.bumpers,
            powerUpsIn = current.fallingPowerUps,
            lasersIn = current.laserBolts,
            particlesIn = current.particles,
            popupsIn = current.popups,
            comboIn = current.combo,
            idStart = nextEntityId
        )
        nextEntityId = result.nextEntityId

        if (result.paddleHitCount > 0) {
            soundEngine.playPaddleBounce()
            triggerHaptic(18L)
        }
        if (result.brickBreakCount > 0) {
            soundEngine.playBrickBreak(result.combo)
            triggerHaptic(24L)
        } else if (result.brickHitCount > 0 || result.bumperHitCount > 0) {
            soundEngine.playBrickHit()
        }
        if (result.laserFiredCount > 0) {
            soundEngine.playLaserShoot()
        }
        result.caughtPowerUps.forEach { pu ->
            soundEngine.playPaddlePowerUp()
            showCallout(pu.label.uppercase(), "POWER-UP!", pu.color)
        }

        val newScore = current.score + result.scoreDelta
        val newBestCombo = maxOf(current.bestCombo, result.combo)
        val newBricksBroken = current.bricksBroken + result.bricksBrokenDelta
        val newPowerUpsCaught = current.powerUpsCaught + result.powerUpsCaughtDelta

        // Life lost check
        if (result.lifeLost) {
            soundEngine.playPaddleLifeLost()
            triggerHaptic(65L)
            val remainingLives = current.lives - 1
            if (remainingLives <= 0) {
                val finalState = current.copy(
                    paddles = result.paddles,
                    balls = emptyList(),
                    bricks = result.bricks,
                    bumpers = result.bumpers,
                    fallingPowerUps = emptyList(),
                    laserBolts = emptyList(),
                    particles = result.particles,
                    popups = result.popups,
                    score = newScore,
                    lives = 0,
                    combo = 0,
                    bestCombo = newBestCombo,
                    bricksBroken = newBricksBroken,
                    powerUpsCaught = newPowerUpsCaught,
                    matchPhase = PaddleSmashMatchPhase.GAME_OVER
                )
                _uiState.value = finalState
                persistMatchResults(finalState, won = false)
                return
            } else {
                val respawnBall = createAttachedBall(result.paddles.first(), currentBaseBallSpeed)
                _uiState.value = current.copy(
                    paddles = result.paddles,
                    balls = listOf(respawnBall),
                    bricks = result.bricks,
                    bumpers = result.bumpers,
                    fallingPowerUps = emptyList(),
                    laserBolts = emptyList(),
                    particles = result.particles,
                    popups = result.popups,
                    score = newScore,
                    lives = remainingLives,
                    combo = 0,
                    bestCombo = newBestCombo,
                    bricksBroken = newBricksBroken,
                    powerUpsCaught = newPowerUpsCaught
                )
                showCallout("BALL LOST", "$remainingLives LIVES LEFT", ArcadeCoral)
                return
            }
        }

        // Endless Wall wave descent
        var updatedBricks = result.bricks
        var updatedWave = current.waveNumber
        var updatedStageName = current.stageName
        if (current.config.mode.isEndless) {
            endlessWaveAccumMs += dtMs
            val waveIntervalMs = (13_500L - updatedWave * 220L).coerceAtLeast(6_500L)
            if (endlessWaveAccumMs >= waveIntervalMs || updatedBricks.size <= 4) {
                endlessWaveAccumMs = 0L
                updatedWave++
                updatedStageName = "Endless Wall • Wave $updatedWave"
                val stepY = PaddleSmashLevels.endlessRowStepY()
                val shifted = updatedBricks.map { it.copy(y = it.y + stepY, row = it.row + 1) }
                if (shifted.any { it.y + it.height / 2f >= 0.81f }) {
                    soundEngine.playPaddleLifeLost()
                    val overState = current.copy(
                        paddles = result.paddles,
                        balls = result.balls,
                        bricks = shifted,
                        bumpers = result.bumpers,
                        fallingPowerUps = result.fallingPowerUps,
                        laserBolts = result.laserBolts,
                        particles = result.particles,
                        popups = result.popups,
                        score = newScore,
                        combo = result.combo,
                        bestCombo = newBestCombo,
                        bricksBroken = newBricksBroken,
                        powerUpsCaught = newPowerUpsCaught,
                        waveNumber = updatedWave,
                        stageName = updatedStageName,
                        matchPhase = PaddleSmashMatchPhase.GAME_OVER
                    )
                    _uiState.value = overState
                    persistMatchResults(overState, won = false)
                    return
                }
                val (newRow, nid) = PaddleSmashLevels.buildEndlessWaveRow(updatedWave, rowIndex = 0, idStart = nextEntityId)
                nextEntityId = nid
                updatedBricks = newRow + shifted
                currentBaseBallSpeed = (0.60f + updatedWave * 0.014f).coerceAtMost(0.95f)
            }
        } else if (updatedBricks.isEmpty()) {
            // Stage cleared!
            soundEngine.playStageClear()
            if (current.stageNumber >= PaddleSmashLevels.TOTAL_STAGES) {
                val victoryState = current.copy(
                    paddles = result.paddles,
                    balls = result.balls,
                    bricks = emptyList(),
                    bumpers = result.bumpers,
                    fallingPowerUps = emptyList(),
                    laserBolts = emptyList(),
                    particles = result.particles,
                    popups = result.popups,
                    score = newScore + 1000,
                    combo = result.combo,
                    bestCombo = newBestCombo,
                    bricksBroken = newBricksBroken,
                    powerUpsCaught = newPowerUpsCaught,
                    matchPhase = PaddleSmashMatchPhase.VICTORY,
                    confetti = buildConfetti()
                )
                _uiState.value = victoryState
                persistMatchResults(victoryState, won = true)
                return
            } else {
                val nextStage = current.stageNumber + 1
                viewModelScope.launch {
                    settingsRepository.unlockPaddleSmashStage(nextStage)
                }
                _uiState.value = current.copy(
                    paddles = result.paddles,
                    balls = result.balls,
                    bricks = emptyList(),
                    bumpers = result.bumpers,
                    fallingPowerUps = emptyList(),
                    laserBolts = emptyList(),
                    particles = result.particles,
                    popups = result.popups,
                    score = newScore + 250,
                    combo = result.combo,
                    bestCombo = newBestCombo,
                    bricksBroken = newBricksBroken,
                    powerUpsCaught = newPowerUpsCaught,
                    matchPhase = PaddleSmashMatchPhase.STAGE_CLEAR,
                    stageClearCountdownMs = 2200L
                )
                showCallout("STAGE ${current.stageNumber} CLEAR!", "+250 BONUS", ArcadeMint)
                return
            }
        }

        _uiState.value = current.copy(
            paddles = result.paddles,
            balls = result.balls,
            bricks = updatedBricks,
            bumpers = result.bumpers,
            fallingPowerUps = result.fallingPowerUps,
            laserBolts = result.laserBolts,
            particles = result.particles,
            popups = result.popups,
            score = newScore,
            combo = result.combo,
            bestCombo = newBestCombo,
            bricksBroken = newBricksBroken,
            powerUpsCaught = newPowerUpsCaught,
            waveNumber = updatedWave,
            stageName = updatedStageName
        )
    }

    private fun advanceToNextStage(current: PaddleSmashUiState) {
        val nextStage = (current.stageNumber + 1).coerceAtMost(PaddleSmashLevels.TOTAL_STAGES)
        val (def, nid) = PaddleSmashLevels.buildStage(nextStage, nextEntityId)
        nextEntityId = nid
        currentBaseBallSpeed = def.baseBallSpeed

        val resetPaddles = current.paddles.map {
            it.copy(width = it.baseWidth, wideTimerMs = 0L, laserTimerMs = 0L, laserCooldownMs = 0L)
        }
        val ball = createAttachedBall(resetPaddles.first(), def.baseBallSpeed)

        _uiState.update {
            it.copy(
                matchPhase = PaddleSmashMatchPhase.PLAYING,
                stageNumber = nextStage,
                stageName = def.name,
                paddles = resetPaddles,
                balls = listOf(ball),
                bricks = def.bricks,
                bumpers = def.bumpers,
                fallingPowerUps = emptyList(),
                laserBolts = emptyList(),
                combo = 0
            )
        }
        showCallout("STAGE $nextStage", def.name.substringAfter(". "), ArcadeAqua)
    }

    private fun buildInitialPaddles(cfg: PaddleSmashSetupConfig): List<PaddleSmashPaddle> {
        return if (cfg.mode.isTwoPlayer) {
            listOf(
                PaddleSmashPaddle(
                    playerIndex = 0,
                    name = cfg.playerNames.getOrElse(0) { "Player 1" },
                    x = 0.28f,
                    width = 0.16f,
                    baseWidth = 0.16f,
                    color = ArcadeAqua
                ),
                PaddleSmashPaddle(
                    playerIndex = 1,
                    name = cfg.playerNames.getOrElse(1) { "Player 2" },
                    x = 0.72f,
                    width = 0.16f,
                    baseWidth = 0.16f,
                    color = ArcadeCoral
                )
            )
        } else {
            listOf(
                PaddleSmashPaddle(
                    playerIndex = 0,
                    name = cfg.playerNames.getOrElse(0) { "Player 1" },
                    x = 0.50f,
                    width = 0.20f,
                    baseWidth = 0.20f,
                    color = ArcadeAqua
                )
            )
        }
    }

    private fun createAttachedBall(paddle: PaddleSmashPaddle, speed: Float): PaddleSmashBall {
        return PaddleSmashBall(
            id = nextEntityId++,
            x = paddle.x,
            y = paddle.y - paddle.height / 2f - 0.018f,
            vx = 0f,
            vy = -speed,
            speed = speed,
            color = Color.White,
            attachedToPlayer = paddle.playerIndex,
            launchTimerMs = 1500L
        )
    }

    private fun persistMatchResults(state: PaddleSmashUiState, won: Boolean) {
        if (matchResultsPersisted) return
        matchResultsPersisted = true
        viewModelScope.launch {
            val coinsEarned = (state.score / 80).coerceIn(5, 180) + if (won) 60 else 0
            val xpEarned = (state.score / 25).coerceIn(15, 450)
            val currentEpochDay = System.currentTimeMillis() / 86_400_000L
            val wallet = scoreRepository.ensureWalletInitialized()
            val newDailyStreak = when {
                wallet.lastPlayEpochDay == 0L -> 1
                currentEpochDay == wallet.lastPlayEpochDay -> wallet.dailyStreak.coerceAtLeast(1)
                currentEpochDay == wallet.lastPlayEpochDay + 1L -> wallet.dailyStreak + 1
                else -> 1
            }
            val totalMeterPoints = wallet.rewardMeterPoints.coerceIn(0, RewardCalculator.POINTS_PER_GIFT_TOKEN - 1) + xpEarned
            val giftTokensEarned = totalMeterPoints / RewardCalculator.POINTS_PER_GIFT_TOKEN
            val rewardPointsAfter = totalMeterPoints % RewardCalculator.POINTS_PER_GIFT_TOKEN

            val summary = MatchRewardSummary(
                totalCoinsEarned = coinsEarned,
                rewardPointsBefore = wallet.rewardMeterPoints.coerceIn(0, RewardCalculator.POINTS_PER_GIFT_TOKEN - 1),
                rewardPointsAdded = xpEarned,
                rewardPointsAfter = rewardPointsAfter,
                giftTokensEarned = giftTokensEarned,
                newDailyStreak = newDailyStreak,
                isFirstMatchToday = currentEpochDay > wallet.lastPlayEpochDay
            )
            scoreRepository.saveCompletedPaddleSmashMatch(
                playModeLabel = state.config.mode.label,
                controlModeLabel = state.config.controlMode.label,
                player1Name = state.config.playerNames.firstOrNull() ?: "Player 1",
                stageReached = state.stageNumber,
                score = state.score,
                bricksBroken = state.bricksBroken,
                bestCombo = state.bestCombo,
                powerUpsCaught = state.powerUpsCaught,
                won = won
            )
            scoreRepository.updateWallet { w ->
                w.copy(
                    strikeCoins = w.strikeCoins + coinsEarned,
                    giftTokens = w.giftTokens + giftTokensEarned,
                    rewardMeterPoints = rewardPointsAfter,
                    dailyStreak = newDailyStreak,
                    lastPlayEpochDay = maxOf(w.lastPlayEpochDay, currentEpochDay)
                )
            }
            if (settings.value.soundEnabled && coinsEarned > 0) {
                soundEngine.playCoinEarned()
            }
            _uiState.update { it.copy(rewardSummary = summary) }
        }
    }

    private fun showCallout(title: String, subtitle: String, accentColor: Color) {
        calloutJob?.cancel()
        _uiState.update {
            it.copy(
                activeCallout = CelebrationCallout(
                    title = title,
                    subtitle = subtitle,
                    accentColor = accentColor
                )
            )
        }
        calloutJob = viewModelScope.launch {
            delay(1300L)
            _uiState.update { it.copy(activeCallout = null) }
        }
    }

    private fun buildConfetti(): List<ConfettiParticle> {
        val colors = listOf(ArcadeAqua, ArcadeCoral, ArcadeGold, ArcadeMint)
        return List(48) { idx ->
            ConfettiParticle(
                x = Random.nextFloat(),
                y = Random.nextFloat() * 0.4f,
                vx = -0.18f + Random.nextFloat() * 0.36f,
                vy = 0.22f + Random.nextFloat() * 0.35f,
                size = 6f + Random.nextFloat() * 6f,
                color = colors[idx % colors.size],
                rotation = Random.nextFloat() * 360f
            )
        }
    }

    private fun triggerHaptic(durationMs: Long) {
        if (!settings.value.hapticsEnabled) return
        HapticFeedbackHelper.triggerOneShot(getApplication(), durationMs)
    }

    override fun onCleared() {
        loopJob?.cancel()
        soundEngine.release()
        voiceAnnouncer.release()
        super.onCleared()
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
