package com.kodersoft.viewmodel

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kodersoft.audio.ArcadeSoundEngine
import com.kodersoft.data.BowlingDatabase
import com.kodersoft.data.CareerStatsSummary
import com.kodersoft.data.MatchRecordEntity
import com.kodersoft.data.PlayerScoreEntity
import com.kodersoft.data.ScoreRepository
import com.kodersoft.data.SettingsRepository
import com.kodersoft.engine.BowlingPhysicsEngine
import com.kodersoft.engine.BowlingRulesEngine
import com.kodersoft.model.AppSettings
import com.kodersoft.model.BallState
import com.kodersoft.model.BallTheme
import com.kodersoft.model.BowlingUiState
import com.kodersoft.model.CameraLensOption
import com.kodersoft.model.CelebrationCallout
import com.kodersoft.model.ConfettiParticle
import com.kodersoft.model.Handedness
import com.kodersoft.model.MatchPhase
import com.kodersoft.model.PlayerMatchState
import com.kodersoft.model.PlayerSetupDraft
import com.kodersoft.model.PoseSnapshot
import com.kodersoft.model.ScreenOrientationOption
import com.kodersoft.model.ThrowImpulse
import com.kodersoft.motion.BowlingGestureProcessor
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeBerry
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.ArcadeMint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

class StrikeMotionViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val scoreRepository = ScoreRepository(BowlingDatabase.getInstance(application).bowlingDao())
    private val gestureProcessor = BowlingGestureProcessor()
    private val soundEngine = ArcadeSoundEngine()

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings()
    )

    val topScores: StateFlow<List<PlayerScoreEntity>> = scoreRepository.topScores.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val recentMatches: StateFlow<List<MatchRecordEntity>> = scoreRepository.recentMatches.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val careerStats: StateFlow<CareerStatsSummary> = combine(
        scoreRepository.bestScore,
        scoreRepository.totalMatches,
        scoreRepository.totalStrikes
    ) { best, matches, strikes ->
        CareerStatsSummary(highScore = best, totalMatches = matches, totalStrikes = strikes)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CareerStatsSummary()
    )

    private val _setupDrafts = MutableStateFlow(
        listOf(
            PlayerSetupDraft(
                id = 1,
                name = "Player 1",
                ballTheme = BallTheme.CORAL_SWIRL,
                handedness = Handedness.RIGHT,
                bumpersEnabled = false
            )
        )
    )
    val setupDrafts: StateFlow<List<PlayerSetupDraft>> = _setupDrafts.asStateFlow()

    private val _gameState = MutableStateFlow(
        BowlingUiState(pins = BowlingPhysicsEngine.createFreshPinRack())
    )
    val gameState: StateFlow<BowlingUiState> = _gameState.asStateFlow()

    private var physicsJob: Job? = null
    private var transitionJob: Job? = null

    fun setCameraLens(lens: CameraLensOption) {
        viewModelScope.launch { settingsRepository.setCameraLens(lens) }
    }

    fun flipCameraLens() {
        val next = if (settings.value.cameraLens == CameraLensOption.BACK) {
            CameraLensOption.FRONT
        } else {
            CameraLensOption.BACK
        }
        setCameraLens(next)
    }

    fun setMirrorTracking(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setMirrorTracking(enabled) }
    }

    fun setScreenOrientation(option: ScreenOrientationOption) {
        viewModelScope.launch { settingsRepository.setScreenOrientation(option) }
    }

    fun setHandsFreeMode(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHandsFreeMode(enabled) }
    }

    fun setSwingSensitivity(value: Float) {
        viewModelScope.launch { settingsRepository.setSwingSensitivity(value) }
    }

    fun setSpinSensitivity(value: Float) {
        viewModelScope.launch { settingsRepository.setSpinSensitivity(value) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSoundEnabled(enabled) }
    }

    fun toggleSound() {
        setSoundEnabled(!settings.value.soundEnabled)
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
    }

    fun clearHistory() {
        viewModelScope.launch { scoreRepository.clearAllHistory() }
    }

    fun setPlayerCount(count: Int) {
        val clamped = count.coerceIn(1, 4)
        _setupDrafts.update { current ->
            if (clamped <= current.size) {
                current.take(clamped)
            } else {
                val themes = BallTheme.entries
                val mutable = current.toMutableList()
                for (i in current.size until clamped) {
                    mutable.add(
                        PlayerSetupDraft(
                            id = i + 1,
                            name = "Player ${i + 1}",
                            ballTheme = themes[i % themes.size],
                            handedness = Handedness.RIGHT,
                            bumpersEnabled = false
                        )
                    )
                }
                mutable
            }
        }
    }

    fun updatePlayerName(playerId: Int, name: String) {
        _setupDrafts.update { list ->
            list.map { if (it.id == playerId) it.copy(name = name.take(18)) else it }
        }
    }

    fun updatePlayerBallTheme(playerId: Int, theme: BallTheme) {
        _setupDrafts.update { list ->
            list.map { if (it.id == playerId) it.copy(ballTheme = theme) else it }
        }
    }

    fun updatePlayerHandedness(playerId: Int, handedness: Handedness) {
        _setupDrafts.update { list ->
            list.map { if (it.id == playerId) it.copy(handedness = handedness) else it }
        }
    }

    fun updatePlayerBumpers(playerId: Int, enabled: Boolean) {
        _setupDrafts.update { list ->
            list.map { if (it.id == playerId) it.copy(bumpersEnabled = enabled) else it }
        }
    }

    fun startNewMatch(startInTouchMode: Boolean = false) {
        physicsJob?.cancel()
        transitionJob?.cancel()
        gestureProcessor.resetForNextThrow()
        gestureProcessor.resetOverheadGesture()

        val players = _setupDrafts.value.mapIndexed { idx, draft ->
            PlayerMatchState(
                id = draft.id,
                name = draft.name.trim().ifEmpty { "Player ${idx + 1}" },
                ballTheme = draft.ballTheme,
                handedness = draft.handedness,
                bumpersEnabled = draft.bumpersEnabled
            )
        }

        _gameState.value = BowlingUiState(
            matchPhase = if (startInTouchMode) MatchPhase.ACTIVE_TURN else MatchPhase.READY_CHECK,
            players = players,
            activePlayerIndex = 0,
            currentFrameIndex = 0,
            ballInFrame = 1,
            ball = BallState(),
            pins = BowlingPhysicsEngine.createFreshPinRack(),
            motion = _gameState.value.motion.copy(isTouchFallback = startInTouchMode),
            celebration = null,
            confetti = emptyList(),
            isPaused = false,
            matchSaved = false
        )
    }

    fun rematch() {
        val wasTouch = _gameState.value.motion.isTouchFallback
        startNewMatch(startInTouchMode = wasTouch)
        if (!wasTouch) {
            confirmReadyAndBegin()
        }
    }

    fun confirmReadyAndBegin() {
        val current = _gameState.value
        if (current.matchPhase != MatchPhase.READY_CHECK) return
        if (settings.value.soundEnabled) soundEngine.playReadyLock()
        gestureProcessor.resetForNextThrow()
        gestureProcessor.resetOverheadGesture()
        _gameState.update {
            it.copy(
                matchPhase = MatchPhase.ACTIVE_TURN,
                motion = it.motion.copy(overheadHoldProgress = 0f)
            )
        }
    }

    fun toggleTouchFallback(forceTouch: Boolean? = null) {
        _gameState.update { state ->
            val nextTouch = forceTouch ?: !state.motion.isTouchFallback
            val nextPhase = if (nextTouch && state.matchPhase == MatchPhase.READY_CHECK) {
                MatchPhase.ACTIVE_TURN
            } else {
                state.matchPhase
            }
            state.copy(
                matchPhase = nextPhase,
                motion = state.motion.copy(isTouchFallback = nextTouch)
            )
        }
    }

    fun togglePause(paused: Boolean? = null) {
        _gameState.update { it.copy(isPaused = paused ?: !it.isPaused) }
    }

    fun toggleActivePlayerBumpers() {
        _gameState.update { state ->
            val activeIdx = state.activePlayerIndex
            val updated = state.players.mapIndexed { idx, p ->
                if (idx == activeIdx) p.copy(bumpersEnabled = !p.bumpersEnabled) else p
            }
            state.copy(players = updated)
        }
    }

    fun toggleActivePlayerHandedness() {
        _gameState.update { state ->
            val activeIdx = state.activePlayerIndex
            val updated = state.players.mapIndexed { idx, p ->
                if (idx == activeIdx) {
                    val next = if (p.handedness == Handedness.RIGHT) Handedness.LEFT else Handedness.RIGHT
                    p.copy(handedness = next)
                } else p
            }
            state.copy(players = updated)
        }
    }

    fun stopMatchLoop() {
        physicsJob?.cancel()
        transitionJob?.cancel()
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val state = _gameState.value
        val cfg = settings.value
        val activeHand = state.activePlayer?.handedness ?: Handedness.RIGHT
        val canThrow = !state.isPaused && state.matchPhase == MatchPhase.ACTIVE_TURN && !state.motion.isTouchFallback
        val allowOverhead = !state.isPaused && (
            state.matchPhase == MatchPhase.READY_CHECK || state.matchPhase == MatchPhase.MATCH_COMPLETE
            )

        val result = gestureProcessor.processFrame(
            pose = pose,
            handedness = activeHand,
            swingSensitivity = cfg.swingSensitivity,
            spinSensitivity = cfg.spinSensitivity,
            canThrow = canThrow,
            allowOverheadAction = allowOverhead,
            handsFreeMode = cfg.handsFreeMode,
            isTouchFallback = state.motion.isTouchFallback
        )

        _gameState.update { current ->
            val updatedBall = if (current.matchPhase == MatchPhase.ACTIVE_TURN && !current.ball.isRolling) {
                current.ball.copy(x = result.motionState.aimOffset, z = 0.02f)
            } else {
                current.ball
            }
            current.copy(
                motion = result.motionState.copy(
                    lastSpeedMph = if (result.releasedThrow != null) result.releasedThrow.speedMph else current.motion.lastSpeedMph
                ),
                ball = updatedBall
            )
        }

        if (result.overheadConfirmed) {
            when (state.matchPhase) {
                MatchPhase.READY_CHECK -> confirmReadyAndBegin()
                MatchPhase.MATCH_COMPLETE -> rematch()
                else -> {}
            }
        } else if (result.releasedThrow != null && canThrow) {
            launchRoll(result.releasedThrow)
        }
    }

    fun onTouchPreviewDrag(aimOffset: Float, spinPreview: Float, chargePower: Float) {
        val state = _gameState.value
        if (state.isPaused || state.matchPhase != MatchPhase.ACTIVE_TURN) return
        val clampedAim = aimOffset.coerceIn(-0.82f, 0.82f)
        val clampedSpin = spinPreview.coerceIn(-1f, 1f)
        _gameState.update {
            it.copy(
                motion = it.motion.copy(
                    aimOffset = clampedAim,
                    spinPreview = clampedSpin,
                    chargePower = chargePower.coerceIn(0f, 1f)
                ),
                ball = it.ball.copy(x = clampedAim, z = 0.02f)
            )
        }
    }

    fun onTouchLaunch(impulse: ThrowImpulse) {
        val state = _gameState.value
        if (state.isPaused || state.matchPhase != MatchPhase.ACTIVE_TURN) return
        _gameState.update {
            it.copy(
                motion = it.motion.copy(
                    aimOffset = impulse.aimOffset,
                    spinPreview = impulse.spinNormalized,
                    chargePower = 0f,
                    lastSpeedMph = impulse.speedMph
                )
            )
        }
        launchRoll(impulse)
    }

    private fun launchRoll(impulse: ThrowImpulse) {
        physicsJob?.cancel()
        val launchedBall = BowlingPhysicsEngine.launchBall(impulse)
        val cfg = settings.value
        if (cfg.soundEnabled) soundEngine.playRollRelease()
        if (cfg.hapticsEnabled) triggerHaptic(32L)

        val standingBeforeRoll = _gameState.value.pins.count { it.isStanding }

        _gameState.update {
            it.copy(
                matchPhase = MatchPhase.ROLLING,
                ball = launchedBall,
                celebration = null
            )
        }

        physicsJob = viewModelScope.launch {
            var settleTimer = 0f
            var hitAudioCooldown = 0f
            val dt = 1f / 60f

            while (isActive) {
                val current = _gameState.value
                if (current.isPaused) {
                    delay(50L)
                    continue
                }
                val bumpers = current.activePlayer?.bumpersEnabled ?: false
                val step = BowlingPhysicsEngine.step(
                    ball = current.ball,
                    pins = current.pins,
                    bumpersEnabled = bumpers,
                    dt = dt,
                    settleTimerSec = settleTimer
                )

                if (step.ball.z >= 1.04f) {
                    settleTimer += dt
                }
                if (hitAudioCooldown > 0f) {
                    hitAudioCooldown -= dt
                }

                var shake = (current.cameraShake - dt * 3.5f).coerceAtLeast(0f)

                if (step.events.bumperBounce) {
                    if (settings.value.soundEnabled) soundEngine.playBumperBoing()
                    if (settings.value.hapticsEnabled) triggerHaptic(22L)
                    shake = maxOf(shake, 0.25f)
                }
                if (step.events.droppedInGutter && settings.value.soundEnabled) {
                    soundEngine.playGutterWhomp()
                }
                if (step.events.newPinHits > 0) {
                    shake = maxOf(shake, (step.events.newPinHits * 0.16f).coerceIn(0.2f, 0.85f))
                    if (hitAudioCooldown <= 0f) {
                        if (settings.value.soundEnabled) {
                            soundEngine.playPinCrash(step.events.newPinHits + 2)
                        }
                        if (settings.value.hapticsEnabled) triggerHaptic(45L)
                        hitAudioCooldown = 0.14f
                    }
                }

                val updatedConfetti = stepConfetti(current.confetti, dt)

                _gameState.update {
                    it.copy(
                        ball = step.ball,
                        pins = step.pins,
                        cameraShake = shake,
                        confetti = updatedConfetti
                    )
                }

                if (step.events.rollFinished) {
                    val standingAfter = step.pins.count { it.isStanding }
                    val knockedThisRoll = (standingBeforeRoll - standingAfter).coerceAtLeast(0)
                    handleRollCompleted(knockedThisRoll, standingBeforeRoll, step.ball.inGutter)
                    break
                }

                delay(16L)
            }
        }
    }

    private fun handleRollCompleted(knockedThisRoll: Int, standingBeforeRoll: Int, wasGutter: Boolean) {
        val state = _gameState.value
        val activeIdx = state.activePlayerIndex
        val frameIdx = state.currentFrameIndex
        val activePlayer = state.players.getOrNull(activeIdx) ?: return

        val updatedPlayer = BowlingRulesEngine.recordRoll(activePlayer, frameIdx, knockedThisRoll)
        val updatedPlayers = state.players.toMutableList().apply { this[activeIdx] = updatedPlayer }
        val updatedFrame = updatedPlayer.frames[frameIdx]

        val isStrike = standingBeforeRoll == 10 && knockedThisRoll == 10
        val isSpare = !isStrike && standingBeforeRoll > 0 && knockedThisRoll == standingBeforeRoll

        val callout = when {
            isStrike -> {
                if (settings.value.soundEnabled) soundEngine.playStrikeFanfare()
                if (settings.value.hapticsEnabled) triggerHaptic(85L)
                val streakLabel = when {
                    updatedPlayer.consecutiveStrikes >= 4 -> "${updatedPlayer.consecutiveStrikes}x STRIKE STREAK!"
                    updatedPlayer.consecutiveStrikes == 3 -> "TURKEY!!"
                    updatedPlayer.consecutiveStrikes == 2 -> "DOUBLE STRIKE!"
                    else -> "STRIKE!"
                }
                CelebrationCallout(
                    title = streakLabel,
                    subtitle = "${updatedPlayer.name} crushed all 10 pins!",
                    accentColor = ArcadeCoral,
                    showConfetti = true
                )
            }
            isSpare -> {
                if (settings.value.soundEnabled) soundEngine.playSpareChime()
                if (settings.value.hapticsEnabled) triggerHaptic(60L)
                CelebrationCallout(
                    title = "SPARE!",
                    subtitle = "Clean pickup by ${updatedPlayer.name}!",
                    accentColor = ArcadeAqua,
                    showConfetti = true
                )
            }
            knockedThisRoll == 0 -> {
                CelebrationCallout(
                    title = if (wasGutter) "GUTTER BALL" else "MISS!",
                    subtitle = "Shake it off and dial in your aim!",
                    accentColor = ArcadeBerry,
                    showConfetti = false
                )
            }
            else -> {
                CelebrationCallout(
                    title = "$knockedThisRoll ${if (knockedThisRoll == 1) "PIN" else "PINS"}!",
                    subtitle = "${10 - knockedThisRoll} left standing",
                    accentColor = ArcadeGold,
                    showConfetti = false
                )
            }
        }

        val burst = if (callout.showConfetti) spawnConfettiBurst(64) else emptyList()

        _gameState.update {
            it.copy(
                players = updatedPlayers,
                celebration = callout,
                confetti = burst
            )
        }

        val frameComplete = BowlingRulesEngine.isFrameComplete(frameIdx + 1, updatedFrame.rolls)

        transitionJob?.cancel()
        transitionJob = viewModelScope.launch {
            val celebrationDurationMs = if (callout.showConfetti) 1650L else 1150L
            val framesCount = (celebrationDurationMs / 16L).toInt()
            repeat(framesCount) {
                delay(16L)
                if (_gameState.value.confetti.isNotEmpty()) {
                    _gameState.update { it.copy(confetti = stepConfetti(it.confetti, 1f / 60f)) }
                }
            }

            if (!frameComplete) {
                val resetPins = BowlingRulesEngine.needsPinResetBeforeNextRoll(frameIdx + 1, updatedFrame.rolls)
                val nextPins = if (resetPins) {
                    BowlingPhysicsEngine.createFreshPinRack()
                } else {
                    BowlingPhysicsEngine.preparePinsForSecondBall(_gameState.value.pins)
                }
                gestureProcessor.resetForNextThrow()
                _gameState.update {
                    it.copy(
                        matchPhase = MatchPhase.ACTIVE_TURN,
                        ballInFrame = updatedFrame.rolls.size + 1,
                        ball = BallState(x = it.motion.aimOffset, z = 0.02f),
                        pins = nextPins,
                        celebration = null,
                        confetti = emptyList()
                    )
                }
            } else {
                val isLastPlayerInFrame = activeIdx >= updatedPlayers.lastIndex
                val isMatchOver = isLastPlayerInFrame && frameIdx >= 9

                if (isMatchOver) {
                    if (settings.value.soundEnabled) soundEngine.playStrikeFanfare()
                    gestureProcessor.resetOverheadGesture()
                    _gameState.update {
                        it.copy(
                            matchPhase = MatchPhase.MATCH_COMPLETE,
                            celebration = null,
                            confetti = spawnConfettiBurst(80)
                        )
                    }
                    if (!_gameState.value.matchSaved) {
                        scoreRepository.saveCompletedMatch(updatedPlayers)
                        _gameState.update { it.copy(matchSaved = true) }
                    }
                } else {
                    val nextPlayerIdx = if (isLastPlayerInFrame) 0 else activeIdx + 1
                    val nextFrameIdx = if (isLastPlayerInFrame) frameIdx + 1 else frameIdx
                    val isPlayerSwitching = updatedPlayers.size > 1
                    val countdownSecs = if (isPlayerSwitching) 3 else 1

                    _gameState.update {
                        it.copy(
                            matchPhase = MatchPhase.TURN_TRANSITION,
                            activePlayerIndex = nextPlayerIdx,
                            currentFrameIndex = nextFrameIdx,
                            ballInFrame = 1,
                            ball = BallState(x = 0f, z = 0.02f),
                            pins = BowlingPhysicsEngine.createFreshPinRack(),
                            celebration = null,
                            confetti = emptyList(),
                            transitionCountdownSec = countdownSecs
                        )
                    }

                    for (sec in countdownSecs downTo 1) {
                        _gameState.update { it.copy(transitionCountdownSec = sec) }
                        delay(if (isPlayerSwitching) 1000L else 700L)
                    }

                    gestureProcessor.resetForNextThrow()
                    _gameState.update {
                        it.copy(
                            matchPhase = MatchPhase.ACTIVE_TURN,
                            transitionCountdownSec = 0
                        )
                    }
                }
            }
        }
    }

    private fun spawnConfettiBurst(count: Int): List<ConfettiParticle> {
        val colors = listOf(ArcadeCoral, ArcadeAqua, ArcadeGold, ArcadeMint, ArcadeBerry)
        return List(count) {
            ConfettiParticle(
                x = 0.5f + (Random.nextFloat() - 0.5f) * 0.25f,
                y = 0.28f + (Random.nextFloat() - 0.5f) * 0.12f,
                vx = (Random.nextFloat() - 0.5f) * 1.15f,
                vy = -0.35f - Random.nextFloat() * 0.55f,
                size = 6f + Random.nextFloat() * 8f,
                color = colors[it % colors.size],
                rotation = Random.nextFloat() * 360f
            )
        }
    }

    private fun stepConfetti(particles: List<ConfettiParticle>, dt: Float): List<ConfettiParticle> {
        return particles.mapNotNull { p ->
            val ny = p.y + p.vy * dt
            if (ny > 1.15f) null
            else p.copy(
                x = p.x + p.vx * dt,
                y = ny,
                vy = p.vy + 1.15f * dt,
                rotation = (p.rotation + 180f * dt) % 360f
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun triggerHaptic(durationMs: Long) {
        try {
            val ctx = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                vibrator?.vibrate(durationMs)
            }
        } catch (_: Throwable) {
        }
    }
}
