package com.kodersoft

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.kodersoft.model.ScreenOrientationOption
import com.kodersoft.ui.screens.BowlingArenaScreen
import com.kodersoft.ui.screens.CalibrationScreen
import com.kodersoft.ui.screens.HallOfFameScreen
import com.kodersoft.ui.screens.HomeScreen
import com.kodersoft.ui.screens.MatchSetupScreen
import com.kodersoft.ui.screens.SettingsScreen
import com.kodersoft.ui.theme.StrikeMotionTheme
import com.kodersoft.viewmodel.StrikeMotionViewModel

private const val ROUTE_HOME = "home"
private const val ROUTE_SETUP = "setup"
private const val ROUTE_ARENA = "arena"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_CALIBRATION = "calibration"
private const val ROUTE_HALL_OF_FAME = "hall_of_fame"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StrikeMotionTheme {
                StrikeMotionApp(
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
}

@Composable
fun StrikeMotionApp(
    onApplyOrientation: (ScreenOrientationOption) -> Unit,
    viewModel: StrikeMotionViewModel = viewModel()
) {
    val navController = rememberNavController()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val careerStats by viewModel.careerStats.collectAsStateWithLifecycle()
    val progression by viewModel.progression.collectAsStateWithLifecycle()
    val matchConfig by viewModel.matchConfig.collectAsStateWithLifecycle()
    val topScores by viewModel.topScores.collectAsStateWithLifecycle()
    val recentMatches by viewModel.recentMatches.collectAsStateWithLifecycle()
    val setupDrafts by viewModel.setupDrafts.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val obstacleAnimPhase by viewModel.obstacleAnimPhase.collectAsStateWithLifecycle()

    LaunchedEffect(settings.screenOrientation) {
        onApplyOrientation(settings.screenOrientation)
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
                onPlayMatch = { navController.navigate(ROUTE_SETUP) },
                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                onOpenHallOfFame = { navController.navigate(ROUTE_HALL_OF_FAME) },
                onQuickFlipCamera = viewModel::flipCameraLens
            )
        }

        composable(ROUTE_SETUP) {
            MatchSetupScreen(
                drafts = setupDrafts,
                matchConfig = matchConfig,
                specialLanes = viewModel.specialLanes,
                progression = progression,
                settings = settings,
                onBack = { navController.popBackStack() },
                onSelectMode = viewModel::setGameMode,
                onSelectDifficulty = viewModel::setDifficulty,
                onSelectSpecialLane = viewModel::selectSpecialLane,
                onSelectChallenge = viewModel::selectChallenge,
                onToggleAimMagnet = viewModel::setAimMagnetEnabled,
                onToggleReleaseForgiveness = viewModel::setReleaseForgivenessEnabled,
                onToggleTrackingGrace = viewModel::setTrackingGraceEnabled,
                onToggleSpinDamping = viewModel::setSpinDampingEnabled,
                onToggleBumperAutoDisableStreak = viewModel::setBumperAutoDisableStreak,
                onToggleBumperAutoDisableTenthFrame = viewModel::setBumperAutoDisableTenthFrame,
                onSelectLaneTheme = viewModel::selectLaneTheme,
                onSelectPinSetTheme = viewModel::selectPinSetTheme,
                onSetPlayerCount = viewModel::setPlayerCount,
                onToggleSoloAi = viewModel::toggleSoloAiOpponent,
                onNameChange = viewModel::updatePlayerName,
                onBallThemeChange = viewModel::updatePlayerBallTheme,
                onAvatarChange = viewModel::updatePlayerAvatar,
                onHandednessChange = viewModel::updatePlayerHandedness,
                onBumpersChange = viewModel::updatePlayerBumpers,
                onAiToggle = viewModel::updatePlayerAi,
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
                onPoseDetected = viewModel::onPoseDetected,
                onConfirmReady = viewModel::confirmReadyAndBegin,
                onStartBackCameraCountdown = { viewModel.startBackCameraCountdown(10) },
                onCancelBackCameraCountdown = viewModel::cancelBackCameraCountdown,
                onSkipLanePreview = viewModel::skipLanePreview,
                onSelectSpareDrill = viewModel::selectSpareDrill,
                onOpenCalibration = {
                    viewModel.cancelBackCameraCountdown()
                    navController.navigate(ROUTE_CALIBRATION)
                },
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
                onRematch = viewModel::rematch,
                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                onExitHome = {
                    viewModel.stopMatchLoop()
                    navController.popBackStack(ROUTE_HOME, inclusive = false)
                }
            )
        }

        composable(ROUTE_SETTINGS) {
            SettingsScreen(
                settings = settings,
                onBack = { navController.popBackStack() },
                onOpenCalibration = { navController.navigate(ROUTE_CALIBRATION) },
                onResetCalibration = viewModel::clearBodyCalibration,
                onSelectCameraLens = viewModel::setCameraLens,
                onToggleMirror = viewModel::setMirrorTracking,
                onSelectOrientation = viewModel::setScreenOrientation,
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
                onToggleHaptics = viewModel::setHapticsEnabled
            )
        }

        composable(ROUTE_CALIBRATION) {
            CalibrationScreen(
                settings = settings,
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
                progression = progression,
                settings = settings,
                onSelectLaneTheme = viewModel::selectLaneTheme,
                onSelectPinSetTheme = viewModel::selectPinSetTheme,
                onBack = { navController.popBackStack() },
                onPlayNow = { navController.navigate(ROUTE_SETUP) },
                onClearHistory = viewModel::clearHistory
            )
        }
    }
}
