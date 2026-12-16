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
import com.kodersoft.audio.ArcadeVoiceAnnouncer
import com.kodersoft.data.BowlingDatabase
import com.kodersoft.data.ScoreRepository
import com.kodersoft.data.SettingsRepository
import com.kodersoft.engine.SoccerPhysicsEngine
import com.kodersoft.model.AppSettings
import com.kodersoft.model.BowlerLoadout
import com.kodersoft.model.CameraLensOption
import com.kodersoft.model.CelebrationCallout
import com.kodersoft.model.ConfettiParticle
import com.kodersoft.model.DifficultyLevel
import com.kodersoft.model.GameMode
import com.kodersoft.model.GoalkeeperState
import com.kodersoft.model.PoseSnapshot
import com.kodersoft.model.PreferredFoot
import com.kodersoft.model.RewardCalculator
import com.kodersoft.model.SoccerBallState
import com.kodersoft.model.SoccerBallStyle
import com.kodersoft.model.SoccerKickImpulse
import com.kodersoft.model.SoccerMatchPhase
import com.kodersoft.model.SoccerNetImpact
import com.kodersoft.model.SoccerPlayMode
import com.kodersoft.model.SoccerRoundRecord
import com.kodersoft.model.SoccerSetupConfig
import com.kodersoft.model.SoccerShotOutcome
import com.kodersoft.model.SoccerStadiumTheme
import com.kodersoft.model.SoccerUiState
import com.kodersoft.motion.SoccerGestureProcessor
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeBerry
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.ArcadeMint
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

class SoccerViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val scoreRepository = ScoreRepository(BowlingDatabase.getInstance(application).bowlingDao())
    private val gestureProcessor = SoccerGestureProcessor()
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

    private val _setupConfig = MutableStateFlow(SoccerSetupConfig())
    val setupConfig: StateFlow<SoccerSetupConfig> = _setupConfig.asStateFlow()

    private val _soccerState = MutableStateFlow(SoccerUiState())
    val soccerState: StateFlow<SoccerUiState> = _soccerState.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var nextRoundJob: Job? = null
    private var calloutJob: Job? = null
    private var isTouchMode = false

    init {
        viewModelScope.launch {
            settings.collect { s ->
                soundEngine.sfxVolume = if (s.soundEnabled) s.sfxVolume else 0f
                voiceAnnouncer.voiceVolume = if (s.soundEnabled && s.voiceAnnouncerEnabled) s.voiceVolume else 0f
            }
        }
    }

    fun seedDefaultPlayerName(name: String) {
        val clean = name.trim().take(16)
        if (clean.isBlank()) return
        _setupConfig.update { cfg ->
            if (cfg.player1Name == "Player 1") cfg.copy(player1Name = clean) else cfg
        }
    }

    fun selectPlayMode(mode: SoccerPlayMode) {
        _setupConfig.update { it.copy(playMode = mode) }
    }

    fun selectDifficulty(difficulty: DifficultyLevel) {
        _setupConfig.update { it.copy(difficulty = difficulty) }
    }

    fun selectStadiumTheme(theme: SoccerStadiumTheme) {
        _setupConfig.update { it.copy(stadiumTheme = theme) }
    }

    fun selectBallStyle(style: SoccerBallStyle) {
        _setupConfig.update { it.copy(ballStyle = style) }
    }

    fun selectPreferredFoot(foot: PreferredFoot) {
        _setupConfig.update { it.copy(preferredFoot = foot) }
    }

    fun cyclePreferredFootInMatch() {
        val next = when (_soccerState.value.config.preferredFoot) {
            PreferredFoot.AUTO -> PreferredFoot.RIGHT
            PreferredFoot.RIGHT -> PreferredFoot.LEFT
            PreferredFoot.LEFT -> PreferredFoot.AUTO
        }
        _setupConfig.update { it.copy(preferredFoot = next) }
        _soccerState.update { it.copy(config = it.config.copy(preferredFoot = next)) }
    }

    fun updatePlayer1Name(name: String) {
        _setupConfig.update { it.copy(player1Name = name.take(16)) }
    }

    fun updatePlayer2Name(name: String) {
        _setupConfig.update { it.copy(player2Name = name.take(16)) }
    }

    fun applyLobbyCheckedInPlayers(names: List<String>) {
        if (names.isEmpty()) return
        _setupConfig.update { cfg ->
            val p1 = names.first().take(16)
            val p2 = names.getOrNull(1)?.take(16)
            cfg.copy(
                player1Name = p1,
                player2Name = p2 ?: cfg.player2Name,
                playMode = if (p2 != null && !cfg.playMode.isTwoPlayer) {
                    SoccerPlayMode.TWO_PLAYER_DUEL
                } else {
                    cfg.playMode
                }
            )
        }
    }

    fun flipCameraLens() {
        viewModelScope.launch {
            val next = if (settings.value.cameraLens == CameraLensOption.BACK) {
                CameraLensOption.FRONT
            } else CameraLensOption.BACK
            settingsRepository.setCameraLens(next)
        }
    }

    fun toggleSound() {
        viewModelScope.launch {
            settingsRepository.setSoundEnabled(!settings.value.soundEnabled)
        }
    }

    fun toggleTouchFallback() {
        isTouchMode = !isTouchMode
        gestureProcessor.reset()
        _soccerState.update { st ->
            st.copy(
                motion = st.motion.copy(
                    isTouchFallback = isTouchMode,
                    framingHint = if (isTouchMode) {
                        "Drag & flick on pitch to shoot!"
                    } else {
                        "Step back so your knees & ankles are visible"
                    }
                )
            )
        }
    }

    fun togglePause() {
        _soccerState.update { it.copy(isPaused = !it.isPaused) }
    }

    fun startNewMatch() {
        stopMatchLoop()
        gestureProcessor.reset()
        val cfg = _setupConfig.value
        val targets = if (cfg.playMode == SoccerPlayMode.TARGET_RUSH) {
            SoccerPhysicsEngine.buildTargetRushZones()
        } else {
            emptyList()
        }
        val winTarget = when (cfg.playMode) {
            SoccerPlayMode.TARGET_RUSH -> 6
            SoccerPlayMode.SHOOTOUT_SOLO -> when (cfg.difficulty) {
                DifficultyLevel.EASY -> 3
                DifficultyLevel.NORMAL -> 4
                DifficultyLevel.HARD -> 4
            }
            SoccerPlayMode.TWO_PLAYER_DUEL -> 0
        }

        _soccerState.value = SoccerUiState(
            config = cfg,
            phase = SoccerMatchPhase.READY_TO_KICK,
            currentRound = 1,
            totalRounds = 5,
            isSuddenDeath = false,
            activeKickerSlot = 1,
            ball = SoccerBallState(isGoldenBall = false),
            keeper = GoalkeeperState(jerseyColor = keeperColorFor(cfg.difficulty)),
            targets = targets,
            motion = _soccerState.value.motion.copy(isTouchFallback = isTouchMode),
            statusHint = kickerReadyHint(cfg, slot = 1, round = 1, isGolden = false),
            isGoldenBallRound = false,
            targetWinScore = winTarget
        )

        if (settings.value.soundEnabled) {
            soundEngine.playSoccerWhistle()
        }
        startGameLoop()
    }

    fun rematch() {
        startNewMatch()
    }

    fun stopMatchLoop() {
        loopJob?.cancel()
        loopJob = null
        nextRoundJob?.cancel()
        nextRoundJob = null
        calloutJob?.cancel()
        calloutJob = null
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val st = _soccerState.value
        if (st.isPaused) return

        val canKick = st.phase == SoccerMatchPhase.READY_TO_KICK
        val allowOverhead = st.phase == SoccerMatchPhase.MATCH_COMPLETE

        val result = gestureProcessor.processFrame(
            pose = pose,
            preferredFoot = st.config.preferredFoot,
            swingSensitivity = settings.value.swingSensitivity,
            canKickNow = canKick,
            allowOverheadAction = allowOverhead,
            handsFreeMode = settings.value.handsFreeMode,
            isTouchFallback = isTouchMode,
            allowExitHomeGesture = allowOverhead
        )

        _soccerState.update { current ->
            current.copy(
                motion = result.motionState,
                kickerWindupAmount = if (current.phase == SoccerMatchPhase.READY_TO_KICK) {
                    result.motionState.windupProgress
                } else 0f
            )
        }

        if (canKick && result.kick != null) {
            executeKick(result.kick)
        } else if (allowOverhead && result.exitHomeConfirmed) {
            _exitHomeEvents.tryEmit(Unit)
        } else if (allowOverhead && result.overheadConfirmed) {
            rematch()
        }
    }

    fun onTouchKick(impulse: SoccerKickImpulse) {
        val st = _soccerState.value
        if (st.isPaused || st.phase != SoccerMatchPhase.READY_TO_KICK) return
        executeKick(impulse)
    }

    private fun executeKick(impulse: SoccerKickImpulse) {
        val st = _soccerState.value
        if (st.phase != SoccerMatchPhase.READY_TO_KICK) return

        val setup = SoccerPhysicsEngine.launchPenaltyKick(
            impulse = impulse,
            difficulty = st.config.difficulty,
            isGoldenBall = st.isGoldenBallRound,
            currentKeeper = st.keeper
        )

        if (settings.value.soundEnabled) {
            soundEngine.playSoccerKick(setup.ball.isPowerShot)
        }
        if (settings.value.hapticsEnabled) {
            triggerHaptic(if (setup.ball.isPowerShot) 50L else 28L)
        }

        _soccerState.update { current ->
            current.copy(
                phase = SoccerMatchPhase.BALL_IN_FLIGHT,
                ball = setup.ball,
                keeper = setup.keeper,
                kickerAnimProgress = 1f,
                kickerWindupAmount = 0f,
                lastShotSpeedKph = setup.estimatedSpeedKph,
                statusHint = if (setup.ball.isPowerShot) "POWER STRIKE! ${setup.estimatedSpeedKph} km/h!" else "Shot away! ${setup.estimatedSpeedKph} km/h"
            )
        }
    }

    private fun startGameLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                delay(16L)
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.005f, 0.032f)
                lastNs = nowNs

                val st = _soccerState.value
                if (st.isPaused) continue

                stepVisualEffects(dt)

                if (st.phase == SoccerMatchPhase.READY_TO_KICK || st.phase == SoccerMatchPhase.BALL_IN_FLIGHT) {
                    stepPhysicsFrame(dt)
                }
            }
        }
    }

    private fun stepVisualEffects(dt: Float) {
        _soccerState.update { current ->
            val nextNet = current.netImpact?.let { imp ->
                val p = imp.progress + dt * 1.55f
                if (p >= 1f) null else imp.copy(progress = p)
            }
            val nextKickerAnim = (current.kickerAnimProgress - dt * 3.2f).coerceAtLeast(0f)
            val nextShake = (current.cameraShake - dt * 3.4f).coerceAtLeast(0f)
            val nextConfetti = if (current.confetti.isNotEmpty()) {
                current.confetti.map { c ->
                    var ny = c.y + c.vy * dt
                    var nx = c.x + c.vx * dt
                    if (ny > 1.08f) {
                        ny = -0.05f
                        nx = Random.nextFloat()
                    }
                    c.copy(x = nx, y = ny, rotation = c.rotation + 145f * dt)
                }
            } else emptyList()

            current.copy(
                netImpact = nextNet,
                kickerAnimProgress = nextKickerAnim,
                cameraShake = nextShake,
                confetti = nextConfetti
            )
        }
    }

    private fun stepPhysicsFrame(dt: Float) {
        val st = _soccerState.value
        val stepRes = SoccerPhysicsEngine.step(
            ball = st.ball,
            keeper = st.keeper,
            targets = st.targets,
            difficulty = st.config.difficulty,
            isGoldenBall = st.isGoldenBallRound,
            dtSec = dt
        )

        var resolvedEvent: SoccerPhysicsEngine.StepEvent.ShotResolved? = null
        var hitClang = false
        var targetBonusPts = 0

        for (ev in stepRes.events) {
            when (ev) {
                is SoccerPhysicsEngine.StepEvent.PostOrBarClang -> hitClang = true
                is SoccerPhysicsEngine.StepEvent.TargetHit -> targetBonusPts += ev.bonusPoints
                is SoccerPhysicsEngine.StepEvent.ShotResolved -> resolvedEvent = ev
            }
        }

        _soccerState.update { current ->
            current.copy(
                ball = stepRes.ball,
                keeper = stepRes.keeper,
                targets = stepRes.targets,
                cameraShake = if (hitClang) 1.0f else current.cameraShake
            )
        }

        if (resolvedEvent != null) {
            handleShotResolved(resolvedEvent, targetBonusPts)
        }
    }

    private fun handleShotResolved(
        ev: SoccerPhysicsEngine.StepEvent.ShotResolved,
        targetBonusPts: Int
    ) {
        val st = _soccerState.value
        val outcome = ev.outcome
        val isGoal = outcome.isGoal

        val basePoints = when {
            !isGoal -> 0
            st.isGoldenBallRound -> 2
            else -> 1
        }
        val totalPtsEarned = basePoints + targetBonusPts

        // Audio & Announcer feedback
        if (settings.value.soundEnabled) {
            when (outcome) {
                SoccerShotOutcome.GOAL,
                SoccerShotOutcome.TOP_BIN_GOAL,
                SoccerShotOutcome.POWER_GOAL,
                SoccerShotOutcome.GOLDEN_GOAL -> soundEngine.playSoccerGoal()
                SoccerShotOutcome.SAVED -> soundEngine.playSoccerSave()
                SoccerShotOutcome.POST_HIT,
                SoccerShotOutcome.CROSSBAR_HIT -> soundEngine.playSoccerPostClang()
                SoccerShotOutcome.WIDE_MISS -> soundEngine.playGutterWhomp()
            }
        }
        if (canSpeak()) {
            when (outcome) {
                SoccerShotOutcome.GOAL,
                SoccerShotOutcome.TOP_BIN_GOAL,
                SoccerShotOutcome.POWER_GOAL,
                SoccerShotOutcome.GOLDEN_GOAL -> voiceAnnouncer.announceSoccerGoal(
                    isTopBin = outcome == SoccerShotOutcome.TOP_BIN_GOAL,
                    isGolden = outcome == SoccerShotOutcome.GOLDEN_GOAL,
                    isPower = outcome == SoccerShotOutcome.POWER_GOAL
                )
                SoccerShotOutcome.SAVED -> voiceAnnouncer.announceSoccerSave()
                SoccerShotOutcome.POST_HIT -> voiceAnnouncer.announceSoccerPost(isCrossbar = false)
                SoccerShotOutcome.CROSSBAR_HIT -> voiceAnnouncer.announceSoccerPost(isCrossbar = true)
                SoccerShotOutcome.WIDE_MISS -> Unit
            }
        }
        if (settings.value.hapticsEnabled && (isGoal || outcome == SoccerShotOutcome.POST_HIT || outcome == SoccerShotOutcome.CROSSBAR_HIT)) {
            triggerHaptic(if (isGoal) 45L else 60L)
        }

        val record = SoccerRoundRecord(
            roundNumber = st.currentRound,
            kickerSlot = st.activeKickerSlot,
            isGoldenBall = st.isGoldenBallRound,
            outcome = outcome,
            pointsAwarded = totalPtsEarned,
            speedKph = st.lastShotSpeedKph,
            hitTargetBonus = ev.hitTargetBonus
        )

        val p1Points = if (st.activeKickerSlot == 1) st.player1Points + totalPtsEarned else st.player1Points
        val p2Points = if (st.activeKickerSlot == 2) st.player2Points + totalPtsEarned else st.player2Points
        val p1Goals = if (st.activeKickerSlot == 1 && isGoal) st.player1Goals + 1 else st.player1Goals
        val p2Goals = if (st.activeKickerSlot == 2 && isGoal) st.player2Goals + 1 else st.player2Goals
        val p1Rounds = if (st.activeKickerSlot == 1) st.player1Rounds + record else st.player1Rounds
        val p2Rounds = if (st.activeKickerSlot == 2) st.player2Rounds + record else st.player2Rounds

        val nextStreak = if (isGoal) st.currentStreak + 1 else 0
        val nextBestStreak = maxOf(st.bestStreak, nextStreak)
        val nextTopBins = st.topBinGoals + if (outcome == SoccerShotOutcome.TOP_BIN_GOAL) 1 else 0
        val nextPowerGoals = st.powerGoals + if (outcome == SoccerShotOutcome.POWER_GOAL || (isGoal && st.ball.isPowerShot)) 1 else 0

        val netImpact = if (isGoal) {
            SoccerNetImpact(
                x = ev.impactX,
                y = ev.impactY,
                strength = if (st.ball.isPowerShot) 1.35f else 0.95f,
                progress = 0f
            )
        } else null

        val subtitle = buildString {
            append("${st.lastShotSpeedKph} km/h")
            if (isGoal) append(" • +$totalPtsEarned ${if (totalPtsEarned == 1) "PT" else "PTS"}")
            if (ev.hitTargetBonus) append(" • TARGET BONUS!")
        }

        showCallout(
            CelebrationCallout(
                title = outcome.title,
                subtitle = subtitle,
                accentColor = outcome.accentColor,
                showConfetti = isGoal
            ),
            durationMs = 1550L
        )

        val matchFinished = isShootoutFinished(
            cfg = st.config,
            currentRound = st.currentRound,
            totalRounds = st.totalRounds,
            activeSlot = st.activeKickerSlot,
            p1Points = p1Points,
            p2Points = p2Points
        )

        if (matchFinished) {
            val playerWon = if (st.config.playMode.isTwoPlayer) {
                p1Points >= p2Points
            } else {
                p1Points >= st.targetWinScore
            }

            _soccerState.update { current ->
                current.copy(
                    phase = SoccerMatchPhase.MATCH_COMPLETE,
                    player1Points = p1Points,
                    player2Points = p2Points,
                    player1Goals = p1Goals,
                    player2Goals = p2Goals,
                    player1Rounds = p1Rounds,
                    player2Rounds = p2Rounds,
                    netImpact = netImpact,
                    currentStreak = nextStreak,
                    bestStreak = nextBestStreak,
                    topBinGoals = nextTopBins,
                    powerGoals = nextPowerGoals,
                    confetti = if (playerWon) spawnConfetti() else emptyList(),
                    cameraShake = if (isGoal && st.ball.isPowerShot) 0.85f else current.cameraShake,
                    statusHint = if (playerWon) "SHOOTOUT CHAMPION!" else "GOOD SHOOTOUT!"
                )
            }

            if (canSpeak()) {
                val winnerText = if (st.config.playMode.isTwoPlayer) {
                    if (p1Points > p2Points) "${st.config.player1Name} wins the penalty duel!"
                    else "${st.config.player2Name} wins the penalty duel!"
                } else {
                    if (playerWon) "Shootout victory with $p1Points points!"
                    else "Full time! You finished with $p1Points points!"
                }
                voiceAnnouncer.announceSoccerWinner(winnerText)
            }

            awardPostMatchRewards(
                playerWon = playerWon,
                p1Points = p1Points,
                p2Points = p2Points,
                p1Goals = p1Goals,
                shotsTaken = p1Rounds.size,
                topBins = nextTopBins,
                powerGoals = nextPowerGoals,
                bestStreak = nextBestStreak
            )
        } else {
            _soccerState.update { current ->
                current.copy(
                    phase = SoccerMatchPhase.ROUND_RESULT,
                    player1Points = p1Points,
                    player2Points = p2Points,
                    player1Goals = p1Goals,
                    player2Goals = p2Goals,
                    player1Rounds = p1Rounds,
                    player2Rounds = p2Rounds,
                    netImpact = netImpact,
                    currentStreak = nextStreak,
                    bestStreak = nextBestStreak,
                    topBinGoals = nextTopBins,
                    powerGoals = nextPowerGoals,
                    cameraShake = if (isGoal && st.ball.isPowerShot) 0.70f else current.cameraShake,
                    statusHint = outcome.title
                )
            }

            nextRoundJob?.cancel()
            nextRoundJob = viewModelScope.launch {
                delay(1650L)
                advanceToNextKick()
            }
        }
    }

    private fun isShootoutFinished(
        cfg: SoccerSetupConfig,
        currentRound: Int,
        totalRounds: Int,
        activeSlot: Int,
        p1Points: Int,
        p2Points: Int
    ): Boolean {
        if (!cfg.playMode.isTwoPlayer) {
            return currentRound >= totalRounds
        }
        // In 2-player duel, finish only after Player 2 completes the round
        if (activeSlot == 1) return false
        if (currentRound < totalRounds) return false
        return p1Points != p2Points // Tied after round 5 -> Sudden Death!
    }

    private fun advanceToNextKick() {
        val st = _soccerState.value
        if (st.phase == SoccerMatchPhase.MATCH_COMPLETE) return

        val nextSlot: Int
        val nextRound: Int
        val suddenDeath: Boolean

        if (st.config.playMode.isTwoPlayer) {
            if (st.activeKickerSlot == 1) {
                nextSlot = 2
                nextRound = st.currentRound
                suddenDeath = st.isSuddenDeath
            } else {
                nextSlot = 1
                nextRound = st.currentRound + 1
                suddenDeath = nextRound > st.totalRounds
            }
        } else {
            nextSlot = 1
            nextRound = st.currentRound + 1
            suddenDeath = false
        }

        val isGolden = !st.config.playMode.isTwoPlayer && nextRound == st.totalRounds
        gestureProcessor.resetForNextKick()

        if (settings.value.soundEnabled) {
            soundEngine.playSoccerWhistle()
        }

        _soccerState.update { current ->
            current.copy(
                phase = SoccerMatchPhase.READY_TO_KICK,
                currentRound = nextRound,
                isSuddenDeath = suddenDeath,
                activeKickerSlot = nextSlot,
                ball = SoccerBallState(isGoldenBall = isGolden),
                keeper = GoalkeeperState(jerseyColor = keeperColorFor(current.config.difficulty)),
                isGoldenBallRound = isGolden,
                statusHint = kickerReadyHint(current.config, nextSlot, nextRound, isGolden)
            )
        }
    }

    private fun kickerReadyHint(
        cfg: SoccerSetupConfig,
        slot: Int,
        round: Int,
        isGolden: Boolean
    ): String {
        val kicker = if (slot == 1) cfg.player1Name.ifBlank { "Player 1" } else cfg.player2Name.ifBlank { "Player 2" }
        return when {
            isGolden -> "ROUND $round GOLDEN BALL (2x PTS)! Kick to win!"
            cfg.playMode.isTwoPlayer -> "$kicker's Kick (Round $round) — Swing foot to shoot!"
            else -> "Kick $round/5 — Step to aim & kick toward goal!"
        }
    }

    private fun awardPostMatchRewards(
        playerWon: Boolean,
        p1Points: Int,
        p2Points: Int,
        p1Goals: Int,
        shotsTaken: Int,
        topBins: Int,
        powerGoals: Int,
        bestStreak: Int
    ) {
        viewModelScope.launch {
            val currentEpochDay = System.currentTimeMillis() / 86_400_000L
            val wallet = scoreRepository.ensureWalletInitialized()
            val syntheticScore = (if (playerWon) 185 else 110) + (p1Points * 12) + (topBins * 10)

            val summary = RewardCalculator.calculateMatchReward(
                mode = GameMode.STANDARD,
                bestHumanScore = syntheticScore.coerceIn(70, 295),
                strikes = (p1Goals + topBins).coerceAtMost(12),
                spares = powerGoals.coerceAtMost(10),
                challengeCompleted = playerWon,
                previousRewardPoints = wallet.rewardMeterPoints,
                previousDailyStreak = wallet.dailyStreak,
                lastPlayEpochDay = wallet.lastPlayEpochDay,
                currentEpochDay = currentEpochDay
            )

            val cfg = _soccerState.value.config
            val opponentLabel = if (cfg.playMode.isTwoPlayer) cfg.player2Name.ifBlank { "Player 2" } else "AI Keeper"
            val scoreSummary = if (cfg.playMode.isTwoPlayer) {
                "$p1Points - $p2Points Pts"
            } else {
                "$p1Points Pts ($p1Goals/$shotsTaken)"
            }

            scoreRepository.saveCompletedSoccerMatch(
                playModeLabel = cfg.playMode.label,
                difficultyName = cfg.difficulty.name,
                player1Name = cfg.player1Name.ifBlank { "Player 1" },
                opponentLabel = opponentLabel,
                playerWon = playerWon,
                scoreSummary = scoreSummary,
                goalsScored = p1Goals,
                shotsTaken = shotsTaken,
                topBinGoals = topBins,
                powerGoals = powerGoals,
                bestStreak = bestStreak
            )

            scoreRepository.updateWallet { w ->
                w.copy(
                    strikeCoins = w.strikeCoins + summary.totalCoinsEarned,
                    giftTokens = w.giftTokens + summary.giftTokensEarned,
                    rewardMeterPoints = summary.rewardPointsAfter,
                    dailyStreak = summary.newDailyStreak,
                    lastPlayEpochDay = maxOf(w.lastPlayEpochDay, currentEpochDay)
                )
            }

            if (settings.value.soundEnabled && summary.totalCoinsEarned > 0) {
                soundEngine.playCoinEarned()
            }

            _soccerState.update { it.copy(lastMatchReward = summary) }
        }
    }

    private fun keeperColorFor(difficulty: DifficultyLevel) = when (difficulty) {
        DifficultyLevel.EASY -> ArcadeAqua
        DifficultyLevel.NORMAL -> ArcadeGold
        DifficultyLevel.HARD -> ArcadeBerry
    }

    private fun triggerHaptic(durationMs: Long) {
        try {
            val app = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun showCallout(callout: CelebrationCallout, durationMs: Long) {
        calloutJob?.cancel()
        _soccerState.update { it.copy(callout = callout) }
        calloutJob = viewModelScope.launch {
            delay(durationMs)
            _soccerState.update { it.copy(callout = null) }
        }
    }

    private fun spawnConfetti(): List<ConfettiParticle> {
        val colors = listOf(ArcadeCoral, ArcadeAqua, ArcadeGold, ArcadeMint, ArcadeBerry)
        return List(48) {
            ConfettiParticle(
                x = Random.nextFloat(),
                y = Random.nextFloat() * 0.45f - 0.1f,
                vx = (Random.nextFloat() - 0.5f) * 0.25f,
                vy = 0.22f + Random.nextFloat() * 0.30f,
                size = 8f + Random.nextFloat() * 10f,
                color = colors[it % colors.size],
                rotation = Random.nextFloat() * 360f
            )
        }
    }

    private fun canSpeak(): Boolean =
        settings.value.soundEnabled && settings.value.voiceAnnouncerEnabled

    override fun onCleared() {
        super.onCleared()
        stopMatchLoop()
        soundEngine.release()
        voiceAnnouncer.release()
    }
}
