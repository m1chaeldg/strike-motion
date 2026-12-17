package com.kodersoft.games.bowling

import com.kodersoft.core.data.BalloonMatchRecordEntity
import com.kodersoft.core.data.BladeOrchardMatchRecordEntity
import com.kodersoft.core.data.CareerStatsSummary
import com.kodersoft.core.data.CourtMatchRecordEntity
import com.kodersoft.core.data.JuglrMatchRecordEntity
import com.kodersoft.core.data.MatchRecordEntity
import com.kodersoft.core.data.SoccerMatchRecordEntity
import com.kodersoft.games.registry.DashboardPreferences
import com.kodersoft.games.registry.GameCatalog
import com.kodersoft.games.registry.GameDashboardItem
import com.kodersoft.games.registry.GameId
import com.kodersoft.games.registry.GameUsageRecord

/**
 * Pure builder for dashboard game cards, combining Room match histories with launch preferences.
 */
object DashboardGameBuilder {

    private val staticGames: List<Pair<GameId, String>> = listOf(
        GameId.BONK_BURROW to "Starter Pack",
        GameId.NET_GUARDIAN to "Goalkeeper",
        GameId.BARNYARD_BLITZ to "2P Party",
        GameId.REFLEX_LAB to "Reaction Drills",
        GameId.QUIVER_QUEST to "Archery",
        GameId.SKETCH_INVADERS to "Doodle Shooter",
        GameId.MAZE_CHOMPER to "Neon Maze",
        GameId.CLANK_BRAWLERS to "Bot Brawler",
        GameId.HOOP_STREAK to "Basketball",
        GameId.SLUGGER_DERBY to "Home Run Derby",
        GameId.SKY_GLIDER to "Aerial Racing",
        GameId.POSE_MIMIC to "Pose Party",
        GameId.FLAME_HOP to "Jump Survival",
        GameId.FOUR_IN_A_ROW to "Tabletop Toss",
        GameId.CHOMP_FRENZY to "Marble Pit",
        GameId.JUMP_TRIVIA to "Trivia Show",
        GameId.SWIPE_2048 to "Number Puzzle",
        GameId.CONSTELLATION_MATCH to "Star Puzzle",
        GameId.SKY_ALPHABET to "Letter Hunt",
        GameId.PUDDLE_HOPPER to "Splash & Pop"
    )

    fun build(
        prefs: DashboardPreferences,
        bowlingList: List<MatchRecordEntity>,
        courtList: List<CourtMatchRecordEntity>,
        soccerList: List<SoccerMatchRecordEntity>,
        balloonList: List<BalloonMatchRecordEntity>,
        juglrList: List<JuglrMatchRecordEntity>,
        stats: CareerStatsSummary,
        bladeOrchardList: List<BladeOrchardMatchRecordEntity>
    ): List<GameDashboardItem> {
        val usageMap = mutableMapOf(
            GameId.BOWLING to GameUsageRecord(
                playCount = maxOf(bowlingList.size, prefs.launchCounts[GameId.BOWLING] ?: 0),
                lastPlayedMs = maxOf(
                    bowlingList.firstOrNull()?.timestampMs ?: 0L,
                    prefs.lastLaunchMs[GameId.BOWLING] ?: 0L
                ),
                highlightStat = if (stats.highScore > 0) "Best ${stats.highScore}" else "10-Frame Classic"
            ),
            GameId.COURT to GameUsageRecord(
                playCount = maxOf(courtList.size, prefs.launchCounts[GameId.COURT] ?: 0),
                lastPlayedMs = maxOf(
                    courtList.firstOrNull()?.timestampMs ?: 0L,
                    prefs.lastLaunchMs[GameId.COURT] ?: 0L
                ),
                highlightStat = courtList.maxOfOrNull { it.bestRally }
                    ?.takeIf { it > 0 }?.let { "Best Rally $it" } ?: "Tennis & Badminton"
            ),
            GameId.SOCCER to GameUsageRecord(
                playCount = maxOf(soccerList.size, prefs.launchCounts[GameId.SOCCER] ?: 0),
                lastPlayedMs = maxOf(
                    soccerList.firstOrNull()?.timestampMs ?: 0L,
                    prefs.lastLaunchMs[GameId.SOCCER] ?: 0L
                ),
                highlightStat = soccerList.sumOf { it.goalsScored }
                    .takeIf { it > 0 }?.let { "$it Goals" } ?: "Penalty Shootout"
            ),
            GameId.BALLOON to GameUsageRecord(
                playCount = maxOf(balloonList.size, prefs.launchCounts[GameId.BALLOON] ?: 0),
                lastPlayedMs = maxOf(
                    balloonList.firstOrNull()?.timestampMs ?: 0L,
                    prefs.lastLaunchMs[GameId.BALLOON] ?: 0L
                ),
                highlightStat = balloonList.maxOfOrNull { it.topScore }
                    ?.takeIf { it > 0 }?.let { "High $it pts" } ?: "Party Reflex"
            ),
            GameId.JUGLR to GameUsageRecord(
                playCount = maxOf(juglrList.size, prefs.launchCounts[GameId.JUGLR] ?: 0),
                lastPlayedMs = maxOf(
                    juglrList.firstOrNull()?.timestampMs ?: 0L,
                    prefs.lastLaunchMs[GameId.JUGLR] ?: 0L
                ),
                highlightStat = juglrList.maxOfOrNull { it.topScore }
                    ?.takeIf { it > 0 }?.let { "High $it pts" } ?: "Body Physics"
            ),
            GameId.BLADE_ORCHARD to GameUsageRecord(
                playCount = maxOf(bladeOrchardList.size, prefs.launchCounts[GameId.BLADE_ORCHARD] ?: 0),
                lastPlayedMs = maxOf(
                    bladeOrchardList.firstOrNull()?.timestampMs ?: 0L,
                    prefs.lastLaunchMs[GameId.BLADE_ORCHARD] ?: 0L
                ),
                highlightStat = bladeOrchardList.maxOfOrNull { maxOf(it.p1Score, it.p2Score) }
                    ?.takeIf { it > 0 }?.let { "Best $it pts" } ?: "Action Slicer"
            )
        )

        staticGames.forEach { (gameId, defaultStat) ->
            usageMap[gameId] = GameUsageRecord(
                playCount = prefs.launchCounts[gameId] ?: 0,
                lastPlayedMs = prefs.lastLaunchMs[gameId] ?: 0L,
                highlightStat = defaultStat
            )
        }

        return GameCatalog.buildSortedItems(usageMap, prefs.sortMode)
    }
}
