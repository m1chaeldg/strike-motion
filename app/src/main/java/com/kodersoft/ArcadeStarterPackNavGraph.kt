package com.kodersoft

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.tv.RegisterTvBroadcast
import com.kodersoft.core.tv.TvBroadcastChompFrenzyContent
import com.kodersoft.core.tv.TvBroadcastClankBrawlersContent
import com.kodersoft.core.tv.TvBroadcastConstellationContent
import com.kodersoft.core.tv.TvBroadcastFlameHopContent
import com.kodersoft.core.tv.TvBroadcastFourInARowContent
import com.kodersoft.core.tv.TvBroadcastHoopStreakContent
import com.kodersoft.core.tv.TvBroadcastJumpTriviaContent
import com.kodersoft.core.tv.TvBroadcastMazeChomperContent
import com.kodersoft.core.tv.TvBroadcastPoseMimicContent
import com.kodersoft.core.tv.TvBroadcastPuddleHopperContent
import com.kodersoft.core.tv.TvBroadcastRegistry
import com.kodersoft.core.tv.TvBroadcastSkyAlphabetContent
import com.kodersoft.core.tv.TvBroadcastSkyGliderContent
import com.kodersoft.core.tv.TvBroadcastSluggerDerbyContent
import com.kodersoft.core.tv.TvBroadcastSwipe2048Content
import com.kodersoft.core.tv.TvLobbyGame
import com.kodersoft.games.chompfrenzy.ChompFrenzyArenaScreen
import com.kodersoft.games.chompfrenzy.ChompFrenzySetupScreen
import com.kodersoft.games.chompfrenzy.ChompFrenzyViewModel
import com.kodersoft.games.clankbrawlers.ClankBrawlersArenaScreen
import com.kodersoft.games.clankbrawlers.ClankBrawlersSetupScreen
import com.kodersoft.games.clankbrawlers.ClankBrawlersViewModel
import com.kodersoft.games.constellationmatch.ConstellationArenaScreen
import com.kodersoft.games.constellationmatch.ConstellationSetupScreen
import com.kodersoft.games.constellationmatch.ConstellationViewModel
import com.kodersoft.games.flamehop.FlameHopArenaScreen
import com.kodersoft.games.flamehop.FlameHopSetupScreen
import com.kodersoft.games.flamehop.FlameHopViewModel
import com.kodersoft.games.fourinarow.FourInARowArenaScreen
import com.kodersoft.games.fourinarow.FourInARowSetupScreen
import com.kodersoft.games.fourinarow.FourInARowViewModel
import com.kodersoft.games.hoopstreak.HoopStreakArenaScreen
import com.kodersoft.games.hoopstreak.HoopStreakSetupScreen
import com.kodersoft.games.hoopstreak.HoopStreakViewModel
import com.kodersoft.games.jumptrivia.JumpTriviaArenaScreen
import com.kodersoft.games.jumptrivia.JumpTriviaSetupScreen
import com.kodersoft.games.jumptrivia.JumpTriviaViewModel
import com.kodersoft.games.mazechomper.MazeChomperArenaScreen
import com.kodersoft.games.mazechomper.MazeChomperSetupScreen
import com.kodersoft.games.mazechomper.MazeChomperViewModel
import com.kodersoft.games.posemimic.PoseMimicArenaScreen
import com.kodersoft.games.posemimic.PoseMimicSetupScreen
import com.kodersoft.games.posemimic.PoseMimicViewModel
import com.kodersoft.games.puddlehopper.PuddleHopperArenaScreen
import com.kodersoft.games.puddlehopper.PuddleHopperSetupScreen
import com.kodersoft.games.puddlehopper.PuddleHopperViewModel
import com.kodersoft.games.skyalphabet.SkyAlphabetArenaScreen
import com.kodersoft.games.skyalphabet.SkyAlphabetSetupScreen
import com.kodersoft.games.skyalphabet.SkyAlphabetViewModel
import com.kodersoft.games.skyglider.SkyGliderArenaScreen
import com.kodersoft.games.skyglider.SkyGliderSetupScreen
import com.kodersoft.games.skyglider.SkyGliderViewModel
import com.kodersoft.games.sluggerderby.SluggerDerbyArenaScreen
import com.kodersoft.games.sluggerderby.SluggerDerbySetupScreen
import com.kodersoft.games.sluggerderby.SluggerDerbyViewModel
import com.kodersoft.games.swipe2048.Swipe2048ArenaScreen
import com.kodersoft.games.swipe2048.Swipe2048SetupScreen
import com.kodersoft.games.swipe2048.Swipe2048ViewModel
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

