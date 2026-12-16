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
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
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

@Composable
private fun LowConfidenceWarningPill(
    confidence: Float,
    isHoldingGrace: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ArcadeCoral.copy(alpha = 0.94f),
        border = BorderStroke(1.5.dp, ArcadeGold),
        shadowElevation = 6.dp,
        modifier = modifier.testTag("arena_low_confidence_warning")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = "Low pose tracking confidence",
                tint = ArcadeGold,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (isHoldingGrace) {
                    "Tracking paused — holding pose (${(confidence * 100).toInt()}%)"
                } else {
                    "Low tracking confidence (${(confidence * 100).toInt()}%) — improve light/framing"
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun LanePreviewBanner(
    laneName: String,
    description: String,
    countdownSec: Int,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ArcadeNavy.copy(alpha = 0.94f),
        border = BorderStroke(2.dp, ArcadeAqua),
        shadowElevation = 8.dp,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onSkip)
            .testTag("arena_lane_preview_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = "OBSTACLE PREVIEW • $laneName",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArcadeAqua,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "$description • Tap to skip",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = CircleShape,
                color = ArcadeGold,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${countdownSec.coerceAtLeast(1)}",
                        style = MaterialTheme.typography.titleLarge,
                        color = ArcadeNavy,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SpareDrillPickerBar(
    selected: SpareDrillPreset,
    onSelect: (SpareDrillPreset) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        Text(
            text = "DRILL:",
            style = MaterialTheme.typography.labelSmall,
            color = ArcadeGold,
            fontWeight = FontWeight.ExtraBold
        )
        SpareDrillPreset.entries.forEach { preset ->
            val isActive = preset == selected
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isActive) ArcadeMint else ArcadeNavy.copy(alpha = 0.86f),
                border = BorderStroke(
                    1.dp,
                    if (isActive) Color.White else Color.White.copy(alpha = 0.2f)
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(preset) }
                    .testTag("arena_spare_drill_${preset.name}")
            ) {
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActive) ArcadeNavy else Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun ChallengeProgressPill(
    text: String,
    completed: Boolean
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (completed) ArcadeMint else ArcadeNavy.copy(alpha = 0.90f),
        border = BorderStroke(1.5.dp, if (completed) Color.White else ArcadeGold),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("arena_challenge_progress_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = if (completed) ArcadeNavy else ArcadeGold,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = if (completed) ArcadeNavy else Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ArenaQuickHudBar(
    settings: AppSettings,
    mode: GameMode,
    isTouchMode: Boolean,
    frameNumber: Int,
    totalFrames: Int,
    ballInFrame: Int,
    practiceRollsCount: Int,
    knockoutRound: Int,
    aliveCount: Int,
    activeSpecialLaneName: String?,
    canReplay: Boolean,
    externalTvState: ExternalTvState = ExternalTvState(),
    onToggleExternalTvMode: () -> Unit = {},
    onReplayLastShot: () -> Unit,
    onResetPracticePins: () -> Unit,
    onFlipCamera: () -> Unit,
    onToggleTouchMode: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ArcadeNavy.copy(alpha = 0.86f),
                border = BorderStroke(1.5.dp, ArcadeGold.copy(alpha = 0.7f))
            ) {
                val badgeText = when (mode) {
                    GameMode.PRACTICE -> "PRACTICE • #${practiceRollsCount + 1}"
                    GameMode.KNOCKOUT -> "KO R$knockoutRound • ${aliveCount}P • F$frameNumber"
                    else -> buildString {
                        append("F$frameNumber/$totalFrames • B$ballInFrame")
                        if (!activeSpecialLaneName.isNullOrBlank()) append(" • $activeSpecialLaneName")
                    }
                }
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelLarge,
                    color = ArcadeGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }

            if (mode == GameMode.PRACTICE) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ArcadeMint,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onResetPracticePins)
                        .testTag("arena_reset_pins_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Reset pins",
                            tint = ArcadeNavy,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "RACK",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcadeNavy,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (externalTvState.isExternalDisplayConnected) {
                Surface(
                    shape = CircleShape,
                    color = if (externalTvState.isTvModeActive) ArcadeMint else ArcadeNavy.copy(alpha = 0.86f)
                ) {
                    IconButton(
                        onClick = onToggleExternalTvMode,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("arena_tv_mode_toggle_icon")
                    ) {
                        Icon(
                            imageVector = if (externalTvState.isTvModeActive) Icons.Filled.Tv else Icons.Filled.TvOff,
                            contentDescription = if (externalTvState.isTvModeActive) {
                                "Switch back to mirrored display"
                            } else {
                                "Enable dedicated TV display"
                            },
                            tint = if (externalTvState.isTvModeActive) ArcadeNavy else ArcadeAqua,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (canReplay) {
                Surface(
                    shape = CircleShape,
                    color = ArcadeGold
                ) {
                    IconButton(
                        onClick = onReplayLastShot,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("arena_replay_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay,
                            contentDescription = "Replay last shot",
                            tint = ArcadeNavy,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ArcadeNavy.copy(alpha = 0.86f),
                border = BorderStroke(1.dp, ArcadeAqua.copy(alpha = 0.75f)),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onFlipCamera)
                    .testTag("arena_flip_camera_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Cameraswitch,
                        contentDescription = stringResource(R.string.cd_flip_camera),
                        tint = ArcadeAqua,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (settings.cameraLens == CameraLensOption.BACK) "BACK" else "FRONT",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = if (isTouchMode) ArcadeCoral else ArcadeNavy.copy(alpha = 0.86f)
            ) {
                IconButton(
                    onClick = onToggleTouchMode,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("arena_touch_toggle_icon")
                ) {
                    Icon(
                        imageVector = if (isTouchMode) Icons.Filled.TouchApp else Icons.Filled.Videocam,
                        contentDescription = stringResource(R.string.cd_toggle_touch),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = ArcadeNavy.copy(alpha = 0.86f)
            ) {
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("arena_sound_toggle_icon")
                ) {
                    Icon(
                        imageVector = if (settings.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                        contentDescription = stringResource(R.string.cd_toggle_sound),
                        tint = if (settings.soundEnabled) ArcadeMint else Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = ArcadeNavy.copy(alpha = 0.86f)
            ) {
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("arena_pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = stringResource(R.string.cd_pause),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MultiplayerStandingsRow(
    players: List<PlayerMatchState>,
    activeIndex: Int
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        players.forEachIndexed { idx, p ->
            val isActive = idx == activeIndex && !p.isEliminated
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = when {
                    p.isEliminated -> ArcadeNavy.copy(alpha = 0.45f)
                    isActive -> p.ballTheme.primaryColor
                    else -> ArcadeNavy.copy(alpha = 0.85f)
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        p.isEliminated -> ArcadeCoral.copy(alpha = 0.45f)
                        isActive -> Color.White
                        else -> Color.White.copy(alpha = 0.16f)
                    }
                ),
                modifier = Modifier.alpha(if (p.isEliminated) 0.6f else 1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    StylizedBowlerAvatar(
                        loadout = p.loadout,
                        size = 22.dp,
                        ringColor = if (isActive) Color.White else p.ballTheme.primaryColor
                    )
                    Text(
                        text = p.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (p.isEliminated) {
                        Text(
                            text = "OUT",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcadeCoral,
                            fontWeight = FontWeight.ExtraBold
                        )
                    } else if (p.usedBumpersInMatch || p.bumpersEnabled) {
                        Text(
                            text = "B",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcadeAqua,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = p.totalScore.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isActive) Color.White else ArcadeGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun FollowCamReplayBanner(
    progress: Float,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ArcadeNavy.copy(alpha = 0.92f),
        border = BorderStroke(2.dp, ArcadeGold),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onSkip)
            .testTag("arena_replay_skip_banner")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Replay,
                        contentDescription = null,
                        tint = ArcadeGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "FOLLOW-CAM SLOW-MO REPLAY",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArcadeGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = "TAP TO SKIP",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    fontWeight = FontWeight.Bold
                )
            }
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                color = ArcadeCoral,
                trackColor = Color.White.copy(alpha = 0.2f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}

@Composable
private fun AiRollingBanner(
    botName: String,
    skillLabel: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ArcadeNavy.copy(alpha = 0.90f),
        border = BorderStroke(1.5.dp, ArcadeMint),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.SmartToy,
                contentDescription = null,
                tint = ArcadeMint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "$botName ($skillLabel) lining up shot...",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AchievementUnlockedToast(
    message: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ArcadeNavy,
        border = BorderStroke(2.dp, ArcadeGold),
        shadowElevation = 8.dp,
        modifier = modifier.testTag("arena_achievement_toast")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = ArcadeGold,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ArMotionMonitorCard(
    hasCameraPermission: Boolean,
    settings: AppSettings,
    activePlayerName: String = "Player 1",
    activeHandedness: Handedness,
    motion: MotionTrackingState,
    onPoseDetected: (PoseSnapshot?) -> Unit,
    onRememorizePlayer: () -> Unit = {},
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        motion.isWrongPlayerBlocked -> ArcadeCoral
        motion.showLowConfidenceWarning -> ArcadeCoral
        motion.phase == TrackingPhase.READY_POSE -> ArcadeMint
        motion.phase == TrackingPhase.BACKSWING -> ArcadeGold
        motion.phase == TrackingPhase.RELEASED -> ArcadeMint
        motion.phase == TrackingPhase.AIMING -> ArcadeAqua
        motion.phase == TrackingPhase.TOUCH_MODE -> ArcadeCoral
        else -> Color.White.copy(alpha = 0.35f)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ArcadeNavy,
        border = BorderStroke(2.5.dp, borderColor),
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasCameraPermission && !motion.isTouchFallback) {
                PoseCameraView(
                    cameraLens = settings.cameraLens,
                    mirrorTracking = settings.mirrorTracking,
                    activeHandedness = activeHandedness,
                    trackingPhase = motion.phase,
                    poseSnapshot = motion.pose,
                    onPoseDetected = onPoseDetected,
                    isLungeActive = motion.isLungeBoostActive,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.TouchApp,
                        contentDescription = null,
                        tint = ArcadeCoral,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Touch Control Active",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Text(
                        text = "Drag lane to aim, swipe up & curve to bowl!",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ArcadeNavy.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                val topBadgeText = when {
                    motion.isWrongPlayerBlocked -> "WRONG BOWLER"
                    motion.identityStatus == PlayerIdentityStatus.MEMORIZING -> "SCAN ${(motion.memorizeProgress * 100).toInt()}%"
                    motion.isHoldingGracePose -> "HOLDING POSE"
                    else -> motion.phase.badgeLabel
                }
                Text(
                    text = topBadgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = borderColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            if (motion.isLungeBoostActive || motion.lastLungeBoostPercent > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ArcadeGold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    val label = if (motion.lastLungeBoostPercent > 0 && motion.phase == TrackingPhase.RELEASED) {
                        "BOOST +${motion.lastLungeBoostPercent}%"
                    } else {
                        "SLIDE BOOST"
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcadeNavy,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (!compact) {
                MotionTelemetryFooter(
                    motion = motion,
                    activePlayerName = activePlayerName,
                    requireReadyPose = settings.requireReadyPose,
                    onRememorizePlayer = onRememorizePlayer,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(8.dp)
                )
            }
        }
    }
}

@Composable
private fun MotionTelemetryFooter(
    motion: MotionTrackingState,
    activePlayerName: String = "Player 1",
    requireReadyPose: Boolean,
    onRememorizePlayer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ArcadeNavy.copy(alpha = 0.88f),
        border = BorderStroke(
            1.dp,
            if (motion.isWrongPlayerBlocked) ArcadeCoral else Color.White.copy(alpha = 0.16f)
        ),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = motion.framingHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (motion.isWrongPlayerBlocked) ArcadeCoral else Color.White,
                    fontWeight = if (motion.isWrongPlayerBlocked) FontWeight.ExtraBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (motion.isWrongPlayerBlocked) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ArcadeCoral,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onRememorizePlayer)
                            .testTag("arena_its_me_rescan_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Text(
                                text = "I'm $activePlayerName",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                if (motion.lastLungeBoostPercent > 0 && motion.phase == TrackingPhase.RELEASED) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "+${motion.lastLungeBoostPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcadeMint,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (motion.lastSpeedMps > 0f) {
                    Spacer(modifier = Modifier.width(8.dp))
                    val mph = motion.lastSpeedMps * 2.23694f
                    Text(
                        text = "${String.format("%.1f", motion.lastSpeedMps)} m/s (${String.format("%.0f", mph)} mph)",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcadeGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                val showReadyMeter = requireReadyPose &&
                    !motion.isTouchFallback &&
                    motion.phase == TrackingPhase.AIMING

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (showReadyMeter) {
                            "HIP READY (${(motion.readyPoseProgress * 100).toInt()}%)"
                        } else if (motion.phase == TrackingPhase.READY_POSE) {
                            "READY LOCKED"
                        } else {
                            "SWING POWER"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (showReadyMeter || motion.phase == TrackingPhase.READY_POSE) {
                            ArcadeMint
                        } else {
                            Color.White.copy(alpha = 0.65f)
                        }
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = {
                            when {
                                showReadyMeter -> motion.readyPoseProgress.coerceIn(0f, 1f)
                                motion.phase == TrackingPhase.READY_POSE -> 1f
                                else -> motion.chargePower.coerceIn(0f, 1f)
                            }
                        },
                        color = when {
                            showReadyMeter || motion.phase == TrackingPhase.READY_POSE -> ArcadeMint
                            motion.isLungeBoostActive -> ArcadeGold
                            else -> ArcadeCoral
                        },
                        trackColor = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    val spinDir = when {
                        motion.spinPreview < -0.15f -> "HOOK LEFT"
                        motion.spinPreview > 0.15f -> "HOOK RIGHT"
                        else -> "STRAIGHT"
                    }
                    Text(
                        text = "WRIST SPIN: $spinDir",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcadeAqua
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { abs(motion.spinPreview).coerceIn(0f, 1f) },
                        color = ArcadeAqua,
                        trackColor = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun TouchControlHintChip(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ArcadeNavy.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, ArcadeAqua),
        modifier = modifier
    ) {
        Text(
            text = "Swipe UP on lane to roll • Curve left/right for late hook",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun PhoneTvControllerLayout(
    state: BowlingUiState,
    activePlayer: PlayerMatchState,
    settings: AppSettings,
    externalTvState: ExternalTvState,
    hasCameraPermission: Boolean,
    isHumanActiveTurn: Boolean,
    canManualReplay: Boolean,
    onPoseDetected: (PoseSnapshot?) -> Unit,
    onRememorizePlayer: () -> Unit,
    onSelectSpareDrill: (SpareDrillPreset) -> Unit,
    onSkipLanePreview: () -> Unit,
    onSkipReplay: () -> Unit,
    onTouchPreview: (Float, Float, Float) -> Unit,
    onTouchRelease: (ThrowImpulse) -> Unit,
    onReplayLastShot: () -> Unit,
    onResetPracticePins: () -> Unit,
    onFlipCamera: () -> Unit,
    onToggleTouchMode: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleExternalTvMode: () -> Unit,
    onOpenMenu: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Live Second-Screen Status Strip
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ArcadeMint.copy(alpha = 0.16f),
            border = BorderStroke(1.5.dp, ArcadeMint),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("arena_live_tv_banner")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tv,
                        contentDescription = null,
                        tint = ArcadeMint,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "LIVE ON TV: ${externalTvState.activeDisplayName ?: "External Display"}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcadeMint,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.motion.isTouchFallback) {
                                "Phone Touch Controller • Full alley on TV"
                            } else {
                                "Phone Motion Camera • Full alley on TV"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ArcadeNavy,
                    border = BorderStroke(1.dp, ArcadeAqua),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleExternalTvMode)
                        .testTag("arena_tv_mirror_toggle_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = "Mirror",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcadeAqua,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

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
            onOpenMenu = onOpenMenu,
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

        // Dedicated Full-Size Phone Companion Area (Camera Monitor OR Touch Trackpad)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (!state.motion.isTouchFallback) {
                ArMotionMonitorCard(
                    hasCameraPermission = hasCameraPermission,
                    settings = settings,
                    activePlayerName = activePlayer.name,
                    activeHandedness = activePlayer.handedness,
                    motion = state.motion,
                    onPoseDetected = onPoseDetected,
                    onRememorizePlayer = onRememorizePlayer,
                    compact = false,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                TouchBowlingControllerPad(
                    activePlayer = activePlayer,
                    motion = state.motion,
                    isRolling = state.matchPhase == MatchPhase.ROLLING,
                    enabled = isHumanActiveTurn,
                    onTouchPreview = onTouchPreview,
                    onTouchRelease = onTouchRelease,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (state.matchPhase == MatchPhase.LANE_PREVIEW) {
                LanePreviewBanner(
                    laneName = state.activeSpecialLane?.let { "${it.id}: ${it.name}" } ?: "Obstacle Preview",
                    description = state.activeSpecialLane?.description ?: "Study obstacle timing on TV",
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
                        .padding(bottom = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun TouchBowlingControllerPad(
    activePlayer: PlayerMatchState,
    motion: MotionTrackingState,
    isRolling: Boolean,
    enabled: Boolean,
    onTouchPreview: (Float, Float, Float) -> Unit,
    onTouchRelease: (ThrowImpulse) -> Unit,
    modifier: Modifier = Modifier
) {
    var startOffset by remember { mutableStateOf(Offset.Zero) }
    var currentOffset by remember { mutableStateOf(Offset.Zero) }
    var dragStartMs by remember { mutableStateOf(0L) }
    var isDragging by remember { mutableStateOf(false) }

    val maxAim = BowlingPhysicsEngine.BUMPER_RAIL_X * 0.95f

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ArcadeNavy,
        border = BorderStroke(
            2.dp,
            if (enabled) activePlayer.ballTheme.primaryColor else Color.White.copy(alpha = 0.22f)
        ),
        modifier = modifier.testTag("arena_tv_touch_controller_pad")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectDragGestures(
                        onDragStart = { pos ->
                            isDragging = true
                            startOffset = pos
                            currentOffset = pos
                            dragStartMs = System.currentTimeMillis()
                            val normX = ((pos.x / size.width.coerceAtLeast(1)) * 2f - 1f).coerceIn(-1f, 1f)
                            onTouchPreview(normX * maxAim, 0f, 0.15f)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            currentOffset = change.position
                            val dx = currentOffset.x - startOffset.x
                            val dy = startOffset.y - currentOffset.y // positive when swiping UP
                            val normX = ((startOffset.x / size.width.coerceAtLeast(1)) * 2f - 1f).coerceIn(-1f, 1f)
                            val spin = (dx / (size.width.coerceAtLeast(1) * 0.35f)).coerceIn(-1f, 1f)
                            val charge = (dy / (size.height.coerceAtLeast(1) * 0.45f)).coerceIn(0f, 1f)
                            onTouchPreview(normX * maxAim, spin, charge)
                        },
                        onDragEnd = {
                            if (isDragging) {
                                isDragging = false
                                val dx = currentOffset.x - startOffset.x
                                val dy = startOffset.y - currentOffset.y
                                val elapsedSec = ((System.currentTimeMillis() - dragStartMs) / 1000f).coerceIn(0.08f, 1.2f)
                                if (dy > size.height * 0.10f) {
                                    val normX = ((startOffset.x / size.width.coerceAtLeast(1)) * 2f - 1f).coerceIn(-1f, 1f)
                                    val aimMeters = normX * maxAim
                                    val swipeVelNorm = (dy / size.height.coerceAtLeast(1)) / elapsedSec
                                    val speedMps = (4.8f + swipeVelNorm * 1.9f).coerceIn(4.5f, 8.8f)
                                    val launchAngleRad = ((dx / size.width.coerceAtLeast(1)) * 0.18f).coerceIn(-0.14f, 0.14f)
                                    val spin = (dx / (size.width.coerceAtLeast(1) * 0.32f)).coerceIn(-1f, 1f)
                                    onTouchRelease(
                                        ThrowImpulse(
                                            aimOffsetMeters = aimMeters,
                                            launchAngleRad = launchAngleRad,
                                            speedMps = speedMps,
                                            spinNormalized = spin
                                        )
                                    )
                                } else {
                                    onTouchPreview(motion.aimOffsetMeters, 0f, 0f)
                                }
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            onTouchPreview(motion.aimOffsetMeters, 0f, 0f)
                        }
                    )
                }
        ) {
            // Subtle tactile trackpad lane guides
            Canvas(modifier = Modifier.fillMaxSize()) {
                val laneLeft = size.width * 0.12f
                val laneRight = size.width * 0.88f
                val laneWidth = laneRight - laneLeft

                for (i in 0..4) {
                    val x = laneLeft + laneWidth * (i / 4f)
                    drawLine(
                        color = Color.White.copy(alpha = if (i == 2) 0.22f else 0.10f),
                        start = Offset(x, size.height * 0.12f),
                        end = Offset(x, size.height * 0.88f),
                        strokeWidth = if (i == 2) 3f else 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 14f))
                    )
                }

                // Ball aim indicator at bottom of trackpad
                val normAim = (motion.aimOffsetMeters / maxAim).coerceIn(-1f, 1f)
                val ballX = (laneLeft + laneRight) / 2f + normAim * (laneWidth * 0.45f)
                val ballY = size.height * 0.78f - motion.chargePower * (size.height * 0.18f)

                if (isDragging) {
                    drawLine(
                        color = ArcadeAqua.copy(alpha = 0.75f),
                        start = Offset(ballX, ballY),
                        end = Offset(
                            ballX + motion.spinPreview * laneWidth * 0.28f,
                            size.height * 0.18f
                        ),
                        strokeWidth = 6f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))
                    )
                }

                drawCircle(
                    color = activePlayer.ballTheme.primaryColor,
                    radius = 34.dp.toPx(),
                    center = Offset(ballX, ballY)
                )
                drawCircle(
                    color = activePlayer.ballTheme.highlightColor.copy(alpha = 0.55f),
                    radius = 12.dp.toPx(),
                    center = Offset(ballX - 10.dp.toPx(), ballY - 10.dp.toPx())
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp, start = 16.dp, end = 16.dp)
            ) {
                Text(
                    text = when {
                        isRolling -> "BALL ROLLING ON TV..."
                        !enabled -> "WAITING FOR TURN"
                        else -> "SWIPE UP TO BOWL ON TV"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isRolling) ArcadeGold else ArcadeAqua,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Slide left/right to aim • Flick up & curve for hook spin",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.75f)
                )
            }

            MotionTelemetryFooter(
                motion = motion,
                requireReadyPose = false,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(10.dp)
            )
        }
    }
}
