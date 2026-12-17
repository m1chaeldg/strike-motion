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
import androidx.compose.ui.Alignment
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
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.kodersoft.core.auth.AuthScreen
import com.kodersoft.core.auth.authStateFlow
import com.kodersoft.core.auth.signOutGoogle
import com.kodersoft.core.data.BowlingDatabase
import com.kodersoft.core.data.CloudSyncRepository
import com.kodersoft.core.data.CloudSyncViewModel
import com.kodersoft.core.data.CloudUiState
import com.kodersoft.core.data.ScoreRepository
import com.kodersoft.core.data.SettingsRepository
import com.kodersoft.core.model.CloudAccountState
import com.kodersoft.core.model.CloudSyncStatus
import com.kodersoft.core.model.ExternalTvState
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.LeaderboardEntry
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.ScreenOrientationOption
import com.kodersoft.core.model.ThemeMode
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.motion.LobbyCheckInOutcome
import com.kodersoft.core.motion.LobbyGestureTracker
import com.kodersoft.core.motion.PlayerBiometricMatcher
import com.kodersoft.core.motion.PoseCameraView
import com.kodersoft.core.motion.SavedProfileCandidate
import com.kodersoft.core.tv.ExternalTvDisplayManager
import com.kodersoft.core.tv.TvLobbyGame
import com.kodersoft.core.tv.TvLobbyUiState
import com.kodersoft.core.ui.components.HandsFreeLobbyHud
import com.kodersoft.core.ui.screens.CalibrationScreen
import com.kodersoft.core.ui.screens.HallOfFameScreen
import com.kodersoft.core.ui.screens.MotionTutorialScreen
import com.kodersoft.core.ui.screens.PlayHistoryScreen
import com.kodersoft.core.ui.screens.ProShopScreen
import com.kodersoft.core.ui.screens.SettingsScreen
import com.kodersoft.core.ui.theme.StrikeMotionTheme
import com.kodersoft.core.util.ScorecardSharer
import com.kodersoft.games.airslash.AirSlashArenaScreen
import com.kodersoft.games.airslash.AirSlashSetupScreen
import com.kodersoft.games.airslash.AirSlashViewModel
import com.kodersoft.games.balloon.BalloonArenaScreen
import com.kodersoft.games.balloon.BalloonSetupScreen
import com.kodersoft.games.balloon.BalloonViewModel
import com.kodersoft.games.bladeorchard.BladeOrchardArenaScreen
import com.kodersoft.games.bladeorchard.BladeOrchardSetupScreen
import com.kodersoft.games.bladeorchard.BladeOrchardViewModel
import com.kodersoft.games.bonkburrow.BonkBurrowArenaScreen
import com.kodersoft.games.bonkburrow.BonkBurrowSetupScreen
import com.kodersoft.games.bonkburrow.BonkBurrowViewModel
import com.kodersoft.games.barnyardblitz.BarnyardBlitzArenaScreen
import com.kodersoft.games.barnyardblitz.BarnyardBlitzSetupScreen
import com.kodersoft.games.barnyardblitz.BarnyardBlitzViewModel
import com.kodersoft.games.quiverquest.QuiverQuestArenaScreen
import com.kodersoft.games.quiverquest.QuiverQuestSetupScreen
import com.kodersoft.games.quiverquest.QuiverQuestViewModel
import com.kodersoft.games.clankbrawlers.ClankBrawlersArenaScreen
import com.kodersoft.games.clankbrawlers.ClankBrawlersSetupScreen
import com.kodersoft.games.clankbrawlers.ClankBrawlersViewModel
import com.kodersoft.games.hoopstreak.HoopStreakArenaScreen
import com.kodersoft.games.hoopstreak.HoopStreakSetupScreen
import com.kodersoft.games.hoopstreak.HoopStreakViewModel
import com.kodersoft.games.sluggerderby.SluggerDerbyArenaScreen
import com.kodersoft.games.sluggerderby.SluggerDerbySetupScreen
import com.kodersoft.games.sluggerderby.SluggerDerbyViewModel
import com.kodersoft.games.skyglider.SkyGliderArenaScreen
import com.kodersoft.games.skyglider.SkyGliderSetupScreen
import com.kodersoft.games.skyglider.SkyGliderViewModel
import com.kodersoft.games.posemimic.PoseMimicArenaScreen
import com.kodersoft.games.posemimic.PoseMimicSetupScreen
import com.kodersoft.games.posemimic.PoseMimicViewModel
import com.kodersoft.games.flamehop.FlameHopArenaScreen
import com.kodersoft.games.flamehop.FlameHopSetupScreen
import com.kodersoft.games.flamehop.FlameHopViewModel
import com.kodersoft.games.fourinarow.FourInARowArenaScreen
import com.kodersoft.games.fourinarow.FourInARowSetupScreen
import com.kodersoft.games.fourinarow.FourInARowViewModel
import com.kodersoft.games.chompfrenzy.ChompFrenzyArenaScreen
import com.kodersoft.games.chompfrenzy.ChompFrenzySetupScreen
import com.kodersoft.games.chompfrenzy.ChompFrenzyViewModel
import com.kodersoft.games.jumptrivia.JumpTriviaArenaScreen
import com.kodersoft.games.jumptrivia.JumpTriviaSetupScreen
import com.kodersoft.games.jumptrivia.JumpTriviaViewModel
import com.kodersoft.games.swipe2048.Swipe2048ArenaScreen
import com.kodersoft.games.swipe2048.Swipe2048SetupScreen
import com.kodersoft.games.swipe2048.Swipe2048ViewModel
import com.kodersoft.games.constellationmatch.ConstellationArenaScreen
import com.kodersoft.games.constellationmatch.ConstellationSetupScreen
import com.kodersoft.games.constellationmatch.ConstellationViewModel
import com.kodersoft.games.skyalphabet.SkyAlphabetArenaScreen
import com.kodersoft.games.skyalphabet.SkyAlphabetSetupScreen
import com.kodersoft.games.skyalphabet.SkyAlphabetViewModel
import com.kodersoft.games.puddlehopper.PuddleHopperArenaScreen
import com.kodersoft.games.puddlehopper.PuddleHopperSetupScreen
import com.kodersoft.games.puddlehopper.PuddleHopperViewModel
import com.kodersoft.games.mazechomper.MazeChomperArenaScreen
import com.kodersoft.games.mazechomper.MazeChomperSetupScreen
import com.kodersoft.games.mazechomper.MazeChomperViewModel
import com.kodersoft.games.sketchinvaders.SketchInvadersArenaScreen
import com.kodersoft.games.sketchinvaders.SketchInvadersSetupScreen
import com.kodersoft.games.sketchinvaders.SketchInvadersViewModel
import com.kodersoft.games.reflexlab.ReflexLabArenaScreen
import com.kodersoft.games.reflexlab.ReflexLabSetupScreen
import com.kodersoft.games.reflexlab.ReflexLabViewModel
import com.kodersoft.games.netguardian.NetGuardianArenaScreen
import com.kodersoft.games.netguardian.NetGuardianSetupScreen
import com.kodersoft.games.netguardian.NetGuardianViewModel
import com.kodersoft.games.bowling.BowlingArenaScreen
import com.kodersoft.games.bowling.MatchSetupScreen
import com.kodersoft.games.bowling.StrikeMotionViewModel
import com.kodersoft.games.court.CourtArenaScreen
import com.kodersoft.games.court.CourtSetupScreen
import com.kodersoft.games.court.CourtViewModel
import com.kodersoft.games.dashboard.HomeScreen
import com.kodersoft.games.juglr.JuglrArenaScreen
import com.kodersoft.games.juglr.JuglrSetupScreen
import com.kodersoft.games.juglr.JuglrViewModel
import com.kodersoft.games.paddlesmash.PaddleSmashArenaScreen
import com.kodersoft.games.paddlesmash.PaddleSmashSetupScreen
import com.kodersoft.games.paddlesmash.PaddleSmashViewModel
import com.kodersoft.games.soccer.SoccerArenaScreen
import com.kodersoft.games.soccer.SoccerSetupScreen
import com.kodersoft.games.soccer.SoccerViewModel
import kotlinx.coroutines.flow.MutableStateFlow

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
import androidx.compose.ui.graphics.ImageBitmap
import com.kodersoft.games.airslash.AirSlashSetupConfig
import com.kodersoft.games.airslash.AirSlashUiState
import com.kodersoft.games.balloon.BalloonSetupConfig
import com.kodersoft.games.balloon.BalloonUiState
import com.kodersoft.games.barnyardblitz.BarnyardUiState
import com.kodersoft.games.bladeorchard.BladeOrchardSetupConfig
import com.kodersoft.games.bladeorchard.BladeOrchardUiState
import com.kodersoft.games.bonkburrow.BonkBurrowSetupConfig
import com.kodersoft.games.bonkburrow.BonkBurrowUiState
import com.kodersoft.games.clankbrawlers.ClankUiState
import com.kodersoft.games.court.CourtSetupConfig
import com.kodersoft.games.court.CourtUiState
import com.kodersoft.games.hoopstreak.HoopUiState
import com.kodersoft.games.juglr.JuglrSetupConfig
import com.kodersoft.games.juglr.JuglrUiState
import com.kodersoft.games.mazechomper.MazeUiState
import com.kodersoft.games.netguardian.NetGuardianSetupConfig
import com.kodersoft.games.netguardian.NetGuardianUiState
import com.kodersoft.games.paddlesmash.PaddleSmashSetupConfig
import com.kodersoft.games.paddlesmash.PaddleSmashUiState
import com.kodersoft.games.quiverquest.QuiverUiState
import com.kodersoft.games.reflexlab.ReflexUiState
import com.kodersoft.games.sketchinvaders.SketchUiState
import com.kodersoft.games.sluggerderby.SluggerUiState
import com.kodersoft.games.skyglider.SkyGliderUiState
import com.kodersoft.games.posemimic.PoseMimicUiState
import com.kodersoft.games.flamehop.FlameHopUiState
import com.kodersoft.games.fourinarow.FourInARowUiState
import com.kodersoft.games.chompfrenzy.ChompFrenzyUiState
import com.kodersoft.games.jumptrivia.JumpTriviaUiState
import com.kodersoft.games.swipe2048.Swipe2048UiState
import com.kodersoft.games.constellationmatch.ConstellationUiState
import com.kodersoft.games.skyalphabet.SkyAlphabetUiState
import com.kodersoft.games.puddlehopper.PuddleHopperUiState
import com.kodersoft.games.soccer.SoccerSetupConfig
import com.kodersoft.games.soccer.SoccerUiState

