package com.kodersoft

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.tv.RegisterTvBroadcast
import com.kodersoft.core.tv.TvBroadcastCourtKingsContent
import com.kodersoft.core.tv.TvBroadcastCourtSwingContent
import com.kodersoft.core.tv.TvBroadcastGridironRushContent
import com.kodersoft.core.tv.TvBroadcastKartWheelersContent
import com.kodersoft.core.tv.TvBroadcastNeonGrindContent
import com.kodersoft.core.tv.TvBroadcastRegistry
import com.kodersoft.core.tv.TvBroadcastRooftopRunnerContent
import com.kodersoft.core.tv.TvBroadcastSlapshotBlitzContent
import com.kodersoft.core.tv.TvBroadcastStuntShotContent
import com.kodersoft.core.tv.TvBroadcastTurboSprintContent
import com.kodersoft.core.tv.TvBroadcastWingsuitDropContent
import com.kodersoft.core.tv.TvLobbyGame
import com.kodersoft.games.courtkings.CourtKingsArenaCallbacks
import com.kodersoft.games.courtkings.CourtKingsArenaScreen
import com.kodersoft.games.courtkings.CourtKingsSetupScreen
import com.kodersoft.games.courtkings.CourtKingsViewModel
import com.kodersoft.games.courtswing.CourtSwingArenaCallbacks
import com.kodersoft.games.courtswing.CourtSwingArenaScreen
import com.kodersoft.games.courtswing.CourtSwingSetupScreen
import com.kodersoft.games.courtswing.CourtSwingViewModel
import com.kodersoft.games.gridironrush.GridironArenaCallbacks
import com.kodersoft.games.gridironrush.GridironRushArenaScreen
import com.kodersoft.games.gridironrush.GridironRushSetupScreen
import com.kodersoft.games.gridironrush.GridironRushViewModel
import com.kodersoft.games.kartwheelers.KartArenaCallbacks
import com.kodersoft.games.kartwheelers.KartWheelersArenaScreen
import com.kodersoft.games.kartwheelers.KartWheelersSetupScreen
import com.kodersoft.games.kartwheelers.KartWheelersViewModel
import com.kodersoft.games.rooftoprunner.RooftopArenaCallbacks
import com.kodersoft.games.rooftoprunner.RooftopRunnerArenaScreen
import com.kodersoft.games.rooftoprunner.RooftopRunnerSetupScreen
import com.kodersoft.games.rooftoprunner.RooftopRunnerViewModel
import com.kodersoft.games.turbosprint.TurboSprintArenaCallbacks
import com.kodersoft.games.turbosprint.TurboSprintArenaScreen
import com.kodersoft.games.turbosprint.TurboSprintSetupScreen
import com.kodersoft.games.turbosprint.TurboSprintViewModel
import com.kodersoft.games.neongrind.NeonGrindArenaCallbacks
import com.kodersoft.games.neongrind.NeonGrindArenaScreen
import com.kodersoft.games.neongrind.NeonGrindSetupScreen
import com.kodersoft.games.neongrind.NeonGrindViewModel
import com.kodersoft.games.wingsuitdrop.WingsuitArenaCallbacks
import com.kodersoft.games.wingsuitdrop.WingsuitDropArenaScreen
import com.kodersoft.games.wingsuitdrop.WingsuitDropSetupScreen
import com.kodersoft.games.wingsuitdrop.WingsuitDropViewModel
import com.kodersoft.games.registry.GameId
import com.kodersoft.games.slapshotblitz.SlapshotArenaCallbacks
import com.kodersoft.games.slapshotblitz.SlapshotBlitzArenaScreen
import com.kodersoft.games.slapshotblitz.SlapshotBlitzSetupScreen
import com.kodersoft.games.slapshotblitz.SlapshotBlitzViewModel
import com.kodersoft.games.stuntshotarena.StuntShotArenaCallbacks
import com.kodersoft.games.stuntshotarena.StuntShotArenaScreen
import com.kodersoft.games.stuntshotarena.StuntShotArenaSetupScreen
import com.kodersoft.games.stuntshotarena.StuntShotArenaViewModel
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

