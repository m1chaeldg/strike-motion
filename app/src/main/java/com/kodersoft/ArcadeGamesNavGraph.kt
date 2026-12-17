package com.kodersoft

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.kodersoft.core.data.BowlerProfileEntity
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.motion.LobbyCheckedInPlayer
import com.kodersoft.core.tv.RegisterTvBroadcast
import com.kodersoft.core.tv.TrackTvLiveFrameConsumer
import com.kodersoft.core.tv.TvBroadcastAirSlashContent
import com.kodersoft.core.tv.TvBroadcastBalloonContent
import com.kodersoft.core.tv.TvBroadcastBarnyardBlitzContent
import com.kodersoft.core.tv.TvBroadcastBladeOrchardContent
import com.kodersoft.core.tv.TvBroadcastBonkBurrowContent
import com.kodersoft.core.tv.TvBroadcastCourtContent
import com.kodersoft.core.tv.TvBroadcastJuglrContent
import com.kodersoft.core.tv.TvBroadcastNetGuardianContent
import com.kodersoft.core.tv.TvBroadcastPaddleSmashContent
import com.kodersoft.core.tv.TvBroadcastQuiverQuestContent
import com.kodersoft.core.tv.TvBroadcastReflexLabContent
import com.kodersoft.core.tv.TvBroadcastRegistry
import com.kodersoft.core.tv.TvBroadcastSketchInvadersContent
import com.kodersoft.core.tv.TvBroadcastSoccerContent
import com.kodersoft.core.tv.TvLobbyGame
import com.kodersoft.games.airslash.AirSlashArenaScreen
import com.kodersoft.games.airslash.AirSlashSetupScreen
import com.kodersoft.games.airslash.AirSlashViewModel
import com.kodersoft.games.balloon.BalloonArenaScreen
import com.kodersoft.games.balloon.BalloonSetupScreen
import com.kodersoft.games.balloon.BalloonViewModel
import com.kodersoft.games.barnyardblitz.BarnyardBlitzArenaScreen
import com.kodersoft.games.barnyardblitz.BarnyardBlitzSetupScreen
import com.kodersoft.games.barnyardblitz.BarnyardBlitzViewModel
import com.kodersoft.games.bladeorchard.BladeOrchardArenaScreen
import com.kodersoft.games.bladeorchard.BladeOrchardSetupScreen
import com.kodersoft.games.bladeorchard.BladeOrchardViewModel
import com.kodersoft.games.bonkburrow.BonkBurrowArenaScreen
import com.kodersoft.games.bonkburrow.BonkBurrowSetupScreen
import com.kodersoft.games.bonkburrow.BonkBurrowViewModel
import com.kodersoft.games.court.CourtArenaScreen
import com.kodersoft.games.court.CourtSetupScreen
import com.kodersoft.games.court.CourtViewModel
import com.kodersoft.games.juglr.JuglrArenaScreen
import com.kodersoft.games.juglr.JuglrSetupScreen
import com.kodersoft.games.juglr.JuglrViewModel
import com.kodersoft.games.netguardian.NetGuardianArenaScreen
import com.kodersoft.games.netguardian.NetGuardianSetupScreen
import com.kodersoft.games.netguardian.NetGuardianViewModel
import com.kodersoft.games.paddlesmash.PaddleSmashArenaScreen
import com.kodersoft.games.paddlesmash.PaddleSmashSetupScreen
import com.kodersoft.games.paddlesmash.PaddleSmashViewModel
import com.kodersoft.games.quiverquest.QuiverQuestArenaScreen
import com.kodersoft.games.quiverquest.QuiverQuestSetupScreen
import com.kodersoft.games.quiverquest.QuiverQuestViewModel
import com.kodersoft.games.reflexlab.ReflexLabArenaScreen
import com.kodersoft.games.reflexlab.ReflexLabSetupScreen
import com.kodersoft.games.reflexlab.ReflexLabViewModel
import com.kodersoft.games.sketchinvaders.SketchInvadersArenaScreen
import com.kodersoft.games.sketchinvaders.SketchInvadersSetupScreen
import com.kodersoft.games.sketchinvaders.SketchInvadersViewModel
import com.kodersoft.games.soccer.SoccerArenaScreen
import com.kodersoft.games.soccer.SoccerSetupScreen
import com.kodersoft.games.soccer.SoccerViewModel
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
internal inline fun <reified VM : ViewModel> NavBackStackEntry.sharedGameViewModel(
    navController: NavHostController,
    setupRoute: String
): VM {
    val owner = remember(this, setupRoute) {
        runCatching { navController.getBackStackEntry(setupRoute) }.getOrNull() ?: this
    }
    return viewModel(owner)
}