internal data class ArcadeNavUiState(
    val settings: AppSettings,
    val bowlerLoadout: BowlerLoadout,
    val courtSetupConfig: CourtSetupConfig,
    val courtState: CourtUiState,
    val soccerSetupConfig: SoccerSetupConfig,
    val soccerState: SoccerUiState,
    val balloonSetupConfig: BalloonSetupConfig,
    val balloonState: BalloonUiState,
    val juglrSetupConfig: JuglrSetupConfig,
    val juglrState: JuglrUiState,
    val paddleSmashSetupConfig: PaddleSmashSetupConfig,
    val paddleSmashState: PaddleSmashUiState,
    val paddleSmashLiveArFrame: ImageBitmap?,
    val bladeOrchardSetupConfig: BladeOrchardSetupConfig,
    val bladeOrchardState: BladeOrchardUiState,
    val bladeOrchardLiveArFrame: ImageBitmap?,
    val bonkBurrowState: BonkBurrowUiState,
    val bonkBurrowLiveArFrame: ImageBitmap?,
    val netGuardianState: NetGuardianUiState,
    val netGuardianLiveArFrame: ImageBitmap?,
    val barnyardBlitzState: BarnyardUiState,
    val barnyardBlitzLiveArFrame: ImageBitmap?,
    val reflexLabState: ReflexUiState,
    val reflexLabLiveArFrame: ImageBitmap?,
    val quiverQuestState: QuiverUiState,
    val quiverQuestLiveArFrame: ImageBitmap?,
    val sketchInvadersState: SketchUiState,
    val sketchInvadersLiveArFrame: ImageBitmap?,
    val mazeChomperState: MazeUiState,
    val clankBrawlersState: ClankUiState,
    val hoopStreakState: HoopUiState,
    val sluggerDerbyState: SluggerUiState,
    val skyGliderState: SkyGliderUiState,
    val poseMimicState: PoseMimicUiState,
    val flameHopState: FlameHopUiState,
    val fourInARowState: FourInARowUiState,
    val chompFrenzyState: ChompFrenzyUiState,
    val jumpTriviaState: JumpTriviaUiState,
    val swipe2048State: Swipe2048UiState,
    val constellationState: ConstellationUiState,
    val skyAlphabetState: SkyAlphabetUiState,
    val puddleHopperState: PuddleHopperUiState,
    val airSlashSetupConfig: AirSlashSetupConfig,
    val airSlashState: AirSlashUiState
)

