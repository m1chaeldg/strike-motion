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
import com.kodersoft.games.skyglider.SkyGliderViewModel
import com.kodersoft.games.posemimic.PoseMimicViewModel
import com.kodersoft.games.flamehop.FlameHopViewModel
import com.kodersoft.games.fourinarow.FourInARowViewModel
import com.kodersoft.games.chompfrenzy.ChompFrenzyViewModel
import com.kodersoft.games.jumptrivia.JumpTriviaViewModel
import com.kodersoft.games.swipe2048.Swipe2048ViewModel
import com.kodersoft.games.constellationmatch.ConstellationViewModel
import com.kodersoft.games.skyalphabet.SkyAlphabetViewModel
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


@Composable
fun StrikeMotionApp(
    onApplyOrientation: (ScreenOrientationOption) -> Unit,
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
    cloudViewModel: CloudSyncViewModel?,
    currentUserId: String,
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
    val isInArena = currentRoute == ROUTE_ARENA
    val isInCourtArena = currentRoute == ROUTE_COURT_ARENA
    val isInSoccerArena = currentRoute == ROUTE_SOCCER_ARENA
    val isInBalloonArena = currentRoute == ROUTE_BALLOON_ARENA
    val isInJuglrArena = currentRoute == ROUTE_JUGLR_ARENA
    val isInAirSlashArena = currentRoute == ROUTE_AIRSLASH_ARENA
    val isInPaddleSmashArena = currentRoute == ROUTE_PADDLE_SMASH_ARENA
    val isInBladeOrchardArena = currentRoute == ROUTE_BLADE_ORCHARD_ARENA
    val isInBonkBurrowArena = currentRoute == ROUTE_BONK_BURROW_ARENA
    val isInNetGuardianArena = currentRoute == ROUTE_NET_GUARDIAN_ARENA
    val isInBarnyardBlitzArena = currentRoute == ROUTE_BARNYARD_BLITZ_ARENA
    val isInReflexLabArena = currentRoute == ROUTE_REFLEX_LAB_ARENA
    val isInQuiverQuestArena = currentRoute == ROUTE_QUIVER_QUEST_ARENA
    val isInSketchInvadersArena = currentRoute == ROUTE_SKETCH_INVADERS_ARENA
    val isInMazeChomperArena = currentRoute == ROUTE_MAZE_CHOMPER_ARENA
    val isInClankBrawlersArena = currentRoute == ROUTE_CLANK_BRAWLERS_ARENA
    val isInHoopStreakArena = currentRoute == ROUTE_HOOP_STREAK_ARENA
    val isInSluggerDerbyArena = currentRoute == ROUTE_SLUGGER_DERBY_ARENA
    val isInSkyGliderArena = currentRoute == ROUTE_SKY_GLIDER_ARENA
    val isInPoseMimicArena = currentRoute == ROUTE_POSE_MIMIC_ARENA
    val isInFlameHopArena = currentRoute == ROUTE_FLAME_HOP_ARENA
    val isInFourInARowArena = currentRoute == ROUTE_FOUR_IN_A_ROW_ARENA
    val isInChompFrenzyArena = currentRoute == ROUTE_CHOMP_FRENZY_ARENA
    val isInJumpTriviaArena = currentRoute == ROUTE_JUMP_TRIVIA_ARENA
    val isInSwipe2048Arena = currentRoute == ROUTE_SWIPE_2048_ARENA
    val isInConstellationArena = currentRoute == ROUTE_CONSTELLATION_ARENA
    val isInSkyAlphabetArena = currentRoute == ROUTE_SKY_ALPHABET_ARENA
    val isInPuddleHopperArena = currentRoute == ROUTE_PUDDLE_HOPPER_ARENA
    val isInArenaFlow = remember { MutableStateFlow(false) }
    val isInCourtArenaFlow = remember { MutableStateFlow(false) }
    val isInSoccerArenaFlow = remember { MutableStateFlow(false) }
    val isInBalloonArenaFlow = remember { MutableStateFlow(false) }
    val isInJuglrArenaFlow = remember { MutableStateFlow(false) }
    val isInAirSlashArenaFlow = remember { MutableStateFlow(false) }
    val isInPaddleSmashArenaFlow = remember { MutableStateFlow(false) }
    val isInBladeOrchardArenaFlow = remember { MutableStateFlow(false) }
    val isInBonkBurrowArenaFlow = remember { MutableStateFlow(false) }
    val isInNetGuardianArenaFlow = remember { MutableStateFlow(false) }
    val isInBarnyardBlitzArenaFlow = remember { MutableStateFlow(false) }
    val isInReflexLabArenaFlow = remember { MutableStateFlow(false) }
    val isInQuiverQuestArenaFlow = remember { MutableStateFlow(false) }
    val isInSketchInvadersArenaFlow = remember { MutableStateFlow(false) }
    val isInMazeChomperArenaFlow = remember { MutableStateFlow(false) }
    val isInClankBrawlersArenaFlow = remember { MutableStateFlow(false) }
    val isInHoopStreakArenaFlow = remember { MutableStateFlow(false) }
    val isInSluggerDerbyArenaFlow = remember { MutableStateFlow(false) }
    val isInSkyGliderArenaFlow = remember { MutableStateFlow(false) }
    val isInPoseMimicArenaFlow = remember { MutableStateFlow(false) }
    val isInFlameHopArenaFlow = remember { MutableStateFlow(false) }
    val isInFourInARowArenaFlow = remember { MutableStateFlow(false) }
    val isInChompFrenzyArenaFlow = remember { MutableStateFlow(false) }
    val isInJumpTriviaArenaFlow = remember { MutableStateFlow(false) }
    val isInSwipe2048ArenaFlow = remember { MutableStateFlow(false) }
    val isInConstellationArenaFlow = remember { MutableStateFlow(false) }
    val isInSkyAlphabetArenaFlow = remember { MutableStateFlow(false) }
    val isInPuddleHopperArenaFlow = remember { MutableStateFlow(false) }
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
    val balloonMatches by viewModel.balloonMatches.collectAsStateWithLifecycle()
    val juglrMatches by viewModel.juglrMatches.collectAsStateWithLifecycle()
    val setupDrafts by viewModel.setupDrafts.collectAsStateWithLifecycle()
    val calibrationTargetSlot by viewModel.calibrationTargetSlot.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val obstacleAnimPhase by viewModel.obstacleAnimPhase.collectAsStateWithLifecycle()
    val courtSetupConfig by courtViewModel.setupConfig.collectAsStateWithLifecycle()
    val airSlashSetupConfig by airSlashViewModel.setupConfig.collectAsStateWithLifecycle()
    val airSlashState by airSlashViewModel.uiState.collectAsStateWithLifecycle()
    val courtState by courtViewModel.courtState.collectAsStateWithLifecycle()
    val soccerSetupConfig by soccerViewModel.setupConfig.collectAsStateWithLifecycle()
    val soccerState by soccerViewModel.soccerState.collectAsStateWithLifecycle()
    val balloonSetupConfig by balloonViewModel.setupConfig.collectAsStateWithLifecycle()
    val balloonState by balloonViewModel.balloonState.collectAsStateWithLifecycle()
    val juglrSetupConfig by juglrViewModel.setupConfig.collectAsStateWithLifecycle()
    val juglrState by juglrViewModel.juglrState.collectAsStateWithLifecycle()
    val paddleSmashSetupConfig by paddleSmashViewModel.setupConfig.collectAsStateWithLifecycle()
    val paddleSmashState by paddleSmashViewModel.uiState.collectAsStateWithLifecycle()
    val paddleSmashLiveArFrame by paddleSmashViewModel.liveArFrame.collectAsStateWithLifecycle()
    val bladeOrchardSetupConfig by bladeOrchardViewModel.setupConfig.collectAsStateWithLifecycle()
    val bladeOrchardState by bladeOrchardViewModel.uiState.collectAsStateWithLifecycle()
    val bladeOrchardLiveArFrame by bladeOrchardViewModel.liveArFrame.collectAsStateWithLifecycle()
    val bonkBurrowState by bonkBurrowViewModel.uiState.collectAsStateWithLifecycle()
    val bonkBurrowLiveArFrame by bonkBurrowViewModel.liveArFrame.collectAsStateWithLifecycle()
    val netGuardianState by netGuardianViewModel.uiState.collectAsStateWithLifecycle()
    val netGuardianLiveArFrame by netGuardianViewModel.liveArFrame.collectAsStateWithLifecycle()
    val barnyardBlitzState by barnyardBlitzViewModel.uiState.collectAsStateWithLifecycle()
    val barnyardBlitzLiveArFrame by barnyardBlitzViewModel.liveArFrame.collectAsStateWithLifecycle()
    val reflexLabState by reflexLabViewModel.uiState.collectAsStateWithLifecycle()
    val reflexLabLiveArFrame by reflexLabViewModel.liveArFrame.collectAsStateWithLifecycle()
    val quiverQuestState by quiverQuestViewModel.uiState.collectAsStateWithLifecycle()
    val quiverQuestLiveArFrame by quiverQuestViewModel.liveArFrame.collectAsStateWithLifecycle()
    val sketchInvadersState by sketchInvadersViewModel.uiState.collectAsStateWithLifecycle()
    val sketchInvadersLiveArFrame by sketchInvadersViewModel.liveArFrame.collectAsStateWithLifecycle()
    val mazeChomperState by mazeChomperViewModel.uiState.collectAsStateWithLifecycle()
    val clankBrawlersState by clankBrawlersViewModel.uiState.collectAsStateWithLifecycle()
    val hoopStreakState by hoopStreakViewModel.uiState.collectAsStateWithLifecycle()
    val sluggerDerbyState by sluggerDerbyViewModel.uiState.collectAsStateWithLifecycle()
    val skyGliderState by skyGliderViewModel.uiState.collectAsStateWithLifecycle()
    val poseMimicState by poseMimicViewModel.uiState.collectAsStateWithLifecycle()
    val flameHopState by flameHopViewModel.uiState.collectAsStateWithLifecycle()
    val fourInARowState by fourInARowViewModel.uiState.collectAsStateWithLifecycle()
    val chompFrenzyState by chompFrenzyViewModel.uiState.collectAsStateWithLifecycle()
    val jumpTriviaState by jumpTriviaViewModel.uiState.collectAsStateWithLifecycle()
    val swipe2048State by swipe2048ViewModel.uiState.collectAsStateWithLifecycle()
    val constellationState by constellationViewModel.uiState.collectAsStateWithLifecycle()
    val skyAlphabetState by skyAlphabetViewModel.uiState.collectAsStateWithLifecycle()
    val puddleHopperState by puddleHopperViewModel.uiState.collectAsStateWithLifecycle()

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

    val externalTvManager = remember(activity, viewModel, courtViewModel, soccerViewModel, balloonViewModel, juglrViewModel, airSlashViewModel, paddleSmashViewModel, bladeOrchardViewModel, bonkBurrowViewModel, netGuardianViewModel, barnyardBlitzViewModel, reflexLabViewModel, quiverQuestViewModel, sketchInvadersViewModel, mazeChomperViewModel, clankBrawlersViewModel, hoopStreakViewModel, sluggerDerbyViewModel, skyGliderViewModel, poseMimicViewModel, flameHopViewModel, fourInARowViewModel, chompFrenzyViewModel, jumpTriviaViewModel, swipe2048ViewModel, constellationViewModel, skyAlphabetViewModel, puddleHopperViewModel) {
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
                airSlashStateFlow = airSlashViewModel.uiState,
                isInAirSlashArenaFlow = isInAirSlashArenaFlow,
                paddleSmashStateFlow = paddleSmashViewModel.uiState,
                isInPaddleSmashArenaFlow = isInPaddleSmashArenaFlow,
                paddleSmashLiveArFrameFlow = paddleSmashViewModel.liveArFrame,
                bladeOrchardStateFlow = bladeOrchardViewModel.uiState,
                isInBladeOrchardArenaFlow = isInBladeOrchardArenaFlow,
                bladeOrchardLiveArFrameFlow = bladeOrchardViewModel.liveArFrame,
                bonkBurrowStateFlow = bonkBurrowViewModel.uiState,
                isInBonkBurrowArenaFlow = isInBonkBurrowArenaFlow,
                bonkBurrowLiveArFrameFlow = bonkBurrowViewModel.liveArFrame,
                netGuardianStateFlow = netGuardianViewModel.uiState,
                isInNetGuardianArenaFlow = isInNetGuardianArenaFlow,
                netGuardianLiveArFrameFlow = netGuardianViewModel.liveArFrame,
                barnyardBlitzStateFlow = barnyardBlitzViewModel.uiState,
                isInBarnyardBlitzArenaFlow = isInBarnyardBlitzArenaFlow,
                barnyardBlitzLiveArFrameFlow = barnyardBlitzViewModel.liveArFrame,
                reflexLabStateFlow = reflexLabViewModel.uiState,
                isInReflexLabArenaFlow = isInReflexLabArenaFlow,
                reflexLabLiveArFrameFlow = reflexLabViewModel.liveArFrame,
                quiverQuestStateFlow = quiverQuestViewModel.uiState,
                isInQuiverQuestArenaFlow = isInQuiverQuestArenaFlow,
                quiverQuestLiveArFrameFlow = quiverQuestViewModel.liveArFrame,
                sketchInvadersStateFlow = sketchInvadersViewModel.uiState,
                isInSketchInvadersArenaFlow = isInSketchInvadersArenaFlow,
                sketchInvadersLiveArFrameFlow = sketchInvadersViewModel.liveArFrame,
                mazeChomperStateFlow = mazeChomperViewModel.uiState,
                isInMazeChomperArenaFlow = isInMazeChomperArenaFlow,
                clankBrawlersStateFlow = clankBrawlersViewModel.uiState,
                isInClankBrawlersArenaFlow = isInClankBrawlersArenaFlow,
                hoopStreakStateFlow = hoopStreakViewModel.uiState,
                isInHoopStreakArenaFlow = isInHoopStreakArenaFlow,
                sluggerDerbyStateFlow = sluggerDerbyViewModel.uiState,
                isInSluggerDerbyArenaFlow = isInSluggerDerbyArenaFlow,
                skyGliderStateFlow = skyGliderViewModel.uiState,
                isInSkyGliderArenaFlow = isInSkyGliderArenaFlow,
                poseMimicStateFlow = poseMimicViewModel.uiState,
                isInPoseMimicArenaFlow = isInPoseMimicArenaFlow,
                flameHopStateFlow = flameHopViewModel.uiState,
                isInFlameHopArenaFlow = isInFlameHopArenaFlow,
                fourInARowStateFlow = fourInARowViewModel.uiState,
                isInFourInARowArenaFlow = isInFourInARowArenaFlow,
                chompFrenzyStateFlow = chompFrenzyViewModel.uiState,
                isInChompFrenzyArenaFlow = isInChompFrenzyArenaFlow,
                jumpTriviaStateFlow = jumpTriviaViewModel.uiState,
                isInJumpTriviaArenaFlow = isInJumpTriviaArenaFlow,
                swipe2048StateFlow = swipe2048ViewModel.uiState,
                isInSwipe2048ArenaFlow = isInSwipe2048ArenaFlow,
                constellationStateFlow = constellationViewModel.uiState,
                isInConstellationArenaFlow = isInConstellationArenaFlow,
                skyAlphabetStateFlow = skyAlphabetViewModel.uiState,
                isInSkyAlphabetArenaFlow = isInSkyAlphabetArenaFlow,
                puddleHopperStateFlow = puddleHopperViewModel.uiState,
                isInPuddleHopperArenaFlow = isInPuddleHopperArenaFlow,
                dashboardTvStateFlow = viewModel.dashboardTvState,
                tvLobbyStateFlow = tvLobbyStateFlow
            )
        }
    }
    val externalTvState by (externalTvManager?.tvState ?: remember { MutableStateFlow(ExternalTvState()) })
        .collectAsStateWithLifecycle()

    var hasAutoShownTutorial by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isInArena, isInCourtArena, isInSoccerArena, isInBalloonArena, isInJuglrArena, isInAirSlashArena, isInPaddleSmashArena, isInBladeOrchardArena, isInBonkBurrowArena, isInNetGuardianArena, isInBarnyardBlitzArena, isInReflexLabArena, isInQuiverQuestArena, isInSketchInvadersArena, isInMazeChomperArena, isInClankBrawlersArena, isInHoopStreakArena, isInSluggerDerbyArena, isInSkyGliderArena, isInPoseMimicArena, isInFlameHopArena, isInFourInARowArena, isInChompFrenzyArena, isInJumpTriviaArena, isInSwipe2048Arena, isInConstellationArena, isInSkyAlphabetArena, isInPuddleHopperArena) {
        isInArenaFlow.value = isInArena
        isInCourtArenaFlow.value = isInCourtArena
        isInSoccerArenaFlow.value = isInSoccerArena
        isInBalloonArenaFlow.value = isInBalloonArena
        isInJuglrArenaFlow.value = isInJuglrArena
        isInAirSlashArenaFlow.value = isInAirSlashArena
        isInPaddleSmashArenaFlow.value = isInPaddleSmashArena
        isInBladeOrchardArenaFlow.value = isInBladeOrchardArena
        isInBonkBurrowArenaFlow.value = isInBonkBurrowArena
        isInNetGuardianArenaFlow.value = isInNetGuardianArena
        isInBarnyardBlitzArenaFlow.value = isInBarnyardBlitzArena
        isInReflexLabArenaFlow.value = isInReflexLabArena
        isInQuiverQuestArenaFlow.value = isInQuiverQuestArena
        isInSketchInvadersArenaFlow.value = isInSketchInvadersArena
        isInMazeChomperArenaFlow.value = isInMazeChomperArena
        isInClankBrawlersArenaFlow.value = isInClankBrawlersArena
        isInHoopStreakArenaFlow.value = isInHoopStreakArena
        isInSluggerDerbyArenaFlow.value = isInSluggerDerbyArena
        isInSkyGliderArenaFlow.value = isInSkyGliderArena
        isInPoseMimicArenaFlow.value = isInPoseMimicArena
        isInFlameHopArenaFlow.value = isInFlameHopArena
        isInFourInARowArenaFlow.value = isInFourInARowArena
        isInChompFrenzyArenaFlow.value = isInChompFrenzyArena
        isInJumpTriviaArenaFlow.value = isInJumpTriviaArena
        isInSwipe2048ArenaFlow.value = isInSwipe2048Arena
        isInConstellationArenaFlow.value = isInConstellationArena
        isInSkyAlphabetArenaFlow.value = isInSkyAlphabetArena
        isInPuddleHopperArenaFlow.value = isInPuddleHopperArena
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
    LaunchedEffect(bonkBurrowViewModel) {
        bonkBurrowViewModel.exitHomeEvents.collect {
            bonkBurrowViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(netGuardianViewModel) {
        netGuardianViewModel.exitHomeEvents.collect {
            netGuardianViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(barnyardBlitzViewModel) {
        barnyardBlitzViewModel.exitHomeEvents.collect {
            barnyardBlitzViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(reflexLabViewModel) {
        reflexLabViewModel.exitHomeEvents.collect {
            reflexLabViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(quiverQuestViewModel) {
        quiverQuestViewModel.exitHomeEvents.collect {
            quiverQuestViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(sketchInvadersViewModel) {
        sketchInvadersViewModel.exitHomeEvents.collect {
            sketchInvadersViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(mazeChomperViewModel) {
        mazeChomperViewModel.exitHomeEvents.collect {
            mazeChomperViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(clankBrawlersViewModel) {
        clankBrawlersViewModel.exitHomeEvents.collect {
            clankBrawlersViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(hoopStreakViewModel) {
        hoopStreakViewModel.exitHomeEvents.collect {
            hoopStreakViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(sluggerDerbyViewModel) {
        sluggerDerbyViewModel.exitHomeEvents.collect {
            sluggerDerbyViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(skyGliderViewModel) {
        skyGliderViewModel.exitHomeEvents.collect {
            skyGliderViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(poseMimicViewModel) {
        poseMimicViewModel.exitHomeEvents.collect {
            poseMimicViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(flameHopViewModel) {
        flameHopViewModel.exitHomeEvents.collect {
            flameHopViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(fourInARowViewModel) {
        fourInARowViewModel.exitHomeEvents.collect {
            fourInARowViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(chompFrenzyViewModel) {
        chompFrenzyViewModel.exitHomeEvents.collect {
            chompFrenzyViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(jumpTriviaViewModel) {
        jumpTriviaViewModel.exitHomeEvents.collect {
            jumpTriviaViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(swipe2048ViewModel) {
        swipe2048ViewModel.exitHomeEvents.collect {
            swipe2048ViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(constellationViewModel) {
        constellationViewModel.exitHomeEvents.collect {
            constellationViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(skyAlphabetViewModel) {
        skyAlphabetViewModel.exitHomeEvents.collect {
            skyAlphabetViewModel.stopGameLoop()
            navController.popBackStack(ROUTE_HOME, inclusive = false)
        }
    }
    LaunchedEffect(puddleHopperViewModel) {
        puddleHopperViewModel.exitHomeEvents.collect {
            puddleHopperViewModel.stopGameLoop()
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
        ROUTE_SETUP, ROUTE_COURT_SETUP, ROUTE_SOCCER_SETUP, ROUTE_JUGLR_SETUP, ROUTE_AIRSLASH_SETUP, ROUTE_PADDLE_SMASH_SETUP, ROUTE_BLADE_ORCHARD_SETUP, ROUTE_BONK_BURROW_SETUP, ROUTE_NET_GUARDIAN_SETUP, ROUTE_BARNYARD_BLITZ_SETUP, ROUTE_REFLEX_LAB_SETUP, ROUTE_QUIVER_QUEST_SETUP, ROUTE_SKETCH_INVADERS_SETUP, ROUTE_MAZE_CHOMPER_SETUP, ROUTE_CLANK_BRAWLERS_SETUP, ROUTE_HOOP_STREAK_SETUP, ROUTE_SLUGGER_DERBY_SETUP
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
            ROUTE_PADDLE_SMASH_SETUP -> TvLobbyGame.PADDLE_SMASH
            ROUTE_BLADE_ORCHARD_SETUP -> TvLobbyGame.BLADE_ORCHARD
            ROUTE_BONK_BURROW_SETUP -> TvLobbyGame.BONK_BURROW
            ROUTE_NET_GUARDIAN_SETUP -> TvLobbyGame.NET_GUARDIAN
            ROUTE_BARNYARD_BLITZ_SETUP -> TvLobbyGame.BARNYARD_BLITZ
            ROUTE_REFLEX_LAB_SETUP -> TvLobbyGame.REFLEX_LAB
            ROUTE_QUIVER_QUEST_SETUP -> TvLobbyGame.QUIVER_QUEST
            ROUTE_SKETCH_INVADERS_SETUP -> TvLobbyGame.SKETCH_INVADERS
            ROUTE_MAZE_CHOMPER_SETUP -> TvLobbyGame.MAZE_CHOMPER
            ROUTE_CLANK_BRAWLERS_SETUP -> TvLobbyGame.CLANK_BRAWLERS
            ROUTE_HOOP_STREAK_SETUP -> TvLobbyGame.HOOP_STREAK
            ROUTE_SLUGGER_DERBY_SETUP -> TvLobbyGame.SLUGGER_DERBY
            ROUTE_SKY_GLIDER_SETUP -> TvLobbyGame.SKY_GLIDER
            ROUTE_POSE_MIMIC_SETUP -> TvLobbyGame.POSE_MIMIC
            ROUTE_FLAME_HOP_SETUP -> TvLobbyGame.FLAME_HOP
            ROUTE_FOUR_IN_A_ROW_SETUP -> TvLobbyGame.FOUR_IN_A_ROW
            ROUTE_CHOMP_FRENZY_SETUP -> TvLobbyGame.CHOMP_FRENZY
            ROUTE_JUMP_TRIVIA_SETUP -> TvLobbyGame.JUMP_TRIVIA
            ROUTE_SWIPE_2048_SETUP -> TvLobbyGame.SWIPE_2048
            ROUTE_CONSTELLATION_SETUP -> TvLobbyGame.CONSTELLATION_MATCH
            ROUTE_SKY_ALPHABET_SETUP -> TvLobbyGame.SKY_ALPHABET
            ROUTE_PUDDLE_HOPPER_SETUP -> TvLobbyGame.PUDDLE_HOPPER
            else -> null
        }
        val maxPlayers = when (setupGame) {
            TvLobbyGame.BOWLING -> 6
            TvLobbyGame.FLAME_HOP -> 4
            TvLobbyGame.CHOMP_FRENZY -> 4
            TvLobbyGame.JUMP_TRIVIA -> 4
            TvLobbyGame.COURT, TvLobbyGame.SOCCER, TvLobbyGame.PADDLE_SMASH, TvLobbyGame.BLADE_ORCHARD, TvLobbyGame.BONK_BURROW, TvLobbyGame.NET_GUARDIAN, TvLobbyGame.BARNYARD_BLITZ, TvLobbyGame.REFLEX_LAB, TvLobbyGame.QUIVER_QUEST, TvLobbyGame.SKETCH_INVADERS, TvLobbyGame.MAZE_CHOMPER, TvLobbyGame.CLANK_BRAWLERS, TvLobbyGame.HOOP_STREAK, TvLobbyGame.SLUGGER_DERBY, TvLobbyGame.SKY_GLIDER, TvLobbyGame.POSE_MIMIC, TvLobbyGame.FOUR_IN_A_ROW, TvLobbyGame.CONSTELLATION_MATCH, TvLobbyGame.SKY_ALPHABET, TvLobbyGame.PUDDLE_HOPPER -> 2
            TvLobbyGame.JUGLR, TvLobbyGame.AIRSLASH, TvLobbyGame.SWIPE_2048 -> 1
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
            bowlingAndCoreRoutes(
                navController = navController,
                viewModel = viewModel,
                cloudViewModel = cloudViewModel,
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
                viewModel = viewModel,
                courtViewModel = courtViewModel,
                soccerViewModel = soccerViewModel,
                balloonViewModel = balloonViewModel,
                juglrViewModel = juglrViewModel,
                airSlashViewModel = airSlashViewModel,
                paddleSmashViewModel = paddleSmashViewModel,
                bladeOrchardViewModel = bladeOrchardViewModel,
                bonkBurrowViewModel = bonkBurrowViewModel,
                netGuardianViewModel = netGuardianViewModel,
                barnyardBlitzViewModel = barnyardBlitzViewModel,
                reflexLabViewModel = reflexLabViewModel,
                quiverQuestViewModel = quiverQuestViewModel,
                sketchInvadersViewModel = sketchInvadersViewModel,
                mazeChomperViewModel = mazeChomperViewModel,
                clankBrawlersViewModel = clankBrawlersViewModel,
                hoopStreakViewModel = hoopStreakViewModel,
                sluggerDerbyViewModel = sluggerDerbyViewModel,
                skyGliderViewModel = skyGliderViewModel,
                poseMimicViewModel = poseMimicViewModel,
                flameHopViewModel = flameHopViewModel,
                fourInARowViewModel = fourInARowViewModel,
                chompFrenzyViewModel = chompFrenzyViewModel,
                jumpTriviaViewModel = jumpTriviaViewModel,
                swipe2048ViewModel = swipe2048ViewModel,
                constellationViewModel = constellationViewModel,
                skyAlphabetViewModel = skyAlphabetViewModel,
                puddleHopperViewModel = puddleHopperViewModel,
                ui = ArcadeNavUiState(
                    settings = settings,
                    bowlerLoadout = bowlerLoadout,
                    courtSetupConfig = courtSetupConfig,
                    courtState = courtState,
                    soccerSetupConfig = soccerSetupConfig,
                    soccerState = soccerState,
                    balloonSetupConfig = balloonSetupConfig,
                    balloonState = balloonState,
                    juglrSetupConfig = juglrSetupConfig,
                    juglrState = juglrState,
                    paddleSmashSetupConfig = paddleSmashSetupConfig,
                    paddleSmashState = paddleSmashState,
                    paddleSmashLiveArFrame = paddleSmashLiveArFrame,
                    bladeOrchardSetupConfig = bladeOrchardSetupConfig,
                    bladeOrchardState = bladeOrchardState,
                    bladeOrchardLiveArFrame = bladeOrchardLiveArFrame,
                    bonkBurrowState = bonkBurrowState,
                    bonkBurrowLiveArFrame = bonkBurrowLiveArFrame,
                    netGuardianState = netGuardianState,
                    netGuardianLiveArFrame = netGuardianLiveArFrame,
                    barnyardBlitzState = barnyardBlitzState,
                    barnyardBlitzLiveArFrame = barnyardBlitzLiveArFrame,
                    reflexLabState = reflexLabState,
                    reflexLabLiveArFrame = reflexLabLiveArFrame,
                    quiverQuestState = quiverQuestState,
                    quiverQuestLiveArFrame = quiverQuestLiveArFrame,
                    sketchInvadersState = sketchInvadersState,
                    sketchInvadersLiveArFrame = sketchInvadersLiveArFrame,
                    mazeChomperState = mazeChomperState,
                    clankBrawlersState = clankBrawlersState,
                    hoopStreakState = hoopStreakState,
                    sluggerDerbyState = sluggerDerbyState,
                    skyGliderState = skyGliderState,
                    poseMimicState = poseMimicState,
                    flameHopState = flameHopState,
                    fourInARowState = fourInARowState,
                    chompFrenzyState = chompFrenzyState,
                    jumpTriviaState = jumpTriviaState,
                    swipe2048State = swipe2048State,
                    constellationState = constellationState,
                    skyAlphabetState = skyAlphabetState,
                    puddleHopperState = puddleHopperState,
                    airSlashSetupConfig = airSlashSetupConfig,
                    airSlashState = airSlashState
                )
            )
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
                            nextBanner = "${outcome.existingName} already checked in â€” step aside"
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
                        ROUTE_PADDLE_SMASH_SETUP -> TvLobbyGame.PADDLE_SMASH
                        ROUTE_BLADE_ORCHARD_SETUP -> TvLobbyGame.BLADE_ORCHARD
            ROUTE_BONK_BURROW_SETUP -> TvLobbyGame.BONK_BURROW
            ROUTE_NET_GUARDIAN_SETUP -> TvLobbyGame.NET_GUARDIAN
            ROUTE_BARNYARD_BLITZ_SETUP -> TvLobbyGame.BARNYARD_BLITZ
            ROUTE_REFLEX_LAB_SETUP -> TvLobbyGame.REFLEX_LAB
            ROUTE_QUIVER_QUEST_SETUP -> TvLobbyGame.QUIVER_QUEST
            ROUTE_SKETCH_INVADERS_SETUP -> TvLobbyGame.SKETCH_INVADERS
            ROUTE_MAZE_CHOMPER_SETUP -> TvLobbyGame.MAZE_CHOMPER
            ROUTE_CLANK_BRAWLERS_SETUP -> TvLobbyGame.CLANK_BRAWLERS
            ROUTE_HOOP_STREAK_SETUP -> TvLobbyGame.HOOP_STREAK
            ROUTE_SLUGGER_DERBY_SETUP -> TvLobbyGame.SLUGGER_DERBY
            ROUTE_SKY_GLIDER_SETUP -> TvLobbyGame.SKY_GLIDER
            ROUTE_POSE_MIMIC_SETUP -> TvLobbyGame.POSE_MIMIC
            ROUTE_FLAME_HOP_SETUP -> TvLobbyGame.FLAME_HOP
            ROUTE_FOUR_IN_A_ROW_SETUP -> TvLobbyGame.FOUR_IN_A_ROW
            ROUTE_CHOMP_FRENZY_SETUP -> TvLobbyGame.CHOMP_FRENZY
            ROUTE_JUMP_TRIVIA_SETUP -> TvLobbyGame.JUMP_TRIVIA
            ROUTE_SWIPE_2048_SETUP -> TvLobbyGame.SWIPE_2048
            ROUTE_CONSTELLATION_SETUP -> TvLobbyGame.CONSTELLATION_MATCH
            ROUTE_SKY_ALPHABET_SETUP -> TvLobbyGame.SKY_ALPHABET
            ROUTE_PUDDLE_HOPPER_SETUP -> TvLobbyGame.PUDDLE_HOPPER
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
                        TvLobbyGame.PADDLE_SMASH -> {
                            paddleSmashViewModel.applyLobbyCheckedInPlayers(names)
                            paddleSmashViewModel.startNewSession()
                            navController.navigate(ROUTE_PADDLE_SMASH_ARENA)
                        }
                        TvLobbyGame.BLADE_ORCHARD -> {
                            bladeOrchardViewModel.applyLobbyCheckedInPlayers(names)
                            bladeOrchardViewModel.startNewMatch()
                            navController.navigate(ROUTE_BLADE_ORCHARD_ARENA)
                        }
                        TvLobbyGame.BONK_BURROW -> {
                            bonkBurrowViewModel.applyLobbyCheckedInPlayers(names)
                            bonkBurrowViewModel.startNewMatch()
                            navController.navigate(ROUTE_BONK_BURROW_ARENA)
                        }
                        TvLobbyGame.NET_GUARDIAN -> {
                            netGuardianViewModel.applyLobbyCheckedInPlayers(names)
                            netGuardianViewModel.startNewMatch()
                            navController.navigate(ROUTE_NET_GUARDIAN_ARENA)
                        }
                        TvLobbyGame.BARNYARD_BLITZ -> {
                            barnyardBlitzViewModel.applyLobbyCheckedInPlayers(names)
                            barnyardBlitzViewModel.startNewMatch()
                            navController.navigate(ROUTE_BARNYARD_BLITZ_ARENA)
                        }
                        TvLobbyGame.REFLEX_LAB -> {
                            reflexLabViewModel.startNewMatch()
                            navController.navigate(ROUTE_REFLEX_LAB_ARENA)
                        }
                        TvLobbyGame.QUIVER_QUEST -> {
                            quiverQuestViewModel.applyLobbyCheckedInPlayers(names)
                            quiverQuestViewModel.startNewMatch()
                            navController.navigate(ROUTE_QUIVER_QUEST_ARENA)
                        }
                        TvLobbyGame.SKETCH_INVADERS -> {
                            sketchInvadersViewModel.startNewMatch()
                            navController.navigate(ROUTE_SKETCH_INVADERS_ARENA)
                        }
                        TvLobbyGame.MAZE_CHOMPER -> {
                            mazeChomperViewModel.startNewMatch()
                            navController.navigate(ROUTE_MAZE_CHOMPER_ARENA)
                        }
                        TvLobbyGame.CLANK_BRAWLERS -> {
                            clankBrawlersViewModel.startNewMatch()
                            navController.navigate(ROUTE_CLANK_BRAWLERS_ARENA)
                        }
                        TvLobbyGame.HOOP_STREAK -> {
                            hoopStreakViewModel.startNewMatch()
                            navController.navigate(ROUTE_HOOP_STREAK_ARENA)
                        }
                        TvLobbyGame.SLUGGER_DERBY -> {
                            sluggerDerbyViewModel.startNewMatch()
                            navController.navigate(ROUTE_SLUGGER_DERBY_ARENA)
                        }
                        TvLobbyGame.SKY_GLIDER -> {
                            skyGliderViewModel.startNewMatch()
                            navController.navigate(ROUTE_SKY_GLIDER_ARENA)
                        }
                        TvLobbyGame.POSE_MIMIC -> {
                            poseMimicViewModel.startNewMatch()
                            navController.navigate(ROUTE_POSE_MIMIC_ARENA)
                        }
                        TvLobbyGame.FLAME_HOP -> {
                            flameHopViewModel.startNewMatch()
                            navController.navigate(ROUTE_FLAME_HOP_ARENA)
                        }
                        TvLobbyGame.FOUR_IN_A_ROW -> {
                            fourInARowViewModel.startNewMatch()
                            navController.navigate(ROUTE_FOUR_IN_A_ROW_ARENA)
                        }
                        TvLobbyGame.CHOMP_FRENZY -> {
                            chompFrenzyViewModel.startNewMatch()
                            navController.navigate(ROUTE_CHOMP_FRENZY_ARENA)
                        }
                        TvLobbyGame.JUMP_TRIVIA -> {
                            jumpTriviaViewModel.startNewMatch()
                            navController.navigate(ROUTE_JUMP_TRIVIA_ARENA)
                        }
                        TvLobbyGame.SWIPE_2048 -> {
                            swipe2048ViewModel.startNewMatch()
                            navController.navigate(ROUTE_SWIPE_2048_ARENA)
                        }
                        TvLobbyGame.CONSTELLATION_MATCH -> {
                            constellationViewModel.startNewMatch()
                            navController.navigate(ROUTE_CONSTELLATION_ARENA)
                        }
                        TvLobbyGame.SKY_ALPHABET -> {
                            skyAlphabetViewModel.startNewMatch()
                            navController.navigate(ROUTE_SKY_ALPHABET_ARENA)
                        }
                        TvLobbyGame.PUDDLE_HOPPER -> {
                            puddleHopperViewModel.startNewMatch()
                            navController.navigate(ROUTE_PUDDLE_HOPPER_ARENA)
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
                        TvLobbyGame.PADDLE_SMASH -> ROUTE_PADDLE_SMASH_SETUP
                        TvLobbyGame.BLADE_ORCHARD -> ROUTE_BLADE_ORCHARD_SETUP
                        TvLobbyGame.BONK_BURROW -> ROUTE_BONK_BURROW_SETUP
                        TvLobbyGame.NET_GUARDIAN -> ROUTE_NET_GUARDIAN_SETUP
                        TvLobbyGame.BARNYARD_BLITZ -> ROUTE_BARNYARD_BLITZ_SETUP
                        TvLobbyGame.REFLEX_LAB -> ROUTE_REFLEX_LAB_SETUP
                        TvLobbyGame.QUIVER_QUEST -> ROUTE_QUIVER_QUEST_SETUP
                        TvLobbyGame.SKETCH_INVADERS -> ROUTE_SKETCH_INVADERS_SETUP
                        TvLobbyGame.MAZE_CHOMPER -> ROUTE_MAZE_CHOMPER_SETUP
                        TvLobbyGame.CLANK_BRAWLERS -> ROUTE_CLANK_BRAWLERS_SETUP
                        TvLobbyGame.HOOP_STREAK -> ROUTE_HOOP_STREAK_SETUP
                        TvLobbyGame.SLUGGER_DERBY -> ROUTE_SLUGGER_DERBY_SETUP
                        TvLobbyGame.SKY_GLIDER -> ROUTE_SKY_GLIDER_SETUP
                        TvLobbyGame.POSE_MIMIC -> ROUTE_POSE_MIMIC_SETUP
                        TvLobbyGame.FLAME_HOP -> ROUTE_FLAME_HOP_SETUP
                        TvLobbyGame.FOUR_IN_A_ROW -> ROUTE_FOUR_IN_A_ROW_SETUP
                        TvLobbyGame.CHOMP_FRENZY -> ROUTE_CHOMP_FRENZY_SETUP
                        TvLobbyGame.JUMP_TRIVIA -> ROUTE_JUMP_TRIVIA_SETUP
                        TvLobbyGame.SWIPE_2048 -> ROUTE_SWIPE_2048_SETUP
                        TvLobbyGame.CONSTELLATION_MATCH -> ROUTE_CONSTELLATION_SETUP
                        TvLobbyGame.SKY_ALPHABET -> ROUTE_SKY_ALPHABET_SETUP
                        TvLobbyGame.PUDDLE_HOPPER -> ROUTE_PUDDLE_HOPPER_SETUP
                    }
                    navController.navigate(setupRoute)
                } else if (isSetupRoute && (res.launchTriggered || res.skipCheckInTriggered)) {
                    lobbyGestureTracker.reset()
                    startTargetGame()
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
