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
fun HallOfFameScreen(
    topScores: List<PlayerScoreEntity>,
    recentMatches: List<MatchRecordEntity>,
    savedProfiles: List<BowlerProfileEntity> = emptyList(),
    selectedScorecard: MatchScorecardDetail? = null,
    progression: ProgressionSummary,
    wallet: WalletUiState = WalletUiState(),
    settings: AppSettings,
    globalLeaderboardState: CloudUiState<List<LeaderboardEntry>> = CloudUiState.Loading,
    currentUserId: String = "",
    onRetryGlobalLeaderboard: () -> Unit = {},
    onSelectLaneTheme: (LaneTheme) -> Unit,
    onSelectPinSetTheme: (PinSetTheme) -> Unit,
    onOpenProShop: () -> Unit = {},
    onOpenMatchScorecard: (Long) -> Unit = {},
    onDismissScorecard: () -> Unit = {},
    onShareScorecard: (MatchScorecardDetail) -> Unit = {},
    onBack: () -> Unit,
    onPlayNow: () -> Unit,
    onClearHistory: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedModeFilter by remember { mutableStateOf<String?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    val filteredTopScores = remember(topScores, selectedModeFilter) {
        if (selectedModeFilter == null) topScores
        else topScores.filter { it.gameMode == selectedModeFilter }
    }
    val filteredMatches = remember(recentMatches, selectedModeFilter) {
        if (selectedModeFilter == null) recentMatches
        else recentMatches.filter { it.gameMode == selectedModeFilter }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surfaceVariant)
                )
            )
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
                    color = MaterialTheme.colorScheme.surface,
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
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.hall_of_fame_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Online Rankings, Records & Unlocks",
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
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            listOf("Online", "Local", "Matches", "Unlocks").forEachIndexed { idx, label ->
                val active = selectedTab == idx
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) ArcadeNavy else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, if (active) ArcadeGold else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedTab = idx }
                        .testTag("hof_tab_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (selectedTab != 3) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
            ) {
                modeFilterOptions.forEach { (modeKey, label) ->
                    val selected = selectedModeFilter == modeKey
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) ArcadeCoral else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) ArcadeCoral else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedModeFilter = modeKey }
                            .testTag("hof_mode_filter_${modeKey ?: "ALL"}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (selectedTab == 0) {
            OnlineLeaderboardTab(
                state = globalLeaderboardState,
                selectedModeFilter = selectedModeFilter,
                currentUserId = currentUserId,
                onRetry = onRetryGlobalLeaderboard,
                onPlayNow = onPlayNow,
                modifier = Modifier.weight(1f)
            )
        } else if (selectedTab == 3) {
            UnlocksAndAchievementsTab(
                progression = progression,
                wallet = wallet,
                settings = settings,
                onSelectLaneTheme = onSelectLaneTheme,
                onSelectPinSetTheme = onSelectPinSetTheme,
                onOpenProShop = onOpenProShop,
                modifier = Modifier.weight(1f)
            )
        } else {
            val isEmpty = if (selectedTab == 1) filteredTopScores.isEmpty() else filteredMatches.isEmpty()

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
                        border = BorderStroke(3.dp, MaterialTheme.colorScheme.surface),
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
                        text = if (selectedModeFilter == null) "No Alley Records Yet!" else "No Records For This Mode",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Finish a match to earn Strike Coins, Stars, and Mystery Gifts, and claim the top spot.",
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
                    if (selectedTab == 1) {
                        val activeProfiles = savedProfiles.filter { it.matchesPlayed > 0 }
                        if (activeProfiles.isNotEmpty()) {
                            item(key = "saved_bowlers_strip") {
                                SavedBowlersCareerStrip(profiles = activeProfiles)
                            }
                        }
                        itemsIndexed(filteredTopScores, key = { _, item -> item.id }) { index, score ->
                            TopScoreRowCard(
                                rank = index + 1,
                                item = score,
                                onClick = { onOpenMatchScorecard(score.matchId) }
                            )
                        }
                    } else {
                        itemsIndexed(filteredMatches, key = { _, item -> item.id }) { _, match ->
                            RecentMatchCard(
                                match = match,
                                onClick = { onOpenMatchScorecard(match.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (selectedScorecard != null) {
        ScorecardDetailDialog(
            scorecard = selectedScorecard,
            onDismiss = onDismissScorecard,
            onShare = onShareScorecard
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Reset Hall of Fame?") },
            text = { Text("This clears match history and leaderboards on this device. Your earned Stars, Strike Coins, and unlocked cosmetics remain safe.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    }
                ) {
                    Text("Clear History", color = ArcadeCoral, fontWeight = FontWeight.Bold)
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
                subtitle = if (equipped) "Equipped on lane" else if (unlocked) "Tap to equip" else "★${lane.requiredStars} stars or Pro Shop",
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
                subtitle = if (equipped) "Equipped on alley" else if (unlocked) "Tap to equip" else "★${pinSet.requiredStars} stars or Pro Shop",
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
                            text = if (unlocked) "Unlocked • Ready in Match Setup" else "Unlock at ★${ball.requiredStars} stars or Pro Shop",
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
                            text = "+★${ach.starsReward}",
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
private fun UnlockStatusPill(unlocked: Boolean, equipped: Boolean, requiredStars: Int) {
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
                    else -> "★$requiredStars"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (!unlocked) ArcadeCoral else ArcadeNavy,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun modeBadgeLabel(modeName: String, frameCount: Int, specialLaneId: String = ""): String {
    return when (modeName) {
        GameMode.QUICK_5.name -> "Quick 5"
        GameMode.SPECIAL.name -> if (specialLaneId.isNotBlank()) "Special $specialLaneId" else "Special"
        GameMode.KNOCKOUT.name -> "Knockout"
        GameMode.CHALLENGE.name -> "Challenge"
        else -> if (frameCount == 5) "Quick 5" else "Standard"
    }
}

@Composable
private fun SavedBowlersCareerStrip(profiles: List<BowlerProfileEntity>) {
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
                                    text = "${stats.matchesPlayed}G • ${stats.wins}W",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcadeAqua
                                )
                            }
                        }
                        Text(
                            text = "Best ${stats.highScore} • Avg ${stats.averageScore} • ${stats.totalStrikes}X",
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
private fun TopScoreRowCard(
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
                    text = "${item.strikes} Strikes • ${item.spares} Spares${if (item.bumpersUsed) " • Bumpers" else ""} • Tap scorecard",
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
private fun RecentMatchCard(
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
                        text = "${match.playerCount}P Match • ${match.totalStrikes} Strikes • $dateLabel",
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

@Composable
private fun OnlineLeaderboardTab(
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
                                                text = "${myBest.displayName} • ${modeBadgeLabel(myBest.gameMode, 10, myBest.specialLaneId)}",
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
private fun OnlineLeaderboardRowCard(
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
                    text = "$titleName • ${entry.strikes}X • ${entry.spares}/${if (entry.bumpersUsed) " • Bumpers" else ""}",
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
