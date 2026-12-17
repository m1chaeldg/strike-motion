package com.kodersoft.games.bowling

import com.kodersoft.core.data.BalloonMatchRecordEntity
import com.kodersoft.core.data.BladeOrchardMatchRecordEntity
import com.kodersoft.core.data.CareerStatsSummary
import com.kodersoft.core.data.CourtMatchRecordEntity
import com.kodersoft.core.data.JuglrMatchRecordEntity
import com.kodersoft.core.data.MatchRecordEntity
import com.kodersoft.core.data.SoccerMatchRecordEntity
import com.kodersoft.games.registry.DashboardPreferences
import com.kodersoft.games.registry.GameId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardGameBuilderTest {

    @Test
    fun build_computesHighlightStatsFromHistoryAndPreferences() {
        val prefs = DashboardPreferences(
            launchCounts = mapOf(GameId.BOWLING to 5, GameId.HOOP_STREAK to 2),
            lastLaunchMs = mapOf(GameId.BOWLING to 1_000L)
        )
        val items = DashboardGameBuilder.build(
            prefs = prefs,
            bowlingList = listOf(
                MatchRecordEntity(
                    id = 1,
                    timestampMs = 500L,
                    playerCount = 1,
                    winnerName = "P1",
                    winnerScore = 180,
                    totalStrikes = 4
                )
            ),
            courtList = emptyList<CourtMatchRecordEntity>(),
            soccerList = emptyList<SoccerMatchRecordEntity>(),
            balloonList = emptyList<BalloonMatchRecordEntity>(),
            juglrList = emptyList<JuglrMatchRecordEntity>(),
            stats = CareerStatsSummary(highScore = 212, totalMatches = 5, totalStrikes = 12),
            bladeOrchardList = emptyList<BladeOrchardMatchRecordEntity>()
        )

        val bowling = items.first { it.entry.id == GameId.BOWLING }
        assertEquals(5, bowling.playCount)
        assertEquals(1_000L, bowling.lastPlayedMs)
        assertEquals("Best 212", bowling.highlightStat)
        assertTrue(items.any { it.entry.id == GameId.HOOP_STREAK && it.playCount == 2 })
    }
}
