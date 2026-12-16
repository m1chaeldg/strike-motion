package com.kodersoft

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.kodersoft.core.auth.authStateFlow
import com.kodersoft.core.auth.signOutGoogle
import com.kodersoft.core.data.BowlingDatabase
import com.kodersoft.core.data.CloudSyncRepository
import com.kodersoft.core.data.ScoreRepository
import com.kodersoft.core.data.SettingsRepository
import com.kodersoft.core.model.ExternalTvState
import com.kodersoft.core.model.ScreenOrientationOption
import com.kodersoft.core.model.ThemeMode
import com.kodersoft.core.tv.ExternalTvDisplayManager
import com.kodersoft.core.auth.AuthScreen
import com.kodersoft.games.balloon.BalloonArenaScreen
import com.kodersoft.games.balloon.BalloonSetupScreen
import com.kodersoft.games.bowling.BowlingArenaScreen
import com.kodersoft.core.ui.screens.CalibrationScreen
import com.kodersoft.games.court.CourtArenaScreen
import com.kodersoft.games.court.CourtSetupScreen
import com.kodersoft.core.ui.screens.HallOfFameScreen
import com.kodersoft.games.dashboard.HomeScreen
import com.kodersoft.games.bowling.MatchSetupScreen
import com.kodersoft.core.ui.screens.MotionTutorialScreen
import com.kodersoft.core.ui.screens.PlayHistoryScreen
import com.kodersoft.core.ui.screens.ProShopScreen
import com.kodersoft.core.ui.screens.SettingsScreen
import com.kodersoft.games.soccer.SoccerArenaScreen
import com.kodersoft.games.soccer.SoccerSetupScreen
import com.kodersoft.games.juglr.JuglrArenaScreen
import com.kodersoft.games.juglr.JuglrSetupScreen
import com.kodersoft.games.juglr.JuglrViewModel
import com.kodersoft.core.ui.theme.StrikeMotionTheme
import com.kodersoft.core.util.ScorecardSharer
import com.kodersoft.games.balloon.BalloonViewModel
import com.kodersoft.core.data.CloudSyncViewModel
import com.kodersoft.games.court.CourtViewModel
import com.kodersoft.games.soccer.SoccerViewModel
import com.kodersoft.games.bowling.StrikeMotionViewModel
import kotlinx.coroutines.flow.MutableStateFlow

private const val ROUTE_HOME = "home"
private const val ROUTE_SETUP = "setup"
private const val ROUTE_ARENA = "arena"
private const val ROUTE_COURT_SETUP = "court_setup"
private const val ROUTE_COURT_ARENA = "court_arena"
private const val ROUTE_SOCCER_SETUP = "soccer_setup"
private const val ROUTE_SOCCER_ARENA = "soccer_arena"
private const val ROUTE_BALLOON_SETUP = "balloon_setup"
private const val ROUTE_BALLOON_ARENA = "balloon_arena"
private const val ROUTE_JUGLR_SETUP = "juglr_setup"
private const val ROUTE_JUGLR_ARENA = "juglr_arena"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_CALIBRATION = "calibration"
private const val ROUTE_HALL_OF_FAME = "hall_of_fame"
private const val ROUTE_PLAY_HISTORY = "play_history"
private const val ROUTE_PRO_SHOP = "pro_shop"
private const val ROUTE_TUTORIAL = "tutorial"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StrikeMotionAuthGate(
                onApplyOrientation = { option ->
                    requestedOrientation = when (option) {
                        ScreenOrientationOption.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        ScreenOrientationOption.LANDSCAPE_TV -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        ScreenOrientationOption.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    }
                }
            )
        }
    }
}

