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


@Composable
internal fun UnlocksAndAchievementsTab(
    progression: ProgressionSummary,
    wallet: WalletUiState,
    settings: AppSettings,
    onSelectLaneTheme: (LaneTheme) -> Unit,
    onSelectPinSetTheme: (PinSetTheme) -> Unit,
    onOpenProShop: () -> Unit,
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
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Your Star Bank",
                                style = MaterialTheme.typography.titleMedium,
                                color = ArcadeGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Unlock via Stars or fast-track with Strike Coins in the Pro Shop!",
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
                    Button(
                        onClick = onOpenProShop,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArcadeBerry,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("hof_open_pro_shop_button")
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Pro Shop & Mystery Gifts (${wallet.strikeCoins} Coins)")
                    }
                }
            }
        }

        item {
            Text(
                text = "Alley Lanes (Tap to Equip)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
        }
        items(LaneTheme.entries) { lane ->
            val unlocked = progression.totalStars >= lane.requiredStars ||
                wallet.ownedCosmeticIds.contains(CosmeticCatalog.laneCoinKey(lane))
            val equipped = settings.selectedLaneTheme == lane
            UnlockableItemCard(
                title = lane.displayName,
                subtitle = if (equipped) "Equipped on lane" else if (unlocked) "Tap to equip" else "â˜…${lane.requiredStars} stars or Pro Shop",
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
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
        }
        items(PinSetTheme.entries) { pinSet ->
            val unlocked = progression.totalStars >= pinSet.requiredStars ||
                wallet.ownedCosmeticIds.contains(CosmeticCatalog.pinCoinKey(pinSet))
            val equipped = settings.selectedPinSetTheme == pinSet
            UnlockableItemCard(
                title = pinSet.displayName,
                subtitle = if (equipped) "Equipped on alley" else if (unlocked) "Tap to equip" else "â˜…${pinSet.requiredStars} stars or Pro Shop",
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
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
        }
        items(BallTheme.entries.filter { it.requiredStars > 0 }) { ball ->
            val unlocked = progression.totalStars >= ball.requiredStars ||
                wallet.ownedCosmeticIds.contains(CosmeticCatalog.ballCoinKey(ball))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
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
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (unlocked) "Unlocked â€¢ Ready in Match Setup" else "Unlock at â˜…${ball.requiredStars} stars or Pro Shop",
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
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
        }
        items(AchievementId.entries) { ach ->
            val unlocked = progression.unlockedAchievementIds.contains(ach.name)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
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
                            color = MaterialTheme.colorScheme.onSurface,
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
                        color = if (unlocked) ArcadeGold else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "+â˜…${ach.starsReward}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (unlocked) ArcadeNavy else MaterialTheme.colorScheme.onSurface,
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
internal fun UnlockableItemCard(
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
        color = if (equipped) ArcadeNavy else MaterialTheme.colorScheme.surface,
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
                    color = if (equipped) Color.White else MaterialTheme.colorScheme.onSurface,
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
internal fun UnlockStatusPill(unlocked: Boolean, equipped: Boolean, requiredStars: Int) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = when {
            equipped -> ArcadeGold
            unlocked -> ArcadeMint
            else -> MaterialTheme.colorScheme.surfaceVariant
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
                    else -> "â˜…$requiredStars"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (!unlocked) ArcadeCoral else ArcadeNavy,
                fontWeight = FontWeight.Bold
            )
        }
    }
}


@Composable
internal fun OnlineLeaderboardTab(
    state: CloudUiState<List<LeaderboardEntry>>,
    selectedModeFilter: String?,
    currentUserId: String,
    onRetry: () -> Unit,
    onPlayNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (state) {
        is CloudUiState.Loading -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = modifier
                    .fillMaxWidth()
                    .padding(32.dp)
            ) {
                CircularProgressIndicator(color = ArcadeAqua)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Loading Global Rankings...",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
        is CloudUiState.Error -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = modifier
                    .fillMaxWidth()
                    .padding(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudOff,
                    contentDescription = null,
                    tint = ArcadeCoral,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Couldn't Reach Online Leaderboard",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = ArcadeAqua),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("hof_online_retry_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Retry")
                }
            }
        }
        is CloudUiState.Success -> {
            val filteredEntries = remember(state.data, selectedModeFilter) {
                if (selectedModeFilter == null) state.data
                else state.data.filter { it.gameMode == selectedModeFilter }
            }
            if (filteredEntries.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = modifier
                        .fillMaxWidth()
                        .padding(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Public,
                        contentDescription = null,
                        tint = ArcadeAqua,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (selectedModeFilter == null) "Claim #1 Worldwide!" else "No Global Scores in This Mode",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Finish any match while signed in and your personal best posts live to the global leaderboard.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    ArcadeActionButton(
                        text = "Bowl a Match",
                        icon = Icons.Filled.PlayArrow,
                        containerColor = ArcadeCoral,
                        rimColor = ArcadeCoralDark,
                        onClick = onPlayNow,
                        testTagName = "hof_online_empty_play_button",
                        modifier = Modifier.width(240.dp)
                    )
                }
            } else {
                val myRankIndex = filteredEntries.indexOfFirst { it.userId == currentUserId }
                val myBest = if (myRankIndex >= 0) filteredEntries[myRankIndex] else null

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = modifier.fillMaxWidth()
                ) {
                    if (myBest != null) {
                        item(key = "my_rank_banner") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ArcadeNavy,
                                border = BorderStroke(2.dp, ArcadeGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Public,
                                            contentDescription = null,
                                            tint = ArcadeAqua,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Your Global Rank: #${myRankIndex + 1}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = ArcadeGold,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = "${myBest.displayName} â€¢ ${modeBadgeLabel(myBest.gameMode, 10, myBest.specialLaneId)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.82f)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${myBest.highScore}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }

                    itemsIndexed(
                        items = filteredEntries,
                        key = { _, item -> item.id.ifBlank { "${item.userId}_${item.gameMode}" } }
                    ) { index, entry ->
                        OnlineLeaderboardRowCard(
                            rank = index + 1,
                            entry = entry,
                            isCurrentUser = entry.userId == currentUserId
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun OnlineLeaderboardRowCard(
    rank: Int,
    entry: LeaderboardEntry,
    isCurrentUser: Boolean
) {
    val ballTheme = BallTheme.entries.firstOrNull { it.name == entry.ballThemeName } ?: BallTheme.CORAL_SWIRL
    val titleName = CosmeticCatalog.byId(entry.titleId)?.name ?: "Bowler"
    val medalColor = when (rank) {
        1 -> ArcadeGold
        2 -> Color(0xFFB0BEC5)
        3 -> Color(0xFFD98A4E)
        else -> ArcadeAqua.copy(alpha = 0.25f)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isCurrentUser) ArcadeGold.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (rank == 1 || isCurrentUser) 2.5.dp else 1.5.dp,
            color = when {
                isCurrentUser -> ArcadeAqua
                rank == 1 -> ArcadeGold
                else -> MaterialTheme.colorScheme.outline
            }
        ),
        shadowElevation = if (rank <= 3) 3.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(medalColor)
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArcadeNavy,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            StylizedBowlerAvatar(
                loadout = entry.toBowlerLoadout(),
                mood = if (rank == 1) AvatarMood.CHEER else AvatarMood.NEUTRAL,
                size = 42.dp,
                ringColor = ballTheme.primaryColor
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    if (isCurrentUser) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ArcadeAqua
                        ) {
                            Text(
                                text = "YOU",
                                style = MaterialTheme.typography.labelSmall,
                                color = ArcadeNavy,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ArcadeAqua.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = modeBadgeLabel(entry.gameMode, 10, entry.specialLaneId),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "$titleName â€¢ ${entry.strikes}X â€¢ ${entry.spares}/${if (entry.bumpersUsed) " â€¢ Bumpers" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = entry.highScore.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = ArcadeCoral,
                    fontWeight = FontWeight.ExtraBold
                )
                BowlingBallBadge(theme = ballTheme, size = 18.dp)
            }
        }
    }
}