internal fun NavGraphBuilder.arcadeGameRoutes(
    navController: NavHostController,
    viewModel: StrikeMotionViewModel,
    courtViewModel: CourtViewModel,
    soccerViewModel: SoccerViewModel,
    balloonViewModel: BalloonViewModel,
    juglrViewModel: JuglrViewModel,
    airSlashViewModel: AirSlashViewModel,
    paddleSmashViewModel: PaddleSmashViewModel,
    bladeOrchardViewModel: BladeOrchardViewModel,
    bonkBurrowViewModel: BonkBurrowViewModel,
    netGuardianViewModel: NetGuardianViewModel,
    barnyardBlitzViewModel: BarnyardBlitzViewModel,
    reflexLabViewModel: ReflexLabViewModel,
    quiverQuestViewModel: QuiverQuestViewModel,
    sketchInvadersViewModel: SketchInvadersViewModel,
    mazeChomperViewModel: MazeChomperViewModel,
    clankBrawlersViewModel: ClankBrawlersViewModel,
    hoopStreakViewModel: HoopStreakViewModel,
    sluggerDerbyViewModel: SluggerDerbyViewModel,
    skyGliderViewModel: SkyGliderViewModel,
    poseMimicViewModel: PoseMimicViewModel,
    flameHopViewModel: FlameHopViewModel,
    fourInARowViewModel: FourInARowViewModel,
    chompFrenzyViewModel: ChompFrenzyViewModel,
    jumpTriviaViewModel: JumpTriviaViewModel,
    swipe2048ViewModel: Swipe2048ViewModel,
    constellationViewModel: ConstellationViewModel,
    skyAlphabetViewModel: SkyAlphabetViewModel,
    puddleHopperViewModel: PuddleHopperViewModel,
    ui: ArcadeNavUiState
) {
    val settings = ui.settings
    val bowlerLoadout = ui.bowlerLoadout
    val courtSetupConfig = ui.courtSetupConfig
    val courtState = ui.courtState
    val soccerSetupConfig = ui.soccerSetupConfig
    val soccerState = ui.soccerState
    val balloonSetupConfig = ui.balloonSetupConfig
    val balloonState = ui.balloonState
    val juglrSetupConfig = ui.juglrSetupConfig
    val juglrState = ui.juglrState
    val paddleSmashSetupConfig = ui.paddleSmashSetupConfig
    val paddleSmashState = ui.paddleSmashState
    val paddleSmashLiveArFrame = ui.paddleSmashLiveArFrame
    val bladeOrchardSetupConfig = ui.bladeOrchardSetupConfig
    val bladeOrchardState = ui.bladeOrchardState
    val bladeOrchardLiveArFrame = ui.bladeOrchardLiveArFrame
    val bonkBurrowState = ui.bonkBurrowState
    val bonkBurrowLiveArFrame = ui.bonkBurrowLiveArFrame
    val netGuardianState = ui.netGuardianState
    val netGuardianLiveArFrame = ui.netGuardianLiveArFrame
    val barnyardBlitzState = ui.barnyardBlitzState
    val barnyardBlitzLiveArFrame = ui.barnyardBlitzLiveArFrame
    val reflexLabState = ui.reflexLabState
    val reflexLabLiveArFrame = ui.reflexLabLiveArFrame
    val quiverQuestState = ui.quiverQuestState
    val quiverQuestLiveArFrame = ui.quiverQuestLiveArFrame
    val sketchInvadersState = ui.sketchInvadersState
    val sketchInvadersLiveArFrame = ui.sketchInvadersLiveArFrame
    val mazeChomperState = ui.mazeChomperState
    val clankBrawlersState = ui.clankBrawlersState
    val hoopStreakState = ui.hoopStreakState
    val sluggerDerbyState = ui.sluggerDerbyState
    val skyGliderState = ui.skyGliderState
    val poseMimicState = ui.poseMimicState
    val flameHopState = ui.flameHopState
    val fourInARowState = ui.fourInARowState
    val chompFrenzyState = ui.chompFrenzyState
    val jumpTriviaState = ui.jumpTriviaState
    val swipe2048State = ui.swipe2048State
    val constellationState = ui.constellationState
    val skyAlphabetState = ui.skyAlphabetState
    val puddleHopperState = ui.puddleHopperState
    val airSlashSetupConfig = ui.airSlashSetupConfig
    val airSlashState = ui.airSlashState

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

        composable(ROUTE_PADDLE_SMASH_SETUP) {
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

        composable(ROUTE_PADDLE_SMASH_ARENA) {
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

        composable(ROUTE_BLADE_ORCHARD_SETUP) {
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

        composable(ROUTE_BLADE_ORCHARD_ARENA) {
            LaunchedEffect(bladeOrchardViewModel) {
                bladeOrchardViewModel.onDwellExitToHome = {
                    bladeOrchardViewModel.stopMatchLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            }
            BladeOrchardArenaScreen(
                state = bladeOrchardState,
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

        composable(ROUTE_BONK_BURROW_SETUP) {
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

        composable(ROUTE_BONK_BURROW_ARENA) {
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

        composable(ROUTE_NET_GUARDIAN_SETUP) {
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

        composable(ROUTE_NET_GUARDIAN_ARENA) {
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

        composable(ROUTE_BARNYARD_BLITZ_SETUP) {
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

        composable(ROUTE_BARNYARD_BLITZ_ARENA) {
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

        composable(ROUTE_REFLEX_LAB_SETUP) {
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

        composable(ROUTE_REFLEX_LAB_ARENA) {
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

        composable(ROUTE_QUIVER_QUEST_SETUP) {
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

        composable(ROUTE_QUIVER_QUEST_ARENA) {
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

        composable(ROUTE_SKETCH_INVADERS_SETUP) {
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

        composable(ROUTE_SKETCH_INVADERS_ARENA) {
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

        composable(ROUTE_MAZE_CHOMPER_SETUP) {
            MazeChomperSetupScreen(
                setup = mazeChomperState.setup,
                onUpdateSetup = mazeChomperViewModel::updateSetup,
                onStartMatch = {
                    mazeChomperViewModel.startNewMatch()
                    navController.navigate(ROUTE_MAZE_CHOMPER_ARENA)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_MAZE_CHOMPER_ARENA) {
            MazeChomperArenaScreen(
                state = mazeChomperState,
                cameraLens = settings.cameraLens,
                mirrorTracking = settings.mirrorTracking,
                onPoseDetected = mazeChomperViewModel::onPoseDetected,
                onTouchDirection = mazeChomperViewModel::onTouchDirection,
                onTouchJump = mazeChomperViewModel::onTouchJump,
                onSkipCalibration = mazeChomperViewModel::skipCalibration,
                onTogglePause = mazeChomperViewModel::togglePause,
                onToggleSound = mazeChomperViewModel::toggleSound,
                onRematch = { mazeChomperViewModel.startNewMatch(skipCalibration = true) },
                onExitHome = {
                    mazeChomperViewModel.stopGameLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_CLANK_BRAWLERS_SETUP) {
            ClankBrawlersSetupScreen(
                setup = clankBrawlersState.setup,
                onUpdateSetup = clankBrawlersViewModel::updateSetup,
                onStartMatch = {
                    clankBrawlersViewModel.startNewMatch()
                    navController.navigate(ROUTE_CLANK_BRAWLERS_ARENA)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_CLANK_BRAWLERS_ARENA) {
            ClankBrawlersArenaScreen(
                state = clankBrawlersState,
                cameraLens = settings.cameraLens,
                mirrorTracking = settings.mirrorTracking,
                onPoseDetected = clankBrawlersViewModel::onPoseDetected,
                onArenaSizeChanged = clankBrawlersViewModel::setArenaAspectRatio,
                onTouchPunch = clankBrawlersViewModel::onTouchPunch,
                onSkipCalibration = clankBrawlersViewModel::skipCalibration,
                onTogglePause = clankBrawlersViewModel::togglePause,
                onToggleSound = clankBrawlersViewModel::toggleSound,
                onRematch = { clankBrawlersViewModel.startNewMatch(skipCalibration = true) },
                onExitHome = {
                    clankBrawlersViewModel.stopGameLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_HOOP_STREAK_SETUP) {
            HoopStreakSetupScreen(
                setup = hoopStreakState.setup,
                onUpdateSetup = hoopStreakViewModel::updateSetup,
                onStartMatch = {
                    hoopStreakViewModel.startNewMatch()
                    navController.navigate(ROUTE_HOOP_STREAK_ARENA)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_HOOP_STREAK_ARENA) {
            HoopStreakArenaScreen(
                state = hoopStreakState,
                cameraLens = settings.cameraLens,
                mirrorTracking = settings.mirrorTracking,
                onPoseDetected = hoopStreakViewModel::onPoseDetected,
                onTouchShoot = hoopStreakViewModel::onTouchShoot,
                onSkipCalibration = hoopStreakViewModel::skipCalibration,
                onTogglePause = hoopStreakViewModel::togglePause,
                onToggleSound = hoopStreakViewModel::toggleSound,
                onRematch = { hoopStreakViewModel.startNewMatch(skipCalibration = true) },
                onExitHome = {
                    hoopStreakViewModel.stopGameLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_SLUGGER_DERBY_SETUP) {
            SluggerDerbySetupScreen(
                setup = sluggerDerbyState.setup,
                onUpdateSetup = sluggerDerbyViewModel::updateSetup,
                onStartMatch = {
                    sluggerDerbyViewModel.startNewMatch()
                    navController.navigate(ROUTE_SLUGGER_DERBY_ARENA)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_SLUGGER_DERBY_ARENA) {
            SluggerDerbyArenaScreen(
                state = sluggerDerbyState,
                cameraLens = settings.cameraLens,
                mirrorTracking = settings.mirrorTracking,
                onPoseDetected = sluggerDerbyViewModel::onPoseDetected,
                onTouchSwing = sluggerDerbyViewModel::onTouchSwing,
                onSkipCalibration = sluggerDerbyViewModel::skipCalibration,
                onTogglePause = sluggerDerbyViewModel::togglePause,
                onToggleSound = sluggerDerbyViewModel::toggleSound,
                onRematch = { sluggerDerbyViewModel.startNewMatch(skipCalibration = true) },
                onExitHome = {
                    sluggerDerbyViewModel.stopGameLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_SKY_GLIDER_SETUP) {
            SkyGliderSetupScreen(
                setup = skyGliderState.setup,
                onUpdateSetup = skyGliderViewModel::updateSetup,
                onStartMatch = {
                    skyGliderViewModel.startNewMatch()
                    navController.navigate(ROUTE_SKY_GLIDER_ARENA)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_SKY_GLIDER_ARENA) {
            SkyGliderArenaScreen(
                state = skyGliderState,
                cameraLens = settings.cameraLens,
                mirrorTracking = settings.mirrorTracking,
                onPoseDetected = skyGliderViewModel::onPoseDetected,
                onTouchSteer = skyGliderViewModel::onTouchSteer,
                onSkipCalibration = skyGliderViewModel::skipCalibration,
                onTogglePause = skyGliderViewModel::togglePause,
                onToggleSound = skyGliderViewModel::toggleSound,
                onRematch = { skyGliderViewModel.startNewMatch(skipCalibration = true) },
                onExitHome = {
                    skyGliderViewModel.stopGameLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_POSE_MIMIC_SETUP) {
            PoseMimicSetupScreen(
                setup = poseMimicState.setup,
                onUpdateSetup = poseMimicViewModel::updateSetup,
                onStartMatch = {
                    poseMimicViewModel.startNewMatch()
                    navController.navigate(ROUTE_POSE_MIMIC_ARENA)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_POSE_MIMIC_ARENA) {
            PoseMimicArenaScreen(
                state = poseMimicState,
                cameraLens = settings.cameraLens,
                mirrorTracking = settings.mirrorTracking,
                onPoseDetected = poseMimicViewModel::onPoseDetected,
                onTouchMatch = poseMimicViewModel::onTouchMatch,
                onSkipCalibration = poseMimicViewModel::skipCalibration,
                onTogglePause = poseMimicViewModel::togglePause,
                onToggleSound = poseMimicViewModel::toggleSound,
                onRematch = { poseMimicViewModel.startNewMatch(skipCalibration = true) },
                onExitHome = {
                    poseMimicViewModel.stopGameLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_FLAME_HOP_SETUP) {
            FlameHopSetupScreen(
                setup = flameHopState.setup,
                onUpdateSetup = flameHopViewModel::updateSetup,
                onStartMatch = {
                    flameHopViewModel.startNewMatch()
                    navController.navigate(ROUTE_FLAME_HOP_ARENA)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_FLAME_HOP_ARENA) {
            FlameHopArenaScreen(
                state = flameHopState,
                cameraLens = settings.cameraLens,
                mirrorTracking = settings.mirrorTracking,
                onPoseDetected = flameHopViewModel::onPoseDetected,
                onTouchJump = flameHopViewModel::onTouchJump,
                onSkipCalibration = flameHopViewModel::skipCalibration,
                onTogglePause = flameHopViewModel::togglePause,
                onToggleSound = flameHopViewModel::toggleSound,
                onRematch = { flameHopViewModel.startNewMatch(skipCalibration = true) },
                onExitHome = {
                    flameHopViewModel.stopGameLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_FOUR_IN_A_ROW_SETUP) {
            FourInARowSetupScreen(
                setup = fourInARowState.setup,
                onUpdateSetup = fourInARowViewModel::updateSetup,
                onStartMatch = {
                    fourInARowViewModel.startNewMatch()
                    navController.navigate(ROUTE_FOUR_IN_A_ROW_ARENA)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_FOUR_IN_A_ROW_ARENA) {
            FourInARowArenaScreen(
                state = fourInARowState,
                cameraLens = settings.cameraLens,
                mirrorTracking = settings.mirrorTracking,
                onPoseDetected = fourInARowViewModel::onPoseDetected,
                onTouchColumnToss = fourInARowViewModel::onTouchColumnToss,
                onSkipCalibration = fourInARowViewModel::skipCalibration,
                onTogglePause = fourInARowViewModel::togglePause,
                onToggleSound = fourInARowViewModel::toggleSound,
                onRematch = { fourInARowViewModel.startNewMatch(skipCalibration = true) },
                onExitHome = {
                    fourInARowViewModel.stopGameLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_CHOMP_FRENZY_SETUP) {
            ChompFrenzySetupScreen(
                setup = chompFrenzyState.setup,
                onUpdateSetup = chompFrenzyViewModel::updateSetup,
                onStartMatch = {
                    chompFrenzyViewModel.startNewMatch()
                    navController.navigate(ROUTE_CHOMP_FRENZY_ARENA)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_CHOMP_FRENZY_ARENA) {
            ChompFrenzyArenaScreen(
                state = chompFrenzyState,
                cameraLens = settings.cameraLens,
                mirrorTracking = settings.mirrorTracking,
                onPoseDetected = chompFrenzyViewModel::onPoseDetected,
                onTouchChomp = chompFrenzyViewModel::onTouchChomp,
                onSkipCalibration = chompFrenzyViewModel::skipCalibration,
                onTogglePause = chompFrenzyViewModel::togglePause,
                onToggleSound = chompFrenzyViewModel::toggleSound,
                onRematch = { chompFrenzyViewModel.startNewMatch(skipCalibration = true) },
                onExitHome = {
                    chompFrenzyViewModel.stopGameLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_JUMP_TRIVIA_SETUP) {
            JumpTriviaSetupScreen(
                setup = jumpTriviaState.setup,
                onUpdateSetup = jumpTriviaViewModel::updateSetup,
                onStartMatch = {
                    jumpTriviaViewModel.startNewMatch()
                    navController.navigate(ROUTE_JUMP_TRIVIA_ARENA)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_JUMP_TRIVIA_ARENA) {
            JumpTriviaArenaScreen(
                state = jumpTriviaState,
                cameraLens = settings.cameraLens,
                mirrorTracking = settings.mirrorTracking,
                onPoseDetected = jumpTriviaViewModel::onPoseDetected,
                onTouchAnswerZone = jumpTriviaViewModel::onTouchAnswerZone,
                onSkipCalibration = jumpTriviaViewModel::skipCalibration,
                onTogglePause = jumpTriviaViewModel::togglePause,
                onToggleSound = jumpTriviaViewModel::toggleSound,
                onRematch = { jumpTriviaViewModel.startNewMatch(skipCalibration = true) },
                onExitHome = {
                    jumpTriviaViewModel.stopGameLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_SWIPE_2048_SETUP) {
            Swipe2048SetupScreen(
                setup = swipe2048State.setup,
                onUpdateSetup = swipe2048ViewModel::updateSetup,
                onStartMatch = {
                    swipe2048ViewModel.startNewMatch()
                    navController.navigate(ROUTE_SWIPE_2048_ARENA)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_SWIPE_2048_ARENA) {
            Swipe2048ArenaScreen(
                state = swipe2048State,
                cameraLens = settings.cameraLens,
                mirrorTracking = settings.mirrorTracking,
                onPoseDetected = swipe2048ViewModel::onPoseDetected,
                onSwipe = swipe2048ViewModel::onSwipe,
                onUndo = swipe2048ViewModel::undoLastMove,
                onSkipCalibration = swipe2048ViewModel::skipCalibration,
                onTogglePause = swipe2048ViewModel::togglePause,
                onToggleSound = swipe2048ViewModel::toggleSound,
                onRematch = { swipe2048ViewModel.startNewMatch(skipCalibration = true) },
                onExitHome = {
                    swipe2048ViewModel.stopGameLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_CONSTELLATION_SETUP) {
            ConstellationSetupScreen(
                setup = constellationState.setup,
                onUpdateSetup = constellationViewModel::updateSetup,
                onStartMatch = {
                    constellationViewModel.startNewMatch()
                    navController.navigate(ROUTE_CONSTELLATION_ARENA)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_CONSTELLATION_ARENA) {
            ConstellationArenaScreen(
                state = constellationState,
                cameraLens = settings.cameraLens,
                mirrorTracking = settings.mirrorTracking,
                onPoseDetected = constellationViewModel::onPoseDetected,
                onTouchPoint = constellationViewModel::onTouchPoint,
                onSkipCalibration = constellationViewModel::skipCalibration,
                onTogglePause = constellationViewModel::togglePause,
                onToggleSound = constellationViewModel::toggleSound,
                onRematch = { constellationViewModel.startNewMatch(skipCalibration = true) },
                onExitHome = {
                    constellationViewModel.stopGameLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_SKY_ALPHABET_SETUP) {
            SkyAlphabetSetupScreen(
                setup = skyAlphabetState.setup,
                onUpdateSetup = skyAlphabetViewModel::updateSetup,
                onStartMatch = {
                    skyAlphabetViewModel.startNewMatch()
                    navController.navigate(ROUTE_SKY_ALPHABET_ARENA)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_SKY_ALPHABET_ARENA) {
            SkyAlphabetArenaScreen(
                state = skyAlphabetState,
                cameraLens = settings.cameraLens,
                mirrorTracking = settings.mirrorTracking,
                onPoseDetected = skyAlphabetViewModel::onPoseDetected,
                onTouchFlap = skyAlphabetViewModel::onTouchFlap,
                onSkipCalibration = skyAlphabetViewModel::skipCalibration,
                onTogglePause = skyAlphabetViewModel::togglePause,
                onToggleSound = skyAlphabetViewModel::toggleSound,
                onRematch = { skyAlphabetViewModel.startNewMatch(skipCalibration = true) },
                onExitHome = {
                    skyAlphabetViewModel.stopGameLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_PUDDLE_HOPPER_SETUP) {
            PuddleHopperSetupScreen(
                setup = puddleHopperState.setup,
                onUpdateSetup = puddleHopperViewModel::updateSetup,
                onStartMatch = {
                    puddleHopperViewModel.startNewMatch()
                    navController.navigate(ROUTE_PUDDLE_HOPPER_ARENA)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_PUDDLE_HOPPER_ARENA) {
            PuddleHopperArenaScreen(
                state = puddleHopperState,
                cameraLens = settings.cameraLens,
                mirrorTracking = settings.mirrorTracking,
                onPoseDetected = puddleHopperViewModel::onPoseDetected,
                onTouchSplash = puddleHopperViewModel::onTouchSplash,
                onSkipCalibration = puddleHopperViewModel::skipCalibration,
                onTogglePause = puddleHopperViewModel::togglePause,
                onToggleSound = puddleHopperViewModel::toggleSound,
                onRematch = { puddleHopperViewModel.startNewMatch(skipCalibration = true) },
                onExitHome = {
                    puddleHopperViewModel.stopGameLoop()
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

}
