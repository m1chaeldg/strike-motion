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

data class BowlingHistoryStats(
    val matchesPlayed: Int = 0,
    val wins: Int = 0,
    val bestScore: Int = 0,
    val averageScore: Int = 0,
    val totalStrikes: Int = 0,
    val totalSpares: Int = 0,
    val markRatePercent: Int = 0
)

data class CourtHistoryStats(
    val matchesPlayed: Int = 0,
    val wins: Int = 0,
    val winRatePercent: Int = 0,
    val totalWinners: Int = 0,
    val totalAces: Int = 0,
    val totalSmashes: Int = 0,
    val bestRally: Int = 0
)

data class SoccerHistoryStats(
    val matchesPlayed: Int = 0,
    val wins: Int = 0,
    val winRatePercent: Int = 0,
    val totalGoals: Int = 0,
    val topBinGoals: Int = 0,
    val powerGoals: Int = 0,
    val bestStreak: Int = 0
)

data class BalloonHistoryStats(
    val matchesPlayed: Int = 0,
    val wins: Int = 0,
    val highScore: Int = 0,
    val totalPopped: Int = 0,
    val totalGolden: Int = 0,
    val bestCombo: Int = 0
)

data class JuglrHistoryStats(
    val matchesPlayed: Int = 0,
    val wins: Int = 0,
    val highScore: Int = 0,
    val totalBounces: Int = 0,
    val totalFlowBonuses: Int = 0,
    val bestCombo: Int = 0
)

object PlayHistoryStatsCalculator {
    fun computeBowlingStats(
        matches: List<MatchRecordEntity>,
        scoresByMatchId: Map<Long, List<PlayerScoreEntity>>
    ): BowlingHistoryStats {
        if (matches.isEmpty()) return BowlingHistoryStats()
        val relevantScores = matches.flatMap { scoresByMatchId[it.id].orEmpty() }
        val humanScores = relevantScores.filter { !it.isAi }.ifEmpty { relevantScores }

        val bestScore = humanScores.maxOfOrNull { it.finalScore }
            ?: matches.maxOfOrNull { it.winnerScore }
            ?: 0
        val avgScore = if (humanScores.isNotEmpty()) {
            humanScores.sumOf { it.finalScore } / humanScores.size
        } else {
            matches.sumOf { it.winnerScore } / matches.size
        }
        val totalStrikes = humanScores.sumOf { it.strikes }
            .takeIf { humanScores.isNotEmpty() }
            ?: matches.sumOf { it.totalStrikes }
        val totalSpares = humanScores.sumOf { it.spares }
        val totalFrames = humanScores.sumOf { it.frameCount.coerceAtLeast(1) }
        val markRate = if (totalFrames > 0) {
            (((totalStrikes + totalSpares) * 100f) / totalFrames).toInt().coerceIn(0, 100)
        } else 0

        val wins = matches.count { match ->
            val participants = scoresByMatchId[match.id].orEmpty()
            if (participants.isEmpty()) {
                true
            } else {
                val humans = participants.filter { !it.isAi }
                if (participants.size > 1) {
                    humans.any { it.playerName == match.winnerName || it.finalScore == match.winnerScore }
                } else {
                    humans.any { it.finalScore >= 120 }
                }
            }
        }

        return BowlingHistoryStats(
            matchesPlayed = matches.size,
            wins = wins,
            bestScore = bestScore,
            averageScore = avgScore,
            totalStrikes = totalStrikes,
            totalSpares = totalSpares,
            markRatePercent = markRate
        )
    }

    fun computeCourtStats(matches: List<CourtMatchRecordEntity>): CourtHistoryStats {
        if (matches.isEmpty()) return CourtHistoryStats()
        val wins = matches.count { it.playerWon }
        return CourtHistoryStats(
            matchesPlayed = matches.size,
            wins = wins,
            winRatePercent = ((wins * 100f) / matches.size).toInt().coerceIn(0, 100),
            totalWinners = matches.sumOf { it.winnersCount },
            totalAces = matches.sumOf { it.acesCount },
            totalSmashes = matches.sumOf { it.smashesCount },
            bestRally = matches.maxOfOrNull { it.bestRally } ?: 0
        )
    }

    fun computeSoccerStats(matches: List<SoccerMatchRecordEntity>): SoccerHistoryStats {
        if (matches.isEmpty()) return SoccerHistoryStats()
        val wins = matches.count { it.playerWon }
        return SoccerHistoryStats(
            matchesPlayed = matches.size,
            wins = wins,
            winRatePercent = ((wins * 100f) / matches.size).toInt().coerceIn(0, 100),
            totalGoals = matches.sumOf { it.goalsScored },
            topBinGoals = matches.sumOf { it.topBinGoals },
            powerGoals = matches.sumOf { it.powerGoals },
            bestStreak = matches.maxOfOrNull { it.bestStreak } ?: 0
        )
    }

