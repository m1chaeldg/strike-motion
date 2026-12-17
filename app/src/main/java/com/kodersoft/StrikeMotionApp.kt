package com.kodersoft

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kodersoft.core.data.CloudSyncViewModel
import com.kodersoft.core.data.CloudUiState
import com.kodersoft.core.model.CloudAccountState
import com.kodersoft.core.model.CloudSyncStatus
import com.kodersoft.core.model.ExternalTvState
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.LeaderboardEntry
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.ScreenOrientationOption
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.motion.LobbyCheckInOutcome
import com.kodersoft.core.motion.LobbyCheckedInPlayer
import com.kodersoft.core.motion.LobbyGestureTracker
import com.kodersoft.core.motion.PlayerBiometricMatcher
import com.kodersoft.core.motion.PoseCameraView
import com.kodersoft.core.motion.SavedProfileCandidate
import com.kodersoft.core.tv.ExternalTvDisplayManager
import com.kodersoft.core.tv.TvBroadcastRegistry
import com.kodersoft.core.tv.TvLobbyContextFlows
import com.kodersoft.core.tv.TvLobbyGame
import com.kodersoft.core.tv.TvLobbyUiState
import com.kodersoft.core.ui.components.HandsFreeLobbyHud
import com.kodersoft.games.bowling.StrikeMotionViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

internal data class LobbyLaunchRequest(
    val game: TvLobbyGame,
    val checkedInPlayers: List<LobbyCheckedInPlayer>
)

private val SETUP_ROUTE_TO_GAME: Map<String, TvLobbyGame> = mapOf(
    ROUTE_SETUP to TvLobbyGame.BOWLING,
    ROUTE_COURT_SETUP to TvLobbyGame.COURT,
    ROUTE_SOCCER_SETUP to TvLobbyGame.SOCCER,
    ROUTE_JUGLR_SETUP to TvLobbyGame.JUGLR,
    ROUTE_AIRSLASH_SETUP to TvLobbyGame.AIRSLASH,
    ROUTE_PADDLE_SMASH_SETUP to TvLobbyGame.PADDLE_SMASH,
    ROUTE_BLADE_ORCHARD_SETUP to TvLobbyGame.BLADE_ORCHARD,
    ROUTE_BONK_BURROW_SETUP to TvLobbyGame.BONK_BURROW,
    ROUTE_NET_GUARDIAN_SETUP to TvLobbyGame.NET_GUARDIAN,
    ROUTE_BARNYARD_BLITZ_SETUP to TvLobbyGame.BARNYARD_BLITZ,
    ROUTE_REFLEX_LAB_SETUP to TvLobbyGame.REFLEX_LAB,
    ROUTE_QUIVER_QUEST_SETUP to TvLobbyGame.QUIVER_QUEST,
    ROUTE_SKETCH_INVADERS_SETUP to TvLobbyGame.SKETCH_INVADERS,
    ROUTE_MAZE_CHOMPER_SETUP to TvLobbyGame.MAZE_CHOMPER,
    ROUTE_CLANK_BRAWLERS_SETUP to TvLobbyGame.CLANK_BRAWLERS,
    ROUTE_HOOP_STREAK_SETUP to TvLobbyGame.HOOP_STREAK,
    ROUTE_SLUGGER_DERBY_SETUP to TvLobbyGame.SLUGGER_DERBY,
    ROUTE_SKY_GLIDER_SETUP to TvLobbyGame.SKY_GLIDER,
    ROUTE_POSE_MIMIC_SETUP to TvLobbyGame.POSE_MIMIC,
    ROUTE_FLAME_HOP_SETUP to TvLobbyGame.FLAME_HOP,
    ROUTE_FOUR_IN_A_ROW_SETUP to TvLobbyGame.FOUR_IN_A_ROW,
    ROUTE_CHOMP_FRENZY_SETUP to TvLobbyGame.CHOMP_FRENZY,
    ROUTE_JUMP_TRIVIA_SETUP to TvLobbyGame.JUMP_TRIVIA,
    ROUTE_SWIPE_2048_SETUP to TvLobbyGame.SWIPE_2048,
    ROUTE_CONSTELLATION_SETUP to TvLobbyGame.CONSTELLATION_MATCH,
    ROUTE_SKY_ALPHABET_SETUP to TvLobbyGame.SKY_ALPHABET,
    ROUTE_PUDDLE_HOPPER_SETUP to TvLobbyGame.PUDDLE_HOPPER
)

