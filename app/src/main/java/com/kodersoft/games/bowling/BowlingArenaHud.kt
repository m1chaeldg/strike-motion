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
internal fun LowConfidenceWarningPill(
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
                    "Tracking paused â€” holding pose (${(confidence * 100).toInt()}%)"
                } else {
                    "Low tracking confidence (${(confidence * 100).toInt()}%) â€” improve light/framing"
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
internal fun LanePreviewBanner(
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
                    text = "OBSTACLE PREVIEW â€¢ $laneName",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArcadeAqua,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "$description â€¢ Tap to skip",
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
internal fun SpareDrillPickerBar(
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
internal fun ChallengeProgressPill(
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
internal fun ArenaQuickHudBar(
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
                    GameMode.PRACTICE -> "PRACTICE â€¢ #${practiceRollsCount + 1}"
                    GameMode.KNOCKOUT -> "KO R$knockoutRound â€¢ ${aliveCount}P â€¢ F$frameNumber"
                    else -> buildString {
                        append("F$frameNumber/$totalFrames â€¢ B$ballInFrame")
                        if (!activeSpecialLaneName.isNullOrBlank()) append(" â€¢ $activeSpecialLaneName")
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
                        imageVector = if (settings.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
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
internal fun MultiplayerStandingsRow(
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
internal fun FollowCamReplayBanner(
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
internal fun AiRollingBanner(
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
internal fun AchievementUnlockedToast(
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

