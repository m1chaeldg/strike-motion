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
        val skyGliderViewModel: SkyGliderViewModel = viewModel(key = "skyglider_$uid")
        val poseMimicViewModel: PoseMimicViewModel = viewModel(key = "posemimic_$uid")
        val flameHopViewModel: FlameHopViewModel = viewModel(key = "flamehop_$uid")
        val fourInARowViewModel: FourInARowViewModel = viewModel(key = "fourinarow_$uid")
        val chompFrenzyViewModel: ChompFrenzyViewModel = viewModel(key = "chompfrenzy_$uid")
        val jumpTriviaViewModel: JumpTriviaViewModel = viewModel(key = "jumptrivia_$uid")
        val swipe2048ViewModel: Swipe2048ViewModel = viewModel(key = "swipe2048_$uid")
        val constellationViewModel: ConstellationViewModel = viewModel(key = "constellation_$uid")
        val skyAlphabetViewModel: SkyAlphabetViewModel = viewModel(key = "skyalphabet_$uid")
        val puddleHopperViewModel: PuddleHopperViewModel = viewModel(key = "puddlehopper_$uid")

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
            cloudViewModel = cloudViewModel,
            currentUserId = currentUserId,
            onExitOfflineToSignIn = onExitOfflineToSignIn
        )
    }
}

