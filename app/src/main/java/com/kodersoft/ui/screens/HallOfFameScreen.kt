package com.kodersoft.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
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
import com.kodersoft.data.MatchRecordEntity
import com.kodersoft.data.PlayerScoreEntity
import com.kodersoft.model.AchievementId
import com.kodersoft.model.AppSettings
import com.kodersoft.model.BallTheme
import com.kodersoft.model.LaneTheme
import com.kodersoft.model.PinSetTheme
import com.kodersoft.model.ProgressionSummary
import com.kodersoft.ui.components.ArcadeActionButton
import com.kodersoft.ui.components.BowlingBallBadge
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeCoralDark
import com.kodersoft.ui.theme.ArcadeCream
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.ArcadeMint
import com.kodersoft.ui.theme.ArcadeNavy
import com.kodersoft.ui.theme.ArcadeSurfaceWarm
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HallOfFameScreen(
    topScores: List<PlayerScoreEntity>,
    recentMatches: List<MatchRecordEntity>,
    progression: ProgressionSummary,
    settings: AppSettings,
    onSelectLaneTheme: (LaneTheme) -> Unit,
    onSelectPinSetTheme: (PinSetTheme) -> Unit,
    onBack: () -> Unit,
    onPlayNow: () -> Unit,
    onClearHistory: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showClearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ArcadeCream, ArcadeSurfaceWarm)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hof_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = ArcadeNavy
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.hall_of_fame_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = ArcadeNavy
                    )
                    Text(
                        text = "Records, Stars & Local Unlocks",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ArcadeGold
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Total Stars",
                            tint = ArcadeNavy,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${progression.totalStars}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcadeNavy,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                if (topScores.isNotEmpty() || recentMatches.isNotEmpty()) {
                    IconButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hof_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Clear local history",
                            tint = ArcadeCoral
                        )
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 4.dp)
        ) {
            listOf("Top Scores", "Matches", "Unlocks").forEachIndexed { idx, label ->
                val active = selectedTab == idx
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (active) ArcadeNavy else Color.White,
                    border = BorderStroke(1.5.dp, if (active) ArcadeGold else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { selectedTab = idx }
                        .testTag("hof_tab_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (active) Color.White else ArcadeNavy,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (selectedTab == 2) {
            UnlocksAndAchievementsTab(
                progression = progression,
                settings = settings,
                onSelectLaneTheme = onSelectLaneTheme,
                onSelectPinSetTheme = onSelectPinSetTheme,
                modifier = Modifier.weight(1f)
            )
        } else {
            val isEmpty = if (selectedTab == 0) topScores.isEmpty() else recentMatches.isEmpty()

            if (isEmpty) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(28.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(3.dp, Color.White),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .width(240.dp)
                            .height(180.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_trophy_alley_1797353255706),
                            contentDescription = stringResource(R.string.cd_trophy_art),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "No Alley Records Yet!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ArcadeNavy
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Finish a match to earn Stars, unlock pro lanes & balls, and claim the top spot.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    ArcadeActionButton(
                        text = "Bowl First Match",
                        icon = Icons.Filled.PlayArrow,
                        containerColor = ArcadeCoral,
                        rimColor = ArcadeCoralDark,
                        onClick = onPlayNow,
                        testTagName = "hof_empty_play_button",
                        modifier = Modifier.width(240.dp)
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (selectedTab == 0) {
                        itemsIndexed(topScores, key = { _, item -> item.id }) { index, score ->
                            TopScoreRowCard(rank = index + 1, item = score)
                        }
                    } else {
                        itemsIndexed(recentMatches, key = { _, item -> item.id }) { _, match ->
                            RecentMatchCard(match = match)
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Reset Hall of Fame?") },
            text = { Text("This clears all locally saved high scores and match records on this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    }
                ) {
                    Text("Clear All", color = ArcadeCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun UnlocksAndAchievementsTab(
    progression: ProgressionSummary,
    settings: AppSettings,
    onSelectLaneTheme: (LaneTheme) -> Unit,
    onSelectPinSetTheme: (PinSetTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ArcadeNavy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Your Star Bank",
                            style = MaterialTheme.typography.titleMedium,
                            color = ArcadeGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Earn stars from achievements, completed matches, and every 3 strikes!",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = ArcadeGold,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "${progression.totalStars}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Alley Lanes (Tap to Equip)",
                style = MaterialTheme.typography.titleMedium,
                color = ArcadeNavy,
                fontWeight = FontWeight.Bold
            )
        }
        items(LaneTheme.entries) { lane ->
            val unlocked = progression.totalStars >= lane.requiredStars
            val equipped = settings.selectedLaneTheme == lane
            UnlockableItemCard(
                title = lane.displayName,
                subtitle = if (equipped) "Equipped on lane" else if (unlocked) "Tap to equip" else "Requires ★${lane.requiredStars} stars",
                swatchA = lane.laneLight,
                swatchB = lane.arrowAccent,
                unlocked = unlocked,
                equipped = equipped,
                requiredStars = lane.requiredStars,
                onClick = { if (unlocked) onSelectLaneTheme(lane) },
                tag = "unlock_lane_${lane.name}"
            )
        }

        item {
            Text(
                text = "Pin Sets (Tap to Equip)",
                style = MaterialTheme.typography.titleMedium,
                color = ArcadeNavy,
                fontWeight = FontWeight.Bold
            )
        }
        items(PinSetTheme.entries) { pinSet ->
            val unlocked = progression.totalStars >= pinSet.requiredStars
            val equipped = settings.selectedPinSetTheme == pinSet
            UnlockableItemCard(
                title = pinSet.displayName,
                subtitle = if (equipped) "Equipped on alley" else if (unlocked) "Tap to equip" else "Requires ★${pinSet.requiredStars} stars",
                swatchA = pinSet.bodyLight,
                swatchB = pinSet.stripeColor,
                unlocked = unlocked,
                equipped = equipped,
                requiredStars = pinSet.requiredStars,
                onClick = { if (unlocked) onSelectPinSetTheme(pinSet) },
                tag = "unlock_pin_${pinSet.name}"
            )
        }

        item {
            Text(
                text = "Unlockable Bowling Balls (Select in Match Setup)",
                style = MaterialTheme.typography.titleMedium,
                color = ArcadeNavy,
                fontWeight = FontWeight.Bold
            )
        }
        items(BallTheme.entries.filter { it.requiredStars > 0 }) { ball ->
            val unlocked = progression.totalStars >= ball.requiredStars
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.5.dp, if (unlocked) ArcadeMint else MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (unlocked) 1f else 0.72f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    BowlingBallBadge(theme = ball, size = 34.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ball.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = ArcadeNavy,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (unlocked) "Unlocked • Ready in Match Setup" else "Unlock at ★${ball.requiredStars} stars",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    UnlockStatusPill(unlocked = unlocked, equipped = false, requiredStars = ball.requiredStars)
                }
            }
        }

        item {
            Text(
                text = "Achievements (${progression.unlockedAchievementIds.size}/${AchievementId.entries.size})",
                style = MaterialTheme.typography.titleMedium,
                color = ArcadeNavy,
                fontWeight = FontWeight.Bold
            )
        }
        items(AchievementId.entries) { ach ->
            val unlocked = progression.unlockedAchievementIds.contains(ach.name)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (unlocked) Color(0xFFFFFBEB) else Color.White,
                border = BorderStroke(1.5.dp, if (unlocked) ArcadeGold else MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Icon(
                        imageVector = if (unlocked) Icons.Filled.CheckCircle else Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = if (unlocked) ArcadeMint else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ach.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = ArcadeNavy,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = ach.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (unlocked) ArcadeGold else ArcadeCream
                    ) {
                        Text(
                            text = "+★${ach.starsReward}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcadeNavy,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnlockableItemCard(
    title: String,
    subtitle: String,
    swatchA: Color,
    swatchB: Color,
    unlocked: Boolean,
    equipped: Boolean,
    requiredStars: Int,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (equipped) ArcadeNavy else Color.White,
        border = BorderStroke(
            width = if (equipped) 2.dp else 1.5.dp,
            color = if (equipped) ArcadeGold else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (unlocked) 1f else 0.72f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = unlocked, onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(swatchA)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(swatchB)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (equipped) Color.White else ArcadeNavy,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (equipped) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            UnlockStatusPill(unlocked = unlocked, equipped = equipped, requiredStars = requiredStars)
        }
    }
}

@Composable
private fun UnlockStatusPill(unlocked: Boolean, equipped: Boolean, requiredStars: Int) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = when {
            equipped -> ArcadeGold
            unlocked -> ArcadeMint
            else -> ArcadeCream
        }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            if (!unlocked) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Locked",
                    tint = ArcadeCoral,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = when {
                    equipped -> "EQUIPPED"
                    unlocked -> "UNLOCKED"
                    else -> "★$requiredStars"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (!unlocked) ArcadeCoral else ArcadeNavy,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TopScoreRowCard(rank: Int, item: PlayerScoreEntity) {
    val ballTheme = BallTheme.entries.firstOrNull { it.name == item.ballThemeName } ?: BallTheme.CORAL_SWIRL
    val medalColor = when (rank) {
        1 -> ArcadeGold
        2 -> Color(0xFFB0BEC5)
        3 -> Color(0xFFD98A4E)
        else -> ArcadeAqua.copy(alpha = 0.25f)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(
            width = if (rank == 1) 2.5.dp else 1.5.dp,
            color = if (rank == 1) ArcadeGold else MaterialTheme.colorScheme.outline
        ),
        shadowElevation = if (rank <= 3) 3.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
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
                Text(
                    text = item.playerName,
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeNavy
                )
                Text(
                    text = "${item.strikes} Strikes • ${item.spares} Spares${if (item.bumpersUsed) " • Bumpers" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = item.finalScore.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = ArcadeCoral,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun RecentMatchCard(match: MatchRecordEntity) {
    val dateLabel = remember(match.timestampMs) {
        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(match.timestampMs))
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = ArcadeGold,
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Text(
                        text = "${match.winnerName} Won!",
                        style = MaterialTheme.typography.titleMedium,
                        color = ArcadeNavy
                    )
                    Text(
                        text = "${match.playerCount}P Match • ${match.totalStrikes} Total Strikes • $dateLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = "${match.winnerScore}",
                style = MaterialTheme.typography.headlineSmall,
                color = ArcadeNavy,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
