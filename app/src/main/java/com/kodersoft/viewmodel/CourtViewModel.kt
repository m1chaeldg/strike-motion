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
import com.kodersoft.engine.CourtPhysicsEngine
import com.kodersoft.engine.CourtRulesEngine
import com.kodersoft.model.AiSkillLevel
import com.kodersoft.model.AppSettings
import com.kodersoft.model.BowlerLoadout
import com.kodersoft.model.CameraLensOption
import com.kodersoft.model.CelebrationCallout
import com.kodersoft.model.ConfettiParticle
import com.kodersoft.model.CosmeticCatalog
import com.kodersoft.model.CourtImpactEffect
import com.kodersoft.model.CourtMatchLength
import com.kodersoft.model.CourtMatchPhase
import com.kodersoft.model.CourtPlayMode
import com.kodersoft.model.CourtPlayerState
import com.kodersoft.model.CourtSport
import com.kodersoft.model.CourtSurfaceTheme
import com.kodersoft.model.CourtTeam
import com.kodersoft.model.CourtUiState
import com.kodersoft.model.DifficultyLevel
import com.kodersoft.model.GameMode
import com.kodersoft.model.Handedness
import com.kodersoft.model.MatchRewardSummary
import com.kodersoft.model.PlayerAvatar
import com.kodersoft.model.PoseSnapshot
import com.kodersoft.model.ProjectileState
import com.kodersoft.model.RacketSwingImpulse
import com.kodersoft.model.RacketTheme
import com.kodersoft.model.RewardCalculator
import com.kodersoft.model.ShotType
import com.kodersoft.model.SwingTimingRating
import com.kodersoft.model.CourtSetupConfig
import com.kodersoft.motion.RacketGestureProcessor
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class CourtViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val scoreRepository = ScoreRepository(BowlingDatabase.getInstance(application).bowlingDao())
    private val gestureProcessor = RacketGestureProcessor()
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

    private val _setupConfig = MutableStateFlow(CourtSetupConfig())
    val setupConfig: StateFlow<CourtSetupConfig> = _setupConfig.asStateFlow()

    private val _courtState = MutableStateFlow(CourtUiState())
    val courtState: StateFlow<CourtUiState> = _courtState.asStateFlow()

    private var loopJob: Job? = null
    private var aiServeJob: Job? = null
    private var pointResetJob: Job? = null
    private var calloutJob: Job? = null
    private var aiShotTriggeredForFlight = false
    private var isTouchMode = false
    private var lastBodyCenterNorm = 0.5f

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

    fun selectSport(sport: CourtSport) {
        _setupConfig.update { cfg ->
            val defaultTheme = if (sport == CourtSport.BADMINTON) {
                if (cfg.surfaceTheme == CourtSurfaceTheme.TOURNAMENT_BLUE ||
                    cfg.surfaceTheme == CourtSurfaceTheme.ROLAND_CLAY
                ) {
                    CourtSurfaceTheme.EMERALD_ARENA
                } else cfg.surfaceTheme
            } else {
                if (cfg.surfaceTheme == CourtSurfaceTheme.EMERALD_ARENA) {
                    CourtSurfaceTheme.TOURNAMENT_BLUE
                } else cfg.surfaceTheme
            }
            cfg.copy(sport = sport, surfaceTheme = defaultTheme)
        }
    }

    fun selectPlayMode(mode: CourtPlayMode) {
        _setupConfig.update { it.copy(playMode = mode) }
    }

    fun selectMatchLength(length: CourtMatchLength) {
        _setupConfig.update { it.copy(matchLength = length) }
    }

    fun selectDifficulty(difficulty: DifficultyLevel) {
        _setupConfig.update { it.copy(difficulty = difficulty) }
    }

    fun selectSurfaceTheme(theme: CourtSurfaceTheme) {
        _setupConfig.update { it.copy(surfaceTheme = theme) }
    }

    fun selectPlayer1Racket(racket: RacketTheme) {
        _setupConfig.update { it.copy(player1Racket = racket) }
    }

    fun selectPlayer2Racket(racket: RacketTheme) {
        _setupConfig.update { it.copy(player2Racket = racket) }
    }

    fun updatePlayer1Name(name: String) {
        _setupConfig.update { it.copy(player1Name = name.take(16)) }
    }

    fun updatePlayer2Name(name: String) {
        _setupConfig.update { it.copy(player2Name = name.take(16)) }
    }

    fun togglePlayer1Handedness() {
        _setupConfig.update {
            it.copy(
                player1Handedness = if (it.player1Handedness == Handedness.RIGHT) {
                    Handedness.LEFT
                } else Handedness.RIGHT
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
        _courtState.update { st ->
            st.copy(
                motion = st.motion.copy(
                    isTouchFallback = isTouchMode,
                    framingHint = if (isTouchMode) {
                        "Swipe on court or tap controls to swing"
                    } else {
                        "Step into camera view and swing!"
                    }
                )
            )
        }
    }

    fun togglePause() {
        _courtState.update { it.copy(isPaused = !it.isPaused) }
    }

    fun startNewMatch() {
        stopMatchLoop()
        gestureProcessor.reset()
        val cfg = _setupConfig.value
        val loadout = bowlerLoadout.value
        val players = buildRoster(cfg, loadout)
        val initialScore = CourtRulesEngine.initialScore(cfg.sport, cfg.matchLength)

        val positioned = positionPlayersForServe(
            players = players,
            servingTeam = initialScore.servingTeam,
            serveFromRight = initialScore.serveFromRight,
            isDoubles = cfg.playMode.isDoubles
        )

        _courtState.value = CourtUiState(
            config = cfg,
            phase = CourtMatchPhase.PRE_SERVE,
            players = positioned,
            projectile = resetBallForServe(positioned, initialScore.servingTeam),
            score = initialScore,
            motion = _courtState.value.motion.copy(isTouchFallback = isTouchMode),
            activeHitterHint = if (initialScore.servingTeam == CourtTeam.PLAYER) {
                "Your Serve! Swing or tap Serve"
            } else {
                "Opponent Serving..."
            }
        )

        startGameLoop()
        scheduleOpponentServeIfNeeded()
    }

    fun rematch() {
        startNewMatch()
    }

    fun stopMatchLoop() {
        loopJob?.cancel()
        loopJob = null
        aiServeJob?.cancel()
        aiServeJob = null
        pointResetJob?.cancel()
        pointResetJob = null
        calloutJob?.cancel()
        calloutJob = null
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val st = _courtState.value
        if (st.isPaused || st.phase == CourtMatchPhase.MATCH_COMPLETE) return

        val human = st.players.firstOrNull { it.team == CourtTeam.PLAYER && it.isHuman } ?: return
        val canHit = st.phase == CourtMatchPhase.RALLY &&
            CourtPhysicsEngine.isInHittingWindow(st.projectile, CourtTeam.PLAYER, human.z)
        val isPreServe = st.phase == CourtMatchPhase.PRE_SERVE && st.score.servingTeam == CourtTeam.PLAYER

        val result = gestureProcessor.processFrame(
            pose = pose,
            handedness = human.handedness,
            swingSensitivity = settings.value.swingSensitivity,
            canHitNow = canHit,
            isSmashWindowOpen = canHit && st.projectile.isSmashChance,
            isPreServe = isPreServe,
            isTouchFallback = isTouchMode
        )
        lastBodyCenterNorm = result.bodyCenterXNorm

        _courtState.update { current ->
            current.copy(motion = result.motionState.copy(lastTimingRating = current.motion.lastTimingRating))
        }

        if (isPreServe && (result.overheadServeReady || result.swing != null)) {
            val serveImpulse = result.swing?.copy(shotType = ShotType.SERVE) ?: RacketSwingImpulse(
                aimX = if (st.score.serveFromRight) -0.35f else 0.35f,
                speedNorm = 0.72f,
                shotType = ShotType.SERVE,
                isOverhead = true
            )
            executePlayerSwing(serveImpulse)
        } else if (st.phase == CourtMatchPhase.RALLY && result.swing != null) {
            executePlayerSwing(result.swing)
        }
    }

    fun onTouchSwing(impulse: RacketSwingImpulse) {
        val st = _courtState.value
        if (st.isPaused || st.phase == CourtMatchPhase.MATCH_COMPLETE) return
        if (st.phase == CourtMatchPhase.PRE_SERVE && st.score.servingTeam == CourtTeam.PLAYER) {
            executePlayerSwing(impulse.copy(shotType = ShotType.SERVE))
        } else if (st.phase == CourtMatchPhase.RALLY) {
            executePlayerSwing(impulse)
        }
    }

    private fun executePlayerSwing(impulse: RacketSwingImpulse) {
        val st = _courtState.value
        val cfg = st.config
        val isDoubles = cfg.playMode.isDoubles

        if (st.phase == CourtMatchPhase.PRE_SERVE && st.score.servingTeam == CourtTeam.PLAYER) {
            val server = st.players.firstOrNull { it.team == CourtTeam.PLAYER && it.isHuman }
                ?: st.players.first { it.team == CourtTeam.PLAYER }
            val crossCourtX = if (st.score.serveFromRight) -0.45f else 0.45f
            val aim = ((impulse.aimX * 0.45f) + (crossCourtX * 0.55f)).coerceIn(-0.78f, 0.78f)
            val shot = CourtPhysicsEngine.launchShot(
                sport = cfg.sport,
                hitterTeam = CourtTeam.PLAYER,
                startX = server.x,
                startY = if (cfg.sport == CourtSport.TENNIS) 1.85f else 1.05f,
                startZ = server.z + 0.04f,
                impulse = impulse.copy(aimX = aim, shotType = ShotType.SERVE),
                timingRating = SwingTimingRating.NICE,
                isDoubles = isDoubles,
                isServe = true
            )
            aiShotTriggeredForFlight = false
            playHitFeedback(cfg.sport, isSmash = false)
            _courtState.update { current ->
                current.copy(
                    phase = CourtMatchPhase.RALLY,
                    projectile = shot,
                    players = current.players.map { p ->
                        if (p.id == server.id) {
                            p.copy(swingAnimProgress = 1f, lastShotType = ShotType.SERVE, isSmashPose = true)
                        } else p
                    },
                    score = current.score.copy(rallyCount = 1),
                    activeHitterHint = "Rally Live!"
                )
            }
            return
        }

        if (st.phase != CourtMatchPhase.RALLY) return
        if (st.projectile.lastHitterTeam == CourtTeam.PLAYER) return

        // Choose best eligible human player (in 2P co-op, pick closer to incoming ball or slotHint)
        val humans = st.players.filter { it.team == CourtTeam.PLAYER && it.isHuman }
        val hitter = if (humans.size >= 2) {
            humans.minByOrNull { abs(it.x - st.projectile.x) + abs(it.z - st.projectile.z) } ?: humans.first()
        } else {
            humans.firstOrNull()
        } ?: return

        val inWindow = CourtPhysicsEngine.isInHittingWindow(st.projectile, CourtTeam.PLAYER, hitter.z)
        if (!inWindow) {
            // Visual swing whiff animation without launching ball
            _courtState.update { current ->
                current.copy(
                    players = current.players.map { p ->
                        if (p.id == hitter.id) p.copy(swingAnimProgress = 1f, lastShotType = impulse.shotType) else p
                    }
                )
            }
            return
        }

        val timing = CourtPhysicsEngine.evaluateTiming(st.projectile, hitter.z)
        val finalShotType = if ((impulse.isOverhead || st.projectile.y >= 1.55f) &&
            (st.projectile.isSmashChance || impulse.shotType == ShotType.SMASH)
        ) {
            ShotType.SMASH
        } else {
            impulse.shotType
        }

        val launched = CourtPhysicsEngine.launchShot(
            sport = cfg.sport,
            hitterTeam = CourtTeam.PLAYER,
            startX = st.projectile.x,
            startY = st.projectile.y.coerceAtLeast(0.55f),
            startZ = st.projectile.z,
            impulse = impulse.copy(shotType = finalShotType),
            timingRating = timing,
            isDoubles = isDoubles,
            isServe = false
        )

        aiShotTriggeredForFlight = false
        val isSmash = finalShotType == ShotType.SMASH
        playHitFeedback(cfg.sport, isSmash = isSmash)
        if (isSmash && canSpeak()) {
            voiceAnnouncer.announceCourtSmash()
        }

        val badgeColor = if (isSmash) ArcadeCoral else timing.color
        val impactLabel = if (isSmash) "SMASH!" else timing.label

        _courtState.update { current ->
            current.copy(
                projectile = launched,
                players = current.players.map { p ->
                    if (p.id == hitter.id) {
                        p.copy(
                            swingAnimProgress = 1f,
                            lastShotType = finalShotType,
                            isSmashPose = isSmash
                        )
                    } else p
                },
                motion = current.motion.copy(lastTimingRating = timing),
                score = current.score.copy(rallyCount = current.score.rallyCount + 1),
                impacts = (current.impacts + CourtImpactEffect(
                    x = st.projectile.x,
                    z = st.projectile.z,
                    label = impactLabel,
                    color = badgeColor
                )).takeLast(6),
                cameraShake = if (isSmash) 1.0f else current.cameraShake,
                activeHitterHint = "Opponent returning..."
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

                val st = _courtState.value
                if (st.isPaused) continue

                stepEffects(dt)

                if (st.phase == CourtMatchPhase.RALLY) {
                    stepRallyFrame(dt)
                }
            }
        }
    }

    private fun stepEffects(dt: Float) {
        _courtState.update { current ->
            val updatedImpacts = current.impacts.mapNotNull { eff ->
                val p = eff.progress + dt * 1.45f
                if (p >= 1f) null else eff.copy(progress = p)
            }
            val updatedConfetti = if (current.confetti.isNotEmpty()) {
                current.confetti.map { c ->
                    var ny = c.y + c.vy * dt
                    var nx = c.x + c.vx * dt
                    if (ny > 1.08f) {
                        ny = -0.05f
                        nx = Random.nextFloat()
                    }
                    c.copy(x = nx, y = ny, rotation = c.rotation + 140f * dt)
                }
            } else emptyList()

            val decayedShake = (current.cameraShake - dt * 3.5f).coerceAtLeast(0f)
            val decayedNet = (current.netShake - dt * 3.2f).coerceAtLeast(0f)

            val decayedPlayers = current.players.map { p ->
                val nextSwing = (p.swingAnimProgress - dt * 3.8f).coerceAtLeast(0f)
                p.copy(
                    swingAnimProgress = nextSwing,
                    isSmashPose = if (nextSwing > 0f) p.isSmashPose else false
                )
            }

            current.copy(
                players = decayedPlayers,
                impacts = updatedImpacts,
                confetti = updatedConfetti,
                cameraShake = decayedShake,
                netShake = decayedNet
            )
        }
    }

    private fun stepRallyFrame(dt: Float) {
        val current = _courtState.value
        val cfg = current.config
        val isDoubles = cfg.playMode.isDoubles
        val stepRes = CourtPhysicsEngine.step(current.projectile, cfg.sport, isDoubles, dt)
        var proj = stepRes.projectile
        var netShake = current.netShake
        var impacts = current.impacts
        var pointEndedEvent: CourtPhysicsEngine.StepEvent.PointEnded? = null

        for (ev in stepRes.events) {
            when (ev) {
                is CourtPhysicsEngine.StepEvent.NetClipped -> {
                    netShake = 1f
                    if (settings.value.soundEnabled) soundEngine.playNetCord()
                }
                is CourtPhysicsEngine.StepEvent.Bounced -> {
                    if (settings.value.soundEnabled) soundEngine.playCourtBounce()
                    impacts = (impacts + CourtImpactEffect(
                        x = ev.x,
                        z = ev.z,
                        label = if (ev.isInBounds) "" else "OUT",
                        color = if (ev.isInBounds) ColorWhiteSoft else ArcadeCoral
                    )).takeLast(6)
                }
                is CourtPhysicsEngine.StepEvent.PointEnded -> {
                    pointEndedEvent = ev
                }
            }
        }

        // Move players smoothly toward incoming shot or defensive home positions
        val moveSpeed = when (cfg.difficulty) {
            DifficultyLevel.EASY -> 1.15f
            DifficultyLevel.NORMAL -> 1.65f
            DifficultyLevel.HARD -> 2.15f
        }
        val movedPlayers = movePlayersInRally(current.players, proj, isDoubles, moveSpeed, dt)

        // Check AI auto-hit (both Opponent AI and Player's AI Doubles Partner if ball is on their half!)
        var updatedPlayers = movedPlayers
        var updatedScore = current.score
        var cameraShake = current.cameraShake
        var hint = current.activeHitterHint

        if (pointEndedEvent == null && proj.isInFlight && !aiShotTriggeredForFlight) {
            val aiHitter = pickEligibleAiHitter(movedPlayers, proj, isDoubles)
            if (aiHitter != null && CourtPhysicsEngine.isInHittingWindow(proj, aiHitter.team, aiHitter.z)) {
                val reachDist = abs(aiHitter.x - proj.x)
                val maxReach = when (aiHitter.aiSkill) {
                    AiSkillLevel.EASY -> 0.42f
                    AiSkillLevel.NORMAL -> 0.56f
                    AiSkillLevel.HARD -> 0.72f
                }
                if (reachDist <= maxReach) {
                    aiShotTriggeredForFlight = true
                    val aiImpulse = buildAiShotImpulse(aiHitter, proj, cfg)
                    val timing = when (aiHitter.aiSkill) {
                        AiSkillLevel.EASY -> SwingTimingRating.EARLY
                        AiSkillLevel.NORMAL -> SwingTimingRating.NICE
                        AiSkillLevel.HARD -> if (proj.isSmashChance) SwingTimingRating.PERFECT else SwingTimingRating.NICE
                    }
                    proj = CourtPhysicsEngine.launchShot(
                        sport = cfg.sport,
                        hitterTeam = aiHitter.team,
                        startX = proj.x,
                        startY = proj.y.coerceAtLeast(0.55f),
                        startZ = proj.z,
                        impulse = aiImpulse,
                        timingRating = timing,
                        isDoubles = isDoubles,
                        isServe = false
                    )
                    val isSmash = aiImpulse.shotType == ShotType.SMASH
                    playHitFeedback(cfg.sport, isSmash = isSmash)
                    if (isSmash) cameraShake = 0.85f
                    updatedScore = updatedScore.copy(rallyCount = updatedScore.rallyCount + 1)
                    updatedPlayers = updatedPlayers.map { p ->
                        if (p.id == aiHitter.id) {
                            p.copy(swingAnimProgress = 1f, lastShotType = aiImpulse.shotType, isSmashPose = isSmash)
                        } else p
                    }
                    impacts = (impacts + CourtImpactEffect(
                        x = proj.x,
                        z = proj.z,
                        label = if (isSmash) "SMASH!" else aiImpulse.shotType.label.uppercase(),
                        color = aiImpulse.shotType.accentColor
                    )).takeLast(6)
                    hint = if (proj.lastHitterTeam == CourtTeam.OPPONENT) {
                        if (proj.isSmashChance) "SMASH CHANCE! Swing Overhead!" else "Incoming! Swing to return!"
                    } else {
                        "Partner returned!"
                    }
                }
            }
        }

        val human = updatedPlayers.firstOrNull { it.team == CourtTeam.PLAYER && it.isHuman }
        val canHitNow = human != null &&
            proj.isInFlight &&
            CourtPhysicsEngine.isInHittingWindow(proj, CourtTeam.PLAYER, human.z)

        _courtState.update { st ->
            st.copy(
                projectile = proj,
                players = updatedPlayers,
                score = updatedScore,
                impacts = impacts,
                netShake = netShake,
                cameraShake = cameraShake,
                activeHitterHint = hint,
                motion = st.motion.copy(
                    canHitNow = canHitNow,
                    isSmashWindowOpen = canHitNow && proj.isSmashChance
                )
            )
        }

        if (pointEndedEvent != null) {
            handlePointEnded(pointEndedEvent)
        }
    }

    private fun handlePointEnded(ev: CourtPhysicsEngine.StepEvent.PointEnded) {
        val st = _courtState.value
        val cfg = st.config
        val wasPlayerWinner = ev.winnerTeam == CourtTeam.PLAYER

        if (settings.value.soundEnabled) {
            soundEngine.playCourtPointWon(wasPlayerWinner)
        }

        val scoreUpdate = CourtRulesEngine.recordPoint(
            current = st.score,
            winner = ev.winnerTeam,
            sport = cfg.sport,
            length = cfg.matchLength,
            wasAce = ev.reason == "ACE!",
            wasSmash = ev.reason.contains("SMASH"),
            rallyCount = st.score.rallyCount
        )

        val calloutColor = if (wasPlayerWinner) ArcadeMint else ArcadeCoral
        val sub = if (wasPlayerWinner) "Team Player scores!" else "Opponent takes the point"
        showCallout(
            CelebrationCallout(
                title = ev.reason,
                subtitle = sub,
                accentColor = calloutColor,
                showConfetti = scoreUpdate.matchWinner == CourtTeam.PLAYER
            ),
            durationMs = if (scoreUpdate.matchWinner != null) 4200L else 1400L
        )

        if (canSpeak()) {
            scoreUpdate.announcementText?.let { voiceAnnouncer.announceCourtLine(it) }
        }

        val matchWinner = scoreUpdate.matchWinner
        if (matchWinner != null) {
            if (settings.value.soundEnabled && matchWinner == CourtTeam.PLAYER) {
                soundEngine.playCourtMatchVictory()
            }
            _courtState.update { current ->
                current.copy(
                    phase = CourtMatchPhase.MATCH_COMPLETE,
                    score = scoreUpdate.score,
                    confetti = if (matchWinner == CourtTeam.PLAYER) spawnConfetti() else emptyList(),
                    impacts = (current.impacts + CourtImpactEffect(
                        x = ev.impactX,
                        z = ev.impactZ,
                        label = ev.reason,
                        color = calloutColor
                    )).takeLast(6),
                    activeHitterHint = if (matchWinner == CourtTeam.PLAYER) "VICTORY!" else "MATCH OVER"
                )
            }
            awardPostCourtMatchRewards(matchWinner == CourtTeam.PLAYER, scoreUpdate.score)
        } else {
            _courtState.update { current ->
                current.copy(
                    phase = CourtMatchPhase.POINT_OVER,
                    score = scoreUpdate.score,
                    impacts = (current.impacts + CourtImpactEffect(
                        x = ev.impactX,
                        z = ev.impactZ,
                        label = ev.reason,
                        color = calloutColor
                    )).takeLast(6),
                    activeHitterHint = ev.reason
                )
            }
            pointResetJob?.cancel()
            pointResetJob = viewModelScope.launch {
                delay(1500L)
                prepareNextServe()
            }
        }
    }

    private fun prepareNextServe() {
        val st = _courtState.value
        if (st.phase == CourtMatchPhase.MATCH_COMPLETE) return
        val positioned = positionPlayersForServe(
            players = st.players,
            servingTeam = st.score.servingTeam,
            serveFromRight = st.score.serveFromRight,
            isDoubles = st.config.playMode.isDoubles
        )
        _courtState.update { current ->
            current.copy(
                phase = CourtMatchPhase.PRE_SERVE,
                players = positioned,
                projectile = resetBallForServe(positioned, current.score.servingTeam),
                activeHitterHint = if (current.score.servingTeam == CourtTeam.PLAYER) {
                    "Your Serve! Swing or tap Serve"
                } else {
                    "Opponent Serving..."
                }
            )
        }
        scheduleOpponentServeIfNeeded()
    }

    private fun scheduleOpponentServeIfNeeded() {
        val st = _courtState.value
        if (st.phase != CourtMatchPhase.PRE_SERVE || st.score.servingTeam != CourtTeam.OPPONENT) return
        aiServeJob?.cancel()
        aiServeJob = viewModelScope.launch {
            delay(1050L)
            val current = _courtState.value
            if (current.phase != CourtMatchPhase.PRE_SERVE || current.score.servingTeam != CourtTeam.OPPONENT) return@launch
            val server = current.players.firstOrNull { it.team == CourtTeam.OPPONENT } ?: return@launch
            val crossCourtX = if (current.score.serveFromRight) 0.44f else -0.44f
            val jitter = (Random.nextFloat() - 0.5f) * 0.22f
            val speed = when (current.config.difficulty) {
                DifficultyLevel.EASY -> 0.58f
                DifficultyLevel.NORMAL -> 0.74f
                DifficultyLevel.HARD -> 0.90f
            }
            val serve = CourtPhysicsEngine.launchShot(
                sport = current.config.sport,
                hitterTeam = CourtTeam.OPPONENT,
                startX = server.x,
                startY = if (current.config.sport == CourtSport.TENNIS) 1.85f else 1.05f,
                startZ = server.z - 0.04f,
                impulse = RacketSwingImpulse(
                    aimX = (crossCourtX + jitter).coerceIn(-0.75f, 0.75f),
                    speedNorm = speed,
                    shotType = ShotType.SERVE,
                    isOverhead = true
                ),
                timingRating = SwingTimingRating.NICE,
                isDoubles = current.config.playMode.isDoubles,
                isServe = true
            )
            aiShotTriggeredForFlight = false
            playHitFeedback(current.config.sport, isSmash = false)
            _courtState.update { s ->
                s.copy(
                    phase = CourtMatchPhase.RALLY,
                    projectile = serve,
                    players = s.players.map { p ->
                        if (p.id == server.id) p.copy(swingAnimProgress = 1f, lastShotType = ShotType.SERVE, isSmashPose = true) else p
                    },
                    score = s.score.copy(rallyCount = 1),
                    activeHitterHint = "Incoming Serve! Swing to return!"
                )
            }
        }
    }

    private fun awardPostCourtMatchRewards(playerWon: Boolean, finalScore: com.kodersoft.model.CourtScoreState) {
        viewModelScope.launch {
            val currentEpochDay = System.currentTimeMillis() / 86_400_000L
            val wallet = scoreRepository.ensureWalletInitialized()
            val syntheticScore = (if (playerWon) 185 else 115) +
                (finalScore.playerWinners * 4) +
                (finalScore.playerSmashes * 6)

            val summary = RewardCalculator.calculateMatchReward(
                mode = GameMode.STANDARD,
                bestHumanScore = syntheticScore.coerceIn(70, 290),
                strikes = (finalScore.playerWinners + finalScore.playerAces).coerceAtMost(12),
                spares = finalScore.playerSmashes.coerceAtMost(10),
                challengeCompleted = playerWon,
                previousRewardPoints = wallet.rewardMeterPoints,
                previousDailyStreak = wallet.dailyStreak,
                lastPlayEpochDay = wallet.lastPlayEpochDay,
                currentEpochDay = currentEpochDay
            )

            val cfg = _courtState.value.config
            val isTennis = cfg.sport == CourtSport.TENNIS
            val pVal = if (isTennis) finalScore.playerGames else finalScore.playerPoints
            val oVal = if (isTennis) finalScore.opponentGames else finalScore.opponentPoints
            val scoreSummary = if (isTennis) "$pVal - $oVal Games" else "$pVal - $oVal Pts"
            val opponentLabel = if (cfg.playMode.isDoubles) "AI Rivals" else "AI Rival"
            scoreRepository.saveCompletedCourtMatch(
                sportName = cfg.sport.name,
                playModeLabel = cfg.playMode.label,
                difficultyName = cfg.difficulty.name,
                player1Name = cfg.player1Name.ifBlank { "Player 1" },
                opponentLabel = opponentLabel,
                playerWon = playerWon,
                scoreSummary = scoreSummary,
                playerScoreValue = pVal,
                opponentScoreValue = oVal,
                winnersCount = finalScore.playerWinners,
                acesCount = finalScore.playerAces,
                smashesCount = finalScore.playerSmashes,
                bestRally = finalScore.bestRally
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

            _courtState.update { it.copy(lastMatchReward = summary) }
        }
    }

    private fun movePlayersInRally(
        players: List<CourtPlayerState>,
        proj: ProjectileState,
        isDoubles: Boolean,
        aiMoveSpeed: Float,
        dt: Float
    ): List<CourtPlayerState> {
        val hw = CourtPhysicsEngine.halfWidthFor(isDoubles) * 0.90f
        return players.map { p ->
            val desiredX = if (p.team == CourtTeam.PLAYER) {
                if (proj.lastHitterTeam == CourtTeam.OPPONENT) {
                    if (!isDoubles) {
                        proj.predictedLandingX.coerceIn(-hw, hw)
                    } else {
                        // In doubles, closer player chases the shot, partner covers the other half
                        val isRightShot = proj.predictedLandingX >= 0f
                        if ((p.isFrontNetPlayer && isRightShot) || (!p.isFrontNetPlayer && !isRightShot)) {
                            proj.predictedLandingX.coerceIn(-hw, hw)
                        } else {
                            if (p.isFrontNetPlayer) 0.42f else -0.42f
                        }
                    }
                } else {
                    if (p.isHuman && !isTouchMode) {
                        ((lastBodyCenterNorm - 0.5f) * 1.1f).coerceIn(-0.6f, 0.6f)
                    } else if (isDoubles) {
                        if (p.isFrontNetPlayer) 0.40f else -0.40f
                    } else 0f
                }
            } else {
                if (proj.lastHitterTeam == CourtTeam.PLAYER) {
                    if (!isDoubles) {
                        proj.predictedLandingX.coerceIn(-hw, hw)
                    } else {
                        val isRightShot = proj.predictedLandingX >= 0f
                        if ((p.isFrontNetPlayer && isRightShot) || (!p.isFrontNetPlayer && !isRightShot)) {
                            proj.predictedLandingX.coerceIn(-hw, hw)
                        } else {
                            if (p.isFrontNetPlayer) 0.42f else -0.42f
                        }
                    }
                } else {
                    if (isDoubles) {
                        if (p.isFrontNetPlayer) 0.38f else -0.38f
                    } else 0f
                }
            }

            val speed = if (p.isHuman) 2.8f else aiMoveSpeed
            val maxStep = speed * dt
            val dx = desiredX - p.x
            val nextX = if (abs(dx) <= maxStep) desiredX else p.x + kotlin.math.sign(dx) * maxStep
            p.copy(x = nextX, targetX = desiredX)
        }
    }

    private fun pickEligibleAiHitter(
        players: List<CourtPlayerState>,
        proj: ProjectileState,
        isDoubles: Boolean
    ): CourtPlayerState? {
        val candidates = players.filter { !it.isHuman && it.team != proj.lastHitterTeam }
        if (candidates.isEmpty()) return null
        return if (isDoubles) {
            candidates.minByOrNull { abs(it.x - proj.x) + abs(it.z - proj.z) }
        } else {
            candidates.first()
        }
    }

    private fun buildAiShotImpulse(
        hitter: CourtPlayerState,
        proj: ProjectileState,
        cfg: CourtSetupConfig
    ): RacketSwingImpulse {
        val hw = if (cfg.playMode.isDoubles) 0.90f else 0.74f
        val cornerBias = if (Random.nextBoolean()) 1f else -1f
        val spread = when (hitter.aiSkill) {
            AiSkillLevel.EASY -> 0.48f
            AiSkillLevel.NORMAL -> 0.72f
            AiSkillLevel.HARD -> 0.88f
        }
        val targetX = (cornerBias * spread * hw + (Random.nextFloat() - 0.5f) * 0.25f)
            .coerceIn(-hw, hw)

        val roll = Random.nextFloat()
        val shotType = when {
            proj.isSmashChance && hitter.aiSkill != AiSkillLevel.EASY && roll < 0.70f -> ShotType.SMASH
            proj.y >= 1.50f && roll < 0.45f -> ShotType.SMASH
            roll < 0.18f -> ShotType.DROP_SHOT
            roll < 0.34f -> ShotType.LOB_CLEAR
            targetX > hitter.x -> ShotType.FOREHAND
            else -> ShotType.BACKHAND
        }

        val speedNorm = when (hitter.aiSkill) {
            AiSkillLevel.EASY -> 0.56f + Random.nextFloat() * 0.18f
            AiSkillLevel.NORMAL -> 0.70f + Random.nextFloat() * 0.20f
            AiSkillLevel.HARD -> 0.82f + Random.nextFloat() * 0.18f
        }

        return RacketSwingImpulse(
            aimX = targetX,
            speedNorm = speedNorm.coerceIn(0.45f, 1.0f),
            shotType = shotType,
            isOverhead = shotType == ShotType.SMASH
        )
    }

    private fun buildRoster(cfg: CourtSetupConfig, player1Loadout: BowlerLoadout): List<CourtPlayerState> {
        val aiSkill = cfg.difficulty.defaultAiSkill
        val list = mutableListOf<CourtPlayerState>()

        if (!cfg.playMode.isDoubles) {
            list += CourtPlayerState(
                id = 1,
                name = cfg.player1Name.ifBlank { "Player 1" },
                team = CourtTeam.PLAYER,
                isHuman = true,
                isFrontNetPlayer = false,
                loadout = player1Loadout,
                racketTheme = cfg.player1Racket,
                handedness = cfg.player1Handedness,
                x = 0f,
                z = 0.08f
            )
            list += CourtPlayerState(
                id = 2,
                name = when (aiSkill) {
                    AiSkillLevel.EASY -> "Rookie Bot"
                    AiSkillLevel.NORMAL -> "Ace Bot"
                    AiSkillLevel.HARD -> "Legend Bot"
                },
                team = CourtTeam.OPPONENT,
                isHuman = false,
                isFrontNetPlayer = false,
                loadout = CosmeticCatalog.presetLoadoutForPlayer(PlayerAvatar.CROWN, isAi = true),
                racketTheme = RacketTheme.BERRY_PULSE,
                aiSkill = aiSkill,
                x = 0f,
                z = 0.92f
            )
        } else {
            val is2PCoop = cfg.playMode == CourtPlayMode.DOUBLES_COOP
            list += CourtPlayerState(
                id = 1,
                name = cfg.player1Name.ifBlank { "Player 1" },
                team = CourtTeam.PLAYER,
                isHuman = true,
                isFrontNetPlayer = false,
                loadout = player1Loadout,
                racketTheme = cfg.player1Racket,
                handedness = cfg.player1Handedness,
                x = -0.38f,
                z = 0.09f
            )
            list += CourtPlayerState(
                id = 2,
                name = if (is2PCoop) cfg.player2Name.ifBlank { "Player 2" } else "Partner Bot",
                team = CourtTeam.PLAYER,
                isHuman = is2PCoop,
                isFrontNetPlayer = true,
                loadout = if (is2PCoop) {
                    CosmeticCatalog.presetLoadoutForPlayer(PlayerAvatar.WAVE, isAi = false)
                } else {
                    CosmeticCatalog.presetLoadoutForPlayer(PlayerAvatar.BOLT, isAi = true)
                },
                racketTheme = cfg.player2Racket,
                handedness = cfg.player2Handedness,
                aiSkill = aiSkill,
                x = 0.38f,
                z = 0.24f
            )
            list += CourtPlayerState(
                id = 3,
                name = "Rival A",
                team = CourtTeam.OPPONENT,
                isHuman = false,
                isFrontNetPlayer = false,
                loadout = CosmeticCatalog.presetLoadoutForPlayer(PlayerAvatar.STAR, isAi = true),
                racketTheme = RacketTheme.BERRY_PULSE,
                aiSkill = aiSkill,
                x = -0.38f,
                z = 0.91f
            )
            list += CourtPlayerState(
                id = 4,
                name = "Rival B",
                team = CourtTeam.OPPONENT,
                isHuman = false,
                isFrontNetPlayer = true,
                loadout = CosmeticCatalog.presetLoadoutForPlayer(PlayerAvatar.FLAME, isAi = true),
                racketTheme = RacketTheme.GOLD_CROWN,
                aiSkill = aiSkill,
                x = 0.38f,
                z = 0.76f
            )
        }
        return list
    }

    private fun positionPlayersForServe(
        players: List<CourtPlayerState>,
        servingTeam: CourtTeam,
        serveFromRight: Boolean,
        isDoubles: Boolean
    ): List<CourtPlayerState> {
        val serveX = if (serveFromRight) 0.38f else -0.38f
        return players.map { p ->
            if (!isDoubles) {
                val x = if (p.team == servingTeam) {
                    if (p.team == CourtTeam.PLAYER) serveX else -serveX
                } else {
                    if (p.team == CourtTeam.PLAYER) -serveX * 0.85f else serveX * 0.85f
                }
                p.copy(x = x, targetX = x, swingAnimProgress = 0f, isSmashPose = false)
            } else {
                val x = if (p.isFrontNetPlayer) 0.42f else -0.42f
                p.copy(x = x, targetX = x, swingAnimProgress = 0f, isSmashPose = false)
            }
        }
    }

    private fun resetBallForServe(players: List<CourtPlayerState>, servingTeam: CourtTeam): ProjectileState {
        val server = players.firstOrNull { it.team == servingTeam && !it.isFrontNetPlayer }
            ?: players.first { it.team == servingTeam }
        return ProjectileState(
            x = server.x,
            y = 1.05f,
            z = server.z,
            isInFlight = false,
            lastHitterTeam = servingTeam
        )
    }

    private fun playHitFeedback(sport: CourtSport, isSmash: Boolean) {
        if (settings.value.soundEnabled) {
            if (sport == CourtSport.TENNIS) {
                soundEngine.playTennisHit(isSmash)
            } else {
                soundEngine.playBadmintonHit(isSmash)
            }
        }
        if (settings.value.hapticsEnabled) {
            triggerHaptic(if (isSmash) 45L else 22L)
        }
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
        _courtState.update { it.copy(callout = callout) }
        calloutJob = viewModelScope.launch {
            delay(durationMs)
            _courtState.update { it.copy(callout = null) }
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

    companion object {
        private val ColorWhiteSoft = androidx.compose.ui.graphics.Color(0xFFF8FAFC)
    }
}