@Composable
fun StrikeMotionAuthGate(
    onApplyOrientation: (ScreenOrientationOption) -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        StrikeMotionTheme(darkTheme = isSystemInDarkTheme()) {
            AuthScreen(
                onAuthSuccess = {
                    // AuthStateListener updates currentUser reactively
                }
            )
        }
    } else {
        val uid = user.uid
        key(uid) {
            val gameViewModel: StrikeMotionViewModel = viewModel(key = "game_$uid")
            val courtViewModel: CourtViewModel = viewModel(key = "court_$uid")
            val soccerViewModel: SoccerViewModel = viewModel(key = "soccer_$uid")
            val balloonViewModel: BalloonViewModel = viewModel(key = "balloon_$uid")
            val juglrViewModel: JuglrViewModel = viewModel(key = "juglr_$uid")
            val cloudViewModel: CloudSyncViewModel = viewModel(
                key = "cloud_$uid",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        CloudSyncViewModel(
                            cloudRepository = CloudSyncRepository(db),
                            scoreRepository = ScoreRepository(BowlingDatabase.getInstance(app).bowlingDao()),
                            settingsRepository = SettingsRepository(app),
                            currentUserId = uid,
                            initialDisplayName = user.displayName.orEmpty().ifBlank { "Bowler" },
                            initialEmail = user.email.orEmpty()
                        )
                    }
                }
            )

            val savedProfilesForBalloon by gameViewModel.savedBowlerProfiles.collectAsStateWithLifecycle()
            LaunchedEffect(uid, user.displayName, savedProfilesForBalloon) {
                user.displayName?.takeIf { it.isNotBlank() }?.let {
                    gameViewModel.seedDefaultPlayerName(it)
                    courtViewModel.seedDefaultPlayerName(it)
                    soccerViewModel.seedDefaultPlayerName(it)
                }
                balloonViewModel.seedFromSavedProfiles(savedProfilesForBalloon, user.displayName)
                juglrViewModel.seedFromSavedProfiles(savedProfilesForBalloon, user.displayName)
            }

            StrikeMotionRoot(
                onApplyOrientation = onApplyOrientation,
                viewModel = gameViewModel,
                courtViewModel = courtViewModel,
                soccerViewModel = soccerViewModel,
                balloonViewModel = balloonViewModel,
                juglrViewModel = juglrViewModel,
                cloudViewModel = cloudViewModel,
                currentUserId = uid
            )
        }
    }
}

@Composable
fun StrikeMotionRoot(
    onApplyOrientation: (ScreenOrientationOption) -> Unit,
    viewModel: StrikeMotionViewModel,
    courtViewModel: CourtViewModel,
    soccerViewModel: SoccerViewModel,
    balloonViewModel: BalloonViewModel,
    juglrViewModel: JuglrViewModel,
    cloudViewModel: CloudSyncViewModel,
    currentUserId: String
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val useDarkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    StrikeMotionTheme(darkTheme = useDarkTheme) {
        StrikeMotionApp(
            onApplyOrientation = onApplyOrientation,
            viewModel = viewModel,
            courtViewModel = courtViewModel,
            soccerViewModel = soccerViewModel,
            balloonViewModel = balloonViewModel,
            juglrViewModel = juglrViewModel,
            cloudViewModel = cloudViewModel,
            currentUserId = currentUserId
        )
    }
}

