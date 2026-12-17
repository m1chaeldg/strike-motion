package com.kodersoft.core.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface BowlingDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(match: MatchRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayerScores(scores: List<PlayerScoreEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievement(achievement: AchievementEntity): Long

    @Query("SELECT * FROM achievements ORDER BY unlockedAtMs DESC")
    fun getUnlockedAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT COALESCE(SUM(starsAwarded), 0) FROM achievements")
    fun getAchievementStars(): Flow<Int>

    @Query("SELECT * FROM player_scores WHERE isAi = 0 ORDER BY finalScore DESC, timestampMs DESC LIMIT 50")
    fun getTopScores(): Flow<List<PlayerScoreEntity>>

    @Query("SELECT * FROM player_scores ORDER BY timestampMs DESC, id DESC LIMIT 600")
    fun observeAllPlayerScores(): Flow<List<PlayerScoreEntity>>

    @Query("SELECT * FROM match_records ORDER BY timestampMs DESC LIMIT 100")
    fun getRecentMatches(): Flow<List<MatchRecordEntity>>

    @Query("SELECT * FROM match_records WHERE id = :matchId LIMIT 1")
    suspend fun getMatchById(matchId: Long): MatchRecordEntity?

    @Query("SELECT * FROM player_scores WHERE matchId = :matchId ORDER BY finalScore DESC, id ASC")
    suspend fun getScoresForMatch(matchId: Long): List<PlayerScoreEntity>

    @Query("SELECT COALESCE(MAX(finalScore), 0) FROM player_scores WHERE isAi = 0")
    fun getBestScore(): Flow<Int>

    @Query("SELECT COUNT(*) FROM match_records")
    fun getTotalMatches(): Flow<Int>

    @Query("SELECT COALESCE(SUM(strikes), 0) FROM player_scores WHERE isAi = 0")
    fun getTotalStrikes(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourtMatch(match: CourtMatchRecordEntity): Long

    @Query("SELECT * FROM court_matches ORDER BY timestampMs DESC LIMIT 100")
    fun observeCourtMatches(): Flow<List<CourtMatchRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSoccerMatch(match: SoccerMatchRecordEntity): Long

    @Query("SELECT * FROM soccer_matches ORDER BY timestampMs DESC LIMIT 100")
    fun observeSoccerMatches(): Flow<List<SoccerMatchRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBalloonMatch(match: BalloonMatchRecordEntity): Long

    @Query("SELECT * FROM balloon_matches ORDER BY timestampMs DESC LIMIT 100")
    fun observeBalloonMatches(): Flow<List<BalloonMatchRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJuglrMatch(match: JuglrMatchRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaddleSmashMatch(match: PaddleSmashMatchRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBladeOrchardMatch(match: BladeOrchardMatchRecordEntity): Long

    @Query("SELECT * FROM juglr_matches ORDER BY timestampMs DESC LIMIT 100")
    fun observeJuglrMatches(): Flow<List<JuglrMatchRecordEntity>>

    @Query("DELETE FROM match_records WHERE timestampMs < :cutoffMs")
    suspend fun deleteBowlingMatchesOlderThan(cutoffMs: Long)

    @Query("DELETE FROM court_matches WHERE timestampMs < :cutoffMs")
    suspend fun deleteCourtMatchesOlderThan(cutoffMs: Long)

    @Query("DELETE FROM soccer_matches WHERE timestampMs < :cutoffMs")
    suspend fun deleteSoccerMatchesOlderThan(cutoffMs: Long)

    @Query("DELETE FROM balloon_matches WHERE timestampMs < :cutoffMs")
    suspend fun deleteBalloonMatchesOlderThan(cutoffMs: Long)

    @Query("DELETE FROM juglr_matches WHERE timestampMs < :cutoffMs")
    suspend fun deleteJuglrMatchesOlderThan(cutoffMs: Long)

    @Query(
        "DELETE FROM player_scores WHERE timestampMs < :cutoffMs " +
            "OR matchId NOT IN (SELECT id FROM match_records)"
    )
    suspend fun deleteOrphanedOrExpiredPlayerScores(cutoffMs: Long)

    @Query("SELECT id, timestampMs FROM match_records ORDER BY timestampMs DESC, id DESC")
    suspend fun getAllBowlingMatchHeaders(): List<MatchRetentionHeader>

    @Query("SELECT id, timestampMs FROM court_matches ORDER BY timestampMs DESC, id DESC")
    suspend fun getAllCourtMatchHeaders(): List<MatchRetentionHeader>

    @Query("SELECT id, timestampMs FROM soccer_matches ORDER BY timestampMs DESC, id DESC")
    suspend fun getAllSoccerMatchHeaders(): List<MatchRetentionHeader>

    @Query("SELECT id, timestampMs FROM balloon_matches ORDER BY timestampMs DESC, id DESC")
    suspend fun getAllBalloonMatchHeaders(): List<MatchRetentionHeader>

    @Query("SELECT id, timestampMs FROM juglr_matches ORDER BY timestampMs DESC, id DESC")
    suspend fun getAllJuglrMatchHeaders(): List<MatchRetentionHeader>

    @Query("DELETE FROM match_records WHERE id IN (:ids)")
    suspend fun deleteBowlingMatchesByIds(ids: List<Long>)

    @Query("DELETE FROM court_matches WHERE id IN (:ids)")
    suspend fun deleteCourtMatchesByIds(ids: List<Long>)

    @Query("DELETE FROM soccer_matches WHERE id IN (:ids)")
    suspend fun deleteSoccerMatchesByIds(ids: List<Long>)

    @Query("DELETE FROM balloon_matches WHERE id IN (:ids)")
    suspend fun deleteBalloonMatchesByIds(ids: List<Long>)

    @Query("DELETE FROM juglr_matches WHERE id IN (:ids)")
    suspend fun deleteJuglrMatchesByIds(ids: List<Long>)

    @Transaction
    suspend fun pruneOldMatches(cutoffMs: Long, maxRetained: Int) {
        deleteBowlingMatchesOlderThan(cutoffMs)
        deleteCourtMatchesOlderThan(cutoffMs)
        deleteSoccerMatchesOlderThan(cutoffMs)
        deleteBalloonMatchesOlderThan(cutoffMs)
        deleteJuglrMatchesOlderThan(cutoffMs)

        val combined = (
            getAllBowlingMatchHeaders().map { Triple(it.id, it.timestampMs, 0) } +
                getAllCourtMatchHeaders().map { Triple(it.id, it.timestampMs, 1) } +
                getAllSoccerMatchHeaders().map { Triple(it.id, it.timestampMs, 2) } +
                getAllBalloonMatchHeaders().map { Triple(it.id, it.timestampMs, 3) } +
                getAllJuglrMatchHeaders().map { Triple(it.id, it.timestampMs, 4) }
            ).sortedWith(
                compareByDescending<Triple<Long, Long, Int>> { it.second }
                    .thenByDescending { it.first }
            )

        if (combined.size > maxRetained) {
            val overflow = combined.drop(maxRetained)
            val deleters: Map<Int, suspend (List<Long>) -> Unit> = mapOf(
                0 to ::deleteBowlingMatchesByIds,
                1 to ::deleteCourtMatchesByIds,
                2 to ::deleteSoccerMatchesByIds,
                3 to ::deleteBalloonMatchesByIds,
                4 to ::deleteJuglrMatchesByIds
            )
            deleters.forEach { (bucket, deleteByIds) ->
                val ids = overflow.filter { it.third == bucket }.map { it.first }
                ids.chunked(200).forEach { chunk -> deleteByIds(chunk) }
            }
        }

        deleteOrphanedOrExpiredPlayerScores(cutoffMs)
    }

    @Query("DELETE FROM court_matches")
    suspend fun clearCourtMatches()

    @Query("DELETE FROM soccer_matches")
    suspend fun clearSoccerMatches()

    @Query("DELETE FROM balloon_matches")
    suspend fun clearBalloonMatches()

    @Query("DELETE FROM juglr_matches")
    suspend fun clearJuglrMatches()

    @Query("SELECT * FROM paddle_smash_matches ORDER BY timestampMs DESC LIMIT 100")
    fun observePaddleSmashMatches(): Flow<List<PaddleSmashMatchRecordEntity>>

    @Query("DELETE FROM paddle_smash_matches")
    suspend fun clearPaddleSmashMatches()

    @Query("SELECT * FROM blade_orchard_matches ORDER BY timestampMs DESC LIMIT 100")
    fun observeBladeOrchardMatches(): Flow<List<BladeOrchardMatchRecordEntity>>

    @Query("DELETE FROM blade_orchard_matches")
    suspend fun clearBladeOrchardMatches()

    @Query("DELETE FROM player_scores")
    suspend fun clearScores()

    @Query("DELETE FROM match_records")
    suspend fun clearMatches()

    // ---- Saved Multi-Player Bowler Profiles ----

    @Query("SELECT * FROM bowler_profiles ORDER BY slotIndex ASC")
    fun observeBowlerProfiles(): Flow<List<BowlerProfileEntity>>

    @Query("SELECT * FROM bowler_profiles ORDER BY slotIndex ASC")
    suspend fun getBowlerProfilesOnce(): List<BowlerProfileEntity>

    @Query("SELECT * FROM bowler_profiles WHERE slotIndex = :slotIndex LIMIT 1")
    suspend fun getBowlerProfile(slotIndex: Int): BowlerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBowlerProfile(profile: BowlerProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBowlerProfiles(profiles: List<BowlerProfileEntity>)

    // ---- Career Wallet, Cosmetics & Gift Boards ----

    @Query("SELECT * FROM career_wallet WHERE id = 1 LIMIT 1")
    fun observeWallet(): Flow<CareerWalletEntity?>

    @Query("SELECT * FROM career_wallet WHERE id = 1 LIMIT 1")
    suspend fun getWalletOnce(): CareerWalletEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWallet(wallet: CareerWalletEntity)

    @Query("SELECT itemId FROM owned_cosmetics")
    fun observeOwnedCosmeticIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOwnedCosmetic(entity: OwnedCosmeticEntity): Long

    @Query("SELECT * FROM gift_board_unlocks ORDER BY unlockedAtMs DESC")
    fun observeGiftBoardUnlocks(): Flow<List<GiftBoardUnlockEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGiftBoardUnlock(entity: GiftBoardUnlockEntity): Long

    @Query("SELECT * FROM achievements")
    suspend fun getUnlockedAchievementsOnce(): List<AchievementEntity>

    @Query("SELECT itemId FROM owned_cosmetics")
    suspend fun getOwnedCosmeticIdsOnce(): List<String>

    @Query("SELECT * FROM gift_board_unlocks")
    suspend fun getGiftBoardUnlocksOnce(): List<GiftBoardUnlockEntity>

    @Query("SELECT * FROM match_records ORDER BY timestampMs DESC LIMIT 100")
    suspend fun getRecentMatchesOnce(): List<MatchRecordEntity>

    @Query("SELECT * FROM player_scores WHERE isAi = 0 ORDER BY finalScore DESC, timestampMs DESC LIMIT 50")
    suspend fun getTopScoresOnce(): List<PlayerScoreEntity>

    @Query("SELECT COALESCE(MAX(finalScore), 0) FROM player_scores WHERE isAi = 0")
    suspend fun getBestScoreOnce(): Int

    @Query(
        "SELECT COUNT(*) FROM match_records " +
            "WHERE timestampMs = :timestampMs AND winnerScore = :winnerScore AND gameMode = :gameMode"
    )
    suspend fun countMatchingRecords(timestampMs: Long, winnerScore: Int, gameMode: String): Int
}
