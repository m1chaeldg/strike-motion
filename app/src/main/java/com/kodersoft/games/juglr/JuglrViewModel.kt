package com.kodersoft.games.juglr

import android.app.Application
import android.util.Log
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
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.RewardCalculator
import com.kodersoft.core.motion.PostGameGestureTracker
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import kotlinx.coroutines.CancellationException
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
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class JuglrViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val scoreRepository = ScoreRepository(BowlingDatabase.getInstance(application).bowlingDao())
    private val poseProcessor = JuglrPoseProcessor()
    private val postGameTracker = PostGameGestureTracker()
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

    private val _juglrState = MutableStateFlow(JuglrUiState())
    val juglrState: StateFlow<JuglrUiState> = _juglrState.asStateFlow()

    private val _liveArFrame = MutableStateFlow<ImageBitmap?>(null)
    val liveArFrame: StateFlow<ImageBitmap?> = _liveArFrame.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var calloutJob: Job? = null
    private var isTouchMode = false
    private var nextEntityId = 1L
    private var objectSpawnAccumMs = 0L
    private var powerUpSpawnAccumMs = 0L
    private var nextScoreThreshold = 150
    private var lastCountdownBeep = 0
    private var matchResultsPersisted = false
    private var lastVoiceAnnouncementMs = 0L
    private var lastBounceSfxMs = 0L
    private var lastTrampolineSfxMs = 0L
    private var lastHapticMs = 0L

    init {
        viewModelScope.launch {
            settings.collect { s ->
                soundEngine.sfxVolume = if (s.soundEnabled) s.sfxVolume else 0f
                voiceAnnouncer.voiceVolume = if (s.soundEnabled && s.voiceAnnouncerEnabled) s.voiceVolume else 0f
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

    fun selectMode(mode: JuglrGameMode) {
        _setupConfig.update { it.copy(mode = mode) }
    }

    fun selectTimeAttackDuration(duration: JuglrTimeAttackDuration) {
        _setupConfig.update { it.copy(timeAttackDuration = duration) }
    }

    fun selectDifficulty(difficulty: JuglrDifficulty) {
        _setupConfig.update { it.copy(difficulty = difficulty) }
    }

    fun selectTheme(theme: JuglrArenaTheme) {
        _setupConfig.update { cfg ->
            cfg.copy(
                theme = theme,
                lastVirtualTheme = if (!theme.isLiveCameraAr) theme else cfg.lastVirtualTheme
            )
        }
    }

    fun toggleLiveRoomAr() {
        val currentConfig = _setupConfig.value
        val activeTheme = if (loopJob != null || _juglrState.value.objects.isNotEmpty()) {
            _juglrState.value.config.theme
        } else {
            currentConfig.theme
        }
        val nextTheme = if (activeTheme.isLiveCameraAr) {
            currentConfig.lastVirtualTheme.takeIf { !it.isLiveCameraAr } ?: JuglrArenaTheme.NEON_DOJO
        } else {
            JuglrArenaTheme.LIVE_ROOM
        }
        val nextLastVirtual = if (!activeTheme.isLiveCameraAr) activeTheme else currentConfig.lastVirtualTheme
        _setupConfig.update { it.copy(theme = nextTheme, lastVirtualTheme = nextLastVirtual) }
        _juglrState.update { st ->
            st.copy(
                config = st.config.copy(theme = nextTheme, lastVirtualTheme = nextLastVirtual),
                statusBanner = if (nextTheme.isLiveCameraAr) {
                    "Live Room AR ON • Bounce objects with your body!"
                } else {
                    "${nextTheme.displayName} Arena!"
                }
            )
        }
        if (!nextTheme.isLiveCameraAr) {
            _liveArFrame.value = null
        }
    }

    fun onLiveCameraFrame(frame: ImageBitmap?) {
        _liveArFrame.value = frame
    }

    fun applyLobbyCheckedInPlayers(names: List<String>) {
        if (names.isEmpty()) return
        _setupConfig.update { cfg ->
            val updated = cfg.playerNames.toMutableList()
            names.take(2).forEachIndexed { idx, name ->
                updated[idx] = name.take(16)
            }
            cfg.copy(playerNames = updated)
        }
    }

    fun updatePlayerName(index: Int, name: String) {
        if (index !in 0..1) return
        _setupConfig.update { cfg ->
            val updated = cfg.playerNames.toMutableList()
            updated[index] = name.take(16)
            cfg.copy(playerNames = updated)
        }
    }

    fun flipCameraLens() {
        viewModelScope.launch {
            settingsRepository.flipCameraLens()
        }
    }

    fun toggleSound() {
        viewModelScope.launch {
            settingsRepository.setSoundEnabled(!settings.value.soundEnabled)
        }
    }

    fun toggleTouchFallback() {
        isTouchMode = !isTouchMode
        poseProcessor.reset()
        _juglrState.update { st ->
            st.copy(
                motion = st.motion.copy(
                    isTouchFallback = isTouchMode,
                    colliders = emptyList(),
                    silhouettes = emptyList(),
                    framingHint = if (isTouchMode) {
                        "Tap or swipe up under objects to juggle!"
                    } else {
                        "Step back so hands, head & knees are visible!"
                    }
                )
            )
        }
    }

    fun togglePause() {
        _juglrState.update { it.copy(isPaused = !it.isPaused) }
    }

    fun startNewSession() = startNewMatch()

    fun startNewMatch() {
        stopMatchLoop()
        poseProcessor.reset()
        postGameTracker.reset()
        nextEntityId = 1L
        objectSpawnAccumMs = 0L
        powerUpSpawnAccumMs = 0L
        nextScoreThreshold = 150
        lastCountdownBeep = 3
        matchResultsPersisted = false
        lastVoiceAnnouncementMs = 0L

        val cfg = _setupConfig.value
        val players = if (cfg.mode.isTwoPlayer) {
            listOf(
                JuglrPlayerState(
                    slotNumber = 1,
                    name = cfg.playerNames.getOrElse(0) { "Player 1" }.ifBlank { "Player 1" },
                    loadout = cfg.playerLoadouts.getOrElse(0) { BowlerLoadout() },
                    accentColor = ArcadeAqua,
                    lives = 3
                ),
                JuglrPlayerState(
                    slotNumber = 2,
                    name = cfg.playerNames.getOrElse(1) { "Player 2" }.ifBlank { "Player 2" },
                    loadout = cfg.playerLoadouts.getOrElse(1) { BowlerLoadout() },
                    accentColor = ArcadeCoral,
                    lives = 3
                )
            )
        } else {
            listOf(
                JuglrPlayerState(
                    slotNumber = 1,
                    name = cfg.playerNames.getOrElse(0) { "Player 1" }.ifBlank { "Player 1" },
                    loadout = cfg.playerLoadouts.getOrElse(0) { BowlerLoadout() },
                    accentColor = ArcadeAqua,
                    lives = 3
                )
            )
        }

        val initialObjects = buildInitialObjects(cfg)
        val roundDuration = if (cfg.mode == JuglrGameMode.TIME_ATTACK) {
            cfg.timeAttackDuration.seconds.toFloat()
        } else 0f

        _juglrState.value = JuglrUiState(
            config = cfg,
            phase = JuglrMatchPhase.COUNTDOWN,
            countdownSeconds = 3,
            timeRemainingSec = roundDuration,
            currentSpeedScale = cfg.difficulty.speedScale,
            currentGravityScale = 1.0f,
            players = players,
            objects = initialObjects,
            motion = _juglrState.value.motion.copy(isTouchFallback = isTouchMode),
            statusBanner = initialBanner(cfg)
        )

        if (settings.value.soundEnabled) {
            soundEngine.playCountdownTick(finalThree = false)
        }
        startGameLoop()
    }

    fun rematch() {
        startNewMatch()
    }

    fun stopGameLoop() = stopMatchLoop()

    fun stopMatchLoop() {
        loopJob?.cancel()
        loopJob = null
        calloutJob?.cancel()
        calloutJob = null
        _liveArFrame.value = null
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val st = _juglrState.value
        if (st.isPaused || st.config.mode.isTwoPlayer) return
        val motion = poseProcessor.processSinglePlayerFrame(
            pose = pose,
            swingSensitivity = settings.value.swingSensitivity,
            isTouchFallback = isTouchMode,
            isLiveRoomAr = st.config.theme.isLiveCameraAr,
            giantHandsActive = st.giantHandsRemainingSec > 0f,
            colliderForgiveness = st.config.difficulty.colliderForgiveness
        )
        if (st.phase == JuglrMatchPhase.MATCH_COMPLETE) {
            val post = postGameTracker.update(
                pose = pose,
                nowMs = System.currentTimeMillis(),
                allowOverhead = true,
                allowExitHome = true,
                handsFreeMode = settings.value.handsFreeMode
            )
            _juglrState.update {
                it.copy(
                    motion = motion,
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
        _juglrState.update { it.copy(motion = motion, overheadHoldProgress = 0f, exitHomeHoldProgress = 0f) }
        if (st.phase == JuglrMatchPhase.PLAYING && motion.colliders.isNotEmpty()) {
            evaluateColliderInteractions(motion.colliders)
        }
    }

    fun onDualPoseDetected(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot?) {
        val st = _juglrState.value
        if (st.isPaused || !st.config.mode.isTwoPlayer) return
        val motion = poseProcessor.processDualPlayerFrame(
            p1Pose = p1Pose,
            p2Pose = p2Pose,
            isSplitScreenVersus = st.config.mode.isSplitScreen,
            swingSensitivity = settings.value.swingSensitivity,
            isTouchFallback = isTouchMode,
            isLiveRoomAr = st.config.theme.isLiveCameraAr,
            giantHandsActive = st.giantHandsRemainingSec > 0f,
            colliderForgiveness = st.config.difficulty.colliderForgiveness
        )
        if (st.phase == JuglrMatchPhase.MATCH_COMPLETE) {
            val post = postGameTracker.update(
                pose = p1Pose ?: p2Pose,
                nowMs = System.currentTimeMillis(),
                allowOverhead = true,
                allowExitHome = true,
                handsFreeMode = settings.value.handsFreeMode
            )
            _juglrState.update {
                it.copy(
                    motion = motion,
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
        _juglrState.update { it.copy(motion = motion, overheadHoldProgress = 0f, exitHomeHoldProgress = 0f) }
        if (st.phase == JuglrMatchPhase.PLAYING && motion.colliders.isNotEmpty()) {
            evaluateColliderInteractions(motion.colliders)
        }
    }

    fun onTouchBounce(normX: Float, normY: Float, swipeVx: Float = 0f, swipeVy: Float = -0.85f) {
        val st = _juglrState.value
        if (st.isPaused || st.phase != JuglrMatchPhase.PLAYING) return

        val slot = if (st.config.mode.isTwoPlayer && normX >= 0.5f) 2 else 1
        val inferredPart = when {
            normY < 0.36f -> JuglrBodyPart.HEAD_SHOULDER
            normY > 0.68f -> JuglrBodyPart.KNEE_FOOT
            else -> JuglrBodyPart.HAND_FOREARM
        }
        val radius = (if (st.giantHandsRemainingSec > 0f && inferredPart == JuglrBodyPart.HAND_FOREARM) 0.11f else 0.072f) *
            st.config.difficulty.colliderForgiveness

        val syntheticCollider = JuglrBodyCollider(
            id = "touch_${slot}_${inferredPart.name}",
            playerSlot = slot,
            bodyPart = inferredPart,
            x1 = normX.coerceIn(0.02f, 0.98f),
            y1 = normY.coerceIn(0.05f, 0.96f),
            x2 = normX.coerceIn(0.02f, 0.98f),
            y2 = normY.coerceIn(0.05f, 0.96f),
            radiusNorm = radius,
            vx = swipeVx.coerceIn(-1.5f, 1.5f),
            vy = swipeVy.coerceIn(-2.2f, -0.35f)
        )

        // Visual touch bounce ring feedback
        _juglrState.update { cur ->
            cur.copy(
                rings = (cur.rings + JuglrRingEffect(normX, normY, maxRadiusNorm = radius * 1.45f, color = inferredPart.badgeColor)).takeLast(20)
            )
        }

        evaluateColliderInteractions(listOf(syntheticCollider))
    }

    private fun evaluateColliderInteractions(colliders: List<JuglrBodyCollider>) {
        val cur = _juglrState.value
        if (cur.phase != JuglrMatchPhase.PLAYING || cur.isPaused || cur.players.isEmpty()) return
        val nowMs = System.currentTimeMillis()
        val cfg = cur.config
        val isSplit = cfg.mode.isSplitScreen

        // 1. Check floating Power-Up pickups first
        val remainingPowerUps = cur.powerUps.toMutableList()
        var slowMoSec = cur.slowMoRemainingSec
        var giantHandsSec = cur.giantHandsRemainingSec
        var trampolineSec = cur.trampolineRemainingSec
        val newParticles = mutableListOf<JuglrParticle>()
        val newRings = mutableListOf<JuglrRingEffect>()
        val newPopups = mutableListOf<JuglrPopupEffect>()
        var extraBanner: String? = null

        val puIterator = remainingPowerUps.listIterator()
        while (puIterator.hasNext()) {
            val pu = puIterator.next()
            val hitBy = colliders.firstOrNull { c ->
                if (isSplit && pu.zoneOwner != 0 && pu.zoneOwner != c.playerSlot) return@firstOrNull false
                val dist = JuglrPhysics.closestPointOnSegment(pu.x, pu.y, c.x1, c.y1, c.x2, c.y2).distance
                dist <= pu.radiusNorm + c.radiusNorm
            }
            if (hitBy != null) {
                puIterator.remove()
                when (pu.type) {
                    JuglrPowerUpType.SLOW_MO -> slowMoSec = JuglrPowerUpType.SLOW_MO.durationSec
                    JuglrPowerUpType.GIANT_HANDS -> giantHandsSec = JuglrPowerUpType.GIANT_HANDS.durationSec
                    JuglrPowerUpType.FLOOR_TRAMPOLINE -> trampolineSec = JuglrPowerUpType.FLOOR_TRAMPOLINE.durationSec
                }
                if (settings.value.soundEnabled) soundEngine.playJuglrPowerUp()
                if (settings.value.hapticsEnabled) triggerHaptic(28L)
                announceVoiceThrottled { voiceAnnouncer.announceJuglrPowerUp(pu.type.label) }
                newRings.add(JuglrRingEffect(pu.x, pu.y, maxRadiusNorm = 0.16f, color = pu.type.accentColor))
                newParticles.addAll(spawnBurstParticles(pu.x, pu.y, pu.type.accentColor, 14))
                newPopups.add(
                    JuglrPopupEffect(
                        id = nextEntityId++,
                        x = pu.x,
                        y = pu.y,
                        text = pu.type.label.uppercase(),
                        subtext = "${pu.type.durationSec.toInt()}s POWER-UP!",
                        color = pu.type.accentColor
                    )
                )
                extraBanner = "${pu.type.label} activated for ${pu.type.durationSec.toInt()}s!"
            }
        }

        // 2. Check object collisions
        val playersUpdated = cur.players.toMutableList()
        val updatedObjects = mutableListOf<JuglrObjectEntity>()
        val spawnedVersusAttacks = mutableListOf<JuglrObjectEntity>()
        var screenShake = cur.screenShake
        var newConfetti = cur.confetti

        for (obj in cur.objects) {
            // Find the best collider touching this object (prefer higher multiplier if multiple joints overlap)
            var bestCollider: JuglrBodyCollider? = null
            var bestContact: JuglrPhysics.ClosestPointResult? = null
            for (c in colliders) {
                val contact = JuglrPhysics.checkBodyCollision(obj, c, nowMs, isSplit) ?: continue
                if (bestCollider == null || c.bodyPart.multiplier > bestCollider.bodyPart.multiplier) {
                    bestCollider = c
                    bestContact = contact
                }
            }

            if (bestCollider == null || bestContact == null) {
                updatedObjects.add(obj)
                continue
            }

            val playerIdx = if (cfg.mode.isTwoPlayer) {
                (bestCollider.playerSlot - 1).coerceIn(0, playersUpdated.lastIndex)
            } else 0
            val pState = playersUpdated[playerIdx]

            // Bomb Hazard!
            if (obj.type.isHazard) {
                if (settings.value.soundEnabled) soundEngine.playJuglrBombBoom()
                if (settings.value.hapticsEnabled) triggerHaptic(65L)
                screenShake = 1.0f
                newRings.add(JuglrRingEffect(obj.x, obj.y, maxRadiusNorm = 0.22f, color = ArcadeCoral))
                newParticles.addAll(spawnBurstParticles(obj.x, obj.y, ArcadeCoral, 20))

                if (cfg.mode.usesLives) {
                    if (cfg.mode == JuglrGameMode.COOP_2P) {
                        // Shared team lives & clear nearby combos for both players
                        val nextLives = (playersUpdated[0].lives - 1).coerceAtLeast(0)
                        for (i in playersUpdated.indices) {
                            playersUpdated[i] = playersUpdated[i].copy(
                                lives = nextLives,
                                comboCount = 0,
                                flowChain = emptyList()
                            )
                        }
                    } else {
                        playersUpdated[playerIdx] = pState.copy(
                            lives = (pState.lives - 1).coerceAtLeast(0),
                            comboCount = 0,
                            flowChain = emptyList()
                        )
                    }
                    newPopups.add(
                        JuglrPopupEffect(
                            id = nextEntityId++,
                            x = obj.x,
                            y = obj.y,
                            text = "BOOM! -1 LIFE",
                            subtext = "Combo Cleared",
                            color = ArcadeCoral
                        )
                    )
                } else {
                    // Time Attack bomb hit: -100 pts & reset combo
                    playersUpdated[playerIdx] = pState.copy(
                        score = (pState.score - 100).coerceAtLeast(0),
                        comboCount = 0,
                        flowChain = emptyList()
                    )
                    newPopups.add(
                        JuglrPopupEffect(
                            id = nextEntityId++,
                            x = obj.x,
                            y = obj.y,
                            text = "BOOM! -100",
                            subtext = "Combo Reset",
                            color = ArcadeCoral
                        )
                    )
                }
                extraBanner = "Don't touch Bombs! Let them fall off-screen!"
                // Do not re-add exploded bomb
                continue
            }

            // Valid non-hazard bounce!
            val bouncedObj = JuglrPhysics.applyBodyBounce(
                obj = obj,
                collider = bestCollider,
                contact = bestContact,
                nowMs = nowMs,
                globalSpeedScale = cur.currentSpeedScale,
                isSplitScreen = isSplit
            )

            // Combo & multipliers
            val nextCombo = pState.comboCount + 1
            val streakMult = when {
                nextCombo >= 30 -> 5
                nextCombo >= 20 -> 3
                nextCombo >= 10 -> 2
                else -> 1
            }
            val bodyMult = bestCollider.bodyPart.multiplier
            val passTriggered = cfg.mode == JuglrGameMode.COOP_2P &&
                obj.lastTouchPlayerSlot != 0 &&
                obj.lastTouchPlayerSlot != bestCollider.playerSlot
            val passMult = if (passTriggered) 2 else 1

            val (nextFlowChain, flowBonusAwarded) = JuglrPhysics.advanceFlowChain(
                currentChain = pState.flowChain,
                bodyPart = bestCollider.bodyPart
            )
            val flowPoints = if (flowBonusAwarded) 50 else 0

            val goldenPopped = bouncedObj.type == JuglrObjectType.GOLDEN_STAR && bouncedObj.goldenBounces >= 3
            val goldenBonusPoints = if (goldenPopped) 500 else 0

            val hitPoints = bouncedObj.type.basePoints * bodyMult * streakMult * passMult
            val totalEarned = hitPoints + flowPoints + goldenBonusPoints

            playersUpdated[playerIdx] = pState.copy(
                score = pState.score + totalEarned,
                comboCount = nextCombo,
                bestCombo = maxOf(pState.bestCombo, nextCombo),
                totalBounces = pState.totalBounces + 1,
                headerCount = pState.headerCount + if (bestCollider.bodyPart == JuglrBodyPart.HEAD_SHOULDER) 1 else 0,
                hackySackCount = pState.hackySackCount + if (bestCollider.bodyPart == JuglrBodyPart.KNEE_FOOT) 1 else 0,
                flowBonuses = pState.flowBonuses + if (flowBonusAwarded) 1 else 0,
                passBonuses = pState.passBonuses + if (passTriggered) 1 else 0,
                goldenStarsPopped = pState.goldenStarsPopped + if (goldenPopped) 1 else 0,
                flowChain = nextFlowChain
            )

            // Sound & Haptics
            if (settings.value.soundEnabled) {
                if (goldenPopped) {
                    soundEngine.playJuglrStarPop()
                } else if (nowMs - lastBounceSfxMs >= 40L) {
                    lastBounceSfxMs = nowMs
                    soundEngine.playJuglrBounce(
                        multiplier = bodyMult,
                        isHeavy = bouncedObj.type == JuglrObjectType.HEAVY_BALL,
                        isSuper = bouncedObj.type == JuglrObjectType.SUPER_BALL
                    )
                }
                if (flowBonusAwarded) soundEngine.playJuglrFlowBonus()
            }
            if (settings.value.hapticsEnabled) {
                triggerHaptic(if (goldenPopped || bodyMult >= 2) 26L else 14L)
            }

            // Golden Star 3-bounce pop -> +500 points + random Power-Up!
            if (goldenPopped) {
                val randomPowerUp = JuglrPowerUpType.entries[Random.nextInt(JuglrPowerUpType.entries.size)]
                when (randomPowerUp) {
                    JuglrPowerUpType.SLOW_MO -> slowMoSec = JuglrPowerUpType.SLOW_MO.durationSec
                    JuglrPowerUpType.GIANT_HANDS -> giantHandsSec = JuglrPowerUpType.GIANT_HANDS.durationSec
                    JuglrPowerUpType.FLOOR_TRAMPOLINE -> trampolineSec = JuglrPowerUpType.FLOOR_TRAMPOLINE.durationSec
                }
                newConfetti = (newConfetti + spawnConfetti(24)).takeLast(60)
                newRings.add(JuglrRingEffect(bouncedObj.x, bouncedObj.y, maxRadiusNorm = 0.24f, color = ArcadeGold))
                newParticles.addAll(spawnBurstParticles(bouncedObj.x, bouncedObj.y, ArcadeGold, 22))
                newPopups.add(
                    JuglrPopupEffect(
                        id = nextEntityId++,
                        x = bouncedObj.x,
                        y = bouncedObj.y,
                        text = "+500 STAR POP!",
                        subtext = "${randomPowerUp.label} Activated!",
                        color = ArcadeGold
                    )
                )
                showCallout(
                    CelebrationCallout(
                        title = "GOLDEN STAR POP! +500",
                        subtitle = "${randomPowerUp.label} Activated!",
                        accentColor = ArcadeGold
                    ),
                    durationMs = 1200L
                )
            } else {
                // Normal bounce feedback
                updatedObjects.add(bouncedObj)
                val ringCol = when {
                    passTriggered -> ArcadeBerry
                    flowBonusAwarded -> ArcadeGold
                    else -> bestCollider.bodyPart.badgeColor
                }
                newRings.add(JuglrRingEffect(bestContact.closestX, bestContact.closestY, maxRadiusNorm = 0.11f, color = ringCol))
                newParticles.addAll(spawnBurstParticles(bestContact.closestX, bestContact.closestY, ringCol, 6))

                val headline = buildString {
                    append("+$totalEarned")
                    if (bestCollider.bodyPart.calloutLabel != null) {
                        append(" ${bestCollider.bodyPart.calloutLabel}")
                    }
                }
                val sub = buildList {
                    if (passTriggered) add("2x PASS BONUS!")
                    if (flowBonusAwarded) add("+50 FLOW BONUS!")
                    if (streakMult > 1) add("${streakMult}x STREAK")
                    if (bouncedObj.type == JuglrObjectType.GOLDEN_STAR) add("STAR ${bouncedObj.goldenBounces}/3")
                }.takeIf { it.isNotEmpty() }?.joinToString(" • ")

                newPopups.add(
                    JuglrPopupEffect(
                        id = nextEntityId++,
                        x = bouncedObj.x,
                        y = bouncedObj.y,
                        text = headline,
                        subtext = sub,
                        color = ringCol
                    )
                )

                // Voice callouts for hype moments
                when {
                    passTriggered -> announceVoiceThrottled { voiceAnnouncer.announceJuglrBodyCallout("Pass bonus!") }
                    flowBonusAwarded -> announceVoiceThrottled { voiceAnnouncer.announceJuglrBodyCallout("Flow bonus!") }
                    bestCollider.bodyPart == JuglrBodyPart.KNEE_FOOT ->
                        announceVoiceThrottled { voiceAnnouncer.announceJuglrBodyCallout("Hacky sack!") }
                    bestCollider.bodyPart == JuglrBodyPart.HEAD_SHOULDER ->
                        announceVoiceThrottled { voiceAnnouncer.announceJuglrBodyCallout("Header!") }
                }
            }

            // 2-Player Versus 10-hit combo attack!
            if (cfg.mode == JuglrGameMode.VERSUS_2P && nextCombo > 0 && nextCombo % 10 == 0) {
                val targetZone = if (bestCollider.playerSlot == 1) 2 else 1
                val sendBomb = Random.nextFloat() < 0.55f
                val attackType = if (sendBomb) JuglrObjectType.BOMB else JuglrObjectType.SUPER_BALL
                spawnedVersusAttacks.add(
                    createObjectEntity(
                        type = attackType,
                        zoneOwner = targetZone,
                        difficulty = cfg.difficulty,
                        speedScale = cur.currentSpeedScale,
                        fromTop = true
                    )
                )
                newPopups.add(
                    JuglrPopupEffect(
                        id = nextEntityId++,
                        x = if (targetZone == 1) 0.25f else 0.75f,
                        y = 0.22f,
                        text = if (sendBomb) "BOMB ATTACK!" else "SUPER BALL ATTACK!",
                        subtext = "${pState.name} ${nextCombo}x Combo!",
                        color = ArcadeCoral
                    )
                )
                extraBanner = "${pState.name} hit ${nextCombo}x combo — Sent ${attackType.label}!"
            }
        }

        _juglrState.update { st ->
            st.copy(
                players = playersUpdated,
                objects = (updatedObjects + spawnedVersusAttacks).take(12),
                powerUps = remainingPowerUps,
                particles = (st.particles + newParticles).takeLast(110),
                rings = (st.rings + newRings).takeLast(22),
                popups = (st.popups + newPopups).takeLast(18),
                confetti = newConfetti,
                slowMoRemainingSec = slowMoSec,
                giantHandsRemainingSec = giantHandsSec,
                trampolineRemainingSec = trampolineSec,
                screenShake = screenShake,
                statusBanner = extraBanner ?: st.statusBanner
            )
        }

        // Check immediate fail in lives modes (e.g., bomb reduced lives to 0)
        checkMatchEndConditions()
    }

    private fun startGameLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var lastTickMs = System.currentTimeMillis()
            var countdownAccumMs = 0L

            while (isActive) {
                delay(16L)
                try {
                    val now = System.currentTimeMillis()
                    val rawDtMs = (now - lastTickMs).coerceIn(8L, 48L)
                    lastTickMs = now
                    val dt = rawDtMs / 1000f

                    val st = _juglrState.value
                    if (st.isPaused) continue

                    when (st.phase) {
                        JuglrMatchPhase.COUNTDOWN -> {
                            countdownAccumMs += rawDtMs
                            if (countdownAccumMs >= 850L) {
                                countdownAccumMs = 0L
                                val nextCd = st.countdownSeconds - 1
                                if (nextCd <= 0) {
                                    if (settings.value.soundEnabled) soundEngine.playReadyLock()
                                    _juglrState.update { cur ->
                                        cur.copy(
                                            phase = JuglrMatchPhase.PLAYING,
                                            countdownSeconds = 0,
                                            statusBanner = "GO! Keep every ball in the air!"
                                        )
                                    }
                                } else {
                                    if (settings.value.soundEnabled && nextCd != lastCountdownBeep) {
                                        lastCountdownBeep = nextCd
                                        soundEngine.playCountdownTick(finalThree = nextCd == 1)
                                    }
                                    _juglrState.update { it.copy(countdownSeconds = nextCd) }
                                }
                            }
                        }

                        JuglrMatchPhase.PLAYING -> {
                            stepPlayingTick(dt, rawDtMs, now)
                        }

                        JuglrMatchPhase.MATCH_COMPLETE -> {
                            val hasFx = st.particles.isNotEmpty() ||
                                st.rings.isNotEmpty() ||
                                st.popups.isNotEmpty() ||
                                st.confetti.isNotEmpty() ||
                                st.screenShake > 0f
                            if (hasFx) {
                                _juglrState.update { cur ->
                                    cur.copy(
                                        particles = stepParticles(cur.particles, dt),
                                        rings = stepRings(cur.rings, dt),
                                        popups = stepPopups(cur.popups, dt),
                                        confetti = stepConfetti(cur.confetti, dt),
                                        screenShake = (cur.screenShake - dt * 3f).coerceAtLeast(0f)
                                    )
                                }
                            }
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    Log.e("JuglrViewModel", "Loop tick error", t)
                }
            }
        }
    }

    private fun stepPlayingTick(dt: Float, rawDtMs: Long, nowMs: Long) {
        val st = _juglrState.value
        val cfg = st.config

        val newElapsed = st.totalElapsedSec + dt
        val newTimeRemaining = if (cfg.mode == JuglrGameMode.TIME_ATTACK) {
            (st.timeRemainingSec - dt).coerceAtLeast(0f)
        } else 0f

        val nextSlowMo = (st.slowMoRemainingSec - dt).coerceAtLeast(0f)
        val nextGiantHands = (st.giantHandsRemainingSec - dt).coerceAtLeast(0f)
        val nextTrampoline = (st.trampolineRemainingSec - dt).coerceAtLeast(0f)
        val trampolineActive = nextTrampoline > 0f

        // Global physics time-scale: 0.5x during Slow-Mo!
        val physicsDt = if (nextSlowMo > 0f) dt * 0.5f else dt

        // Endless (Classic) gradually scales speed and gravity up over time
        val progressionRatio = when (cfg.mode) {
            JuglrGameMode.ENDLESS -> (newElapsed / 75f).coerceAtMost(0.65f)
            JuglrGameMode.COOP_2P -> (newElapsed / 85f).coerceAtMost(0.55f)
            else -> (newElapsed / 90f).coerceAtMost(0.35f)
        }
        val speedScale = cfg.difficulty.speedScale * (1f + progressionRatio * 0.65f)
        val gravityScale = 1f + progressionRatio * 0.45f

        val playersUpdated = st.players.toMutableList()
        val newParticles = mutableListOf<JuglrParticle>()
        val newRings = mutableListOf<JuglrRingEffect>()
        val newPopups = mutableListOf<JuglrPopupEffect>()
        var screenShake = (st.screenShake - dt * 3.5f).coerceAtLeast(0f)
        var dropBanner: String? = null

        val steppedObjects = st.objects.mapNotNull { obj ->
            JuglrPhysics.stepObjectMotion(
                obj = obj,
                physicsDt = physicsDt,
                globalGravityScale = gravityScale,
                globalSpeedScale = speedScale,
                isSplitScreen = cfg.mode.isSplitScreen,
                trampolineActive = trampolineActive,
                onTrampolineBounce = { bounced ->
                    if (settings.value.soundEnabled && nowMs - lastTrampolineSfxMs >= 60L) {
                        lastTrampolineSfxMs = nowMs
                        soundEngine.playJuglrTrampoline()
                    }
                    newRings.add(
                        JuglrRingEffect(
                            x = bounced.x,
                            y = JuglrPhysics.TRAMPOLINE_Y_NORM,
                            maxRadiusNorm = 0.12f,
                            color = ArcadeMint
                        )
                    )
                },
                onBottomCrossed = { dropped ->
                    if (!dropped.type.isHazard && playersUpdated.isNotEmpty()) {
                        val ownerIdx = if (cfg.mode.isSplitScreen && dropped.zoneOwner == 2) {
                            1.coerceAtMost(playersUpdated.lastIndex)
                        } else 0
                        if (cfg.mode.usesLives) {
                            if (cfg.mode == JuglrGameMode.COOP_2P) {
                                val nextLives = (playersUpdated[0].lives - 1).coerceAtLeast(0)
                                for (i in playersUpdated.indices) {
                                    playersUpdated[i] = playersUpdated[i].copy(
                                        lives = nextLives,
                                        comboCount = 0,
                                        flowChain = emptyList()
                                    )
                                }
                            } else {
                                val p = playersUpdated[ownerIdx]
                                playersUpdated[ownerIdx] = p.copy(
                                    lives = (p.lives - 1).coerceAtLeast(0),
                                    comboCount = 0,
                                    flowChain = emptyList()
                                )
                            }
                            if (settings.value.soundEnabled) soundEngine.playGutterWhomp()
                            if (settings.value.hapticsEnabled) triggerHaptic(40L)
                            screenShake = 0.65f
                            newPopups.add(
                                JuglrPopupEffect(
                                    id = nextEntityId++,
                                    x = dropped.x.coerceIn(0.12f, 0.88f),
                                    y = 0.88f,
                                    text = "-1 LIFE!",
                                    subtext = "${dropped.type.label} Dropped",
                                    color = ArcadeCoral
                                )
                            )
                            dropBanner = "Dropped ${dropped.type.label}! -1 Life"
                        } else {
                            // Time Attack: unlimited lives, drop deducts 50 pts and resets multiplier!
                            val p = playersUpdated[ownerIdx]
                            playersUpdated[ownerIdx] = p.copy(
                                score = (p.score - 50).coerceAtLeast(0),
                                comboCount = 0,
                                flowChain = emptyList()
                            )
                            if (settings.value.soundEnabled) soundEngine.playGutterWhomp()
                            newPopups.add(
                                JuglrPopupEffect(
                                    id = nextEntityId++,
                                    x = dropped.x.coerceIn(0.12f, 0.88f),
                                    y = 0.88f,
                                    text = "-50 PTS",
                                    subtext = "Multiplier Reset!",
                                    color = ArcadeCoral
                                )
                            )
                            dropBanner = "Dropped! -50 pts & Multiplier Reset"
                        }
                    }
                }
            )
        }.toMutableList()

        // Step floating Power-Up orbs
        val steppedPowerUps = st.powerUps.mapNotNull { pu ->
            val nextBob = pu.bobPhase + physicsDt * 3.0f
            val nx = (pu.x + pu.vx * physicsDt + sin(nextBob) * 0.05f * physicsDt).let { x ->
                when (pu.zoneOwner) {
                    1 -> x.coerceIn(0.06f, 0.44f)
                    2 -> x.coerceIn(0.56f, 0.94f)
                    else -> x.coerceIn(0.08f, 0.92f)
                }
            }
            val ny = pu.y + pu.vy * physicsDt
            if (ny > 1.05f) null else pu.copy(x = nx, y = ny, bobPhase = nextBob)
        }.toMutableList()

        // Spawn objects on timer OR score threshold
        val baseIntervalMs = when (cfg.mode) {
            JuglrGameMode.ENDLESS -> (4800f * cfg.difficulty.spawnRateScale / (1f + progressionRatio * 0.65f)).toLong().coerceAtLeast(1900L)
            JuglrGameMode.TIME_ATTACK -> (3200f * cfg.difficulty.spawnRateScale).toLong().coerceAtLeast(1550L)
            JuglrGameMode.COOP_2P -> (3400f * cfg.difficulty.spawnRateScale / (1f + progressionRatio * 0.5f)).toLong().coerceAtLeast(1650L)
            JuglrGameMode.VERSUS_2P -> (4200f * cfg.difficulty.spawnRateScale).toLong().coerceAtLeast(1900L)
        }
        val maxObjects = when (cfg.mode) {
            JuglrGameMode.ENDLESS -> (3 + (newElapsed / 22f).toInt()).coerceAtMost(7)
            JuglrGameMode.TIME_ATTACK -> 6
            JuglrGameMode.COOP_2P -> (4 + (newElapsed / 24f).toInt()).coerceAtMost(8)
            JuglrGameMode.VERSUS_2P -> 8
        }

        val currentTeamScore = playersUpdated.sumOf { it.score }
        val thresholdTriggered = cfg.mode == JuglrGameMode.ENDLESS && currentTeamScore >= nextScoreThreshold
        if (thresholdTriggered) {
            nextScoreThreshold += (180 + (nextScoreThreshold / 5)).coerceAtMost(550)
        }

        objectSpawnAccumMs += (rawDtMs * if (nextSlowMo > 0f) 0.5f else 1.0f).toLong()
        val nonHazardCount = steppedObjects.count { !it.type.isHazard }

        if ((objectSpawnAccumMs >= baseIntervalMs || thresholdTriggered || nonHazardCount == 0) &&
            steppedObjects.size < maxObjects
        ) {
            if (objectSpawnAccumMs >= baseIntervalMs) objectSpawnAccumMs -= baseIntervalMs
            if (cfg.mode.isSplitScreen) {
                // Keep Versus sides fair by spawning one on each side if capacity allows
                val leftCount = steppedObjects.count { it.zoneOwner == 1 && !it.type.isHazard }
                val rightCount = steppedObjects.count { it.zoneOwner == 2 && !it.type.isHazard }
                val typeToSpawn = pickRandomObjectType(newElapsed, includeBomb = leftCount > 0 && rightCount > 0)
                if (leftCount <= rightCount + 1) {
                    steppedObjects.add(createObjectEntity(typeToSpawn, zoneOwner = 1, difficulty = cfg.difficulty, speedScale = speedScale))
                }
                if (rightCount <= leftCount + 1 && steppedObjects.size < maxObjects) {
                    steppedObjects.add(createObjectEntity(typeToSpawn, zoneOwner = 2, difficulty = cfg.difficulty, speedScale = speedScale))
                }
            } else {
                val forceSafe = nonHazardCount == 0
                val type = pickRandomObjectType(newElapsed, includeBomb = !forceSafe)
                steppedObjects.add(createObjectEntity(type, zoneOwner = 0, difficulty = cfg.difficulty, speedScale = speedScale))
            }
        }

        // Spawn floating Power-Up icons periodically
        powerUpSpawnAccumMs += rawDtMs
        if (powerUpSpawnAccumMs >= 13_500L && steppedPowerUps.size < 2) {
            powerUpSpawnAccumMs = 0L
            val puType = JuglrPowerUpType.entries[Random.nextInt(JuglrPowerUpType.entries.size)]
            val zone = if (cfg.mode.isSplitScreen) Random.nextInt(1, 3) else 0
            val x = when (zone) {
                1 -> 0.14f + Random.nextFloat() * 0.24f
                2 -> 0.62f + Random.nextFloat() * 0.24f
                else -> 0.16f + Random.nextFloat() * 0.68f
            }
            steppedPowerUps.add(
                JuglrPowerUpEntity(
                    id = nextEntityId++,
                    type = puType,
                    x = x,
                    y = -0.05f,
                    vx = (Random.nextFloat() - 0.5f) * 0.04f,
                    vy = 0.13f,
                    zoneOwner = zone
                )
            )
        }

        _juglrState.update { cur ->
            cur.copy(
                timeRemainingSec = newTimeRemaining,
                totalElapsedSec = newElapsed,
                currentSpeedScale = speedScale,
                currentGravityScale = gravityScale,
                players = playersUpdated,
                objects = steppedObjects.take(12),
                powerUps = steppedPowerUps.take(3),
                particles = stepParticles((cur.particles + newParticles).takeLast(110), dt),
                rings = stepRings((cur.rings + newRings).takeLast(22), dt),
                popups = stepPopups((cur.popups + newPopups).takeLast(18), dt),
                confetti = stepConfetti(cur.confetti, dt),
                slowMoRemainingSec = nextSlowMo,
                giantHandsRemainingSec = nextGiantHands,
                trampolineRemainingSec = nextTrampoline,
                screenShake = screenShake,
                statusBanner = dropBanner ?: cur.statusBanner
            )
        }

        checkMatchEndConditions()
    }

    private fun checkMatchEndConditions() {
        val st = _juglrState.value
        if (st.phase != JuglrMatchPhase.PLAYING) return

        val shouldEnd = when (st.config.mode) {
            JuglrGameMode.TIME_ATTACK -> st.timeRemainingSec <= 0f
            JuglrGameMode.VERSUS_2P -> st.players.any { it.lives <= 0 }
            JuglrGameMode.ENDLESS, JuglrGameMode.COOP_2P -> st.players.first().lives <= 0
        }
        if (shouldEnd) {
            finishMatch()
        }
    }

    private fun finishMatch() {
        val st = _juglrState.value
        if (st.phase == JuglrMatchPhase.MATCH_COMPLETE) return
        val cfg = st.config

        val headline = when (cfg.mode) {
            JuglrGameMode.VERSUS_2P -> {
                val p1 = st.players[0]
                val p2 = st.players.getOrNull(1)
                when {
                    p2 == null -> "${p1.name} Wins!"
                    p1.lives > 0 && p2.lives <= 0 -> "${p1.name} Wins!"
                    p2.lives > 0 && p1.lives <= 0 -> "${p2.name} Wins!"
                    p1.score > p2.score -> "${p1.name} Wins!"
                    p2.score > p1.score -> "${p2.name} Wins!"
                    else -> "It's a Tie at ${p1.score} Pts!"
                }
            }
            JuglrGameMode.COOP_2P -> "Co-op Team Score: ${st.teamScore} Pts!"
            JuglrGameMode.TIME_ATTACK -> "Time's Up! ${st.primaryPlayer.score} Pts!"
            JuglrGameMode.ENDLESS -> "Final Score: ${st.primaryPlayer.score} Pts!"
        }

        if (settings.value.soundEnabled) soundEngine.playBalloonVictory()
        if (canSpeak()) voiceAnnouncer.announceJuglrWinner(headline)

        _juglrState.update { cur ->
            cur.copy(
                phase = JuglrMatchPhase.MATCH_COMPLETE,
                confetti = spawnConfetti(64),
                statusBanner = headline
            )
        }
        persistAndRewardMatch(_juglrState.value)
    }

    private fun persistAndRewardMatch(st: JuglrUiState) {
        if (matchResultsPersisted || st.players.isEmpty()) return
        matchResultsPersisted = true
        val cfg = st.config
        val topScore = if (cfg.mode == JuglrGameMode.COOP_2P) {
            st.teamScore
        } else {
            st.players.maxOfOrNull { it.score } ?: 0
        }
        val totalBounces = st.players.sumOf { it.totalBounces }
        val bestCombo = st.players.maxOfOrNull { it.bestCombo } ?: 0
        val totalFlow = st.players.sumOf { it.flowBonuses }
        val totalStars = st.players.sumOf { it.goldenStarsPopped }
        val p1 = st.players.first()
        val p2 = st.players.getOrNull(1)

        val winnerName = when (cfg.mode) {
            JuglrGameMode.COOP_2P -> "${p1.name} & ${p2?.name ?: "P2"}"
            JuglrGameMode.VERSUS_2P -> {
                if (p2 == null) p1.name
                else if (p1.lives > 0 && p2.lives <= 0) p1.name
                else if (p2.lives > 0 && p1.lives <= 0) p2.name
                else if (p1.score >= p2.score) p1.name else p2.name
            }
            else -> p1.name
        }

        val playerWon = when (cfg.mode) {
            JuglrGameMode.VERSUS_2P -> winnerName == p1.name
            JuglrGameMode.COOP_2P -> topScore >= 400
            JuglrGameMode.TIME_ATTACK -> topScore >= 350
            JuglrGameMode.ENDLESS -> topScore >= 300
        }

        viewModelScope.launch {
            val currentEpochDay = System.currentTimeMillis() / 86_400_000L
            val wallet = scoreRepository.ensureWalletInitialized()
            val syntheticScore = (85 + (topScore / 6) + (totalFlow * 8)).coerceIn(75, 295)

            val summary = RewardCalculator.calculateMatchReward(
                mode = if (cfg.mode == JuglrGameMode.TIME_ATTACK && cfg.timeAttackDuration == JuglrTimeAttackDuration.SEC_60) {
                    GameMode.QUICK_5
                } else GameMode.STANDARD,
                bestHumanScore = syntheticScore,
                strikes = (totalFlow + totalStars + (bestCombo / 5)).coerceAtMost(12),
                spares = (totalBounces / 12).coerceAtMost(10),
                challengeCompleted = playerWon,
                previousRewardPoints = wallet.rewardMeterPoints,
                previousDailyStreak = wallet.dailyStreak,
                lastPlayEpochDay = wallet.lastPlayEpochDay,
                currentEpochDay = currentEpochDay
            )

            val scoreSummary = when (cfg.mode) {
                JuglrGameMode.VERSUS_2P -> "${p1.score} - ${p2?.score ?: 0} Pts"
                else -> "$topScore Pts (${totalBounces} Hits)"
            }

            scoreRepository.saveCompletedJuglrMatch(
                playModeLabel = cfg.mode.label,
                difficultyName = cfg.difficulty.name,
                player1Name = p1.name,
                winnerName = winnerName,
                playerWon = playerWon,
                scoreSummary = scoreSummary,
                topScore = topScore,
                totalBounces = totalBounces,
                bestCombo = bestCombo,
                flowBonuses = totalFlow,
                goldenStarsPopped = totalStars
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
            _juglrState.update { it.copy(lastMatchReward = summary) }
        }
    }

    private fun buildInitialObjects(cfg: JuglrSetupConfig): List<JuglrObjectEntity> {
        return when (cfg.mode) {
            JuglrGameMode.ENDLESS -> listOf(
                createObjectEntity(JuglrObjectType.STANDARD_BALL, zoneOwner = 0, difficulty = cfg.difficulty, speedScale = cfg.difficulty.speedScale, startY = 0.20f)
            )
            JuglrGameMode.TIME_ATTACK -> listOf(
                createObjectEntity(JuglrObjectType.STANDARD_BALL, zoneOwner = 0, difficulty = cfg.difficulty, speedScale = cfg.difficulty.speedScale, startY = 0.20f),
                createObjectEntity(JuglrObjectType.BALLOON, zoneOwner = 0, difficulty = cfg.difficulty, speedScale = cfg.difficulty.speedScale, startY = 0.14f)
            )
            JuglrGameMode.COOP_2P -> listOf(
                createObjectEntity(JuglrObjectType.STANDARD_BALL, zoneOwner = 0, difficulty = cfg.difficulty, speedScale = cfg.difficulty.speedScale, startY = 0.20f, startXOverride = 0.28f),
                createObjectEntity(JuglrObjectType.BALLOON, zoneOwner = 0, difficulty = cfg.difficulty, speedScale = cfg.difficulty.speedScale, startY = 0.16f, startXOverride = 0.72f)
            )
            JuglrGameMode.VERSUS_2P -> listOf(
                createObjectEntity(JuglrObjectType.STANDARD_BALL, zoneOwner = 1, difficulty = cfg.difficulty, speedScale = cfg.difficulty.speedScale, startY = 0.20f),
                createObjectEntity(JuglrObjectType.STANDARD_BALL, zoneOwner = 2, difficulty = cfg.difficulty, speedScale = cfg.difficulty.speedScale, startY = 0.20f)
            )
        }
    }

    private fun pickRandomObjectType(elapsedSec: Float, includeBomb: Boolean): JuglrObjectType {
        val roll = Random.nextFloat()
        val bombChance = if (includeBomb && elapsedSec > 8f) 0.15f else 0f
        return when {
            roll < bombChance -> JuglrObjectType.BOMB
            roll < bombChance + 0.11f -> JuglrObjectType.GOLDEN_STAR
            roll < bombChance + 0.24f && elapsedSec > 10f -> JuglrObjectType.SUPER_BALL
            roll < bombChance + 0.42f && elapsedSec > 5f -> JuglrObjectType.HEAVY_BALL
            roll < bombChance + 0.65f -> JuglrObjectType.BALLOON
            else -> JuglrObjectType.STANDARD_BALL
        }
    }

    private fun createObjectEntity(
        type: JuglrObjectType,
        zoneOwner: Int,
        difficulty: JuglrDifficulty,
        speedScale: Float,
        fromTop: Boolean = true,
        startY: Float = -0.02f,
        startXOverride: Float? = null
    ): JuglrObjectEntity {
        val r = (type.radiusNorm * if (difficulty == JuglrDifficulty.CASUAL) 1.08f else 1.0f)
            .coerceIn(0.034f, 0.068f)
        val x = startXOverride ?: when (zoneOwner) {
            1 -> 0.10f + Random.nextFloat() * 0.30f
            2 -> 0.60f + Random.nextFloat() * 0.30f
            else -> 0.16f + Random.nextFloat() * 0.68f
        }
        val vx = (Random.nextFloat() - 0.5f) * 0.22f * speedScale
        val vy = if (fromTop) {
            if (type == JuglrObjectType.BALLOON) 0.05f else 0.08f
        } else -0.35f

        return JuglrObjectEntity(
            id = nextEntityId++,
            type = type,
            x = x,
            y = startY,
            vx = vx,
            vy = vy,
            radiusNorm = r,
            angularVelDeg = (Random.nextFloat() - 0.5f) * 140f,
            driftPhase = Random.nextFloat() * 6.28f,
            zoneOwner = zoneOwner
        )
    }

    private fun spawnBurstParticles(x: Float, y: Float, color: Color, count: Int): List<JuglrParticle> {
        return List(count) { idx ->
            val angle = (idx.toFloat() / count) * (2f * PI.toFloat()) + Random.nextFloat() * 0.4f
            val spd = 0.14f + Random.nextFloat() * 0.26f
            JuglrParticle(
                x = x,
                y = y,
                vx = cos(angle) * spd,
                vy = sin(angle) * spd - 0.08f,
                size = 6f + Random.nextFloat() * 7f,
                color = if (idx % 3 == 0) Color.White else color,
                rotation = Random.nextFloat() * 360f
            )
        }
    }

    private fun stepParticles(list: List<JuglrParticle>, dt: Float): List<JuglrParticle> {
        return list.mapNotNull { p ->
            val nextAlpha = p.alpha - dt * 2.1f
            if (nextAlpha <= 0f) null
            else p.copy(
                x = p.x + p.vx * dt,
                y = p.y + p.vy * dt,
                vy = p.vy + 0.55f * dt,
                alpha = nextAlpha,
                rotation = (p.rotation + 220f * dt) % 360f
            )
        }
    }

    private fun stepRings(list: List<JuglrRingEffect>, dt: Float): List<JuglrRingEffect> {
        return list.mapNotNull { r ->
            val next = r.progress + dt * 3.0f
            if (next >= 1f) null else r.copy(progress = next)
        }
    }

    private fun stepPopups(list: List<JuglrPopupEffect>, dt: Float): List<JuglrPopupEffect> {
        return list.mapNotNull { p ->
            val next = p.progress + dt * 1.25f
            if (next >= 1f) null else p.copy(progress = next, y = p.y - dt * 0.10f)
        }
    }

    private fun spawnConfetti(count: Int): List<ConfettiParticle> {
        val colors = listOf(ArcadeCoral, ArcadeAqua, ArcadeGold, ArcadeMint, ArcadeBerry)
        return List(count) {
            ConfettiParticle(
                x = Random.nextFloat(),
                y = Random.nextFloat() * 0.4f - 0.1f,
                vx = (Random.nextFloat() - 0.5f) * 0.25f,
                vy = 0.22f + Random.nextFloat() * 0.30f,
                size = 8f + Random.nextFloat() * 10f,
                color = colors[it % colors.size],
                rotation = Random.nextFloat() * 360f
            )
        }
    }

    private fun stepConfetti(list: List<ConfettiParticle>, dt: Float): List<ConfettiParticle> {
        return list.mapNotNull { p ->
            val ny = p.y + p.vy * dt
            if (ny > 1.15f) null
            else p.copy(
                x = p.x + p.vx * dt,
                y = ny,
                vy = p.vy + 0.45f * dt,
                rotation = (p.rotation + 160f * dt) % 360f
            )
        }
    }

    private fun initialBanner(cfg: JuglrSetupConfig): String {
        return when (cfg.mode) {
            JuglrGameMode.ENDLESS -> "Bounce with Hands (1x), Head (2x) & Knees (3x)!"
            JuglrGameMode.TIME_ATTACK -> "${cfg.timeAttackDuration.seconds}s Sprint — Don't drop or lose 50 pts!"
            JuglrGameMode.COOP_2P -> "Pass balls between P1 & P2 for 2x Pass Bonus!"
            JuglrGameMode.VERSUS_2P -> "10-Hit Combo sends a Bomb or Super Ball to opponent!"
        }
    }

    private fun showCallout(callout: CelebrationCallout, durationMs: Long) {
        calloutJob?.cancel()
        _juglrState.update { it.copy(callout = callout) }
        calloutJob = viewModelScope.launch {
            delay(durationMs)
            _juglrState.update { it.copy(callout = null) }
        }
    }

    private fun canSpeak(): Boolean =
        settings.value.soundEnabled && settings.value.voiceAnnouncerEnabled

    private fun announceVoiceThrottled(block: () -> Unit) {
        if (!canSpeak()) return
        val now = System.currentTimeMillis()
        if (now - lastVoiceAnnouncementMs >= 1650L) {
            lastVoiceAnnouncementMs = now
            block()
        }
    }

    private fun triggerHaptic(durationMs: Long) {
        val now = System.currentTimeMillis()
        if (now - lastHapticMs < 40L) return
        lastHapticMs = now
        HapticFeedbackHelper.triggerOneShot(getApplication(), durationMs)
    }

    override fun onCleared() {
        super.onCleared()
        stopMatchLoop()
        soundEngine.release()
        voiceAnnouncer.release()
    }
}
