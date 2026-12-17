package com.kodersoft.games.bowling

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.TvOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kodersoft.R
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.BallTheme
import com.kodersoft.core.model.BowlingUiState
import com.kodersoft.core.model.CameraLensOption
import com.kodersoft.core.model.ExternalTvState
import com.kodersoft.core.model.GameMode
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.MatchPhase
import com.kodersoft.core.model.MotionTrackingState
import com.kodersoft.core.model.PlayerIdentityStatus
import com.kodersoft.core.model.PlayerMatchState
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.SpareDrillPreset
import com.kodersoft.core.model.ThrowImpulse
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.model.TrajectoryPreviewMode
import com.kodersoft.core.motion.PoseCameraView
import com.kodersoft.core.ui.components.ArcadeScoreboardStrip
import com.kodersoft.core.ui.components.StylizedBowlerAvatar
import com.kodersoft.core.ui.theme.AlleyWallDark
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import kotlin.math.abs
import com.kodersoft.core.ui.screens.CameraPermissionOverlay
import com.kodersoft.core.ui.screens.CelebrationOverlay
import com.kodersoft.core.ui.screens.MatchCompleteOverlay
import com.kodersoft.core.ui.screens.PauseMenuOverlay
import com.kodersoft.core.ui.screens.ReadyCheckOverlay
import com.kodersoft.core.ui.screens.TurnTransitionOverlay

