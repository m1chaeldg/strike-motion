package com.kodersoft.games.bowling

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kodersoft.core.audio.ArcadeAudioDirector
import com.kodersoft.core.audio.ArcadeSoundEngine
import com.kodersoft.core.audio.ArcadeVoiceAnnouncer
import com.kodersoft.core.data.BalloonMatchRecordEntity
import com.kodersoft.core.data.BowlerProfileEntity
import com.kodersoft.core.data.BladeOrchardMatchRecordEntity
import com.kodersoft.core.data.BowlingDatabase
import com.kodersoft.core.data.CareerStatsSummary
import com.kodersoft.core.data.CourtMatchRecordEntity
import com.kodersoft.core.data.JuglrMatchRecordEntity
import com.kodersoft.core.data.MatchRecordEntity
import com.kodersoft.core.data.PlayerScoreEntity
import com.kodersoft.core.data.ScoreRepository
import com.kodersoft.core.data.ScorecardSerializer
import com.kodersoft.core.data.SettingsRepository
import com.kodersoft.core.data.SoccerMatchRecordEntity
import com.kodersoft.core.data.SpecialLaneRepository
import com.kodersoft.games.registry.DashboardBackgroundTheme
import com.kodersoft.games.registry.DashboardLayoutMode
import com.kodersoft.games.registry.DashboardPreferences
import com.kodersoft.games.registry.DashboardSortMode
import com.kodersoft.games.registry.DashboardTvState
import com.kodersoft.games.registry.GameCatalog
import com.kodersoft.games.registry.GameDashboardItem
import com.kodersoft.games.registry.GameId
import com.kodersoft.games.registry.GameUsageRecord
import com.kodersoft.core.model.AchievementId
import com.kodersoft.core.model.AiSkillLevel
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.BallState
import com.kodersoft.core.model.BallTheme
import com.kodersoft.core.model.BodyCalibration
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.BowlingUiState
import com.kodersoft.core.model.CameraLensOption
import com.kodersoft.core.model.CelebrationCallout
import com.kodersoft.core.model.ChallengeDef
import com.kodersoft.core.model.ChallengeGoalType
import com.kodersoft.core.model.ConfettiParticle
import com.kodersoft.core.model.CosmeticCatalog
import com.kodersoft.core.model.CosmeticCategory
import com.kodersoft.core.model.DifficultyLevel
import com.kodersoft.core.model.FrameScore
import com.kodersoft.core.model.GameMode
import com.kodersoft.core.model.GiftRevealResult
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.LaneTheme
import com.kodersoft.core.model.MatchConfig
import com.kodersoft.core.model.MatchPhase
import com.kodersoft.core.model.MatchScorecardDetail
import com.kodersoft.core.model.MotionTrackingState
import com.kodersoft.core.model.ObstacleTier
import com.kodersoft.core.model.PinSetTheme
import com.kodersoft.core.model.PlayerAvatar
import com.kodersoft.core.model.PlayerIdentityStatus
import com.kodersoft.core.model.PlayerMatchState
import com.kodersoft.core.model.PlayerScorecardEntry
import com.kodersoft.core.model.PlayerSetupDraft
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.ProgressionSummary
import com.kodersoft.core.model.ReplayFrame
import com.kodersoft.core.model.RewardCalculator
import com.kodersoft.core.model.ScreenOrientationOption
import com.kodersoft.core.model.SpareDrillPreset
import com.kodersoft.core.model.SpecialLaneDef
import com.kodersoft.core.model.ThemeMode
import com.kodersoft.core.model.ThrowImpulse
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.model.WalletUiState
import com.kodersoft.core.motion.AutoEnrollmentTracker
import com.kodersoft.core.motion.LobbyCheckedInPlayer
import com.kodersoft.core.motion.PlayerBiometricMatcher
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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
    private val audioDirector = ArcadeAudioDirector()
    private val voiceAnnouncer = ArcadeVoiceAnnouncer(application) { speaking ->
        audioDirector.setVoiceDucking(speaking)
    }

    private val _exitHomeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exitHomeEvents: SharedFlow<Unit> = _exitHomeEvents.asSharedFlow()

    private fun canSpeak(): Boolean = settings.value.soundEnabled && settings.value.voiceAnnouncerEnabled

    val specialLanes: List<SpecialLaneDef> = SpecialLaneRepository.loadAllLanes(application)

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings()
    )

    /**
     * Emits true only after DataStore loads a persisted value where tutorialCompleted == false,
     * preventing any flash for returning players while DataStore initializes.
     */
    val shouldShowFirstRunTutorial: StateFlow<Boolean> = settingsRepository.settingsFlow
        .map { !it.tutorialCompleted }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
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

    val allPlayerScores: StateFlow<List<PlayerScoreEntity>> = scoreRepository.allPlayerScores.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val courtMatches: StateFlow<List<CourtMatchRecordEntity>> = scoreRepository.courtMatches.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val soccerMatches: StateFlow<List<SoccerMatchRecordEntity>> = scoreRepository.soccerMatches.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val balloonMatches: StateFlow<List<BalloonMatchRecordEntity>> = scoreRepository.balloonMatches.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val juglrMatches: StateFlow<List<JuglrMatchRecordEntity>> = scoreRepository.juglrMatches.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val bladeOrchardMatches: StateFlow<List<BladeOrchardMatchRecordEntity>> = scoreRepository.bladeOrchardMatches.stateIn(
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

    val progression: StateFlow<ProgressionSummary> = combine(
        scoreRepository.unlockedAchievements,
        scoreRepository.achievementStars,
        scoreRepository.wallet,
        scoreRepository.totalMatches,
        scoreRepository.totalStrikes
    ) { unlockedList, achStars, wallet, historyMatches, historyStrikes ->
        // Use protected career counters (max of wallet and history) so clearing match history never relocks unlocks
        val careerMatches = maxOf(wallet?.careerMatches ?: 0, historyMatches)
        val careerStrikes = maxOf(wallet?.careerStrikes ?: 0, historyStrikes)
        val gameplayStars = careerMatches + (careerStrikes / 3)
        ProgressionSummary(
            totalStars = achStars + gameplayStars,
            unlockedAchievementIds = unlockedList.map { it.id }.toSet()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProgressionSummary()
    )

    val wallet: StateFlow<WalletUiState> = combine(
        scoreRepository.wallet,
        scoreRepository.ownedCosmeticIds,
        scoreRepository.giftBoardUnlocks
    ) { entity, ownedIds, boardUnlocks ->
        val boardMap = boardUnlocks.groupBy { it.boardId }
            .mapValues { (_, rows) -> rows.map { it.itemId }.toSet() }
        WalletUiState(
            strikeCoins = entity?.strikeCoins ?: 0,
            giftTokens = entity?.giftTokens ?: 1,
            rewardMeterPoints = entity?.rewardMeterPoints ?: 0,
            dailyStreak = entity?.dailyStreak ?: 0,
            lastPlayEpochDay = entity?.lastPlayEpochDay ?: 0L,
            ownedCosmeticIds = ownedIds.toSet(),
            boardUnlockedItems = boardMap
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WalletUiState()
    )

    val bowlerLoadout: StateFlow<BowlerLoadout> = settingsRepository.bowlerLoadoutFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BowlerLoadout()
    )

    val savedBowlerProfiles: StateFlow<List<BowlerProfileEntity>> = scoreRepository.bowlerProfiles.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val dashboardPreferences: StateFlow<DashboardPreferences> = settingsRepository.dashboardPreferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardPreferences()
    )

    val dashboardGames: StateFlow<List<GameDashboardItem>> = combine(
        dashboardPreferences,
        recentMatches,
        courtMatches,
        soccerMatches,
        balloonMatches,
        juglrMatches,
        careerStats,
        bladeOrchardMatches
    ) { values ->
        val prefs = values[0] as DashboardPreferences
        @Suppress("UNCHECKED_CAST")
        val bowlingList = values[1] as List<MatchRecordEntity>
        @Suppress("UNCHECKED_CAST")
        val courtList = values[2] as List<CourtMatchRecordEntity>
        @Suppress("UNCHECKED_CAST")
        val soccerList = values[3] as List<SoccerMatchRecordEntity>
        @Suppress("UNCHECKED_CAST")
        val balloonList = values[4] as List<BalloonMatchRecordEntity>
        @Suppress("UNCHECKED_CAST")
        val juglrList = values[5] as List<JuglrMatchRecordEntity>
        val stats = values[6] as CareerStatsSummary
        @Suppress("UNCHECKED_CAST")
        val bladeOrchardList = values[7] as List<BladeOrchardMatchRecordEntity>

        val bowlingPlays = maxOf(bowlingList.size, prefs.launchCounts[GameId.BOWLING] ?: 0)
        val courtPlays = maxOf(courtList.size, prefs.launchCounts[GameId.COURT] ?: 0)
        val soccerPlays = maxOf(soccerList.size, prefs.launchCounts[GameId.SOCCER] ?: 0)
        val balloonPlays = maxOf(balloonList.size, prefs.launchCounts[GameId.BALLOON] ?: 0)
        val juglrPlays = maxOf(juglrList.size, prefs.launchCounts[GameId.JUGLR] ?: 0)
        val bladeOrchardPlays = maxOf(bladeOrchardList.size, prefs.launchCounts[GameId.BLADE_ORCHARD] ?: 0)

        val usageMap = mapOf(
            GameId.BOWLING to GameUsageRecord(
                playCount = bowlingPlays,
                lastPlayedMs = maxOf(bowlingList.firstOrNull()?.timestampMs ?: 0L, prefs.lastLaunchMs[GameId.BOWLING] ?: 0L),
                highlightStat = if (stats.highScore > 0) "Best ${stats.highScore}" else "10-Frame Classic"
            ),
            GameId.COURT to GameUsageRecord(
                playCount = courtPlays,
                lastPlayedMs = maxOf(courtList.firstOrNull()?.timestampMs ?: 0L, prefs.lastLaunchMs[GameId.COURT] ?: 0L),
                highlightStat = courtList.maxOfOrNull { it.bestRally }?.takeIf { it > 0 }?.let { "Best Rally $it" } ?: "Tennis & Badminton"
            ),
            GameId.SOCCER to GameUsageRecord(
                playCount = soccerPlays,
                lastPlayedMs = maxOf(soccerList.firstOrNull()?.timestampMs ?: 0L, prefs.lastLaunchMs[GameId.SOCCER] ?: 0L),
                highlightStat = soccerList.sumOf { it.goalsScored }.takeIf { it > 0 }?.let { "$it Goals" } ?: "Penalty Shootout"
            ),
            GameId.BALLOON to GameUsageRecord(
                playCount = balloonPlays,
                lastPlayedMs = maxOf(balloonList.firstOrNull()?.timestampMs ?: 0L, prefs.lastLaunchMs[GameId.BALLOON] ?: 0L),
                highlightStat = balloonList.maxOfOrNull { it.topScore }?.takeIf { it > 0 }?.let { "High $it pts" } ?: "Party Reflex"
            ),
            GameId.JUGLR to GameUsageRecord(
                playCount = juglrPlays,
                lastPlayedMs = maxOf(juglrList.firstOrNull()?.timestampMs ?: 0L, prefs.lastLaunchMs[GameId.JUGLR] ?: 0L),
                highlightStat = juglrList.maxOfOrNull { it.topScore }?.takeIf { it > 0 }?.let { "High $it pts" } ?: "Body Physics"
            ),
            GameId.BLADE_ORCHARD to GameUsageRecord(
                playCount = bladeOrchardPlays,
                lastPlayedMs = maxOf(bladeOrchardList.firstOrNull()?.timestampMs ?: 0L, prefs.lastLaunchMs[GameId.BLADE_ORCHARD] ?: 0L),
                highlightStat = bladeOrchardList.maxOfOrNull { maxOf(it.p1Score, it.p2Score) }?.takeIf { it > 0 }?.let { "Best $it pts" } ?: "Action Slicer"
            ),
            GameId.BONK_BURROW to GameUsageRecord(
                playCount = prefs.launchCounts[GameId.BONK_BURROW] ?: 0,
                lastPlayedMs = prefs.lastLaunchMs[GameId.BONK_BURROW] ?: 0L,
                highlightStat = "Starter Pack"
            ),
            GameId.NET_GUARDIAN to GameUsageRecord(
                playCount = prefs.launchCounts[GameId.NET_GUARDIAN] ?: 0,
                lastPlayedMs = prefs.lastLaunchMs[GameId.NET_GUARDIAN] ?: 0L,
                highlightStat = "Goalkeeper"
            ),
            GameId.BARNYARD_BLITZ to GameUsageRecord(
                playCount = prefs.launchCounts[GameId.BARNYARD_BLITZ] ?: 0,
                lastPlayedMs = prefs.lastLaunchMs[GameId.BARNYARD_BLITZ] ?: 0L,
                highlightStat = "2P Party"
            ),
            GameId.REFLEX_LAB to GameUsageRecord(
                playCount = prefs.launchCounts[GameId.REFLEX_LAB] ?: 0,
                lastPlayedMs = prefs.lastLaunchMs[GameId.REFLEX_LAB] ?: 0L,
                highlightStat = "Reaction Drills"
            ),
            GameId.QUIVER_QUEST to GameUsageRecord(
                playCount = prefs.launchCounts[GameId.QUIVER_QUEST] ?: 0,
                lastPlayedMs = prefs.lastLaunchMs[GameId.QUIVER_QUEST] ?: 0L,
                highlightStat = "Archery"
            ),
            GameId.SKETCH_INVADERS to GameUsageRecord(
                playCount = prefs.launchCounts[GameId.SKETCH_INVADERS] ?: 0,
                lastPlayedMs = prefs.lastLaunchMs[GameId.SKETCH_INVADERS] ?: 0L,
                highlightStat = "Doodle Shooter"
            ),
            GameId.MAZE_CHOMPER to GameUsageRecord(
                playCount = prefs.launchCounts[GameId.MAZE_CHOMPER] ?: 0,
                lastPlayedMs = prefs.lastLaunchMs[GameId.MAZE_CHOMPER] ?: 0L,
                highlightStat = "Neon Maze"
            ),
            GameId.CLANK_BRAWLERS to GameUsageRecord(
                playCount = prefs.launchCounts[GameId.CLANK_BRAWLERS] ?: 0,
                lastPlayedMs = prefs.lastLaunchMs[GameId.CLANK_BRAWLERS] ?: 0L,
                highlightStat = "Bot Brawler"
            ),
            GameId.HOOP_STREAK to GameUsageRecord(
                playCount = prefs.launchCounts[GameId.HOOP_STREAK] ?: 0,
                lastPlayedMs = prefs.lastLaunchMs[GameId.HOOP_STREAK] ?: 0L,
                highlightStat = "Basketball"
            ),
            GameId.SLUGGER_DERBY to GameUsageRecord(
                playCount = prefs.launchCounts[GameId.SLUGGER_DERBY] ?: 0,
                lastPlayedMs = prefs.lastLaunchMs[GameId.SLUGGER_DERBY] ?: 0L,
                highlightStat = "Home Run Derby"
            )
        )
        GameCatalog.buildSortedItems(usageMap, prefs.sortMode)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GameCatalog.buildSortedItems(emptyMap(), DashboardSortMode.MOST_PLAYED)
    )

    private val _dashboardCursorState = MutableStateFlow(DashboardTvState())
    val dashboardTvState: StateFlow<DashboardTvState> = combine(
        dashboardGames,
        dashboardPreferences,
        _dashboardCursorState
    ) { items, prefs, cursor ->
        cursor.copy(
            items = items,
            layoutMode = prefs.layoutMode,
            sortMode = prefs.sortMode,
            backgroundTheme = prefs.backgroundTheme,
            motionNavEnabled = prefs.motionNavEnabled
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardTvState()
    )

    private val _selectedScorecard = MutableStateFlow<MatchScorecardDetail?>(null)
    val selectedScorecard: StateFlow<MatchScorecardDetail?> = _selectedScorecard.asStateFlow()

    private val _lastGiftReveal = MutableStateFlow<GiftRevealResult?>(null)
    val lastGiftReveal: StateFlow<GiftRevealResult?> = _lastGiftReveal.asStateFlow()

    private val _matchConfig = MutableStateFlow(MatchConfig())
    val matchConfig: StateFlow<MatchConfig> = _matchConfig.asStateFlow()

    private val _calibrationTargetSlot = MutableStateFlow(1)
    val calibrationTargetSlot: StateFlow<Int> = _calibrationTargetSlot.asStateFlow()

    private val _setupDrafts = MutableStateFlow(
        listOf(
            PlayerSetupDraft(
                id = 1,
                name = "Player 1",
                ballTheme = BallTheme.CORAL_SWIRL,
                avatar = PlayerAvatar.STRIKER,
                handedness = Handedness.RIGHT,
                bumpersEnabled = false,
                isAi = false
            )
        )
    )
    val setupDrafts: StateFlow<List<PlayerSetupDraft>> = _setupDrafts.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { cfg ->
                soundEngine.sfxVolume = cfg.sfxVolume
                voiceAnnouncer.voiceVolume = cfg.voiceVolume
                audioDirector.updateSettings(
                    musicEnabled = cfg.musicEnabled,
                    ambienceEnabled = cfg.ambienceEnabled,
                    sfxEnabled = cfg.soundEnabled,
                    musicVol = cfg.musicVolume,
                    sfxVol = cfg.sfxVolume
                )
            }
        }
        viewModelScope.launch {
            scoreRepository.ensureWalletInitialized()
            scoreRepository.pruneOldMatches()
            val initialLoadout = settingsRepository.bowlerLoadoutFlow.first()
            val initialSettings = settingsRepository.settingsFlow.first()
            val profiles = scoreRepository.ensureDefaultProfilesInitialized(player1Loadout = initialLoadout)
            val slot1 = profiles.firstOrNull { it.slotIndex == 1 }
            if (slot1 != null && slot1.poseSignatureJson.isBlank() && initialSettings.calibration.isCalibrated) {
                scoreRepository.saveBowlerProfile(
                    slot1.copy(poseSignatureJson = ScorecardSerializer.encodeBodyCalibration(initialSettings.calibration))
                )
            }
            val updatedProfiles = scoreRepository.bowlerProfiles.first()
            val savedCount = settingsRepository.lastPlayerCountFlow.first().coerceIn(1, 6)
            val bySlot = updatedProfiles.associateBy { it.slotIndex }
            val hydrated = (1..savedCount).map { slot ->
                bySlot[slot]?.toSetupDraft() ?: defaultDraftForSlot(slot)
            }
            if (hydrated.isNotEmpty()) {
                _setupDrafts.value = hydrated
            }
            // Keep human draft stats, outfits, and memorized biometric signatures live-synced
            scoreRepository.bowlerProfiles.collect { latestProfiles ->
                if (latestProfiles.isEmpty()) return@collect
                val map = latestProfiles.associateBy { it.slotIndex }
                _setupDrafts.update { drafts ->
                    drafts.map { draft ->
                        if (draft.isAi) {
                            draft
                        } else {
                            val entity = map[draft.id]
                            if (entity != null) {
                                draft.copy(
                                    name = entity.name,
                                    ballTheme = BallTheme.entries.firstOrNull { it.name == entity.ballThemeName } ?: draft.ballTheme,
                                    avatar = PlayerAvatar.entries.firstOrNull { it.name == entity.avatarName } ?: draft.avatar,
                                    loadout = entity.toLoadout(),
                                    handedness = Handedness.entries.firstOrNull { it.name == entity.handednessName } ?: draft.handedness,
                                    bumpersEnabled = entity.bumpersEnabled,
                                    profileStats = entity.toStats(),
                                    calibration = entity.toCalibration()
                                )
                            } else draft
                        }
                    }
                }
            }
        }
    }

    private val _gameState = MutableStateFlow(
        BowlingUiState(pins = BowlingPhysicsEngine.createFreshPinRack())
    )
    val gameState: StateFlow<BowlingUiState> = _gameState.asStateFlow()

    private val _obstacleAnimPhase = MutableStateFlow(0f)
    val obstacleAnimPhase: StateFlow<Float> = _obstacleAnimPhase.asStateFlow()

    private var physicsJob: Job? = null
    private var transitionJob: Job? = null
    private var readyCountdownJob: Job? = null
    private var lanePreviewJob: Job? = null
    private var obstacleLoopJob: Job? = null
    private var aiTurnJob: Job? = null
    private var replayJob: Job? = null
    private var obstacleElapsedSec: Float = 0f
    private var lastRollReplayFrames: List<ReplayFrame> = emptyList()
    private var lastRollHadLungeBoost: Boolean = false
    private val autoEnrollmentTracker = AutoEnrollmentTracker()
    private var consecutiveMismatchFrames: Int = 0
    private var lastEvaluatedPlayerId: Int = -1
    private var lastMemorizedToastPlayerId: Int = -1

    // ---- Settings & Themes ----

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

    fun setRequireReadyPose(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setRequireReadyPose(enabled) }
    }

    fun setBackCameraCountdownEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setBackCameraCountdownEnabled(enabled) }
    }

    fun setLungeBoostEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setLungeBoostEnabled(enabled) }
    }

    fun setAutoReplayOnStrike(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoReplayOnStrike(enabled) }
    }

    fun setBumperAutoDisableStreak(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setBumperAutoDisableStreak(enabled) }
    }

    fun setBumperAutoDisableTenthFrame(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setBumperAutoDisableTenthFrame(enabled) }
    }

    fun setDeadZoneRatio(value: Float) {
        viewModelScope.launch { settingsRepository.setDeadZoneRatio(value) }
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

    fun setMusicEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setMusicEnabled(enabled) }
    }

    fun setAmbienceEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAmbienceEnabled(enabled) }
    }

    fun setMusicVolume(volume: Float) {
        viewModelScope.launch { settingsRepository.setMusicVolume(volume) }
    }

    fun setSfxVolume(volume: Float) {
        viewModelScope.launch { settingsRepository.setSfxVolume(volume) }
    }

    fun setVoiceVolume(volume: Float) {
        viewModelScope.launch { settingsRepository.setVoiceVolume(volume) }
    }

    fun setExternalTvModeEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setExternalTvModeEnabled(enabled) }
    }

    fun toggleExternalTvMode() {
        setExternalTvModeEnabled(!settings.value.externalTvModeEnabled)
    }

    fun setInArena(inArena: Boolean) {
        audioDirector.setInArena(inArena)
    }

    fun setAppForeground(isForeground: Boolean) {
        audioDirector.setAppForeground(isForeground)
    }

    fun openMatchScorecard(matchId: Long) {
        viewModelScope.launch {
            _selectedScorecard.value = scoreRepository.getMatchScorecard(matchId)
        }
    }

    fun dismissMatchScorecard() {
        _selectedScorecard.value = null
    }

    fun buildLiveMatchScorecardDetail(): MatchScorecardDetail? {
        val state = _gameState.value
        if (state.players.isEmpty()) return null
        val sorted = if (state.matchConfig.mode == GameMode.KNOCKOUT) {
            state.players.sortedWith(compareBy<PlayerMatchState> { it.isEliminated }.thenByDescending { it.totalScore })
        } else {
            state.players.sortedByDescending { it.totalScore }
        }
        val winner = sorted.first()
        return MatchScorecardDetail(
            matchId = 0L,
            timestampMs = System.currentTimeMillis(),
            gameMode = state.matchConfig.mode,
            frameCount = winner.frames.size,
            specialLaneId = state.activeSpecialLane?.id,
            winnerName = winner.name,
            winnerScore = winner.totalScore,
            players = sorted.map { p ->
                PlayerScorecardEntry(
                    playerName = p.name,
                    ballTheme = p.ballTheme,
                    loadout = p.loadout,
                    handedness = p.handedness,
                    finalScore = p.totalScore,
                    strikes = p.strikes,
                    spares = p.spares,
                    bumpersUsed = p.usedBumpersInMatch || p.bumpersEnabled,
                    isAi = p.isAi,
                    frames = p.frames
                )
            }
        )
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
    }

    fun setVoiceAnnouncerEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setVoiceAnnouncerEnabled(enabled) }
    }

    fun setPinDeckRadarEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setPinDeckRadarEnabled(enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun markTutorialCompleted() {
        viewModelScope.launch { settingsRepository.setTutorialCompleted(true) }
    }

    fun isBallUnlocked(theme: BallTheme, stars: Int = progression.value.totalStars, walletState: WalletUiState = wallet.value): Boolean {
        return stars >= theme.requiredStars || walletState.ownsTheme(CosmeticCatalog.ballCoinKey(theme))
    }

    fun isLaneUnlocked(theme: LaneTheme, stars: Int = progression.value.totalStars, walletState: WalletUiState = wallet.value): Boolean {
        return stars >= theme.requiredStars || walletState.ownsTheme(CosmeticCatalog.laneCoinKey(theme))
    }

    fun isPinUnlocked(theme: PinSetTheme, stars: Int = progression.value.totalStars, walletState: WalletUiState = wallet.value): Boolean {
        return stars >= theme.requiredStars || walletState.ownsTheme(CosmeticCatalog.pinCoinKey(theme))
    }

    fun selectLaneTheme(theme: LaneTheme) {
        if (!isLaneUnlocked(theme)) return
        viewModelScope.launch { settingsRepository.setSelectedLaneTheme(theme) }
        _matchConfig.update { it.copy(laneTheme = theme) }
    }

    fun selectPinSetTheme(theme: PinSetTheme) {
        if (!isPinUnlocked(theme)) return
        viewModelScope.launch { settingsRepository.setSelectedPinSetTheme(theme) }
        _matchConfig.update { it.copy(pinSetTheme = theme) }
    }

    // ---- Pro Shop, Wardrobe & Switch Sports-Style Mystery Gifts ----

    fun buyCosmeticItem(itemId: String) {
        val item = CosmeticCatalog.byId(itemId) ?: return
        val currentWallet = wallet.value
        if (currentWallet.owns(itemId)) {
            equipCosmetic(itemId)
            return
        }
        if (currentWallet.strikeCoins < item.coinPrice) return
        viewModelScope.launch {
            var purchased = false
            scoreRepository.updateWallet { w ->
                if (w.strikeCoins >= item.coinPrice) {
                    purchased = true
                    w.copy(strikeCoins = w.strikeCoins - item.coinPrice)
                } else w
            }
            if (purchased) {
                scoreRepository.grantCosmetic(itemId)
                equipCosmetic(itemId)
                if (settings.value.soundEnabled) soundEngine.playCoinEarned()
                if (settings.value.hapticsEnabled) triggerHaptic(35L)
            }
        }
    }

    fun buyBallThemeWithCoins(theme: BallTheme) {
        val key = CosmeticCatalog.ballCoinKey(theme)
        val price = CosmeticCatalog.ballCoinPrice(theme)
        if (isBallUnlocked(theme) || wallet.value.strikeCoins < price) return
        viewModelScope.launch {
            var purchased = false
            scoreRepository.updateWallet { w ->
                if (w.strikeCoins >= price) {
                    purchased = true
                    w.copy(strikeCoins = w.strikeCoins - price)
                } else w
            }
            if (purchased) {
                scoreRepository.grantCosmetic(key)
                updatePlayerBallTheme(1, theme)
                if (settings.value.soundEnabled) soundEngine.playCoinEarned()
            }
        }
    }

    fun buyLaneThemeWithCoins(theme: LaneTheme) {
        val key = CosmeticCatalog.laneCoinKey(theme)
        val price = CosmeticCatalog.laneCoinPrice(theme)
        if (isLaneUnlocked(theme) || wallet.value.strikeCoins < price) return
        viewModelScope.launch {
            var purchased = false
            scoreRepository.updateWallet { w ->
                if (w.strikeCoins >= price) {
                    purchased = true
                    w.copy(strikeCoins = w.strikeCoins - price)
                } else w
            }
            if (purchased) {
                scoreRepository.grantCosmetic(key)
                settingsRepository.setSelectedLaneTheme(theme)
                _matchConfig.update { it.copy(laneTheme = theme) }
                if (settings.value.soundEnabled) soundEngine.playCoinEarned()
            }
        }
    }

    fun buyPinThemeWithCoins(theme: PinSetTheme) {
        val key = CosmeticCatalog.pinCoinKey(theme)
        val price = CosmeticCatalog.pinCoinPrice(theme)
        if (isPinUnlocked(theme) || wallet.value.strikeCoins < price) return
        viewModelScope.launch {
            var purchased = false
            scoreRepository.updateWallet { w ->
                if (w.strikeCoins >= price) {
                    purchased = true
                    w.copy(strikeCoins = w.strikeCoins - price)
                } else w
            }
            if (purchased) {
                scoreRepository.grantCosmetic(key)
                settingsRepository.setSelectedPinSetTheme(theme)
                _matchConfig.update { it.copy(pinSetTheme = theme) }
                if (settings.value.soundEnabled) soundEngine.playCoinEarned()
            }
        }
    }

    fun openMysteryGift(boardId: String, useCoinsFallback: Boolean = false) {
        val board = CosmeticCatalog.boardById(boardId) ?: return
        val currentWallet = wallet.value
        val alreadyOnBoard = currentWallet.boardUnlockedItems[boardId].orEmpty()
        val hasTokens = currentWallet.giftTokens >= board.tokenCost
        val canPayCoins = useCoinsFallback && currentWallet.strikeCoins >= board.coinFallbackCost
        if (!hasTokens && !canPayCoins) return

        val reveal = RewardCalculator.pickNextBoardGift(board, alreadyOnBoard) ?: return
        val wasAlreadyOwnedInShop = currentWallet.owns(reveal.item.id)
        val duplicateBonus = if (wasAlreadyOwnedInShop) (reveal.item.coinPrice / 2).coerceAtLeast(35) else 0

        viewModelScope.launch {
            var paid = false
            scoreRepository.updateWallet { w ->
                when {
                    !useCoinsFallback && w.giftTokens >= board.tokenCost -> {
                        paid = true
                        w.copy(
                            giftTokens = w.giftTokens - board.tokenCost,
                            strikeCoins = w.strikeCoins + duplicateBonus
                        )
                    }
                    useCoinsFallback && w.strikeCoins >= board.coinFallbackCost -> {
                        paid = true
                        w.copy(
                            strikeCoins = w.strikeCoins - board.coinFallbackCost + duplicateBonus
                        )
                    }
                    else -> w
                }
            }
            if (paid) {
                scoreRepository.recordGiftBoardUnlock(boardId, reveal.item.id)
                reveal.grandPrizeUnlocked?.let { gp ->
                    scoreRepository.grantCosmetic(gp.id)
                }
                _lastGiftReveal.value = reveal.copy(bonusDuplicateCoins = duplicateBonus)
                if (settings.value.soundEnabled) soundEngine.playGiftReveal()
                if (settings.value.hapticsEnabled) triggerHaptic(65L)
            }
        }
    }

    fun dismissGiftReveal() {
        _lastGiftReveal.value = null
    }

    fun equipCosmetic(itemId: String) {
        val item = CosmeticCatalog.byId(itemId) ?: return
        if (!wallet.value.owns(itemId)) return
        val current = bowlerLoadout.value
        val next = when (item.category) {
            CosmeticCategory.HAT -> current.copy(hatId = item.id)
            CosmeticCategory.COSTUME -> current.copy(costumeId = item.id)
            CosmeticCategory.EYEWEAR -> current.copy(eyewearId = item.id)
            CosmeticCategory.TITLE -> current.copy(titleId = item.id)
        }
        updatePlayerLoadout(1, next)
    }

    fun setSkinTone(index: Int) {
        val next = bowlerLoadout.value.copy(skinToneIndex = index.coerceIn(0, CosmeticCatalog.skinTones.lastIndex))
        updatePlayerLoadout(1, next)
    }

    fun setHairColor(index: Int) {
        val next = bowlerLoadout.value.copy(hairColorIndex = index.coerceIn(0, CosmeticCatalog.hairColors.lastIndex))
        updatePlayerLoadout(1, next)
    }

    fun updatePlayerLoadout(playerId: Int, loadout: BowlerLoadout) {
        _setupDrafts.update { list ->
            list.map { draft ->
                if (draft.id == playerId && !draft.isAi) draft.copy(loadout = loadout) else draft
            }
        }
        viewModelScope.launch {
            if (playerId == 1) {
                settingsRepository.saveBowlerLoadout(loadout)
            }
            val existing = scoreRepository.getBowlerProfile(playerId)
                ?: defaultProfileEntityForSlot(playerId)
            scoreRepository.saveBowlerProfile(
                existing.copy(
                    hatId = loadout.hatId,
                    costumeId = loadout.costumeId,
                    eyewearId = loadout.eyewearId,
                    titleId = loadout.titleId,
                    skinToneIndex = loadout.skinToneIndex,
                    hairColorIndex = loadout.hairColorIndex
                )
            )
        }
    }

    fun playCountdownTickSound(isFinalThree: Boolean) {
        if (settings.value.soundEnabled) {
            soundEngine.playCountdownTick(isFinalThree)
        }
    }

    fun selectCalibrationSlot(slotId: Int) {
        _calibrationTargetSlot.value = slotId.coerceIn(1, 6)
    }

    fun saveBodyCalibration(calibration: BodyCalibration) {
        savePlayerCalibration(_calibrationTargetSlot.value, calibration, announce = true)
    }

    fun savePlayerCalibration(
        slotId: Int,
        calibration: BodyCalibration,
        announce: Boolean = true
    ) {
        val targetSlot = slotId.coerceIn(1, 6)
        viewModelScope.launch {
            if (targetSlot == 1) {
                settingsRepository.saveCalibration(calibration)
            }
            val existing = scoreRepository.getBowlerProfile(targetSlot) ?: defaultProfileEntityForSlot(targetSlot)
            scoreRepository.saveBowlerProfile(
                existing.copy(
                    handednessName = calibration.dominantHand.name,
                    poseSignatureJson = ScorecardSerializer.encodeBodyCalibration(calibration)
                )
            )
        }
        if (announce) {
            if (settings.value.soundEnabled) soundEngine.playCalibrationSuccess()
            if (settings.value.hapticsEnabled) triggerHaptic(55L)
        }

        _setupDrafts.update { list ->
            list.map { d ->
                if (d.id == targetSlot && !d.isAi) {
                    d.copy(handedness = calibration.dominantHand, calibration = calibration)
                } else d
            }
        }
        _gameState.update { state ->
            val updatedPlayers = state.players.map { p ->
                if (p.id == targetSlot && !p.isAi) {
                    p.copy(handedness = calibration.dominantHand, calibration = calibration)
                } else p
            }
            val activeMatchesSlot = state.activePlayer?.id == targetSlot
            state.copy(
                players = updatedPlayers,
                motion = if (activeMatchesSlot) {
                    state.motion.copy(
                        identityStatus = PlayerIdentityStatus.MATCHED,
                        isWrongPlayerBlocked = false,
                        recognizedPlayerName = null,
                        memorizeProgress = 1f
                    )
                } else state.motion
            )
        }
        if (targetSlot == _gameState.value.activePlayer?.id) {
            consecutiveMismatchFrames = 0
        }
    }

    fun clearBodyCalibration() {
        clearPlayerCalibration(_calibrationTargetSlot.value)
    }

    fun clearPlayerCalibration(slotId: Int) {
        val targetSlot = slotId.coerceIn(1, 6)
        viewModelScope.launch {
            if (targetSlot == 1) {
                settingsRepository.clearCalibration()
            }
            val existing = scoreRepository.getBowlerProfile(targetSlot)
            if (existing != null) {
                scoreRepository.saveBowlerProfile(existing.copy(poseSignatureJson = ""))
            }
        }
        _setupDrafts.update { list ->
            list.map { d ->
                if (d.id == targetSlot && !d.isAi) d.copy(calibration = BodyCalibration()) else d
            }
        }
        _gameState.update { state ->
            val updatedPlayers = state.players.map { p ->
                if (p.id == targetSlot && !p.isAi) p.copy(calibration = BodyCalibration()) else p
            }
            val activeMatchesSlot = state.activePlayer?.id == targetSlot
            state.copy(
                players = updatedPlayers,
                motion = if (activeMatchesSlot) {
                    state.motion.copy(
                        identityStatus = PlayerIdentityStatus.UNENROLLED,
                        isWrongPlayerBlocked = false,
                        recognizedPlayerName = null,
                        memorizeProgress = 0f
                    )
                } else state.motion
            )
        }
        if (targetSlot == _gameState.value.activePlayer?.id) {
            autoEnrollmentTracker.reset()
            consecutiveMismatchFrames = 0
            lastMemorizedToastPlayerId = -1
        }
    }

    fun rememorizeActivePlayer() {
        val active = _gameState.value.activePlayer ?: return
        if (active.isAi) return
        clearPlayerCalibration(active.id)
        showBannerToast("Stand steady in frame — scanning ${active.name}...")
    }

    fun clearHistory() {
        viewModelScope.launch { scoreRepository.clearAllHistory() }
    }

    fun seedDefaultPlayerName(displayName: String) {
        val trimmed = displayName.trim().substringBefore(" ").take(16)
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            val p1 = scoreRepository.getBowlerProfile(1)
            if (p1 != null && p1.name == "Player 1") {
                scoreRepository.saveBowlerProfile(p1.copy(name = trimmed))
            }
        }
        _setupDrafts.update { list ->
            list.mapIndexed { idx, draft ->
                if (idx == 0 && !draft.isAi && draft.name == "Player 1") {
                    draft.copy(name = trimmed)
                } else {
                    draft
                }
            }
        }
    }

    private fun BowlerProfileEntity.toSetupDraft(): PlayerSetupDraft {
        val unlockedBall = BallTheme.entries.firstOrNull { it.name == ballThemeName } ?: BallTheme.CORAL_SWIRL
        val resolvedAvatar = PlayerAvatar.entries.firstOrNull { it.name == avatarName } ?: PlayerAvatar.STRIKER
        val resolvedHand = Handedness.entries.firstOrNull { it.name == handednessName } ?: Handedness.RIGHT
        return PlayerSetupDraft(
            id = slotIndex,
            name = name,
            ballTheme = unlockedBall,
            avatar = resolvedAvatar,
            loadout = toLoadout(),
            handedness = resolvedHand,
            bumpersEnabled = bumpersEnabled,
            isAi = false,
            aiSkill = _matchConfig.value.difficulty.defaultAiSkill,
            profileStats = toStats(),
            calibration = toCalibration()
        )
    }

    private fun defaultDraftForSlot(slot: Int): PlayerSetupDraft {
        val balls = listOf(
            BallTheme.CORAL_SWIRL,
            BallTheme.AQUA_WAVE,
            BallTheme.SOLAR_GOLD,
            BallTheme.BERRY_POP,
            BallTheme.MINT_TURBO,
            BallTheme.CORAL_SWIRL
        )
        val avatars = listOf(
            PlayerAvatar.STRIKER,
            PlayerAvatar.BOLT,
            PlayerAvatar.WAVE,
            PlayerAvatar.MINT,
            PlayerAvatar.STAR,
            PlayerAvatar.CROWN
        )
        val idx = (slot - 1).coerceIn(0, 5)
        return PlayerSetupDraft(
            id = slot,
            name = "Player $slot",
            ballTheme = balls[idx],
            avatar = avatars[idx],
            loadout = CosmeticCatalog.presetLoadoutForPlayer(avatars[idx], isAi = false),
            handedness = Handedness.RIGHT,
            bumpersEnabled = _matchConfig.value.difficulty.defaultBumpers,
            isAi = false,
            aiSkill = _matchConfig.value.difficulty.defaultAiSkill
        )
    }

    private fun defaultProfileEntityForSlot(slot: Int): BowlerProfileEntity {
        val d = defaultDraftForSlot(slot)
        return BowlerProfileEntity(
            slotIndex = slot,
            name = d.name,
            ballThemeName = d.ballTheme.name,
            avatarName = d.avatar.name,
            handednessName = d.handedness.name,
            bumpersEnabled = d.bumpersEnabled,
            hatId = d.loadout.hatId,
            costumeId = d.loadout.costumeId,
            eyewearId = d.loadout.eyewearId,
            titleId = d.loadout.titleId,
            skinToneIndex = d.loadout.skinToneIndex,
            hairColorIndex = d.loadout.hairColorIndex
        )
    }

    private fun persistHumanProfileField(
        playerId: Int,
        transform: (BowlerProfileEntity) -> BowlerProfileEntity
    ) {
        if (playerId !in 1..6) return
        val draft = _setupDrafts.value.firstOrNull { it.id == playerId }
        if (draft?.isAi == true) return
        viewModelScope.launch {
            val current = scoreRepository.getBowlerProfile(playerId) ?: defaultProfileEntityForSlot(playerId)
            scoreRepository.saveBowlerProfile(transform(current))
        }
    }

    // ---- Match Setup, Presets, Independent Assist Toggles & Special Lanes ----

    fun isSpecialLaneUnlocked(lane: SpecialLaneDef, stars: Int = progression.value.totalStars): Boolean {
        return stars >= lane.tier.requiredStars
    }

    fun setGameMode(mode: GameMode) {
        _matchConfig.update { current ->
            val nextDifficulty = if (mode == GameMode.SPECIAL && current.difficulty == DifficultyLevel.EASY) {
                DifficultyLevel.NORMAL
            } else {
                current.difficulty
            }
            val nextTier = when (mode) {
                GameMode.SPECIAL -> if (current.obstacleTier == ObstacleTier.NONE) ObstacleTier.BEGINNER else current.obstacleTier
                GameMode.STANDARD, GameMode.QUICK_5, GameMode.PRACTICE -> ObstacleTier.NONE
                GameMode.KNOCKOUT -> ObstacleTier.BEGINNER
                GameMode.CHALLENGE -> current.selectedChallenge.specialLaneId?.let { ObstacleTier.BEGINNER } ?: ObstacleTier.NONE
            }
            current.copy(
                mode = mode,
                difficulty = nextDifficulty,
                assistConfig = if (nextDifficulty != current.difficulty) nextDifficulty.toDefaultAssistConfig() else current.assistConfig,
                obstacleTier = nextTier
            )
        }
        // Knockout requires 2-6 players
        if (mode == GameMode.KNOCKOUT && _setupDrafts.value.size < 2) {
            setPlayerCount(2)
        }
    }

    fun setDifficulty(difficulty: DifficultyLevel) {
        _matchConfig.update { current ->
            val allowedTier = when {
                current.mode != GameMode.SPECIAL -> current.obstacleTier
                difficulty == DifficultyLevel.EASY -> ObstacleTier.NONE
                difficulty == DifficultyLevel.NORMAL && current.obstacleTier == ObstacleTier.ADVANCED -> ObstacleTier.INTERMEDIATE
                else -> current.obstacleTier
            }
            val safeLaneId = if (allowedTier == ObstacleTier.NONE) {
                current.selectedSpecialLaneId
            } else {
                val lane = specialLanes.firstOrNull { it.id == current.selectedSpecialLaneId }
                if (lane == null || lane.tier.ordinal > difficulty.maxSpecialTier.ordinal) {
                    specialLanes.firstOrNull { it.tier == ObstacleTier.BEGINNER }?.id ?: "B1"
                } else {
                    current.selectedSpecialLaneId
                }
            }
            current.copy(
                difficulty = difficulty,
                assistConfig = difficulty.toDefaultAssistConfig(),
                obstacleTier = allowedTier,
                selectedSpecialLaneId = safeLaneId
            )
        }
        // Apply difficulty's default bumpers and AI level to drafts
        _setupDrafts.update { list ->
            list.map {
                it.copy(
                    bumpersEnabled = if (it.isAi) false else difficulty.defaultBumpers,
                    aiSkill = if (it.isAi) difficulty.defaultAiSkill else it.aiSkill
                )
            }
        }
    }

    fun setAimMagnetEnabled(enabled: Boolean) {
        _matchConfig.update { cfg ->
            val maxDeg = if (enabled && cfg.assistConfig.aimMagnetMaxDeg <= 0.01f) 0.8f else cfg.assistConfig.aimMagnetMaxDeg
            cfg.copy(assistConfig = cfg.assistConfig.copy(aimMagnetEnabled = enabled, aimMagnetMaxDeg = maxDeg))
        }
    }

    fun setReleaseForgivenessEnabled(enabled: Boolean) {
        _matchConfig.update { cfg ->
            cfg.copy(assistConfig = cfg.assistConfig.copy(releaseForgivenessEnabled = enabled))
        }
    }

    fun setTrackingGraceEnabled(enabled: Boolean) {
        _matchConfig.update { cfg ->
            cfg.copy(assistConfig = cfg.assistConfig.copy(trackingGraceEnabled = enabled))
        }
    }

    fun setSpinDampingEnabled(enabled: Boolean) {
        _matchConfig.update { cfg ->
            val scale = if (enabled && cfg.assistConfig.spinScale >= 0.99f) 0.8f else cfg.assistConfig.spinScale
            cfg.copy(assistConfig = cfg.assistConfig.copy(spinDampingEnabled = enabled, spinScale = scale))
        }
    }

    fun selectSpecialLane(laneId: String) {
        val lane = specialLanes.firstOrNull { it.id == laneId } ?: return
        if (!isSpecialLaneUnlocked(lane)) return
        _matchConfig.update { current ->
            val adjustedDiff = if (current.difficulty.maxSpecialTier.ordinal < lane.tier.ordinal) {
                if (lane.tier == ObstacleTier.ADVANCED) DifficultyLevel.HARD else DifficultyLevel.NORMAL
            } else {
                current.difficulty
            }
            current.copy(
                mode = GameMode.SPECIAL,
                difficulty = adjustedDiff,
                assistConfig = if (adjustedDiff != current.difficulty) adjustedDiff.toDefaultAssistConfig() else current.assistConfig,
                obstacleTier = lane.tier,
                selectedSpecialLaneId = lane.id
            )
        }
    }

    fun selectChallenge(challenge: ChallengeDef) {
        _matchConfig.update {
            it.copy(
                mode = GameMode.CHALLENGE,
                selectedChallenge = challenge
            )
        }
    }

    fun applyLobbyCheckedInPlayers(checkedIn: List<LobbyCheckedInPlayer>) {
        if (checkedIn.isEmpty()) return
        val clamped = checkedIn.take(6)
        viewModelScope.launch { settingsRepository.setLastPlayerCount(clamped.size) }
        val savedBySlot = savedBowlerProfiles.value.associateBy { it.slotIndex }
        _setupDrafts.update {
            clamped.mapIndexed { idx, entry ->
                val slot = idx + 1
                val saved = entry.matchedProfileSlot?.let { savedBySlot[it] }
                if (saved != null) {
                    saved.toSetupDraft().copy(
                        id = slot,
                        calibration = if (entry.calibration.hasBiometricSignature) entry.calibration else saved.toSetupDraft().calibration
                    )
                } else {
                    defaultDraftForSlot(slot).copy(
                        name = entry.name,
                        calibration = entry.calibration
                    )
                }
            }
        }
    }

    fun setPlayerCount(count: Int) {
        val minP = if (_matchConfig.value.mode == GameMode.KNOCKOUT) 2 else 1
        val clamped = count.coerceIn(minP, 6)
        viewModelScope.launch { settingsRepository.setLastPlayerCount(clamped) }
        val savedBySlot = savedBowlerProfiles.value.associateBy { it.slotIndex }
        _setupDrafts.update { current ->
            if (clamped <= current.size) {
                current.take(clamped)
            } else {
                val mutable = current.toMutableList()
                for (i in current.size until clamped) {
                    val slot = i + 1
                    val saved = savedBySlot[slot]
                    mutable.add(saved?.toSetupDraft() ?: defaultDraftForSlot(slot))
                }
                mutable
            }
        }
    }

    fun toggleSoloAiOpponent(skill: AiSkillLevel) {
        _setupDrafts.update { current ->
            val existingAi = current.indexOfFirst { it.isAi }
            if (existingAi >= 0 && current[existingAi].aiSkill == skill) {
                val minP = if (_matchConfig.value.mode == GameMode.KNOCKOUT) 2 else 1
                if (current.size > minP) current.filterIndexed { i, _ -> i != existingAi } else current
            } else if (existingAi >= 0) {
                current.mapIndexed { idx, draft ->
                    if (idx == existingAi) draft.copy(name = skill.label, aiSkill = skill) else draft
                }
            } else if (current.size < 6) {
                val nextId = (current.maxOfOrNull { it.id } ?: 0) + 1
                current + PlayerSetupDraft(
                    id = nextId,
                    name = skill.label,
                    ballTheme = BallTheme.AQUA_WAVE,
                    avatar = PlayerAvatar.ROBO,
                    loadout = CosmeticCatalog.presetLoadoutForPlayer(PlayerAvatar.ROBO, isAi = true),
                    handedness = Handedness.RIGHT,
                    bumpersEnabled = false,
                    isAi = true,
                    aiSkill = skill
                )
            } else {
                current
            }
        }
    }

    fun updatePlayerName(playerId: Int, name: String) {
        val cleaned = name.take(18)
        _setupDrafts.update { list ->
            list.map { if (it.id == playerId) it.copy(name = cleaned) else it }
        }
        persistHumanProfileField(playerId) { it.copy(name = cleaned.ifBlank { "Player $playerId" }) }
    }

    fun updatePlayerBallTheme(playerId: Int, theme: BallTheme) {
        if (!isBallUnlocked(theme)) return
        _setupDrafts.update { list ->
            list.map { if (it.id == playerId) it.copy(ballTheme = theme) else it }
        }
        persistHumanProfileField(playerId) { it.copy(ballThemeName = theme.name) }
    }

    fun updatePlayerAvatar(playerId: Int, avatar: PlayerAvatar) {
        _setupDrafts.update { list ->
            list.map { if (it.id == playerId) it.copy(avatar = avatar) else it }
        }
        persistHumanProfileField(playerId) { it.copy(avatarName = avatar.name) }
    }

    fun updatePlayerHandedness(playerId: Int, handedness: Handedness) {
        _setupDrafts.update { list ->
            list.map { if (it.id == playerId) it.copy(handedness = handedness) else it }
        }
        persistHumanProfileField(playerId) { it.copy(handednessName = handedness.name) }
    }

    fun updatePlayerBumpers(playerId: Int, enabled: Boolean) {
        _setupDrafts.update { list ->
            list.map { if (it.id == playerId) it.copy(bumpersEnabled = enabled) else it }
        }
        persistHumanProfileField(playerId) { it.copy(bumpersEnabled = enabled) }
    }

    fun updatePlayerAi(playerId: Int, isAi: Boolean, skill: AiSkillLevel = AiSkillLevel.NORMAL) {
        val saved = savedBowlerProfiles.value.firstOrNull { it.slotIndex == playerId }
        _setupDrafts.update { list ->
            list.map { draft ->
                if (draft.id == playerId) {
                    if (isAi) {
                        draft.copy(
                            isAi = true,
                            aiSkill = skill,
                            bumpersEnabled = false,
                            avatar = PlayerAvatar.ROBO,
                            loadout = CosmeticCatalog.presetLoadoutForPlayer(PlayerAvatar.ROBO, isAi = true),
                            name = skill.label
                        )
                    } else {
                        saved?.toSetupDraft() ?: draft.copy(
                            isAi = false,
                            aiSkill = skill,
                            avatar = PlayerAvatar.STRIKER,
                            name = if (draft.name.contains("Bot")) "Player ${draft.id}" else draft.name
                        )
                    }
                } else draft
            }
        }
    }

    // ---- Match Lifecycle ----

    fun startNewMatch(startInTouchMode: Boolean = false) {
        stopMatchLoop()
        gestureProcessor.resetForNextThrow()
        gestureProcessor.resetOverheadGesture()
        obstacleElapsedSec = 0f
        lastRollReplayFrames = emptyList()

        val cfg = settings.value
        val resolvedConfig = _matchConfig.value.copy(
            laneTheme = cfg.selectedLaneTheme,
            pinSetTheme = cfg.selectedPinSetTheme
        )
        _matchConfig.value = resolvedConfig

        val mode = resolvedConfig.mode
        val drafts = when (mode) {
            GameMode.PRACTICE, GameMode.CHALLENGE -> listOf(_setupDrafts.value.first().copy(isAi = false))
            GameMode.KNOCKOUT -> {
                if (_setupDrafts.value.size < 2) setPlayerCount(2)
                _setupDrafts.value
            }
            else -> _setupDrafts.value
        }

        val frameCount = when (mode) {
            GameMode.CHALLENGE -> resolvedConfig.selectedChallenge.frameCount
            GameMode.KNOCKOUT -> ((drafts.size - 1).coerceAtLeast(1) * 3)
            else -> mode.frameCount
        }

        val activeLaneDef: SpecialLaneDef? = when (mode) {
            GameMode.SPECIAL -> specialLanes.firstOrNull { it.id == resolvedConfig.selectedSpecialLaneId }
                ?: specialLanes.firstOrNull()
            GameMode.CHALLENGE -> resolvedConfig.selectedChallenge.specialLaneId?.let { id ->
                specialLanes.firstOrNull { it.id == id }
            }
            GameMode.KNOCKOUT -> null // Round 1 starts on Standard lane, Round 2 alternates to Special lane
            else -> null
        }

        val players = drafts.mapIndexed { idx, draft ->
            val startBumpers = when {
                draft.isAi -> false
                mode == GameMode.CHALLENGE && !resolvedConfig.selectedChallenge.allowBumpers -> false
                else -> draft.bumpersEnabled
            }
            val resolvedLoadout = if (draft.isAi) {
                CosmeticCatalog.presetLoadoutForPlayer(draft.avatar, isAi = true)
            } else {
                draft.loadout
            }
            val resolvedCal = when {
                draft.isAi -> BodyCalibration()
                draft.calibration.hasBiometricSignature -> draft.calibration
                draft.id == 1 && cfg.calibration.isCalibrated -> cfg.calibration
                else -> draft.calibration
            }
            PlayerMatchState(
                id = draft.id,
                name = draft.name.trim().ifEmpty { "Player ${idx + 1}" },
                ballTheme = draft.ballTheme,
                avatar = draft.avatar,
                loadout = resolvedLoadout,
                handedness = draft.handedness,
                bumpersEnabled = startBumpers,
                usedBumpersInMatch = startBumpers,
                isAi = draft.isAi,
                aiSkill = draft.aiSkill,
                frames = (1..frameCount).map { FrameScore(it) },
                calibration = resolvedCal
            )
        }
        autoEnrollmentTracker.reset()
        consecutiveMismatchFrames = 0
        lastEvaluatedPlayerId = -1
        lastMemorizedToastPlayerId = -1

        val initialObstacles = activeLaneDef?.obstacles ?: emptyList()
        val firstIsAi = players.firstOrNull()?.isAi == true
        val initialChallengeStatus = if (mode == GameMode.CHALLENGE) {
            buildChallengeStatusText(resolvedConfig.selectedChallenge, players.first())
        } else null

        val shouldPreviewLane = initialObstacles.isNotEmpty()
        val startPhase = when {
            !startInTouchMode && !firstIsAi -> MatchPhase.READY_CHECK
            shouldPreviewLane -> MatchPhase.LANE_PREVIEW
            else -> MatchPhase.ACTIVE_TURN
        }

        _gameState.value = BowlingUiState(
            matchPhase = startPhase,
            matchConfig = resolvedConfig,
            players = players,
            activePlayerIndex = 0,
            currentFrameIndex = 0,
            ballInFrame = 1,
            practiceRollsCount = 0,
            selectedSpareDrill = SpareDrillPreset.FULL_RACK,
            activeSpecialLane = activeLaneDef,
            lanePreviewCountdownSec = if (startPhase == MatchPhase.LANE_PREVIEW) 3 else 0,
            lastThrowTrail = emptyList(),
            knockoutRound = 1,
            knockoutEliminatedBanner = null,
            challengeStatusText = initialChallengeStatus,
            challengeCompleted = false,
            ball = BallState(),
            pins = BowlingPhysicsEngine.createFreshPinRack(),
            obstacles = initialObstacles,
            motion = _gameState.value.motion.copy(isTouchFallback = startInTouchMode),
            celebration = null,
            achievementToast = null,
            confetti = emptyList(),
            readyCountdownSec = 0,
            isReadyCountdownActive = false,
            isAiThinking = false,
            cameraFollowProgress = 0f,
            isPinDeckCloseUp = false,
            hasLastReplay = false,
            replayProgress = 0f,
            isPaused = false,
            matchSaved = false
        )

        startObstacleLoopIfNeeded()

        when (startPhase) {
            MatchPhase.LANE_PREVIEW -> startThreeSecondLanePreview()
            MatchPhase.ACTIVE_TURN -> if (firstIsAi) scheduleAiThrowIfActive()
            MatchPhase.READY_CHECK -> {
                if (cfg.cameraLens == CameraLensOption.BACK && cfg.backCameraCountdownEnabled) {
                    startBackCameraCountdown(10)
                }
            }
            else -> {}
        }
    }

    /**
     * UX rule: preview special lane obstacles for 3 seconds before play,
     * then enter ACTIVE_TURN where the player can wait as long as needed to time their throw.
     */
    private fun startThreeSecondLanePreview() {
        lanePreviewJob?.cancel()
        lanePreviewJob = viewModelScope.launch {
            _gameState.update { it.copy(matchPhase = MatchPhase.LANE_PREVIEW, lanePreviewCountdownSec = 3) }
            for (sec in 3 downTo 1) {
                while (_gameState.value.isPaused) delay(80L)
                if (_gameState.value.matchPhase != MatchPhase.LANE_PREVIEW) return@launch
                _gameState.update { it.copy(lanePreviewCountdownSec = sec) }
                if (settings.value.soundEnabled) soundEngine.playCountdownTick(finalThree = sec == 1)
                delay(1000L)
            }
            if (_gameState.value.matchPhase == MatchPhase.LANE_PREVIEW) {
                gestureProcessor.resetForNextThrow()
                _gameState.update {
                    it.copy(
                        matchPhase = MatchPhase.ACTIVE_TURN,
                        lanePreviewCountdownSec = 0
                    )
                }
                scheduleAiThrowIfActive()
            }
        }
    }

    fun skipLanePreview() {
        lanePreviewJob?.cancel()
        if (_gameState.value.matchPhase == MatchPhase.LANE_PREVIEW) {
            gestureProcessor.resetForNextThrow()
            _gameState.update { it.copy(matchPhase = MatchPhase.ACTIVE_TURN, lanePreviewCountdownSec = 0) }
            scheduleAiThrowIfActive()
        }
    }

    fun startBackCameraCountdown(seconds: Int = 10) {
        readyCountdownJob?.cancel()
        readyCountdownJob = viewModelScope.launch {
            _gameState.update { it.copy(isReadyCountdownActive = true, readyCountdownSec = seconds) }
            for (sec in seconds downTo 1) {
                while (_gameState.value.isPaused) delay(80L)
                if (_gameState.value.matchPhase != MatchPhase.READY_CHECK) {
                    _gameState.update { it.copy(isReadyCountdownActive = false, readyCountdownSec = 0) }
                    return@launch
                }
                _gameState.update { it.copy(readyCountdownSec = sec, isReadyCountdownActive = true) }
                if (settings.value.soundEnabled) soundEngine.playCountdownTick(finalThree = sec <= 3)
                if (settings.value.hapticsEnabled && sec <= 3) triggerHaptic(20L)
                delay(1000L)
            }
            while (_gameState.value.isPaused) delay(80L)
            _gameState.update { it.copy(isReadyCountdownActive = false, readyCountdownSec = 0) }
            if (_gameState.value.matchPhase == MatchPhase.READY_CHECK) {
                confirmReadyAndBegin()
            }
        }
    }

    fun cancelBackCameraCountdown() {
        readyCountdownJob?.cancel()
        _gameState.update { it.copy(isReadyCountdownActive = false, readyCountdownSec = 0) }
    }

    fun rematch() {
        val wasTouch = _gameState.value.motion.isTouchFallback
        startNewMatch(startInTouchMode = wasTouch)
        if (!wasTouch && _gameState.value.matchPhase == MatchPhase.READY_CHECK) {
            confirmReadyAndBegin()
        }
    }

    fun confirmReadyAndBegin() {
        readyCountdownJob?.cancel()
        val current = _gameState.value
        if (current.matchPhase != MatchPhase.READY_CHECK) return
        if (settings.value.soundEnabled) soundEngine.playReadyLock()
        gestureProcessor.resetForNextThrow()
        gestureProcessor.resetOverheadGesture()
        if (current.obstacles.isNotEmpty()) {
            _gameState.update {
                it.copy(
                    isReadyCountdownActive = false,
                    readyCountdownSec = 0,
                    motion = it.motion.copy(overheadHoldProgress = 0f)
                )
            }
            startThreeSecondLanePreview()
        } else {
            _gameState.update {
                it.copy(
                    matchPhase = MatchPhase.ACTIVE_TURN,
                    isReadyCountdownActive = false,
                    readyCountdownSec = 0,
                    motion = it.motion.copy(overheadHoldProgress = 0f)
                )
            }
            scheduleAiThrowIfActive()
        }
    }

    fun selectSpareDrill(preset: SpareDrillPreset) {
        if (_gameState.value.matchConfig.mode != GameMode.PRACTICE) return
        if (_gameState.value.matchPhase == MatchPhase.ROLLING || _gameState.value.matchPhase == MatchPhase.REPLAYING) return
        gestureProcessor.resetForNextThrow()
        _gameState.update {
            it.copy(
                selectedSpareDrill = preset,
                pins = BowlingPhysicsEngine.createFreshPinRack(preset),
                ball = BallState(x = it.motion.aimOffsetMeters, z = 0f),
                ballInFrame = 1,
                cameraFollowProgress = 0f,
                isPinDeckCloseUp = false
            )
        }
    }

    fun resetPracticePins() {
        if (_gameState.value.matchConfig.mode != GameMode.PRACTICE) return
        if (_gameState.value.matchPhase == MatchPhase.ROLLING || _gameState.value.matchPhase == MatchPhase.REPLAYING) return
        gestureProcessor.resetForNextThrow()
        val drill = _gameState.value.selectedSpareDrill
        _gameState.update {
            it.copy(
                pins = BowlingPhysicsEngine.createFreshPinRack(drill),
                ball = BallState(x = it.motion.aimOffsetMeters, z = 0f),
                ballInFrame = 1,
                cameraFollowProgress = 0f,
                isPinDeckCloseUp = false
            )
        }
    }

    fun toggleTouchFallback(forceTouch: Boolean? = null) {
        readyCountdownJob?.cancel()
        val current = _gameState.value
        val nextTouch = forceTouch ?: !current.motion.isTouchFallback
        val leavingReady = nextTouch && current.matchPhase == MatchPhase.READY_CHECK
        val startPreview = leavingReady && current.obstacles.isNotEmpty()
        _gameState.update { state ->
            val nextPhase = when {
                startPreview -> MatchPhase.LANE_PREVIEW
                leavingReady -> MatchPhase.ACTIVE_TURN
                else -> state.matchPhase
            }
            state.copy(
                matchPhase = nextPhase,
                isReadyCountdownActive = false,
                readyCountdownSec = 0,
                motion = state.motion.copy(isTouchFallback = nextTouch)
            )
        }
        if (startPreview) {
            startThreeSecondLanePreview()
        }
    }

    fun togglePause(paused: Boolean? = null) {
        _gameState.update { it.copy(isPaused = paused ?: !it.isPaused) }
    }

    fun toggleActivePlayerBumpers() {
        val currentState = _gameState.value
        if (currentState.matchConfig.mode == GameMode.CHALLENGE &&
            !currentState.matchConfig.selectedChallenge.allowBumpers
        ) {
            showBannerToast("Bumpers are locked OFF for ${currentState.matchConfig.selectedChallenge.title}")
            return
        }
        _gameState.update { state ->
            val activeIdx = state.activePlayerIndex
            val updated = state.players.mapIndexed { idx, p ->
                if (idx == activeIdx && !p.isAi) {
                    val nextOn = !p.bumpersEnabled
                    p.copy(
                        bumpersEnabled = nextOn,
                        usedBumpersInMatch = p.usedBumpersInMatch || nextOn
                    )
                } else p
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
        readyCountdownJob?.cancel()
        lanePreviewJob?.cancel()
        obstacleLoopJob?.cancel()
        aiTurnJob?.cancel()
        replayJob?.cancel()
        audioDirector.stopBallRoll()
        voiceAnnouncer.stop()
    }

    override fun onCleared() {
        stopMatchLoop()
        audioDirector.release()
        soundEngine.release()
        voiceAnnouncer.release()
        super.onCleared()
    }

    // ---- Deterministic obstacle animation while player previews or waits to throw ----

    private fun startObstacleLoopIfNeeded() {
        obstacleLoopJob?.cancel()
        if (_gameState.value.obstacles.isEmpty()) return

        obstacleLoopJob = viewModelScope.launch {
            val dt = 1f / 30f
            while (isActive) {
                val state = _gameState.value
                if (!state.isPaused && (state.matchPhase == MatchPhase.ACTIVE_TURN || state.matchPhase == MatchPhase.LANE_PREVIEW)) {
                    obstacleElapsedSec += dt
                    _obstacleAnimPhase.value = obstacleElapsedSec
                    val moved = BowlingPhysicsEngine.stepObstacles(state.obstacles, obstacleElapsedSec, dt)
                    _gameState.update { it.copy(obstacles = moved) }
                }
                delay(33L)
            }
        }
    }

    // ---- AI Opponent Turn (Gaussian noise through identical physics) ----

    private fun scheduleAiThrowIfActive() {
        aiTurnJob?.cancel()
        val state = _gameState.value
        val active = state.activePlayer ?: return
        if (!active.isAi || state.matchPhase != MatchPhase.ACTIVE_TURN) return

        aiTurnJob = viewModelScope.launch {
            _gameState.update { it.copy(isAiThinking = true) }
            delay(900L)
            while (_gameState.value.isPaused) delay(100L)
            val current = _gameState.value
            val bot = current.activePlayer ?: return@launch
            if (!bot.isAi || current.matchPhase != MatchPhase.ACTIVE_TURN) {
                _gameState.update { it.copy(isAiThinking = false) }
                return@launch
            }
            val impulse = AiBowlerEngine.computeThrow(
                skill = bot.aiSkill,
                standingPins = current.pins,
                obstacles = current.obstacles,
                elapsedSec = obstacleElapsedSec
            )
            _gameState.update {
                it.copy(
                    motion = it.motion.copy(
                        aimOffsetMeters = impulse.aimOffsetMeters,
                        spinPreview = impulse.spinNormalized,
                        lastSpeedMps = impulse.speedMps,
                        lastLungeBoostPercent = impulse.lungeBoostPercent
                    ),
                    ball = it.ball.copy(x = impulse.aimOffsetMeters, z = 0f)
                )
            }
            delay(420L)
            _gameState.update { it.copy(isAiThinking = false) }
            launchRoll(impulse)
        }
    }

    // ---- Pose & Touch Input ----

    fun onPoseDetected(pose: PoseSnapshot?) {
        val state = _gameState.value
        val cfg = settings.value
        val activePlayer = state.activePlayer
        val activeHand = activePlayer?.handedness ?: Handedness.RIGHT
        val isHumanTurn = activePlayer?.isAi != true
        val canThrow = isHumanTurn && !state.isPaused && state.matchPhase == MatchPhase.ACTIVE_TURN && !state.motion.isTouchFallback
        val allowOverhead = !state.isPaused && (
            state.matchPhase == MatchPhase.READY_CHECK || state.matchPhase == MatchPhase.MATCH_COMPLETE
            )

        // Per-player recognition & automatic stance memorization for Players 1..6
        var identityStatus = PlayerIdentityStatus.MATCHED
        var identityConfidence = 1f
        var recognizedPlayerName: String? = null
        var isWrongPlayerBlocked = false
        var memorizeProgress = 0f

        if (activePlayer != null && !activePlayer.isAi && !state.motion.isTouchFallback) {
            if (lastEvaluatedPlayerId != activePlayer.id) {
                autoEnrollmentTracker.reset()
                consecutiveMismatchFrames = 0
                lastEvaluatedPlayerId = activePlayer.id
            }

            val inActiveSwingOrRelease = state.motion.phase == TrackingPhase.BACKSWING ||
                state.motion.phase == TrackingPhase.RELEASED

            val eval = PlayerBiometricMatcher.evaluateIdentity(
                pose = pose,
                activePlayer = activePlayer,
                allHumanPlayers = state.players.filter { !it.isAi },
                isTouchFallback = state.motion.isTouchFallback
            )

            if (eval.isWrongPlayerBlocked && !inActiveSwingOrRelease) {
                consecutiveMismatchFrames++
            } else if (!eval.isWrongPlayerBlocked) {
                consecutiveMismatchFrames = 0
            }

            val mismatchConfirmed = (consecutiveMismatchFrames >= 3 || (eval.isWrongPlayerBlocked && state.motion.isWrongPlayerBlocked)) &&
                !inActiveSwingOrRelease

            if (mismatchConfirmed) {
                identityStatus = PlayerIdentityStatus.MISMATCH
                identityConfidence = eval.confidence
                recognizedPlayerName = eval.recognizedPlayerName
                isWrongPlayerBlocked = true
                autoEnrollmentTracker.reset()
            } else if (!activePlayer.calibration.hasBiometricSignature) {
                if (pose != null &&
                    eval.sample != null &&
                    (state.matchPhase == MatchPhase.READY_CHECK || state.matchPhase == MatchPhase.ACTIVE_TURN)
                ) {
                    val (progress, capturedCal) = autoEnrollmentTracker.addSample(
                        sample = eval.sample,
                        dominantHand = activePlayer.handedness
                    )
                    if (capturedCal != null) {
                        identityStatus = PlayerIdentityStatus.MATCHED
                        identityConfidence = 1f
                        memorizeProgress = 1f
                        savePlayerCalibration(activePlayer.id, capturedCal, announce = true)
                        if (lastMemorizedToastPlayerId != activePlayer.id) {
                            lastMemorizedToastPlayerId = activePlayer.id
                            showBannerToast("Memorized ${activePlayer.name}'s profile!")
                        }
                    } else {
                        identityStatus = if (progress > 0.05f) PlayerIdentityStatus.MEMORIZING else PlayerIdentityStatus.UNENROLLED
                        memorizeProgress = progress
                    }
                } else {
                    identityStatus = PlayerIdentityStatus.UNENROLLED
                    identityConfidence = 0f
                }
            } else {
                identityStatus = PlayerIdentityStatus.MATCHED
                identityConfidence = eval.confidence
                memorizeProgress = 1f
            }
        }

        val effectiveSwingSensitivity = cfg.swingSensitivity * state.matchConfig.difficulty.trackingToleranceMultiplier
        val activeCalibration = if (activePlayer != null && activePlayer.calibration.isCalibrated) {
            activePlayer.calibration
        } else {
            cfg.calibration
        }

        val isMatchComplete = state.matchPhase == MatchPhase.MATCH_COMPLETE
        val allowPostGameOrReady = !isWrongPlayerBlocked || isMatchComplete
        val result = gestureProcessor.processFrame(
            pose = pose,
            handedness = activeHand,
            swingSensitivity = effectiveSwingSensitivity,
            spinSensitivity = cfg.spinSensitivity,
            deadZoneRatio = cfg.deadZoneRatio,
            requireReadyPose = cfg.requireReadyPose,
            lungeBoostEnabled = cfg.lungeBoostEnabled,
            calibration = activeCalibration,
            canThrow = canThrow,
            allowOverheadAction = allowOverhead,
            handsFreeMode = cfg.handsFreeMode,
            isTouchFallback = state.motion.isTouchFallback,
            assistConfig = state.matchConfig.assistConfig,
            allowTrackingAndThrow = allowPostGameOrReady,
            allowExitHomeGesture = isMatchComplete
        )

        if (result.readyPoseJustLocked && !isWrongPlayerBlocked) {
            if (cfg.soundEnabled) soundEngine.playReadyLock()
            if (cfg.hapticsEnabled) triggerHaptic(18L)
        }

        val finalFramingHint = when {
            isWrongPlayerBlocked && recognizedPlayerName != null ->
                "Looks like $recognizedPlayerName! Waiting for ${activePlayer?.name ?: "bowler"}"
            isWrongPlayerBlocked ->
                "Wrong bowler in frame — waiting for ${activePlayer?.name ?: "active player"}"
            identityStatus == PlayerIdentityStatus.MEMORIZING ->
                "Memorizing ${activePlayer?.name ?: "player"} (${(memorizeProgress * 100).toInt()}%) — hold steady..."
            else -> result.motionState.framingHint
        }

        _gameState.update { current ->
            val updatedBall = if (isHumanTurn && current.matchPhase == MatchPhase.ACTIVE_TURN && !current.ball.isRolling && !isWrongPlayerBlocked) {
                current.ball.copy(x = result.motionState.aimOffsetMeters, z = 0f)
            } else {
                current.ball
            }
            current.copy(
                motion = result.motionState.copy(
                    framingHint = finalFramingHint,
                    lastSpeedMps = if (result.releasedThrow != null) result.releasedThrow.speedMps else current.motion.lastSpeedMps,
                    lastLungeBoostPercent = if (result.releasedThrow != null) {
                        result.releasedThrow.lungeBoostPercent
                    } else {
                        current.motion.lastLungeBoostPercent
                    },
                    identityStatus = identityStatus,
                    identityConfidence = identityConfidence,
                    recognizedPlayerName = recognizedPlayerName,
                    isWrongPlayerBlocked = isWrongPlayerBlocked,
                    memorizeProgress = memorizeProgress
                ),
                ball = updatedBall
            )
        }

        if (result.exitHomeConfirmed && isMatchComplete) {
            _exitHomeEvents.tryEmit(Unit)
        } else if (result.overheadConfirmed && allowPostGameOrReady) {
            when (state.matchPhase) {
                MatchPhase.READY_CHECK -> confirmReadyAndBegin()
                MatchPhase.MATCH_COMPLETE -> rematch()
                else -> {}
            }
        } else if (result.releasedThrow != null && canThrow && !isWrongPlayerBlocked) {
            launchRoll(result.releasedThrow)
        }
    }

    fun onTouchPreviewDrag(aimOffsetMeters: Float, spinPreview: Float, chargePower: Float) {
        val state = _gameState.value
        if (state.isPaused || state.matchPhase != MatchPhase.ACTIVE_TURN || state.activePlayer?.isAi == true) return
        val maxAim = BowlingPhysicsEngine.BUMPER_RAIL_X * 0.96f
        val clampedAim = aimOffsetMeters.coerceIn(-maxAim, maxAim)
        val spinScale = state.matchConfig.assistConfig.effectiveSpinScale
        val clampedSpin = (spinPreview * spinScale).coerceIn(-1f, 1f)
        _gameState.update {
            it.copy(
                motion = it.motion.copy(
                    aimOffsetMeters = clampedAim,
                    spinPreview = clampedSpin,
                    chargePower = chargePower.coerceIn(0f, 1f)
                ),
                ball = it.ball.copy(x = clampedAim, z = 0f)
            )
        }
    }

    fun onTouchLaunch(impulse: ThrowImpulse) {
        val state = _gameState.value
        if (state.isPaused || state.matchPhase != MatchPhase.ACTIVE_TURN || state.activePlayer?.isAi == true) return
        val spinScale = state.matchConfig.assistConfig.effectiveSpinScale
        val dampedImpulse = impulse.copy(
            spinNormalized = (impulse.spinNormalized * spinScale).coerceIn(-1f, 1f)
        )
        _gameState.update {
            it.copy(
                motion = it.motion.copy(
                    aimOffsetMeters = dampedImpulse.aimOffsetMeters,
                    spinPreview = dampedImpulse.spinNormalized,
                    chargePower = 0f,
                    lastSpeedMps = dampedImpulse.speedMps,
                    lastLungeBoostPercent = 0
                )
            )
        }
        launchRoll(dampedImpulse)
    }

    // ---- Physics Roll + Pin-Deck Camera Cut at z=16m + Ghost Trail + Replay ----

    private fun launchRoll(impulse: ThrowImpulse) {
        physicsJob?.cancel()
        replayJob?.cancel()
        val stateBefore = _gameState.value
        val activePlayer = stateBefore.activePlayer
        val bumpers = activePlayer?.bumpersEnabled ?: false
        val aimMagnetDeg = if (activePlayer?.isAi == true) {
            0f
        } else {
            stateBefore.matchConfig.assistConfig.effectiveAimMagnetDeg
        }

        val launchedBall = BowlingPhysicsEngine.launchBall(
            impulse = impulse,
            aimMagnetMaxDeg = aimMagnetDeg,
            bumpersEnabled = bumpers,
            standingPins = stateBefore.pins
        )
        val cfg = settings.value
        lastRollHadLungeBoost = impulse.lungeBoostPercent > 0

        if (cfg.soundEnabled) {
            if (lastRollHadLungeBoost) {
                soundEngine.playPowerBoost()
                if (cfg.voiceAnnouncerEnabled) voiceAnnouncer.announceSlideBoost()
            }
            soundEngine.playRollRelease()
        }
        if (cfg.hapticsEnabled) {
            triggerHaptic(if (lastRollHadLungeBoost) 54L else 32L)
        }

        val standingBeforeRoll = stateBefore.pins.count { it.isStanding }
        val recordedFrames = ArrayList<ReplayFrame>(110)

        _gameState.update {
            it.copy(
                matchPhase = MatchPhase.ROLLING,
                ball = launchedBall,
                celebration = null,
                cameraFollowProgress = 0f,
                isPinDeckCloseUp = false
            )
        }

        physicsJob = viewModelScope.launch {
            var settleTimer = 0f
            var hitAudioCooldown = 0f
            var frameTick = 0
            val dt = 1f / 60f

            audioDirector.startBallRoll(launchedBall.vz, inGutter = false)
            try {
                while (isActive) {
                    val current = _gameState.value
                    if (current.isPaused) {
                        audioDirector.stopBallRoll()
                        delay(50L)
                        continue
                    }
                    obstacleElapsedSec += dt
                    _obstacleAnimPhase.value = obstacleElapsedSec
                    val curBumpers = current.activePlayer?.bumpersEnabled ?: false
                    val pinMassKg = current.matchConfig.difficulty.pinMassKg

                    val step = BowlingPhysicsEngine.step(
                        ball = current.ball,
                        pins = current.pins,
                        bumpersEnabled = curBumpers,
                        dt = dt,
                        settleTimerSec = settleTimer,
                        obstacles = current.obstacles,
                        pinMassKg = pinMassKg,
                        elapsedSec = obstacleElapsedSec
                    )

                    if (frameTick % 2 == 0 && recordedFrames.size < 130) {
                        recordedFrames.add(ReplayFrame(step.ball, step.pins, step.obstacles))
                    }
                    frameTick++

                    if (step.ball.z >= BowlingPhysicsEngine.PIT_Z - 0.12f) {
                        settleTimer += dt
                        audioDirector.stopBallRoll()
                    } else {
                        audioDirector.updateBallRoll(step.ball.vz, step.ball.inGutter)
                    }
                    if (hitAudioCooldown > 0f) hitAudioCooldown -= dt

                    var shake = (current.cameraShake - dt * 3.5f).coerceAtLeast(0f)

                    if (step.events.boostTriggered) {
                        if (settings.value.soundEnabled) soundEngine.playPowerBoost()
                        if (settings.value.hapticsEnabled) triggerHaptic(32L)
                        shake = maxOf(shake, 0.25f)
                    }
                    if (step.events.bumperBounce || step.events.obstacleHit) {
                        if (settings.value.soundEnabled) soundEngine.playBumperBoing()
                        if (settings.value.hapticsEnabled) triggerHaptic(24L)
                        shake = maxOf(shake, if (step.events.obstacleHit) 0.42f else 0.25f)
                    }
                    if (step.events.droppedInGutter && settings.value.soundEnabled) {
                        soundEngine.playGutterWhomp()
                    }
                    if (step.events.newPinHits > 0) {
                        shake = maxOf(shake, (step.events.newPinHits * 0.16f).coerceIn(0.2f, 0.85f))
                        if (hitAudioCooldown <= 0f) {
                            if (settings.value.soundEnabled) soundEngine.playPinCrash(step.events.newPinHits + 2)
                            if (settings.value.hapticsEnabled) triggerHaptic(45L)
                            hitAudioCooldown = 0.14f
                        }
                    }

                    // Follow cam behind ball, cutting cleanly to pin-deck close-up at z = 16 m
                    val pinDeckCut = step.ball.z >= BowlingPhysicsEngine.PIN_DECK_CUT_Z
                    val progress = (step.ball.z / BowlingPhysicsEngine.HEAD_PIN_Z).coerceIn(0f, 1f)
                    val updatedConfetti = stepConfetti(current.confetti, dt)

                    _gameState.update {
                        it.copy(
                            ball = step.ball,
                            pins = step.pins,
                            obstacles = step.obstacles,
                            cameraShake = shake,
                            cameraFollowProgress = progress,
                            isPinDeckCloseUp = pinDeckCut,
                            confetti = updatedConfetti
                        )
                    }

                    if (step.events.rollFinished) {
                        audioDirector.stopBallRoll()
                        lastRollReplayFrames = recordedFrames
                        _gameState.update {
                            it.copy(
                                hasLastReplay = recordedFrames.size >= 8,
                                lastThrowTrail = step.ball.trail
                            )
                        }
                        val standingAfter = step.pins.count { it.isStanding }
                        val knockedThisRoll = (standingBeforeRoll - standingAfter).coerceAtLeast(0)
                        handleRollCompleted(knockedThisRoll, standingBeforeRoll, step.ball.inGutter)
                        break
                    }

                    delay(16L)
                }
            } finally {
                audioDirector.stopBallRoll()
            }
        }
    }

    fun playLastShotReplay() {
        val frames = lastRollReplayFrames
        val state = _gameState.value
        if (frames.size < 6 || state.matchPhase == MatchPhase.ROLLING || state.matchPhase == MatchPhase.REPLAYING) return

        val savedBall = state.ball
        val savedPins = state.pins
        val savedObstacles = state.obstacles
        val returnPhase = state.matchPhase

        replayJob?.cancel()
        replayJob = viewModelScope.launch {
            try {
                runReplayPlayback(frames)
            } finally {
                _gameState.update {
                    it.copy(
                        matchPhase = returnPhase,
                        ball = savedBall,
                        pins = savedPins,
                        obstacles = savedObstacles,
                        cameraFollowProgress = 0f,
                        isPinDeckCloseUp = false,
                        replayProgress = 0f
                    )
                }
            }
        }
    }

    fun skipReplay() {
        replayJob?.cancel()
    }

    private suspend fun runReplayPlayback(frames: List<ReplayFrame>) {
        if (frames.isEmpty()) return
        _gameState.update { it.copy(matchPhase = MatchPhase.REPLAYING, replayProgress = 0f) }
        try {
            frames.forEachIndexed { idx, frame ->
                while (_gameState.value.isPaused) delay(50L)
                val progress = (idx + 1f) / frames.size
                _gameState.update {
                    it.copy(
                        ball = frame.ball,
                        pins = frame.pins,
                        obstacles = frame.obstacles,
                        cameraFollowProgress = (frame.ball.z / BowlingPhysicsEngine.HEAD_PIN_Z).coerceIn(0f, 1f),
                        isPinDeckCloseUp = frame.ball.z >= BowlingPhysicsEngine.PIN_DECK_CUT_Z,
                        replayProgress = progress
                    )
                }
                delay(40L)
            }
            delay(260L)
        } finally {
            _gameState.update { it.copy(cameraFollowProgress = 0f, isPinDeckCloseUp = false, replayProgress = 0f) }
        }
    }

    // ---- Roll Completion, Bumper Auto-Disable, Knockout, Challenge & Scoreboard Overlay ----

    private fun handleRollCompleted(knockedThisRoll: Int, standingBeforeRoll: Int, wasGutter: Boolean) {
        val state = _gameState.value
        val activeIdx = state.activePlayerIndex
        val frameIdx = state.currentFrameIndex
        val activePlayer = state.players.getOrNull(activeIdx) ?: return
        val mode = state.matchConfig.mode
        val totalFrames = activePlayer.frames.size

        val isStrike = standingBeforeRoll == 10 && knockedThisRoll == 10
        val isSpare = !isStrike && standingBeforeRoll > 0 && knockedThisRoll == standingBeforeRoll

        // Practice mode: unlimited throws, trajectory line, pin reset, & Spare-Drill sub-mode
        if (mode == GameMode.PRACTICE) {
            val nextPracticeRolls = state.practiceRollsCount + 1
            val callout = buildCallout(activePlayer.name, knockedThisRoll, standingBeforeRoll, isStrike, isSpare, wasGutter, 1)
            val burst = if (callout.showConfetti) spawnConfettiBurst(56) else emptyList()
            _gameState.update {
                it.copy(
                    practiceRollsCount = nextPracticeRolls,
                    celebration = callout,
                    confetti = burst
                )
            }
            if (isStrike && !activePlayer.isAi) {
                viewModelScope.launch { evaluateRollAchievements(1, lastRollHadLungeBoost) }
            }
            transitionJob?.cancel()
            transitionJob = viewModelScope.launch {
                animateCelebration(if (callout.showConfetti) 1350L else 900L)
                if (isStrike && settings.value.autoReplayOnStrike && lastRollReplayFrames.size >= 8) {
                    replayJob = launch { runReplayPlayback(lastRollReplayFrames) }
                    replayJob?.join()
                }
                val drill = _gameState.value.selectedSpareDrill
                val resetRack = isStrike || isSpare || state.ballInFrame >= 2 || drill != SpareDrillPreset.FULL_RACK
                val nextPins = if (resetRack) BowlingPhysicsEngine.createFreshPinRack(drill)
                else BowlingPhysicsEngine.preparePinsForSecondBall(_gameState.value.pins)
                gestureProcessor.resetForNextThrow()
                _gameState.update {
                    it.copy(
                        matchPhase = MatchPhase.ACTIVE_TURN,
                        ballInFrame = if (resetRack) 1 else 2,
                        ball = BallState(x = it.motion.aimOffsetMeters, z = 0f),
                        pins = nextPins,
                        celebration = null,
                        confetti = emptyList(),
                        cameraFollowProgress = 0f,
                        isPinDeckCloseUp = false
                    )
                }
            }
            return
        }

        // Standard / Special / Quick 5 / Knockout / Challenge scoring
        var updatedPlayer = BowlingRulesEngine.recordRoll(activePlayer, frameIdx, knockedThisRoll)
        var bumperAutoOffMessage: String? = null

        // Bumper auto-disable after 3 strikes or spares in a row
        if (settings.value.bumperAutoDisableStreak &&
            updatedPlayer.bumpersEnabled &&
            updatedPlayer.consecutiveMarks >= 3
        ) {
            updatedPlayer = updatedPlayer.copy(
                bumpersEnabled = false,
                usedBumpersInMatch = true
            )
            bumperAutoOffMessage = "3 Marks in a Row! ${updatedPlayer.name}'s Bumpers Auto-OFF!"
        }

        val updatedPlayers = state.players.toMutableList().apply { this[activeIdx] = updatedPlayer }
        val updatedFrame = updatedPlayer.frames[frameIdx]

        val callout = buildCallout(
            playerName = updatedPlayer.name,
            knockedThisRoll = knockedThisRoll,
            standingBeforeRoll = standingBeforeRoll,
            isStrike = isStrike,
            isSpare = isSpare,
            wasGutter = wasGutter,
            streak = updatedPlayer.consecutiveStrikes
        )
        val burst = if (callout.showConfetti) spawnConfettiBurst(64) else emptyList()

        // Evaluate live Challenge goal status
        val challengeWonNow = mode == GameMode.CHALLENGE &&
            !state.challengeCompleted &&
            isChallengeGoalMet(state.matchConfig.selectedChallenge, updatedPlayer)
        val nextChallengeStatus = if (mode == GameMode.CHALLENGE) {
            if (challengeWonNow || state.challengeCompleted) {
                "GOAL COMPLETE! +${state.matchConfig.selectedChallenge.starsReward}★ Earned!"
            } else {
                buildChallengeStatusText(state.matchConfig.selectedChallenge, updatedPlayer)
            }
        } else null

        _gameState.update {
            it.copy(
                players = updatedPlayers,
                celebration = callout,
                confetti = burst,
                challengeStatusText = nextChallengeStatus,
                challengeCompleted = it.challengeCompleted || challengeWonNow
            )
        }

        bumperAutoOffMessage?.let { showBannerToast(it) }

        if (challengeWonNow) {
            viewModelScope.launch {
                val achId = challengeToAchievement(state.matchConfig.selectedChallenge)
                scoreRepository.unlockAchievementIfNew(achId)
                showBannerToast("Challenge Complete: ${state.matchConfig.selectedChallenge.title} (+${state.matchConfig.selectedChallenge.starsReward}★)")
            }
        }

        if (isStrike && !updatedPlayer.isAi) {
            viewModelScope.launch {
                evaluateRollAchievements(updatedPlayer.consecutiveStrikes, lastRollHadLungeBoost)
            }
        }

        val frameComplete = BowlingRulesEngine.isFrameComplete(frameIdx + 1, updatedFrame.rolls, totalFrames)

        transitionJob?.cancel()
        transitionJob = viewModelScope.launch {
            animateCelebration(if (callout.showConfetti) 1500L else 1050L)

            if (isStrike && settings.value.autoReplayOnStrike && lastRollReplayFrames.size >= 8) {
                _gameState.update { it.copy(celebration = null) }
                replayJob = launch { runReplayPlayback(lastRollReplayFrames) }
                replayJob?.join()
            }

            if (!frameComplete) {
                val resetPins = BowlingRulesEngine.needsPinResetBeforeNextRoll(frameIdx + 1, updatedFrame.rolls, totalFrames)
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
                        ball = BallState(x = it.motion.aimOffsetMeters, z = 0f),
                        pins = nextPins,
                        celebration = null,
                        confetti = emptyList(),
                        cameraFollowProgress = 0f,
                        isPinDeckCloseUp = false
                    )
                }
                scheduleAiThrowIfActive()
            } else {
                // Find next active (non-eliminated) player in this frame
                val activeIndices = updatedPlayers.indices.filter { !updatedPlayers[it].isEliminated }
                val posInActive = activeIndices.indexOf(activeIdx)
                val isLastActiveInFrame = posInActive == activeIndices.lastIndex || posInActive < 0

                var playersAfterRound = updatedPlayers.toList()
                var eliminationBanner: String? = null
                var nextRound = state.knockoutRound
                var nextSpecialLane = state.activeSpecialLane
                var nextObstacles = state.obstacles
                var shouldPreviewNewLane = false

                // Knockout elimination check after every 3-frame round
                if (mode == GameMode.KNOCKOUT && isLastActiveInFrame && (frameIdx + 1) % 3 == 0 && activeIndices.size > 1) {
                    val lowest = activeIndices
                        .map { it to playersAfterRound[it] }
                        .minWithOrNull(compareBy<Pair<Int, PlayerMatchState>> { it.second.totalScore }.thenBy { it.second.strikes })
                    if (lowest != null) {
                        playersAfterRound = playersAfterRound.mapIndexed { idx, p ->
                            if (idx == lowest.first) p.copy(isEliminated = true) else p
                        }
                        eliminationBanner = "${lowest.second.name} Eliminated (${lowest.second.totalScore} pts)!"
                        if (canSpeak()) voiceAnnouncer.announceKnockoutEliminated(lowest.second.name)
                        nextRound = state.knockoutRound + 1

                        // Alternate between Standard open lane (odd rounds) and Special JSON lane (even rounds)
                        val remainingSurvivors = playersAfterRound.count { !it.isEliminated }
                        if (remainingSurvivors > 1) {
                            if (nextRound % 2 == 0) {
                                val unlocked = specialLanes.filter { isSpecialLaneUnlocked(it) }.ifEmpty { specialLanes.take(3) }
                                val chosen = unlocked[(nextRound / 2 - 1) % unlocked.size]
                                nextSpecialLane = chosen
                                nextObstacles = chosen.obstacles
                                shouldPreviewNewLane = true
                            } else {
                                nextSpecialLane = null
                                nextObstacles = emptyList()
                            }
                        }
                    }
                }

                val remainingActiveIndices = playersAfterRound.indices.filter { !playersAfterRound[it].isEliminated }
                val isMatchOver = when {
                    mode == GameMode.KNOCKOUT && remainingActiveIndices.size <= 1 -> true
                    mode == GameMode.CHALLENGE && _gameState.value.challengeCompleted -> true
                    isLastActiveInFrame && frameIdx >= (totalFrames - 1) -> true
                    else -> false
                }

                if (isMatchOver) {
                    if (settings.value.soundEnabled) soundEngine.playStrikeFanfare()
                    val winner = if (mode == GameMode.KNOCKOUT) {
                        playersAfterRound.sortedWith(compareBy<PlayerMatchState> { it.isEliminated }.thenByDescending { it.totalScore }).firstOrNull()
                    } else {
                        playersAfterRound.maxByOrNull { it.totalScore }
                    }
                    if (winner != null && canSpeak()) {
                        voiceAnnouncer.announceMatchWinner(winner.name, winner.totalScore)
                    }
                    gestureProcessor.resetOverheadGesture()
                    _gameState.update {
                        it.copy(
                            players = playersAfterRound,
                            matchPhase = MatchPhase.MATCH_COMPLETE,
                            knockoutEliminatedBanner = eliminationBanner,
                            celebration = null,
                            cameraFollowProgress = 0f,
                            isPinDeckCloseUp = false,
                            confetti = spawnConfettiBurst(80)
                        )
                    }
                    if (!_gameState.value.matchSaved) {
                        scoreRepository.saveCompletedMatch(
                            players = playersAfterRound,
                            config = state.matchConfig,
                            specialLaneId = state.activeSpecialLane?.id
                        )
                        val rewardSummary = awardPostMatchRewards(
                            players = playersAfterRound,
                            mode = state.matchConfig.mode,
                            challengeWon = _gameState.value.challengeCompleted
                        )
                        evaluateMatchCompleteAchievements(playersAfterRound, state.matchConfig)
                        _gameState.update {
                            it.copy(
                                matchSaved = true,
                                lastMatchReward = rewardSummary
                            )
                        }
                    }
                } else {
                    val nextPlayerIdx = if (isLastActiveInFrame) {
                        remainingActiveIndices.first()
                    } else {
                        activeIndices[posInActive + 1]
                    }
                    val nextFrameIdx = if (isLastActiveInFrame) frameIdx + 1 else frameIdx

                    // Optional setting: auto-disable bumpers in the 10th frame
                    if (settings.value.bumperAutoDisableTenthFrame &&
                        totalFrames >= 10 &&
                        nextFrameIdx == totalFrames - 1
                    ) {
                        val target = playersAfterRound[nextPlayerIdx]
                        if (target.bumpersEnabled) {
                            playersAfterRound = playersAfterRound.mapIndexed { idx, p ->
                                if (idx == nextPlayerIdx) p.copy(bumpersEnabled = false, usedBumpersInMatch = true) else p
                            }
                            showBannerToast("10th Frame! ${target.name}'s Bumpers Auto-OFF!")
                        }
                    }

                    val nextPlayerIsAi = playersAfterRound[nextPlayerIdx].isAi
                    val countdownSecs = when {
                        eliminationBanner != null -> 3
                        nextPlayerIsAi -> 1
                        playersAfterRound.size > 1 -> 3
                        else -> 2
                    }

                    _gameState.update {
                        it.copy(
                            players = playersAfterRound,
                            matchPhase = MatchPhase.TURN_TRANSITION,
                            activePlayerIndex = nextPlayerIdx,
                            currentFrameIndex = nextFrameIdx,
                            ballInFrame = 1,
                            knockoutRound = nextRound,
                            knockoutEliminatedBanner = eliminationBanner,
                            activeSpecialLane = nextSpecialLane,
                            ball = BallState(x = 0f, z = 0f),
                            pins = BowlingPhysicsEngine.createFreshPinRack(),
                            obstacles = nextObstacles,
                            celebration = null,
                            confetti = emptyList(),
                            cameraFollowProgress = 0f,
                            isPinDeckCloseUp = false,
                            transitionCountdownSec = countdownSecs
                        )
                    }

                    if (shouldPreviewNewLane) {
                        startObstacleLoopIfNeeded()
                    }

                    for (sec in countdownSecs downTo 1) {
                        while (_gameState.value.isPaused) delay(80L)
                        _gameState.update { it.copy(transitionCountdownSec = sec) }
                        delay(if (playersAfterRound.size > 1 && !nextPlayerIsAi) 1000L else 700L)
                    }
                    while (_gameState.value.isPaused) delay(80L)

                    autoEnrollmentTracker.reset()
                    consecutiveMismatchFrames = 0
                    gestureProcessor.resetForNextThrow()
                    if (shouldPreviewNewLane && nextObstacles.isNotEmpty()) {
                        _gameState.update { it.copy(transitionCountdownSec = 0, knockoutEliminatedBanner = null) }
                        startThreeSecondLanePreview()
                    } else {
                        _gameState.update {
                            it.copy(
                                matchPhase = MatchPhase.ACTIVE_TURN,
                                transitionCountdownSec = 0,
                                knockoutEliminatedBanner = null
                            )
                        }
                        scheduleAiThrowIfActive()
                    }
                }
            }
        }
    }

    private fun isChallengeGoalMet(challenge: ChallengeDef, player: PlayerMatchState): Boolean {
        if (!challenge.allowBumpers && player.usedBumpersInMatch) return false
        return when (challenge.goalType) {
            ChallengeGoalType.TURKEY_STREAK -> player.consecutiveStrikes >= challenge.targetValue
            ChallengeGoalType.SPARES_IN_FIVE -> player.spares >= challenge.targetValue
            ChallengeGoalType.SCORE_NO_BUMPERS -> !player.usedBumpersInMatch && player.totalScore >= challenge.targetValue
            ChallengeGoalType.SPECIAL_LANE_SCORE -> player.totalScore >= challenge.targetValue
            ChallengeGoalType.FIVE_STRIKES_MATCH -> player.strikes >= challenge.targetValue
        }
    }

    private fun buildChallengeStatusText(challenge: ChallengeDef, player: PlayerMatchState): String {
        return when (challenge.goalType) {
            ChallengeGoalType.TURKEY_STREAK -> "Goal: ${player.consecutiveStrikes}/${challenge.targetValue} Strikes in a row"
            ChallengeGoalType.SPARES_IN_FIVE -> "Goal: ${player.spares}/${challenge.targetValue} Spares"
            ChallengeGoalType.SCORE_NO_BUMPERS -> "Goal: ${player.totalScore}/${challenge.targetValue} pts (No Bumpers)"
            ChallengeGoalType.SPECIAL_LANE_SCORE -> "Goal: ${player.totalScore}/${challenge.targetValue} pts on ${challenge.specialLaneId}"
            ChallengeGoalType.FIVE_STRIKES_MATCH -> "Goal: ${player.strikes}/${challenge.targetValue} Total Strikes"
        }
    }

    private fun challengeToAchievement(challenge: ChallengeDef): AchievementId = when (challenge) {
        ChallengeDef.TURKEY_TIME -> AchievementId.CHALLENGE_TURKEY
        ChallengeDef.SPARE_SHARK -> AchievementId.CHALLENGE_SPARES
        ChallengeDef.CLEAN_140 -> AchievementId.CHALLENGE_CLEAN_140
        ChallengeDef.SLIDER_ACE -> AchievementId.CHALLENGE_SLIDER
        ChallengeDef.STRIKE_STORM -> AchievementId.CHALLENGE_STORM
    }

    private fun buildCallout(
        playerName: String,
        knockedThisRoll: Int,
        standingBeforeRoll: Int,
        isStrike: Boolean,
        isSpare: Boolean,
        wasGutter: Boolean,
        streak: Int
    ): CelebrationCallout {
        return when {
            isStrike -> {
                if (settings.value.soundEnabled) soundEngine.playStrikeFanfare()
                if (canSpeak()) voiceAnnouncer.announceStrike(streak, playerName)
                if (settings.value.hapticsEnabled) triggerHaptic(85L)
                val streakLabel = when {
                    streak >= 4 -> "${streak}x STRIKE STREAK!"
                    streak == 3 -> "TURKEY!!"
                    streak == 2 -> "DOUBLE STRIKE!"
                    else -> "STRIKE!"
                }
                CelebrationCallout(
                    title = streakLabel,
                    subtitle = "$playerName crushed all 10 pins!",
                    accentColor = ArcadeCoral,
                    showConfetti = true
                )
            }
            isSpare -> {
                if (settings.value.soundEnabled) soundEngine.playSpareChime()
                if (canSpeak()) voiceAnnouncer.announceSpare(playerName)
                if (settings.value.hapticsEnabled) triggerHaptic(60L)
                CelebrationCallout(
                    title = "SPARE!",
                    subtitle = "Clean pickup by $playerName!",
                    accentColor = ArcadeAqua,
                    showConfetti = true
                )
            }
            knockedThisRoll == 0 -> {
                if (wasGutter && canSpeak()) voiceAnnouncer.announceGutter()
                CelebrationCallout(
                    title = if (wasGutter) "GUTTER BALL" else "MISS!",
                    subtitle = "Shake it off and dial in your aim!",
                    accentColor = ArcadeBerry,
                    showConfetti = false
                )
            }
            else -> {
                val pinsNow = _gameState.value.pins
                val isSplit = standingBeforeRoll == 10 && ArcadeVoiceAnnouncer.isSplitLeave(pinsNow)
                if (isSplit) {
                    if (canSpeak()) voiceAnnouncer.announceSplit(pinsNow.filter { it.isStanding }.map { it.number })
                    CelebrationCallout(
                        title = "SPLIT!",
                        subtitle = "$knockedThisRoll down • Tricky spare ahead!",
                        accentColor = ArcadeCoral,
                        showConfetti = false
                    )
                } else {
                    CelebrationCallout(
                        title = "$knockedThisRoll ${if (knockedThisRoll == 1) "PIN" else "PINS"}!",
                        subtitle = "${(standingBeforeRoll - knockedThisRoll).coerceAtLeast(0)} left standing",
                        accentColor = ArcadeGold,
                        showConfetti = false
                    )
                }
            }
        }
    }

    private suspend fun animateCelebration(durationMs: Long) {
        val framesCount = (durationMs / 16L).toInt()
        repeat(framesCount) {
            while (_gameState.value.isPaused) delay(50L)
            delay(16L)
            if (_gameState.value.confetti.isNotEmpty()) {
                _gameState.update { it.copy(confetti = stepConfetti(it.confetti, 1f / 60f)) }
            }
        }
    }

    private suspend fun awardPostMatchRewards(
        players: List<PlayerMatchState>,
        mode: GameMode,
        challengeWon: Boolean
    ): com.kodersoft.core.model.MatchRewardSummary {
        val humans = players.filter { !it.isAi }.ifEmpty { players }
        val bestHuman = humans.maxByOrNull { it.totalScore } ?: players.first()
        val currentEpochDay = System.currentTimeMillis() / 86_400_000L
        val currentWallet = scoreRepository.ensureWalletInitialized()

        val summary = RewardCalculator.calculateMatchReward(
            mode = mode,
            bestHumanScore = bestHuman.totalScore,
            strikes = bestHuman.strikes,
            spares = bestHuman.spares,
            challengeCompleted = challengeWon,
            previousRewardPoints = currentWallet.rewardMeterPoints,
            previousDailyStreak = currentWallet.dailyStreak,
            lastPlayEpochDay = currentWallet.lastPlayEpochDay,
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
        return summary
    }

    private suspend fun evaluateRollAchievements(streak: Int, hadSlideBoost: Boolean) {
        val newlyUnlocked = mutableListOf<AchievementId>()
        if (scoreRepository.unlockAchievementIfNew(AchievementId.FIRST_STRIKE)) newlyUnlocked.add(AchievementId.FIRST_STRIKE)
        if (streak >= 2 && scoreRepository.unlockAchievementIfNew(AchievementId.DOUBLE_STRIKE)) newlyUnlocked.add(AchievementId.DOUBLE_STRIKE)
        if (streak >= 3 && scoreRepository.unlockAchievementIfNew(AchievementId.TURKEY)) newlyUnlocked.add(AchievementId.TURKEY)
        if (hadSlideBoost && scoreRepository.unlockAchievementIfNew(AchievementId.SLIDE_STRIKE)) newlyUnlocked.add(AchievementId.SLIDE_STRIKE)
        showAchievementToastIfAny(newlyUnlocked)
    }

    private suspend fun evaluateMatchCompleteAchievements(players: List<PlayerMatchState>, config: MatchConfig) {
        val humans = players.filter { !it.isAi }
        val bots = players.filter { it.isAi }
        val bestHuman = humans.maxByOrNull { it.totalScore } ?: return
        val newlyUnlocked = mutableListOf<AchievementId>()

        if (bestHuman.spares >= 3 && scoreRepository.unlockAchievementIfNew(AchievementId.SPARE_PICKUP)) {
            newlyUnlocked.add(AchievementId.SPARE_PICKUP)
        }
        if (config.mode == GameMode.SPECIAL && scoreRepository.unlockAchievementIfNew(AchievementId.OBSTACLE_CLEAR)) {
            newlyUnlocked.add(AchievementId.OBSTACLE_CLEAR)
        }
        if (config.mode == GameMode.KNOCKOUT && players.firstOrNull { !it.isEliminated }?.isAi == false) {
            if (scoreRepository.unlockAchievementIfNew(AchievementId.KNOCKOUT_CHAMP)) {
                newlyUnlocked.add(AchievementId.KNOCKOUT_CHAMP)
            }
        }
        if (bots.isNotEmpty() && bestHuman.totalScore > (bots.maxOfOrNull { it.totalScore } ?: 0)) {
            if (scoreRepository.unlockAchievementIfNew(AchievementId.BOT_VICTORY)) {
                newlyUnlocked.add(AchievementId.BOT_VICTORY)
            }
        }
        if (bestHuman.totalScore >= 150 && scoreRepository.unlockAchievementIfNew(AchievementId.CLUB_150)) {
            newlyUnlocked.add(AchievementId.CLUB_150)
        }
        if (bestHuman.totalScore >= 200 && scoreRepository.unlockAchievementIfNew(AchievementId.CLUB_200)) {
            newlyUnlocked.add(AchievementId.CLUB_200)
        }
        showAchievementToastIfAny(newlyUnlocked)
    }

    private fun showAchievementToastIfAny(list: List<AchievementId>) {
        val first = list.firstOrNull() ?: return
        showBannerToast("Unlocked: ${first.title} (+${first.starsReward}★)")
    }

    private fun showBannerToast(msg: String) {
        _gameState.update { it.copy(achievementToast = msg) }
        viewModelScope.launch {
            delay(3200L)
            _gameState.update { if (it.achievementToast == msg) it.copy(achievementToast = null) else it }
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

    fun setDashboardLayoutMode(mode: DashboardLayoutMode) {
        viewModelScope.launch { settingsRepository.setDashboardLayoutMode(mode) }
    }

    fun setDashboardSortMode(mode: DashboardSortMode) {
        viewModelScope.launch { settingsRepository.setDashboardSortMode(mode) }
    }

    fun setDashboardBackgroundTheme(theme: DashboardBackgroundTheme) {
        viewModelScope.launch { settingsRepository.setDashboardBackgroundTheme(theme) }
    }

    fun setDashboardMotionNavEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDashboardMotionNavEnabled(enabled) }
        if (!enabled) {
            _dashboardCursorState.update {
                it.copy(
                    hoveredGameId = null,
                    dwellProgress = 0f,
                    isHandTracked = false,
                    motionHint = "Use phone or enable Motion TV Nav"
                )
            }
        }
    }

    fun recordGameLaunch(gameId: GameId) {
        viewModelScope.launch { settingsRepository.recordGameLaunch(gameId) }
    }

    fun updateDashboardTvMotionState(
        hoveredGameId: GameId?,
        dwellProgress: Float,
        cursorX: Float,
        cursorY: Float,
        isHandTracked: Boolean,
        motionHint: String
    ) {
        _dashboardCursorState.update {
            it.copy(
                hoveredGameId = hoveredGameId,
                dwellProgress = dwellProgress,
                cursorX = cursorX,
                cursorY = cursorY,
                isHandTracked = isHandTracked,
                motionHint = motionHint
            )
        }
    }
}
