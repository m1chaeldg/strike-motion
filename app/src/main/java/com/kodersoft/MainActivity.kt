package com.kodersoft

import android.Manifest
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
import com.kodersoft.auth.authStateFlow
import com.kodersoft.auth.signOutGoogle
import com.kodersoft.data.BowlingDatabase
import com.kodersoft.data.CloudSyncRepository
import com.kodersoft.data.ScoreRepository
import com.kodersoft.data.SettingsRepository
import com.kodersoft.model.ExternalTvState
import com.kodersoft.model.Handedness
import com.kodersoft.model.PoseSnapshot
import com.kodersoft.model.ScreenOrientationOption
import com.kodersoft.model.ThemeMode
import com.kodersoft.model.TrackingPhase
import com.kodersoft.motion.LobbyCheckInOutcome
import com.kodersoft.motion.LobbyGestureTracker
import com.kodersoft.motion.PlayerBiometricMatcher
import com.kodersoft.motion.PoseCameraView
import com.kodersoft.motion.SavedProfileCandidate
import com.kodersoft.tv.ExternalTvDisplayManager
import com.kodersoft.tv.TvLobbyGame
import com.kodersoft.tv.TvLobbyUiState
import com.kodersoft.ui.components.HandsFreeLobbyHud
import com.kodersoft.ui.screens.AirSlashArenaScreen
import com.kodersoft.ui.screens.AirSlashSetupScreen
import com.kodersoft.ui.screens.AuthScreen
import com.kodersoft.ui.screens.BowlingArenaScreen
import com.kodersoft.ui.screens.CalibrationScreen
import com.kodersoft.ui.screens.CourtArenaScreen
import com.kodersoft.ui.screens.CourtSetupScreen
import com.kodersoft.ui.screens.HallOfFameScreen
import com.kodersoft.ui.screens.HomeScreen
import com.kodersoft.ui.screens.JuglrArenaScreen
import com.kodersoft.ui.screens.JuglrSetupScreen
import com.kodersoft.ui.screens.MatchSetupScreen
import com.kodersoft.ui.screens.MotionTutorialScreen
import com.kodersoft.ui.screens.PlayHistoryScreen
import com.kodersoft.ui.screens.ProShopScreen
import com.kodersoft.ui.screens.SettingsScreen
import com.kodersoft.ui.screens.SoccerArenaScreen
import com.kodersoft.ui.screens.SoccerSetupScreen
import com.kodersoft.ui.theme.StrikeMotionTheme
import com.kodersoft.util.ScorecardSharer
import com.kodersoft.viewmodel.AirSlashViewModel
import com.kodersoft.viewmodel.CloudSyncViewModel
import com.kodersoft.viewmodel.CourtViewModel
import com.kodersoft.viewmodel.JuglrViewModel
import com.kodersoft.viewmodel.SoccerViewModel
import com.kodersoft.viewmodel.StrikeMotionViewModel
import kotlinx.coroutines.flow.MutableStateFlow

