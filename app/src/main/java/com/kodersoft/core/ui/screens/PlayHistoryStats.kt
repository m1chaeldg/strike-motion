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

internal sealed interface UnifiedHistoryItem {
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

internal val historyModeFilters: List<Pair<String?, String>> = listOf(
    null to "All Modes",
    GameMode.STANDARD.name to "Standard",
    GameMode.QUICK_5.name to "Quick 5",
    GameMode.SPECIAL.name to "Special",
    GameMode.KNOCKOUT.name to "Knockout",
    GameMode.CHALLENGE.name to "Challenge"
)

