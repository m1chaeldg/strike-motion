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
internal fun PhoneTvControllerLayout(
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
                                "Phone Touch Controller â€¢ Full alley on TV"
                            } else {
                                "Phone Motion Camera â€¢ Full alley on TV"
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
internal fun TouchBowlingControllerPad(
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
                if (size.width <= 1f || size.height <= 1f) return@Canvas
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
                    text = "Slide left/right to aim â€¢ Flick up & curve for hook spin",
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
