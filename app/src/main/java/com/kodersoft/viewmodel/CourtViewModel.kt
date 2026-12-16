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
import com.kodersoft.model.ShotSpinType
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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class CourtViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val scoreRepository = ScoreRepository(BowlingDatabase.getInstance(application).bowlingDao())
    private val gestureProcessor = RacketGestureProcessor()
    private val p2GestureProcessor = RacketGestureProcessor()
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

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var aiServeJob: Job? = null
    private var pointResetJob: Job? = null
    private var calloutJob: Job? = null
    private var aiShotTriggeredForFlight = false
    private var isTouchMode = false
    private var lastBodyCenterNorm = 0.5f
    private var lastP2BodyCenterNorm = 0.5f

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

    fun applyLobbyCheckedInPlayers(names: List<String>) {
        if (names.isEmpty()) return
        _setupConfig.update { cfg ->
            val p1 = names.first().take(16)
            val p2 = names.getOrNull(1)?.take(16)
            cfg.copy(
                player1Name = p1,
                player2Name = p2 ?: cfg.player2Name,
                playMode = if (p2 != null && cfg.playMode.humanCount < 2) {
                    CourtPlayMode.VERSUS_2P
                } else {
                    cfg.playMode
                }
            )
        }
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

    fun togglePlayer2Handedness() {
        _setupConfig.update {
            it.copy(
                player2Handedness = if (it.player2Handedness == Handedness.RIGHT) {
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
        p2GestureProcessor.reset()
        _courtState.update { st ->
            st.copy(
                motion = st.motion.copy(
                    isTouchFallback = isTouchMode,
                    framingHint = if (isTouchMode) {
                        "Swipe on court or tap controls to swing"
                    } else if (st.config.playMode.isTwoPlayer) {
                        "Stand side-by-side: P1 Left • P2 Right"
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
        p2GestureProcessor.reset()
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
            projectile = resetBallForServe(positioned, initialScore.servingTeam, initialScore.servingPlayerSlot),
            score = initialScore,
            motion = _courtState.value.motion.copy(
                isTouchFallback = isTouchMode,
                isDualZoneMode = cfg.playMode.isTwoPlayer,
                lastTimingRating = null,
                p2LastTimingRating = null
            ),
            activeHitterHint = buildPreServeHint(cfg, initialScore)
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
        if (st.isPaused) return
        val isMatchComplete = st.phase == CourtMatchPhase.MATCH_COMPLETE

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
            isTouchFallback = isTouchMode,
            sport = st.config.sport,
            allowOverheadAction = isMatchComplete,
            allowExitHomeGesture = isMatchComplete,
            handsFreeMode = settings.value.handsFreeMode
        )
        lastBodyCenterNorm = result.bodyCenterXNorm

        _courtState.update { current ->
            current.copy(
                motion = result.motionState.copy(
                    lastTimingRating = current.motion.lastTimingRating,
                    isDualZoneMode = current.config.playMode.isTwoPlayer,
                    p2BodyFramed = current.motion.p2BodyFramed,
                    p2Pose = current.motion.p2Pose,
                    p2SwingPowerPreview = current.motion.p2SwingPowerPreview,
                    p2LastTimingRating = current.motion.p2LastTimingRating,
                    p2CanHitNow = current.motion.p2CanHitNow,
                    p2SmashWindowOpen = current.motion.p2SmashWindowOpen,
                    p2ReadyServeProgress = current.motion.p2ReadyServeProgress
                )
            )
        }

        if (isMatchComplete) {
            if (result.exitHomeConfirmed) {
                _exitHomeEvents.tryEmit(Unit)
            } else if (result.overheadConfirmed) {
                rematch()
            }
            return
        }

        if (isPreServe && (result.overheadServeReady || result.swing != null)) {
            val serveImpulse = result.swing?.copy(shotType = ShotType.SERVE, playerSlotHint = 1)
                ?: RacketSwingImpulse(
                    aimX = if (st.score.serveFromRight) -0.35f else 0.35f,
                    speedNorm = 0.72f,
                    shotType = ShotType.SERVE,
                    isOverhead = true,
                    playerSlotHint = 1
                )
            executePlayerSwing(serveImpulse)
        } else if (st.phase == CourtMatchPhase.RALLY && result.swing != null) {
            executePlayerSwing(result.swing.copy(playerSlotHint = 1))
        }
    }

    fun onDualPoseDetected(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot?) {
        val st = _courtState.value
        if (st.isPaused) return
        val isMatchComplete = st.phase == CourtMatchPhase.MATCH_COMPLETE
        val cfg = st.config
        if (!cfg.playMode.isTwoPlayer) {
            onPoseDetected(p1Pose ?: p2Pose)
            return
        }

        val p1 = st.players.firstOrNull { it.id == 1 } ?: return
        val p2 = st.players.firstOrNull { it.id == 2 } ?: return

        val p1Team = CourtTeam.PLAYER
        val p2Team = if (cfg.playMode.isLocalPvp) CourtTeam.OPPONENT else CourtTeam.PLAYER

        val p1CanHit = st.phase == CourtMatchPhase.RALLY &&
            CourtPhysicsEngine.isInHittingWindow(st.projectile, p1Team, p1.z)
        val p2CanHit = st.phase == CourtMatchPhase.RALLY &&
            CourtPhysicsEngine.isInHittingWindow(st.projectile, p2Team, p2.z)

        val p1PreServe = st.phase == CourtMatchPhase.PRE_SERVE &&
            st.score.servingTeam == CourtTeam.PLAYER &&
            (!cfg.playMode.isLocalPvp && (cfg.playMode != CourtPlayMode.DOUBLES_COOP || st.score.servingPlayerSlot == 1) || cfg.playMode.isLocalPvp)
        val p2PreServe = st.phase == CourtMatchPhase.PRE_SERVE && (
            (cfg.playMode.isLocalPvp && st.score.servingTeam == CourtTeam.OPPONENT) ||
                (!cfg.playMode.isLocalPvp && st.score.servingTeam == CourtTeam.PLAYER && st.score.servingPlayerSlot == 2)
            )

        val p1Res = gestureProcessor.processFrame(
            pose = p1Pose,
            handedness = p1.handedness,
            swingSensitivity = settings.value.swingSensitivity,
            canHitNow = p1CanHit,
            isSmashWindowOpen = p1CanHit && st.projectile.isSmashChance,
            isPreServe = p1PreServe,
            isTouchFallback = isTouchMode,
            zoneCenterX = 0.25f,
            zoneScaleX = 0.50f,
            sport = cfg.sport,
            allowOverheadAction = isMatchComplete,
            allowExitHomeGesture = isMatchComplete,
            handsFreeMode = settings.value.handsFreeMode
        )
        val p2Res = p2GestureProcessor.processFrame(
            pose = p2Pose,
            handedness = p2.handedness,
            swingSensitivity = settings.value.swingSensitivity,
            canHitNow = p2CanHit,
            isSmashWindowOpen = p2CanHit && st.projectile.isSmashChance,
            isPreServe = p2PreServe,
            isTouchFallback = isTouchMode,
            zoneCenterX = 0.75f,
            zoneScaleX = 0.50f,
            sport = cfg.sport,
            allowOverheadAction = isMatchComplete,
            allowExitHomeGesture = isMatchComplete,
            handsFreeMode = settings.value.handsFreeMode
        )

        lastBodyCenterNorm = ((p1Res.bodyCenterXNorm / 0.5f)).coerceIn(0f, 1f)
        lastP2BodyCenterNorm = (((p2Res.bodyCenterXNorm - 0.5f) / 0.5f)).coerceIn(0f, 1f)

        val combinedHint = when {
            !p1Res.motionState.isBodyFramed && !p2Res.motionState.isBodyFramed ->
                "Stand side-by-side: P1 Left • P2 Right"
            !p1Res.motionState.isBodyFramed -> "${cfg.player1Name.ifBlank { "Player 1" }}: step into Left zone"
            !p2Res.motionState.isBodyFramed -> "${cfg.player2Name.ifBlank { "Player 2" }}: step into Right zone"
            else -> p1Res.motionState.framingHint
        }

        _courtState.update { current ->
            current.copy(
                motion = p1Res.motionState.copy(
                    framingHint = combinedHint,
                    lastTimingRating = current.motion.lastTimingRating,
                    isDualZoneMode = true,
                    overheadHoldProgress = maxOf(p1Res.motionState.overheadHoldProgress, p2Res.motionState.overheadHoldProgress),
                    exitHomeHoldProgress = maxOf(p1Res.motionState.exitHomeHoldProgress, p2Res.motionState.exitHomeHoldProgress),
                    p2BodyFramed = p2Res.motionState.isBodyFramed,
                    p2Pose = p2Res.motionState.pose,
                    p2SwingPowerPreview = p2Res.motionState.swingPowerPreview,
                    p2LastTimingRating = current.motion.p2LastTimingRating,
                    p2CanHitNow = p2CanHit,
                    p2SmashWindowOpen = p2CanHit && current.projectile.isSmashChance,
                    p2ReadyServeProgress = p2Res.motionState.readyServeProgress
                )
            )
        }

        if (isMatchComplete) {
            if (p1Res.exitHomeConfirmed || p2Res.exitHomeConfirmed) {
                _exitHomeEvents.tryEmit(Unit)
            } else if (p1Res.overheadConfirmed || p2Res.overheadConfirmed) {
                rematch()
            }
            return
        }

        if (p1PreServe && (p1Res.overheadServeReady || p1Res.swing != null)) {
            val serveImpulse = p1Res.swing?.copy(shotType = ShotType.SERVE, playerSlotHint = 1)
                ?: RacketSwingImpulse(
                    aimX = if (st.score.serveFromRight) -0.35f else 0.35f,
                    speedNorm = 0.72f,
                    shotType = ShotType.SERVE,
                    isOverhead = true,
                    playerSlotHint = 1
                )
            executePlayerSwing(serveImpulse)
        } else if (st.phase == CourtMatchPhase.RALLY && p1Res.swing != null) {
            executePlayerSwing(p1Res.swing.copy(playerSlotHint = 1))
        }

        val latest = _courtState.value
        if (p2PreServe && latest.phase == CourtMatchPhase.PRE_SERVE &&
            (p2Res.overheadServeReady || p2Res.swing != null)
        ) {
            val serveImpulse = p2Res.swing?.copy(shotType = ShotType.SERVE, playerSlotHint = 2)
                ?: RacketSwingImpulse(
                    aimX = if (latest.score.serveFromRight) -0.35f else 0.35f,
                    speedNorm = 0.72f,
                    shotType = ShotType.SERVE,
                    isOverhead = true,
                    playerSlotHint = 2
                )
            executePlayerSwing(serveImpulse)
        } else if (latest.phase == CourtMatchPhase.RALLY && p2Res.swing != null) {
            executePlayerSwing(p2Res.swing.copy(playerSlotHint = 2))
        }
    }

    fun onTouchSwing(impulse: RacketSwingImpulse) {
        val st = _courtState.value
        if (st.isPaused || st.phase == CourtMatchPhase.MATCH_COMPLETE) return
        if (st.phase == CourtMatchPhase.PRE_SERVE) {
            val canServe = if (st.config.playMode.isLocalPvp) {
                (st.score.servingTeam == CourtTeam.PLAYER && impulse.playerSlotHint == 1) ||
                    (st.score.servingTeam == CourtTeam.OPPONENT && impulse.playerSlotHint == 2)
            } else {
                st.score.servingTeam == CourtTeam.PLAYER
            }
            if (canServe) {
                executePlayerSwing(impulse.copy(shotType = ShotType.SERVE))
            }
        } else if (st.phase == CourtMatchPhase.RALLY) {
            executePlayerSwing(impulse)
        }
    }

    private fun executePlayerSwing(impulse: RacketSwingImpulse) {
        val st = _courtState.value
        val cfg = st.config
        val isDoubles = cfg.playMode.isDoubles
        val isLocalPvp = cfg.playMode.isLocalPvp
        val slot = impulse.playerSlotHint.coerceIn(1, 2)

        if (st.phase == CourtMatchPhase.PRE_SERVE) {
            val servingTeam = st.score.servingTeam
            if (!isLocalPvp && servingTeam != CourtTeam.PLAYER) return
            if (isLocalPvp && ((servingTeam == CourtTeam.PLAYER && slot != 1) ||
                    (servingTeam == CourtTeam.OPPONENT && slot != 2))
            ) return

            val server = when {
                isLocalPvp && servingTeam == CourtTeam.OPPONENT ->
                    st.players.firstOrNull { it.team == CourtTeam.OPPONENT && it.isHuman }
                cfg.playMode == CourtPlayMode.DOUBLES_COOP ->
                    st.players.firstOrNull { it.id == st.score.servingPlayerSlot && it.isHuman }
                        ?: st.players.firstOrNull { it.team == CourtTeam.PLAYER && it.isHuman }
                else ->
                    st.players.firstOrNull { it.team == CourtTeam.PLAYER && it.isHuman }
            } ?: return

            val isFarServe = servingTeam == CourtTeam.OPPONENT
            val screenAimX = if (isFarServe) -impulse.aimX else impulse.aimX
            val crossCourtX = if (isFarServe) {
                if (st.score.serveFromRight) 0.45f else -0.45f
            } else {
                if (st.score.serveFromRight) -0.45f else 0.45f
            }
            val aim = ((screenAimX * 0.45f) + (crossCourtX * 0.55f)).coerceIn(-0.78f, 0.78f)
            val shot = CourtPhysicsEngine.launchShot(
                sport = cfg.sport,
                hitterTeam = servingTeam,
                startX = server.x,
                startY = if (cfg.sport == CourtSport.TENNIS) 1.85f else 0.95f,
                startZ = if (isFarServe) server.z - 0.04f else server.z + 0.04f,
                impulse = impulse.copy(aimX = aim, shotType = ShotType.SERVE),
                timingRating = SwingTimingRating.NICE,
                isDoubles = isDoubles,
                isServe = true,
                surfaceTheme = cfg.surfaceTheme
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

        val hitterTeam = if (isLocalPvp && slot == 2) CourtTeam.OPPONENT else CourtTeam.PLAYER
        if (st.projectile.lastHitterTeam == hitterTeam) return

        val hitter = when {
            isLocalPvp -> st.players.firstOrNull { it.team == hitterTeam && it.isHuman }
            cfg.playMode == CourtPlayMode.DOUBLES_COOP ->
                st.players.firstOrNull { it.id == slot && it.isHuman }
                    ?: st.players.firstOrNull { it.team == CourtTeam.PLAYER && it.isHuman }
            else -> st.players.firstOrNull { it.team == CourtTeam.PLAYER && it.isHuman }
        } ?: return

        val inWindow = CourtPhysicsEngine.isInHittingWindow(st.projectile, hitterTeam, hitter.z)
        if (!inWindow) {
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

        val effectiveAimX = if (isLocalPvp && hitterTeam == CourtTeam.OPPONENT) -impulse.aimX else impulse.aimX

        val isSmash = finalShotType == ShotType.SMASH
        val launchY = if (cfg.sport == CourtSport.BADMINTON && isSmash) {
            st.projectile.y.coerceAtLeast(1.85f)
        } else {
            st.projectile.y.coerceAtLeast(0.55f)
        }
        val launched = CourtPhysicsEngine.launchShot(
            sport = cfg.sport,
            hitterTeam = hitterTeam,
            startX = st.projectile.x,
            startY = launchY,
            startZ = st.projectile.z,
            impulse = impulse.copy(aimX = effectiveAimX, shotType = finalShotType),
            timingRating = timing,
            isDoubles = isDoubles,
            isServe = false,
            surfaceTheme = cfg.surfaceTheme
        )

        aiShotTriggeredForFlight = false
        playHitFeedback(cfg.sport, isSmash = isSmash)
        if (isSmash && canSpeak()) {
            voiceAnnouncer.announceCourtSmash()
        }

        val hasNoticeableSpin = cfg.sport == CourtSport.TENNIS &&
            (impulse.spinType == ShotSpinType.TOPSPIN || impulse.spinType == ShotSpinType.SLICE)
        val badgeColor = when {
            isSmash -> ArcadeCoral
            cfg.sport == CourtSport.BADMINTON && finalShotType != ShotType.FOREHAND && finalShotType != ShotType.BACKHAND ->
                finalShotType.accentColor
            hasNoticeableSpin -> impulse.spinType.accentColor
            else -> timing.color
        }
        val impactLabel = when {
            isSmash -> if (cfg.sport == CourtSport.BADMINTON) "JUMP SMASH!" else "SMASH!"
            cfg.sport == CourtSport.BADMINTON && finalShotType == ShotType.DROP_SHOT -> "NET DROP!"
            cfg.sport == CourtSport.BADMINTON && finalShotType == ShotType.LOB_CLEAR -> "HIGH CLEAR!"
            cfg.sport == CourtSport.BADMINTON -> "DRIVE! ${timing.label}"
            hasNoticeableSpin -> "${impulse.spinType.label.uppercase()} ${timing.label}"
            else -> timing.label
        }
        val nextHint = when {
            isLocalPvp && hitterTeam == CourtTeam.PLAYER ->
                "${cfg.player2Name.ifBlank { "Player 2" }}'s return!"
            isLocalPvp && hitterTeam == CourtTeam.OPPONENT ->
                "${cfg.player1Name.ifBlank { "Player 1" }}'s return!"
            else -> "Opponent returning..."
        }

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
                motion = current.motion.copy(
                    lastTimingRating = if (!cfg.playMode.isTwoPlayer || hitter.id == 1) timing else current.motion.lastTimingRating,
                    p2LastTimingRating = if (cfg.playMode.isTwoPlayer && hitter.id == 2) timing else current.motion.p2LastTimingRating
                ),
                score = current.score.copy(rallyCount = current.score.rallyCount + 1),
                impacts = (current.impacts + CourtImpactEffect(
                    x = st.projectile.x,
                    z = st.projectile.z,
                    label = impactLabel,
                    color = badgeColor
                )).takeLast(6),
                cameraShake = if (isSmash) 1.0f else current.cameraShake,
                activeHitterHint = nextHint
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
        val stepRes = CourtPhysicsEngine.step(
            projectile = current.projectile,
            sport = cfg.sport,
            isDoubles = isDoubles,
            dtSec = dt,
            surfaceTheme = cfg.surfaceTheme
        )
        var proj = stepRes.projectile
        var netShake = current.netShake
        var impacts = current.impacts
        var pointEndedEvent: CourtPhysicsEngine.StepEvent.PointEnded? = null

        for (ev in stepRes.events) {
            when (ev) {
                is CourtPhysicsEngine.StepEvent.NetClipped -> {
                    netShake = 1f
                    if (settings.value.soundEnabled) soundEngine.playNetCord()
                    impacts = (impacts + CourtImpactEffect(
                        x = proj.x,
                        z = CourtPhysicsEngine.NET_Z,
                        label = if (cfg.sport == CourtSport.BADMINTON) "NET TUMBLE!" else "NET CORD!",
                        color = ArcadeGold
                    )).takeLast(6)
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
                    val isSmash = aiImpulse.shotType == ShotType.SMASH
                    val aiLaunchY = if (cfg.sport == CourtSport.BADMINTON && isSmash) {
                        proj.y.coerceAtLeast(1.85f)
                    } else {
                        proj.y.coerceAtLeast(0.55f)
                    }
                    proj = CourtPhysicsEngine.launchShot(
                        sport = cfg.sport,
                        hitterTeam = aiHitter.team,
                        startX = proj.x,
                        startY = aiLaunchY,
                        startZ = proj.z,
                        impulse = aiImpulse,
                        timingRating = timing,
                        isDoubles = isDoubles,
                        isServe = false,
                        surfaceTheme = cfg.surfaceTheme
                    )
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

        val p1 = updatedPlayers.firstOrNull { it.id == 1 }
        val p2 = updatedPlayers.firstOrNull { it.id == 2 }
        val canHitNow = p1 != null &&
            proj.isInFlight &&
            CourtPhysicsEngine.isInHittingWindow(proj, CourtTeam.PLAYER, p1.z)
        val p2Team = if (cfg.playMode.isLocalPvp) CourtTeam.OPPONENT else CourtTeam.PLAYER
        val p2CanHitNow = cfg.playMode.isTwoPlayer && p2 != null &&
            proj.isInFlight &&
            CourtPhysicsEngine.isInHittingWindow(proj, p2Team, p2.z)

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
                    isSmashWindowOpen = canHitNow && proj.isSmashChance,
                    p2CanHitNow = p2CanHitNow,
                    p2SmashWindowOpen = p2CanHitNow && proj.isSmashChance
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
        val p1Name = cfg.player1Name.ifBlank { "Player 1" }
        val p2Name = cfg.player2Name.ifBlank { "Player 2" }

        if (settings.value.soundEnabled) {
            soundEngine.playCourtPointWon(if (cfg.playMode.isLocalPvp) true else wasPlayerWinner)
        }

        val scoreUpdate = CourtRulesEngine.recordPoint(
            current = st.score,
            winner = ev.winnerTeam,
            sport = cfg.sport,
            length = cfg.matchLength,
            wasAce = ev.reason == "ACE!",
            wasSmash = ev.reason.contains("SMASH"),
            rallyCount = st.score.rallyCount,
            player1Name = p1Name,
            opponentName = p2Name,
            isLocalPvp = cfg.playMode.isLocalPvp,
            isDoublesCoop = cfg.playMode == CourtPlayMode.DOUBLES_COOP
        )

        val calloutColor = if (wasPlayerWinner) ArcadeMint else ArcadeCoral
        val sub = when {
            cfg.playMode.isLocalPvp -> if (wasPlayerWinner) "$p1Name scores!" else "$p2Name scores!"
            wasPlayerWinner -> "Team Player scores!"
            else -> "Opponent takes the point"
        }
        showCallout(
            CelebrationCallout(
                title = ev.reason,
                subtitle = sub,
                accentColor = calloutColor,
                showConfetti = scoreUpdate.matchWinner == CourtTeam.PLAYER ||
                    (cfg.playMode.isLocalPvp && scoreUpdate.matchWinner != null)
            ),
            durationMs = if (scoreUpdate.matchWinner != null) 4200L else 1400L
        )

        if (canSpeak()) {
            scoreUpdate.announcementText?.let { voiceAnnouncer.announceCourtLine(it) }
        }

        val matchWinner = scoreUpdate.matchWinner
        if (matchWinner != null) {
            if (settings.value.soundEnabled && (matchWinner == CourtTeam.PLAYER || cfg.playMode.isLocalPvp)) {
                soundEngine.playCourtMatchVictory()
            }
            _courtState.update { current ->
                current.copy(
                    phase = CourtMatchPhase.MATCH_COMPLETE,
                    score = scoreUpdate.score,
                    confetti = if (matchWinner == CourtTeam.PLAYER || cfg.playMode.isLocalPvp) spawnConfetti() else emptyList(),
                    impacts = (current.impacts + CourtImpactEffect(
                        x = ev.impactX,
                        z = ev.impactZ,
                        label = ev.reason,
                        color = calloutColor
                    )).takeLast(6),
                    activeHitterHint = when {
                        cfg.playMode.isLocalPvp ->
                            if (matchWinner == CourtTeam.PLAYER) "$p1Name WINS!" else "$p2Name WINS!"
                        matchWinner == CourtTeam.PLAYER -> "VICTORY!"
                        else -> "MATCH OVER"
                    }
                )
            }
            awardPostCourtMatchRewards(matchWinner == CourtTeam.PLAYER || cfg.playMode.isLocalPvp, scoreUpdate.score)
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
                projectile = resetBallForServe(positioned, current.score.servingTeam, current.score.servingPlayerSlot),
                activeHitterHint = buildPreServeHint(current.config, current.score)
            )
        }
        scheduleOpponentServeIfNeeded()
    }

    private fun buildPreServeHint(cfg: CourtSetupConfig, score: com.kodersoft.model.CourtScoreState): String {
        val p1 = cfg.player1Name.ifBlank { "Player 1" }
        val p2 = cfg.player2Name.ifBlank { "Player 2" }
        return when {
            cfg.playMode.isLocalPvp ->
                if (score.servingTeam == CourtTeam.PLAYER) "$p1's Serve! Swing or tap P1 Serve"
                else "$p2's Serve! Swing or tap P2 Serve"
            score.servingTeam == CourtTeam.OPPONENT -> "Opponent Serving..."
            cfg.playMode == CourtPlayMode.DOUBLES_COOP -> {
                val serverName = if (score.servingPlayerSlot == 2) p2 else p1
                "$serverName's Serve! Swing or tap Serve"
            }
            else -> "Your Serve! Swing or tap Serve"
        }
    }

    private fun scheduleOpponentServeIfNeeded() {
        val st = _courtState.value
        if (st.phase != CourtMatchPhase.PRE_SERVE || st.score.servingTeam != CourtTeam.OPPONENT) return
        if (st.config.playMode.isLocalPvp) return
        val server = st.players.firstOrNull { it.team == CourtTeam.OPPONENT && !it.isHuman } ?: return
        aiServeJob?.cancel()
        aiServeJob = viewModelScope.launch {
            delay(1050L)
            val current = _courtState.value
            if (current.phase != CourtMatchPhase.PRE_SERVE || current.score.servingTeam != CourtTeam.OPPONENT) return@launch
            if (current.config.playMode.isLocalPvp) return@launch
            val crossCourtX = if (current.score.serveFromRight) 0.44f else -0.44f
            val jitter = (Random.nextFloat() - 0.5f) * 0.22f
            val isBadminton = current.config.sport == CourtSport.BADMINTON
            val isFlickBadminton = isBadminton && current.config.difficulty != DifficultyLevel.EASY && Random.nextFloat() < 0.35f
            val speed = when {
                isBadminton && isFlickBadminton -> 0.86f
                isBadminton -> 0.58f
                else -> when (current.config.difficulty) {
                    DifficultyLevel.EASY -> 0.58f
                    DifficultyLevel.NORMAL -> 0.74f
                    DifficultyLevel.HARD -> 0.90f
                }
            }
            val serve = CourtPhysicsEngine.launchShot(
                sport = current.config.sport,
                hitterTeam = CourtTeam.OPPONENT,
                startX = server.x,
                startY = if (current.config.sport == CourtSport.TENNIS) 1.85f else 0.95f,
                startZ = server.z - 0.04f,
                impulse = RacketSwingImpulse(
                    aimX = (crossCourtX + jitter).coerceIn(-0.75f, 0.75f),
                    speedNorm = speed,
                    shotType = ShotType.SERVE,
                    isOverhead = !isBadminton,
                    spinY = when {
                        isBadminton && isFlickBadminton -> 0.35f
                        isBadminton -> -0.35f
                        current.config.difficulty == DifficultyLevel.HARD -> 0.38f
                        else -> 0.18f
                    },
                    spinType = when {
                        isBadminton && isFlickBadminton -> ShotSpinType.TOPSPIN
                        isBadminton -> ShotSpinType.SLICE
                        current.config.difficulty == DifficultyLevel.HARD -> ShotSpinType.KICK
                        else -> ShotSpinType.FLAT
                    }
                ),
                timingRating = SwingTimingRating.NICE,
                isDoubles = current.config.playMode.isDoubles,
                isServe = true,
                surfaceTheme = current.config.surfaceTheme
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
            val opponentLabel = when {
                cfg.playMode.isLocalPvp -> cfg.player2Name.ifBlank { "Player 2" }
                cfg.playMode.isDoubles -> "AI Rivals"
                else -> "AI Rival"
            }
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
                        val centerNorm = if (p.id == 2) lastP2BodyCenterNorm else lastBodyCenterNorm
                        if (isDoubles) {
                            val base = if (p.isFrontNetPlayer) 0.40f else -0.40f
                            (base + (centerNorm - 0.5f) * 0.45f).coerceIn(-hw, hw)
                        } else {
                            ((centerNorm - 0.5f) * 1.1f).coerceIn(-0.6f, 0.6f)
                        }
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
                    if (p.isHuman && !isTouchMode) {
                        // Mirror P2 stance into world space so P2's right-screen movement matches P2's FAR_PLAYER camera
                        (-((lastP2BodyCenterNorm - 0.5f) * 1.1f)).coerceIn(-0.6f, 0.6f)
                    } else if (isDoubles) {
                        if (p.isFrontNetPlayer) 0.38f else -0.38f
                    } else 0f
                }
            }

            val baseZ = if (p.team == CourtTeam.PLAYER) {
                if (p.isFrontNetPlayer) 0.24f else 0.08f
            } else {
                if (p.isFrontNetPlayer) 0.76f else 0.92f
            }
            val desiredZ = if (!isDoubles) {
                if (p.team == CourtTeam.PLAYER && proj.lastHitterTeam == CourtTeam.OPPONENT) {
                    proj.predictedLandingZ.coerceIn(0.08f, 0.34f)
                } else if (p.team == CourtTeam.OPPONENT && proj.lastHitterTeam == CourtTeam.PLAYER) {
                    proj.predictedLandingZ.coerceIn(0.66f, 0.92f)
                } else baseZ
            } else baseZ

            val speed = if (p.isHuman) 2.8f else aiMoveSpeed
            val maxStep = speed * dt
            val dx = desiredX - p.x
            val dz = desiredZ - p.z
            val nextX = if (abs(dx) <= maxStep) desiredX else p.x + kotlin.math.sign(dx) * maxStep
            val nextZ = if (abs(dz) <= maxStep * 0.45f) desiredZ else p.z + kotlin.math.sign(dz) * maxStep * 0.45f
            p.copy(x = nextX, z = nextZ, targetX = desiredX, targetZ = desiredZ)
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
            roll < 0.16f -> ShotType.DROP_SHOT
            roll < 0.30f -> ShotType.LOB_CLEAR
            targetX > hitter.x -> ShotType.FOREHAND
            else -> ShotType.BACKHAND
        }

        val speedNorm = when (hitter.aiSkill) {
            AiSkillLevel.EASY -> 0.56f + Random.nextFloat() * 0.18f
            AiSkillLevel.NORMAL -> 0.72f + Random.nextFloat() * 0.20f
            AiSkillLevel.HARD -> 0.86f + Random.nextFloat() * 0.18f
        }

        val spinRoll = Random.nextFloat()
        val (spinY, spinType) = when (shotType) {
            ShotType.SMASH -> 0.16f to ShotSpinType.FLAT
            ShotType.DROP_SHOT -> -0.62f to ShotSpinType.SLICE
            ShotType.LOB_CLEAR -> 0.30f to ShotSpinType.TOPSPIN
            else -> when {
                hitter.aiSkill == AiSkillLevel.EASY -> 0.12f to ShotSpinType.FLAT
                spinRoll < 0.55f -> {
                    val top = if (hitter.aiSkill == AiSkillLevel.HARD) 0.72f else 0.48f
                    top to ShotSpinType.TOPSPIN
                }
                spinRoll < 0.80f -> -0.50f to ShotSpinType.SLICE
                else -> 0.08f to ShotSpinType.FLAT
            }
        }

        return RacketSwingImpulse(
            aimX = targetX,
            speedNorm = speedNorm.coerceIn(0.45f, 1.08f),
            shotType = shotType,
            isOverhead = shotType == ShotType.SMASH,
            spinY = spinY,
            spinType = spinType
        )
    }

    private fun buildRoster(cfg: CourtSetupConfig, player1Loadout: BowlerLoadout): List<CourtPlayerState> {
        val aiSkill = cfg.difficulty.defaultAiSkill
        val list = mutableListOf<CourtPlayerState>()

        if (!cfg.playMode.isDoubles) {
            val isLocalPvp = cfg.playMode.isLocalPvp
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
                name = if (isLocalPvp) {
                    cfg.player2Name.ifBlank { "Player 2" }
                } else {
                    when (aiSkill) {
                        AiSkillLevel.EASY -> "Rookie Bot"
                        AiSkillLevel.NORMAL -> "Ace Bot"
                        AiSkillLevel.HARD -> "Legend Bot"
                    }
                },
                team = CourtTeam.OPPONENT,
                isHuman = isLocalPvp,
                isFrontNetPlayer = false,
                loadout = if (isLocalPvp) {
                    CosmeticCatalog.presetLoadoutForPlayer(PlayerAvatar.WAVE, isAi = false)
                } else {
                    CosmeticCatalog.presetLoadoutForPlayer(PlayerAvatar.CROWN, isAi = true)
                },
                racketTheme = if (isLocalPvp) cfg.player2Racket else RacketTheme.BERRY_PULSE,
                handedness = if (isLocalPvp) cfg.player2Handedness else Handedness.RIGHT,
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

    private fun resetBallForServe(
        players: List<CourtPlayerState>,
        servingTeam: CourtTeam,
        servingPlayerSlot: Int = 1
    ): ProjectileState {
        val server = if (servingTeam == CourtTeam.PLAYER) {
            players.firstOrNull { it.team == CourtTeam.PLAYER && it.id == servingPlayerSlot }
                ?: players.firstOrNull { it.team == CourtTeam.PLAYER && !it.isFrontNetPlayer }
                ?: players.first { it.team == servingTeam }
        } else {
            players.firstOrNull { it.team == servingTeam && !it.isFrontNetPlayer }
                ?: players.first { it.team == servingTeam }
        }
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
