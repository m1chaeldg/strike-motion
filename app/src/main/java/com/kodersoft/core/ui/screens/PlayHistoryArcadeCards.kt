package com.kodersoft.core.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kodersoft.R
import com.kodersoft.core.data.BalloonMatchRecordEntity
import com.kodersoft.core.data.BowlerProfileEntity
import com.kodersoft.core.data.CourtMatchRecordEntity
import com.kodersoft.core.data.JuglrMatchRecordEntity
import com.kodersoft.core.data.MatchRecordEntity
import com.kodersoft.core.data.PlayerScoreEntity
import com.kodersoft.core.data.SoccerMatchRecordEntity
import com.kodersoft.core.model.AvatarMood
import com.kodersoft.core.model.BallTheme
import com.kodersoft.games.court.CourtSport
import com.kodersoft.core.model.GameMode
import com.kodersoft.core.model.MatchScorecardDetail
import com.kodersoft.core.ui.components.ArcadeActionButton
import com.kodersoft.core.ui.components.StylizedBowlerAvatar
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeGoldDark
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


@Composable
internal fun BalloonStatsOverviewCard(stats: BalloonHistoryStats) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ArcadeNavy,
        border = BorderStroke(2.dp, ArcadeGold.copy(alpha = 0.80f)),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_balloon_stats_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Celebration,
                    contentDescription = null,
                    tint = ArcadeGold,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Pop the Balloon Party Stats",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OverviewStatTile("Parties", stats.matchesPlayed.toString(), ArcadeAqua, Modifier.weight(1f))
                OverviewStatTile("Best Score", stats.highScore.toString(), ArcadeGold, Modifier.weight(1f))
                OverviewStatTile("Best Streak", "${stats.bestCombo}x", ArcadeBerry, Modifier.weight(1f))
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OverviewStatTile("Popped", stats.totalPopped.toString(), ArcadeMint, Modifier.weight(1f))
                OverviewStatTile("Golden", stats.totalGolden.toString(), ArcadeGold, Modifier.weight(1f))
                OverviewStatTile("Wins", stats.wins.toString(), ArcadeCoral, Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun BalloonHistoryMatchCard(match: BalloonMatchRecordEntity) {
    val dateLabel = remember(match.timestampMs) {
        SimpleDateFormat("MMM d, yyyy â€¢ h:mm a", Locale.getDefault()).format(Date(match.timestampMs))
    }
    val accent = if (match.playerWon) ArcadeGold else ArcadeAqua

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, if (match.playerWon) ArcadeGold.copy(alpha = 0.72f) else MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_balloon_match_${match.id}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Celebration,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Pop the Balloon",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ArcadeGold.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = match.playModeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Winner: ${match.winnerName} â€¢ $dateLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = match.scoreSummary,
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeCoral,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                MiniStatChip("${match.balloonsPopped} Popped", ArcadeMint)
                MiniStatChip("${match.goldenPopped} Golden", ArcadeGold)
                MiniStatChip("${match.rainbowPopped} Rainbow", ArcadeBerry)
                MiniStatChip("Streak ${match.bestCombo}x", ArcadeAqua)
            }
        }
    }
}

