package com.kodersoft

import androidx.compose.runtime.Composable
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.composable
import com.kodersoft.core.auth.signOutGoogle
import com.kodersoft.core.data.CloudSyncViewModel
import com.kodersoft.core.data.CloudUiState
import com.kodersoft.core.model.CloudAccountState
import com.kodersoft.core.model.ExternalTvState
import com.kodersoft.core.model.LeaderboardEntry
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kodersoft.core.tv.RegisterTvBroadcast
import com.kodersoft.core.tv.TvBroadcastRegistry
import com.kodersoft.core.tv.TvBroadcastArenaContent
import com.kodersoft.core.ui.screens.CalibrationScreen
import com.kodersoft.core.ui.screens.HallOfFameScreen
import com.kodersoft.core.ui.screens.MotionTutorialScreen
import com.kodersoft.core.ui.screens.PlayHistoryScreen
import com.kodersoft.core.ui.screens.ProShopScreen
import com.kodersoft.core.ui.screens.SettingsScreen
import com.kodersoft.core.util.ScorecardSharer
import com.kodersoft.games.bowling.BowlingArenaScreen
import com.kodersoft.games.bowling.MatchSetupScreen
import com.kodersoft.games.bowling.StrikeMotionViewModel
import com.kodersoft.games.dashboard.HomeScreen

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import kotlinx.coroutines.CoroutineScope
import com.kodersoft.core.data.BowlerProfileEntity
import com.kodersoft.core.data.CareerStatsSummary
import com.kodersoft.core.data.MatchRecordEntity
import com.kodersoft.core.data.PlayerScoreEntity
import com.kodersoft.core.data.CourtMatchRecordEntity
import com.kodersoft.core.data.SoccerMatchRecordEntity
import com.kodersoft.core.data.BalloonMatchRecordEntity
import com.kodersoft.core.data.JuglrMatchRecordEntity
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.BowlingUiState
import com.kodersoft.core.model.GiftRevealResult
import com.kodersoft.core.model.MatchConfig
import com.kodersoft.core.model.MatchScorecardDetail
import com.kodersoft.core.model.PlayerSetupDraft
import com.kodersoft.core.model.ProgressionSummary
import com.kodersoft.core.model.WalletUiState
import com.kodersoft.games.registry.DashboardPreferences
import com.kodersoft.games.registry.GameDashboardItem

internal data class CoreNavUiState(
    val settings: AppSettings,
    val careerStats: CareerStatsSummary,
    val progression: ProgressionSummary,
    val wallet: WalletUiState,
    val bowlerLoadout: BowlerLoadout,
    val savedProfiles: List<BowlerProfileEntity>,
    val selectedScorecard: MatchScorecardDetail?,
    val lastGiftReveal: GiftRevealResult?,
    val matchConfig: MatchConfig,
    val topScores: List<PlayerScoreEntity>,
    val recentMatches: List<MatchRecordEntity>,
    val allPlayerScores: List<PlayerScoreEntity>,
    val courtMatches: List<CourtMatchRecordEntity>,
    val soccerMatches: List<SoccerMatchRecordEntity>,
    val balloonMatches: List<BalloonMatchRecordEntity>,
    val juglrMatches: List<JuglrMatchRecordEntity>,
    val setupDrafts: List<PlayerSetupDraft>,
    val calibrationTargetSlot: Int,
    val gameState: BowlingUiState,
    val obstacleAnimPhase: Float,
    val cloudAccount: CloudAccountState,
    val globalLeaderboardState: CloudUiState<List<LeaderboardEntry>>,
    val dashboardPrefs: DashboardPreferences,
    val dashboardGames: List<GameDashboardItem>,
    val externalTvState: ExternalTvState,
    val currentUserId: String
)

