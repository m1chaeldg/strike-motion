package com.kodersoft.core.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kodersoft.R
import com.kodersoft.core.data.BowlerProfileEntity
import com.kodersoft.core.data.CloudUiState
import com.kodersoft.core.data.MatchRecordEntity
import com.kodersoft.core.data.PlayerScoreEntity
import com.kodersoft.core.model.AchievementId
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.AvatarMood
import com.kodersoft.core.model.BallTheme
import com.kodersoft.core.model.CosmeticCatalog
import com.kodersoft.core.model.GameMode
import com.kodersoft.core.model.LaneTheme
import com.kodersoft.core.model.LeaderboardEntry
import com.kodersoft.core.model.MatchScorecardDetail
import com.kodersoft.core.model.PinSetTheme
import com.kodersoft.core.model.ProgressionSummary
import com.kodersoft.core.model.WalletUiState
import com.kodersoft.core.ui.components.ArcadeActionButton
import com.kodersoft.core.ui.components.BowlingBallBadge
import com.kodersoft.core.ui.components.StylizedBowlerAvatar
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val modeFilterOptions: List<Pair<String?, String>> = listOf(
    null to "All Modes",
    GameMode.STANDARD.name to "Standard",
    GameMode.QUICK_5.name to "Quick 5",
    GameMode.SPECIAL.name to "Special",
    GameMode.KNOCKOUT.name to "Knockout",
    GameMode.CHALLENGE.name to "Challenge"
)



internal fun modeBadgeLabel(modeName: String, frameCount: Int, specialLaneId: String = ""): String {
    return when (modeName) {
        GameMode.QUICK_5.name -> "Quick 5"
        GameMode.SPECIAL.name -> if (specialLaneId.isNotBlank()) "Special $specialLaneId" else "Special"
        GameMode.KNOCKOUT.name -> "Knockout"
        GameMode.CHALLENGE.name -> "Challenge"
        else -> if (frameCount == 5) "Quick 5" else "Standard"
    }
}

@Composable
internal fun SavedBowlersCareerStrip(profiles: List<BowlerProfileEntity>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Saved Bowler Career Stats",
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
                    color = ArcadeNavy,
                    border = BorderStroke(1.5.dp, ball.primaryColor.copy(alpha = 0.7f)),
                    modifier = Modifier.width(176.dp)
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
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${stats.matchesPlayed}G â€¢ ${stats.wins}W",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcadeAqua
                                )
                            }
                        }
                        Text(
                            text = "Best ${stats.highScore} â€¢ Avg ${stats.averageScore} â€¢ ${stats.totalStrikes}X",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcadeGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TopScoreRowCard(
    rank: Int,
    item: PlayerScoreEntity,
    onClick: () -> Unit
) {
    val ballTheme = BallTheme.entries.firstOrNull { it.name == item.ballThemeName } ?: BallTheme.CORAL_SWIRL
    val isPerfect300 = item.finalScore == 300 && item.frameCount == 10
    val medalColor = when (rank) {
        1 -> ArcadeGold
        2 -> Color(0xFFB0BEC5)
        3 -> Color(0xFFD98A4E)
        else -> ArcadeAqua.copy(alpha = 0.25f)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (rank == 1 || isPerfect300) 2.5.dp else 1.5.dp,
            color = if (rank == 1 || isPerfect300) ArcadeGold else MaterialTheme.colorScheme.outline
        ),
        shadowElevation = if (rank <= 3) 3.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("hof_top_score_${item.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(medalColor)
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.titleSmall,
                    color = ArcadeNavy,
                    fontWeight = FontWeight.Bold
                )
            }
            BowlingBallBadge(theme = ballTheme, size = 32.dp)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.playerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isPerfect300) ArcadeGold else ArcadeAqua.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = if (isPerfect300) "300 GAME" else modeBadgeLabel(item.gameMode, item.frameCount, item.specialLaneId.orEmpty()),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPerfect300) ArcadeNavy else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "${item.strikes} Strikes â€¢ ${item.spares} Spares${if (item.bumpersUsed) " â€¢ Bumpers" else ""} â€¢ Tap scorecard",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = item.finalScore.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = if (isPerfect300) ArcadeGold else ArcadeCoral,
                fontWeight = FontWeight.Bold
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "View scorecard",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun RecentMatchCard(
    match: MatchRecordEntity,
    onClick: () -> Unit
) {
    val dateLabel = remember(match.timestampMs) {
        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(match.timestampMs))
    }
    val isPerfect300 = match.winnerScore == 300 && match.frameCount == 10

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isPerfect300) 2.dp else 1.5.dp,
            color = if (isPerfect300) ArcadeGold else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("hof_recent_match_${match.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = ArcadeGold,
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${match.winnerName} Won!",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isPerfect300) ArcadeGold else ArcadeGold.copy(alpha = 0.28f)
                        ) {
                            Text(
                                text = if (isPerfect300) "300 GAME" else modeBadgeLabel(match.gameMode, match.frameCount, match.specialLaneId.orEmpty()),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPerfect300) ArcadeNavy else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${match.playerCount}P Match â€¢ ${match.totalStrikes} Strikes â€¢ $dateLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Tap to view full frame scorecard & share",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcadeAqua,
                        fontWeight = FontWeight.SemiBold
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
                    color = if (isPerfect300) ArcadeGold else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open full scorecard",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
