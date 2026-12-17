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
private const val ROUTE_AIRSLASH_SETUP = "airslash_setup"
private const val ROUTE_AIRSLASH_ARENA = "airslash_arena"
private const val ROUTE_PADDLE_SMASH_SETUP = "paddle_smash_setup"
private const val ROUTE_PADDLE_SMASH_ARENA = "paddle_smash_arena"
private const val ROUTE_BLADE_ORCHARD_SETUP = "blade_orchard_setup"
private const val ROUTE_BLADE_ORCHARD_ARENA = "blade_orchard_arena"
private const val ROUTE_BONK_BURROW_SETUP = "bonk_burrow_setup"
private const val ROUTE_BONK_BURROW_ARENA = "bonk_burrow_arena"
private const val ROUTE_NET_GUARDIAN_SETUP = "net_guardian_setup"
private const val ROUTE_NET_GUARDIAN_ARENA = "net_guardian_arena"
private const val ROUTE_BARNYARD_BLITZ_SETUP = "barnyard_blitz_setup"
private const val ROUTE_BARNYARD_BLITZ_ARENA = "barnyard_blitz_arena"
private const val ROUTE_REFLEX_LAB_SETUP = "reflex_lab_setup"
private const val ROUTE_REFLEX_LAB_ARENA = "reflex_lab_arena"
private const val ROUTE_QUIVER_QUEST_SETUP = "quiver_quest_setup"
private const val ROUTE_QUIVER_QUEST_ARENA = "quiver_quest_arena"
private const val ROUTE_SKETCH_INVADERS_SETUP = "sketch_invaders_setup"
private const val ROUTE_SKETCH_INVADERS_ARENA = "sketch_invaders_arena"
private const val ROUTE_MAZE_CHOMPER_SETUP = "maze_chomper_setup"
private const val ROUTE_MAZE_CHOMPER_ARENA = "maze_chomper_arena"
private const val ROUTE_CLANK_BRAWLERS_SETUP = "clank_brawlers_setup"
private const val ROUTE_CLANK_BRAWLERS_ARENA = "clank_brawlers_arena"
private const val ROUTE_HOOP_STREAK_SETUP = "hoop_streak_setup"
private const val ROUTE_HOOP_STREAK_ARENA = "hoop_streak_arena"
private const val ROUTE_SLUGGER_DERBY_SETUP = "slugger_derby_setup"
private const val ROUTE_SLUGGER_DERBY_ARENA = "slugger_derby_arena"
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

private const val OFFLINE_LOCAL_USER_ID = "local_offline"

@Composable
fun StrikeMotionAuthGate(
    onApplyOrientation: (ScreenOrientationOption) -> Unit,
    auth: FirebaseAuth? = null
) {
    val context = LocalContext.current
    val firebaseAuth = remember(context, auth) {
        auth ?: runCatching {
            if (FirebaseApp.getApps(context).isNotEmpty()) Firebase.auth else null
        }.getOrNull()
    }

    if (firebaseAuth == null) {
        StrikeMotionSession(
            uid = OFFLINE_LOCAL_USER_ID,
            displayName = null,
            cloudViewModel = null,
            onApplyOrientation = onApplyOrientation
        )
        return
    }

    var useOfflineMode by rememberSaveable { mutableStateOf(false) }
    val currentUser by firebaseAuth.authStateFlow().collectAsStateWithLifecycle(initialValue = firebaseAuth.currentUser)
    val user = currentUser

    if (user == null && !useOfflineMode) {
        StrikeMotionTheme(darkTheme = isSystemInDarkTheme()) {
            AuthScreen(
                onAuthSuccess = {
                    // AuthStateListener updates currentUser reactively
                },
                onContinueOffline = {
                    useOfflineMode = true
                }
            )
        }
    } else if (user == null) {
        StrikeMotionSession(
            uid = OFFLINE_LOCAL_USER_ID,
            displayName = null,
            cloudViewModel = null,
            onApplyOrientation = onApplyOrientation,
            onExitOfflineToSignIn = { useOfflineMode = false }
        )
    } else {
        val uid = user.uid
        key(uid) {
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

            StrikeMotionSession(
                uid = uid,
                displayName = user.displayName,
                cloudViewModel = cloudViewModel,
                onApplyOrientation = onApplyOrientation
            )
        }
    }
}

