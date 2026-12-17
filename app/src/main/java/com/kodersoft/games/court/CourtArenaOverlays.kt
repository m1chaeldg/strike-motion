package com.kodersoft.games.court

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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.kodersoft.core.ui.screens.HandsFreePostGamePrompt
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kodersoft.R
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.motion.PoseCameraView
import com.kodersoft.core.ui.components.ArcadeActionButton
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import kotlin.math.abs
import kotlin.math.hypot
import com.kodersoft.core.ui.screens.CameraPermissionOverlay

@Composable
internal fun CourtScoreboardCard(
    state: CourtUiState,
    modifier: Modifier = Modifier
) {
    val isTennis = state.config.sport == CourtSport.TENNIS
    val isLocalPvp = state.config.playMode.isLocalPvp
    val isCoop = state.config.playMode == CourtPlayMode.DOUBLES_COOP
    val p1Name = state.config.player1Name.ifBlank { "P1" }
    val p2Name = state.config.player2Name.ifBlank { "P2" }
    val leftLabel = when {
        isLocalPvp -> p1Name.take(8)
        isCoop -> "${p1Name.take(5)}&${p2Name.take(5)}"
        else -> "YOU"
    }
    val rightLabel = if (isLocalPvp) p2Name.take(8) else "CPU"

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ArcadeNavy.copy(alpha = 0.90f),
        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.18f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${state.config.sport.label.uppercase()} â€¢ ${state.score.matchStatusLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArcadeAqua,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isTennis) {
                            "$leftLabel ${state.score.playerGames} (${state.score.playerDisplayPoint})"
                        } else {
                            "$leftLabel ${state.score.playerDisplayPoint}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = ArcadeMint,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "vs",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                    Text(
                        text = if (isTennis) {
                            "${state.score.opponentGames} (${state.score.opponentDisplayPoint}) $rightLabel"
                        } else {
                            "${state.score.opponentDisplayPoint} $rightLabel"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = ArcadeCoral,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            if (state.score.rallyCount > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ArcadeGold.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = "${state.score.rallyCount}x",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcadeGold,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun QuickShotPill(
    label: String,
    color: Color,
    isHighlighted: Boolean = false,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isHighlighted) color else ArcadeNavy.copy(alpha = 0.88f),
        border = BorderStroke(2.dp, color),
        shadowElevation = if (isHighlighted) 8.dp else 3.dp,
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTagName)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            if (isHighlighted) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (isHighlighted) Color.White else color,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun CourtPauseOverlay(
    sport: CourtSport,
    onResume: () -> Unit,
    onRematch: () -> Unit,
    onExitHome: () -> Unit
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
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(3.dp, ArcadeAqua),
            modifier = Modifier.widthIn(max = 400.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "${sport.label} Paused",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(18.dp))
                ArcadeActionButton(
                    text = "Resume Match",
                    icon = Icons.Filled.PlayArrow,
                    containerColor = ArcadeMint,
                    rimColor = Color(0xFF0A8F5E),
                    onClick = onResume,
                    testTagName = "court_pause_resume"
                )
                Spacer(modifier = Modifier.height(10.dp))
                ArcadeActionButton(
                    text = "Restart Match",
                    icon = Icons.Filled.Refresh,
                    containerColor = ArcadeAqua,
                    rimColor = Color(0xFF0088A3),
                    onClick = onRematch,
                    testTagName = "court_pause_rematch"
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onExitHome,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("court_pause_home")
                ) {
                    Icon(Icons.Filled.Home, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Exit to Home")
                }
            }
        }
    }
}

@Composable
internal fun CourtMatchCompleteOverlay(
    state: CourtUiState,
    handsFreeEnabled: Boolean = true,
    isDisplayOnly: Boolean = false,
    onRematch: () -> Unit = {},
    onOpenProShop: () -> Unit = {},
    onOpenPlayHistory: () -> Unit = {},
    onExitHome: () -> Unit = {}
) {
    val playerWon = if (state.config.sport == CourtSport.TENNIS) {
        state.score.playerGames > state.score.opponentGames
    } else {
        state.score.playerPoints > state.score.opponentPoints
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy.copy(alpha = 0.86f))
            .padding(20.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(3.dp, if (playerWon) ArcadeGold else ArcadeCoral),
            shadowElevation = 12.dp,
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = (if (playerWon) ArcadeGold else ArcadeCoral).copy(alpha = 0.18f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = if (playerWon) ArcadeGold else ArcadeCoral,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                val headlineText = if (state.config.playMode.isLocalPvp) {
                    val winnerName = if (playerWon) {
                        state.config.player1Name.ifBlank { "Player 1" }
                    } else {
                        state.config.player2Name.ifBlank { "Player 2" }
                    }
                    "${winnerName.uppercase()} WINS!"
                } else {
                    if (playerWon) "MATCH VICTORY!" else "GOOD MATCH!"
                }
                Text(
                    text = headlineText,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (playerWon || state.config.playMode.isLocalPvp) ArcadeGold else ArcadeCoral,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${state.config.sport.label} â€¢ ${state.score.matchStatusLabel}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Match Highlights
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StatChip("Winners", state.score.playerWinners.toString(), ArcadeMint, Modifier.weight(1f))
                    StatChip("Smashes", state.score.playerSmashes.toString(), ArcadeCoral, Modifier.weight(1f))
                    StatChip("Best Rally", "${state.score.bestRally}x", ArcadeAqua, Modifier.weight(1f))
                }

                state.lastMatchReward?.let { reward ->
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ArcadeGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.5.dp, ArcadeGold),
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
                                    tint = ArcadeGold
                                )
                                Text(
                                    text = "+${reward.totalCoinsEarned} Strike Coins",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (reward.giftTokensEarned > 0) {
                                Text(
                                    text = "+${reward.giftTokensEarned} Gift!",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ArcadeBerry
                                )
                            } else {
                                Text(
                                    text = "+${reward.rewardPointsAdded} Gift Pts",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (handsFreeEnabled) {
                    HandsFreePostGamePrompt(
                        overheadProgress = state.motion.overheadHoldProgress,
                        exitHomeProgress = state.motion.exitHomeHoldProgress
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                if (!isDisplayOnly) {
                    ArcadeActionButton(
                        text = "Play Again",
                        icon = Icons.Filled.Refresh,
                        containerColor = ArcadeCoral,
                        rimColor = ArcadeCoralDark,
                        onClick = onRematch,
                        testTagName = "court_complete_rematch"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ArcadeActionButton(
                            text = "Pro Shop",
                            icon = Icons.Filled.Storefront,
                            containerColor = ArcadeBerry,
                            rimColor = Color(0xFF9C1F68),
                            onClick = onOpenProShop,
                            testTagName = "court_complete_shop",
                            modifier = Modifier.weight(1f)
                        )
                        ArcadeActionButton(
                            text = "Home",
                            icon = Icons.Filled.Home,
                            containerColor = ArcadeAqua,
                            rimColor = Color(0xFF0088A3),
                            onClick = onExitHome,
                            testTagName = "court_complete_home",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenPlayHistory,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, ArcadeAqua),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("court_complete_history")
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = ArcadeAqua)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("View Play History & Stats", fontWeight = FontWeight.ExtraBold)
                    }
                } else if (!handsFreeEnabled) {
                    Text(
                        text = "Use Phone Controller to Play Again or Return Home",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArcadeAqua,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
internal fun StatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
