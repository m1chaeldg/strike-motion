package com.kodersoft.games.balloon

import android.app.Application
import android.util.Log
import com.kodersoft.core.util.HapticFeedbackHelper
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

class BalloonViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val scoreRepository = ScoreRepository(BowlingDatabase.getInstance(application).bowlingDao())
    private val gestureProcessor = BalloonGestureProcessor()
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

    private val _setupConfig = MutableStateFlow(BalloonSetupConfig())
    val setupConfig: StateFlow<BalloonSetupConfig> = _setupConfig.asStateFlow()

    private val _balloonState = MutableStateFlow(BalloonUiState())
    val balloonState: StateFlow<BalloonUiState> = _balloonState.asStateFlow()

    private val _liveArFrame = MutableStateFlow<ImageBitmap?>(null)
    val liveArFrame: StateFlow<ImageBitmap?> = _liveArFrame.asStateFlow()

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private var loopJob: Job? = null
    private var calloutJob: Job? = null
    private var isTouchMode = false
    private var nextEntityId = 1L
    private var spawnAccumulatorMs = 0L
    private var comboResetAtMs = 0L
    private var lastCountdownBeep = 0
    private var matchResultsPersisted = false
    private var lastPopSfxMs = 0L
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
            for (i in 0 until 4) {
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

    fun selectPlayMode(mode: BalloonPlayMode) {
        _setupConfig.update { it.copy(playMode = mode) }
    }

    fun selectDifficulty(difficulty: BalloonDifficulty) {
        _setupConfig.update { it.copy(difficulty = difficulty) }
    }

    fun selectTheme(theme: BalloonTheme) {
        _setupConfig.update { cfg ->
            cfg.copy(
                theme = theme,
                lastVirtualTheme = if (!theme.isLiveCameraAr) theme else cfg.lastVirtualTheme
            )
        }
    }

    fun toggleLiveRoomAr() {
        val currentConfig = _setupConfig.value
        val activeTheme = if (_balloonState.value.balloons.isNotEmpty() || loopJob != null) {
            _balloonState.value.config.theme
        } else {
            currentConfig.theme
        }
        val nextTheme = if (activeTheme.isLiveCameraAr) {
            currentConfig.lastVirtualTheme.takeIf { !it.isLiveCameraAr } ?: BalloonTheme.SUNNY_BACKYARD
        } else {
            BalloonTheme.LIVE_ROOM
        }
        val nextLastVirtual = if (!activeTheme.isLiveCameraAr) activeTheme else currentConfig.lastVirtualTheme
        _setupConfig.update { it.copy(theme = nextTheme, lastVirtualTheme = nextLastVirtual) }
        _balloonState.update { st ->
            st.copy(
                config = st.config.copy(theme = nextTheme, lastVirtualTheme = nextLastVirtual),
                statusBanner = if (nextTheme.isLiveCameraAr) {
                    "Live Room AR ON • Swat balloons in your room!"
                } else {
                    "${nextTheme.displayName} World!"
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

    fun setRelayPlayerCount(count: Int) {
        _setupConfig.update { it.copy(relayPlayerCount = count.coerceIn(2, 4)) }
    }

    fun updatePlayerName(index: Int, name: String) {
        if (index !in 0..3) return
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
        gestureProcessor.reset()
        _balloonState.update { st ->
            st.copy(
                motion = st.motion.copy(
                    isTouchFallback = isTouchMode,
                    cursors = if (isTouchMode) emptyList() else st.motion.cursors,
                    framingHint = if (isTouchMode) {
                        "Tap balloons with your fingers to pop!"
                    } else {
                        "Wave either hand in camera view to pop!"
                    }
                )
            )
        }
    }

    fun togglePause() {
        _balloonState.update { it.copy(isPaused = !it.isPaused) }
    }

    fun startNewMatch() {
        stopMatchLoop()
        gestureProcessor.reset()
        postGameTracker.reset()
        nextEntityId = 1L
        spawnAccumulatorMs = 0L
        comboResetAtMs = 0L
        lastCountdownBeep = 0
        matchResultsPersisted = false

        val cfg = _setupConfig.value
        val accentPalette = listOf(ArcadeCoral, ArcadeAqua, ArcadeGold, ArcadeMint)
        val count = when (cfg.playMode) {
            BalloonPlayMode.FAMILY_RELAY -> cfg.relayPlayerCount.coerceIn(2, 4)
            BalloonPlayMode.TWO_PLAYER_VERSUS -> 2
            else -> 1
        }
        val players = (0 until count).map { idx ->
            BalloonPlayerSlot(
                slotNumber = idx + 1,
                name = cfg.playerNames.getOrElse(idx) { "Player ${idx + 1}" }.ifBlank { "Player ${idx + 1}" },
                loadout = cfg.playerLoadouts.getOrElse(idx) { BowlerLoadout() },
                accentColor = accentPalette[idx % accentPalette.size]
            )
        }

        val initialPhase = if (cfg.playMode.isKidsZen) {
            BalloonMatchPhase.PLAYING
        } else {
            BalloonMatchPhase.COUNTDOWN
        }

        val initialBalloons = buildInitialWave(cfg)
        val roundDuration = cfg.playMode.durationSec.toFloat()

        _balloonState.value = BalloonUiState(
            config = cfg,
            phase = initialPhase,
            countdownSeconds = if (initialPhase == BalloonMatchPhase.COUNTDOWN) 3 else 0,
            timeRemainingSec = roundDuration,
            activeRelayIndex = 0,
            players = players,
            balloons = initialBalloons,
            coopGoalScore = when (cfg.difficulty) {
                BalloonDifficulty.GENTLE -> 350
                BalloonDifficulty.FUN -> 500
                BalloonDifficulty.TURBO -> 700
            },
            motion = _balloonState.value.motion.copy(isTouchFallback = isTouchMode),
            statusBanner = initialStatusBanner(cfg, players.first())
        )

        if (initialPhase == BalloonMatchPhase.COUNTDOWN && settings.value.soundEnabled) {
            soundEngine.playCountdownTick(finalThree = false)
            lastCountdownBeep = 3
        }
        startGameLoop()
    }

    fun startNextRelayTurn() {
        val st = _balloonState.value
        if (st.phase != BalloonMatchPhase.TURN_TRANSITION) return
        val nextIdx = st.activeRelayIndex + 1
        if (nextIdx >= st.players.size) {
            finishMatch()
            return
        }
        gestureProcessor.reset()
        spawnAccumulatorMs = 0L
        comboResetAtMs = 0L
        lastCountdownBeep = 3
        val nextPlayer = st.players[nextIdx]
        _balloonState.update { current ->
            current.copy(
                phase = BalloonMatchPhase.COUNTDOWN,
                countdownSeconds = 3,
                timeRemainingSec = current.config.playMode.durationSec.toFloat(),
                activeRelayIndex = nextIdx,
                balloons = buildInitialWave(current.config),
                particles = emptyList(),
                rings = emptyList(),
                popups = emptyList(),
                feverProgress = 0f,
                isFeverActive = false,
                feverRemainingSec = 0f,
                freezeRemainingSec = 0f,
                statusBanner = "${nextPlayer.name}'s turn — Get ready!"
            )
        }
        if (settings.value.soundEnabled) {
            soundEngine.playCountdownTick(finalThree = false)
        }
    }

    fun endZenSessionAndSave() {
        val st = _balloonState.value
        if (st.phase == BalloonMatchPhase.MATCH_COMPLETE) return
        finishMatch()
    }

    fun rematch() {
        startNewMatch()
    }

    fun stopMatchLoop() {
        loopJob?.cancel()
        loopJob = null
        calloutJob?.cancel()
        calloutJob = null
        _liveArFrame.value = null
    }

    fun onPoseDetected(pose: PoseSnapshot?) {
        val st = _balloonState.value
        if (st.isPaused || st.config.playMode.isTwoPlayerSplit) return
        val motion = gestureProcessor.processSinglePlayerFrame(
            pose = pose,
            swingSensitivity = settings.value.swingSensitivity,
            isTouchFallback = isTouchMode,
            isLiveRoomAr = st.config.theme.isLiveCameraAr
        )
        if (st.phase == BalloonMatchPhase.MATCH_COMPLETE) {
            val post = postGameTracker.update(
                pose = pose,
                nowMs = System.currentTimeMillis(),
                allowOverhead = true,
                allowExitHome = true,
                handsFreeMode = settings.value.handsFreeMode
            )
            _balloonState.update {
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

        _balloonState.update {
            it.copy(motion = motion, overheadHoldProgress = 0f, exitHomeHoldProgress = 0f)
        }

        if (st.phase == BalloonMatchPhase.PLAYING && motion.cursors.isNotEmpty()) {
            motion.cursors.forEach { cursor ->
                val hitRadiusBonus = if (cursor.speedNorm > 0.7f) 0.042f else 0.028f
                checkAndPopAt(
                    normX = cursor.x,
                    normY = cursor.y,
                    extraRadius = hitRadiusBonus,
                    touchZoneSlot = null
                )
            }
        }
    }

    fun onDualPoseDetected(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot?) {
        val st = _balloonState.value
        if (st.isPaused || !st.config.playMode.isTwoPlayerSplit) return
        val motion = gestureProcessor.processDualPlayerFrame(
            p1Pose = p1Pose,
            p2Pose = p2Pose,
            swingSensitivity = settings.value.swingSensitivity,
            isTouchFallback = isTouchMode,
            isLiveRoomAr = st.config.theme.isLiveCameraAr
        )
        if (st.phase == BalloonMatchPhase.MATCH_COMPLETE) {
            val post = postGameTracker.update(
                pose = p1Pose ?: p2Pose,
                nowMs = System.currentTimeMillis(),
                allowOverhead = true,
                allowExitHome = true,
                handsFreeMode = settings.value.handsFreeMode
            )
            _balloonState.update {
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

        _balloonState.update {
            it.copy(motion = motion, overheadHoldProgress = 0f, exitHomeHoldProgress = 0f)
        }

        if (st.phase == BalloonMatchPhase.PLAYING && motion.cursors.isNotEmpty()) {
            motion.cursors.forEach { cursor ->
                val hitRadiusBonus = if (cursor.speedNorm > 0.7f) 0.042f else 0.028f
                checkAndPopAt(
                    normX = cursor.x,
                    normY = cursor.y,
                    extraRadius = hitRadiusBonus,
                    touchZoneSlot = cursor.playerSlot
                )
            }
        }
    }

    fun onTouchPop(normX: Float, normY: Float) {
        val st = _balloonState.value
        if (st.isPaused || st.phase != BalloonMatchPhase.PLAYING) return
        val slotHint = if (st.config.playMode.isTwoPlayerSplit) {
            if (normX < 0.5f) 1 else 2
        } else null
        checkAndPopAt(
            normX = normX.coerceIn(0f, 1f),
            normY = normY.coerceIn(0f, 1f),
            extraRadius = 0.036f,
            touchZoneSlot = slotHint
        )
    }

    private fun checkAndPopAt(
        normX: Float,
        normY: Float,
        extraRadius: Float,
        touchZoneSlot: Int?
    ) {
        val current = _balloonState.value
        if (current.phase != BalloonMatchPhase.PLAYING || current.isPaused || current.players.isEmpty()) return

        // Find topmost (last-drawn) balloon under the cursor/finger
        val hitIndex = current.balloons.indexOfLast { b ->
            if (current.config.playMode.isTwoPlayerSplit && touchZoneSlot != null && b.zoneOwner != 0) {
                if (b.zoneOwner != touchZoneSlot) return@indexOfLast false
            }
            val hitR = b.radiusNorm + extraRadius
            hypot(normX - b.x, (normY - b.y) * 1.15f) <= hitR
        }
        if (hitIndex < 0) return

        val popped = current.balloons[hitIndex]
        val remaining = current.balloons.toMutableList().apply { removeAt(hitIndex) }
        val nowMs = System.currentTimeMillis()

        val activeSlotIdx = if (current.config.playMode.isTwoPlayerSplit) {
            val owner = when {
                popped.zoneOwner == 1 -> 0
                popped.zoneOwner == 2 -> 1
                normX < 0.5f -> 0
                else -> 1
            }
            owner.coerceIn(0, current.players.lastIndex)
        } else {
            current.activeRelayIndex.coerceIn(0, current.players.lastIndex)
        }

        val playersUpdated = current.players.toMutableList()
        val player = playersUpdated[activeSlotIdx]

        // Apply combo & scoring
        var newTime = current.timeRemainingSec
        var newFreeze = current.freezeRemainingSec
        var newFever = current.feverProgress
        var isFever = current.isFeverActive
        var feverSec = current.feverRemainingSec
        var coopFeverCount = current.coopFeverTriggeredCount
        val extraBalloons = mutableListOf<BalloonEntity>()

        if (popped.kind == BalloonKind.BOMB_OOPS) {
            val newScore = (player.score + popped.kind.basePoints).coerceAtLeast(0)
            playersUpdated[activeSlotIdx] = player.copy(
                score = newScore,
                currentCombo = 0
            )
            if (settings.value.soundEnabled) soundEngine.playBalloonOops()
            if (settings.value.hapticsEnabled) triggerHaptic(45L)

            val oopsParticles = spawnPopBurst(popped, count = 10)
            val oopsPopup = ScorePopupEffect(
                id = nextEntityId++,
                x = popped.x,
                y = popped.y,
                text = "OOPS! -10",
                color = ArcadeCoral
            )
            _balloonState.update { st ->
                st.copy(
                    players = playersUpdated,
                    balloons = remaining,
                    particles = (st.particles + oopsParticles).takeLast(90),
                    rings = (st.rings + PopRingEffect(popped.x, popped.y, maxRadiusNorm = popped.radiusNorm * 1.9f, color = ArcadeCoral)).takeLast(16),
                    popups = (st.popups + oopsPopup).takeLast(14),
                    statusBanner = "Watch out for spiky balloons!"
                )
            }
            return
        }

        // Good pop!
        val nextCombo = if (current.config.playMode.isTwoPlayerSplit) {
            player.currentCombo + 1
        } else {
            if (nowMs <= comboResetAtMs) player.currentCombo + 1 else 1
        }
        comboResetAtMs = nowMs + 1650L

        val comboBonus = when {
            nextCombo >= 10 -> 15
            nextCombo >= 6 -> 10
            nextCombo >= 3 -> 5
            else -> 0
        }
        val feverMultiplier = if (isFever) 2 else 1
        val pointsEarned = (popped.kind.basePoints + comboBonus) * feverMultiplier

        val goldenInc = if (popped.kind == BalloonKind.GOLDEN_STAR) 1 else 0
        val rainbowInc = if (popped.kind == BalloonKind.RAINBOW_PINATA) 1 else 0

        playersUpdated[activeSlotIdx] = player.copy(
            score = player.score + pointsEarned,
            poppedCount = player.poppedCount + 1,
            goldenPopped = player.goldenPopped + goldenInc,
            rainbowPopped = player.rainbowPopped + rainbowInc,
            currentCombo = nextCombo,
            bestCombo = maxOf(player.bestCombo, nextCombo)
        )

        when (popped.kind) {
            BalloonKind.GOLDEN_STAR -> {
                if (settings.value.soundEnabled) soundEngine.playBalloonGoldenPop()
                if (settings.value.hapticsEnabled) triggerHaptic(28L)
            }
            BalloonKind.RAINBOW_PINATA -> {
                if (settings.value.soundEnabled) soundEngine.playBalloonRainbowBurst()
                if (settings.value.hapticsEnabled) triggerHaptic(35L)
                // Burst into 5 mini bonus balloons around the burst point!
                repeat(5) { idx ->
                    val angle = (idx / 5f) * (2f * PI.toFloat())
                    val palette = BalloonColorPalette.entries[(idx + Random.nextInt(3)) % BalloonColorPalette.entries.size]
                    extraBalloons.add(
                        BalloonEntity(
                            id = nextEntityId++,
                            x = (popped.x + cos(angle) * 0.08f).coerceIn(0.08f, 0.92f),
                            y = (popped.y + sin(angle) * 0.06f).coerceIn(0.15f, 0.88f),
                            vx = cos(angle) * 0.12f,
                            vy = -0.14f - Random.nextFloat() * 0.08f,
                            radiusNorm = 0.055f,
                            kind = BalloonKind.MINI_BONUS,
                            palette = palette,
                            swayPhase = Random.nextFloat() * 6.28f,
                            swaySpeed = 3.2f,
                            swayAmp = 0.025f,
                            zoneOwner = popped.zoneOwner
                        )
                    )
                }
                showCallout(
                    CelebrationCallout(
                        title = "RAINBOW BURST!",
                        subtitle = "+$pointsEarned PTS • Mini Balloons!",
                        accentColor = ArcadeBerry
                    ),
                    durationMs = 1150L
                )
            }
            BalloonKind.CLOCK_FREEZE -> {
                if (settings.value.soundEnabled) soundEngine.playBalloonFreeze()
                if (settings.value.hapticsEnabled) triggerHaptic(24L)
                if (!current.config.playMode.isKidsZen) {
                    newTime += 5f
                }
                newFreeze = 3.8f
                showCallout(
                    CelebrationCallout(
                        title = if (current.config.playMode.isKidsZen) "SLOW FLOAT!" else "+5 SECONDS!",
                        subtitle = "Chilled breeze slow-mo!",
                        accentColor = ArcadeAqua
                    ),
                    durationMs = 1050L
                )
            }
            else -> {
                if (settings.value.soundEnabled && nowMs - lastPopSfxMs >= 40L) {
                    lastPopSfxMs = nowMs
                    soundEngine.playBalloonPop(nextCombo)
                }
                if (settings.value.hapticsEnabled) triggerHaptic(16L)
            }
        }

        // Fever meter progression (single/relay/coop)
        var triggerFeverNow = false
        if (!isFever && !current.config.playMode.isKidsZen) {
            val meterGain = when (popped.kind) {
                BalloonKind.GOLDEN_STAR -> 0.14f
                BalloonKind.RAINBOW_PINATA -> 0.18f
                else -> 0.065f
            }
            newFever = (newFever + meterGain).coerceIn(0f, 1f)
            if (newFever >= 1f) {
                isFever = true
                feverSec = 8.0f
                newFever = 0f
                coopFeverCount++
                triggerFeverNow = true
            }
        }

        if (triggerFeverNow) {
            if (settings.value.soundEnabled) soundEngine.playBalloonRainbowBurst()
            if (canSpeak()) voiceAnnouncer.announceBalloonFever()
            showCallout(
                CelebrationCallout(
                    title = "RAINBOW FEVER x2!",
                    subtitle = "Golden shower for 8 seconds!",
                    accentColor = ArcadeGold
                ),
                durationMs = 1500L
            )
        } else if (!current.config.playMode.isTwoPlayerSplit && (nextCombo == 5 || nextCombo == 10 || nextCombo == 15)) {
            if (canSpeak()) voiceAnnouncer.announceBalloonCombo(nextCombo)
        }

        val popupText = buildString {
            append("+$pointsEarned")
            if (nextCombo >= 3) append(" x$nextCombo")
        }
        val popupColor = when (popped.kind) {
            BalloonKind.GOLDEN_STAR -> ArcadeGold
            BalloonKind.RAINBOW_PINATA -> ArcadeBerry
            BalloonKind.CLOCK_FREEZE -> ArcadeAqua
            else -> popped.palette.fill
        }

        val burstParticles = spawnPopBurst(popped, count = if (popped.kind == BalloonKind.RAINBOW_PINATA) 18 else 11)
        val ringColor = if (popped.kind == BalloonKind.GOLDEN_STAR) ArcadeGold else popped.palette.fill

        _balloonState.update { st ->
            st.copy(
                timeRemainingSec = newTime,
                freezeRemainingSec = newFreeze,
                feverProgress = newFever,
                isFeverActive = isFever,
                feverRemainingSec = feverSec,
                coopFeverTriggeredCount = coopFeverCount,
                players = playersUpdated,
                balloons = remaining + extraBalloons,
                particles = (st.particles + burstParticles).takeLast(95),
                rings = (st.rings + PopRingEffect(popped.x, popped.y, maxRadiusNorm = popped.radiusNorm * 2.1f, color = ringColor)).takeLast(16),
                popups = (st.popups + ScorePopupEffect(nextEntityId++, popped.x, popped.y, popupText, popupColor)).takeLast(16),
                confetti = if (triggerFeverNow) spawnConfetti(34) else st.confetti,
                statusBanner = when {
                    isFever -> "RAINBOW FEVER! Double points!"
                    newFreeze > 0f -> "Freeze Breeze active — Easy pops!"
                    nextCombo >= 4 -> "${player.name} on a ${nextCombo}x streak!"
                    else -> st.statusBanner
                }
            )
        }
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
                    val rawDtMs = (now - lastTickMs).coerceIn(8L, 50L)
                    lastTickMs = now
                    val dt = rawDtMs / 1000f

                    val st = _balloonState.value
                    if (st.isPaused) continue

                    when (st.phase) {
                        BalloonMatchPhase.COUNTDOWN -> {
                            countdownAccumMs += rawDtMs
                            if (countdownAccumMs >= 900L) {
                                countdownAccumMs = 0L
                                val nextCd = st.countdownSeconds - 1
                                if (nextCd <= 0) {
                                    if (settings.value.soundEnabled) soundEngine.playReadyLock()
                                    _balloonState.update { cur ->
                                        cur.copy(
                                            phase = BalloonMatchPhase.PLAYING,
                                            countdownSeconds = 0,
                                            statusBanner = "GO! Pop those balloons!"
                                        )
                                    }
                                } else {
                                    if (settings.value.soundEnabled && nextCd != lastCountdownBeep) {
                                        lastCountdownBeep = nextCd
                                        soundEngine.playCountdownTick(finalThree = nextCd == 1)
                                    }
                                    _balloonState.update { it.copy(countdownSeconds = nextCd) }
                                }
                            }
                        }

                        BalloonMatchPhase.PLAYING -> {
                            stepPlayingTick(dt, rawDtMs, now)
                        }

                        BalloonMatchPhase.TURN_TRANSITION,
                        BalloonMatchPhase.MATCH_COMPLETE -> {
                            val hasFx = st.particles.isNotEmpty() ||
                                st.rings.isNotEmpty() ||
                                st.popups.isNotEmpty() ||
                                st.confetti.isNotEmpty()
                            if (hasFx) {
                                _balloonState.update { cur ->
                                    cur.copy(
                                        particles = stepParticles(cur.particles, dt),
                                        rings = stepRings(cur.rings, dt),
                                        popups = stepPopups(cur.popups, dt),
                                        confetti = stepConfetti(cur.confetti, dt)
                                    )
                                }
                            }
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    Log.e("BalloonViewModel", "Loop tick error", t)
                }
            }
        }
    }

    private fun stepPlayingTick(dt: Float, dtMs: Long, nowMs: Long) {
        val st = _balloonState.value
        val cfg = st.config
        val isZen = cfg.playMode.isKidsZen

        val newTime = if (isZen) 0f else (st.timeRemainingSec - dt).coerceAtLeast(0f)
        val newElapsed = st.totalElapsedSec + dt
        val newFreeze = (st.freezeRemainingSec - dt).coerceAtLeast(0f)
        var isFever = st.isFeverActive
        var feverRemaining = (st.feverRemainingSec - dt).coerceAtLeast(0f)
        if (isFever && feverRemaining <= 0f) {
            isFever = false
        }

        // Expire solo/relay combo if idle too long
        val updatedPlayers = if (!cfg.playMode.isTwoPlayerSplit && comboResetAtMs > 0L && nowMs > comboResetAtMs) {
            st.players.mapIndexed { idx, p ->
                if (idx == st.activeRelayIndex && p.currentCombo > 0) p.copy(currentCombo = 0) else p
            }
        } else {
            st.players
        }

        // Move existing balloons upward with gentle sway
        val speedFactor = (if (newFreeze > 0f) 0.45f else 1.0f) *
            (1f + (newElapsed / 90f).coerceAtMost(0.45f))
        val movedBalloons = st.balloons.mapNotNull { b ->
            val nextPhase = b.swayPhase + b.swaySpeed * dt
            val swayDx = sin(nextPhase) * b.swayAmp * dt * 1.4f
            val nextX = (b.x + b.vx * dt + swayDx).let { nx ->
                when (b.zoneOwner) {
                    1 -> nx.coerceIn(0.06f, 0.45f)
                    2 -> nx.coerceIn(0.55f, 0.94f)
                    else -> nx.coerceIn(0.06f, 0.94f)
                }
            }
            val nextY = b.y + b.vy * speedFactor * dt
            val nextSpawn = (b.spawnProgress + dt * 4f).coerceIn(0f, 1f)
            if (nextY < -0.14f) {
                null
            } else {
                b.copy(
                    x = nextX,
                    y = nextY,
                    swayPhase = nextPhase,
                    spawnProgress = nextSpawn
                )
            }
        }.toMutableList()

        // Spawn new balloons
        val effectiveInterval = when {
            isFever -> (cfg.difficulty.spawnIntervalMs * 0.48f).toLong().coerceAtLeast(210L)
            cfg.playMode.isTwoPlayerSplit -> (cfg.difficulty.spawnIntervalMs * 0.72f).toLong()
            else -> cfg.difficulty.spawnIntervalMs
        }
        val maxOnScreen = when {
            isFever -> 18
            cfg.playMode.isTwoPlayerSplit -> 16
            isZen -> 10
            else -> 13
        }

        spawnAccumulatorMs += dtMs
        while (spawnAccumulatorMs >= effectiveInterval && movedBalloons.size < maxOnScreen) {
            spawnAccumulatorMs -= effectiveInterval
            if (cfg.playMode.isTwoPlayerSplit) {
                // Keep left & right sides fair!
                val leftCount = movedBalloons.count { it.zoneOwner == 1 }
                val rightCount = movedBalloons.count { it.zoneOwner == 2 }
                if (leftCount <= rightCount) {
                    movedBalloons.add(spawnBalloon(cfg, isFever, zoneOwner = 1))
                } else {
                    movedBalloons.add(spawnBalloon(cfg, isFever, zoneOwner = 2))
                }
            } else {
                movedBalloons.add(spawnBalloon(cfg, isFever, zoneOwner = 0))
            }
        }

        _balloonState.update { cur ->
            cur.copy(
                timeRemainingSec = newTime,
                totalElapsedSec = newElapsed,
                freezeRemainingSec = newFreeze,
                isFeverActive = isFever,
                feverRemainingSec = feverRemaining,
                players = updatedPlayers,
                balloons = movedBalloons,
                particles = stepParticles(cur.particles, dt),
                rings = stepRings(cur.rings, dt),
                popups = stepPopups(cur.popups, dt),
                confetti = stepConfetti(cur.confetti, dt)
            )
        }

        // Check round end
        if (!isZen && newTime <= 0f) {
            if (cfg.playMode == BalloonPlayMode.FAMILY_RELAY && st.activeRelayIndex < st.players.lastIndex) {
                val nextName = st.players[st.activeRelayIndex + 1].name
                if (settings.value.soundEnabled) soundEngine.playSpareChime()
                if (canSpeak()) voiceAnnouncer.announceBalloonNextPlayer(nextName)
                _balloonState.update { cur ->
                    cur.copy(
                        phase = BalloonMatchPhase.TURN_TRANSITION,
                        balloons = emptyList(),
                        isFeverActive = false,
                        freezeRemainingSec = 0f,
                        statusBanner = "Great round! Next up: $nextName"
                    )
                }
            } else {
                finishMatch()
            }
        }
    }

    private fun finishMatch() {
        val st = _balloonState.value
        if (st.phase == BalloonMatchPhase.MATCH_COMPLETE) return
        val cfg = st.config
        val sorted = st.players.sortedByDescending { it.score }
        val winner = sorted.firstOrNull() ?: BalloonPlayerSlot(1, "Player 1")
        val isTie = sorted.size >= 2 && sorted[0].score == sorted[1].score

        val headline = when {
            cfg.playMode == BalloonPlayMode.COOP_FEVER -> {
                val metGoal = st.totalTeamScore >= st.coopGoalScore
                if (metGoal) "Family Team Wins! ${st.totalTeamScore} Pts!" else "Great Team Effort! ${st.totalTeamScore} Pts"
            }
            cfg.playMode == BalloonPlayMode.KIDS_ZEN -> {
                "${winner.name} popped ${winner.poppedCount} balloons!"
            }
            isTie -> "It's a Tie at ${winner.score} Pts!"
            cfg.playMode.isMultiplayer -> "${winner.name} Wins with ${winner.score} Pts!"
            else -> "${winner.name} scored ${winner.score} Pts!"
        }

        if (settings.value.soundEnabled) soundEngine.playBalloonVictory()
        if (canSpeak()) voiceAnnouncer.announceBalloonWinner(headline)

        _balloonState.update { cur ->
            cur.copy(
                phase = BalloonMatchPhase.MATCH_COMPLETE,
                isFeverActive = false,
                freezeRemainingSec = 0f,
                confetti = spawnConfetti(60),
                statusBanner = headline
            )
        }

        persistAndRewardMatch(_balloonState.value)
    }

    private fun persistAndRewardMatch(st: BalloonUiState) {
        if (matchResultsPersisted || st.players.isEmpty()) return
        matchResultsPersisted = true
        val cfg = st.config
        val topScore = st.players.maxOfOrNull { it.score } ?: 0
        val totalPopped = st.totalTeamPopped
        val totalGolden = st.players.sumOf { it.goldenPopped }
        val totalRainbow = st.players.sumOf { it.rainbowPopped }
        val bestCombo = st.players.maxOfOrNull { it.bestCombo } ?: 0
        val winner = st.players.maxByOrNull { it.score } ?: st.players.first()
        val p1 = st.players.first()

        val playerWon = when (cfg.playMode) {
            BalloonPlayMode.COOP_FEVER -> st.totalTeamScore >= st.coopGoalScore
            BalloonPlayMode.KIDS_ZEN -> totalPopped >= 10
            BalloonPlayMode.TWO_PLAYER_VERSUS -> p1.score >= (st.players.getOrNull(1)?.score ?: 0)
            BalloonPlayMode.FAMILY_RELAY -> p1.score >= topScore
            BalloonPlayMode.PARTY_BLITZ -> topScore >= 180
        }

        viewModelScope.launch {
            val currentEpochDay = System.currentTimeMillis() / 86_400_000L
            val wallet = scoreRepository.ensureWalletInitialized()
            val syntheticScore = (85 + (topScore / 3) + (totalGolden * 12)).coerceIn(75, 295)

            val summary = RewardCalculator.calculateMatchReward(
                mode = if (cfg.playMode.isKidsZen) GameMode.QUICK_5 else GameMode.STANDARD,
                bestHumanScore = syntheticScore,
                strikes = (totalGolden + totalRainbow + (bestCombo / 4)).coerceAtMost(12),
                spares = (totalPopped / 10).coerceAtMost(10),
                challengeCompleted = playerWon,
                previousRewardPoints = wallet.rewardMeterPoints,
                previousDailyStreak = wallet.dailyStreak,
                lastPlayEpochDay = wallet.lastPlayEpochDay,
                currentEpochDay = currentEpochDay
            )

            val scoreSummary = when {
                cfg.playMode == BalloonPlayMode.TWO_PLAYER_VERSUS && st.players.size >= 2 ->
                    "${st.players[0].score} - ${st.players[1].score} Pts"
                cfg.playMode == BalloonPlayMode.FAMILY_RELAY ->
                    "${winner.name} (${winner.score} Pts)"
                else -> "$topScore Pts ($totalPopped Popped)"
            }

            scoreRepository.saveCompletedBalloonMatch(
                playModeLabel = cfg.playMode.label,
                difficultyName = cfg.difficulty.name,
                player1Name = p1.name,
                winnerName = winner.name,
                playerWon = playerWon,
                scoreSummary = scoreSummary,
                topScore = topScore,
                balloonsPopped = totalPopped,
                goldenPopped = totalGolden,
                rainbowPopped = totalRainbow,
                bestCombo = bestCombo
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

            _balloonState.update { it.copy(lastMatchReward = summary) }
        }
    }

    private fun buildInitialWave(cfg: BalloonSetupConfig): List<BalloonEntity> {
        return if (cfg.playMode.isTwoPlayerSplit) {
            (0 until 3).flatMap { idx ->
                listOf(
                    spawnBalloon(cfg, isFever = false, zoneOwner = 1, startY = 0.65f + idx * 0.16f),
                    spawnBalloon(cfg, isFever = false, zoneOwner = 2, startY = 0.65f + idx * 0.16f)
                )
            }
        } else {
            List(5) { idx ->
                spawnBalloon(cfg, isFever = false, zoneOwner = 0, startY = 0.52f + idx * 0.12f)
            }
        }
    }

    private fun spawnBalloon(
        cfg: BalloonSetupConfig,
        isFever: Boolean,
        zoneOwner: Int,
        startY: Float = 1.08f
    ): BalloonEntity {
        val roll = Random.nextFloat()
        val allowOops = cfg.difficulty.allowOopsBalloons && !cfg.playMode.isKidsZen && !isFever
        val kind = when {
            isFever && roll < 0.42f -> BalloonKind.GOLDEN_STAR
            isFever && roll < 0.56f -> BalloonKind.RAINBOW_PINATA
            allowOops && roll < 0.11f -> BalloonKind.BOMB_OOPS
            roll < 0.21f -> BalloonKind.GOLDEN_STAR
            roll < 0.28f -> BalloonKind.RAINBOW_PINATA
            !cfg.playMode.isKidsZen && roll < 0.34f -> BalloonKind.CLOCK_FREEZE
            else -> BalloonKind.CLASSIC
        }

        val xRangeMin = when (zoneOwner) {
            1 -> 0.08f
            2 -> 0.57f
            else -> 0.10f
        }
        val xRangeMax = when (zoneOwner) {
            1 -> 0.43f
            2 -> 0.92f
            else -> 0.90f
        }
        val x = xRangeMin + Random.nextFloat() * (xRangeMax - xRangeMin)

        val baseSpeed = when (kind) {
            BalloonKind.GOLDEN_STAR -> 0.25f
            BalloonKind.RAINBOW_PINATA -> 0.23f
            BalloonKind.CLOCK_FREEZE -> 0.20f
            BalloonKind.BOMB_OOPS -> 0.19f
            BalloonKind.MINI_BONUS -> 0.27f
            BalloonKind.CLASSIC -> 0.17f + Random.nextFloat() * 0.09f
        } * cfg.difficulty.speedScale

        val baseRadius = when (kind) {
            BalloonKind.MINI_BONUS -> 0.056f
            BalloonKind.GOLDEN_STAR -> 0.068f
            BalloonKind.RAINBOW_PINATA -> 0.078f
            else -> 0.072f + Random.nextFloat() * 0.014f
        } * cfg.difficulty.balloonRadiusScale

        val palette = when (kind) {
            BalloonKind.GOLDEN_STAR -> BalloonColorPalette.GOLD
            BalloonKind.CLOCK_FREEZE -> BalloonColorPalette.AQUA
            BalloonKind.BOMB_OOPS -> BalloonColorPalette.LAVENDER
            else -> BalloonColorPalette.entries[Random.nextInt(BalloonColorPalette.entries.size)]
        }

        return BalloonEntity(
            id = nextEntityId++,
            x = x,
            y = startY,
            vx = (Random.nextFloat() - 0.5f) * 0.05f,
            vy = -baseSpeed,
            radiusNorm = baseRadius.coerceIn(0.05f, 0.11f),
            kind = kind,
            palette = palette,
            swayPhase = Random.nextFloat() * 6.28f,
            swaySpeed = 1.6f + Random.nextFloat() * 1.6f,
            swayAmp = 0.025f + Random.nextFloat() * 0.03f,
            spawnProgress = if (startY < 1f) 1f else 0f,
            zoneOwner = zoneOwner
        )
    }

    private fun spawnPopBurst(balloon: BalloonEntity, count: Int): List<PopParticle> {
        val rainbow = listOf(ArcadeCoral, ArcadeAqua, ArcadeGold, ArcadeMint, ArcadeBerry)
        return List(count) { idx ->
            val angle = (idx.toFloat() / count) * (2f * PI.toFloat()) + Random.nextFloat() * 0.3f
            val speed = 0.16f + Random.nextFloat() * 0.24f
            val col = when (balloon.kind) {
                BalloonKind.RAINBOW_PINATA -> rainbow[idx % rainbow.size]
                BalloonKind.GOLDEN_STAR -> if (idx % 2 == 0) ArcadeGold else ColorWhiteWarm
                else -> if (idx % 3 == 0) balloon.palette.highlight else balloon.palette.fill
            }
            PopParticle(
                x = balloon.x,
                y = balloon.y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed - 0.06f,
                size = 7f + Random.nextFloat() * 8f,
                color = col,
                alpha = 1f,
                rotation = Random.nextFloat() * 360f
            )
        }
    }

    private fun stepParticles(list: List<PopParticle>, dt: Float): List<PopParticle> {
        return list.mapNotNull { p ->
            val nextAlpha = p.alpha - dt * 1.9f
            if (nextAlpha <= 0f) null
            else p.copy(
                x = p.x + p.vx * dt,
                y = p.y + p.vy * dt,
                vy = p.vy + 0.55f * dt,
                alpha = nextAlpha,
                rotation = (p.rotation + 240f * dt) % 360f
            )
        }
    }

    private fun stepRings(list: List<PopRingEffect>, dt: Float): List<PopRingEffect> {
        return list.mapNotNull { r ->
            val next = r.progress + dt * 3.1f
            if (next >= 1f) null else r.copy(progress = next)
        }
    }

    private fun stepPopups(list: List<ScorePopupEffect>, dt: Float): List<ScorePopupEffect> {
        return list.mapNotNull { p ->
            val next = p.progress + dt * 1.35f
            if (next >= 1f) null else p.copy(progress = next, y = p.y - dt * 0.11f)
        }
    }

    private fun spawnConfetti(count: Int): List<ConfettiParticle> {
        val colors = listOf(ArcadeCoral, ArcadeAqua, ArcadeGold, ArcadeMint, ArcadeBerry)
        return List(count) {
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

    private fun initialStatusBanner(cfg: BalloonSetupConfig, firstPlayer: BalloonPlayerSlot): String {
        return when (cfg.playMode) {
            BalloonPlayMode.KIDS_ZEN -> "Pop any balloon! Musical notes with zero rush!"
            BalloonPlayMode.FAMILY_RELAY -> "${firstPlayer.name} goes first!"
            BalloonPlayMode.TWO_PLAYER_VERSUS -> "Left vs Right — Pop on your side!"
            BalloonPlayMode.COOP_FEVER -> "Team goal: ${when (cfg.difficulty) {
                BalloonDifficulty.GENTLE -> 350
                BalloonDifficulty.FUN -> 500
                BalloonDifficulty.TURBO -> 700
            }} pts together!"
            BalloonPlayMode.PARTY_BLITZ -> "Chain pops to unleash Rainbow Fever!"
        }
    }

    private fun showCallout(callout: CelebrationCallout, durationMs: Long) {
        calloutJob?.cancel()
        _balloonState.update { it.copy(callout = callout) }
        calloutJob = viewModelScope.launch {
            delay(durationMs)
            _balloonState.update { it.copy(callout = null) }
        }
    }

    private fun canSpeak(): Boolean =
        settings.value.soundEnabled && settings.value.voiceAnnouncerEnabled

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

    companion object {
        private val ColorWhiteWarm = androidx.compose.ui.graphics.Color(0xFFFFF8E1)
    }
}