internal fun NavGraphBuilder.bowlingAndCoreRoutes(
    navController: NavHostController,
    viewModel: StrikeMotionViewModel,
    cloudViewModel: CloudSyncViewModel?,
    tvBroadcastRegistry: TvBroadcastRegistry,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    context: android.content.Context,
    ui: CoreNavUiState,
    onExitOfflineToSignIn: (() -> Unit)?
) {
    val settings = ui.settings
    val careerStats = ui.careerStats
    val progression = ui.progression
    val wallet = ui.wallet
    val bowlerLoadout = ui.bowlerLoadout
    val savedProfiles = ui.savedProfiles
    val selectedScorecard = ui.selectedScorecard
    val lastGiftReveal = ui.lastGiftReveal
    val matchConfig = ui.matchConfig
    val topScores = ui.topScores
    val recentMatches = ui.recentMatches
    val allPlayerScores = ui.allPlayerScores
    val courtMatches = ui.courtMatches
    val soccerMatches = ui.soccerMatches
    val balloonMatches = ui.balloonMatches
    val juglrMatches = ui.juglrMatches
    val setupDrafts = ui.setupDrafts
    val calibrationTargetSlot = ui.calibrationTargetSlot
    val gameState = ui.gameState
    val obstacleAnimPhase = ui.obstacleAnimPhase
    val cloudAccount = ui.cloudAccount
    val globalLeaderboardState = ui.globalLeaderboardState
    val dashboardPrefs = ui.dashboardPrefs
    val dashboardGames = ui.dashboardGames
    val externalTvState = ui.externalTvState
    val currentUserId = ui.currentUserId

        composable(ROUTE_HOME) {
            HomeScreen(
                settings = settings,
                careerStats = careerStats,
                totalStars = progression.totalStars,
                wallet = wallet,
                bowlerLoadout = bowlerLoadout,
                cloudAccount = cloudAccount,
                dashboardPrefs = dashboardPrefs,
                dashboardGames = dashboardGames,
                isExternalTvActive = externalTvState.isTvModeActive,
                onLaunchGame = viewModel::recordGameLaunch,
                onSelectLayoutMode = viewModel::setDashboardLayoutMode,
                onSelectSortMode = viewModel::setDashboardSortMode,
                onToggleGroupByCategory = viewModel::setDashboardGroupByCategory,
                onSelectCategoryFilter = viewModel::selectDashboardCategory,
                onSelectBackgroundTheme = viewModel::setDashboardBackgroundTheme,
                onToggleMotionNav = viewModel::setDashboardMotionNavEnabled,
                onUpdateTvMotionState = viewModel::updateDashboardTvMotionState,
                onPlayMatch = { navController.navigate(ROUTE_SETUP) },
                onPlayCourt = { navController.navigate(ROUTE_COURT_SETUP) },
                onPlaySoccer = { navController.navigate(ROUTE_SOCCER_SETUP) },
                onPlayBalloon = { navController.navigate(ROUTE_BALLOON_SETUP) },
                onPlayJuglr = { navController.navigate(ROUTE_JUGLR_SETUP) },
                onPlayAirSlash = { navController.navigate(ROUTE_AIRSLASH_SETUP) },
                onPlayPaddleSmash = { navController.navigate(ROUTE_PADDLE_SMASH_SETUP) },
                onPlayBladeOrchard = { navController.navigate(ROUTE_BLADE_ORCHARD_SETUP) },
                onPlayBonkBurrow = { navController.navigate(ROUTE_BONK_BURROW_SETUP) },
                onPlayNetGuardian = { navController.navigate(ROUTE_NET_GUARDIAN_SETUP) },
                onPlayBarnyardBlitz = { navController.navigate(ROUTE_BARNYARD_BLITZ_SETUP) },
                onPlayReflexLab = { navController.navigate(ROUTE_REFLEX_LAB_SETUP) },
                onPlayQuiverQuest = { navController.navigate(ROUTE_QUIVER_QUEST_SETUP) },
                onPlaySketchInvaders = { navController.navigate(ROUTE_SKETCH_INVADERS_SETUP) },
                onPlayMazeChomper = { navController.navigate(ROUTE_MAZE_CHOMPER_SETUP) },
                onPlayClankBrawlers = { navController.navigate(ROUTE_CLANK_BRAWLERS_SETUP) },
                onPlayHoopStreak = { navController.navigate(ROUTE_HOOP_STREAK_SETUP) },
                onPlaySluggerDerby = { navController.navigate(ROUTE_SLUGGER_DERBY_SETUP) },
                onPlaySkyGlider = { navController.navigate(ROUTE_SKY_GLIDER_SETUP) },
                onPlayPoseMimic = { navController.navigate(ROUTE_POSE_MIMIC_SETUP) },
                onPlayFlameHop = { navController.navigate(ROUTE_FLAME_HOP_SETUP) },
                onPlayFourInARow = { navController.navigate(ROUTE_FOUR_IN_A_ROW_SETUP) },
                onPlayChompFrenzy = { navController.navigate(ROUTE_CHOMP_FRENZY_SETUP) },
                onPlayJumpTrivia = { navController.navigate(ROUTE_JUMP_TRIVIA_SETUP) },
                onPlaySwipe2048 = { navController.navigate(ROUTE_SWIPE_2048_SETUP) },
                onPlayConstellationMatch = { navController.navigate(ROUTE_CONSTELLATION_SETUP) },
                onPlaySkyAlphabet = { navController.navigate(ROUTE_SKY_ALPHABET_SETUP) },
                onPlayPuddleHopper = { navController.navigate(ROUTE_PUDDLE_HOPPER_SETUP) },
                onOpenProShop = { navController.navigate(ROUTE_PRO_SHOP) },
                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                onOpenHallOfFame = { navController.navigate(ROUTE_HALL_OF_FAME) },
                onOpenPlayHistory = { navController.navigate(ROUTE_PLAY_HISTORY) },
                onOpenTutorial = { navController.navigate(ROUTE_TUTORIAL) },
                onQuickFlipCamera = viewModel::flipCameraLens,
                onRetryCloudSync = { cloudViewModel?.syncNow() }
            )
        }

        composable(ROUTE_TUTORIAL) {
            MotionTutorialScreen(
                wallet = wallet,
                bowlerLoadout = bowlerLoadout,
                onFinish = {
                    viewModel.markTutorialCompleted()
                    navController.popBackStack()
                },
                onClaimStarterGift = {
                    viewModel.markTutorialCompleted()
                    navController.navigate(ROUTE_PRO_SHOP) {
                        popUpTo(ROUTE_TUTORIAL) { inclusive = true }
                    }
                }
            )
        }

        composable(ROUTE_PRO_SHOP) {
            ProShopScreen(
                wallet = wallet,
                loadout = bowlerLoadout,
                progression = progression,
                settings = settings,
                giftReveal = lastGiftReveal,
                onBack = { navController.popBackStack() },
                onBuyCosmetic = viewModel::buyCosmeticItem,
                onEquipCosmetic = viewModel::equipCosmetic,
                onOpenMysteryGift = viewModel::openMysteryGift,
                onDismissGiftReveal = viewModel::dismissGiftReveal,
                onSetSkinTone = viewModel::setSkinTone,
                onSetHairColor = viewModel::setHairColor,
                onBuyBallTheme = viewModel::buyBallThemeWithCoins,
                onBuyLaneTheme = viewModel::buyLaneThemeWithCoins,
                onSelectLaneTheme = viewModel::selectLaneTheme,
                onBuyPinTheme = viewModel::buyPinThemeWithCoins,
                onSelectPinTheme = viewModel::selectPinSetTheme,
                savedProfiles = savedProfiles,
                onUpdateProfileLoadout = viewModel::updatePlayerLoadout
            )
        }

        composable(ROUTE_SETUP) {
            MatchSetupScreen(
                drafts = setupDrafts,
                matchConfig = matchConfig,
                specialLanes = viewModel.specialLanes,
                progression = progression,
                wallet = wallet,
                bowlerLoadout = bowlerLoadout,
                settings = settings,
                onBack = { navController.popBackStack() },
                onOpenProShop = { navController.navigate(ROUTE_PRO_SHOP) },
                onSelectMode = viewModel::setGameMode,
                onSelectDifficulty = viewModel::setDifficulty,
                onSelectSpecialLane = viewModel::selectSpecialLane,
                onSelectChallenge = viewModel::selectChallenge,
                onToggleAimMagnet = viewModel::setAimMagnetEnabled,
                onToggleReleaseForgiveness = viewModel::setReleaseForgivenessEnabled,
                onToggleTrackingGrace = viewModel::setTrackingGraceEnabled,
                onToggleSpinDamping = viewModel::setSpinDampingEnabled,
                onSetPlayerCount = viewModel::setPlayerCount,
                onToggleSoloAi = viewModel::toggleSoloAiOpponent,
                onNameChange = viewModel::updatePlayerName,
                onBallThemeChange = viewModel::updatePlayerBallTheme,
                onAvatarChange = viewModel::updatePlayerAvatar,
                onHandednessChange = viewModel::updatePlayerHandedness,
                onBumpersChange = viewModel::updatePlayerBumpers,
                onAiToggle = viewModel::updatePlayerAi,
                onUpdatePlayerLoadout = viewModel::updatePlayerLoadout,
                onScanPlayer = { slotId ->
                    viewModel.selectCalibrationSlot(slotId)
                    navController.navigate(ROUTE_CALIBRATION)
                },
                onClearPlayerCalibration = viewModel::clearPlayerCalibration,
                onStartMatch = {
                    viewModel.startNewMatch()
                    navController.navigate(ROUTE_ARENA)
                }
            )
        }

        composable(ROUTE_ARENA) {
            RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_ARENA) { displayName ->
                val tvGameState by viewModel.gameState.collectAsStateWithLifecycle()
                val tvSettings by viewModel.settings.collectAsStateWithLifecycle()
                val tvObstaclePhase by viewModel.obstacleAnimPhase.collectAsStateWithLifecycle()
                TvBroadcastArenaContent(
                    state = tvGameState,
                    settings = tvSettings,
                    obstacleAnimPhase = tvObstaclePhase,
                    displayName = displayName
                )
            }
            BowlingArenaScreen(
                state = gameState,
                settings = settings,
                obstacleAnimPhase = obstacleAnimPhase,
                totalGiftTokens = wallet.giftTokens,
                externalTvState = externalTvState,
                onToggleExternalTvMode = viewModel::toggleExternalTvMode,
                onShareMatchScorecard = {
                    viewModel.buildLiveMatchScorecardDetail()?.let { detail ->
                        ScorecardSharer.shareScorecard(context, detail)
                    }
                },
                onPoseDetected = viewModel::onPoseDetected,
                onConfirmReady = viewModel::confirmReadyAndBegin,
                onStartBackCameraCountdown = { viewModel.startBackCameraCountdown(10) },
                onCancelBackCameraCountdown = viewModel::cancelBackCameraCountdown,
                onSkipLanePreview = viewModel::skipLanePreview,
                onSelectSpareDrill = viewModel::selectSpareDrill,
                onOpenCalibration = {
                    viewModel.cancelBackCameraCountdown()
                    viewModel.selectCalibrationSlot(gameState.activePlayer?.id ?: 1)
                    navController.navigate(ROUTE_CALIBRATION)
                },
                onRememorizePlayer = viewModel::rememorizeActivePlayer,
                onTouchPreview = viewModel::onTouchPreviewDrag,
                onTouchRelease = viewModel::onTouchLaunch,
                onFlipCamera = viewModel::flipCameraLens,
                onToggleTouchMode = { viewModel.toggleTouchFallback() },
                onToggleSound = viewModel::toggleSound,
                onTogglePause = viewModel::togglePause,
                onToggleBumpers = viewModel::toggleActivePlayerBumpers,
                onToggleHandedness = viewModel::toggleActivePlayerHandedness,
                onReplayLastShot = viewModel::playLastShotReplay,
                onSkipReplay = viewModel::skipReplay,
                onResetPracticePins = viewModel::resetPracticePins,
                onOpenProShop = {
                    viewModel.stopMatchLoop()
                    navController.navigate(ROUTE_PRO_SHOP) {
                        popUpTo(ROUTE_HOME) { inclusive = false }
                    }
                },
                onOpenPlayHistory = {
                    viewModel.stopMatchLoop()
                    navController.navigate(ROUTE_PLAY_HISTORY) {
                        popUpTo(ROUTE_HOME) { inclusive = false }
                    }
                },
                onRematch = viewModel::rematch,
                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                onExitHome = {
                    viewModel.stopMatchLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }


        composable(ROUTE_SETTINGS) {
            SettingsScreen(
                settings = settings,
                externalTvState = externalTvState,
                cloudAccount = cloudAccount,
                onSyncNow = { cloudViewModel?.syncNow() },
                onSignOut = {
                    if (cloudViewModel != null) {
                        signOutGoogle(
                            credentialManager = credentialManager,
                            scope = scope,
                            onBeforeSignOut = {
                                viewModel.stopMatchLoop()
                                cloudViewModel.flushPendingSync()
                            }
                        )
                    } else {
                        viewModel.stopMatchLoop()
                        onExitOfflineToSignIn?.invoke()
                    }
                },
                onBack = { navController.popBackStack() },
                onOpenCalibration = { navController.navigate(ROUTE_CALIBRATION) },
                onResetCalibration = viewModel::clearBodyCalibration,
                onOpenTutorial = { navController.navigate(ROUTE_TUTORIAL) },
                onSelectCameraLens = viewModel::setCameraLens,
                onToggleMirror = viewModel::setMirrorTracking,
                onSelectOrientation = viewModel::setScreenOrientation,
                onToggleExternalTvMode = viewModel::setExternalTvModeEnabled,
                onSelectThemeMode = viewModel::setThemeMode,
                onToggleHandsFree = viewModel::setHandsFreeMode,
                onToggleRequireReadyPose = viewModel::setRequireReadyPose,
                onToggleBackCameraCountdown = viewModel::setBackCameraCountdownEnabled,
                onToggleLungeBoost = viewModel::setLungeBoostEnabled,
                onToggleAutoReplay = viewModel::setAutoReplayOnStrike,
                onToggleBumperAutoDisableStreak = viewModel::setBumperAutoDisableStreak,
                onToggleBumperAutoDisableTenthFrame = viewModel::setBumperAutoDisableTenthFrame,
                onDeadZoneChange = viewModel::setDeadZoneRatio,
                onSwingSensitivityChange = viewModel::setSwingSensitivity,
                onSpinSensitivityChange = viewModel::setSpinSensitivity,
                onToggleSound = viewModel::setSoundEnabled,
                onToggleMusic = viewModel::setMusicEnabled,
                onToggleAmbience = viewModel::setAmbienceEnabled,
                onMusicVolumeChange = viewModel::setMusicVolume,
                onSfxVolumeChange = viewModel::setSfxVolume,
                onVoiceVolumeChange = viewModel::setVoiceVolume,
                onToggleVoiceAnnouncer = viewModel::setVoiceAnnouncerEnabled,
                onTogglePinDeckRadar = viewModel::setPinDeckRadarEnabled,
                onToggleHaptics = viewModel::setHapticsEnabled
            )
        }

        composable(ROUTE_CALIBRATION) {
            CalibrationScreen(
                settings = settings,
                savedProfiles = savedProfiles,
                targetSlotId = calibrationTargetSlot,
                onSelectSlot = viewModel::selectCalibrationSlot,
                onClearSlotCalibration = viewModel::clearPlayerCalibration,
                onBack = { navController.popBackStack() },
                onFlipCamera = viewModel::flipCameraLens,
                onCountdownTick = viewModel::playCountdownTickSound,
                onSaveCalibration = viewModel::saveBodyCalibration
            )
        }

        composable(ROUTE_HALL_OF_FAME) {
            HallOfFameScreen(
                topScores = topScores,
                recentMatches = recentMatches,
                savedProfiles = savedProfiles,
                selectedScorecard = selectedScorecard,
                progression = progression,
                wallet = wallet,
                settings = settings,
                globalLeaderboardState = globalLeaderboardState,
                currentUserId = currentUserId,
                onRetryGlobalLeaderboard = { cloudViewModel?.retryLeaderboard() },
                onSelectLaneTheme = viewModel::selectLaneTheme,
                onSelectPinSetTheme = viewModel::selectPinSetTheme,
                onOpenProShop = { navController.navigate(ROUTE_PRO_SHOP) },
                onOpenMatchScorecard = viewModel::openMatchScorecard,
                onDismissScorecard = viewModel::dismissMatchScorecard,
                onShareScorecard = { detail -> ScorecardSharer.shareScorecard(context, detail) },
                onBack = { navController.popBackStack() },
                onPlayNow = { navController.navigate(ROUTE_SETUP) },
                onClearHistory = viewModel::clearHistory
            )
        }

        composable(ROUTE_PLAY_HISTORY) {
            PlayHistoryScreen(
                recentMatches = recentMatches,
                allPlayerScores = allPlayerScores,
                courtMatches = courtMatches,
                soccerMatches = soccerMatches,
                balloonMatches = balloonMatches,
                juglrMatches = juglrMatches,
                savedProfiles = savedProfiles,
                selectedScorecard = selectedScorecard,
                onOpenMatchScorecard = viewModel::openMatchScorecard,
                onDismissScorecard = viewModel::dismissMatchScorecard,
                onShareScorecard = { detail -> ScorecardSharer.shareScorecard(context, detail) },
                onBack = { navController.popBackStack() },
                onPlayBowling = { navController.navigate(ROUTE_SETUP) },
                onPlayCourt = { navController.navigate(ROUTE_COURT_SETUP) },
                onPlaySoccer = { navController.navigate(ROUTE_SOCCER_SETUP) },
                onPlayBalloon = { navController.navigate(ROUTE_BALLOON_SETUP) },
                onPlayJuglr = { navController.navigate(ROUTE_JUGLR_SETUP) },
                onPlayAirSlash = { navController.navigate(ROUTE_AIRSLASH_SETUP) },
                onClearHistory = viewModel::clearHistory
            )
        }
}
