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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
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
import com.kodersoft.model.Handedness
import com.kodersoft.model.MatchPhase
import com.kodersoft.model.MotionTrackingState
import com.kodersoft.model.PlayerMatchState
import com.kodersoft.model.PoseSnapshot
import com.kodersoft.model.ThrowImpulse
import com.kodersoft.model.TrackingPhase
import com.kodersoft.motion.PoseCameraView
import com.kodersoft.ui.components.ArcadeScoreboardStrip
import com.kodersoft.ui.components.BowlingAlleyCanvas
import com.kodersoft.ui.components.BowlingBallBadge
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
    onPoseDetected: (PoseSnapshot?) -> Unit,
    onConfirmReady: () -> Unit,
    onTouchPreview: (Float, Float, Float) -> Unit,
    onTouchRelease: (ThrowImpulse) -> Unit,
    onFlipCamera: () -> Unit,
    onToggleTouchMode: () -> Unit,
    onToggleSound: () -> Unit,
    onTogglePause: (Boolean?) -> Unit,
    onToggleBumpers: () -> Unit,
    onToggleHandedness: () -> Unit,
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AlleyWallDark)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isTvLandscape = maxWidth > maxHeight && maxWidth >= 580.dp
        val showAimGuide = state.matchPhase == MatchPhase.ACTIVE_TURN && !state.isPaused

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
                        bumpersEnabled = activePlayer.bumpersEnabled,
                        showAimGuide = showAimGuide,
                        aimOffset = state.motion.aimOffset,
                        spinPreview = state.motion.spinPreview,
                        chargePower = state.motion.chargePower,
                        confetti = state.confetti,
                        cameraShake = state.cameraShake,
                        touchControlsEnabled = state.motion.isTouchFallback && showAimGuide,
                        onTouchPreview = onTouchPreview,
                        onTouchRelease = onTouchRelease,
                        modifier = Modifier.fillMaxSize()
                    )

                    ArenaQuickHudBar(
                        settings = settings,
                        isTouchMode = state.motion.isTouchFallback,
                        frameNumber = state.currentFrameIndex + 1,
                        ballInFrame = state.ballInFrame,
                        onFlipCamera = onFlipCamera,
                        onToggleTouchMode = onToggleTouchMode,
                        onToggleSound = onToggleSound,
                        onOpenMenu = { onTogglePause(true) },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(10.dp)
                    )

                    if (state.motion.isTouchFallback && showAimGuide) {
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
                    isTouchMode = state.motion.isTouchFallback,
                    frameNumber = state.currentFrameIndex + 1,
                    ballInFrame = state.ballInFrame,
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
                        bumpersEnabled = activePlayer.bumpersEnabled,
                        showAimGuide = showAimGuide,
                        aimOffset = state.motion.aimOffset,
                        spinPreview = state.motion.spinPreview,
                        chargePower = state.motion.chargePower,
                        confetti = state.confetti,
                        cameraShake = state.cameraShake,
                        touchControlsEnabled = state.motion.isTouchFallback && showAimGuide,
                        onTouchPreview = onTouchPreview,
                        onTouchRelease = onTouchRelease,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (!state.motion.isTouchFallback && hasCameraPermission) {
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

                    MotionTelemetryFooter(
                        motion = state.motion,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(10.dp)
                    )
                }
            }
        }

        CelebrationOverlay(callout = state.celebration)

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
                    onStartNow = onConfirmReady,
                    onFlipCamera = onFlipCamera,
                    onSwitchToTouch = onToggleTouchMode
                )
                MatchPhase.TURN_TRANSITION -> TurnTransitionOverlay(
                    player = activePlayer,
                    frameNumber = state.currentFrameIndex + 1,
                    countdownSec = state.transitionCountdownSec
                )
                MatchPhase.MATCH_COMPLETE -> MatchCompleteOverlay(
                    players = state.players,
                    overheadProgress = state.motion.overheadHoldProgress,
                    handsFreeEnabled = settings.handsFreeMode,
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
private fun ArenaQuickHudBar(
    settings: AppSettings,
    isTouchMode: Boolean,
    frameNumber: Int,
    ballInFrame: Int,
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
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ArcadeNavy.copy(alpha = 0.86f),
            border = BorderStroke(1.5.dp, ArcadeGold.copy(alpha = 0.7f))
        ) {
            Text(
                text = "F$frameNumber • BALL $ballInFrame",
                style = MaterialTheme.typography.labelLarge,
                color = ArcadeGold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
        modifier = Modifier.fillMaxWidth()
    ) {
        players.forEachIndexed { idx, p ->
            val isActive = idx == activeIndex
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isActive) p.ballTheme.primaryColor else ArcadeNavy.copy(alpha = 0.85f),
                border = BorderStroke(
                    1.dp,
                    if (isActive) Color.White else Color.White.copy(alpha = 0.16f)
                ),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        BowlingBallBadge(theme = p.ballTheme, size = 16.dp)
                        Text(
                            text = p.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
private fun ArMotionMonitorCard(
    hasCameraPermission: Boolean,
    settings: AppSettings,
    activeHandedness: Handedness,
    motion: MotionTrackingState,
    onPoseDetected: (PoseSnapshot?) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val borderColor = when (motion.phase) {
        TrackingPhase.BACKSWING -> ArcadeGold
        TrackingPhase.RELEASED -> ArcadeMint
        TrackingPhase.AIMING -> ArcadeAqua
        TrackingPhase.TOUCH_MODE -> ArcadeCoral
        TrackingPhase.NO_POSE -> Color.White.copy(alpha = 0.35f)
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
                    text = motion.phase.badgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = borderColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            if (!compact) {
                MotionTelemetryFooter(
                    motion = motion,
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
                if (motion.lastSpeedMph > 0f) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${String.format("%.1f", motion.lastSpeedMph)} MPH",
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SWING POWER",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { motion.chargePower.coerceIn(0f, 1f) },
                        color = ArcadeCoral,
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
            text = "Swipe UP on lane to roll • Curve left/right for spin",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}