@Composable
fun StrikeMotionApp(
    onApplyOrientation: (ScreenOrientationOption) -> Unit,
    viewModel: StrikeMotionViewModel,
    courtViewModel: CourtViewModel,
    soccerViewModel: SoccerViewModel,
    balloonViewModel: BalloonViewModel,
    juglrViewModel: JuglrViewModel,
    cloudViewModel: CloudSyncViewModel,
    currentUserId: String
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = context as? ComponentActivity
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val isInArena = backStackEntry?.destination?.route == ROUTE_ARENA
    val isInCourtArena = backStackEntry?.destination?.route == ROUTE_COURT_ARENA
    val isInSoccerArena = backStackEntry?.destination?.route == ROUTE_SOCCER_ARENA
    val isInBalloonArena = backStackEntry?.destination?.route == ROUTE_BALLOON_ARENA
    val isInJuglrArena = backStackEntry?.destination?.route == ROUTE_JUGLR_ARENA
    val isInArenaFlow = remember { MutableStateFlow(false) }
    val isInCourtArenaFlow = remember { MutableStateFlow(false) }
    val isInSoccerArenaFlow = remember { MutableStateFlow(false) }
    val isInBalloonArenaFlow = remember { MutableStateFlow(false) }
    val isInJuglrArenaFlow = remember { MutableStateFlow(false) }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val shouldShowFirstRunTutorial by viewModel.shouldShowFirstRunTutorial.collectAsStateWithLifecycle()
    val careerStats by viewModel.careerStats.collectAsStateWithLifecycle()
    val progression by viewModel.progression.collectAsStateWithLifecycle()
    val wallet by viewModel.wallet.collectAsStateWithLifecycle()
    val bowlerLoadout by viewModel.bowlerLoadout.collectAsStateWithLifecycle()
    val savedProfiles by viewModel.savedBowlerProfiles.collectAsStateWithLifecycle()
    val selectedScorecard by viewModel.selectedScorecard.collectAsStateWithLifecycle()
    val lastGiftReveal by viewModel.lastGiftReveal.collectAsStateWithLifecycle()
    val matchConfig by viewModel.matchConfig.collectAsStateWithLifecycle()
    val topScores by viewModel.topScores.collectAsStateWithLifecycle()
    val recentMatches by viewModel.recentMatches.collectAsStateWithLifecycle()
    val allPlayerScores by viewModel.allPlayerScores.collectAsStateWithLifecycle()
    val courtMatches by viewModel.courtMatches.collectAsStateWithLifecycle()
    val soccerMatches by viewModel.soccerMatches.collectAsStateWithLifecycle()
    val balloonMatches by viewModel.balloonMatches.collectAsStateWithLifecycle()
    val juglrMatches by viewModel.juglrMatches.collectAsStateWithLifecycle()
    val setupDrafts by viewModel.setupDrafts.collectAsStateWithLifecycle()
    val calibrationTargetSlot by viewModel.calibrationTargetSlot.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val obstacleAnimPhase by viewModel.obstacleAnimPhase.collectAsStateWithLifecycle()
    val courtSetupConfig by courtViewModel.setupConfig.collectAsStateWithLifecycle()
    val courtState by courtViewModel.courtState.collectAsStateWithLifecycle()
    val soccerSetupConfig by soccerViewModel.setupConfig.collectAsStateWithLifecycle()
    val soccerState by soccerViewModel.soccerState.collectAsStateWithLifecycle()
    val balloonSetupConfig by balloonViewModel.setupConfig.collectAsStateWithLifecycle()
    val balloonState by balloonViewModel.balloonState.collectAsStateWithLifecycle()
    val juglrSetupConfig by juglrViewModel.setupConfig.collectAsStateWithLifecycle()
    val juglrState by juglrViewModel.juglrState.collectAsStateWithLifecycle()

    val cloudAccount by cloudViewModel.accountState.collectAsStateWithLifecycle()
    val globalLeaderboardState by cloudViewModel.globalLeaderboard.collectAsStateWithLifecycle()
    val dashboardPrefs by viewModel.dashboardPreferences.collectAsStateWithLifecycle()
    val dashboardGames by viewModel.dashboardGames.collectAsStateWithLifecycle()

    val externalTvManager = remember(activity, viewModel, courtViewModel, soccerViewModel, balloonViewModel, juglrViewModel) {
        activity?.let { act ->
            ExternalTvDisplayManager(
                activity = act,
                gameStateFlow = viewModel.gameState,
                settingsFlow = viewModel.settings,
                obstacleAnimPhaseFlow = viewModel.obstacleAnimPhase,
                isInArenaFlow = isInArenaFlow,
                savedProfilesFlow = viewModel.savedBowlerProfiles,
                careerStatsFlow = viewModel.careerStats,
                courtStateFlow = courtViewModel.courtState,
                isInCourtArenaFlow = isInCourtArenaFlow,
                soccerStateFlow = soccerViewModel.soccerState,
                isInSoccerArenaFlow = isInSoccerArenaFlow,
                kickerLoadoutFlow = viewModel.bowlerLoadout,
                balloonStateFlow = balloonViewModel.balloonState,
                isInBalloonArenaFlow = isInBalloonArenaFlow,
                balloonLiveArFrameFlow = balloonViewModel.liveArFrame,
                juglrStateFlow = juglrViewModel.juglrState,
                isInJuglrArenaFlow = isInJuglrArenaFlow,
                juglrLiveArFrameFlow = juglrViewModel.liveArFrame,
                dashboardTvStateFlow = viewModel.dashboardTvState
            )
        }
    }
    val externalTvState by (externalTvManager?.tvState ?: remember { MutableStateFlow(ExternalTvState()) })
        .collectAsStateWithLifecycle()

    var hasAutoShownTutorial by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isInArena, isInCourtArena, isInSoccerArena, isInBalloonArena, isInJuglrArena) {
        isInArenaFlow.value = isInArena
        isInCourtArenaFlow.value = isInCourtArena
        isInSoccerArenaFlow.value = isInSoccerArena
        isInBalloonArenaFlow.value = isInBalloonArena
        isInJuglrArenaFlow.value = isInJuglrArena
        viewModel.setInArena(isInArena)
    }

    LaunchedEffect(externalTvManager, settings.externalTvModeEnabled) {
        externalTvManager?.setExternalTvEnabled(settings.externalTvModeEnabled)
    }

    DisposableEffect(lifecycleOwner, externalTvManager, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> externalTvManager?.start()
                Lifecycle.Event.ON_RESUME -> viewModel.setAppForeground(true)
                Lifecycle.Event.ON_PAUSE -> viewModel.setAppForeground(false)
                Lifecycle.Event.ON_STOP -> externalTvManager?.stop()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            externalTvManager?.start()
        }
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            viewModel.setAppForeground(true)
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.setAppForeground(false)
            externalTvManager?.release()
        }
    }

    LaunchedEffect(settings.screenOrientation) {
        onApplyOrientation(settings.screenOrientation)
    }

    LaunchedEffect(shouldShowFirstRunTutorial) {
        if (shouldShowFirstRunTutorial && !hasAutoShownTutorial) {
            hasAutoShownTutorial = true
            navController.navigate(ROUTE_TUTORIAL) {
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = ROUTE_HOME
    ) {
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
                onSelectBackgroundTheme = viewModel::setDashboardBackgroundTheme,
                onToggleMotionNav = viewModel::setDashboardMotionNavEnabled,
                onUpdateTvMotionState = viewModel::updateDashboardTvMotionState,
                onPlayMatch = { navController.navigate(ROUTE_SETUP) },
                onPlayCourt = { navController.navigate(ROUTE_COURT_SETUP) },
                onPlaySoccer = { navController.navigate(ROUTE_SOCCER_SETUP) },
                onPlayBalloon = { navController.navigate(ROUTE_BALLOON_SETUP) },
                onPlayJuglr = { navController.navigate(ROUTE_JUGLR_SETUP) },
                onOpenProShop = { navController.navigate(ROUTE_PRO_SHOP) },
                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                onOpenHallOfFame = { navController.navigate(ROUTE_HALL_OF_FAME) },
                onOpenPlayHistory = { navController.navigate(ROUTE_PLAY_HISTORY) },
                onOpenTutorial = { navController.navigate(ROUTE_TUTORIAL) },
                onQuickFlipCamera = viewModel::flipCameraLens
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

        composable(ROUTE_COURT_SETUP) {
            CourtSetupScreen(
                config = courtSetupConfig,
                bowlerLoadout = bowlerLoadout,
                onBack = { navController.popBackStack() },
                onSelectSport = courtViewModel::selectSport,
                onSelectPlayMode = courtViewModel::selectPlayMode,
                onSelectMatchLength = courtViewModel::selectMatchLength,
                onSelectDifficulty = courtViewModel::selectDifficulty,
                onSelectSurfaceTheme = courtViewModel::selectSurfaceTheme,
                onSelectPlayer1Racket = courtViewModel::selectPlayer1Racket,
                onSelectPlayer2Racket = courtViewModel::selectPlayer2Racket,
                onPlayer1NameChange = courtViewModel::updatePlayer1Name,
                onPlayer2NameChange = courtViewModel::updatePlayer2Name,
                onToggleHandedness = courtViewModel::togglePlayer1Handedness,
                onTogglePlayer2Handedness = courtViewModel::togglePlayer2Handedness,
                onStartMatch = {
                    courtViewModel.startNewMatch()
                    navController.navigate(ROUTE_COURT_ARENA)
                }
            )
        }

        composable(ROUTE_COURT_ARENA) {
            CourtArenaScreen(
                state = courtState,
                settings = settings,
                onPoseDetected = courtViewModel::onPoseDetected,
                onDualPoseDetected = courtViewModel::onDualPoseDetected,
                onTouchSwing = courtViewModel::onTouchSwing,
                onFlipCamera = courtViewModel::flipCameraLens,
                onToggleTouchMode = courtViewModel::toggleTouchFallback,
                onToggleSound = courtViewModel::toggleSound,
                onTogglePause = courtViewModel::togglePause,
                onRematch = courtViewModel::rematch,
                onOpenProShop = {
                    courtViewModel.stopMatchLoop()
                    navController.navigate(ROUTE_PRO_SHOP) {
                        popUpTo(ROUTE_HOME) { inclusive = false }
                    }
                },
                onOpenPlayHistory = {
                    courtViewModel.stopMatchLoop()
                    navController.navigate(ROUTE_PLAY_HISTORY) {
                        popUpTo(ROUTE_HOME) { inclusive = false }
                    }
                },
                onExitHome = {
                    courtViewModel.stopMatchLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_SOCCER_SETUP) {
            SoccerSetupScreen(
                config = soccerSetupConfig,
                bowlerLoadout = bowlerLoadout,
                onBack = { navController.popBackStack() },
                onSelectPlayMode = soccerViewModel::selectPlayMode,
                onSelectDifficulty = soccerViewModel::selectDifficulty,
                onSelectStadiumTheme = soccerViewModel::selectStadiumTheme,
                onSelectBallStyle = soccerViewModel::selectBallStyle,
                onSelectPreferredFoot = soccerViewModel::selectPreferredFoot,
                onPlayer1NameChange = soccerViewModel::updatePlayer1Name,
                onPlayer2NameChange = soccerViewModel::updatePlayer2Name,
                onStartMatch = {
                    soccerViewModel.startNewMatch()
                    navController.navigate(ROUTE_SOCCER_ARENA)
                }
            )
        }

        composable(ROUTE_SOCCER_ARENA) {
            SoccerArenaScreen(
                state = soccerState,
                settings = settings,
                kickerLoadout = bowlerLoadout,
                onPoseDetected = soccerViewModel::onPoseDetected,
                onTouchKick = soccerViewModel::onTouchKick,
                onFlipCamera = soccerViewModel::flipCameraLens,
                onToggleTouchMode = soccerViewModel::toggleTouchFallback,
                onCycleFoot = soccerViewModel::cyclePreferredFootInMatch,
                onToggleSound = soccerViewModel::toggleSound,
                onTogglePause = soccerViewModel::togglePause,
                onRematch = soccerViewModel::rematch,
                onOpenProShop = {
                    soccerViewModel.stopMatchLoop()
                    navController.navigate(ROUTE_PRO_SHOP) {
                        popUpTo(ROUTE_HOME) { inclusive = false }
                    }
                },
                onOpenPlayHistory = {
                    soccerViewModel.stopMatchLoop()
                    navController.navigate(ROUTE_PLAY_HISTORY) {
                        popUpTo(ROUTE_HOME) { inclusive = false }
                    }
                },
                onExitHome = {
                    soccerViewModel.stopMatchLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_BALLOON_SETUP) {
            BalloonSetupScreen(
                config = balloonSetupConfig,
                bowlerLoadout = bowlerLoadout,
                onBack = { navController.popBackStack() },
                onSelectPlayMode = balloonViewModel::selectPlayMode,
                onSelectDifficulty = balloonViewModel::selectDifficulty,
                onSelectTheme = balloonViewModel::selectTheme,
                onSetRelayPlayerCount = balloonViewModel::setRelayPlayerCount,
                onPlayerNameChange = balloonViewModel::updatePlayerName,
                onStartMatch = {
                    balloonViewModel.startNewMatch()
                    navController.navigate(ROUTE_BALLOON_ARENA)
                }
            )
        }

        composable(ROUTE_BALLOON_ARENA) {
            BalloonArenaScreen(
                state = balloonState,
                settings = settings,
                bowlerLoadout = bowlerLoadout,
                onPoseDetected = balloonViewModel::onPoseDetected,
                onDualPoseDetected = balloonViewModel::onDualPoseDetected,
                onLiveCameraFrame = balloonViewModel::onLiveCameraFrame,
                onTouchPop = balloonViewModel::onTouchPop,
                onStartNextRelayTurn = balloonViewModel::startNextRelayTurn,
                onEndZenSession = balloonViewModel::endZenSessionAndSave,
                onFlipCamera = balloonViewModel::flipCameraLens,
                onToggleTouchMode = balloonViewModel::toggleTouchFallback,
                onToggleLiveRoomAr = balloonViewModel::toggleLiveRoomAr,
                onToggleSound = balloonViewModel::toggleSound,
                onTogglePause = balloonViewModel::togglePause,
                onRematch = balloonViewModel::rematch,
                onOpenProShop = {
                    balloonViewModel.stopMatchLoop()
                    navController.navigate(ROUTE_PRO_SHOP) {
                        popUpTo(ROUTE_HOME) { inclusive = false }
                    }
                },
                onOpenPlayHistory = {
                    balloonViewModel.stopMatchLoop()
                    navController.navigate(ROUTE_PLAY_HISTORY) {
                        popUpTo(ROUTE_HOME) { inclusive = false }
                    }
                },
                onExitHome = {
                    balloonViewModel.stopMatchLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_JUGLR_SETUP) {
            JuglrSetupScreen(
                config = juglrSetupConfig,
                bowlerLoadout = bowlerLoadout,
                onBack = { navController.popBackStack() },
                onSelectMode = juglrViewModel::selectMode,
                onSelectTimeAttackDuration = juglrViewModel::selectTimeAttackDuration,
                onSelectDifficulty = juglrViewModel::selectDifficulty,
                onSelectTheme = juglrViewModel::selectTheme,
                onPlayerNameChange = juglrViewModel::updatePlayerName,
                onStartMatch = {
                    juglrViewModel.startNewMatch()
                    navController.navigate(ROUTE_JUGLR_ARENA)
                }
            )
        }

        composable(ROUTE_JUGLR_ARENA) {
            JuglrArenaScreen(
                state = juglrState,
                settings = settings,
                bowlerLoadout = bowlerLoadout,
                onPoseDetected = juglrViewModel::onPoseDetected,
                onDualPoseDetected = juglrViewModel::onDualPoseDetected,
                onLiveCameraFrame = juglrViewModel::onLiveCameraFrame,
                onTouchBounce = juglrViewModel::onTouchBounce,
                onFlipCamera = juglrViewModel::flipCameraLens,
                onToggleTouchMode = juglrViewModel::toggleTouchFallback,
                onToggleLiveRoomAr = juglrViewModel::toggleLiveRoomAr,
                onToggleSound = juglrViewModel::toggleSound,
                onTogglePause = juglrViewModel::togglePause,
                onRematch = juglrViewModel::rematch,
                onOpenProShop = {
                    juglrViewModel.stopMatchLoop()
                    navController.navigate(ROUTE_PRO_SHOP) {
                        popUpTo(ROUTE_HOME) { inclusive = false }
                    }
                },
                onOpenPlayHistory = {
                    juglrViewModel.stopMatchLoop()
                    navController.navigate(ROUTE_PLAY_HISTORY) {
                        popUpTo(ROUTE_HOME) { inclusive = false }
                    }
                },
                onExitHome = {
                    juglrViewModel.stopMatchLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_SETTINGS) {
            SettingsScreen(
                settings = settings,
                externalTvState = externalTvState,
                cloudAccount = cloudAccount,
                onSyncNow = cloudViewModel::syncNow,
                onSignOut = {
                    signOutGoogle(
                        credentialManager = credentialManager,
                        scope = scope,
                        onBeforeSignOut = { viewModel.stopMatchLoop() }
                    )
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
                onRetryGlobalLeaderboard = cloudViewModel::retryLeaderboard,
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
                onClearHistory = viewModel::clearHistory
            )
        }
    }
}
