package com.kodersoft.core.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserCloudProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Bowler",
    val bestScore: Long = 0L,
    val careerMatches: Long = 0L,
    val careerStrikes: Long = 0L,
    val strikeCoins: Long = 0L,
    val giftTokens: Long = 1L,
    val rewardMeterPoints: Long = 0L,
    val dailyStreak: Long = 0L,
    val lastPlayEpochDay: Long = 0L,
    val totalStars: Long = 0L,
    val selectedLaneTheme: String = LaneTheme.SUNLIT_MAPLE.name,
    val selectedPinSetTheme: String = PinSetTheme.CLASSIC_RED.name,
    val selectedBallTheme: String = BallTheme.CORAL_SWIRL.name,
    val loadoutHatId: String = "hat_none",
    val loadoutCostumeId: String = "costume_classic_polo",
    val loadoutEyewearId: String = "eye_none",
    val loadoutTitleId: String = "title_rookie",
    val loadoutSkinTone: Long = 1L,
    val loadoutHairColor: Long = 0L,
    val ownedCosmeticIds: List<String> = emptyList(),
    val giftBoardUnlockKeys: List<String> = emptyList(),
    val unlockedAchievementIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserCloudMatch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerName: String = "Player 1",
    val winnerName: String = "Player 1",
    val winnerScore: Long = 0L,
    val finalScore: Long = 0L,
    val strikes: Long = 0L,
    val spares: Long = 0L,
    val totalStrikes: Long = 0L,
    val playerCount: Long = 1L,
    val bumpersUsed: Boolean = false,
    val ballThemeName: String = BallTheme.CORAL_SWIRL.name,
    val gameMode: String = GameMode.STANDARD.name,
    val frameCount: Long = 10L,
    val specialLaneId: String = "",
    val playedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Bowler",
    val visibility: String = "PUBLIC",
    val gameMode: String = GameMode.STANDARD.name,
    val highScore: Long = 0L,
    val strikes: Long = 0L,
    val spares: Long = 0L,
    val bumpersUsed: Boolean = false,
    val ballThemeName: String = BallTheme.CORAL_SWIRL.name,
    val specialLaneId: String = "",
    val titleId: String = "title_rookie",
    val hatId: String = "hat_none",
    val costumeId: String = "costume_classic_polo",
    val eyewearId: String = "eye_none",
    val skinToneIndex: Long = 1L,
    val hairColorIndex: Long = 0L,
    val sourceMatchId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toBowlerLoadout(): BowlerLoadout = BowlerLoadout(
        hatId = hatId.ifBlank { "hat_none" },
        costumeId = costumeId.ifBlank { "costume_classic_polo" },
        eyewearId = eyewearId.ifBlank { "eye_none" },
        titleId = titleId.ifBlank { "title_rookie" },
        skinToneIndex = skinToneIndex.toInt().coerceIn(0, CosmeticCatalog.skinTones.lastIndex),
        hairColorIndex = hairColorIndex.toInt().coerceIn(0, CosmeticCatalog.hairColors.lastIndex)
    )
}

enum class CloudSyncStatus(val label: String) {
    IDLE("Ready"),
    SYNCING("Syncing..."),
    SYNCED("Cloud Synced"),
    OFFLINE_OR_ERROR("Offline / Retry")
}

data class CloudAccountState(
    val userId: String = "",
    val displayName: String = "Bowler",
    val email: String = "",
    val syncStatus: CloudSyncStatus = CloudSyncStatus.IDLE,
    val lastSyncedAtMs: Long? = null,
    val lastError: String? = null
)