private const val ROUTE_HOME = "home"
private const val ROUTE_SETUP = "setup"
private const val ROUTE_ARENA = "arena"
private const val ROUTE_COURT_SETUP = "court_setup"
private const val ROUTE_COURT_ARENA = "court_arena"
private const val ROUTE_SOCCER_SETUP = "soccer_setup"
private const val ROUTE_SOCCER_ARENA = "soccer_arena"
private const val ROUTE_JUGLR_SETUP = "juglr_setup"
private const val ROUTE_JUGLR_ARENA = "juglr_arena"
private const val ROUTE_AIRSLASH_SETUP = "airslash_setup"
private const val ROUTE_AIRSLASH_ARENA = "airslash_arena"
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
            val juglrViewModel: JuglrViewModel = viewModel(key = "juglr_$uid")
            val airSlashViewModel: AirSlashViewModel = viewModel(key = "airslash_$uid")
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

            LaunchedEffect(uid, user.displayName) {
                user.displayName?.takeIf { it.isNotBlank() }?.let {
                    gameViewModel.seedDefaultPlayerName(it)
                    courtViewModel.seedDefaultPlayerName(it)
                    soccerViewModel.seedDefaultPlayerName(it)
                    juglrViewModel.seedDefaultPlayerName(it)
                    airSlashViewModel.seedDefaultPlayerName(it)
                }
            }

            StrikeMotionRoot(
                onApplyOrientation = onApplyOrientation,
                viewModel = gameViewModel,
                courtViewModel = courtViewModel,
                soccerViewModel = soccerViewModel,
                juglrViewModel = juglrViewModel,
                airSlashViewModel = airSlashViewModel,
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
    juglrViewModel: JuglrViewModel,
    airSlashViewModel: AirSlashViewModel,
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
    juglrViewModel: JuglrViewModel,
    airSlashViewModel: AirSlashViewModel,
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
    val currentRoute = backStackEntry?.destination?.route
    val isInArena = currentRoute == ROUTE_ARENA
    val isInCourtArena = currentRoute == ROUTE_COURT_ARENA
    val isInSoccerArena = currentRoute == ROUTE_SOCCER_ARENA
    val isInJuglrArena = currentRoute == ROUTE_JUGLR_ARENA
    val isInAirSlashArena = currentRoute == ROUTE_AIRSLASH_ARENA
    val isInArenaFlow = remember { MutableStateFlow(false) }
    val isInCourtArenaFlow = remember { MutableStateFlow(false) }
    val isInSoccerArenaFlow = remember { MutableStateFlow(false) }
    val isInJuglrArenaFlow = remember { MutableStateFlow(false) }
    val isInAirSlashArenaFlow = remember { MutableStateFlow(false) }
    val tvLobbyStateFlow = remember { MutableStateFlow(TvLobbyUiState()) }
    val tvLobbyState by tvLobbyStateFlow.collectAsStateWithLifecycle()
    val lobbyGestureTracker = remember { LobbyGestureTracker() }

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
    val setupDrafts by viewModel.setupDrafts.collectAsStateWithLifecycle()
    val calibrationTargetSlot by viewModel.calibrationTargetSlot.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val obstacleAnimPhase by viewModel.obstacleAnimPhase.collectAsStateWithLifecycle()
    val courtSetupConfig by courtViewModel.setupConfig.collectAsStateWithLifecycle()
    val juglrSetupConfig by juglrViewModel.setupConfig.collectAsStateWithLifecycle()
    val juglrState by juglrViewModel.uiState.collectAsStateWithLifecycle()
    val airSlashSetupConfig by airSlashViewModel.setupConfig.collectAsStateWithLifecycle()
    val airSlashState by airSlashViewModel.uiState.collectAsStateWithLifecycle()
    val courtState by courtViewModel.courtState.collectAsStateWithLifecycle()
    val soccerSetupConfig by soccerViewModel.setupConfig.collectAsStateWithLifecycle()
    val soccerState by soccerViewModel.soccerState.collectAsStateWithLifecycle()

    val cloudAccount by cloudViewModel.accountState.collectAsStateWithLifecycle()
    val globalLeaderboardState by cloudViewModel.globalLeaderboard.collectAsStateWithLifecycle()

    val externalTvManager = remember(activity, viewModel, courtViewModel, soccerViewModel, juglrViewModel, airSlashViewModel) {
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
                juglrStateFlow = juglrViewModel.uiState,
                isInJuglrArenaFlow = isInJuglrArenaFlow,
                airSlashStateFlow = airSlashViewModel.uiState,
                isInAirSlashArenaFlow = isInAirSlashArenaFlow,
                tvLobbyStateFlow = tvLobbyStateFlow
            )
        }
    }
    val externalTvState by (externalTvManager?.tvState ?: remember { MutableStateFlow(ExternalTvState()) })
        .collectAsStateWithLifecycle()

    var hasAutoShownTutorial by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isInArena, isInCourtArena, isInSoccerArena, isInJuglrArena, isInAirSlashArena) {
        isInArenaFlow.value = isInArena
        isInCourtArenaFlow.value = isInCourtArena
        isInSoccerArenaFlow.value = isInSoccerArena
        isInJuglrArenaFlow.value = isInJuglrArena
        isInAirSlashArenaFlow.value = isInAirSlashArena
        viewModel.setInArena(isInArena)
    }

    LaunchedEffect(viewModel) {
        viewModel.exitHomeEvents.collect {
            viewModel.stopMatchLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(courtViewModel) {
        courtViewModel.exitHomeEvents.collect {
            courtViewModel.stopMatchLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(soccerViewModel) {
        soccerViewModel.exitHomeEvents.collect {
            soccerViewModel.stopMatchLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(juglrViewModel) {
        juglrViewModel.exitHomeEvents.collect {
            juglrViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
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

    val isSetupRoute = currentRoute in setOf(
        ROUTE_SETUP, ROUTE_COURT_SETUP, ROUTE_SOCCER_SETUP, ROUTE_JUGLR_SETUP, ROUTE_AIRSLASH_SETUP
    )
    val isLobbyOrSetupRoute = currentRoute == ROUTE_HOME || isSetupRoute
    val hasCameraPermission = remember(currentRoute) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(currentRoute) {
        lobbyGestureTracker.reset()
        val setupGame = when (currentRoute) {
            ROUTE_SETUP -> TvLobbyGame.BOWLING
            ROUTE_COURT_SETUP -> TvLobbyGame.COURT
            ROUTE_SOCCER_SETUP -> TvLobbyGame.SOCCER
            ROUTE_JUGLR_SETUP -> TvLobbyGame.JUGLR
            ROUTE_AIRSLASH_SETUP -> TvLobbyGame.AIRSLASH
            else -> null
        }
        val maxPlayers = when (setupGame) {
            TvLobbyGame.BOWLING -> 6
            TvLobbyGame.COURT, TvLobbyGame.SOCCER -> 2
            TvLobbyGame.JUGLR -> 1
            null -> 6
        }
        tvLobbyStateFlow.value = tvLobbyStateFlow.value.copy(
            selectedGame = setupGame ?: tvLobbyStateFlow.value.selectedGame,
            isOnSetupScreen = setupGame != null,
            setupGameTitle = setupGame?.title ?: "",
            maxPlayers = maxPlayers,
            checkedInPlayers = emptyList(),
            checkInBanner = null,
            launchProgress = 0f,
            prevGameProgress = 0f,
            nextGameProgress = 0f,
            checkInProgress = 0f,
            skipOrUndoProgress = 0f,
            backHomeProgress = 0f
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
                onPlayMatch = { navController.navigate(ROUTE_SETUP) },
                onPlayCourt = { navController.navigate(ROUTE_COURT_SETUP) },
                onPlaySoccer = { navController.navigate(ROUTE_SOCCER_SETUP) },
                onPlayJuglr = { navController.navigate(ROUTE_JUGLR_SETUP) },
                onPlayAirSlash = { navController.navigate(ROUTE_AIRSLASH_SETUP) },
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

        composable(ROUTE_JUGLR_SETUP) {
            JuglrSetupScreen(
                config = juglrSetupConfig,
                onBack = { navController.popBackStack() },
                onSelectTheme = juglrViewModel::selectArenaTheme,
                onPlayerNameChange = juglrViewModel::updatePlayerName,
                onToggleCalibration = juglrViewModel::toggleCalibrationStep,
                onToggleSkeletonOverlay = juglrViewModel::toggleSkeletonOverlay,
                onStartMatch = {
                    juglrViewModel.startNewSession()
                    navController.navigate(ROUTE_JUGLR_ARENA)
                }
            )
        }

        composable(ROUTE_JUGLR_ARENA) {
            JuglrArenaScreen(
                state = juglrState,
                onPoseDetected = juglrViewModel::onPoseDetected,
                onTouchBump = juglrViewModel::onTouchBump,
                onAspectRatioChanged = juglrViewModel::setArenaAspectRatio,
                onSkipCalibration = juglrViewModel::skipCalibration,
                onTogglePause = juglrViewModel::togglePause,
                onRestart = juglrViewModel::restartSession,
                onFlipCamera = juglrViewModel::flipCameraLens,
                onToggleSound = juglrViewModel::toggleSound,
                onUpdateMenuHover = juglrViewModel::updateMenuHover,
                onExit = {
                    juglrViewModel.stopGameLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_AIRSLASH_SETUP) {
            AirSlashSetupScreen(
                config = airSlashSetupConfig,
                tracks = airSlashState.availableTracks,
                onSelectTrack = airSlashViewModel::selectTrack,
                onSelectPlayMode = airSlashViewModel::selectPlayMode,
                onSelectDifficulty = airSlashViewModel::selectDifficulty,
                onSetPlayerCount = airSlashViewModel::setPlayerCount,
                onUpdatePlayer1Name = airSlashViewModel::updatePlayer1Name,
                onUpdatePlayer2Name = airSlashViewModel::updatePlayer2Name,
                onSetNoteSpeed = airSlashViewModel::setNoteSpeed,
                onSetNoteDistance = airSlashViewModel::setNoteDistance,
                onSetAvOffsetMs = airSlashViewModel::setAvOffsetMs,
                onSelectStageTheme = airSlashViewModel::selectStageTheme,
                onSetStageLightsAndCrowd = airSlashViewModel::setStageLightsAndCrowd,
                onSetHighContrastNotes = airSlashViewModel::setHighContrastNotes,
                onSetShowCalorieCounter = airSlashViewModel::setShowCalorieCounter,
                onStartSession = {
                    airSlashViewModel.startNewSession()
                    navController.navigate(ROUTE_AIRSLASH_ARENA)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_AIRSLASH_ARENA) {
            AirSlashArenaScreen(
                state = airSlashState,
                onSinglePoseDetected = airSlashViewModel::onSinglePoseDetected,
                onDualPoseDetected = airSlashViewModel::onDualPoseDetected,
                onCameraError = airSlashViewModel::onCameraError,
                onAspectRatioChanged = airSlashViewModel::setArenaAspectRatio,
                onSkipCalibration = airSlashViewModel::skipCalibration,
                onTogglePause = airSlashViewModel::togglePause,
                onRestart = airSlashViewModel::restartSession,
                onFlipCamera = airSlashViewModel::flipCameraLens,
                onToggleSound = airSlashViewModel::toggleSound,
                onUpdateMenuHover = airSlashViewModel::updateMenuHover,
                onExit = {
                    airSlashViewModel.stopGameLoop()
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
                savedProfiles = savedProfiles,
                selectedScorecard = selectedScorecard,
                onOpenMatchScorecard = viewModel::openMatchScorecard,
                onDismissScorecard = viewModel::dismissMatchScorecard,
                onShareScorecard = { detail -> ScorecardSharer.shareScorecard(context, detail) },
                onBack = { navController.popBackStack() },
                onPlayBowling = { navController.navigate(ROUTE_SETUP) },
                onPlayCourt = { navController.navigate(ROUTE_COURT_SETUP) },
                onPlaySoccer = { navController.navigate(ROUTE_SOCCER_SETUP) },
                onPlayJuglr = { navController.navigate(ROUTE_JUGLR_SETUP) },
                onPlayAirSlash = { navController.navigate(ROUTE_AIRSLASH_SETUP) },
                onClearHistory = viewModel::clearHistory
            )
        }
    }

        if (settings.handsFreeMode && isLobbyOrSetupRoute && hasCameraPermission) {
            val onLobbyPoseDetected: (PoseSnapshot?) -> Unit = { pose ->
                val now = System.currentTimeMillis()
                val current = tvLobbyStateFlow.value
                val res = lobbyGestureTracker.update(
                    pose = pose,
                    nowMs = now,
                    isSetupScreen = isSetupRoute,
                    checkedInCount = current.checkedInPlayers.size
                )
                var nextSelected = current.selectedGame
                val games = TvLobbyGame.entries
                if (res.prevGameTriggered) {
                    val idx = (games.indexOf(nextSelected) - 1 + games.size) % games.size
                    nextSelected = games[idx]
                } else if (res.nextGameTriggered) {
                    val idx = (games.indexOf(nextSelected) + 1) % games.size
                    nextSelected = games[idx]
                }

                var nextCheckedIn = current.checkedInPlayers
                var nextBanner = current.checkInBanner

                if (isSetupRoute && res.checkInTriggered) {
                    val candidates = savedProfiles.map {
                        SavedProfileCandidate(
                            slotIndex = it.slotIndex,
                            name = it.name,
                            calibration = it.toCalibration()
                        )
                    }
                    when (val outcome = PlayerBiometricMatcher.resolveLobbyCheckIn(
                        pose = pose,
                        savedCandidates = candidates,
                        alreadyCheckedIn = nextCheckedIn,
                        maxPlayers = current.maxPlayers,
                        nowMs = now
                    )) {
                        is LobbyCheckInOutcome.CheckedIn -> {
                            nextCheckedIn = nextCheckedIn + outcome.player
                            nextBanner = if (outcome.matchedSavedProfile) {
                                "${outcome.player.name} locked in!"
                            } else {
                                "${outcome.player.name} checked in!"
                            }
                        }
                        is LobbyCheckInOutcome.AlreadyCheckedIn -> {
                            nextBanner = "${outcome.existingName} already checked in — step aside"
                        }
                        LobbyCheckInOutcome.LobbyFull -> {
                            nextBanner = "Lobby full (max ${current.maxPlayers})"
                        }
                    }
                } else if (isSetupRoute && res.undoCheckInTriggered && nextCheckedIn.isNotEmpty()) {
                    val removed = nextCheckedIn.last()
                    nextCheckedIn = nextCheckedIn.dropLast(1).mapIndexed { idx, p ->
                        p.copy(slotNumber = idx + 1)
                    }
                    nextBanner = "Removed ${removed.name}"
                }

                tvLobbyStateFlow.value = current.copy(
                    selectedGame = nextSelected,
                    pose = pose,
                    isFramed = res.isFramed,
                    launchProgress = res.launchProgress,
                    prevGameProgress = res.prevGameProgress,
                    nextGameProgress = res.nextGameProgress,
                    checkInProgress = res.checkInProgress,
                    skipOrUndoProgress = res.skipOrUndoProgress,
                    backHomeProgress = res.backHomeProgress,
                    checkedInPlayers = nextCheckedIn,
                    checkInBanner = nextBanner
                )

                val startTargetGame = {
                    val targetGame = when (currentRoute) {
                        ROUTE_SETUP -> TvLobbyGame.BOWLING
                        ROUTE_COURT_SETUP -> TvLobbyGame.COURT
                        ROUTE_SOCCER_SETUP -> TvLobbyGame.SOCCER
                        ROUTE_JUGLR_SETUP -> TvLobbyGame.JUGLR
                        ROUTE_AIRSLASH_SETUP -> TvLobbyGame.AIRSLASH
                        else -> nextSelected
                    }
                    val names = nextCheckedIn.map { it.name }
                    when (targetGame) {
                        TvLobbyGame.BOWLING -> {
                            viewModel.applyLobbyCheckedInPlayers(nextCheckedIn)
                            viewModel.startNewMatch()
                            navController.navigate(ROUTE_ARENA)
                        }
                        TvLobbyGame.COURT -> {
                            courtViewModel.applyLobbyCheckedInPlayers(names)
                            courtViewModel.startNewMatch()
                            navController.navigate(ROUTE_COURT_ARENA)
                        }
                        TvLobbyGame.SOCCER -> {
                            soccerViewModel.applyLobbyCheckedInPlayers(names)
                            soccerViewModel.startNewMatch()
                            navController.navigate(ROUTE_SOCCER_ARENA)
                        }
                        TvLobbyGame.JUGLR -> {
                            juglrViewModel.applyLobbyCheckedInPlayers(names)
                            juglrViewModel.startNewSession()
                            navController.navigate(ROUTE_JUGLR_ARENA)
                        }
                        TvLobbyGame.AIRSLASH -> {
                            airSlashViewModel.applyLobbyCheckedInPlayers(names)
                            airSlashViewModel.startNewSession()
                            navController.navigate(ROUTE_AIRSLASH_ARENA)
                        }
                    }
                }

                if (res.backHomeTriggered && isSetupRoute) {
                    lobbyGestureTracker.reset()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                } else if (!isSetupRoute && res.launchTriggered) {
                    lobbyGestureTracker.reset()
                    val setupRoute = when (nextSelected) {
                        TvLobbyGame.BOWLING -> ROUTE_SETUP
                        TvLobbyGame.COURT -> ROUTE_COURT_SETUP
                        TvLobbyGame.SOCCER -> ROUTE_SOCCER_SETUP
                        TvLobbyGame.JUGLR -> ROUTE_JUGLR_SETUP
                        TvLobbyGame.AIRSLASH -> ROUTE_AIRSLASH_SETUP
                    }
                    navController.navigate(setupRoute)
                } else if (isSetupRoute && (res.launchTriggered || res.skipCheckInTriggered)) {
                    lobbyGestureTracker.reset()
                    startTargetGame()
                }
            }

            if (externalTvState.isConnected) {
                PoseCameraView(
                    cameraLens = settings.cameraLens,
                    mirrorTracking = settings.mirrorTracking,
                    activeHandedness = Handedness.RIGHT,
                    trackingPhase = TrackingPhase.READY,
                    poseSnapshot = null,
                    onPoseDetected = onLobbyPoseDetected,
                    modifier = Modifier
                        .size(1.dp)
                        .alpha(0f)
                )
            } else {
                HandsFreeLobbyHud(
                    lobbyState = tvLobbyState,
                    cameraLens = settings.cameraLens,
                    mirrorTracking = settings.mirrorTracking,
                    onPoseDetected = onLobbyPoseDetected,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}