    fun computeBalloonStats(matches: List<BalloonMatchRecordEntity>): BalloonHistoryStats {
        if (matches.isEmpty()) return BalloonHistoryStats()
        return BalloonHistoryStats(
            matchesPlayed = matches.size,
            wins = matches.count { it.playerWon },
            highScore = matches.maxOfOrNull { it.topScore } ?: 0,
            totalPopped = matches.sumOf { it.balloonsPopped },
            totalGolden = matches.sumOf { it.goldenPopped },
            bestCombo = matches.maxOfOrNull { it.bestCombo } ?: 0
        )
    }

    fun computeJuglrStats(matches: List<JuglrMatchRecordEntity>): JuglrHistoryStats {
        if (matches.isEmpty()) return JuglrHistoryStats()
        return JuglrHistoryStats(
            matchesPlayed = matches.size,
            wins = matches.count { it.playerWon },
            highScore = matches.maxOfOrNull { it.topScore } ?: 0,
            totalBounces = matches.sumOf { it.totalBounces },
            totalFlowBonuses = matches.sumOf { it.flowBonuses },
            bestCombo = matches.maxOfOrNull { it.bestCombo } ?: 0
        )
    }
}

private sealed interface UnifiedHistoryItem {
    val timestampMs: Long
    val key: String

    data class Bowling(
        val match: MatchRecordEntity,
        val participants: List<PlayerScoreEntity>
    ) : UnifiedHistoryItem {
        override val timestampMs: Long get() = match.timestampMs
        override val key: String get() = "bowl_${match.id}"
    }

    data class Court(
        val match: CourtMatchRecordEntity
    ) : UnifiedHistoryItem {
        override val timestampMs: Long get() = match.timestampMs
        override val key: String get() = "court_${match.id}"
    }

    data class Soccer(
        val match: SoccerMatchRecordEntity
    ) : UnifiedHistoryItem {
        override val timestampMs: Long get() = match.timestampMs
        override val key: String get() = "soccer_${match.id}"
    }

    data class Balloon(
        val match: BalloonMatchRecordEntity
    ) : UnifiedHistoryItem {
        override val timestampMs: Long get() = match.timestampMs
        override val key: String get() = "balloon_${match.id}"
    }

    data class Juglr(
        val match: JuglrMatchRecordEntity
    ) : UnifiedHistoryItem {
        override val timestampMs: Long get() = match.timestampMs
        override val key: String get() = "juglr_${match.id}"
    }
}

private val historyModeFilters: List<Pair<String?, String>> = listOf(
    null to "All Modes",
    GameMode.STANDARD.name to "Standard",
    GameMode.QUICK_5.name to "Quick 5",
    GameMode.SPECIAL.name to "Special",
    GameMode.KNOCKOUT.name to "Knockout",
    GameMode.CHALLENGE.name to "Challenge"
)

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

@Composable
private fun BowlingStatsOverviewCard(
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
private fun CourtStatsOverviewCard(stats: CourtHistoryStats) {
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
private fun SoccerStatsOverviewCard(stats: SoccerHistoryStats) {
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
private fun OverviewStatTile(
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
private fun BowlerCareerBreakdownStrip(profiles: List<BowlerProfileEntity>) {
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
                                    text = "${stats.matchesPlayed}G • ${stats.wins}W",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcadeAqua
                                )
                            }
                        }
                        Text(
                            text = "Best ${stats.highScore} • Avg ${stats.averageScore}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${stats.totalStrikes} Strikes • ${stats.totalSpares} Spares",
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
private fun BowlingHistoryMatchCard(
    match: MatchRecordEntity,
    participants: List<PlayerScoreEntity>,
    onClick: () -> Unit
) {
    val dateLabel = remember(match.timestampMs) {
        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(match.timestampMs))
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
                                text = if (match.playerCount > 1) "${match.winnerName} Won" else "${match.winnerName} • Solo",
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
                    text = participants.joinToString("  •  ") { p ->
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
private fun CourtHistoryMatchCard(match: CourtMatchRecordEntity) {
    val dateLabel = remember(match.timestampMs) {
        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(match.timestampMs))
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
                            text = "${match.player1Name} vs ${match.opponentLabel} • $dateLabel",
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
private fun SoccerHistoryMatchCard(match: SoccerMatchRecordEntity) {
    val dateLabel = remember(match.timestampMs) {
        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(match.timestampMs))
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
                            text = "${match.player1Name} vs ${match.opponentLabel} • $dateLabel",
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

@Composable
private fun BalloonStatsOverviewCard(stats: BalloonHistoryStats) {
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
private fun BalloonHistoryMatchCard(match: BalloonMatchRecordEntity) {
    val dateLabel = remember(match.timestampMs) {
        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(match.timestampMs))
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
                            text = "Winner: ${match.winnerName} • $dateLabel",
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
private fun MiniStatChip(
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
private fun JuglrStatsOverviewCard(stats: JuglrHistoryStats) {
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
private fun JuglrHistoryMatchCard(match: JuglrMatchRecordEntity) {
    val dateLabel = remember(match.timestampMs) {
        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(match.timestampMs))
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
                            text = "Winner: ${match.winnerName} • $dateLabel",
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
private fun PlayHistoryEmptyState(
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
