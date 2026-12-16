package com.kodersoft.core.data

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
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.Calendar
import com.kodersoft.core.model.AchievementId
import com.kodersoft.core.model.BallTheme
import com.kodersoft.core.model.BodyCalibration
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.BowlerProfileStats
import com.kodersoft.core.model.FrameScore
import com.kodersoft.core.model.GameMode
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.MatchConfig
import com.kodersoft.core.model.MatchScorecardDetail
import com.kodersoft.core.model.PlayerAvatar
import com.kodersoft.core.model.PlayerMatchState
import com.kodersoft.core.model.PlayerScorecardEntry
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "match_records")
data class MatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long = System.currentTimeMillis(),
    val playerCount: Int,
    val winnerName: String,
    val winnerScore: Int,
    val totalStrikes: Int,
    val gameMode: String = "STANDARD",
    val frameCount: Int = 10,
    val specialLaneId: String? = null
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
    val timestampMs: Long = System.currentTimeMillis(),
    val gameMode: String = "STANDARD",
    val frameCount: Int = 10,
    val specialLaneId: String? = null,
    val framesJson: String = "",
    val isAi: Boolean = false,
    val handednessName: String = "RIGHT",
    val loadoutJson: String = ""
)

@Entity(tableName = "bowler_profiles")
data class BowlerProfileEntity(
    @PrimaryKey val slotIndex: Int,
    val name: String,
    val ballThemeName: String,
    val avatarName: String = PlayerAvatar.STRIKER.name,
    val handednessName: String = Handedness.RIGHT.name,
    val bumpersEnabled: Boolean = false,
    val hatId: String = "hat_none",
    val costumeId: String = "costume_classic_polo",
    val eyewearId: String = "eye_none",
    val titleId: String = "title_rookie",
    val skinToneIndex: Int = 1,
    val hairColorIndex: Int = 0,
    val matchesPlayed: Int = 0,
    val highScore: Int = 0,
    val totalPins: Int = 0,
    val totalStrikes: Int = 0,
    val totalSpares: Int = 0,
    val wins: Int = 0,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val poseSignatureJson: String = ""
) {
    fun toLoadout(): BowlerLoadout = BowlerLoadout(
        hatId = hatId,
        costumeId = costumeId,
        eyewearId = eyewearId,
        titleId = titleId,
        skinToneIndex = skinToneIndex.coerceIn(0, 4),
        hairColorIndex = hairColorIndex.coerceIn(0, 5)
    )

    fun toStats(): BowlerProfileStats = BowlerProfileStats(
        matchesPlayed = matchesPlayed,
        highScore = highScore,
        totalPins = totalPins,
        totalStrikes = totalStrikes,
        totalSpares = totalSpares,
        wins = wins
    )

    fun toCalibration(): BodyCalibration = ScorecardSerializer.decodeBodyCalibration(poseSignatureJson)
}

