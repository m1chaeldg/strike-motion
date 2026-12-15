package com.kodersoft.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kodersoft.model.AchievementId
import com.kodersoft.model.PlayerMatchState
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "match_records")
data class MatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long = System.currentTimeMillis(),
    val playerCount: Int,
    val winnerName: String,
    val winnerScore: Int,
    val totalStrikes: Int
)

@Entity(tableName = "player_scores")
data class PlayerScoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val matchId: Long,
    val playerName: String,
    val ballThemeName: String,
    val finalScore: Int,
    val strikes: Int,
    val spares: Int,
    val bumpersUsed: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val starsAwarded: Int,
    val unlockedAtMs: Long = System.currentTimeMillis()
)

data class CareerStatsSummary(
    val highScore: Int = 0,
    val totalMatches: Int = 0,
    val totalStrikes: Int = 0
)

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

    @Query("SELECT * FROM player_scores ORDER BY finalScore DESC, timestampMs DESC LIMIT 25")
    fun getTopScores(): Flow<List<PlayerScoreEntity>>

    @Query("SELECT * FROM match_records ORDER BY timestampMs DESC LIMIT 20")
    fun getRecentMatches(): Flow<List<MatchRecordEntity>>

    @Query("SELECT COALESCE(MAX(finalScore), 0) FROM player_scores")
    fun getBestScore(): Flow<Int>

    @Query("SELECT COUNT(*) FROM match_records")
    fun getTotalMatches(): Flow<Int>

    @Query("SELECT COALESCE(SUM(strikes), 0) FROM player_scores")
    fun getTotalStrikes(): Flow<Int>

    @Query("DELETE FROM player_scores")
    suspend fun clearScores()

    @Query("DELETE FROM match_records")
    suspend fun clearMatches()
}

@Database(
    entities = [MatchRecordEntity::class, PlayerScoreEntity::class, AchievementEntity::class],
    version = 2,
    exportSchema = false
)
abstract class BowlingDatabase : RoomDatabase() {
    abstract fun bowlingDao(): BowlingDao

    companion object {
        @Volatile
        private var INSTANCE: BowlingDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `achievements` (
                        `id` TEXT NOT NULL,
                        `starsAwarded` INTEGER NOT NULL,
                        `unlockedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): BowlingDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BowlingDatabase::class.java,
                    "strike_motion_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class ScoreRepository(private val dao: BowlingDao) {

    val topScores: Flow<List<PlayerScoreEntity>> = dao.getTopScores()
    val recentMatches: Flow<List<MatchRecordEntity>> = dao.getRecentMatches()
    val bestScore: Flow<Int> = dao.getBestScore()
    val totalMatches: Flow<Int> = dao.getTotalMatches()
    val totalStrikes: Flow<Int> = dao.getTotalStrikes()
    val unlockedAchievements: Flow<List<AchievementEntity>> = dao.getUnlockedAchievements()
    val achievementStars: Flow<Int> = dao.getAchievementStars()

    suspend fun unlockAchievementIfNew(achievement: AchievementId): Boolean {
        val insertedId = dao.insertAchievement(
            AchievementEntity(
                id = achievement.name,
                starsAwarded = achievement.starsReward
            )
        )
        return insertedId != -1L
    }

    suspend fun saveCompletedMatch(players: List<PlayerMatchState>) {
        if (players.isEmpty()) return
        val now = System.currentTimeMillis()
        val winner = players.maxByOrNull { it.totalScore } ?: players.first()
        val matchId = dao.insertMatch(
            MatchRecordEntity(
                timestampMs = now,
                playerCount = players.size,
                winnerName = winner.name,
                winnerScore = winner.totalScore,
                totalStrikes = players.sumOf { it.strikes }
            )
        )
        // Save human players to Hall of Fame leaderboard
        val humanEntries = players.filter { !it.isAi }.ifEmpty { players }.map { p ->
            PlayerScoreEntity(
                matchId = matchId,
                playerName = p.name,
                ballThemeName = p.ballTheme.name,
                finalScore = p.totalScore,
                strikes = p.strikes,
                spares = p.spares,
                bumpersUsed = p.usedBumpersInMatch || p.bumpersEnabled,
                timestampMs = now
            )
        }
        dao.insertPlayerScores(humanEntries)
    }

    suspend fun clearAllHistory() {
        dao.clearScores()
        dao.clearMatches()
    }
}
