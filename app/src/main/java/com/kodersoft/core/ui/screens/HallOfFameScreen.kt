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