@Composable
internal fun MiniStatChip(
    label: String,
    tint: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = tint.copy(alpha = 0.15f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
internal fun JuglrStatsOverviewCard(stats: JuglrHistoryStats) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ArcadeNavy,
        border = BorderStroke(2.dp, ArcadeBerry.copy(alpha = 0.85f)),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_juglr_stats_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AccessibilityNew,
                    contentDescription = null,
                    tint = ArcadeBerry,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Juglr Body Physics Stats",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OverviewStatTile("Sessions", stats.matchesPlayed.toString(), ArcadeAqua, Modifier.weight(1f))
                OverviewStatTile("Best Score", stats.highScore.toString(), ArcadeGold, Modifier.weight(1f))
                OverviewStatTile("Best Combo", "${stats.bestCombo}x", ArcadeBerry, Modifier.weight(1f))
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OverviewStatTile("Bounces", stats.totalBounces.toString(), ArcadeMint, Modifier.weight(1f))
                OverviewStatTile("Flow +50", stats.totalFlowBonuses.toString(), ArcadeGold, Modifier.weight(1f))
                OverviewStatTile("Wins", stats.wins.toString(), ArcadeCoral, Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun JuglrHistoryMatchCard(match: JuglrMatchRecordEntity) {
    val dateLabel = remember(match.timestampMs) {
        SimpleDateFormat("MMM d, yyyy â€¢ h:mm a", Locale.getDefault()).format(Date(match.timestampMs))
    }
    val accent = if (match.playerWon) ArcadeMint else ArcadeBerry

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, if (match.playerWon) ArcadeBerry.copy(alpha = 0.72f) else MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_juglr_match_${match.id}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccessibilityNew,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Juglr",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ArcadeBerry.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = match.playModeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Winner: ${match.winnerName} â€¢ $dateLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = match.scoreSummary,
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeBerry,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                MiniStatChip("${match.totalBounces} Hits", ArcadeMint)
                MiniStatChip("Combo ${match.bestCombo}x", ArcadeAqua)
                MiniStatChip("${match.flowBonuses} Flow", ArcadeGold)
                MiniStatChip("${match.goldenStarsPopped} Stars", ArcadeBerry)
            }
        }
    }
}

@Composable
internal fun PlayHistoryEmptyState(
    hasModeFilter: Boolean,
    onResetFilter: () -> Unit,
    onPlayBowling: () -> Unit,
    onPlayCourt: () -> Unit,
    onPlaySoccer: () -> Unit,
    onPlayBalloon: () -> Unit,
    onPlayJuglr: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = ArcadeAqua.copy(alpha = 0.16f),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = ArcadeAqua,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Text(
                text = if (hasModeFilter) "No Matches For This Mode" else "No Matches Played Yet",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Complete a Bowling, Tennis & Badminton, Soccer Shootout, Pop the Balloon, or Juglr session to track your wins and stats here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (hasModeFilter) {
                TextButton(onClick = onResetFilter) {
                    Text("Show All Modes", fontWeight = FontWeight.Bold)
                }
            }
            ArcadeActionButton(
                text = stringResource(R.string.cta_play_match),
                icon = Icons.Filled.PlayArrow,
                containerColor = ArcadeCoral,
                rimColor = ArcadeCoralDark,
                onClick = onPlayBowling,
                testTagName = "history_empty_play_bowling"
            )
            ArcadeActionButton(
                text = stringResource(R.string.cta_play_court),
                icon = Icons.Filled.SportsTennis,
                containerColor = ArcadeMint,
                rimColor = Color(0xFF0A8F5E),
                contentColor = ArcadeNavy,
                onClick = onPlayCourt,
                testTagName = "history_empty_play_court"
            )
            ArcadeActionButton(
                text = stringResource(R.string.cta_play_soccer),
                icon = Icons.Filled.SportsSoccer,
                containerColor = ArcadeAqua,
                rimColor = Color(0xFF0088B8),
                onClick = onPlaySoccer,
                testTagName = "history_empty_play_soccer"
            )
            ArcadeActionButton(
                text = stringResource(R.string.cta_play_balloon),
                icon = Icons.Filled.Celebration,
                containerColor = ArcadeGold,
                rimColor = ArcadeGoldDark,
                contentColor = ArcadeNavy,
                onClick = onPlayBalloon,
                testTagName = "history_empty_play_balloon"
            )
            ArcadeActionButton(
                text = stringResource(R.string.cta_play_juglr),
                icon = Icons.Filled.AccessibilityNew,
                containerColor = ArcadeBerry,
                rimColor = Color(0xFF831843),
                onClick = onPlayJuglr,
                testTagName = "history_empty_play_juglr"
            )
        }
    }
}