internal fun NavGraphBuilder.arcadeStarterPackRoutes(
    navController: NavHostController,
    settingsFlow: StateFlow<AppSettings>,
    tvBroadcastRegistry: TvBroadcastRegistry,
    lobbyLaunchEvents: SharedFlow<LobbyLaunchRequest>
) {
    composable(ROUTE_MAZE_CHOMPER_SETUP) { entry ->
        val vm: MazeChomperViewModel = viewModel(entry)
        val state by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.MAZE_CHOMPER) {
            vm.startNewMatch()
            navController.navigate(ROUTE_MAZE_CHOMPER_ARENA)
        }
        MazeChomperSetupScreen(
            setup = state.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch()
                navController.navigate(ROUTE_MAZE_CHOMPER_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_MAZE_CHOMPER_ARENA) { entry ->
        val vm: MazeChomperViewModel = entry.sharedGameViewModel(navController, ROUTE_MAZE_CHOMPER_SETUP)
        val state by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(vm.exitHomeEvents, vm::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_MAZE_CHOMPER_ARENA) { tvName ->
            val tvState by vm.uiState.collectAsStateWithLifecycle()
            TvBroadcastMazeChomperContent(state = tvState, displayName = tvName)
        }
        MazeChomperArenaScreen(
            state = state,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = vm::onPoseDetected,
            onTouchDirection = vm::onTouchDirection,
            onTouchJump = vm::onTouchJump,
            onSkipCalibration = vm::skipCalibration,
            onTogglePause = vm::togglePause,
            onToggleSound = vm::toggleSound,
            onRematch = { vm.startNewMatch(skipCalibration = true) },
            onExitHome = {
                vm.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_CLANK_BRAWLERS_SETUP) { entry ->
        val vm: ClankBrawlersViewModel = viewModel(entry)
        val state by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.CLANK_BRAWLERS) {
            vm.startNewMatch()
            navController.navigate(ROUTE_CLANK_BRAWLERS_ARENA)
        }
        ClankBrawlersSetupScreen(
            setup = state.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch()
                navController.navigate(ROUTE_CLANK_BRAWLERS_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_CLANK_BRAWLERS_ARENA) { entry ->
        val vm: ClankBrawlersViewModel = entry.sharedGameViewModel(navController, ROUTE_CLANK_BRAWLERS_SETUP)
        val state by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(vm.exitHomeEvents, vm::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_CLANK_BRAWLERS_ARENA) { tvName ->
            val tvState by vm.uiState.collectAsStateWithLifecycle()
            TvBroadcastClankBrawlersContent(state = tvState, displayName = tvName)
        }
        ClankBrawlersArenaScreen(
            state = state,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = vm::onPoseDetected,
            onArenaSizeChanged = vm::setArenaAspectRatio,
            onTouchPunch = vm::onTouchPunch,
            onSkipCalibration = vm::skipCalibration,
            onTogglePause = vm::togglePause,
            onToggleSound = vm::toggleSound,
            onRematch = { vm.startNewMatch(skipCalibration = true) },
            onExitHome = {
                vm.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_HOOP_STREAK_SETUP) { entry ->
        val vm: HoopStreakViewModel = viewModel(entry)
        val state by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.HOOP_STREAK) {
            vm.startNewMatch()
            navController.navigate(ROUTE_HOOP_STREAK_ARENA)
        }
        HoopStreakSetupScreen(
            setup = state.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch()
                navController.navigate(ROUTE_HOOP_STREAK_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_HOOP_STREAK_ARENA) { entry ->
        val vm: HoopStreakViewModel = entry.sharedGameViewModel(navController, ROUTE_HOOP_STREAK_SETUP)
        val state by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(vm.exitHomeEvents, vm::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_HOOP_STREAK_ARENA) { tvName ->
            val tvState by vm.uiState.collectAsStateWithLifecycle()
            TvBroadcastHoopStreakContent(state = tvState, displayName = tvName)
        }
        HoopStreakArenaScreen(
            state = state,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = vm::onPoseDetected,
            onTouchShoot = vm::onTouchShoot,
            onSkipCalibration = vm::skipCalibration,
            onTogglePause = vm::togglePause,
            onToggleSound = vm::toggleSound,
            onRematch = { vm.startNewMatch(skipCalibration = true) },
            onExitHome = {
                vm.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_SLUGGER_DERBY_SETUP) { entry ->
        val vm: SluggerDerbyViewModel = viewModel(entry)
        val state by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.SLUGGER_DERBY) {
            vm.startNewMatch()
            navController.navigate(ROUTE_SLUGGER_DERBY_ARENA)
        }
        SluggerDerbySetupScreen(
            setup = state.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch()
                navController.navigate(ROUTE_SLUGGER_DERBY_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_SLUGGER_DERBY_ARENA) { entry ->
        val vm: SluggerDerbyViewModel = entry.sharedGameViewModel(navController, ROUTE_SLUGGER_DERBY_SETUP)
        val state by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(vm.exitHomeEvents, vm::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_SLUGGER_DERBY_ARENA) { tvName ->
            val tvState by vm.uiState.collectAsStateWithLifecycle()
            TvBroadcastSluggerDerbyContent(state = tvState, displayName = tvName)
        }
        SluggerDerbyArenaScreen(
            state = state,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = vm::onPoseDetected,
            onTouchSwing = vm::onTouchSwing,
            onSkipCalibration = vm::skipCalibration,
            onTogglePause = vm::togglePause,
            onToggleSound = vm::toggleSound,
            onRematch = { vm.startNewMatch(skipCalibration = true) },
            onExitHome = {
                vm.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_SKY_GLIDER_SETUP) { entry ->
        val vm: SkyGliderViewModel = viewModel(entry)
        val state by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.SKY_GLIDER) {
            vm.startNewMatch()
            navController.navigate(ROUTE_SKY_GLIDER_ARENA)
        }
        SkyGliderSetupScreen(
            setup = state.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch()
                navController.navigate(ROUTE_SKY_GLIDER_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_SKY_GLIDER_ARENA) { entry ->
        val vm: SkyGliderViewModel = entry.sharedGameViewModel(navController, ROUTE_SKY_GLIDER_SETUP)
        val state by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(vm.exitHomeEvents, vm::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_SKY_GLIDER_ARENA) { tvName ->
            val tvState by vm.uiState.collectAsStateWithLifecycle()
            TvBroadcastSkyGliderContent(state = tvState, displayName = tvName)
        }
        SkyGliderArenaScreen(
            state = state,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = vm::onPoseDetected,
            onTouchSteer = vm::onTouchSteer,
            onSkipCalibration = vm::skipCalibration,
            onTogglePause = vm::togglePause,
            onToggleSound = vm::toggleSound,
            onRematch = { vm.startNewMatch(skipCalibration = true) },
            onExitHome = {
                vm.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_POSE_MIMIC_SETUP) { entry ->
        val vm: PoseMimicViewModel = viewModel(entry)
        val state by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.POSE_MIMIC) {
            vm.startNewMatch()
            navController.navigate(ROUTE_POSE_MIMIC_ARENA)
        }
        PoseMimicSetupScreen(
            setup = state.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch()
                navController.navigate(ROUTE_POSE_MIMIC_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_POSE_MIMIC_ARENA) { entry ->
        val vm: PoseMimicViewModel = entry.sharedGameViewModel(navController, ROUTE_POSE_MIMIC_SETUP)
        val state by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(vm.exitHomeEvents, vm::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_POSE_MIMIC_ARENA) { tvName ->
            val tvState by vm.uiState.collectAsStateWithLifecycle()
            TvBroadcastPoseMimicContent(state = tvState, displayName = tvName)
        }
        PoseMimicArenaScreen(
            state = state,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = vm::onPoseDetected,
            onTouchMatch = vm::onTouchMatch,
            onSkipCalibration = vm::skipCalibration,
            onTogglePause = vm::togglePause,
            onToggleSound = vm::toggleSound,
            onRematch = { vm.startNewMatch(skipCalibration = true) },
            onExitHome = {
                vm.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_FLAME_HOP_SETUP) { entry ->
        val vm: FlameHopViewModel = viewModel(entry)
        val state by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.FLAME_HOP) {
            vm.startNewMatch()
            navController.navigate(ROUTE_FLAME_HOP_ARENA)
        }
        FlameHopSetupScreen(
            setup = state.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch()
                navController.navigate(ROUTE_FLAME_HOP_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_FLAME_HOP_ARENA) { entry ->
        val vm: FlameHopViewModel = entry.sharedGameViewModel(navController, ROUTE_FLAME_HOP_SETUP)
        val state by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(vm.exitHomeEvents, vm::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_FLAME_HOP_ARENA) { tvName ->
            val tvState by vm.uiState.collectAsStateWithLifecycle()
            TvBroadcastFlameHopContent(state = tvState, displayName = tvName)
        }
        FlameHopArenaScreen(
            state = state,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = vm::onPoseDetected,
            onTouchJump = vm::onTouchJump,
            onSkipCalibration = vm::skipCalibration,
            onTogglePause = vm::togglePause,
            onToggleSound = vm::toggleSound,
            onRematch = { vm.startNewMatch(skipCalibration = true) },
            onExitHome = {
                vm.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_FOUR_IN_A_ROW_SETUP) { entry ->
        val vm: FourInARowViewModel = viewModel(entry)
        val state by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.FOUR_IN_A_ROW) {
            vm.startNewMatch()
            navController.navigate(ROUTE_FOUR_IN_A_ROW_ARENA)
        }
        FourInARowSetupScreen(
            setup = state.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch()
                navController.navigate(ROUTE_FOUR_IN_A_ROW_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_FOUR_IN_A_ROW_ARENA) { entry ->
        val vm: FourInARowViewModel = entry.sharedGameViewModel(navController, ROUTE_FOUR_IN_A_ROW_SETUP)
        val state by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(vm.exitHomeEvents, vm::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_FOUR_IN_A_ROW_ARENA) { tvName ->
            val tvState by vm.uiState.collectAsStateWithLifecycle()
            TvBroadcastFourInARowContent(state = tvState, displayName = tvName)
        }
        FourInARowArenaScreen(
            state = state,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = vm::onPoseDetected,
            onTouchColumnToss = vm::onTouchColumnToss,
            onSkipCalibration = vm::skipCalibration,
            onTogglePause = vm::togglePause,
            onToggleSound = vm::toggleSound,
            onRematch = { vm.startNewMatch(skipCalibration = true) },
            onExitHome = {
                vm.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_CHOMP_FRENZY_SETUP) { entry ->
        val vm: ChompFrenzyViewModel = viewModel(entry)
        val state by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.CHOMP_FRENZY) {
            vm.startNewMatch()
            navController.navigate(ROUTE_CHOMP_FRENZY_ARENA)
        }
        ChompFrenzySetupScreen(
            setup = state.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch()
                navController.navigate(ROUTE_CHOMP_FRENZY_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_CHOMP_FRENZY_ARENA) { entry ->
        val vm: ChompFrenzyViewModel = entry.sharedGameViewModel(navController, ROUTE_CHOMP_FRENZY_SETUP)
        val state by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(vm.exitHomeEvents, vm::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_CHOMP_FRENZY_ARENA) { tvName ->
            val tvState by vm.uiState.collectAsStateWithLifecycle()
            TvBroadcastChompFrenzyContent(state = tvState, displayName = tvName)
        }
        ChompFrenzyArenaScreen(
            state = state,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = vm::onPoseDetected,
            onTouchChomp = vm::onTouchChomp,
            onSkipCalibration = vm::skipCalibration,
            onTogglePause = vm::togglePause,
            onToggleSound = vm::toggleSound,
            onRematch = { vm.startNewMatch(skipCalibration = true) },
            onExitHome = {
                vm.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_JUMP_TRIVIA_SETUP) { entry ->
        val vm: JumpTriviaViewModel = viewModel(entry)
        val state by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.JUMP_TRIVIA) {
            vm.startNewMatch()
            navController.navigate(ROUTE_JUMP_TRIVIA_ARENA)
        }
        JumpTriviaSetupScreen(
            setup = state.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch()
                navController.navigate(ROUTE_JUMP_TRIVIA_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_JUMP_TRIVIA_ARENA) { entry ->
        val vm: JumpTriviaViewModel = entry.sharedGameViewModel(navController, ROUTE_JUMP_TRIVIA_SETUP)
        val state by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(vm.exitHomeEvents, vm::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_JUMP_TRIVIA_ARENA) { tvName ->
            val tvState by vm.uiState.collectAsStateWithLifecycle()
            TvBroadcastJumpTriviaContent(state = tvState, displayName = tvName)
        }
        JumpTriviaArenaScreen(
            state = state,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = vm::onPoseDetected,
            onTouchAnswerZone = vm::onTouchAnswerZone,
            onSkipCalibration = vm::skipCalibration,
            onTogglePause = vm::togglePause,
            onToggleSound = vm::toggleSound,
            onRematch = { vm.startNewMatch(skipCalibration = true) },
            onExitHome = {
                vm.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_SWIPE_2048_SETUP) { entry ->
        val vm: Swipe2048ViewModel = viewModel(entry)
        val state by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.SWIPE_2048) {
            vm.startNewMatch()
            navController.navigate(ROUTE_SWIPE_2048_ARENA)
        }
        Swipe2048SetupScreen(
            setup = state.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch()
                navController.navigate(ROUTE_SWIPE_2048_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_SWIPE_2048_ARENA) { entry ->
        val vm: Swipe2048ViewModel = entry.sharedGameViewModel(navController, ROUTE_SWIPE_2048_SETUP)
        val state by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(vm.exitHomeEvents, vm::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_SWIPE_2048_ARENA) { tvName ->
            val tvState by vm.uiState.collectAsStateWithLifecycle()
            TvBroadcastSwipe2048Content(state = tvState, displayName = tvName)
        }
        Swipe2048ArenaScreen(
            state = state,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = vm::onPoseDetected,
            onSwipe = vm::onSwipe,
            onUndo = vm::undoLastMove,
            onSkipCalibration = vm::skipCalibration,
            onTogglePause = vm::togglePause,
            onToggleSound = vm::toggleSound,
            onRematch = { vm.startNewMatch(skipCalibration = true) },
            onExitHome = {
                vm.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_CONSTELLATION_SETUP) { entry ->
        val vm: ConstellationViewModel = viewModel(entry)
        val state by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.CONSTELLATION_MATCH) {
            vm.startNewMatch()
            navController.navigate(ROUTE_CONSTELLATION_ARENA)
        }
        ConstellationSetupScreen(
            setup = state.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch()
                navController.navigate(ROUTE_CONSTELLATION_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_CONSTELLATION_ARENA) { entry ->
        val vm: ConstellationViewModel = entry.sharedGameViewModel(navController, ROUTE_CONSTELLATION_SETUP)
        val state by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(vm.exitHomeEvents, vm::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_CONSTELLATION_ARENA) { tvName ->
            val tvState by vm.uiState.collectAsStateWithLifecycle()
            TvBroadcastConstellationContent(state = tvState, displayName = tvName)
        }
        ConstellationArenaScreen(
            state = state,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = vm::onPoseDetected,
            onTouchPoint = vm::onTouchPoint,
            onSkipCalibration = vm::skipCalibration,
            onTogglePause = vm::togglePause,
            onToggleSound = vm::toggleSound,
            onRematch = { vm.startNewMatch(skipCalibration = true) },
            onExitHome = {
                vm.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_SKY_ALPHABET_SETUP) { entry ->
        val vm: SkyAlphabetViewModel = viewModel(entry)
        val state by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.SKY_ALPHABET) {
            vm.startNewMatch()
            navController.navigate(ROUTE_SKY_ALPHABET_ARENA)
        }
        SkyAlphabetSetupScreen(
            setup = state.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch()
                navController.navigate(ROUTE_SKY_ALPHABET_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_SKY_ALPHABET_ARENA) { entry ->
        val vm: SkyAlphabetViewModel = entry.sharedGameViewModel(navController, ROUTE_SKY_ALPHABET_SETUP)
        val state by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(vm.exitHomeEvents, vm::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_SKY_ALPHABET_ARENA) { tvName ->
            val tvState by vm.uiState.collectAsStateWithLifecycle()
            TvBroadcastSkyAlphabetContent(state = tvState, displayName = tvName)
        }
        SkyAlphabetArenaScreen(
            state = state,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = vm::onPoseDetected,
            onTouchFlap = vm::onTouchFlap,
            onSkipCalibration = vm::skipCalibration,
            onTogglePause = vm::togglePause,
            onToggleSound = vm::toggleSound,
            onRematch = { vm.startNewMatch(skipCalibration = true) },
            onExitHome = {
                vm.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }

    composable(ROUTE_PUDDLE_HOPPER_SETUP) { entry ->
        val vm: PuddleHopperViewModel = viewModel(entry)
        val state by vm.uiState.collectAsStateWithLifecycle()
        CollectLobbyLaunch(lobbyLaunchEvents, TvLobbyGame.PUDDLE_HOPPER) {
            vm.startNewMatch()
            navController.navigate(ROUTE_PUDDLE_HOPPER_ARENA)
        }
        PuddleHopperSetupScreen(
            setup = state.setup,
            onUpdateSetup = vm::updateSetup,
            onStartMatch = {
                vm.startNewMatch()
                navController.navigate(ROUTE_PUDDLE_HOPPER_ARENA)
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(ROUTE_PUDDLE_HOPPER_ARENA) { entry ->
        val vm: PuddleHopperViewModel = entry.sharedGameViewModel(navController, ROUTE_PUDDLE_HOPPER_SETUP)
        val state by vm.uiState.collectAsStateWithLifecycle()
        val settings by settingsFlow.collectAsStateWithLifecycle()
        CollectExitHome(vm.exitHomeEvents, vm::stopGameLoop, navController)
        RegisterTvBroadcast(tvBroadcastRegistry, ROUTE_PUDDLE_HOPPER_ARENA) { tvName ->
            val tvState by vm.uiState.collectAsStateWithLifecycle()
            TvBroadcastPuddleHopperContent(state = tvState, displayName = tvName)
        }
        PuddleHopperArenaScreen(
            state = state,
            cameraLens = settings.cameraLens,
            mirrorTracking = settings.mirrorTracking,
            onPoseDetected = vm::onPoseDetected,
            onTouchSplash = vm::onTouchSplash,
            onSkipCalibration = vm::skipCalibration,
            onTogglePause = vm::togglePause,
            onToggleSound = vm::toggleSound,
            onRematch = { vm.startNewMatch(skipCalibration = true) },
            onExitHome = {
                vm.stopGameLoop()
                navController.popBackStack(ROUTE_HOME, inclusive = false)
            }
        )
    }
}