private val GAME_TO_SETUP_ROUTE: Map<TvLobbyGame, String> =
    SETUP_ROUTE_TO_GAME.entries.associate { (route, game) -> game to route }

private fun TvLobbyGame.maxLobbyPlayers(): Int = when (this) {
    TvLobbyGame.BOWLING -> 6
    TvLobbyGame.FLAME_HOP,
    TvLobbyGame.CHOMP_FRENZY,
    TvLobbyGame.JUMP_TRIVIA -> 4
    TvLobbyGame.JUGLR,
    TvLobbyGame.AIRSLASH,
    TvLobbyGame.SWIPE_2048 -> 1
    else -> 2
}

@Composable
fun StrikeMotionApp(
    onApplyOrientation: (ScreenOrientationOption) -> Unit,
    viewModel: StrikeMotionViewModel,
    cloudViewModel: CloudSyncViewModel?,
    currentUserId: String,
    displayName: String? = null,
    onExitOfflineToSignIn: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = context as? ComponentActivity
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val tvLobbyStateFlow = remember { MutableStateFlow(TvLobbyUiState()) }
    val tvLobbyState by tvLobbyStateFlow.collectAsStateWithLifecycle()
    val lobbyGestureTracker = remember { LobbyGestureTracker() }
    val lobbyLaunchEvents = remember { MutableSharedFlow<LobbyLaunchRequest>(extraBufferCapacity = 1) }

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

    val cloudAccount by (cloudViewModel?.accountState ?: remember(currentUserId) {
        MutableStateFlow(
            CloudAccountState(
                userId = currentUserId,
                displayName = "Local Player",
                email = "",
                syncStatus = CloudSyncStatus.OFFLINE_OR_ERROR,
                lastError = "Offline local play"
            )
        )
    }).collectAsStateWithLifecycle()
    val globalLeaderboardState by (cloudViewModel?.globalLeaderboard ?: remember {
        MutableStateFlow<CloudUiState<List<LeaderboardEntry>>>(
            CloudUiState.Error("Offline local play: global leaderboard unavailable")
        )
    }).collectAsStateWithLifecycle()
    val dashboardPrefs by viewModel.dashboardPreferences.collectAsStateWithLifecycle()
    val dashboardGames by viewModel.dashboardGames.collectAsStateWithLifecycle()

    val tvBroadcastRegistry = remember(viewModel, tvLobbyStateFlow) {
        TvBroadcastRegistry(
            lobbyFlows = TvLobbyContextFlows(
                settingsFlow = viewModel.settings,
                savedProfilesFlow = viewModel.savedBowlerProfiles,
                careerStatsFlow = viewModel.careerStats,
                dashboardTvStateFlow = viewModel.dashboardTvState,
                tvLobbyStateFlow = tvLobbyStateFlow
            )
        )
    }

    val externalTvManager = remember(activity, tvBroadcastRegistry) {
        activity?.let { act ->
            ExternalTvDisplayManager(
                activity = act,
                tvBroadcastRegistry = tvBroadcastRegistry
            )
        }
    }
    val externalTvState by (externalTvManager?.tvState ?: remember { MutableStateFlow(ExternalTvState()) })
        .collectAsStateWithLifecycle()

    var hasAutoShownTutorial by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(currentRoute) {
        viewModel.setInArena(currentRoute == ROUTE_ARENA)
    }

    LaunchedEffect(viewModel) {
        viewModel.exitHomeEvents.collect {
            viewModel.stopMatchLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }

    LaunchedEffect(externalTvManager, settings.externalTvModeEnabled) {
        externalTvManager?.setExternalTvEnabled(settings.externalTvModeEnabled)
    }

    DisposableEffect(lifecycleOwner, externalTvManager, viewModel, cloudViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    externalTvManager?.start()
                    cloudViewModel?.syncIfNeeded()
                }
                Lifecycle.Event.ON_RESUME -> viewModel.setAppForeground(true)
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.setAppForeground(false)
                    cloudViewModel?.triggerFlushInBackground()
                }
                Lifecycle.Event.ON_STOP -> {
                    externalTvManager?.stop()
                    cloudViewModel?.triggerFlushInBackground()
                }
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

    val setupGameForRoute = currentRoute?.let(SETUP_ROUTE_TO_GAME::get)
    val isSetupRoute = setupGameForRoute != null
    val isLobbyOrSetupRoute = currentRoute == ROUTE_HOME || isSetupRoute
    val isHomeDashboardCameraActive = currentRoute == ROUTE_HOME &&
        (dashboardPrefs.motionNavEnabled ||
            dashboardPrefs.backgroundTheme == com.kodersoft.games.registry.DashboardBackgroundTheme.LIVE_CAMERA)
    val hasCameraPermission = remember(currentRoute) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(currentRoute) {
        lobbyGestureTracker.reset()
        tvLobbyStateFlow.value = tvLobbyStateFlow.value.copy(
            selectedGame = setupGameForRoute ?: tvLobbyStateFlow.value.selectedGame,
            isOnSetupScreen = setupGameForRoute != null,
            setupGameTitle = setupGameForRoute?.title ?: "",
            maxPlayers = setupGameForRoute?.maxLobbyPlayers() ?: 6,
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
            bowlingAndCoreRoutes(
                navController = navController,
                viewModel = viewModel,
                cloudViewModel = cloudViewModel,
                tvBroadcastRegistry = tvBroadcastRegistry,
                credentialManager = credentialManager,
                scope = scope,
                context = context,
                ui = CoreNavUiState(
                    settings = settings,
                    careerStats = careerStats,
                    progression = progression,
                    wallet = wallet,
                    bowlerLoadout = bowlerLoadout,
                    savedProfiles = savedProfiles,
                    selectedScorecard = selectedScorecard,
                    lastGiftReveal = lastGiftReveal,
                    matchConfig = matchConfig,
                    topScores = topScores,
                    recentMatches = recentMatches,
                    allPlayerScores = allPlayerScores,
                    courtMatches = courtMatches,
                    soccerMatches = soccerMatches,
                    balloonMatches = balloonMatches,
                    juglrMatches = juglrMatches,
                    setupDrafts = setupDrafts,
                    calibrationTargetSlot = calibrationTargetSlot,
                    gameState = gameState,
                    obstacleAnimPhase = obstacleAnimPhase,
                    cloudAccount = cloudAccount,
                    globalLeaderboardState = globalLeaderboardState,
                    dashboardPrefs = dashboardPrefs,
                    dashboardGames = dashboardGames,
                    externalTvState = externalTvState,
                    currentUserId = currentUserId
                ),
                onExitOfflineToSignIn = onExitOfflineToSignIn
            )
            arcadeGameRoutes(
                navController = navController,
                settings = settings,
                bowlerLoadout = bowlerLoadout,
                savedProfiles = savedProfiles,
                displayName = displayName,
                tvBroadcastRegistry = tvBroadcastRegistry,
                lobbyLaunchEvents = lobbyLaunchEvents
            )
        }

        if (settings.handsFreeMode && isLobbyOrSetupRoute && hasCameraPermission && !isHomeDashboardCameraActive) {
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

                if (res.backHomeTriggered && isSetupRoute) {
                    lobbyGestureTracker.reset()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                } else if (!isSetupRoute && res.launchTriggered) {
                    lobbyGestureTracker.reset()
                    GAME_TO_SETUP_ROUTE[nextSelected]?.let(navController::navigate)
                } else if (setupGameForRoute != null && (res.launchTriggered || res.skipCheckInTriggered)) {
                    lobbyGestureTracker.reset()
                    if (setupGameForRoute == TvLobbyGame.BOWLING) {
                        viewModel.applyLobbyCheckedInPlayers(nextCheckedIn)
                        viewModel.startNewMatch()
                        navController.navigate(ROUTE_ARENA)
                    } else {
                        lobbyLaunchEvents.tryEmit(LobbyLaunchRequest(setupGameForRoute, nextCheckedIn))
                    }
                }
            }

            if (externalTvState.isExternalDisplayConnected) {
                PoseCameraView(
                    cameraLens = settings.cameraLens,
                    mirrorTracking = settings.mirrorTracking,
                    activeHandedness = Handedness.RIGHT,
                    trackingPhase = TrackingPhase.READY_POSE,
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
