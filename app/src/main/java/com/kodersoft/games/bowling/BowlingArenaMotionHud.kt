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
internal fun ArMotionMonitorCard(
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
internal fun MotionTelemetryFooter(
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
internal fun TouchControlHintChip(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ArcadeNavy.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, ArcadeAqua),
        modifier = modifier
    ) {
        Text(
            text = "Swipe UP on lane to roll â€¢ Curve left/right for late hook",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

