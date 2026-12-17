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
fun PlayHistoryScreen(
    recentMatches: List<MatchRecordEntity>,
    allPlayerScores: List<PlayerScoreEntity>,
    courtMatches: List<CourtMatchRecordEntity>,
    soccerMatches: List<SoccerMatchRecordEntity> = emptyList(),
    balloonMatches: List<BalloonMatchRecordEntity> = emptyList(),
    juglrMatches: List<JuglrMatchRecordEntity> = emptyList(),
    savedProfiles: List<BowlerProfileEntity> = emptyList(),
    selectedScorecard: MatchScorecardDetail? = null,
    onOpenMatchScorecard: (Long) -> Unit,
    onDismissScorecard: () -> Unit,
    onShareScorecard: (MatchScorecardDetail) -> Unit,
    onBack: () -> Unit,
    onPlayBowling: () -> Unit,
    onPlayCourt: () -> Unit,
    onPlaySoccer: () -> Unit = {},
    onPlayBalloon: () -> Unit = {},
    onPlayJuglr: () -> Unit = {},
    onPlayAirSlash: () -> Unit = {},
    onClearHistory: () -> Unit
) {
    var selectedSportTab by remember { mutableIntStateOf(0) } // 0=All, 1=Bowling, 2=Court, 3=Soccer, 4=Balloons, 5=Juglr
    var selectedModeFilter by remember { mutableStateOf<String?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    val scoresByMatchId = remember(allPlayerScores) {
        allPlayerScores.groupBy { it.matchId }
            .mapValues { (_, list) -> list.sortedByDescending { it.finalScore } }
    }

    val filteredBowlingMatches = remember(recentMatches, selectedModeFilter) {
        if (selectedModeFilter == null) recentMatches
        else recentMatches.filter { it.gameMode == selectedModeFilter }
    }

    val bowlingStats = remember(filteredBowlingMatches, scoresByMatchId) {
        PlayHistoryStatsCalculator.computeBowlingStats(filteredBowlingMatches, scoresByMatchId)
    }

    val courtStats = remember(courtMatches) {
        PlayHistoryStatsCalculator.computeCourtStats(courtMatches)
    }

    val soccerStats = remember(soccerMatches) {
        PlayHistoryStatsCalculator.computeSoccerStats(soccerMatches)
    }

    val balloonStats = remember(balloonMatches) {
        PlayHistoryStatsCalculator.computeBalloonStats(balloonMatches)
    }

    val juglrStats = remember(juglrMatches) {
        PlayHistoryStatsCalculator.computeJuglrStats(juglrMatches)
    }

    val feedItems = remember(selectedSportTab, filteredBowlingMatches, scoresByMatchId, courtMatches, soccerMatches, balloonMatches, juglrMatches) {
        val bowlingItems = if (selectedSportTab == 0 || selectedSportTab == 1) {
            filteredBowlingMatches.map { m ->
                UnifiedHistoryItem.Bowling(m, scoresByMatchId[m.id].orEmpty())
            }
        } else emptyList()
        val courtItems = if (selectedSportTab == 0 || selectedSportTab == 2) {
            courtMatches.map { UnifiedHistoryItem.Court(it) }
        } else emptyList()
        val soccerItems = if (selectedSportTab == 0 || selectedSportTab == 3) {
            soccerMatches.map { UnifiedHistoryItem.Soccer(it) }
        } else emptyList()
        val balloonItems = if (selectedSportTab == 0 || selectedSportTab == 4) {
            balloonMatches.map { UnifiedHistoryItem.Balloon(it) }
        } else emptyList()
        val juglrItems = if (selectedSportTab == 0 || selectedSportTab == 5) {
            juglrMatches.map { UnifiedHistoryItem.Juglr(it) }
        } else emptyList()
        (bowlingItems + courtItems + soccerItems + balloonItems + juglrItems).sortedByDescending { it.timestampMs }
    }

    val hasAnyRecords = recentMatches.isNotEmpty() ||
        courtMatches.isNotEmpty() ||
        soccerMatches.isNotEmpty() ||
        balloonMatches.isNotEmpty() ||
        juglrMatches.isNotEmpty()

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
        // Top Header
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
                            .testTag("history_back_button")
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
                        text = stringResource(R.string.play_history_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.play_history_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (hasAnyRecords) {
                IconButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("history_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Clear play history",
                        tint = ArcadeCoral
                    )
                }
            }
        }

        // Sport Tabs
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            listOf(
                "All (${recentMatches.size + courtMatches.size + soccerMatches.size + balloonMatches.size + juglrMatches.size})",
                "Bowling (${recentMatches.size})",
                "Court (${courtMatches.size})",
                "Soccer (${soccerMatches.size})",
                "Balloons (${balloonMatches.size})",
                "Juglr (${juglrMatches.size})"
            ).forEachIndexed { idx, label ->
                val active = selectedSportTab == idx
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) ArcadeNavy else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, if (active) ArcadeGold else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .widthIn(min = 96.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedSportTab = idx }
                        .testTag("history_sport_tab_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Mode Filter Row for Bowling
        if (selectedSportTab == 0 || selectedSportTab == 1) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                historyModeFilters.forEach { (modeKey, label) ->
                    val selected = selectedModeFilter == modeKey
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) ArcadeCoral else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (selected) ArcadeCoral else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedModeFilter = modeKey }
                            .testTag("history_mode_filter_${modeKey ?: "ALL"}")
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

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
            ) {
                if ((selectedSportTab == 0 || selectedSportTab == 1) && filteredBowlingMatches.isNotEmpty()) {
                    item(key = "bowling_stats_overview") {
                        BowlingStatsOverviewCard(
                            stats = bowlingStats,
                            modeLabel = historyModeFilters.firstOrNull { it.first == selectedModeFilter }?.second ?: "All Modes"
                        )
                    }
                }

                if ((selectedSportTab == 0 || selectedSportTab == 2) && courtMatches.isNotEmpty()) {
                    item(key = "court_stats_overview") {
                        CourtStatsOverviewCard(stats = courtStats)
                    }
                }

                if ((selectedSportTab == 0 || selectedSportTab == 3) && soccerMatches.isNotEmpty()) {
                    item(key = "soccer_stats_overview") {
                        SoccerStatsOverviewCard(stats = soccerStats)
                    }
                }

                if ((selectedSportTab == 0 || selectedSportTab == 4) && balloonMatches.isNotEmpty()) {
                    item(key = "balloon_stats_overview") {
                        BalloonStatsOverviewCard(stats = balloonStats)
                    }
                }

                if ((selectedSportTab == 0 || selectedSportTab == 5) && juglrMatches.isNotEmpty()) {
                    item(key = "juglr_stats_overview") {
                        JuglrStatsOverviewCard(stats = juglrStats)
                    }
                }

                val activeProfiles = savedProfiles.filter { it.matchesPlayed > 0 }
                if ((selectedSportTab == 0 || selectedSportTab == 1) && activeProfiles.isNotEmpty()) {
                    item(key = "bowler_career_breakdown") {
                        BowlerCareerBreakdownStrip(profiles = activeProfiles)
                    }
                }

                if (feedItems.isEmpty()) {
                    item(key = "empty_history") {
                        PlayHistoryEmptyState(
                            hasModeFilter = selectedModeFilter != null && (selectedSportTab == 0 || selectedSportTab == 1),
                            onResetFilter = { selectedModeFilter = null },
                            onPlayBowling = onPlayBowling,
                            onPlayCourt = onPlayCourt,
                            onPlaySoccer = onPlaySoccer,
                            onPlayBalloon = onPlayBalloon,
                            onPlayJuglr = onPlayJuglr
                        )
                    }
                } else {
                    item(key = "feed_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Match History (${feedItems.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.play_history_retention_note),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("history_retention_note")
                            )
                        }
                    }

                    items(feedItems, key = { it.key }) { item ->
                        when (item) {
                            is UnifiedHistoryItem.Bowling -> {
                                BowlingHistoryMatchCard(
                                    match = item.match,
                                    participants = item.participants,
                                    onClick = { onOpenMatchScorecard(item.match.id) }
                                )
                            }
                            is UnifiedHistoryItem.Court -> {
                                CourtHistoryMatchCard(match = item.match)
                            }
                            is UnifiedHistoryItem.Soccer -> {
                                SoccerHistoryMatchCard(match = item.match)
                            }
                            is UnifiedHistoryItem.Balloon -> {
                                BalloonHistoryMatchCard(match = item.match)
                            }
                            is UnifiedHistoryItem.Juglr -> {
                                JuglrHistoryMatchCard(match = item.match)
                            }
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(14.dp))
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
            title = { Text("Clear Play History?") },
            text = {
                Text("This clears your bowling, court, and soccer match history on this device. Earned Stars, Strike Coins, and unlocked gear remain safe.")
            },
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

