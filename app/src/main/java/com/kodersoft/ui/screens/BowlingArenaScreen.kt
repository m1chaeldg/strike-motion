package com.kodersoft.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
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
import com.kodersoft.model.AppSettings
import com.kodersoft.model.BallTheme
import com.kodersoft.model.BowlingUiState
import com.kodersoft.model.CameraLensOption
import com.kodersoft.model.GameMode
import com.kodersoft.model.Handedness
import com.kodersoft.model.MatchPhase
import com.kodersoft.model.MotionTrackingState
import com.kodersoft.model.PlayerMatchState
import com.kodersoft.model.PoseSnapshot
import com.kodersoft.model.SpareDrillPreset
import com.kodersoft.model.ThrowImpulse
import com.kodersoft.model.TrackingPhase
import com.kodersoft.model.TrajectoryPreviewMode
import com.kodersoft.motion.PoseCameraView
import com.kodersoft.ui.components.ArcadeScoreboardStrip
import com.kodersoft.ui.components.BowlingAlleyCanvas
import com.kodersoft.ui.components.PlayerAvatarBadge
import com.kodersoft.ui.theme.AlleyWallDark
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.ArcadeMint
import com.kodersoft.ui.theme.ArcadeNavy
import kotlin.math.abs

@Composable
fun BowlingArenaScreen(
    state: BowlingUiState,
    settings: AppSettings,
    obstacleAnimPhase: Float,
    onPoseDetected: (PoseSnapshot?) -> Unit,
    onConfirmReady: () -> Unit,
    onStartBackCameraCountdown: () -> Unit,
    onCancelBackCameraCountdown: () -> Unit,
    onSkipLanePreview: () -> Unit,
    onSelectSpareDrill: (SpareDrillPreset) -> Unit,
    onOpenCalibration: () -> Unit,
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

        if (isTvLandscape) {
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

                    if (state.motion.showLowConfidenceWarning && !state.motion.isTouchFallback && isHumanActiveTurn) {
                        LowConfidenceWarningPill(
                            confidence = state.motion.poseConfidence,
                            isHoldingGrace = state.motion.isHoldingGracePose,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 60.dp)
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
                        activeHandedness = activePlayer.handedness,
                        motion = state.motion,
                        onPoseDetected = onPoseDetected,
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
                        modifier = Modifier.fillMaxSize()
                    )

                    if (state.motion.showLowConfidenceWarning && !state.motion.isTouchFallback && isHumanActiveTurn) {
                        LowConfidenceWarningPill(
                            confidence = state.motion.poseConfidence,
                            isHoldingGrace = state.motion.isHoldingGracePose,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        )
                    }

                    if (!state.motion.isTouchFallback && hasCameraPermission && state.matchPhase != MatchPhase.REPLAYING) {
                        val pipW = if (pipExpanded) 186.dp else 124.dp
                        val pipH = if (pipExpanded) 232.dp else 156.dp
                        ArMotionMonitorCard(
                            hasCameraPermission = true,
                            settings = settings,
                            activeHandedness = activePlayer.handedness,
                            motion = state.motion,
                            onPoseDetected = onPoseDetected,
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
                            requireReadyPose = settings.requireReadyPose,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(10.dp)
                        )
                    }
                }
            }
        }

        CelebrationOverlay(callout = state.celebration)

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
                    onSwitchToTouch = onToggleTouchMode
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
                    handsFreeEnabled = settings.handsFreeMode,
                    isKnockout = state.matchConfig.mode == GameMode.KNOCKOUT,
                    challengeSummary = state.challengeStatusText,
                    onRematch = onRematch,
                    onExitHome = onExitHome
                )
                else -> {}
            }
        }

        if (state.isPaused) {
            PauseMenuOverlay(
                player = activePlayer,
                settings = settings,
                isTouchMode = state.motion.isTouchFallback,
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
            if (canReplay) {
                Surface(
                    shape = CircleShape,
                    color = ArcadeGold
                ) {
                    IconButton(
                        onClick = onReplayLastShot,
                        modifier = Modifier
                            .size(42.dp)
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
                        .size(42.dp)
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
                        .size(42.dp)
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
                        .size(42.dp)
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
                    PlayerAvatarBadge(avatar = p.avatar, size = 18.dp)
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
    activeHandedness: Handedness,
    motion: MotionTrackingState,
    onPoseDetected: (PoseSnapshot?) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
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
                Text(
                    text = if (motion.isHoldingGracePose) "HOLDING POSE" else motion.phase.badgeLabel,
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
                    requireReadyPose = settings.requireReadyPose,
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
    requireReadyPose: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ArcadeNavy.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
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
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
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