@Composable
private fun StrikeMotionSession(
    uid: String,
    displayName: String?,
    cloudViewModel: CloudSyncViewModel?,
    onApplyOrientation: (ScreenOrientationOption) -> Unit,
    onExitOfflineToSignIn: (() -> Unit)? = null
) {
    key(uid) {
        val gameViewModel: StrikeMotionViewModel = viewModel(key = "game_$uid")
        val courtViewModel: CourtViewModel = viewModel(key = "court_$uid")
        val soccerViewModel: SoccerViewModel = viewModel(key = "soccer_$uid")
        val balloonViewModel: BalloonViewModel = viewModel(key = "balloon_$uid")
        val juglrViewModel: JuglrViewModel = viewModel(key = "juglr_$uid")
        val airSlashViewModel: AirSlashViewModel = viewModel(key = "airslash_$uid")
        val paddleSmashViewModel: PaddleSmashViewModel = viewModel(key = "paddlesmash_$uid")
        val bladeOrchardViewModel: BladeOrchardViewModel = viewModel(key = "bladeorchard_$uid")
        val bonkBurrowViewModel: BonkBurrowViewModel = viewModel(key = "bonkburrow_$uid")
        val netGuardianViewModel: NetGuardianViewModel = viewModel(key = "netguardian_$uid")
        val barnyardBlitzViewModel: BarnyardBlitzViewModel = viewModel(key = "barnyardblitz_$uid")
        val reflexLabViewModel: ReflexLabViewModel = viewModel(key = "reflexlab_$uid")
        val quiverQuestViewModel: QuiverQuestViewModel = viewModel(key = "quiverquest_$uid")
        val sketchInvadersViewModel: SketchInvadersViewModel = viewModel(key = "sketchinvaders_$uid")
        val mazeChomperViewModel: MazeChomperViewModel = viewModel(key = "mazechomper_$uid")
        val clankBrawlersViewModel: ClankBrawlersViewModel = viewModel(key = "clankbrawlers_$uid")
        val hoopStreakViewModel: HoopStreakViewModel = viewModel(key = "hoopstreak_$uid")
        val sluggerDerbyViewModel: SluggerDerbyViewModel = viewModel(key = "sluggerderby_$uid")

        val savedProfilesForBalloon by gameViewModel.savedBowlerProfiles.collectAsStateWithLifecycle()
        LaunchedEffect(uid, displayName, savedProfilesForBalloon) {
            displayName?.takeIf { it.isNotBlank() }?.let {
                gameViewModel.seedDefaultPlayerName(it)
                courtViewModel.seedDefaultPlayerName(it)
                soccerViewModel.seedDefaultPlayerName(it)
                airSlashViewModel.seedDefaultPlayerName(it)
            }
            balloonViewModel.seedFromSavedProfiles(savedProfilesForBalloon, displayName)
            juglrViewModel.seedFromSavedProfiles(savedProfilesForBalloon, displayName)
            paddleSmashViewModel.seedFromSavedProfiles(savedProfilesForBalloon, displayName)
            bladeOrchardViewModel.seedFromSavedProfiles(savedProfilesForBalloon, displayName)
        }

        StrikeMotionRoot(
            onApplyOrientation = onApplyOrientation,
            viewModel = gameViewModel,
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
            cloudViewModel = cloudViewModel,
            currentUserId = uid,
            onExitOfflineToSignIn = onExitOfflineToSignIn
        )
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
    cloudViewModel: CloudSyncViewModel?,
    currentUserId: String,
    onExitOfflineToSignIn: (() -> Unit)? = null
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
            cloudViewModel = cloudViewModel,
            currentUserId = currentUserId,
            onExitOfflineToSignIn = onExitOfflineToSignIn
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

    val externalTvManager = remember(activity, viewModel, courtViewModel, soccerViewModel, balloonViewModel, juglrViewModel, airSlashViewModel, paddleSmashViewModel, bladeOrchardViewModel, bonkBurrowViewModel, netGuardianViewModel, barnyardBlitzViewModel, reflexLabViewModel, quiverQuestViewModel, sketchInvadersViewModel, mazeChomperViewModel, clankBrawlersViewModel, hoopStreakViewModel, sluggerDerbyViewModel) {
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
                dashboardTvStateFlow = viewModel.dashboardTvState,
                tvLobbyStateFlow = tvLobbyStateFlow
            )
        }
    }
    val externalTvState by (externalTvManager?.tvState ?: remember { MutableStateFlow(ExternalTvState()) })
        .collectAsStateWithLifecycle()

    var hasAutoShownTutorial by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isInArena, isInCourtArena, isInSoccerArena, isInBalloonArena, isInJuglrArena, isInAirSlashArena, isInPaddleSmashArena, isInBladeOrchardArena, isInBonkBurrowArena, isInNetGuardianArena, isInBarnyardBlitzArena, isInReflexLabArena, isInQuiverQuestArena, isInSketchInvadersArena, isInMazeChomperArena, isInClankBrawlersArena, isInHoopStreakArena, isInSluggerDerbyArena) {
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
            else -> null
        }
        val maxPlayers = when (setupGame) {
            TvLobbyGame.BOWLING -> 6
            TvLobbyGame.COURT, TvLobbyGame.SOCCER, TvLobbyGame.PADDLE_SMASH, TvLobbyGame.BLADE_ORCHARD, TvLobbyGame.BONK_BURROW, TvLobbyGame.NET_GUARDIAN, TvLobbyGame.BARNYARD_BLITZ, TvLobbyGame.REFLEX_LAB, TvLobbyGame.QUIVER_QUEST, TvLobbyGame.SKETCH_INVADERS, TvLobbyGame.MAZE_CHOMPER, TvLobbyGame.CLANK_BRAWLERS, TvLobbyGame.HOOP_STREAK, TvLobbyGame.SLUGGER_DERBY -> 2
            TvLobbyGame.JUGLR, TvLobbyGame.AIRSLASH -> 1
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
                onSyncNow = { cloudViewModel?.syncNow() },
                onSignOut = {
                    if (cloudViewModel != null) {
                        signOutGoogle(
                            credentialManager = credentialManager,
                            scope = scope,
                            onBeforeSignOut = { viewModel.stopMatchLoop() }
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
