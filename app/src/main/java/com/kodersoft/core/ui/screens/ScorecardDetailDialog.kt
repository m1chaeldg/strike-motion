package com.kodersoft.core.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kodersoft.games.bowling.BowlingRulesEngine
import com.kodersoft.core.model.AvatarMood
import com.kodersoft.core.model.FrameScore
import com.kodersoft.core.model.MatchScorecardDetail
import com.kodersoft.core.model.PlayerScorecardEntry
import com.kodersoft.core.ui.components.StylizedBowlerAvatar
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ScorecardDetailDialog(
    scorecard: MatchScorecardDetail,
    onDismiss: () -> Unit,
    onShare: (MatchScorecardDetail) -> Unit
) {
    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()) }
    val specialLaneName = remember(scorecard.specialLaneId) {
        scorecard.specialLaneId?.takeIf { it.isNotBlank() }?.let { "Lane $it" }
    }
    val sortedPlayers = remember(scorecard.players) {
        scorecard.players.sortedByDescending { it.finalScore }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (scorecard.hasPerfect300) 2.dp else 1.dp,
                color = if (scorecard.hasPerfect300) ArcadeGold else MaterialTheme.colorScheme.outlineVariant
            ),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Match Scorecard",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = buildString {
                                append(scorecard.gameMode.label)
                                append(" • ${scorecard.frameCount} Frames")
                                if (specialLaneName != null) append(" • $specialLaneName")
                                append(" • ${dateFormatter.format(Date(scorecard.timestampMs))}")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("scorecard_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close scorecard"
                        )
                    }
                }

                if (scorecard.hasPerfect300) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFFFF9E00), ArcadeGold, Color(0xFFFFD166))
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = Color(0xFF1F1600),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "PERFECT 300 GAME!",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF1F1600)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = Color(0xFF1F1600),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Players frame-by-frame cards
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    sortedPlayers.forEachIndexed { idx, entry ->
                        PlayerScorecardCard(
                            rank = idx + 1,
                            entry = entry,
                            fallbackFrameCount = scorecard.frameCount
                        )
                    }
                }

                // Bottom actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onShare(scorecard) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("scorecard_share_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArcadeCoral,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (scorecard.hasPerfect300) "Share 300 Game!" else "Share Scorecard",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerScorecardCard(
    rank: Int,
    entry: PlayerScorecardEntry,
    fallbackFrameCount: Int
) {
    val highlightColor = when {
        entry.isPerfect300 -> ArcadeGold
        rank == 1 -> ArcadeAqua
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(if (rank == 1 || entry.isPerfect300) 1.5.dp else 1.dp, highlightColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StylizedBowlerAvatar(
                    loadout = entry.loadout,
                    mood = if (rank == 1 || entry.isPerfect300) AvatarMood.CHEER else AvatarMood.NEUTRAL,
                    size = 42.dp,
                    ringColor = entry.ballTheme.primaryColor
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (rank == 1) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = ArcadeGold,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "#$rank ${entry.playerName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.isAi) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ArcadeAqua.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "CPU",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ArcadeAqua
                                )
                            }
                        }
                    }
                    Text(
                        text = buildString {
                            append("${entry.strikes} Strikes • ${entry.spares} Spares")
                            append(" • ${entry.handedness.shortLabel}-Hand")
                            if (entry.bumpersUsed) append(" • Bumpers")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = (if (entry.isPerfect300) ArcadeGold else ArcadeMint).copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${entry.finalScore}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = if (entry.isPerfect300) ArcadeGold else ArcadeMint
                    )
                }
            }

            if (entry.frames.isNotEmpty()) {
                FrameByFrameStrip(frames = entry.frames)
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Summary record ($fallbackFrameCount frames) — frame-by-frame breakdown is recorded automatically for all new matches.",
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FrameByFrameStrip(frames: List<FrameScore>) {
    val totalFrames = frames.size
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        frames.forEachIndexed { idx, frame ->
            val isLast = idx == totalFrames - 1
            val cellWidth = if (isLast) 68.dp else 52.dp
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.width(cellWidth)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "F${frame.frameNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val r1 = BowlingRulesEngine.formatRollSymbol(frame.frameNumber, 0, frame.rolls, totalFrames)
                        val r2 = BowlingRulesEngine.formatRollSymbol(frame.frameNumber, 1, frame.rolls, totalFrames)
                        RollSymbolChip(r1)
                        RollSymbolChip(r2)
                        if (isLast) {
                            val r3 = BowlingRulesEngine.formatRollSymbol(frame.frameNumber, 2, frame.rolls, totalFrames)
                            RollSymbolChip(r3)
                        }
                    }
                    Text(
                        text = frame.cumulativeScore?.toString() ?: "—",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun RollSymbolChip(symbol: String) {
    val color = when (symbol) {
        "X" -> ArcadeCoral
        "/" -> ArcadeAqua
        "-" -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(
                when (symbol) {
                    "X" -> ArcadeCoral.copy(alpha = 0.16f)
                    "/" -> ArcadeAqua.copy(alpha = 0.16f)
                    else -> Color.Transparent
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Black,
            color = color
        )
    }
}