internal fun sportsActionSetupRoute(gameId: GameId): String? = when (gameId) {
    GameId.SLAPSHOT_BLITZ -> ROUTE_SLAPSHOT_BLITZ_SETUP
    GameId.COURT_SWING -> ROUTE_COURT_SWING_SETUP
    GameId.STUNT_SHOT_ARENA -> ROUTE_STUNT_SHOT_SETUP
    GameId.COURT_KINGS -> ROUTE_COURT_KINGS_SETUP
    GameId.GRIDIRON_RUSH -> ROUTE_GRIDIRON_RUSH_SETUP
    GameId.NEON_GRIND -> ROUTE_NEON_GRIND_SETUP
    GameId.WINGSUIT_DROP -> ROUTE_WINGSUIT_DROP_SETUP
    GameId.KART_WHEELERS -> ROUTE_KART_WHEELERS_SETUP
    GameId.ROOFTOP_RUNNER -> ROUTE_ROOFTOP_RUNNER_SETUP
    GameId.TURBO_SPRINT -> ROUTE_TURBO_SPRINT_SETUP
    else -> null
}

internal fun NavGraphBuilder.sportsActionGameRoutes(
    navController: NavHostController,
    settingsFlow: StateFlow<AppSettings>,
    tvBroadcastRegistry: TvBroadcastRegistry,
    lobbyLaunchEvents: SharedFlow<LobbyLaunchRequest>
) {
    composable(ROUTE_SLAPSHOT_BLITZ_SETUP) { entry ->
        val vm: SlapshotBlitzViewModel = viewModel(entry)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.SLAPSHOT_BLITZ) {
            vm.startNewMatch(skipCalibration = false)
            navController.navigate(ROUTE_SLAPSHOT_BLITZ_ARENA)
        }
        SlapshotBlitzSetupScreen(
            setup = uiState.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch(skipCalibration = false)
                navController.navigate(ROUTE_SLAPSHOT_BLITZ_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }
    composable(ROUTE_SLAPSHOT_BLITZ_ARENA) { entry ->
        val vm: SlapshotBlitzViewModel = entry.sharedGameViewModel(navController, ROUTE_SLAPSHOT_BLITZ_SETUP)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        LaunchedEffect(vm) {
            vm.exitHomeEvents.collect { navController.popBackStack(ROUTE_HOME, inclusive = false) }
        }
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_SLAPSHOT_BLITZ_ARENA) { tvName ->
            TvBroadcastSlapshotBlitzContent(state = uiState, displayName = tvName)
        }
        SlapshotBlitzArenaScreen(
            state = uiState,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            callbacks = SlapshotArenaCallbacks(
                onPoseFrame = vm::onPoseFrame,
                onTouchShot = vm::onTouchShot,
                onSkipCalibration = vm::skipCalibration,
                onTogglePause = vm::togglePause,
                onToggleSound = vm::toggleSound,
                onRematch = { vm.startNewMatch(skipCalibration = true) },
                onExitHome = { navController.popBackStack(ROUTE_HOME, inclusive = false) }
            )
        )
    }
    composable(ROUTE_COURT_SWING_SETUP) { entry ->
        val vm: CourtSwingViewModel = viewModel(entry)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.COURT_SWING) {
            vm.startNewMatch(skipCalibration = false)
            navController.navigate(ROUTE_COURT_SWING_ARENA)
        }
        CourtSwingSetupScreen(
            setup = uiState.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch(skipCalibration = false)
                navController.navigate(ROUTE_COURT_SWING_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }
    composable(ROUTE_COURT_SWING_ARENA) { entry ->
        val vm: CourtSwingViewModel = entry.sharedGameViewModel(navController, ROUTE_COURT_SWING_SETUP)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        LaunchedEffect(vm) {
            vm.exitHomeEvents.collect { navController.popBackStack(ROUTE_HOME, inclusive = false) }
        }
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_COURT_SWING_ARENA) { tvName ->
            TvBroadcastCourtSwingContent(state = uiState, displayName = tvName)
        }
        CourtSwingArenaScreen(
            state = uiState,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            callbacks = CourtSwingArenaCallbacks(
                onPoseFrame = vm::onPoseFrame,
                onTouchAction = vm::onTouchAction,
                onSkipCalibration = vm::skipCalibration,
                onTogglePause = vm::togglePause,
                onToggleSound = vm::toggleSound,
                onRematch = { vm.startNewMatch(skipCalibration = true) },
                onExitHome = { navController.popBackStack(ROUTE_HOME, inclusive = false) }
            )
        )
    }
    composable(ROUTE_STUNT_SHOT_SETUP) { entry ->
        val vm: StuntShotArenaViewModel = viewModel(entry)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.STUNT_SHOT_ARENA) {
            vm.startNewMatch(skipCalibration = false)
            navController.navigate(ROUTE_STUNT_SHOT_ARENA)
        }
        StuntShotArenaSetupScreen(
            setup = uiState.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch(skipCalibration = false)
                navController.navigate(ROUTE_STUNT_SHOT_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }
    composable(ROUTE_STUNT_SHOT_ARENA) { entry ->
        val vm: StuntShotArenaViewModel = entry.sharedGameViewModel(navController, ROUTE_STUNT_SHOT_SETUP)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        LaunchedEffect(vm) {
            vm.exitHomeEvents.collect { navController.popBackStack(ROUTE_HOME, inclusive = false) }
        }
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_STUNT_SHOT_ARENA) { tvName ->
            TvBroadcastStuntShotContent(state = uiState, displayName = tvName)
        }
        StuntShotArenaScreen(
            state = uiState,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            callbacks = StuntShotArenaCallbacks(
                onPoseFrame = vm::onPoseFrame,
                onTouchThrow = vm::onTouchThrow,
                onSkipCalibration = vm::skipCalibration,
                onTogglePause = vm::togglePause,
                onToggleSound = vm::toggleSound,
                onRematch = { vm.startNewMatch(skipCalibration = true) },
                onExitHome = { navController.popBackStack(ROUTE_HOME, inclusive = false) }
            )
        )
    }
    composable(ROUTE_COURT_KINGS_SETUP) { entry ->
        val vm: CourtKingsViewModel = viewModel(entry)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.COURT_KINGS) {
            vm.startNewMatch(skipCalibration = false)
            navController.navigate(ROUTE_COURT_KINGS_ARENA)
        }
        CourtKingsSetupScreen(
            setup = uiState.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch(skipCalibration = false)
                navController.navigate(ROUTE_COURT_KINGS_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }
    composable(ROUTE_COURT_KINGS_ARENA) { entry ->
        val vm: CourtKingsViewModel = entry.sharedGameViewModel(navController, ROUTE_COURT_KINGS_SETUP)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        LaunchedEffect(vm) {
            vm.exitHomeEvents.collect { navController.popBackStack(ROUTE_HOME, inclusive = false) }
        }
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_COURT_KINGS_ARENA) { tvName ->
            TvBroadcastCourtKingsContent(state = uiState, displayName = tvName)
        }
        CourtKingsArenaScreen(
            state = uiState,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            callbacks = CourtKingsArenaCallbacks(
                onPoseFrame = vm::onPoseFrame,
                onTouchAction = vm::onTouchAction,
                onSkipCalibration = vm::skipCalibration,
                onTogglePause = vm::togglePause,
                onToggleSound = vm::toggleSound,
                onRematch = { vm.startNewMatch(skipCalibration = true) },
                onExitHome = { navController.popBackStack(ROUTE_HOME, inclusive = false) }
            )
        )
    }
    composable(ROUTE_GRIDIRON_RUSH_SETUP) { entry ->
        val vm: GridironRushViewModel = viewModel(entry)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.GRIDIRON_RUSH) {
            vm.startNewMatch(skipCalibration = false)
            navController.navigate(ROUTE_GRIDIRON_RUSH_ARENA)
        }
        GridironRushSetupScreen(
            setup = uiState.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch(skipCalibration = false)
                navController.navigate(ROUTE_GRIDIRON_RUSH_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }
    composable(ROUTE_GRIDIRON_RUSH_ARENA) { entry ->
        val vm: GridironRushViewModel = entry.sharedGameViewModel(navController, ROUTE_GRIDIRON_RUSH_SETUP)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        LaunchedEffect(vm) {
            vm.exitHomeEvents.collect { navController.popBackStack(ROUTE_HOME, inclusive = false) }
        }
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_GRIDIRON_RUSH_ARENA) { tvName ->
            TvBroadcastGridironRushContent(state = uiState, displayName = tvName)
        }
        GridironRushArenaScreen(
            state = uiState,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            callbacks = GridironArenaCallbacks(
                onPoseFrame = vm::onPoseFrame,
                onTouchAction = vm::onTouchAction,
                onSkipCalibration = vm::skipCalibration,
                onTogglePause = vm::togglePause,
                onToggleSound = vm::toggleSound,
                onRematch = { vm.startNewMatch(skipCalibration = true) },
                onExitHome = { navController.popBackStack(ROUTE_HOME, inclusive = false) }
            )
        )
    }
    composable(ROUTE_NEON_GRIND_SETUP) { entry ->
        val vm: NeonGrindViewModel = viewModel(entry)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.NEON_GRIND) {
            vm.startNewMatch(skipCalibration = false)
            navController.navigate(ROUTE_NEON_GRIND_ARENA)
        }
        NeonGrindSetupScreen(
            setup = uiState.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch(skipCalibration = false)
                navController.navigate(ROUTE_NEON_GRIND_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }
    composable(ROUTE_NEON_GRIND_ARENA) { entry ->
        val vm: NeonGrindViewModel = entry.sharedGameViewModel(navController, ROUTE_NEON_GRIND_SETUP)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        LaunchedEffect(vm) {
            vm.exitHomeEvents.collect { navController.popBackStack(ROUTE_HOME, inclusive = false) }
        }
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_NEON_GRIND_ARENA) { tvName ->
            TvBroadcastNeonGrindContent(state = uiState, displayName = tvName)
        }
        NeonGrindArenaScreen(
            state = uiState,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            callbacks = NeonGrindArenaCallbacks(
                onPoseFrame = vm::onPoseFrame,
                onTouchAction = vm::onTouchAction,
                onSkipCalibration = vm::skipCalibration,
                onTogglePause = vm::togglePause,
                onToggleSound = vm::toggleSound,
                onRematch = { vm.startNewMatch(skipCalibration = true) },
                onExitHome = { navController.popBackStack(ROUTE_HOME, inclusive = false) }
            )
        )
    }
    composable(ROUTE_WINGSUIT_DROP_SETUP) { entry ->
        val vm: WingsuitDropViewModel = viewModel(entry)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.WINGSUIT_DROP) {
            vm.startNewMatch(skipCalibration = false)
            navController.navigate(ROUTE_WINGSUIT_DROP_ARENA)
        }
        WingsuitDropSetupScreen(
            setup = uiState.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch(skipCalibration = false)
                navController.navigate(ROUTE_WINGSUIT_DROP_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }
    composable(ROUTE_WINGSUIT_DROP_ARENA) { entry ->
        val vm: WingsuitDropViewModel = entry.sharedGameViewModel(navController, ROUTE_WINGSUIT_DROP_SETUP)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        LaunchedEffect(vm) {
            vm.exitHomeEvents.collect { navController.popBackStack(ROUTE_HOME, inclusive = false) }
        }
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_WINGSUIT_DROP_ARENA) { tvName ->
            TvBroadcastWingsuitDropContent(state = uiState, displayName = tvName)
        }
        WingsuitDropArenaScreen(
            state = uiState,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            callbacks = WingsuitArenaCallbacks(
                onPoseFrame = vm::onPoseFrame,
                onTouchAction = vm::onTouchAction,
                onSkipCalibration = vm::skipCalibration,
                onTogglePause = vm::togglePause,
                onToggleSound = vm::toggleSound,
                onRematch = { vm.startNewMatch(skipCalibration = true) },
                onExitHome = { navController.popBackStack(ROUTE_HOME, inclusive = false) }
            )
        )
    }
    composable(ROUTE_KART_WHEELERS_SETUP) { entry ->
        val vm: KartWheelersViewModel = viewModel(entry)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.KART_WHEELERS) {
            vm.startNewMatch(skipCalibration = false)
            navController.navigate(ROUTE_KART_WHEELERS_ARENA)
        }
        KartWheelersSetupScreen(
            setup = uiState.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch(skipCalibration = false)
                navController.navigate(ROUTE_KART_WHEELERS_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }
    composable(ROUTE_KART_WHEELERS_ARENA) { entry ->
        val vm: KartWheelersViewModel = entry.sharedGameViewModel(navController, ROUTE_KART_WHEELERS_SETUP)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        LaunchedEffect(vm) {
            vm.exitHomeEvents.collect { navController.popBackStack(ROUTE_HOME, inclusive = false) }
        }
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_KART_WHEELERS_ARENA) { tvName ->
            TvBroadcastKartWheelersContent(state = uiState, displayName = tvName)
        }
        KartWheelersArenaScreen(
            state = uiState,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            callbacks = KartArenaCallbacks(
                onPoseFrame = vm::onPoseFrame,
                onTouchAction = vm::onTouchAction,
                onSkipCalibration = vm::skipCalibration,
                onTogglePause = vm::togglePause,
                onToggleSound = vm::toggleSound,
                onRematch = { vm.startNewMatch(skipCalibration = true) },
                onExitHome = { navController.popBackStack(ROUTE_HOME, inclusive = false) }
            )
        )
    }
    composable(ROUTE_ROOFTOP_RUNNER_SETUP) { entry ->
        val vm: RooftopRunnerViewModel = viewModel(entry)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.ROOFTOP_RUNNER) {
            vm.startNewMatch(skipCalibration = false)
            navController.navigate(ROUTE_ROOFTOP_RUNNER_ARENA)
        }
        RooftopRunnerSetupScreen(
            setup = uiState.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch(skipCalibration = false)
                navController.navigate(ROUTE_ROOFTOP_RUNNER_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }
    composable(ROUTE_ROOFTOP_RUNNER_ARENA) { entry ->
        val vm: RooftopRunnerViewModel = entry.sharedGameViewModel(navController, ROUTE_ROOFTOP_RUNNER_SETUP)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        LaunchedEffect(vm) {
            vm.exitHomeEvents.collect { navController.popBackStack(ROUTE_HOME, inclusive = false) }
        }
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_ROOFTOP_RUNNER_ARENA) { tvName ->
            TvBroadcastRooftopRunnerContent(state = uiState, displayName = tvName)
        }
        RooftopRunnerArenaScreen(
            state = uiState,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            callbacks = RooftopArenaCallbacks(
                onPoseFrame = vm::onPoseFrame,
                onTouchAction = vm::onTouchAction,
                onSkipCalibration = vm::skipCalibration,
                onTogglePause = vm::togglePause,
                onToggleSound = vm::toggleSound,
                onRematch = { vm.startNewMatch(skipCalibration = true) },
                onExitHome = { navController.popBackStack(ROUTE_HOME, inclusive = false) }
            )
        )
    }
    composable(ROUTE_TURBO_SPRINT_SETUP) { entry ->
        val vm: TurboSprintViewModel = viewModel(entry)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.TURBO_SPRINT) {
            vm.startNewMatch(skipCalibration = false)
            navController.navigate(ROUTE_TURBO_SPRINT_ARENA)
        }
        TurboSprintSetupScreen(
            setup = uiState.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch(skipCalibration = false)
                navController.navigate(ROUTE_TURBO_SPRINT_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }
    composable(ROUTE_TURBO_SPRINT_ARENA) { entry ->
        val vm: TurboSprintViewModel = entry.sharedGameViewModel(navController, ROUTE_TURBO_SPRINT_SETUP)
        val uiState by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        LaunchedEffect(vm) {
            vm.exitHomeEvents.collect { navController.popBackStack(ROUTE_HOME, inclusive = false) }
        }
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_TURBO_SPRINT_ARENA) { tvName ->
            TvBroadcastTurboSprintContent(state = uiState, displayName = tvName)
        }
        TurboSprintArenaScreen(
            state = uiState,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            callbacks = TurboSprintArenaCallbacks(
                onPoseFrame = vm::onPoseFrame,
                onTouchAction = vm::onTouchAction,
                onSkipCalibration = vm::skipCalibration,
                onTogglePause = vm::togglePause,
                onToggleSound = vm::toggleSound,
                onRematch = { vm.startNewMatch(skipCalibration = true) },
                onExitHome = { navController.popBackStack(ROUTE_HOME, inclusive = false) }
            )
        )
    }
}
