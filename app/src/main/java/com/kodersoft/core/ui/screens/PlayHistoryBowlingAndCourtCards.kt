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
internal fun BowlingStatsOverviewCard(
    stats: BowlingHistoryStats,
    modeLabel: String
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ArcadeNavy,
        border = BorderStroke(2.dp, ArcadeGold.copy(alpha = 0.7f)),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_bowling_stats_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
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
                    Icon(
                        imageVector = Icons.Filled.SportsScore,
                        contentDescription = null,
                        tint = ArcadeGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Bowling Play Stats",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ArcadeAqua.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = modeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcadeAqua,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OverviewStatTile("Matches", stats.matchesPlayed.toString(), ArcadeAqua, Modifier.weight(1f))
                OverviewStatTile("Best Score", stats.bestScore.toString(), ArcadeGold, Modifier.weight(1f))
                OverviewStatTile("Avg Score", stats.averageScore.toString(), ArcadeMint, Modifier.weight(1f))
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OverviewStatTile("Strikes", stats.totalStrikes.toString(), ArcadeCoral, Modifier.weight(1f))
                OverviewStatTile("Spares", stats.totalSpares.toString(), ArcadeAqua, Modifier.weight(1f))
                OverviewStatTile("Mark Rate", "${stats.markRatePercent}%", ArcadeGold, Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun CourtStatsOverviewCard(stats: CourtHistoryStats) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ArcadeNavy,
        border = BorderStroke(2.dp, ArcadeMint.copy(alpha = 0.75f)),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_court_stats_card")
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
                    imageVector = Icons.Filled.SportsTennis,
                    contentDescription = null,
                    tint = ArcadeMint,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Tennis & Badminton Stats",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OverviewStatTile("Matches", stats.matchesPlayed.toString(), ArcadeAqua, Modifier.weight(1f))
                OverviewStatTile("Wins", "${stats.wins} (${stats.winRatePercent}%)", ArcadeMint, Modifier.weight(1f))
                OverviewStatTile("Best Rally", "${stats.bestRally}x", ArcadeGold, Modifier.weight(1f))
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OverviewStatTile("Winners", stats.totalWinners.toString(), ArcadeMint, Modifier.weight(1f))
                OverviewStatTile("Aces", stats.totalAces.toString(), ArcadeGold, Modifier.weight(1f))
                OverviewStatTile("Smashes", stats.totalSmashes.toString(), ArcadeCoral, Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun SoccerStatsOverviewCard(stats: SoccerHistoryStats) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ArcadeNavy,
        border = BorderStroke(2.dp, ArcadeAqua.copy(alpha = 0.78f)),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_soccer_stats_card")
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
                    imageVector = Icons.Filled.SportsSoccer,
                    contentDescription = null,
                    tint = ArcadeAqua,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Soccer Shootout Stats",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OverviewStatTile("Matches", stats.matchesPlayed.toString(), ArcadeAqua, Modifier.weight(1f))
                OverviewStatTile("Wins", "${stats.wins} (${stats.winRatePercent}%)", ArcadeMint, Modifier.weight(1f))
                OverviewStatTile("Best Streak", "${stats.bestStreak}x", ArcadeGold, Modifier.weight(1f))
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OverviewStatTile("Goals", stats.totalGoals.toString(), ArcadeMint, Modifier.weight(1f))
                OverviewStatTile("Top Bins", stats.topBinGoals.toString(), ArcadeGold, Modifier.weight(1f))
                OverviewStatTile("Power Shots", stats.powerGoals.toString(), ArcadeCoral, Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun OverviewStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.08f),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun BowlerCareerBreakdownStrip(profiles: List<BowlerProfileEntity>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Bowler Profiles",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            profiles.forEach { profile ->
                val ball = BallTheme.entries.firstOrNull { it.name == profile.ballThemeName }
                    ?: BallTheme.CORAL_SWIRL
                val stats = profile.toStats()
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, ball.primaryColor.copy(alpha = 0.75f)),
                    modifier = Modifier.width(196.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StylizedBowlerAvatar(
                                loadout = profile.toLoadout(),
                                mood = AvatarMood.NEUTRAL,
                                size = 34.dp,
                                ringColor = ball.primaryColor
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${stats.matchesPlayed}G â€¢ ${stats.wins}W",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcadeAqua
                                )
                            }
                        }
                        Text(
                            text = "Best ${stats.highScore} â€¢ Avg ${stats.averageScore}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${stats.totalStrikes} Strikes â€¢ ${stats.totalSpares} Spares",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BowlingHistoryMatchCard(
    match: MatchRecordEntity,
    participants: List<PlayerScoreEntity>,
    onClick: () -> Unit
) {
    val dateLabel = remember(match.timestampMs) {
        SimpleDateFormat("MMM d, yyyy â€¢ h:mm a", Locale.getDefault()).format(Date(match.timestampMs))
    }
    val isPerfect300 = match.winnerScore == 300 && match.frameCount == 10
    val modeLabel = remember(match.gameMode, match.frameCount, match.specialLaneId) {
        when (match.gameMode) {
            GameMode.QUICK_5.name -> "Quick 5"
            GameMode.SPECIAL.name -> match.specialLaneId?.takeIf { it.isNotBlank() }?.let { "Special $it" } ?: "Special"
            GameMode.KNOCKOUT.name -> "Knockout"
            GameMode.CHALLENGE.name -> "Challenge"
            else -> if (match.frameCount == 5) "Quick 5" else "Standard"
        }
    }
    val primaryHuman = remember(participants) {
        participants.firstOrNull { !it.isAi } ?: participants.firstOrNull()
    }
    val totalSpares = remember(participants) {
        participants.sumOf { it.spares }
    }
    val anyBumpers = remember(participants) {
        participants.any { it.bumpersUsed }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isPerfect300) 2.dp else 1.5.dp,
            color = if (isPerfect300) ArcadeGold else MaterialTheme.colorScheme.outline
        ),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("history_bowling_match_${match.id}")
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
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = if (isPerfect300) ArcadeGold else ArcadeCoral,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (match.playerCount > 1) "${match.winnerName} Won" else "${match.winnerName} â€¢ Solo",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isPerfect300) ArcadeGold else ArcadeAqua.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = if (isPerfect300) "300 GAME" else modeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPerfect300) ArcadeNavy else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${match.winnerScore}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (isPerfect300) ArcadeGold else ArcadeCoral,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open full scorecard",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                MiniStatChip(
                    label = "${primaryHuman?.strikes ?: match.totalStrikes} Strikes",
                    tint = ArcadeCoral
                )
                MiniStatChip(
                    label = "${primaryHuman?.spares ?: totalSpares} Spares",
                    tint = ArcadeAqua
                )
                MiniStatChip(
                    label = "${match.frameCount} Frames",
                    tint = ArcadeGold
                )
                if (anyBumpers) {
                    MiniStatChip(
                        label = "Bumpers",
                        tint = ArcadeMint
                    )
                }
            }

            if (participants.size > 1) {
                Text(
                    text = participants.joinToString("  â€¢  ") { p ->
                        val suffix = if (p.isAi) " (CPU)" else ""
                        "${p.playerName}$suffix: ${p.finalScore}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "Tap to inspect frame-by-frame scorecard",
                style = MaterialTheme.typography.labelSmall,
                color = ArcadeAqua,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
internal fun CourtHistoryMatchCard(match: CourtMatchRecordEntity) {
    val dateLabel = remember(match.timestampMs) {
        SimpleDateFormat("MMM d, yyyy â€¢ h:mm a", Locale.getDefault()).format(Date(match.timestampMs))
    }
    val sport = CourtSport.entries.firstOrNull { it.name == match.sportName } ?: CourtSport.TENNIS
    val accent = if (match.playerWon) ArcadeMint else ArcadeCoral

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, if (match.playerWon) ArcadeMint.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_court_match_${match.id}")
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
                        imageVector = Icons.Filled.SportsTennis,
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
                                text = sport.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = accent.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = if (match.playerWon) "WIN" else "LOSS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ArcadeAqua.copy(alpha = 0.16f)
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
                            text = "${match.player1Name} vs ${match.opponentLabel} â€¢ $dateLabel",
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
                    color = accent,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                MiniStatChip("${match.winnersCount} Winners", ArcadeMint)
                MiniStatChip("${match.acesCount} Aces", ArcadeGold)
                MiniStatChip("${match.smashesCount} Smashes", ArcadeCoral)
                MiniStatChip("Best Rally ${match.bestRally}x", ArcadeAqua)
            }
        }
    }
}

@Composable
internal fun SoccerHistoryMatchCard(match: SoccerMatchRecordEntity) {
    val dateLabel = remember(match.timestampMs) {
        SimpleDateFormat("MMM d, yyyy â€¢ h:mm a", Locale.getDefault()).format(Date(match.timestampMs))
    }
    val accent = if (match.playerWon) ArcadeAqua else ArcadeCoral

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, if (match.playerWon) ArcadeAqua.copy(alpha = 0.72f) else MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_soccer_match_${match.id}")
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
                        imageVector = Icons.Filled.SportsSoccer,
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
                                text = "Soccer Shootout",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = accent.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = if (match.playerWon) "WIN" else "SAVED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ArcadeGold.copy(alpha = 0.18f)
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
                            text = "${match.player1Name} vs ${match.opponentLabel} â€¢ $dateLabel",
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
                    color = accent,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                MiniStatChip("${match.goalsScored}/${match.shotsTaken} Goals", ArcadeMint)
                MiniStatChip("${match.topBinGoals} Top Bins", ArcadeGold)
                MiniStatChip("${match.powerGoals} Power Shots", ArcadeCoral)
                MiniStatChip("Streak ${match.bestStreak}x", ArcadeAqua)
            }
        }
    }
}

