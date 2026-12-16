package com.kodersoft

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.kodersoft.core.data.BowlingDatabase
import com.kodersoft.core.data.CourtMatchRecordEntity
import com.kodersoft.core.data.MatchRecordEntity
import com.kodersoft.core.data.PlayerScoreEntity
import com.kodersoft.core.data.ScoreRepository
import com.kodersoft.core.model.BallTheme
import com.kodersoft.core.model.FrameScore
import com.kodersoft.core.model.GameMode
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.MatchConfig
import com.kodersoft.core.model.PlayerMatchState
import com.kodersoft.core.ui.screens.PlayHistoryStatsCalculator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlayHistoryTest {

    @Test
    fun `bowling stats calculator computes averages wins and mark rate accurately`() {
        val matches = listOf(
            MatchRecordEntity(
                id = 1L,
                timestampMs = 1000L,
                playerCount = 2,
                winnerName = "Alex",
                winnerScore = 210,
                totalStrikes = 9,
                gameMode = GameMode.STANDARD.name,
                frameCount = 10
            ),
            MatchRecordEntity(
                id = 2L,
                timestampMs = 2000L,
                playerCount = 1,
                winnerName = "Alex",
                winnerScore = 150,
                totalStrikes = 3,
                gameMode = GameMode.STANDARD.name,
                frameCount = 10
            )
        )
        val scoresByMatchId = mapOf(
            1L to listOf(
                PlayerScoreEntity(
                    id = 1L,
                    matchId = 1L,
                    playerName = "Alex",
                    ballThemeName = BallTheme.CORAL_SWIRL.name,
                    finalScore = 210,
                    strikes = 6,
                    spares = 2,
                    bumpersUsed = false,
                    frameCount = 10,
                    isAi = false
                ),
                PlayerScoreEntity(
                    id = 2L,
                    matchId = 1L,
                    playerName = "CPU Bot",
                    ballThemeName = BallTheme.AQUA_WAVE.name,
                    finalScore = 165,
                    strikes = 3,
                    spares = 2,
                    bumpersUsed = false,
                    frameCount = 10,
                    isAi = true
                )
            ),
            2L to listOf(
                PlayerScoreEntity(
                    id = 3L,
                    matchId = 2L,
                    playerName = "Alex",
                    ballThemeName = BallTheme.CORAL_SWIRL.name,
                    finalScore = 150,
                    strikes = 3,
                    spares = 4,
                    bumpersUsed = false,
                    frameCount = 10,
                    isAi = false
                )
            )
        )

        val stats = PlayHistoryStatsCalculator.computeBowlingStats(matches, scoresByMatchId)
        assertEquals(2, stats.matchesPlayed)
        assertEquals(2, stats.wins)
        assertEquals(210, stats.bestScore)
        assertEquals(180, stats.averageScore)
        assertEquals(9, stats.totalStrikes)
        assertEquals(6, stats.totalSpares)
        assertEquals(75, stats.markRatePercent) // (9 + 6) / 20 frames = 75%
    }

    @Test
    fun `court stats calculator aggregates wins rallies and shots`() {
        val courtMatches = listOf(
            CourtMatchRecordEntity(
                id = 1L,
                sportName = "TENNIS",
                playModeLabel = "1v1 Singles",
                difficultyName = "NORMAL",
                player1Name = "Alex",
                opponentLabel = "AI Rival",
                playerWon = true,
                scoreSummary = "2 - 0 Games",
                playerScoreValue = 2,
                opponentScoreValue = 0,
                winnersCount = 8,
                acesCount = 2,
                smashesCount = 3,
                bestRally = 11
            ),
            CourtMatchRecordEntity(
                id = 2L,
                sportName = "BADMINTON",
                playModeLabel = "2v2 Doubles",
                difficultyName = "HARD",
                player1Name = "Alex",
                opponentLabel = "AI Rivals",
                playerWon = false,
                scoreSummary = "9 - 11 Pts",
                playerScoreValue = 9,
                opponentScoreValue = 11,
                winnersCount = 5,
                acesCount = 1,
                smashesCount = 4,
                bestRally = 15
            )
        )

        val stats = PlayHistoryStatsCalculator.computeCourtStats(courtMatches)
        assertEquals(2, stats.matchesPlayed)
        assertEquals(1, stats.wins)
        assertEquals(50, stats.winRatePercent)
        assertEquals(13, stats.totalWinners)
        assertEquals(3, stats.totalAces)
        assertEquals(7, stats.totalSmashes)
        assertEquals(15, stats.bestRally)
    }

    @Test
    fun `room repository persists and clears both bowling and court match history`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, BowlingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ScoreRepository(db.bowlingDao())

            val human = PlayerMatchState(
                id = 1,
                name = "Taylor",
                ballTheme = BallTheme.SOLAR_GOLD,
                handedness = Handedness.RIGHT,
                bumpersEnabled = false,
                frames = listOf(FrameScore(1, listOf(10), 20)),
                totalScore = 192,
                strikes = 5,
                spares = 3,
                isAi = false
            )
            repo.saveCompletedMatch(
                players = listOf(human),
                config = MatchConfig(mode = GameMode.STANDARD)
            )
            repo.saveCompletedCourtMatch(
                sportName = "TENNIS",
                playModeLabel = "1v1 Singles",
                difficultyName = "NORMAL",
                player1Name = "Taylor",
                opponentLabel = "AI Rival",
                playerWon = true,
                scoreSummary = "2 - 1 Games",
                playerScoreValue = 2,
                opponentScoreValue = 1,
                winnersCount = 9,
                acesCount = 3,
                smashesCount = 2,
                bestRally = 14
            )

            val bowlingMatches = repo.recentMatches.first()
            val allScores = repo.allPlayerScores.first()
            val courtList = repo.courtMatches.first()

            assertEquals(1, bowlingMatches.size)
            assertEquals(1, allScores.size)
            assertEquals(192, allScores.first().finalScore)
            assertEquals(1, courtList.size)
            assertTrue(courtList.first().playerWon)

            val scorecard = repo.getMatchScorecard(bowlingMatches.first().id)
            assertNotNull(scorecard)
            assertEquals("Taylor", scorecard?.winnerName)

            repo.clearAllHistory()
            assertEquals(0, repo.recentMatches.first().size)
            assertEquals(0, repo.allPlayerScores.first().size)
            assertEquals(0, repo.courtMatches.first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `prunes matches older than 1 month and preserves recent matches and career wallet`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, BowlingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.bowlingDao()
            val repo = ScoreRepository(dao)
            val now = 1_797_400_000_000L // fixed reference timestamp
            val cutoff = ScoreRepository.oneMonthCutoffMs(now)
            val staleTs = cutoff - 60_000L
            val recentTs = cutoff + 60_000L

            repo.updateWallet { it.copy(careerMatches = 12, careerStrikes = 30, strikeCoins = 500) }

            val staleMatchId = dao.insertMatch(
                MatchRecordEntity(
                    timestampMs = staleTs,
                    playerCount = 1,
                    winnerName = "OldMatch",
                    winnerScore = 180,
                    totalStrikes = 4
                )
            )
            dao.insertPlayerScores(
                listOf(
                    PlayerScoreEntity(
                        matchId = staleMatchId,
                        playerName = "OldMatch",
                        ballThemeName = BallTheme.CORAL_SWIRL.name,
                        finalScore = 180,
                        strikes = 4,
                        spares = 2,
                        bumpersUsed = false,
                        timestampMs = staleTs
                    )
                )
            )

            val recentMatchId = dao.insertMatch(
                MatchRecordEntity(
                    timestampMs = recentTs,
                    playerCount = 1,
                    winnerName = "RecentMatch",
                    winnerScore = 205,
                    totalStrikes = 6
                )
            )
            dao.insertPlayerScores(
                listOf(
                    PlayerScoreEntity(
                        matchId = recentMatchId,
                        playerName = "RecentMatch",
                        ballThemeName = BallTheme.AQUA_WAVE.name,
                        finalScore = 205,
                        strikes = 6,
                        spares = 2,
                        bumpersUsed = false,
                        timestampMs = recentTs
                    )
                )
            )

            dao.insertCourtMatch(
                CourtMatchRecordEntity(
                    timestampMs = staleTs,
                    sportName = "TENNIS",
                    playModeLabel = "1v1 Singles",
                    difficultyName = "NORMAL",
                    player1Name = "Alex",
                    opponentLabel = "AI Rival",
                    playerWon = true,
                    scoreSummary = "2 - 0 Games",
                    playerScoreValue = 2,
                    opponentScoreValue = 0,
                    winnersCount = 5,
                    acesCount = 1,
                    smashesCount = 2,
                    bestRally = 8
                )
            )
            dao.insertCourtMatch(
                CourtMatchRecordEntity(
                    timestampMs = recentTs,
                    sportName = "BADMINTON",
                    playModeLabel = "1v1 Singles",
                    difficultyName = "HARD",
                    player1Name = "Alex",
                    opponentLabel = "AI Rival",
                    playerWon = false,
                    scoreSummary = "8 - 11 Pts",
                    playerScoreValue = 8,
                    opponentScoreValue = 11,
                    winnersCount = 6,
                    acesCount = 0,
                    smashesCount = 3,
                    bestRally = 12
                )
            )

            repo.pruneOldMatches(now)

            val remainingBowling = repo.recentMatches.first()
            val remainingScores = repo.allPlayerScores.first()
            val remainingCourt = repo.courtMatches.first()
            val wallet = repo.ensureWalletInitialized()

            assertEquals(1, remainingBowling.size)
            assertEquals("RecentMatch", remainingBowling.first().winnerName)
            assertEquals(1, remainingScores.size)
            assertEquals(recentMatchId, remainingScores.first().matchId)
            assertEquals(1, remainingCourt.size)
            assertEquals("BADMINTON", remainingCourt.first().sportName)
            assertEquals(12, wallet.careerMatches)
            assertEquals(500, wallet.strikeCoins)
        } finally {
            db.close()
        }
    }

    @Test
    fun `prunes matches 101 and above within 1 month across bowling and court history`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, BowlingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.bowlingDao()
            val repo = ScoreRepository(dao)
            val now = 1_797_400_000_000L

            // Insert 110 recent matches (60 bowling + 50 court) within the last few hours
            for (i in 1..60) {
                val ts = now - ((110 - i) * 60_000L)
                val matchId = dao.insertMatch(
                    MatchRecordEntity(
                        timestampMs = ts,
                        playerCount = 1,
                        winnerName = "Bowler$i",
                        winnerScore = 100 + i,
                        totalStrikes = 2
                    )
                )
                dao.insertPlayerScores(
                    listOf(
                        PlayerScoreEntity(
                            matchId = matchId,
                            playerName = "Bowler$i",
                            ballThemeName = BallTheme.CORAL_SWIRL.name,
                            finalScore = 100 + i,
                            strikes = 2,
                            spares = 1,
                            bumpersUsed = false,
                            timestampMs = ts
                        )
                    )
                )
            }
            for (j in 61..110) {
                val ts = now - ((110 - j) * 60_000L)
                dao.insertCourtMatch(
                    CourtMatchRecordEntity(
                        timestampMs = ts,
                        sportName = "TENNIS",
                        playModeLabel = "1v1 Singles",
                        difficultyName = "NORMAL",
                        player1Name = "Court$j",
                        opponentLabel = "AI Rival",
                        playerWon = true,
                        scoreSummary = "2 - 0 Games",
                        playerScoreValue = 2,
                        opponentScoreValue = 0,
                        winnersCount = 4,
                        acesCount = 1,
                        smashesCount = 1,
                        bestRally = 7
                    )
                )
            }

            repo.pruneOldMatches(now)

            val retainedBowling = repo.recentMatches.first()
            val retainedScores = repo.allPlayerScores.first()
            val retainedCourt = repo.courtMatches.first()

            // Oldest 10 matches (Bowler1..Bowler10) should be deleted; Bowler11..Bowler60 + Court61..Court110 = 100
            assertEquals(100, retainedBowling.size + retainedCourt.size)
            assertEquals(50, retainedBowling.size)
            assertEquals(50, retainedScores.size)
            assertEquals(50, retainedCourt.size)
            assertEquals("Bowler60", retainedBowling.first().winnerName)
            assertEquals("Bowler11", retainedBowling.last().winnerName)
        } finally {
            db.close()
        }
    }

    @Test
    fun `cloud import skips matches older than 1 month`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, BowlingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ScoreRepository(db.bowlingDao())
            val now = System.currentTimeMillis()
            val twoMonthsAgo = ScoreRepository.oneMonthCutoffMs(now) - (30L * 24L * 60L * 60L * 1000L)

            repo.importCloudMatchIfMissing(
                timestampMs = twoMonthsAgo,
                playerCount = 1,
                winnerName = "ExpiredCloud",
                winnerScore = 240,
                totalStrikes = 8,
                playerName = "ExpiredCloud",
                ballThemeName = BallTheme.SOLAR_GOLD.name,
                finalScore = 240,
                strikes = 8,
                spares = 2,
                bumpersUsed = false,
                gameMode = GameMode.STANDARD.name,
                frameCount = 10,
                specialLaneId = null
            )

            assertEquals(0, repo.recentMatches.first().size)
            assertEquals(0, repo.allPlayerScores.first().size)
        } finally {
            db.close()
        }
    }
}