object ScorecardSerializer {
    fun encodeFrames(frames: List<FrameScore>): String {
        val arr = JSONArray()
        frames.forEach { f ->
            val obj = JSONObject()
            obj.put("n", f.frameNumber)
            val rollsArr = JSONArray()
            f.rolls.forEach { rollsArr.put(it) }
            obj.put("r", rollsArr)
            if (f.cumulativeScore != null) {
                obj.put("c", f.cumulativeScore)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeFrames(json: String): List<FrameScore> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val rollsArr = obj.optJSONArray("r") ?: JSONArray()
                val rolls = (0 until rollsArr.length()).map { rIdx -> rollsArr.getInt(rIdx) }
                val cumulative = if (obj.has("c") && !obj.isNull("c")) obj.getInt("c") else null
                FrameScore(
                    frameNumber = obj.optInt("n", i + 1),
                    rolls = rolls,
                    cumulativeScore = cumulative
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeLoadout(loadout: BowlerLoadout): String {
        return JSONObject().apply {
            put("hat", loadout.hatId)
            put("costume", loadout.costumeId)
            put("eye", loadout.eyewearId)
            put("title", loadout.titleId)
            put("skin", loadout.skinToneIndex)
            put("hair", loadout.hairColorIndex)
        }.toString()
    }

    fun decodeLoadout(json: String): BowlerLoadout {
        if (json.isBlank()) return BowlerLoadout()
        return runCatching {
            val obj = JSONObject(json)
            BowlerLoadout(
                hatId = obj.optString("hat", "hat_none"),
                costumeId = obj.optString("costume", "costume_classic_polo"),
                eyewearId = obj.optString("eye", "eye_none"),
                titleId = obj.optString("title", "title_rookie"),
                skinToneIndex = obj.optInt("skin", 1).coerceIn(0, 4),
                hairColorIndex = obj.optInt("hair", 0).coerceIn(0, 5)
            )
        }.getOrDefault(BowlerLoadout())
    }

    fun encodeBodyCalibration(cal: BodyCalibration): String {
        if (!cal.isCalibrated) return ""
        return JSONObject().apply {
            put("cal", cal.isCalibrated)
            put("bh", cal.bodyHeightNorm.toDouble())
            put("sw", cal.shoulderWidthNorm.toDouble())
            put("hy", cal.standingHipYNorm.toDouble())
            put("dh", cal.dominantHand.name)
            put("fb", cal.fullBodyCaptured)
            put("st", cal.shoulderToTorsoRatio.toDouble())
            put("hs", cal.hipToShoulderRatio.toDouble())
            put("at", cal.armToTorsoRatio.toDouble())
            put("tl", cal.torsoToLegRatio.toDouble())
            put("hds", cal.headToShoulderRatio.toDouble())
            put("rgb", cal.torsoColorRgb)
            put("hasColor", cal.hasColorSignature)
            put("memAt", cal.memorizedAtMs)
        }.toString()
    }

    fun decodeBodyCalibration(json: String): BodyCalibration {
        if (json.isBlank()) return BodyCalibration()
        return runCatching {
            val obj = JSONObject(json)
            BodyCalibration(
                isCalibrated = obj.optBoolean("cal", false),
                bodyHeightNorm = obj.optDouble("bh", 0.0).toFloat(),
                shoulderWidthNorm = obj.optDouble("sw", 0.0).toFloat(),
                standingHipYNorm = obj.optDouble("hy", 0.0).toFloat(),
                dominantHand = Handedness.entries.firstOrNull { it.name == obj.optString("dh", "RIGHT") }
                    ?: Handedness.RIGHT,
                fullBodyCaptured = obj.optBoolean("fb", false),
                shoulderToTorsoRatio = obj.optDouble("st", 0.0).toFloat(),
                hipToShoulderRatio = obj.optDouble("hs", 0.0).toFloat(),
                armToTorsoRatio = obj.optDouble("at", 0.0).toFloat(),
                torsoToLegRatio = obj.optDouble("tl", 0.0).toFloat(),
                headToShoulderRatio = obj.optDouble("hds", 0.0).toFloat(),
                torsoColorRgb = obj.optInt("rgb", 0),
                hasColorSignature = obj.optBoolean("hasColor", false),
                memorizedAtMs = obj.optLong("memAt", 0L)
            )
        }.getOrDefault(BodyCalibration())
    }
}

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val starsAwarded: Int,
    val unlockedAtMs: Long = System.currentTimeMillis()
)

/**
 * Persistent career wallet & protected totals so clearing match history never wipes earned
 * Stars, Strike Coins, Gift Tokens, or Daily Play Streaks.
 */
@Entity(tableName = "career_wallet")
data class CareerWalletEntity(
    @PrimaryKey val id: Int = 1,
    val careerMatches: Int = 0,
    val careerStrikes: Int = 0,
    val strikeCoins: Int = 0,
    val giftTokens: Int = 1,
    val rewardMeterPoints: Int = 0,
    val dailyStreak: Int = 0,
    val lastPlayEpochDay: Long = 0L
)

@Entity(tableName = "owned_cosmetics")
data class OwnedCosmeticEntity(
    @PrimaryKey val itemId: String,
    val unlockedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "gift_board_unlocks")
data class GiftBoardUnlockEntity(
    @PrimaryKey val tileKey: String,
    val boardId: String,
    val itemId: String,
    val unlockedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "court_matches")
data class CourtMatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long = System.currentTimeMillis(),
    val sportName: String,
    val playModeLabel: String,
    val difficultyName: String,
    val player1Name: String,
    val opponentLabel: String,
    val playerWon: Boolean,
    val scoreSummary: String,
    val playerScoreValue: Int,
    val opponentScoreValue: Int,
    val winnersCount: Int,
    val acesCount: Int,
    val smashesCount: Int,
    val bestRally: Int
)

@Entity(tableName = "soccer_matches")
data class SoccerMatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long = System.currentTimeMillis(),
    val playModeLabel: String,
    val difficultyName: String,
    val player1Name: String,
    val opponentLabel: String,
    val playerWon: Boolean,
    val scoreSummary: String,
    val goalsScored: Int,
    val shotsTaken: Int,
    val topBinGoals: Int,
    val powerGoals: Int,
    val bestStreak: Int
)

@Entity(tableName = "balloon_matches")
data class BalloonMatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long = System.currentTimeMillis(),
    val playModeLabel: String,
    val difficultyName: String,
    val player1Name: String,
    val winnerName: String,
    val playerWon: Boolean,
    val scoreSummary: String,
    val topScore: Int,
    val balloonsPopped: Int,
    val goldenPopped: Int,
    val rainbowPopped: Int,
    val bestCombo: Int
)

@Entity(tableName = "juglr_matches")
data class JuglrMatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long = System.currentTimeMillis(),
    val playModeLabel: String,
    val difficultyName: String,
    val player1Name: String,
    val winnerName: String,
    val playerWon: Boolean,
    val scoreSummary: String,
    val topScore: Int,
    val totalBounces: Int,
    val bestCombo: Int,
    val flowBonuses: Int,
    val goldenStarsPopped: Int
)

@Entity(tableName = "paddle_smash_matches")
data class PaddleSmashMatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long = System.currentTimeMillis(),
    val playModeLabel: String,
    val controlModeLabel: String,
    val player1Name: String,
    val stageReached: Int,
    val score: Int,
    val bricksBroken: Int,
    val bestCombo: Int,
    val powerUpsCaught: Int,
    val won: Boolean
)

@Entity(tableName = "blade_orchard_matches")
data class BladeOrchardMatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long = System.currentTimeMillis(),
    val gameMode: String,
    val playerMode: String,
    val player1Name: String,
    val player2Name: String,
    val p1Score: Int,
    val p2Score: Int,
    val bestCombo: Int,
    val fruitsSliced: Int,
    val durationSec: Int,
    val winnerLabel: String
)