@Composable
fun BowlingArenaScreen(
    state: BowlingUiState,
    settings: AppSettings,
    obstacleAnimPhase: Float,
    totalGiftTokens: Int = 0,
    externalTvState: ExternalTvState = ExternalTvState(),
    onToggleExternalTvMode: () -> Unit = {},
    onShareMatchScorecard: () -> Unit = {},
    onPoseDetected: (PoseSnapshot?) -> Unit,
    onConfirmReady: () -> Unit,
    onStartBackCameraCountdown: () -> Unit,
    onCancelBackCameraCountdown: () -> Unit,
    onSkipLanePreview: () -> Unit,
    onSelectSpareDrill: (SpareDrillPreset) -> Unit,
    onOpenCalibration: () -> Unit,
    onRememorizePlayer: () -> Unit = {},
    onTouchPreview: (Float, Float, Float) -> Unit,
    onTouchRelease: (ThrowImpulse) -> Unit,
    onFlipCamera: () -> Unit,
    onToggleTouchMode: () -> Unit,
    onToggleSound: () -> Unit,
    onTogglePause: (Boolean?) -> Unit,
    onToggleBumpers: () -> Unit,
    onToggleHandedness: () -> Unit,
    onReplayLastShot: () -> Unit,
    onSkipReplay: () -> Unit,
    onResetPracticePins: () -> Unit,
    onOpenProShop: () -> Unit = {},
    onOpenPlayHistory: () -> Unit = {},
    onRematch: () -> Unit,
    onOpenSettings: () -> Unit,
    onExitHome: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var pipExpanded by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    DisposableEffect(context) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    BackHandler {
        if (state.isPaused) {
            onTogglePause(false)
        } else {
            onTogglePause(true)
        }
    }

    val activePlayer = state.activePlayer ?: PlayerMatchState(
        id = 1,
        name = "Player 1",
        ballTheme = BallTheme.CORAL_SWIRL,
        handedness = Handedness.RIGHT,
        bumpersEnabled = false
    )

    val trajectoryPreviewMode = if (state.matchConfig.mode == GameMode.PRACTICE) {
        TrajectoryPreviewMode.FULL
    } else {
        state.matchConfig.difficulty.trajectoryPreview
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AlleyWallDark)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isTvLandscape = maxWidth > maxHeight && maxWidth >= 580.dp
        val isHumanActiveTurn = !activePlayer.isAi && state.matchPhase == MatchPhase.ACTIVE_TURN && !state.isPaused
        val showAimGuide = isHumanActiveTurn
        val canManualReplay = state.hasLastReplay && state.matchPhase == MatchPhase.ACTIVE_TURN && !state.isPaused && !activePlayer.isAi

        if (externalTvState.isTvModeActive) {
            PhoneTvControllerLayout(
                state = state,
                activePlayer = activePlayer,
                settings = settings,
                externalTvState = externalTvState,
                hasCameraPermission = hasCameraPermission,
                isHumanActiveTurn = isHumanActiveTurn,
                canManualReplay = canManualReplay,
                onPoseDetected = onPoseDetected,
                onRememorizePlayer = onRememorizePlayer,
                onSelectSpareDrill = onSelectSpareDrill,
                onSkipLanePreview = onSkipLanePreview,
                onSkipReplay = onSkipReplay,
                onTouchPreview = onTouchPreview,
                onTouchRelease = onTouchRelease,
                onReplayLastShot = onReplayLastShot,
                onResetPracticePins = onResetPracticePins,
                onFlipCamera = onFlipCamera,
                onToggleTouchMode = onToggleTouchMode,
                onToggleSound = onToggleSound,
                onToggleExternalTvMode = onToggleExternalTvMode,
                onOpenMenu = { onTogglePause(true) }
            )
        } else if (isTvLandscape) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.55f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    BowlingAlleyCanvas(
                        ball = state.ball,
                        ballTheme = activePlayer.ballTheme,
                        pins = state.pins,
                        obstacles = state.obstacles,
                        laneTheme = state.matchConfig.laneTheme,
                        pinSetTheme = state.matchConfig.pinSetTheme,
                        bumpersEnabled = activePlayer.bumpersEnabled,
                        showAimGuide = showAimGuide,
                        trajectoryPreviewMode = trajectoryPreviewMode,
                        lastThrowTrail = state.lastThrowTrail,
                        aimOffsetMeters = state.motion.aimOffsetMeters,
                        spinPreview = state.motion.spinPreview,
                        chargePower = state.motion.chargePower,
                        confetti = state.confetti,
                        cameraShake = state.cameraShake,
                        cameraFollowProgress = state.cameraFollowProgress,
                        isPinDeckCloseUp = state.isPinDeckCloseUp,
                        obstacleAnimPhase = obstacleAnimPhase,
                        touchControlsEnabled = state.motion.isTouchFallback && isHumanActiveTurn,
                        onTouchPreview = onTouchPreview,
                        onTouchRelease = onTouchRelease,
                        topHudClearanceFraction = 0.14f,
                        modifier = Modifier.fillMaxSize()
                    )

                    ArenaQuickHudBar(
                        settings = settings,
                        mode = state.matchConfig.mode,
                        isTouchMode = state.motion.isTouchFallback,
                        frameNumber = state.currentFrameIndex + 1,
                        totalFrames = activePlayer.frames.size,
                        ballInFrame = state.ballInFrame,
                        practiceRollsCount = state.practiceRollsCount,
                        knockoutRound = state.knockoutRound,
                        aliveCount = state.players.count { !it.isEliminated },
                        activeSpecialLaneName = state.activeSpecialLane?.id,
                        canReplay = canManualReplay,
                        externalTvState = externalTvState,
                        onToggleExternalTvMode = onToggleExternalTvMode,
                        onReplayLastShot = onReplayLastShot,
                        onResetPracticePins = onResetPracticePins,
                        onFlipCamera = onFlipCamera,
                        onToggleTouchMode = onToggleTouchMode,
                        onToggleSound = onToggleSound,
                        onOpenMenu = { onTogglePause(true) },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(10.dp)
                    )

                    if (settings.pinDeckRadarEnabled && state.matchPhase != MatchPhase.MATCH_COMPLETE) {
                        PinDeckRadarOverlay(
                            pins = state.pins,
                            handedness = activePlayer.handedness,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 10.dp, top = 66.dp)
                        )
                    }

                    if (state.motion.showLowConfidenceWarning && !state.motion.isTouchFallback && isHumanActiveTurn) {
                        LowConfidenceWarningPill(
                            confidence = state.motion.poseConfidence,
                            isHoldingGrace = state.motion.isHoldingGracePose,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 66.dp)
                        )
                    }

                    if (state.matchPhase == MatchPhase.LANE_PREVIEW) {
                        LanePreviewBanner(
                            laneName = state.activeSpecialLane?.let { "${it.id}: ${it.name}" } ?: "Obstacle Preview",
                            description = state.activeSpecialLane?.description ?: "Watch obstacle timing before your throw",
                            countdownSec = state.lanePreviewCountdownSec,
                            onSkip = onSkipLanePreview,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    } else if (state.matchPhase == MatchPhase.REPLAYING) {
                        FollowCamReplayBanner(
                            progress = state.replayProgress,
                            onSkip = onSkipReplay,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    } else if (activePlayer.isAi && (state.isAiThinking || state.matchPhase == MatchPhase.ACTIVE_TURN)) {
                        AiRollingBanner(
                            botName = activePlayer.name,
                            skillLabel = activePlayer.aiSkill.shortLabel,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp)
                        )
                    } else if (state.motion.isTouchFallback && showAimGuide) {
                        TouchControlHintChip(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp)
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    ArcadeScoreboardStrip(
                        player = activePlayer,
                        currentFrameIndex = state.currentFrameIndex,
                        compact = false,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (state.matchConfig.mode == GameMode.PRACTICE) {
                        SpareDrillPickerBar(
                            selected = state.selectedSpareDrill,
                            onSelect = onSelectSpareDrill
                        )
                    } else if (state.matchConfig.mode == GameMode.CHALLENGE && state.challengeStatusText != null) {
                        ChallengeProgressPill(
                            text = state.challengeStatusText,
                            completed = state.challengeCompleted
                        )
                    }

                    if (state.players.size > 1) {
                        MultiplayerStandingsRow(
                            players = state.players,
                            activeIndex = state.activePlayerIndex
                        )
                    }

                    ArMotionMonitorCard(
                        hasCameraPermission = hasCameraPermission,
                        settings = settings,
                        activePlayerName = activePlayer.name,
                        activeHandedness = activePlayer.handedness,
                        motion = state.motion,
                        onPoseDetected = onPoseDetected,
                        onRememorizePlayer = onRememorizePlayer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                ArenaQuickHudBar(
                    settings = settings,
                    mode = state.matchConfig.mode,
                    isTouchMode = state.motion.isTouchFallback,
                    frameNumber = state.currentFrameIndex + 1,
                    totalFrames = activePlayer.frames.size,
                    ballInFrame = state.ballInFrame,
                    practiceRollsCount = state.practiceRollsCount,
                    knockoutRound = state.knockoutRound,
                    aliveCount = state.players.count { !it.isEliminated },
                    activeSpecialLaneName = state.activeSpecialLane?.id,
                    canReplay = canManualReplay,
                    externalTvState = externalTvState,
                    onToggleExternalTvMode = onToggleExternalTvMode,
                    onReplayLastShot = onReplayLastShot,
                    onResetPracticePins = onResetPracticePins,
                    onFlipCamera = onFlipCamera,
                    onToggleTouchMode = onToggleTouchMode,
                    onToggleSound = onToggleSound,
                    onOpenMenu = { onTogglePause(true) },
                    modifier = Modifier.fillMaxWidth()
                )

                ArcadeScoreboardStrip(
                    player = activePlayer,
                    currentFrameIndex = state.currentFrameIndex,
                    compact = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (state.matchConfig.mode == GameMode.PRACTICE) {
                    SpareDrillPickerBar(
                        selected = state.selectedSpareDrill,
                        onSelect = onSelectSpareDrill
                    )
                } else if (state.matchConfig.mode == GameMode.CHALLENGE && state.challengeStatusText != null) {
                    ChallengeProgressPill(
                        text = state.challengeStatusText,
                        completed = state.challengeCompleted
                    )
                }

                if (state.players.size > 1) {
                    MultiplayerStandingsRow(
                        players = state.players,
                        activeIndex = state.activePlayerIndex
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    BowlingAlleyCanvas(
                        ball = state.ball,
                        ballTheme = activePlayer.ballTheme,
                        pins = state.pins,
                        obstacles = state.obstacles,
                        laneTheme = state.matchConfig.laneTheme,
                        pinSetTheme = state.matchConfig.pinSetTheme,
                        bumpersEnabled = activePlayer.bumpersEnabled,
                        showAimGuide = showAimGuide,
                        trajectoryPreviewMode = trajectoryPreviewMode,
                        lastThrowTrail = state.lastThrowTrail,
                        aimOffsetMeters = state.motion.aimOffsetMeters,
                        spinPreview = state.motion.spinPreview,
                        chargePower = state.motion.chargePower,
                        confetti = state.confetti,
                        cameraShake = state.cameraShake,
                        cameraFollowProgress = state.cameraFollowProgress,
                        isPinDeckCloseUp = state.isPinDeckCloseUp,
                        obstacleAnimPhase = obstacleAnimPhase,
                        touchControlsEnabled = state.motion.isTouchFallback && isHumanActiveTurn,
                        onTouchPreview = onTouchPreview,
                        onTouchRelease = onTouchRelease,
                        topHudClearanceFraction = 0.06f,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (settings.pinDeckRadarEnabled && state.matchPhase != MatchPhase.MATCH_COMPLETE) {
                        PinDeckRadarOverlay(
                            pins = state.pins,
                            handedness = activePlayer.handedness,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        )
                    }

                    if (state.motion.showLowConfidenceWarning && !state.motion.isTouchFallback && isHumanActiveTurn) {
                        LowConfidenceWarningPill(
                            confidence = state.motion.poseConfidence,
                            isHoldingGrace = state.motion.isHoldingGracePose,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(
                                    start = 10.dp,
                                    top = if (settings.pinDeckRadarEnabled) 118.dp else 10.dp
                                )
                        )
                    }

                    if (!state.motion.isTouchFallback && hasCameraPermission && state.matchPhase != MatchPhase.REPLAYING) {
                        val pipW = if (pipExpanded) 186.dp else 124.dp
                        val pipH = if (pipExpanded) 232.dp else 156.dp
                        ArMotionMonitorCard(
                            hasCameraPermission = true,
                            settings = settings,
                            activePlayerName = activePlayer.name,
                            activeHandedness = activePlayer.handedness,
                            motion = state.motion,
                            onPoseDetected = onPoseDetected,
                            onRememorizePlayer = onRememorizePlayer,
                            compact = !pipExpanded,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .width(pipW)
                                .height(pipH)
                                .clickable { pipExpanded = !pipExpanded }
                                .testTag("arena_pip_card")
                        )
                    }

                    if (state.matchPhase == MatchPhase.LANE_PREVIEW) {
                        LanePreviewBanner(
                            laneName = state.activeSpecialLane?.let { "${it.id}: ${it.name}" } ?: "Obstacle Preview",
                            description = state.activeSpecialLane?.description ?: "Study the timing before throwing",
                            countdownSec = state.lanePreviewCountdownSec,
                            onSkip = onSkipLanePreview,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(10.dp)
                        )
                    } else if (state.matchPhase == MatchPhase.REPLAYING) {
                        FollowCamReplayBanner(
                            progress = state.replayProgress,
                            onSkip = onSkipReplay,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(10.dp)
                        )
                    } else if (activePlayer.isAi && (state.isAiThinking || state.matchPhase == MatchPhase.ACTIVE_TURN)) {
                        AiRollingBanner(
                            botName = activePlayer.name,
                            skillLabel = activePlayer.aiSkill.shortLabel,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp)
                        )
                    } else {
                        MotionTelemetryFooter(
                            motion = state.motion,
                            activePlayerName = activePlayer.name,
                            requireReadyPose = settings.requireReadyPose,
                            onRememorizePlayer = onRememorizePlayer,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(10.dp)
                        )
                    }
                }
            }
        }

        CelebrationOverlay(
            callout = state.celebration,
            bowlerLoadout = activePlayer.loadout
        )

        state.achievementToast?.let { toastText ->
            AchievementUnlockedToast(
                message = toastText,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 62.dp, start = 18.dp, end = 18.dp)
            )
        }

        if (!hasCameraPermission && !state.motion.isTouchFallback) {
            CameraPermissionOverlay(
                onRequestCamera = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onUseTouchFallback = onToggleTouchMode
            )
        } else {
            when (state.matchPhase) {
                MatchPhase.READY_CHECK -> ReadyCheckOverlay(
                    player = activePlayer,
                    motion = state.motion,
                    settings = settings,
                    countdownSec = state.readyCountdownSec,
                    isCountdownActive = state.isReadyCountdownActive,
                    onStartNow = onConfirmReady,
                    onStartCountdown = onStartBackCameraCountdown,
                    onCancelCountdown = onCancelBackCameraCountdown,
                    onOpenCalibration = onOpenCalibration,
                    onFlipCamera = onFlipCamera,
                    onSwitchToTouch = onToggleTouchMode,
                    onRememorizePlayer = onRememorizePlayer
                )
                MatchPhase.TURN_TRANSITION -> TurnTransitionOverlay(
                    player = activePlayer,
                    allPlayers = state.players,
                    frameNumber = state.currentFrameIndex + 1,
                    countdownSec = state.transitionCountdownSec,
                    eliminationBanner = state.knockoutEliminatedBanner,
                    specialLaneName = state.activeSpecialLane?.name
                )
                MatchPhase.MATCH_COMPLETE -> MatchCompleteOverlay(
                    players = state.players,
                    overheadProgress = state.motion.overheadHoldProgress,
                    exitHomeProgress = state.motion.exitHomeHoldProgress,
                    handsFreeEnabled = settings.handsFreeMode,
                    isKnockout = state.matchConfig.mode == GameMode.KNOCKOUT,
                    challengeSummary = state.challengeStatusText,
                    matchReward = state.lastMatchReward,
                    totalGiftTokens = totalGiftTokens,
                    onShareScorecard = onShareMatchScorecard,
                    onOpenPlayHistory = onOpenPlayHistory,
                    onOpenProShop = onOpenProShop,
                    onRematch = onRematch,
                    onExitHome = onExitHome
                )
                else -> {}
            }
        }

        if (state.isPaused) {
            val bumpersLocked = if (state.matchConfig.mode == GameMode.CHALLENGE &&
                !state.matchConfig.selectedChallenge.allowBumpers
            ) {
                "Locked OFF for ${state.matchConfig.selectedChallenge.title}"
            } else null
            PauseMenuOverlay(
                player = activePlayer,
                settings = settings,
                isTouchMode = state.motion.isTouchFallback,
                bumpersLockedReason = bumpersLocked,
                onResume = { onTogglePause(false) },
                onToggleBumpers = onToggleBumpers,
                onToggleHandedness = onToggleHandedness,
                onFlipCamera = onFlipCamera,
                onToggleTouchMode = onToggleTouchMode,
                onOpenCalibration = {
                    onTogglePause(false)
                    onOpenCalibration()
                },
                onOpenSettings = {
                    onTogglePause(false)
                    onOpenSettings()
                },
                onExitHome = onExitHome
            )
        }
    }
}