@Composable
internal fun CollectExitHome(
    events: SharedFlow<Unit>,
    onStop: () -> Unit,
    navController: NavHostController
) {
    LaunchedEffect(events) {
        events.collect {
            onStop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
}

@Composable
internal fun CollectLobbyLaunch(
    lobbyLaunchEvents: SharedFlow<LobbyLaunchRequest>,
    targetGame: TvLobbyGame,
    onLaunch: (List<LobbyCheckedInPlayer>) -> Unit
) {
    LaunchedEffect(lobbyLaunchEvents, targetGame) {
        lobbyLaunchEvents.collect { req ->
            if (req.game == targetGame) {
                onLaunch(req.checkedInPlayers)
            }
        }
    }
}

internal fun NavGraphBuilder.arcadeGameRoutes(
    navController: NavHostController,
    settingsFlow: StateFlow<AppSettings>,
    bowlerLoadoutFlow: StateFlow<BowlerLoadout>,
    savedProfilesFlow: StateFlow<List<BowlerProfileEntity>>,
    displayName: String?,
    tvBroadcastRegistry: TvBroadcastRegistry,
    lobbyLaunchEvents: SharedFlow<LobbyLaunchRequest>
) {
    composable(ROUTE_COURT_SETUP) { entry ->
        val courtViewModel: CourtViewModel = viewModel(entry)
        val courtSetupConfig by courtViewModel.setupConfig.collectAsStateWithLifecycle()
        val bowlerLoadout by bowlerLoadoutFlow.collectAsStateWithLifecycle()
        LaunchedEffect(courtViewModel, displayName) {
            displayName?.takeIf { it.isNotBlank() }?.let(courtViewModel::seedDefaultPlayerName)
        }
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.COURT) { checkedIn ->
            courtViewModel.applyLobbyCheckedInPlayers(checkedIn.map { it.name })
            courtViewModel.startNewMatch()
            navController.navigate(ROUTE_COURT_ARENA)
        }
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

    composable(ROUTE_COURT_ARENA) { entry ->
        val courtViewModel: CourtViewModel = entry.sharedGameViewModel(navController, ROUTE_COURT_SETUP)
        val courtState by courtViewModel.courtState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(courtViewModel.exitHomeEvents, courtViewModel::stopMatchLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_COURT_ARENA) { tvName ->
            val tvState by courtViewModel.courtState.collectAsStateWithLifecycle()
            val tvSettings by settingsFlow.collectAsStateWithLifecycle()
            TvBroadcastCourtContent(state = tvState, settings = tvSettings, displayName = tvName)
        }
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
                navController.navigate(ROUTE_PRO_SHOP) { popUpTo(ROUTE_HOME) { inclusive = false } }
            },
            onOpenPlayHistory = {
                courtViewModel.stopMatchLoop()
                navController.navigate(ROUTE_PLAY_HISTORY) { popUpTo(ROUTE_HOME) { inclusive = false } }
            },
            onExitHome = {
                courtViewModel.stopMatchLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_SOCCER_SETUP) { entry ->
        val soccerViewModel: SoccerViewModel = viewModel(entry)
        val soccerSetupConfig by soccerViewModel.setupConfig.collectAsStateWithLifecycle()
        val bowlerLoadout by bowlerLoadoutFlow.collectAsStateWithLifecycle()
        LaunchedEffect(soccerViewModel, displayName) {
            displayName?.takeIf { it.isNotBlank() }?.let(soccerViewModel::seedDefaultPlayerName)
        }
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.SOCCER) { checkedIn ->
            soccerViewModel.applyLobbyCheckedInPlayers(checkedIn.map { it.name })
            soccerViewModel.startNewMatch()
            navController.navigate(ROUTE_SOCCER_ARENA)
        }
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

    composable(ROUTE_SOCCER_ARENA) { entry ->
        val soccerViewModel: SoccerViewModel = entry.sharedGameViewModel(navController, ROUTE_SOCCER_SETUP)
        val soccerState by soccerViewModel.soccerState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        val bowlerLoadout by bowlerLoadoutFlow.collectAsStateWithLifecycle()
        CollectExitHome(soccerViewModel.exitHomeEvents, soccerViewModel::stopMatchLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_SOCCER_ARENA) { tvName ->
            val tvState by soccerViewModel.soccerState.collectAsStateWithLifecycle()
            val tvSettings by settingsFlow.collectAsStateWithLifecycle()
            val tvLoadout by bowlerLoadoutFlow.collectAsStateWithLifecycle()
            TvBroadcastSoccerContent(
                state = tvState,
                settings = tvSettings,
                kickerLoadout = tvLoadout,
                displayName = tvName
            )
        }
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
                navController.navigate(ROUTE_PRO_SHOP) { popUpTo(ROUTE_HOME) { inclusive = false } }
            },
            onOpenPlayHistory = {
                soccerViewModel.stopMatchLoop()
                navController.navigate(ROUTE_PLAY_HISTORY) { popUpTo(ROUTE_HOME) { inclusive = false } }
            },
            onExitHome = {
                soccerViewModel.stopMatchLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_BALLOON_SETUP) { entry ->
        val balloonViewModel: BalloonViewModel = viewModel(entry)
        val balloonSetupConfig by balloonViewModel.setupConfig.collectAsStateWithLifecycle()
        val savedProfiles by savedProfilesFlow.collectAsStateWithLifecycle()
        val bowlerLoadout by bowlerLoadoutFlow.collectAsStateWithLifecycle()
        LaunchedEffect(balloonViewModel, savedProfiles, displayName) {
            balloonViewModel.seedFromSavedProfiles(savedProfiles, displayName)
        }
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

    composable(ROUTE_BALLOON_ARENA) { entry ->
        val balloonViewModel: BalloonViewModel = entry.sharedGameViewModel(navController, ROUTE_BALLOON_SETUP)
        val balloonState by balloonViewModel.balloonState.collectAsStateWithLifecycle()
        val hasLiveFrameConsumer by tvBroadcastRegistry.hasLiveFrameConsumer.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        val bowlerLoadout by bowlerLoadoutFlow.collectAsStateWithLifecycle()
        CollectExitHome(balloonViewModel.exitHomeEvents, balloonViewModel::stopMatchLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_BALLOON_ARENA) { tvName ->
            TrackTvLiveFrameConsumer(tvBroadcastRegistry)
            val tvState by balloonViewModel.balloonState.collectAsStateWithLifecycle()
            val tvFrame by balloonViewModel.liveArFrame.collectAsStateWithLifecycle()
            val tvLoadout by bowlerLoadoutFlow.collectAsStateWithLifecycle()
            TvBroadcastBalloonContent(
                state = tvState,
                liveArFrame = tvFrame,
                bowlerLoadout = tvLoadout,
                displayName = tvName
            )
        }
        BalloonArenaScreen(
            state = balloonState,
            settings = settings,
            bowlerLoadout = bowlerLoadout,
            onPoseDetected = balloonViewModel::onPoseDetected,
            onDualPoseDetected = balloonViewModel::onDualPoseDetected,
            emitLiveFrames = hasLiveFrameConsumer,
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
                navController.navigate(ROUTE_PRO_SHOP) { popUpTo(ROUTE_HOME) { inclusive = false } }
            },
            onOpenPlayHistory = {
                balloonViewModel.stopMatchLoop()
                navController.navigate(ROUTE_PLAY_HISTORY) { popUpTo(ROUTE_HOME) { inclusive = false } }
            },
            onExitHome = {
                balloonViewModel.stopMatchLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_JUGLR_SETUP) { entry ->
        val juglrViewModel: JuglrViewModel = viewModel(entry)
        val juglrSetupConfig by juglrViewModel.setupConfig.collectAsStateWithLifecycle()
        val savedProfiles by savedProfilesFlow.collectAsStateWithLifecycle()
        val bowlerLoadout by bowlerLoadoutFlow.collectAsStateWithLifecycle()
        LaunchedEffect(juglrViewModel, savedProfiles, displayName) {
            juglrViewModel.seedFromSavedProfiles(savedProfiles, displayName)
        }
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.JUGLR) { checkedIn ->
            juglrViewModel.applyLobbyCheckedInPlayers(checkedIn.map { it.name })
            juglrViewModel.startNewSession()
            navController.navigate(ROUTE_JUGLR_ARENA)
        }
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

    composable(ROUTE_JUGLR_ARENA) { entry ->
        val juglrViewModel: JuglrViewModel = entry.sharedGameViewModel(navController, ROUTE_JUGLR_SETUP)
        val juglrState by juglrViewModel.juglrState.collectAsStateWithLifecycle()
        val hasLiveFrameConsumer by tvBroadcastRegistry.hasLiveFrameConsumer.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        val bowlerLoadout by bowlerLoadoutFlow.collectAsStateWithLifecycle()
        CollectExitHome(juglrViewModel.exitHomeEvents, juglrViewModel::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_JUGLR_ARENA) { tvName ->
            TrackTvLiveFrameConsumer(tvBroadcastRegistry)
            val tvState by juglrViewModel.juglrState.collectAsStateWithLifecycle()
            val tvFrame by juglrViewModel.liveArFrame.collectAsStateWithLifecycle()
            val tvLoadout by bowlerLoadoutFlow.collectAsStateWithLifecycle()
            TvBroadcastJuglrContent(
                state = tvState,
                liveArFrame = tvFrame,
                bowlerLoadout = tvLoadout,
                displayName = tvName
            )
        }
        JuglrArenaScreen(
            state = juglrState,
            settings = settings,
            bowlerLoadout = bowlerLoadout,
            onPoseDetected = juglrViewModel::onPoseDetected,
            onDualPoseDetected = juglrViewModel::onDualPoseDetected,
            emitLiveFrames = hasLiveFrameConsumer,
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
                navController.navigate(ROUTE_PRO_SHOP) { popUpTo(ROUTE_HOME) { inclusive = false } }
            },
            onOpenPlayHistory = {
                juglrViewModel.stopMatchLoop()
                navController.navigate(ROUTE_PLAY_HISTORY) { popUpTo(ROUTE_HOME) { inclusive = false } }
            },
            onExitHome = {
                juglrViewModel.stopMatchLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_PADDLE_SMASH_SETUP) { entry ->
        val paddleSmashViewModel: PaddleSmashViewModel = viewModel(entry)
        val paddleSmashSetupConfig by paddleSmashViewModel.setupConfig.collectAsStateWithLifecycle()
        val savedProfiles by savedProfilesFlow.collectAsStateWithLifecycle()
        LaunchedEffect(paddleSmashViewModel, savedProfiles, displayName) {
            paddleSmashViewModel.seedFromSavedProfiles(savedProfiles, displayName)
        }
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.PADDLE_SMASH) { checkedIn ->
            paddleSmashViewModel.applyLobbyCheckedInPlayers(checkedIn.map { it.name })
            paddleSmashViewModel.startNewSession()
            navController.navigate(ROUTE_PADDLE_SMASH_ARENA)
        }
        PaddleSmashSetupScreen(
            config = paddleSmashSetupConfig,
            onSelectMode = paddleSmashViewModel::selectMode,
            onSelectControlMode = paddleSmashViewModel::selectControlMode,
            onSelectDominantHand = paddleSmashViewModel::selectDominantHand,
            onSelectTheme = paddleSmashViewModel::selectTheme,
            onSelectStartStage = paddleSmashViewModel::selectStartStage,
            onPlayerNameChange = paddleSmashViewModel::updatePlayerName,
            onStartMatch = {
                paddleSmashViewModel.startNewMatch()
                navController.navigate(ROUTE_PADDLE_SMASH_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_PADDLE_SMASH_ARENA) { entry ->
        val paddleSmashViewModel: PaddleSmashViewModel = entry.sharedGameViewModel(navController, ROUTE_PADDLE_SMASH_SETUP)
        val paddleSmashState by paddleSmashViewModel.uiState.collectAsStateWithLifecycle()
        val paddleSmashLiveArFrame by paddleSmashViewModel.liveArFrame.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(paddleSmashViewModel.exitHomeEvents, paddleSmashViewModel::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_PADDLE_SMASH_ARENA) { tvName ->
            val tvState by paddleSmashViewModel.uiState.collectAsStateWithLifecycle()
            val tvFrame by paddleSmashViewModel.liveArFrame.collectAsStateWithLifecycle()
            TvBroadcastPaddleSmashContent(state = tvState, liveArFrame = tvFrame, displayName = tvName)
        }
        PaddleSmashArenaScreen(
            state = paddleSmashState,
            settings = settings,
            liveArFrame = paddleSmashLiveArFrame,
            onPoseDetected = paddleSmashViewModel::onPoseDetected,
            onDualPoseDetected = paddleSmashViewModel::onDualPoseDetected,
            onLiveCameraFrame = paddleSmashViewModel::onLiveCameraFrame,
            onTouchDrag = paddleSmashViewModel::onTouchDrag,
            onTouchLaunch = paddleSmashViewModel::onTouchLaunch,
            onFlipCamera = paddleSmashViewModel::flipCameraLens,
            onToggleTouchMode = paddleSmashViewModel::toggleTouchFallback,
            onToggleLiveRoomAr = paddleSmashViewModel::toggleLiveRoomAr,
            onToggleSound = paddleSmashViewModel::toggleSound,
            onTogglePause = paddleSmashViewModel::togglePause,
            onRematch = paddleSmashViewModel::rematch,
            onBackToSetup = {
                paddleSmashViewModel.stopMatchLoop()
                navController.popBackStack()
            },
            onBackHome = {
                paddleSmashViewModel.stopMatchLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_BLADE_ORCHARD_SETUP) { entry ->
        val bladeOrchardViewModel: BladeOrchardViewModel = viewModel(entry)
        val bladeOrchardSetupConfig by bladeOrchardViewModel.setupConfig.collectAsStateWithLifecycle()
        val savedProfiles by savedProfilesFlow.collectAsStateWithLifecycle()
        LaunchedEffect(bladeOrchardViewModel, savedProfiles, displayName) {
            bladeOrchardViewModel.seedFromSavedProfiles(savedProfiles, displayName)
        }
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.BLADE_ORCHARD) { checkedIn ->
            bladeOrchardViewModel.applyLobbyCheckedInPlayers(checkedIn.map { it.name })
            bladeOrchardViewModel.startNewMatch()
            navController.navigate(ROUTE_BLADE_ORCHARD_ARENA)
        }
        BladeOrchardSetupScreen(
            config = bladeOrchardSetupConfig,
            onBack = { navController.popBackStack() },
            onSelectGameMode = bladeOrchardViewModel::selectGameMode,
            onSelectPlayerMode = bladeOrchardViewModel::selectPlayerMode,
            onSelectBackdrop = bladeOrchardViewModel::selectBackdrop,
            onPlayerNameChange = bladeOrchardViewModel::updatePlayerName,
            onStartMatch = {
                bladeOrchardViewModel.startNewMatch()
                navController.navigate(ROUTE_BLADE_ORCHARD_ARENA)
            }
        )
    }

    composable(ROUTE_BLADE_ORCHARD_ARENA) { entry ->
        val bladeOrchardViewModel: BladeOrchardViewModel = entry.sharedGameViewModel(navController, ROUTE_BLADE_ORCHARD_SETUP)
        val bladeOrchardState by bladeOrchardViewModel.uiState.collectAsStateWithLifecycle()
        val bladeOrchardLiveArFrame by bladeOrchardViewModel.liveArFrame.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        LaunchedEffect(bladeOrchardViewModel) {
            bladeOrchardViewModel.onDwellExitToHome = {
                bladeOrchardViewModel.stopMatchLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        }
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_BLADE_ORCHARD_ARENA) { tvName ->
            val tvState by bladeOrchardViewModel.uiState.collectAsStateWithLifecycle()
            val tvFrame by bladeOrchardViewModel.liveArFrame.collectAsStateWithLifecycle()
            TvBroadcastBladeOrchardContent(state = tvState, liveArFrame = tvFrame, displayName = tvName)
        }
        BladeOrchardArenaScreen(
            state = bladeOrchardState,
            settings = settings,
            liveArFrame = bladeOrchardLiveArFrame,
            onPoseDetected = bladeOrchardViewModel::onPoseDetected,
            onDualPoseDetected = bladeOrchardViewModel::onDualPoseDetected,
            onLiveCameraFrame = bladeOrchardViewModel::onLiveCameraFrame,
            onAspectRatioChanged = bladeOrchardViewModel::setArenaAspectRatio,
            onTouchSliceStart = bladeOrchardViewModel::onTouchSliceStart,
            onTouchSliceMove = bladeOrchardViewModel::onTouchSliceMove,
            onTouchSliceEnd = bladeOrchardViewModel::onTouchSliceEnd,
            onSkipCalibration = bladeOrchardViewModel::skipCalibration,
            onTogglePause = bladeOrchardViewModel::togglePause,
            onRematch = bladeOrchardViewModel::rematch,
            onFlipCamera = bladeOrchardViewModel::flipCameraLens,
            onToggleTouchMode = bladeOrchardViewModel::toggleTouchFallback,
            onToggleLiveRoomAr = bladeOrchardViewModel::toggleLiveRoomAr,
            onToggleSound = bladeOrchardViewModel::toggleSound,
            onDwellTargetsChanged = bladeOrchardViewModel::setDwellTargets,
            onExitHome = {
                bladeOrchardViewModel.stopMatchLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_BONK_BURROW_SETUP) { entry ->
        val bonkBurrowViewModel: BonkBurrowViewModel = viewModel(entry)
        val bonkBurrowState by bonkBurrowViewModel.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.BONK_BURROW) { checkedIn ->
            bonkBurrowViewModel.applyLobbyCheckedInPlayers(checkedIn.map { it.name })
            bonkBurrowViewModel.startNewMatch()
            navController.navigate(ROUTE_BONK_BURROW_ARENA)
        }
        BonkBurrowSetupScreen(
            setup = bonkBurrowState.setup,
            onUpdateSetup = bonkBurrowViewModel::updateSetup,
            onStartMatch = {
                bonkBurrowViewModel.startNewMatch()
                navController.navigate(ROUTE_BONK_BURROW_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_BONK_BURROW_ARENA) { entry ->
        val bonkBurrowViewModel: BonkBurrowViewModel = entry.sharedGameViewModel(navController, ROUTE_BONK_BURROW_SETUP)
        val bonkBurrowState by bonkBurrowViewModel.uiState.collectAsStateWithLifecycle()
        val bonkBurrowLiveArFrame by bonkBurrowViewModel.liveArFrame.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(bonkBurrowViewModel.exitHomeEvents, bonkBurrowViewModel::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_BONK_BURROW_ARENA) { tvName ->
            val tvState by bonkBurrowViewModel.uiState.collectAsStateWithLifecycle()
            val tvFrame by bonkBurrowViewModel.liveArFrame.collectAsStateWithLifecycle()
            TvBroadcastBonkBurrowContent(state = tvState, liveArFrame = tvFrame, displayName = tvName)
        }
        BonkBurrowArenaScreen(
            state = bonkBurrowState,
            liveArFrame = bonkBurrowLiveArFrame,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = bonkBurrowViewModel::onPoseDetected,
            onLiveArFrame = bonkBurrowViewModel::updateLiveArFrame,
            onArenaSizeChanged = bonkBurrowViewModel::setArenaAspectRatio,
            onTouchBonk = bonkBurrowViewModel::onTouchBonk,
            onSkipCalibration = bonkBurrowViewModel::skipCalibration,
            onTogglePause = bonkBurrowViewModel::togglePause,
            onToggleSound = bonkBurrowViewModel::toggleSound,
            onToggleBackdrop = bonkBurrowViewModel::toggleBackdrop,
            onRematch = { bonkBurrowViewModel.startNewMatch(skipCalibration = true) },
            onExitHome = {
                bonkBurrowViewModel.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_NET_GUARDIAN_SETUP) { entry ->
        val netGuardianViewModel: NetGuardianViewModel = viewModel(entry)
        val netGuardianState by netGuardianViewModel.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.NET_GUARDIAN) { checkedIn ->
            netGuardianViewModel.applyLobbyCheckedInPlayers(checkedIn.map { it.name })
            netGuardianViewModel.startNewMatch()
            navController.navigate(ROUTE_NET_GUARDIAN_ARENA)
        }
        NetGuardianSetupScreen(
            setup = netGuardianState.setup,
            onUpdateSetup = netGuardianViewModel::updateSetup,
            onStartMatch = {
                netGuardianViewModel.startNewMatch()
                navController.navigate(ROUTE_NET_GUARDIAN_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_NET_GUARDIAN_ARENA) { entry ->
        val netGuardianViewModel: NetGuardianViewModel = entry.sharedGameViewModel(navController, ROUTE_NET_GUARDIAN_SETUP)
        val netGuardianState by netGuardianViewModel.uiState.collectAsStateWithLifecycle()
        val netGuardianLiveArFrame by netGuardianViewModel.liveArFrame.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(netGuardianViewModel.exitHomeEvents, netGuardianViewModel::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_NET_GUARDIAN_ARENA) { tvName ->
            val tvState by netGuardianViewModel.uiState.collectAsStateWithLifecycle()
            val tvFrame by netGuardianViewModel.liveArFrame.collectAsStateWithLifecycle()
            TvBroadcastNetGuardianContent(state = tvState, liveArFrame = tvFrame, displayName = tvName)
        }
        NetGuardianArenaScreen(
            state = netGuardianState,
            liveArFrame = netGuardianLiveArFrame,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = netGuardianViewModel::onPoseDetected,
            onLiveArFrame = netGuardianViewModel::updateLiveArFrame,
            onArenaSizeChanged = netGuardianViewModel::setArenaAspectRatio,
            onTouchDive = netGuardianViewModel::onTouchDive,
            onSkipCalibration = netGuardianViewModel::skipCalibration,
            onTogglePause = netGuardianViewModel::togglePause,
            onToggleSound = netGuardianViewModel::toggleSound,
            onToggleBackdrop = netGuardianViewModel::toggleBackdrop,
            onRematch = { netGuardianViewModel.startNewMatch(skipCalibration = true) },
            onExitHome = {
                netGuardianViewModel.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_BARNYARD_BLITZ_SETUP) { entry ->
        val barnyardBlitzViewModel: BarnyardBlitzViewModel = viewModel(entry)
        val barnyardBlitzState by barnyardBlitzViewModel.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.BARNYARD_BLITZ) { checkedIn ->
            barnyardBlitzViewModel.applyLobbyCheckedInPlayers(checkedIn.map { it.name })
            barnyardBlitzViewModel.startNewMatch()
            navController.navigate(ROUTE_BARNYARD_BLITZ_ARENA)
        }
        BarnyardBlitzSetupScreen(
            setup = barnyardBlitzState.setup,
            onUpdateSetup = barnyardBlitzViewModel::updateSetup,
            onStartMatch = {
                barnyardBlitzViewModel.startNewMatch()
                navController.navigate(ROUTE_BARNYARD_BLITZ_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_BARNYARD_BLITZ_ARENA) { entry ->
        val barnyardBlitzViewModel: BarnyardBlitzViewModel = entry.sharedGameViewModel(navController, ROUTE_BARNYARD_BLITZ_SETUP)
        val barnyardBlitzState by barnyardBlitzViewModel.uiState.collectAsStateWithLifecycle()
        val barnyardBlitzLiveArFrame by barnyardBlitzViewModel.liveArFrame.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(barnyardBlitzViewModel.exitHomeEvents, barnyardBlitzViewModel::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_BARNYARD_BLITZ_ARENA) { tvName ->
            val tvState by barnyardBlitzViewModel.uiState.collectAsStateWithLifecycle()
            val tvFrame by barnyardBlitzViewModel.liveArFrame.collectAsStateWithLifecycle()
            TvBroadcastBarnyardBlitzContent(state = tvState, liveArFrame = tvFrame, displayName = tvName)
        }
        BarnyardBlitzArenaScreen(
            state = barnyardBlitzState,
            liveArFrame = barnyardBlitzLiveArFrame,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = barnyardBlitzViewModel::onPoseDetected,
            onLiveArFrame = barnyardBlitzViewModel::updateLiveArFrame,
            onTouchBoost = barnyardBlitzViewModel::onTouchBoost,
            onSkipCalibration = barnyardBlitzViewModel::skipCalibration,
            onTogglePause = barnyardBlitzViewModel::togglePause,
            onToggleSound = barnyardBlitzViewModel::toggleSound,
            onToggleBackdrop = barnyardBlitzViewModel::toggleBackdrop,
            onRematch = { barnyardBlitzViewModel.startNewMatch(skipCalibration = true) },
            onExitHome = {
                barnyardBlitzViewModel.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_REFLEX_LAB_SETUP) { entry ->
        val reflexLabViewModel: ReflexLabViewModel = viewModel(entry)
        val reflexLabState by reflexLabViewModel.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.REFLEX_LAB) {
            reflexLabViewModel.startNewMatch()
            navController.navigate(ROUTE_REFLEX_LAB_ARENA)
        }
        ReflexLabSetupScreen(
            setup = reflexLabState.setup,
            onUpdateSetup = reflexLabViewModel::updateSetup,
            onStartMatch = {
                reflexLabViewModel.startNewMatch()
                navController.navigate(ROUTE_REFLEX_LAB_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_REFLEX_LAB_ARENA) { entry ->
        val reflexLabViewModel: ReflexLabViewModel = entry.sharedGameViewModel(navController, ROUTE_REFLEX_LAB_SETUP)
        val reflexLabState by reflexLabViewModel.uiState.collectAsStateWithLifecycle()
        val reflexLabLiveArFrame by reflexLabViewModel.liveArFrame.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(reflexLabViewModel.exitHomeEvents, reflexLabViewModel::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_REFLEX_LAB_ARENA) { tvName ->
            val tvState by reflexLabViewModel.uiState.collectAsStateWithLifecycle()
            val tvFrame by reflexLabViewModel.liveArFrame.collectAsStateWithLifecycle()
            TvBroadcastReflexLabContent(state = tvState, liveArFrame = tvFrame, displayName = tvName)
        }
        ReflexLabArenaScreen(
            state = reflexLabState,
            liveArFrame = reflexLabLiveArFrame,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = reflexLabViewModel::onPoseDetected,
            onLiveArFrame = reflexLabViewModel::updateLiveArFrame,
            onArenaSizeChanged = reflexLabViewModel::setArenaAspectRatio,
            onTouchInput = reflexLabViewModel::onTouchInput,
            onSkipCalibration = reflexLabViewModel::skipCalibration,
            onTogglePause = reflexLabViewModel::togglePause,
            onToggleSound = reflexLabViewModel::toggleSound,
            onToggleBackdrop = reflexLabViewModel::toggleBackdrop,
            onRematch = { reflexLabViewModel.startNewMatch(skipCalibration = true) },
            onExitHome = {
                reflexLabViewModel.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_QUIVER_QUEST_SETUP) { entry ->
        val quiverQuestViewModel: QuiverQuestViewModel = viewModel(entry)
        val quiverQuestState by quiverQuestViewModel.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.QUIVER_QUEST) { checkedIn ->
            quiverQuestViewModel.applyLobbyCheckedInPlayers(checkedIn.map { it.name })
            quiverQuestViewModel.startNewMatch()
            navController.navigate(ROUTE_QUIVER_QUEST_ARENA)
        }
        QuiverQuestSetupScreen(
            setup = quiverQuestState.setup,
            onUpdateSetup = quiverQuestViewModel::updateSetup,
            onStartMatch = {
                quiverQuestViewModel.startNewMatch()
                navController.navigate(ROUTE_QUIVER_QUEST_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_QUIVER_QUEST_ARENA) { entry ->
        val quiverQuestViewModel: QuiverQuestViewModel = entry.sharedGameViewModel(navController, ROUTE_QUIVER_QUEST_SETUP)
        val quiverQuestState by quiverQuestViewModel.uiState.collectAsStateWithLifecycle()
        val quiverQuestLiveArFrame by quiverQuestViewModel.liveArFrame.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(quiverQuestViewModel.exitHomeEvents, quiverQuestViewModel::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_QUIVER_QUEST_ARENA) { tvName ->
            val tvState by quiverQuestViewModel.uiState.collectAsStateWithLifecycle()
            val tvFrame by quiverQuestViewModel.liveArFrame.collectAsStateWithLifecycle()
            TvBroadcastQuiverQuestContent(state = tvState, liveArFrame = tvFrame, displayName = tvName)
        }
        QuiverQuestArenaScreen(
            state = quiverQuestState,
            liveArFrame = quiverQuestLiveArFrame,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = quiverQuestViewModel::onPoseDetected,
            onLiveArFrame = quiverQuestViewModel::updateLiveArFrame,
            onArenaSizeChanged = quiverQuestViewModel::setArenaAspectRatio,
            onTouchShoot = quiverQuestViewModel::onTouchShoot,
            onSkipCalibration = quiverQuestViewModel::skipCalibration,
            onTogglePause = quiverQuestViewModel::togglePause,
            onToggleSound = quiverQuestViewModel::toggleSound,
            onToggleBackdrop = quiverQuestViewModel::toggleBackdrop,
            onRematch = { quiverQuestViewModel.startNewMatch(skipCalibration = true) },
            onExitHome = {
                quiverQuestViewModel.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_SKETCH_INVADERS_SETUP) { entry ->
        val sketchInvadersViewModel: SketchInvadersViewModel = viewModel(entry)
        val sketchInvadersState by sketchInvadersViewModel.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.SKETCH_INVADERS) {
            sketchInvadersViewModel.startNewMatch()
            navController.navigate(ROUTE_SKETCH_INVADERS_ARENA)
        }
        SketchInvadersSetupScreen(
            setup = sketchInvadersState.setup,
            onUpdateSetup = sketchInvadersViewModel::updateSetup,
            onStartMatch = {
                sketchInvadersViewModel.startNewMatch()
                navController.navigate(ROUTE_SKETCH_INVADERS_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_SKETCH_INVADERS_ARENA) { entry ->
        val sketchInvadersViewModel: SketchInvadersViewModel = entry.sharedGameViewModel(navController, ROUTE_SKETCH_INVADERS_SETUP)
        val sketchInvadersState by sketchInvadersViewModel.uiState.collectAsStateWithLifecycle()
        val sketchInvadersLiveArFrame by sketchInvadersViewModel.liveArFrame.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(sketchInvadersViewModel.exitHomeEvents, sketchInvadersViewModel::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_SKETCH_INVADERS_ARENA) { tvName ->
            val tvState by sketchInvadersViewModel.uiState.collectAsStateWithLifecycle()
            val tvFrame by sketchInvadersViewModel.liveArFrame.collectAsStateWithLifecycle()
            TvBroadcastSketchInvadersContent(state = tvState, liveArFrame = tvFrame, displayName = tvName)
        }
        SketchInvadersArenaScreen(
            state = sketchInvadersState,
            liveArFrame = sketchInvadersLiveArFrame,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = sketchInvadersViewModel::onPoseDetected,
            onLiveArFrame = sketchInvadersViewModel::updateLiveArFrame,
            onArenaSizeChanged = sketchInvadersViewModel::setArenaAspectRatio,
            onTouchControl = sketchInvadersViewModel::onTouchControl,
            onSkipCalibration = sketchInvadersViewModel::skipCalibration,
            onTogglePause = sketchInvadersViewModel::togglePause,
            onToggleSound = sketchInvadersViewModel::toggleSound,
            onToggleBackdrop = sketchInvadersViewModel::toggleBackdrop,
            onRematch = { sketchInvadersViewModel.startNewMatch(skipCalibration = true) },
            onExitHome = {
                sketchInvadersViewModel.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_AIRSLASH_SETUP) { entry ->
        val airSlashViewModel: AirSlashViewModel = viewModel(entry)
        val airSlashSetupConfig by airSlashViewModel.setupConfig.collectAsStateWithLifecycle()
        val airSlashState by airSlashViewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(airSlashViewModel, displayName) {
            displayName?.takeIf { it.isNotBlank() }?.let(airSlashViewModel::seedDefaultPlayerName)
        }
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.AIRSLASH) { checkedIn ->
            airSlashViewModel.applyLobbyCheckedInPlayers(checkedIn.map { it.name })
            airSlashViewModel.startNewSession()
            navController.navigate(ROUTE_AIRSLASH_ARENA)
        }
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

    composable(ROUTE_AIRSLASH_ARENA) { entry ->
        val airSlashViewModel: AirSlashViewModel = entry.sharedGameViewModel(navController, ROUTE_AIRSLASH_SETUP)
        val airSlashState by airSlashViewModel.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_AIRSLASH_ARENA) { tvName ->
            val tvState by airSlashViewModel.uiState.collectAsStateWithLifecycle()
            TvBroadcastAirSlashContent(state = tvState, displayName = tvName)
        }
        AirSlashArenaScreen(
            state = airSlashState,
            settings = settings,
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

    arcadeStarterPackRoutes(
        navController = navController,
        settingsFlow = settingsFlow,
        tvBroadcastRegistry = tvBroadcastRegistry,
        lobbyLaunchEvents = lobbyLaunchEvents
    )
}
