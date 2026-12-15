package com.kodersoft.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kodersoft.R
import com.kodersoft.model.AppSettings
import com.kodersoft.model.CelebrationCallout
import com.kodersoft.model.MotionTrackingState
import com.kodersoft.model.PlayerMatchState
import com.kodersoft.ui.components.ArcadeActionButton
import com.kodersoft.ui.components.BowlingBallBadge
import com.kodersoft.ui.components.OverheadHoldBadge
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeAquaDark
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeCoralDark
import com.kodersoft.ui.theme.ArcadeCream
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.ArcadeMint
import com.kodersoft.ui.theme.ArcadeNavy

@Composable
fun CameraPermissionOverlay(
    onRequestCamera: () -> Unit,
    onUseTouchFallback: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy.copy(alpha = 0.84f))
            .padding(24.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = ArcadeCream,
            border = BorderStroke(3.dp, ArcadeAqua),
            shadowElevation = 10.dp,
            modifier = Modifier.widthIn(max = 440.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(ArcadeAqua.copy(alpha = 0.18f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Videocam,
                        contentDescription = null,
                        tint = ArcadeAqua,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.camera_permission_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = ArcadeNavy,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.camera_permission_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                ArcadeActionButton(
                    text = stringResource(R.string.camera_permission_allow),
                    icon = Icons.Filled.Videocam,
                    containerColor = ArcadeCoral,
                    rimColor = ArcadeCoralDark,
                    onClick = onRequestCamera,
                    testTagName = "arena_allow_camera_button"
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onUseTouchFallback,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("arena_touch_fallback_button")
                ) {
                    Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.camera_permission_touch_fallback))
                }
            }
        }
    }
}

