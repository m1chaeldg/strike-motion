package com.kodersoft.games.balloon

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kodersoft.R
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.AvatarMood
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.motion.PoseCameraView
import com.kodersoft.core.ui.components.ArcadeActionButton
import com.kodersoft.core.ui.components.StylizedBowlerAvatar
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import kotlin.math.ceil
import com.kodersoft.core.ui.screens.CameraPermissionOverlay
import com.kodersoft.core.ui.screens.CelebrationOverlay



@Composable
internal fun BalloonScoreboardCard(
    state: BalloonUiState,
    onEndZen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ArcadeNavy.copy(alpha = 0.90f),
        border = BorderStroke(1.5.dp, ArcadeGold.copy(alpha = 0.65f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            when {
                state.config.playMode.isTwoPlayerSplit && state.players.size >= 2 -> {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${state.players[0].name}: ${state.players[0].score}  â€¢  ${state.players[1].name}: ${state.players[1].score}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Left vs Right Showdown",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcadeAqua
                        )
                    }
                }

                state.config.playMode == BalloonPlayMode.COOP_FEVER -> {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Team: ${state.totalTeamScore} / ${state.coopGoalScore} Pts",
                            style = MaterialTheme.typography.titleSmall,
                            color = ArcadeGold,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.totalTeamPopped} Popped â€¢ ${state.activeRelayPlayer.currentCombo}x Combo",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcadeMint
                        )
                    }
                }

                else -> {
                    val active = state.activeRelayPlayer
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.config.playMode == BalloonPlayMode.FAMILY_RELAY) {
                                "${active.name} (${state.activeRelayIndex + 1}/${state.players.size}): ${active.score} Pts"
                            } else {
                                "${active.score} Pts â€¢ ${active.poppedCount} Popped"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (active.currentCombo >= 2) {
                                "Streak ${active.currentCombo}x!"
                            } else if (state.config.playMode.isKidsZen) {
                                "Musical Zen Mode"
                            } else {
                                state.config.playMode.label
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active.currentCombo >= 3) ArcadeGold else ArcadeAqua
                        )
                    }
                }
            }

            if (state.config.playMode.isKidsZen) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ArcadeMint,
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onEndZen)
                        .testTag("balloon_finish_zen_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Finish",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcadeNavy,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            } else {
                val secs = ceil(state.timeRemainingSec).toInt().coerceAtLeast(0)
                val timerColor = when {
                    state.freezeRemainingSec > 0f -> ArcadeAqua
                    secs <= 10 -> ArcadeCoral
                    else -> ArcadeGold
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = timerColor.copy(alpha = 0.2f),
                    border = BorderStroke(1.5.dp, timerColor)
                ) {
                    Text(
                        text = "${secs}s",
                        style = MaterialTheme.typography.titleSmall,
                        color = timerColor,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun BalloonMatchCompleteOverlay(
    state: BalloonUiState,
    onRematch: () -> Unit,
    onOpenProShop: () -> Unit,
    onOpenPlayHistory: () -> Unit,
    onExitHome: () -> Unit
) {
    val ranked = remember(state.players) { state.players.sortedByDescending { it.score } }
    val winner = ranked.firstOrNull()
    val reward = state.lastMatchReward

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy.copy(alpha = 0.84f))
            .padding(20.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(3.dp, ArcadeGold),
            shadowElevation = 14.dp,
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = ArcadeGold.copy(alpha = 0.22f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (state.config.playMode.isMultiplayer) Icons.Filled.EmojiEvents else Icons.Filled.Celebration,
                            contentDescription = null,
                            tint = ArcadeGold,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = state.statusBanner,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${state.totalTeamPopped} Balloons Popped â€¢ Best Streak ${state.players.maxOfOrNull { it.bestCombo } ?: 0}x",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // Player Standings
                if (ranked.size > 1) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ranked.forEachIndexed { idx, p ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (idx == 0) ArcadeGold.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (idx == 0) ArcadeGold else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "#${idx + 1}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (idx == 0) ArcadeGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = p.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "${p.score} Pts (${p.poppedCount})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (idx == 0) ArcadeCoral else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                } else if (winner != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BalloonResultStatTile("Score", "${winner.score}", ArcadeCoral, Modifier.weight(1f))
                        BalloonResultStatTile("Golden", "${winner.goldenPopped}", ArcadeGold, Modifier.weight(1f))
                        BalloonResultStatTile("Rainbows", "${winner.rainbowPopped}", ArcadeBerry, Modifier.weight(1f))
                    }
                }

                // Strike Coins & Gift Progress
                if (reward != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ArcadeNavy,
                        border = BorderStroke(1.5.dp, ArcadeGold.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MonetizationOn,
                                    contentDescription = null,
                                    tint = ArcadeGold,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "+${reward.totalCoinsEarned} Strike Coins",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ArcadeGold,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            if (reward.giftTokensEarned > 0) {
                                Text(
                                    text = "+${reward.giftTokensEarned} GIFT!",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ArcadeMint,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            } else {
                                Text(
                                    text = "Meter ${reward.rewardPointsAfter}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ArcadeAqua
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                ArcadeActionButton(
                    text = "Pop Again!",
                    icon = Icons.Filled.Refresh,
                    containerColor = ArcadeCoral,
                    rimColor = ArcadeCoralDark,
                    onClick = onRematch,
                    testTagName = "balloon_rematch_button"
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onOpenProShop,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("balloon_complete_shop_button")
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pro Shop", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenPlayHistory,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("balloon_complete_history_button")
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("History", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onExitHome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("balloon_complete_home_button")
                ) {
                    Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Back to Home")
                }
            }
        }
    }
}

@Composable
internal fun BalloonResultStatTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, color.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = color,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
