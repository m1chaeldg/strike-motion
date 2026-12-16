package com.kodersoft.games.airslash

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kodersoft.games.airslash.AirSlashAudioEngine
import com.kodersoft.core.audio.ArcadeSoundEngine
import com.kodersoft.core.audio.ArcadeVoiceAnnouncer
import com.kodersoft.games.airslash.AirSlashTrackRepository
import com.kodersoft.core.data.BowlingDatabase
import com.kodersoft.core.data.ScoreRepository
import com.kodersoft.core.data.SettingsRepository
import com.kodersoft.games.airslash.AirSlashRhythmEngine
import com.kodersoft.games.airslash.AirSlashDifficulty
import com.kodersoft.games.airslash.AirSlashMatchPhase
import com.kodersoft.games.airslash.AirSlashPlayMode
import com.kodersoft.games.airslash.AirSlashPlayerState
import com.kodersoft.games.airslash.AirSlashSetupConfig
import com.kodersoft.games.airslash.AirSlashSongTrack
import com.kodersoft.games.airslash.AirSlashStageTheme
import com.kodersoft.games.airslash.AirSlashUiState
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.CameraLensOption
import com.kodersoft.core.model.GameMode
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.RewardCalculator
import com.kodersoft.games.airslash.AirSlashGestureProcessor
import com.kodersoft.games.airslash.AirSlashProcessedPose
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

class AirSlashViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val scoreRepository = ScoreRepository(BowlingDatabase.getInstance(application).bowlingDao())
    private val audioEngine = AirSlashAudioEngine()
    private val soundEngine = ArcadeSoundEngine()
    private val voiceAnnouncer = ArcadeVoiceAnnouncer(application)

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings()
    )

    private val tracks: List<AirSlashSongTrack> = AirSlashTrackRepository.loadTracks(application)

    private val _setupConfig = MutableStateFlow(
        AirSlashSetupConfig(selectedTrackId = tracks.firstOrNull()?.id ?: "neon_overdrive")
    )
    val setupConfig: StateFlow<AirSlashSetupConfig> = _setupConfig.asStateFlow()

    private val _uiState = MutableStateFlow(
        AirSlashUiState(
            setup = _setupConfig.value,
            availableTracks = tracks,
            activeTrack = tracks.firstOrNull()
        )
    )
    val uiState: StateFlow<AirSlashUiState> = _uiState.asStateFlow()

    private val p1Processor = AirSlashGestureProcessor()
    private val p2Processor = AirSlashGestureProcessor()
    private val postGameTracker = PostGameGestureTracker(holdDurationMs = 1300L)
    private var hoveredMenuId: String? = null
    private var hoverMenuStartMs: Long = 0L
    private var hoverMenuTriggeredId: String? = null

    @Volatile
    private var latestP1Processed: AirSlashProcessedPose? = null

    @Volatile
    private var latestP2Processed: AirSlashProcessedPose? = null

    private var loopJob: Job? = null
    private var nextFeedbackId = 1L
    private var rewardsAwarded = false
    private var isAudioReady = false

    init {
        viewModelScope.launch {
            settings.collect { appSettings ->
                audioEngine.soundEnabled = appSettings.soundEnabled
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
            if (cfg.player1Name == "Player 1") cfg.copy(player1Name = name.take(18)) else cfg
        }
    }

    fun applyLobbyCheckedInPlayers(names: List<String>) {
        val p1 = names.getOrNull(0)?.take(18) ?: return
        val p2 = names.getOrNull(1)?.take(18)
        _setupConfig.update {
            it.copy(
                player1Name = p1,
                player2Name = p2 ?: it.player2Name,
                playerCount = if (p2 != null) 2 else it.playerCount
            )
        }
    }

    fun selectTrack(trackId: String) {
        _setupConfig.update { it.copy(selectedTrackId = trackId) }
    }

    fun selectPlayMode(mode: AirSlashPlayMode) {
        _setupConfig.update { it.copy(playMode = mode) }
    }

    fun selectDifficulty(difficulty: AirSlashDifficulty) {
        _setupConfig.update { it.copy(difficulty = difficulty) }
    }

    fun setPlayerCount(count: Int) {
        _setupConfig.update { it.copy(playerCount = count.coerceIn(1, 2)) }
    }

    fun updatePlayer1Name(name: String) {
        _setupConfig.update { it.copy(player1Name = name.take(18)) }
    }

    fun updatePlayer2Name(name: String) {
        _setupConfig.update { it.copy(player2Name = name.take(18)) }
    }

    fun setNoteSpeed(speed: Float) {
        _setupConfig.update { it.copy(noteSpeedMultiplier = speed.coerceIn(0.6f, 3.0f)) }
    }

    fun setNoteDistance(distance: Float) {
        _setupConfig.update { it.copy(noteDistanceMultiplier = distance.coerceIn(0.4f, 1.4f)) }
    }

    fun setAvOffsetMs(offsetMs: Int) {
        _setupConfig.update { it.copy(avOffsetMs = offsetMs.coerceIn(-150, 150)) }
    }

    fun selectStageTheme(theme: AirSlashStageTheme) {
        _setupConfig.update { it.copy(stageTheme = theme) }
    }

    fun setStageLightsAndCrowd(enabled: Boolean) {
        _setupConfig.update { it.copy(stageLightsAndCrowd = enabled) }
    }

    fun setHighContrastNotes(enabled: Boolean) {
        _setupConfig.update { it.copy(highContrastNotes = enabled) }
    }

    fun setShowCalorieCounter(enabled: Boolean) {
        _setupConfig.update { it.copy(showCalorieCounter = enabled) }
    }

    fun setArenaAspectRatio(ratio: Float) {
        _uiState.update { it.copy(arenaAspectRatio = ratio.coerceIn(0.45f, 2.5f)) }
    }

    fun flipCameraLens() {
        viewModelScope.launch {
            val next = if (settings.value.cameraLens == CameraLensOption.FRONT) {
                CameraLensOption.BACK
            } else {
                CameraLensOption.FRONT
            }
            settingsRepository.setCameraLens(next)
        }
    }

    fun toggleSound() {
        viewModelScope.launch {
            settingsRepository.setSoundEnabled(!_uiState.value.soundEnabled)
        }
    }

    fun startNewSession() {
        stopGameLoop()
        p1Processor.reset()
        p2Processor.reset()
        postGameTracker.reset()
        latestP1Processed = null
        latestP2Processed = null
        rewardsAwarded = false
        isAudioReady = false

        val cfg = _setupConfig.value
        val track = tracks.firstOrNull { it.id == cfg.selectedTrackId } ?: tracks.first()
        val p1Notes = AirSlashRhythmEngine.buildRuntimeNotes(track, cfg.playMode, cfg.difficulty)
        val p2Notes = if (cfg.playerCount == 2) {
            AirSlashRhythmEngine.buildRuntimeNotes(track, cfg.playMode, cfg.difficulty)
        } else {
            emptyList()
        }

        audioEngine.stopAndResetMusic()
        audioEngine.prepareTrack(track) {
            isAudioReady = true
        }

        _uiState.update {
            it.copy(
                setup = cfg,
                activeTrack = track,
                matchPhase = AirSlashMatchPhase.CALIBRATING,
                countdownSec = 3,
                songTimeSec = 0f,
                songDurationSec = track.durationSec,
                p1 = AirSlashPlayerState(
                    playerIndex = 0,
                    playerName = cfg.player1Name.ifBlank { "Player 1" },
                    notes = p1Notes
                ),
                p2 = if (cfg.playerCount == 2) {
                    AirSlashPlayerState(
                        playerIndex = 1,
                        playerName = cfg.player2Name.ifBlank { "Player 2" },
                        notes = p2Notes
                    )
                } else null,
                p1Pose = null,
                p2Pose = null,
                cameraError = null,
                hoveredMenuId = null,
                menuHoverProgress = 0f,
                lastMatchReward = null
            )
        }

        startLoop()
    }

    fun restartSession() {
        startNewSession()
    }

    fun skipCalibration() {
        p1Processor.skipCalibration()
        p2Processor.skipCalibration()
        beginCountdown()
    }

    fun togglePause() {
        val current = _uiState.value.matchPhase
        if (current == AirSlashMatchPhase.PLAYING) {
            audioEngine.pauseMusic()
            postGameTracker.reset()
            _uiState.update { it.copy(matchPhase = AirSlashMatchPhase.PAUSED, hoveredMenuId = null, menuHoverProgress = 0f) }
        } else if (current == AirSlashMatchPhase.PAUSED) {
            audioEngine.playMusic()
            postGameTracker.reset()
            _uiState.update { it.copy(matchPhase = AirSlashMatchPhase.PLAYING, hoveredMenuId = null, menuHoverProgress = 0f) }
        }
    }

    fun stopGameLoop() {
        loopJob?.cancel()
        loopJob = null
        audioEngine.pauseMusic()
    }

    fun onSinglePoseDetected(pose: PoseSnapshot?) {
        onDualPoseDetected(pose, null)
    }

    fun onDualPoseDetected(p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot?) {
        val state = _uiState.value
        if (state.matchPhase == AirSlashMatchPhase.CALIBRATING) {
            val cal1 = p1Processor.processCalibrationFrame(p1Pose)
            val cal2 = if (state.p2 != null) p2Processor.processCalibrationFrame(p2Pose) else null
            _uiState.update { curr ->
                curr.copy(
                    p1Pose = p1Pose,
                    p2Pose = p2Pose,
                    p1 = curr.p1.copy(calibration = cal1),
                    p2 = curr.p2?.copy(calibration = cal2 ?: curr.p2.calibration)
                )
            }
            val bothReady = cal1.isCalibrated && (cal2 == null || cal2.isCalibrated)
            if (bothReady) {
                beginCountdown()
            }
            return
        }

        if (state.matchPhase == AirSlashMatchPhase.PLAYING) {
            latestP1Processed = p1Processor.processGameplayFrame(p1Pose)
            if (state.p2 != null) {
                latestP2Processed = p2Processor.processGameplayFrame(p2Pose)
            }
        }
        _uiState.update { it.copy(p1Pose = p1Pose, p2Pose = p2Pose) }
    }

    fun onCameraError(err: String) {
        _uiState.update { it.copy(cameraError = err) }
    }

    fun updateMenuHover(
        bounds: Map<String, Pair<Pair<Float, Float>, Pair<Float, Float>>>,
        onTriggered: (String) -> Unit
    ) {
        val state = _uiState.value
        if (state.matchPhase != AirSlashMatchPhase.PAUSED && state.matchPhase != AirSlashMatchPhase.RESULTS) {
            hoveredMenuId = null
            hoverMenuStartMs = 0L
            hoverMenuTriggeredId = null
            return
        }
        val pose = state.p1Pose
        val hands = listOfNotNull(
            pose?.rightWrist?.takeIf { it.confidence >= 0.30f },
            pose?.leftWrist?.takeIf { it.confidence >= 0.30f }
        )
        val matchedId = bounds.entries.firstOrNull { (_, rect) ->
            val (minPt, maxPt) = rect
            hands.any { pt ->
                pt.x in minPt.first..maxPt.first && pt.y in minPt.second..maxPt.second
            }
        }?.key

        val nowMs = System.currentTimeMillis()
        var progress = 0f
        var triggeredId: String? = null
        if (matchedId == null) {
            hoveredMenuId = null
            hoverMenuStartMs = 0L
            hoverMenuTriggeredId = null
        } else {
            if (hoveredMenuId != matchedId) {
                hoveredMenuId = matchedId
                hoverMenuStartMs = nowMs
                hoverMenuTriggeredId = null
            } else {
                val heldMs = (nowMs - hoverMenuStartMs).coerceAtLeast(0L)
                progress = (heldMs / 1100f).coerceIn(0f, 1f)
                if (heldMs >= 1100L && hoverMenuTriggeredId != matchedId) {
                    hoverMenuTriggeredId = matchedId
                    triggeredId = matchedId
                }
            }
        }
        _uiState.update {
            it.copy(hoveredMenuId = matchedId, menuHoverProgress = progress)
        }
        triggeredId?.let { id ->
            hoveredMenuId = null
            hoverMenuStartMs = 0L
            onTriggered(id)
        }
    }

    private fun beginCountdown() {
        val current = _uiState.value.matchPhase
        if (current != AirSlashMatchPhase.CALIBRATING) return
        _uiState.update { it.copy(matchPhase = AirSlashMatchPhase.COUNTDOWN, countdownSec = 3) }
        viewModelScope.launch {
            for (sec in 3 downTo 1) {
                if (_uiState.value.matchPhase != AirSlashMatchPhase.COUNTDOWN) return@launch
                _uiState.update { it.copy(countdownSec = sec) }
                audioEngine.playCountdownTick(finalGo = false)
                delay(850L)
            }
            while (!isAudioReady && isActive) {
                delay(20L)
            }
            if (_uiState.value.matchPhase == AirSlashMatchPhase.COUNTDOWN) {
                audioEngine.playCountdownTick(finalGo = true)
                audioEngine.playMusic()
                _uiState.update { it.copy(matchPhase = AirSlashMatchPhase.PLAYING) }
            }
        }
    }

    private fun startLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var lastTickNs = System.nanoTime()
            while (isActive) {
                val nowNs = System.nanoTime()
                val dtSec = ((nowNs - lastTickNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                lastTickNs = nowNs

                val state = _uiState.value
                if (state.matchPhase == AirSlashMatchPhase.PLAYING) {
                    val songTime = audioEngine.getSongTimeSec()
                    val step1 = AirSlashRhythmEngine.stepPlayer(
                        player = state.p1,
                        pose = latestP1Processed,
                        songTimeSec = songTime,
                        avOffsetMs = state.setup.avOffsetMs,
                        playMode = state.setup.playMode,
                        dtSec = dtSec,
                        nextFeedbackId = { nextFeedbackId++ }
                    )
                    step1.triggeredHits.firstOrNull()?.let { (noteType, judgment) ->
                        audioEngine.playHitSfx(noteType, judgment)
                    }

                    val step2 = state.p2?.let { p2State ->
                        AirSlashRhythmEngine.stepPlayer(
                            player = p2State,
                            pose = latestP2Processed,
                            songTimeSec = songTime,
                            avOffsetMs = state.setup.avOffsetMs,
                            playMode = state.setup.playMode,
                            dtSec = dtSec,
                            nextFeedbackId = { nextFeedbackId++ }
                        )
                    }

                    val finished = audioEngine.isTrackFinished() || songTime >= state.songDurationSec - 0.1f
                    _uiState.update { curr ->
                        curr.copy(
                            songTimeSec = songTime,
                            p1 = step1.playerState,
                            p2 = step2?.playerState ?: curr.p2,
                            matchPhase = if (finished) AirSlashMatchPhase.RESULTS else curr.matchPhase
                        )
                    }

                    if (finished) {
                        audioEngine.pauseMusic()
                        voiceAnnouncer.announceCourtLine("Song complete! Awesome rhythm!")
                        awardPostMatchRewards()
                    }
                }
                delay(16L)
            }
        }
    }

    private fun awardPostMatchRewards() {
        if (rewardsAwarded) return
        rewardsAwarded = true
        viewModelScope.launch {
            val state = _uiState.value
            val bestAcc = maxOf(state.p1.accuracyPercent, state.p2?.accuracyPercent ?: 0f)
            val bestCombo = maxOf(state.p1.maxCombo, state.p2?.maxCombo ?: 0)
            val syntheticScore = (bestAcc * 2.5f).toInt().coerceIn(80, 290)
            val currentEpochDay = System.currentTimeMillis() / 86_400_000L
            val wallet = scoreRepository.ensureWalletInitialized()

            val summary = RewardCalculator.calculateMatchReward(
                mode = GameMode.STANDARD,
                bestHumanScore = syntheticScore,
                strikes = (bestCombo / 3).coerceIn(0, 12),
                spares = 0,
                challengeCompleted = bestAcc >= 85f,
                previousRewardPoints = wallet.rewardMeterPoints,
                previousDailyStreak = wallet.dailyStreak,
                lastPlayEpochDay = wallet.lastPlayEpochDay,
                currentEpochDay = currentEpochDay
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
            _uiState.update { it.copy(lastMatchReward = summary) }
        }
    }

    override fun onCleared() {
        stopGameLoop()
        audioEngine.release()
        soundEngine.release()
        voiceAnnouncer.release()
        super.onCleared()
    }
}