@Composable
fun ReadyCheckOverlay(
    player: PlayerMatchState,
    motion: MotionTrackingState,
    settings: AppSettings,
    countdownSec: Int,
    isCountdownActive: Boolean,
    onStartNow: () -> Unit,
    onStartCountdown: () -> Unit,
    onCancelCountdown: () -> Unit,
    onOpenCalibration: () -> Unit,
    onFlipCamera: () -> Unit,
    onSwitchToTouch: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy.copy(alpha = 0.62f))
            .padding(20.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = ArcadeCream,
            border = BorderStroke(
                3.dp,
                when {
                    isCountdownActive -> ArcadeCoral
                    motion.isBodyFramed -> ArcadeMint
                    else -> ArcadeGold
                }
            ),
            shadowElevation = 10.dp,
            modifier = Modifier.widthIn(max = 470.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(22.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (motion.isBodyFramed) ArcadeMint else ArcadeGold
                    ) {
                        Text(
                            text = if (motion.isBodyFramed) "BODY LOCKED ON!" else "LIVING-ROOM FRAMING",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcadeNavy,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (settings.calibration.isCalibrated) ArcadeAqua.copy(alpha = 0.25f) else ArcadeCoral.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (settings.calibration.isCalibrated) "CALIBRATED" else "UNCALIBRATED",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcadeNavy,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BowlingBallBadge(theme = player.ballTheme, size = 34.dp)
                    Text(
                        text = "Step Up, ${player.name}!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ArcadeNavy
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isCountdownActive) {
                        "Walk 2–3 m back into view — match begins automatically!"
                    } else {
                        motion.framingHint
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (isCountdownActive) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ArcadeNavy,
                        border = BorderStroke(2.dp, ArcadeCoral),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = ArcadeCoral,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$countdownSec",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Back-Camera Timer",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Step back into frame",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ArcadeAqua
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onCancelCountdown,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("ready_cancel_countdown_button")
                            ) {
                                Text("Pause", color = Color.White)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                } else if (settings.handsFreeMode) {
                    OverheadHoldBadge(
                        progress = motion.overheadHoldProgress,
                        label = "Raise throwing hand overhead to Start"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                ArcadeActionButton(
                    text = if (isCountdownActive) "Start Now (Skip Timer)" else "Start Bowling Now",
                    icon = Icons.Filled.PlayArrow,
                    containerColor = ArcadeCoral,
                    rimColor = ArcadeCoralDark,
                    onClick = onStartNow,
                    testTagName = "ready_start_now_button"
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onOpenCalibration,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ready_calibrate_button")
                    ) {
                        Text(
                            text = if (settings.calibration.isCalibrated) "Recalibrate" else "Calibrate Body",
                            maxLines = 1
                        )
                    }
                    if (!isCountdownActive && settings.cameraLens == com.kodersoft.model.CameraLensOption.BACK) {
                        OutlinedButton(
                            onClick = onStartCountdown,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("ready_10s_timer_button")
                        ) {
                            Text("10s Timer", maxLines = 1)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onFlipCamera,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ready_flip_camera_button")
                    ) {
                        Icon(Icons.Filled.Cameraswitch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(settings.cameraLens.label, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onSwitchToTouch,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ready_touch_mode_button")
                    ) {
                        Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Touch", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun TurnTransitionOverlay(
    player: PlayerMatchState,
    allPlayers: List<PlayerMatchState>,
    frameNumber: Int,
    countdownSec: Int,
    eliminationBanner: String? = null,
    specialLaneName: String? = null
) {
    val sortedStandings = allPlayers.sortedWith(
        compareBy<PlayerMatchState> { it.isEliminated }.thenByDescending { it.totalScore }
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy.copy(alpha = 0.66f))
            .padding(20.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = ArcadeNavy,
            border = BorderStroke(3.dp, player.ballTheme.primaryColor),
            shadowElevation = 12.dp,
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                if (!eliminationBanner.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ArcadeCoral
                    ) {
                        Text(
                            text = "KNOCKOUT! $eliminationBanner",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Text(
                    text = buildString {
                        append("FRAME $frameNumber")
                        if (!specialLaneName.isNullOrBlank()) append(" • $specialLaneName")
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = ArcadeGold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BowlingBallBadge(theme = player.ballTheme, size = 38.dp)
                    Column {
                        Text(
                            text = "Up Next: ${player.name}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${player.handedness.label} • ${if (player.bumpersEnabled) "Bumpers ON" else "Pro Lane"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ArcadeAqua
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Between-turns Scoreboard Summary
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF152548),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(10.dp)
                    ) {
                        sortedStandings.forEachIndexed { idx, p ->
                            val isNext = p.id == player.id
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            p.isEliminated -> Color.Black.copy(alpha = 0.25f)
                                            isNext -> p.ballTheme.primaryColor.copy(alpha = 0.28f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (p.isEliminated) "OUT" else "#${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (p.isEliminated) ArcadeCoral else ArcadeGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = p.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (p.isEliminated) Color.White.copy(alpha = 0.45f) else Color.White,
                                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal
                                    )
                                    if (p.usedBumpersInMatch || p.bumpersEnabled) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = ArcadeAqua.copy(alpha = 0.22f)
                                        ) {
                                            Text(
                                                text = "bumpers",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ArcadeAqua,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${p.totalScore}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (p.isEliminated) Color.White.copy(alpha = 0.45f) else ArcadeGold,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = CircleShape,
                    color = ArcadeCoral
                ) {
                    Text(
                        text = "$countdownSec",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CelebrationOverlay(callout: CelebrationCallout?) {
    AnimatedVisibility(
        visible = callout != null,
        enter = scaleIn(animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f)) + fadeIn(),
        exit = fadeOut()
    ) {
        if (callout != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = ArcadeNavy.copy(alpha = 0.94f),
                    border = BorderStroke(4.dp, callout.accentColor),
                    shadowElevation = 14.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 20.dp)
                    ) {
                        Text(
                            text = callout.title,
                            style = MaterialTheme.typography.displayMedium,
                            color = callout.accentColor,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = callout.subtitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MatchCompleteOverlay(
    players: List<PlayerMatchState>,
    overheadProgress: Float,
    handsFreeEnabled: Boolean,
    isKnockout: Boolean = false,
    challengeSummary: String? = null,
    onRematch: () -> Unit,
    onExitHome: () -> Unit
) {
    val ranked = if (isKnockout) {
        players.sortedWith(compareBy<PlayerMatchState> { it.isEliminated }.thenByDescending { it.totalScore })
    } else {
        players.sortedByDescending { it.totalScore }
    }
    val champion = ranked.firstOrNull()

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy.copy(alpha = 0.82f))
            .padding(20.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = ArcadeCream,
            border = BorderStroke(3.dp, ArcadeGold),
            shadowElevation = 14.dp,
            modifier = Modifier.widthIn(max = 480.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = ArcadeGold,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = when {
                        challengeSummary != null -> challengeSummary
                        isKnockout && champion != null -> "${champion.name} Wins Knockout!"
                        champion != null -> "${champion.name} Wins!"
                        else -> "Match Complete!"
                    },
                    style = MaterialTheme.typography.displaySmall,
                    color = ArcadeNavy,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Saved to Local Hall of Fame",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                ranked.forEachIndexed { idx, p ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (idx == 0) ArcadeGold.copy(alpha = 0.22f) else Color.White,
                        border = BorderStroke(
                            1.5.dp,
                            if (idx == 0) ArcadeGold else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (p.isEliminated) "OUT" else "#${idx + 1}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (p.isEliminated) ArcadeCoral else ArcadeNavy,
                                    fontWeight = FontWeight.Bold
                                )
                                BowlingBallBadge(theme = p.ballTheme, size = 28.dp)
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = p.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ArcadeNavy
                                        )
                                        if (p.usedBumpersInMatch || p.bumpersEnabled) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = ArcadeAqua.copy(alpha = 0.20f)
                                            ) {
                                                Text(
                                                    text = "bumpers",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ArcadeNavy,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${p.strikes}X • ${p.spares}/",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = p.totalScore.toString(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = ArcadeCoral,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (handsFreeEnabled) {
                    OverheadHoldBadge(
                        progress = overheadProgress,
                        label = "Raise hand overhead for Rematch"
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ArcadeActionButton(
                        text = "Rematch",
                        icon = Icons.Filled.Replay,
                        containerColor = ArcadeCoral,
                        rimColor = ArcadeCoralDark,
                        onClick = onRematch,
                        testTagName = "podium_rematch_button",
                        modifier = Modifier.weight(1f)
                    )
                    ArcadeActionButton(
                        text = "Home",
                        icon = Icons.Filled.Home,
                        containerColor = ArcadeAqua,
                        rimColor = ArcadeAquaDark,
                        onClick = onExitHome,
                        testTagName = "podium_home_button",
                        modifier = Modifier.weight(0.85f)
                    )
                }
            }
        }
    }
}

@Composable
fun PauseMenuOverlay(
    player: PlayerMatchState,
    settings: AppSettings,
    isTouchMode: Boolean,
    onResume: () -> Unit,
    onToggleBumpers: () -> Unit,
    onToggleHandedness: () -> Unit,
    onFlipCamera: () -> Unit,
    onToggleTouchMode: () -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenSettings: () -> Unit,
    onExitHome: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy.copy(alpha = 0.78f))
            .padding(20.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = ArcadeCream,
            border = BorderStroke(3.dp, ArcadeAqua),
            modifier = Modifier.widthIn(max = 420.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(22.dp)
            ) {
                Text(
                    text = "Match Controls",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ArcadeNavy
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = ArcadeAqua)
                                Text("${player.name}'s Bumpers", style = MaterialTheme.typography.titleSmall, color = ArcadeNavy)
                            }
                            Switch(
                                checked = player.bumpersEnabled,
                                onCheckedChange = { onToggleBumpers() },
                                colors = SwitchDefaults.colors(checkedTrackColor = ArcadeAqua),
                                modifier = Modifier.testTag("pause_bumpers_switch")
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = ArcadeCoral)
                                Text("Throwing Arm", style = MaterialTheme.typography.titleSmall, color = ArcadeNavy)
                            }
                            OutlinedButton(
                                onClick = onToggleHandedness,
                                modifier = Modifier.testTag("pause_hand_button")
                            ) {
                                Text(player.handedness.label)
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onFlipCamera,
                        colors = ButtonDefaults.buttonColors(containerColor = ArcadeNavy),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_flip_camera_button")
                    ) {
                        Icon(Icons.Filled.Cameraswitch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(settings.cameraLens.label, maxLines = 1)
                    }
                    Button(
                        onClick = onToggleTouchMode,
                        colors = ButtonDefaults.buttonColors(containerColor = ArcadeAqua),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_toggle_touch_button")
                    ) {
                        Icon(
                            if (isTouchMode) Icons.Filled.Videocam else Icons.Filled.TouchApp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isTouchMode) "Camera" else "Touch", maxLines = 1)
                    }
                }

                ArcadeActionButton(
                    text = "Resume Match",
                    icon = Icons.Filled.PlayArrow,
                    containerColor = ArcadeCoral,
                    rimColor = ArcadeCoralDark,
                    onClick = onResume,
                    testTagName = "pause_resume_button"
                )

                OutlinedButton(
                    onClick = onOpenCalibration,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_calibrate_button")
                ) {
                    Text(if (settings.calibration.isCalibrated) "Recalibrate Body & Stance" else "Calibrate Body & Stance")
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_settings_button")
                    ) {
                        Text("TV Settings")
                    }
                    OutlinedButton(
                        onClick = onExitHome,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_exit_button")
                    ) {
                        Text("Exit Match", color = ArcadeCoral)
                    }
                }
            }
        }
    }
}
