package com.kodersoft.core.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.kodersoft.core.model.BodyCalibration
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.BowlerProfileStats
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PlayerAvatar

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

data class CareerStatsSummary(
    val highScore: Int = 0,
    val totalMatches: Int = 0,
    val totalStrikes: Int = 0
)

data class MatchRetentionHeader(
    val id: Long,
    val timestampMs: Long
)