data class CareerStatsSummary(
    val highScore: Int = 0,
    val totalMatches: Int = 0,
    val totalStrikes: Int = 0
)

data class MatchRetentionHeader(
    val id: Long,
    val timestampMs: Long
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

    @Query("DELETE FROM player_scores WHERE timestampMs < :cutoffMs OR matchId NOT IN (SELECT id FROM match_records)")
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
            val bowlingIdsToDelete = overflow.filter { it.third == 0 }.map { it.first }
            val courtIdsToDelete = overflow.filter { it.third == 1 }.map { it.first }
            val soccerIdsToDelete = overflow.filter { it.third == 2 }.map { it.first }
            val balloonIdsToDelete = overflow.filter { it.third == 3 }.map { it.first }
            val juglrIdsToDelete = overflow.filter { it.third == 4 }.map { it.first }
            bowlingIdsToDelete.chunked(200).forEach { chunk ->
                deleteBowlingMatchesByIds(chunk)
            }
            courtIdsToDelete.chunked(200).forEach { chunk ->
                deleteCourtMatchesByIds(chunk)
            }
            soccerIdsToDelete.chunked(200).forEach { chunk ->
                deleteSoccerMatchesByIds(chunk)
            }
            balloonIdsToDelete.chunked(200).forEach { chunk ->
                deleteBalloonMatchesByIds(chunk)
            }
            juglrIdsToDelete.chunked(200).forEach { chunk ->
                deleteJuglrMatchesByIds(chunk)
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

    @Query("SELECT COUNT(*) FROM match_records WHERE timestampMs = :timestampMs AND winnerScore = :winnerScore AND gameMode = :gameMode")
    suspend fun countMatchingRecords(timestampMs: Long, winnerScore: Int, gameMode: String): Int
}

@Database(
    entities = [
        MatchRecordEntity::class,
        PlayerScoreEntity::class,
        AchievementEntity::class,
        CareerWalletEntity::class,
        OwnedCosmeticEntity::class,
        GiftBoardUnlockEntity::class,
        BowlerProfileEntity::class,
        CourtMatchRecordEntity::class,
        SoccerMatchRecordEntity::class,
        BalloonMatchRecordEntity::class,
        JuglrMatchRecordEntity::class,
        PaddleSmashMatchRecordEntity::class,
        BladeOrchardMatchRecordEntity::class
    ],
    version = 11,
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

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `match_records` ADD COLUMN `gameMode` TEXT NOT NULL DEFAULT 'STANDARD'")
                db.execSQL("ALTER TABLE `match_records` ADD COLUMN `frameCount` INTEGER NOT NULL DEFAULT 10")
                db.execSQL("ALTER TABLE `match_records` ADD COLUMN `specialLaneId` TEXT")

                db.execSQL("ALTER TABLE `player_scores` ADD COLUMN `gameMode` TEXT NOT NULL DEFAULT 'STANDARD'")
                db.execSQL("ALTER TABLE `player_scores` ADD COLUMN `frameCount` INTEGER NOT NULL DEFAULT 10")
                db.execSQL("ALTER TABLE `player_scores` ADD COLUMN `specialLaneId` TEXT")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `career_wallet` (
                        `id` INTEGER NOT NULL,
                        `careerMatches` INTEGER NOT NULL DEFAULT 0,
                        `careerStrikes` INTEGER NOT NULL DEFAULT 0,
                        `strikeCoins` INTEGER NOT NULL DEFAULT 0,
                        `giftTokens` INTEGER NOT NULL DEFAULT 1,
                        `rewardMeterPoints` INTEGER NOT NULL DEFAULT 0,
                        `dailyStreak` INTEGER NOT NULL DEFAULT 0,
                        `lastPlayEpochDay` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `career_wallet` (
                        `id`, `careerMatches`, `careerStrikes`, `strikeCoins`,
                        `giftTokens`, `rewardMeterPoints`, `dailyStreak`, `lastPlayEpochDay`
                    )
                    VALUES (
                        1,
                        (SELECT COUNT(*) FROM `match_records`),
                        (SELECT COALESCE(SUM(`strikes`), 0) FROM `player_scores`),
                        (SELECT COUNT(*) FROM `match_records`) * 40,
                        1,
                        0,
                        0,
                        0
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `owned_cosmetics` (
                        `itemId` TEXT NOT NULL,
                        `unlockedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`itemId`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `gift_board_unlocks` (
                        `tileKey` TEXT NOT NULL,
                        `boardId` TEXT NOT NULL,
                        `itemId` TEXT NOT NULL,
                        `unlockedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`tileKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `player_scores` ADD COLUMN `framesJson` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `player_scores` ADD COLUMN `isAi` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `player_scores` ADD COLUMN `handednessName` TEXT NOT NULL DEFAULT 'RIGHT'")
                db.execSQL("ALTER TABLE `player_scores` ADD COLUMN `loadoutJson` TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `bowler_profiles` (
                        `slotIndex` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `ballThemeName` TEXT NOT NULL,
                        `avatarName` TEXT NOT NULL DEFAULT 'STRIKER',
                        `handednessName` TEXT NOT NULL DEFAULT 'RIGHT',
                        `bumpersEnabled` INTEGER NOT NULL DEFAULT 0,
                        `hatId` TEXT NOT NULL DEFAULT 'hat_none',
                        `costumeId` TEXT NOT NULL DEFAULT 'costume_classic_polo',
                        `eyewearId` TEXT NOT NULL DEFAULT 'eye_none',
                        `titleId` TEXT NOT NULL DEFAULT 'title_rookie',
                        `skinToneIndex` INTEGER NOT NULL DEFAULT 1,
                        `hairColorIndex` INTEGER NOT NULL DEFAULT 0,
                        `matchesPlayed` INTEGER NOT NULL DEFAULT 0,
                        `highScore` INTEGER NOT NULL DEFAULT 0,
                        `totalPins` INTEGER NOT NULL DEFAULT 0,
                        `totalStrikes` INTEGER NOT NULL DEFAULT 0,
                        `totalSpares` INTEGER NOT NULL DEFAULT 0,
                        `wins` INTEGER NOT NULL DEFAULT 0,
                        `updatedAtMs` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`slotIndex`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `bowler_profiles` ADD COLUMN `poseSignatureJson` TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `court_matches` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `sportName` TEXT NOT NULL,
                        `playModeLabel` TEXT NOT NULL,
                        `difficultyName` TEXT NOT NULL,
                        `player1Name` TEXT NOT NULL,
                        `opponentLabel` TEXT NOT NULL,
                        `playerWon` INTEGER NOT NULL,
                        `scoreSummary` TEXT NOT NULL,
                        `playerScoreValue` INTEGER NOT NULL,
                        `opponentScoreValue` INTEGER NOT NULL,
                        `winnersCount` INTEGER NOT NULL,
                        `acesCount` INTEGER NOT NULL,
                        `smashesCount` INTEGER NOT NULL,
                        `bestRally` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `soccer_matches` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `playModeLabel` TEXT NOT NULL,
                        `difficultyName` TEXT NOT NULL,
                        `player1Name` TEXT NOT NULL,
                        `opponentLabel` TEXT NOT NULL,
                        `playerWon` INTEGER NOT NULL,
                        `scoreSummary` TEXT NOT NULL,
                        `goalsScored` INTEGER NOT NULL,
                        `shotsTaken` INTEGER NOT NULL,
                        `topBinGoals` INTEGER NOT NULL,
                        `powerGoals` INTEGER NOT NULL,
                        `bestStreak` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `balloon_matches` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `playModeLabel` TEXT NOT NULL,
                        `difficultyName` TEXT NOT NULL,
                        `player1Name` TEXT NOT NULL,
                        `winnerName` TEXT NOT NULL,
                        `playerWon` INTEGER NOT NULL,
                        `scoreSummary` TEXT NOT NULL,
                        `topScore` INTEGER NOT NULL,
                        `balloonsPopped` INTEGER NOT NULL,
                        `goldenPopped` INTEGER NOT NULL,
                        `rainbowPopped` INTEGER NOT NULL,
                        `bestCombo` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `juglr_matches` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `playModeLabel` TEXT NOT NULL,
                        `difficultyName` TEXT NOT NULL,
                        `player1Name` TEXT NOT NULL,
                        `winnerName` TEXT NOT NULL,
                        `playerWon` INTEGER NOT NULL,
                        `scoreSummary` TEXT NOT NULL,
                        `topScore` INTEGER NOT NULL,
                        `totalBounces` INTEGER NOT NULL,
                        `bestCombo` INTEGER NOT NULL,
                        `flowBonuses` INTEGER NOT NULL,
                        `goldenStarsPopped` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `paddle_smash_matches` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `playModeLabel` TEXT NOT NULL,
                        `controlModeLabel` TEXT NOT NULL,
                        `player1Name` TEXT NOT NULL,
                        `stageReached` INTEGER NOT NULL,
                        `score` INTEGER NOT NULL,
                        `bricksBroken` INTEGER NOT NULL,
                        `bestCombo` INTEGER NOT NULL,
                        `powerUpsCaught` INTEGER NOT NULL,
                        `won` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `blade_orchard_matches` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `gameMode` TEXT NOT NULL,
                        `playerMode` TEXT NOT NULL,
                        `player1Name` TEXT NOT NULL,
                        `player2Name` TEXT NOT NULL,
                        `p1Score` INTEGER NOT NULL,
                        `p2Score` INTEGER NOT NULL,
                        `bestCombo` INTEGER NOT NULL,
                        `fruitsSliced` INTEGER NOT NULL,
                        `durationSec` INTEGER NOT NULL,
                        `winnerLabel` TEXT NOT NULL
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
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class ScoreRepository(private val dao: BowlingDao) {

    val topScores: Flow<List<PlayerScoreEntity>> = dao.getTopScores()
    val allPlayerScores: Flow<List<PlayerScoreEntity>> = dao.observeAllPlayerScores()
    val recentMatches: Flow<List<MatchRecordEntity>> = dao.getRecentMatches()
    val courtMatches: Flow<List<CourtMatchRecordEntity>> = dao.observeCourtMatches()
    val soccerMatches: Flow<List<SoccerMatchRecordEntity>> = dao.observeSoccerMatches()
    val balloonMatches: Flow<List<BalloonMatchRecordEntity>> = dao.observeBalloonMatches()
    val juglrMatches: Flow<List<JuglrMatchRecordEntity>> = dao.observeJuglrMatches()
    val bestScore: Flow<Int> = dao.getBestScore()
    val totalMatches: Flow<Int> = dao.getTotalMatches()
    val totalStrikes: Flow<Int> = dao.getTotalStrikes()
    val unlockedAchievements: Flow<List<AchievementEntity>> = dao.getUnlockedAchievements()
    val achievementStars: Flow<Int> = dao.getAchievementStars()
    val wallet: Flow<CareerWalletEntity?> = dao.observeWallet()
    val ownedCosmeticIds: Flow<List<String>> = dao.observeOwnedCosmeticIds()
    val giftBoardUnlocks: Flow<List<GiftBoardUnlockEntity>> = dao.observeGiftBoardUnlocks()
    val bowlerProfiles: Flow<List<BowlerProfileEntity>> = dao.observeBowlerProfiles()

    companion object {
        const val MAX_RETAINED_MATCHES = 100

        fun oneMonthCutoffMs(nowMs: Long = System.currentTimeMillis()): Long {
            val cal = Calendar.getInstance()
            cal.timeInMillis = nowMs
            cal.add(Calendar.MONTH, -1)
            return cal.timeInMillis
        }
    }

    suspend fun pruneOldMatches(nowMs: Long = System.currentTimeMillis()) {
        dao.pruneOldMatches(
            cutoffMs = oneMonthCutoffMs(nowMs),
            maxRetained = MAX_RETAINED_MATCHES
        )
    }

    suspend fun ensureDefaultProfilesInitialized(
        player1Name: String? = null,
        player1Loadout: BowlerLoadout = BowlerLoadout()
    ): List<BowlerProfileEntity> {
        val existing = dao.getBowlerProfilesOnce().associateBy { it.slotIndex }
        val defaults = listOf(
            BowlerProfileEntity(
                slotIndex = 1,
                name = player1Name?.takeIf { it.isNotBlank() } ?: "Player 1",
                ballThemeName = BallTheme.CORAL_SWIRL.name,
                avatarName = PlayerAvatar.STRIKER.name,
                handednessName = Handedness.RIGHT.name,
                bumpersEnabled = false,
                hatId = player1Loadout.hatId,
                costumeId = player1Loadout.costumeId,
                eyewearId = player1Loadout.eyewearId,
                titleId = player1Loadout.titleId,
                skinToneIndex = player1Loadout.skinToneIndex,
                hairColorIndex = player1Loadout.hairColorIndex
            ),
            BowlerProfileEntity(
                slotIndex = 2,
                name = "Player 2",
                ballThemeName = BallTheme.AQUA_WAVE.name,
                avatarName = PlayerAvatar.BOLT.name,
                handednessName = Handedness.RIGHT.name,
                bumpersEnabled = false,
                costumeId = "costume_classic_polo",
                skinToneIndex = 2,
                hairColorIndex = 1
            ),
            BowlerProfileEntity(
                slotIndex = 3,
                name = "Player 3",
                ballThemeName = BallTheme.SOLAR_GOLD.name,
                avatarName = PlayerAvatar.WAVE.name,
                handednessName = Handedness.RIGHT.name,
                bumpersEnabled = false,
                costumeId = "costume_classic_polo",
                skinToneIndex = 0,
                hairColorIndex = 2
            ),
            BowlerProfileEntity(
                slotIndex = 4,
                name = "Player 4",
                ballThemeName = BallTheme.BERRY_POP.name,
                avatarName = PlayerAvatar.MINT.name,
                handednessName = Handedness.RIGHT.name,
                bumpersEnabled = false,
                costumeId = "costume_classic_polo",
                skinToneIndex = 3,
                hairColorIndex = 3
            ),
            BowlerProfileEntity(
                slotIndex = 5,
                name = "Player 5",
                ballThemeName = BallTheme.MINT_TURBO.name,
                avatarName = PlayerAvatar.STAR.name,
                handednessName = Handedness.RIGHT.name,
                bumpersEnabled = false,
                costumeId = "costume_classic_polo",
                skinToneIndex = 4,
                hairColorIndex = 0
            ),
            BowlerProfileEntity(
                slotIndex = 6,
                name = "Player 6",
                ballThemeName = BallTheme.CORAL_SWIRL.name,
                avatarName = PlayerAvatar.CROWN.name,
                handednessName = Handedness.RIGHT.name,
                bumpersEnabled = false,
                costumeId = "costume_classic_polo",
                skinToneIndex = 1,
                hairColorIndex = 4
            )
        )
        val missing = defaults.filter { it.slotIndex !in existing }
        if (missing.isNotEmpty()) {
            dao.upsertBowlerProfiles(missing)
        }
        return dao.getBowlerProfilesOnce()
    }

    suspend fun getBowlerProfile(slotIndex: Int): BowlerProfileEntity? =
        dao.getBowlerProfile(slotIndex)

    suspend fun saveBowlerProfile(profile: BowlerProfileEntity) {
        dao.upsertBowlerProfile(profile.copy(updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun getMatchScorecard(matchId: Long): MatchScorecardDetail? {
        val match = dao.getMatchById(matchId) ?: return null
        val scores = dao.getScoresForMatch(matchId)
        val mode = GameMode.entries.firstOrNull { it.name == match.gameMode } ?: GameMode.STANDARD
        val entries = scores.map { row ->
            PlayerScorecardEntry(
                playerName = row.playerName,
                ballTheme = BallTheme.entries.firstOrNull { it.name == row.ballThemeName } ?: BallTheme.CORAL_SWIRL,
                loadout = ScorecardSerializer.decodeLoadout(row.loadoutJson),
                handedness = Handedness.entries.firstOrNull { it.name == row.handednessName } ?: Handedness.RIGHT,
                finalScore = row.finalScore,
                strikes = row.strikes,
                spares = row.spares,
                bumpersUsed = row.bumpersUsed,
                isAi = row.isAi,
                frames = ScorecardSerializer.decodeFrames(row.framesJson)
            )
        }
        return MatchScorecardDetail(
            matchId = match.id,
            timestampMs = match.timestampMs,
            gameMode = mode,
            frameCount = match.frameCount,
            specialLaneId = match.specialLaneId,
            winnerName = match.winnerName,
            winnerScore = match.winnerScore,
            players = entries
        )
    }

    suspend fun ensureWalletInitialized(): CareerWalletEntity {
        val existing = dao.getWalletOnce()
        if (existing != null) return existing
        val initial = CareerWalletEntity(id = 1, giftTokens = 1)
        dao.upsertWallet(initial)
        return initial
    }

    suspend fun updateWallet(transform: (CareerWalletEntity) -> CareerWalletEntity): CareerWalletEntity {
        val current = ensureWalletInitialized()
        val updated = transform(current)
        dao.upsertWallet(updated)
        return updated
    }

    suspend fun grantCosmetic(itemId: String): Boolean {
        return dao.insertOwnedCosmetic(OwnedCosmeticEntity(itemId = itemId)) != -1L
    }

    suspend fun recordGiftBoardUnlock(boardId: String, itemId: String): Boolean {
        dao.insertOwnedCosmetic(OwnedCosmeticEntity(itemId = itemId))
        return dao.insertGiftBoardUnlock(
            GiftBoardUnlockEntity(
                tileKey = "${boardId}::$itemId",
                boardId = boardId,
                itemId = itemId
            )
        ) != -1L
    }

    suspend fun unlockAchievementIfNew(achievement: AchievementId): Boolean {
        val insertedId = dao.insertAchievement(
            AchievementEntity(
                id = achievement.name,
                starsAwarded = achievement.starsReward
            )
        )
        return insertedId != -1L
    }

    suspend fun saveCompletedMatch(
        players: List<PlayerMatchState>,
        config: MatchConfig = MatchConfig(),
        specialLaneId: String? = null
    ): Long {
        if (players.isEmpty()) return 0L
        val now = System.currentTimeMillis()
        val winner = if (config.mode == GameMode.KNOCKOUT) {
            players.sortedWith(compareBy<PlayerMatchState> { it.isEliminated }.thenByDescending { it.totalScore }).first()
        } else {
            players.maxByOrNull { it.totalScore } ?: players.first()
        }
        val frameCount = players.firstOrNull()?.frames?.size ?: config.mode.frameCount
        val matchStrikes = players.filter { !it.isAi }.ifEmpty { players }.sumOf { it.strikes }
        val matchId = dao.insertMatch(
            MatchRecordEntity(
                timestampMs = now,
                playerCount = players.size,
                winnerName = winner.name,
                winnerScore = winner.totalScore,
                totalStrikes = players.sumOf { it.strikes },
                gameMode = config.mode.name,
                frameCount = frameCount,
                specialLaneId = specialLaneId
            )
        )
        val allEntries = players.map { p ->
            PlayerScoreEntity(
                matchId = matchId,
                playerName = p.name,
                ballThemeName = p.ballTheme.name,
                finalScore = p.totalScore,
                strikes = p.strikes,
                spares = p.spares,
                bumpersUsed = p.usedBumpersInMatch || p.bumpersEnabled,
                timestampMs = now,
                gameMode = config.mode.name,
                frameCount = frameCount,
                specialLaneId = specialLaneId,
                framesJson = ScorecardSerializer.encodeFrames(p.frames),
                isAi = p.isAi,
                handednessName = p.handedness.name,
                loadoutJson = ScorecardSerializer.encodeLoadout(p.loadout)
            )
        }
        dao.insertPlayerScores(allEntries)

        // Update persistent per-bowler career stats for all human slots 1..6
        val winningScore = winner.totalScore
        val isMultiPlayer = players.size > 1
        players.filter { !it.isAi && it.id in 1..6 }.forEach { p ->
            val existing = dao.getBowlerProfile(p.id)
            val isWin = if (isMultiPlayer) {
                if (config.mode == GameMode.KNOCKOUT) !p.isEliminated && p.id == winner.id
                else p.totalScore == winningScore
            } else {
                p.totalScore >= 120
            }
            val encodedCal = if (p.calibration.isCalibrated) {
                ScorecardSerializer.encodeBodyCalibration(p.calibration)
            } else {
                existing?.poseSignatureJson ?: ""
            }
            val updatedProfile = if (existing != null) {
                existing.copy(
                    name = p.name,
                    ballThemeName = p.ballTheme.name,
                    avatarName = p.avatar.name,
                    handednessName = p.handedness.name,
                    bumpersEnabled = p.bumpersEnabled,
                    hatId = p.loadout.hatId,
                    costumeId = p.loadout.costumeId,
                    eyewearId = p.loadout.eyewearId,
                    titleId = p.loadout.titleId,
                    skinToneIndex = p.loadout.skinToneIndex,
                    hairColorIndex = p.loadout.hairColorIndex,
                    matchesPlayed = existing.matchesPlayed + 1,
                    highScore = maxOf(existing.highScore, p.totalScore),
                    totalPins = existing.totalPins + p.totalScore,
                    totalStrikes = existing.totalStrikes + p.strikes,
                    totalSpares = existing.totalSpares + p.spares,
                    wins = existing.wins + if (isWin) 1 else 0,
                    updatedAtMs = now,
                    poseSignatureJson = encodedCal
                )
            } else {
                BowlerProfileEntity(
                    slotIndex = p.id,
                    name = p.name,
                    ballThemeName = p.ballTheme.name,
                    avatarName = p.avatar.name,
                    handednessName = p.handedness.name,
                    bumpersEnabled = p.bumpersEnabled,
                    hatId = p.loadout.hatId,
                    costumeId = p.loadout.costumeId,
                    eyewearId = p.loadout.eyewearId,
                    titleId = p.loadout.titleId,
                    skinToneIndex = p.loadout.skinToneIndex,
                    hairColorIndex = p.loadout.hairColorIndex,
                    matchesPlayed = 1,
                    highScore = p.totalScore,
                    totalPins = p.totalScore,
                    totalStrikes = p.strikes,
                    totalSpares = p.spares,
                    wins = if (isWin) 1 else 0,
                    updatedAtMs = now,
                    poseSignatureJson = encodedCal
                )
            }
            dao.upsertBowlerProfile(updatedProfile)
        }

        // Persist career match & strike counters independently so clearing history never relocks unlocks
        updateWallet { current ->
            current.copy(
                careerMatches = current.careerMatches + 1,
                careerStrikes = current.careerStrikes + matchStrikes
            )
        }
        pruneOldMatches(now)
        return now
    }

    suspend fun getUnlockedAchievementsOnce(): List<AchievementEntity> = dao.getUnlockedAchievementsOnce()
    suspend fun getOwnedCosmeticIdsOnce(): List<String> = dao.getOwnedCosmeticIdsOnce()
    suspend fun getGiftBoardUnlocksOnce(): List<GiftBoardUnlockEntity> = dao.getGiftBoardUnlocksOnce()
    suspend fun getRecentMatchesOnce(): List<MatchRecordEntity> = dao.getRecentMatchesOnce()
    suspend fun getTopScoresOnce(): List<PlayerScoreEntity> = dao.getTopScoresOnce()
    suspend fun getBestScoreOnce(): Int = dao.getBestScoreOnce()

    suspend fun importCloudMatchIfMissing(
        timestampMs: Long,
        playerCount: Int,
        winnerName: String,
        winnerScore: Int,
        totalStrikes: Int,
        playerName: String,
        ballThemeName: String,
        finalScore: Int,
        strikes: Int,
        spares: Int,
        bumpersUsed: Boolean,
        gameMode: String,
        frameCount: Int,
        specialLaneId: String?
    ) {
        val now = System.currentTimeMillis()
        if (timestampMs < oneMonthCutoffMs(now)) return
        if (dao.countMatchingRecords(timestampMs, winnerScore, gameMode) > 0) return
        val matchId = dao.insertMatch(
            MatchRecordEntity(
                timestampMs = timestampMs,
                playerCount = playerCount,
                winnerName = winnerName,
                winnerScore = winnerScore,
                totalStrikes = totalStrikes,
                gameMode = gameMode,
                frameCount = frameCount,
                specialLaneId = specialLaneId?.takeIf { it.isNotBlank() }
            )
        )
        dao.insertPlayerScores(
            listOf(
                PlayerScoreEntity(
                    matchId = matchId,
                    playerName = playerName,
                    ballThemeName = ballThemeName,
                    finalScore = finalScore,
                    strikes = strikes,
                    spares = spares,
                    bumpersUsed = bumpersUsed,
                    timestampMs = timestampMs,
                    gameMode = gameMode,
                    frameCount = frameCount,
                    specialLaneId = specialLaneId?.takeIf { it.isNotBlank() }
                )
            )
        )
        pruneOldMatches(now)
    }

    suspend fun saveCompletedCourtMatch(
        sportName: String,
        playModeLabel: String,
        difficultyName: String,
        player1Name: String,
        opponentLabel: String,
        playerWon: Boolean,
        scoreSummary: String,
        playerScoreValue: Int,
        opponentScoreValue: Int,
        winnersCount: Int,
        acesCount: Int,
        smashesCount: Int,
        bestRally: Int
    ): Long {
        val now = System.currentTimeMillis()
        val insertedId = dao.insertCourtMatch(
            CourtMatchRecordEntity(
                timestampMs = now,
                sportName = sportName,
                playModeLabel = playModeLabel,
                difficultyName = difficultyName,
                player1Name = player1Name,
                opponentLabel = opponentLabel,
                playerWon = playerWon,
                scoreSummary = scoreSummary,
                playerScoreValue = playerScoreValue,
                opponentScoreValue = opponentScoreValue,
                winnersCount = winnersCount,
                acesCount = acesCount,
                smashesCount = smashesCount,
                bestRally = bestRally
            )
        )
        pruneOldMatches(now)
        return insertedId
    }

    suspend fun saveCompletedSoccerMatch(
        playModeLabel: String,
        difficultyName: String,
        player1Name: String,
        opponentLabel: String,
        playerWon: Boolean,
        scoreSummary: String,
        goalsScored: Int,
        shotsTaken: Int,
        topBinGoals: Int,
        powerGoals: Int,
        bestStreak: Int
    ): Long {
        val now = System.currentTimeMillis()
        val insertedId = dao.insertSoccerMatch(
            SoccerMatchRecordEntity(
                timestampMs = now,
                playModeLabel = playModeLabel,
                difficultyName = difficultyName,
                player1Name = player1Name,
                opponentLabel = opponentLabel,
                playerWon = playerWon,
                scoreSummary = scoreSummary,
                goalsScored = goalsScored,
                shotsTaken = shotsTaken,
                topBinGoals = topBinGoals,
                powerGoals = powerGoals,
                bestStreak = bestStreak
            )
        )
        pruneOldMatches(now)
        return insertedId
    }

    suspend fun saveCompletedBalloonMatch(
        playModeLabel: String,
        difficultyName: String,
        player1Name: String,
        winnerName: String,
        playerWon: Boolean,
        scoreSummary: String,
        topScore: Int,
        balloonsPopped: Int,
        goldenPopped: Int,
        rainbowPopped: Int,
        bestCombo: Int
    ): Long {
        val now = System.currentTimeMillis()
        val insertedId = dao.insertBalloonMatch(
            BalloonMatchRecordEntity(
                timestampMs = now,
                playModeLabel = playModeLabel,
                difficultyName = difficultyName,
                player1Name = player1Name,
                winnerName = winnerName,
                playerWon = playerWon,
                scoreSummary = scoreSummary,
                topScore = topScore,
                balloonsPopped = balloonsPopped,
                goldenPopped = goldenPopped,
                rainbowPopped = rainbowPopped,
                bestCombo = bestCombo
            )
        )
        pruneOldMatches(now)
        return insertedId
    }

    suspend fun saveCompletedJuglrMatch(
        playModeLabel: String,
        difficultyName: String,
        player1Name: String,
        winnerName: String,
        playerWon: Boolean,
        scoreSummary: String,
        topScore: Int,
        totalBounces: Int,
        bestCombo: Int,
        flowBonuses: Int,
        goldenStarsPopped: Int
    ): Long {
        val now = System.currentTimeMillis()
        val insertedId = dao.insertJuglrMatch(
            JuglrMatchRecordEntity(
                timestampMs = now,
                playModeLabel = playModeLabel,
                difficultyName = difficultyName,
                player1Name = player1Name,
                winnerName = winnerName,
                playerWon = playerWon,
                scoreSummary = scoreSummary,
                topScore = topScore,
                totalBounces = totalBounces,
                bestCombo = bestCombo,
                flowBonuses = flowBonuses,
                goldenStarsPopped = goldenStarsPopped
            )
        )
        pruneOldMatches(now)
        return insertedId
    }

    suspend fun clearAllHistory() {
        dao.clearScores()
        dao.clearMatches()
        dao.clearCourtMatches()
        dao.clearSoccerMatches()
        dao.clearBalloonMatches()
        dao.clearJuglrMatches()
        dao.clearPaddleSmashMatches()
        dao.clearBladeOrchardMatches()
    }

    val bladeOrchardMatches: Flow<List<BladeOrchardMatchRecordEntity>> = dao.observeBladeOrchardMatches()

    suspend fun saveCompletedBladeOrchardMatch(
        gameMode: String,
        playerMode: String,
        player1Name: String,
        player2Name: String,
        p1Score: Int,
        p2Score: Int,
        bestCombo: Int,
        fruitsSliced: Int,
        durationSec: Int,
        winnerLabel: String
    ): Long {
        val now = System.currentTimeMillis()
        val insertedId = dao.insertBladeOrchardMatch(
            BladeOrchardMatchRecordEntity(
                timestampMs = now,
                gameMode = gameMode,
                playerMode = playerMode,
                player1Name = player1Name,
                player2Name = player2Name,
                p1Score = p1Score,
                p2Score = p2Score,
                bestCombo = bestCombo,
                fruitsSliced = fruitsSliced,
                durationSec = durationSec,
                winnerLabel = winnerLabel
            )
        )
        pruneOldMatches(now)
        return insertedId
    }

    val paddleSmashMatches: Flow<List<PaddleSmashMatchRecordEntity>> = dao.observePaddleSmashMatches()

    suspend fun saveCompletedPaddleSmashMatch(
        playModeLabel: String,
        controlModeLabel: String,
        player1Name: String,
        stageReached: Int,
        score: Int,
        bricksBroken: Int,
        bestCombo: Int,
        powerUpsCaught: Int,
        won: Boolean
    ): Long {
        val now = System.currentTimeMillis()
        val insertedId = dao.insertPaddleSmashMatch(
            PaddleSmashMatchRecordEntity(
                timestampMs = now,
                playModeLabel = playModeLabel,
                controlModeLabel = controlModeLabel,
                player1Name = player1Name,
                stageReached = stageReached,
                score = score,
                bricksBroken = bricksBroken,
                bestCombo = bestCombo,
                powerUpsCaught = powerUpsCaught,
                won = won
            )
        )
        pruneOldMatches(now)
        return insertedId
    }
}
