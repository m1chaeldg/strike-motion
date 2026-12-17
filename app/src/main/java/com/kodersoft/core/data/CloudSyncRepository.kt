package com.kodersoft.core.data

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.kodersoft.R
import com.kodersoft.core.model.AchievementId
import com.kodersoft.core.model.BallTheme
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.CosmeticCatalog
import com.kodersoft.core.model.CosmeticCategory
import com.kodersoft.core.model.GameMode
import com.kodersoft.core.model.LaneTheme
import com.kodersoft.core.model.LeaderboardEntry
import com.kodersoft.core.model.PinSetTheme
import com.kodersoft.core.model.UserCloudMatch
import com.kodersoft.core.model.UserCloudProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun sanitizeName(raw: String?, fallback: String = "Bowler"): String {
        val cleaned = raw?.trim().orEmpty().take(40)
        return cleaned.ifBlank { fallback }
    }

    private fun sanitizeSpecialLaneId(mode: String, raw: String): String {
        val trimmed = raw.trim()
        val allowed = if (trimmed in VALID_SPECIAL_LANE_IDS) trimmed else ""
        return when (mode) {
            GameMode.STANDARD.name, GameMode.QUICK_5.name -> ""
            GameMode.SPECIAL.name -> allowed.ifBlank { "B1" }
            GameMode.CHALLENGE.name -> if (allowed == "B2") "B2" else ""
            else -> allowed
        }
    }

    private fun sanitizeOwnedCosmetics(raw: List<String>): List<String> =
        raw.asSequence().map { it.trim() }.filter { it in VALID_OWNED_COSMETIC_KEYS }.distinct().take(61).toList()

    private fun sanitizeGiftBoardKeys(raw: List<String>): List<String> =
        raw.asSequence().map { it.trim() }.filter { it in VALID_GIFT_BOARD_KEYS }.distinct().take(36).toList()

    private fun sanitizeAchievements(raw: List<String>, careerMatches: Long): List<String> {
        val allowed = if (careerMatches > 0L) VALID_ACHIEVEMENT_IDS else VALID_MID_MATCH_ACHIEVEMENT_IDS
        return raw.asSequence().map { it.trim() }.filter { it in allowed }.distinct().take(15).toList()
    }

    private fun sanitizeEquippedItem(
        itemId: String,
        category: CosmeticCategory,
        defaultId: String,
        ownedSet: Set<String>
    ): String {
        val item = CosmeticCatalog.byId(itemId.trim()) ?: return defaultId
        if (item.category != category) return defaultId
        return if (item.isDefaultFree || item.id in ownedSet) item.id else defaultId
    }

    suspend fun fetchUserProfile(userId: String): Result<UserCloudProfile?> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val snap = db.collection("users").document(userId).get().await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                Result.success(
                    snap.toObject(
                        UserCloudProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun saveUserProfile(userId: String, profile: UserCloudProfile): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user profile write" }
            val docRef = db.collection("users").document(userId)
            val existingSnap = docRef.get().await()

            val displayName = sanitizeName(profile.displayName)
            val laneName = LaneTheme.entries.firstOrNull { it.name == profile.selectedLaneTheme }?.name
                ?: LaneTheme.SUNLIT_MAPLE.name
            val pinName = PinSetTheme.entries.firstOrNull { it.name == profile.selectedPinSetTheme }?.name
                ?: PinSetTheme.CLASSIC_RED.name
            val ballName = BallTheme.entries.firstOrNull { it.name == profile.selectedBallTheme }?.name
                ?: BallTheme.CORAL_SWIRL.name

            val extMatches = if (existingSnap.exists()) (existingSnap.getLong("careerMatches") ?: 0L).coerceAtLeast(0L) else 0L
            val extStrikes = if (existingSnap.exists()) (existingSnap.getLong("careerStrikes") ?: 0L).coerceAtLeast(0L) else 0L
            val extBestScore = if (existingSnap.exists()) (existingSnap.getLong("bestScore") ?: 0L).coerceIn(0L, 450L) else 0L
            val extTotalStars = if (existingSnap.exists()) (existingSnap.getLong("totalStars") ?: 0L).coerceAtLeast(0L) else 0L
            val extOwned = if (existingSnap.exists()) {
                (existingSnap.get("ownedCosmeticIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
            } else emptyList()
            val extBoards = if (existingSnap.exists()) {
                (existingSnap.get("giftBoardUnlockKeys") as? List<*>)?.filterIsInstance<String>().orEmpty()
            } else emptyList()
            val extAchs = if (existingSnap.exists()) {
                (existingSnap.get("unlockedAchievementIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
            } else emptyList()

            val careerMatches = maxOf(profile.careerMatches, extMatches).coerceIn(0L, 100_000L)
            val careerStrikes = maxOf(profile.careerStrikes, extStrikes).coerceIn(extStrikes, careerMatches * 72L)
            val bestScore = if (careerMatches == 0L) 0L else maxOf(profile.bestScore, extBestScore).coerceIn(0L, 450L)
            val dailyStreak = profile.dailyStreak.coerceIn(0L, 3_650L)

            val safeOwned = sanitizeOwnedCosmetics(extOwned + profile.ownedCosmeticIds)
            val safeOwnedSet = safeOwned.toSet()
            val safeBoardKeys = sanitizeGiftBoardKeys(extBoards + profile.giftBoardUnlockKeys)
            val safeAchievements = sanitizeAchievements(extAchs + profile.unlockedAchievementIds, careerMatches)

            val maxStars = careerMatches + (careerStrikes / 3L) + (safeAchievements.size * 6L)
            val totalStars = maxOf(profile.totalStars, extTotalStars).coerceIn(0L, maxStars)
            val nowEpochDay = System.currentTimeMillis() / 86_400_000L
            val safeEpochDay = if (profile.lastPlayEpochDay <= 0L) {
                0L
            } else {
                profile.lastPlayEpochDay.coerceIn(19_000L, nowEpochDay + 1L)
            }

            val mutableFields = mapOf<String, Any>(
                "displayName" to displayName,
                "bestScore" to bestScore,
                "careerMatches" to careerMatches,
                "careerStrikes" to careerStrikes,
                "strikeCoins" to profile.strikeCoins.coerceIn(0L, 500_000L),
                "giftTokens" to profile.giftTokens.coerceIn(0L, 2_000L),
                "rewardMeterPoints" to profile.rewardMeterPoints.coerceIn(0L, 99L),
                "dailyStreak" to dailyStreak,
                "lastPlayEpochDay" to safeEpochDay,
                "totalStars" to totalStars,
                "selectedLaneTheme" to laneName,
                "selectedPinSetTheme" to pinName,
                "selectedBallTheme" to ballName,
                "loadoutHatId" to sanitizeEquippedItem(profile.loadoutHatId, CosmeticCategory.HAT, "hat_none", safeOwnedSet),
                "loadoutCostumeId" to sanitizeEquippedItem(profile.loadoutCostumeId, CosmeticCategory.COSTUME, "costume_classic_polo", safeOwnedSet),
                "loadoutEyewearId" to sanitizeEquippedItem(profile.loadoutEyewearId, CosmeticCategory.EYEWEAR, "eye_none", safeOwnedSet),
                "loadoutTitleId" to sanitizeEquippedItem(profile.loadoutTitleId, CosmeticCategory.TITLE, "title_rookie", safeOwnedSet),
                "loadoutSkinTone" to profile.loadoutSkinTone.coerceIn(0L, 4L),
                "loadoutHairColor" to profile.loadoutHairColor.coerceIn(0L, 5L),
                "ownedCosmeticIds" to safeOwned,
                "giftBoardUnlockKeys" to safeBoardKeys,
                "unlockedAchievementIds" to safeAchievements,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (existingSnap.exists()) {
                docRef.update(mutableFields).await()
            } else {
                val createPayload = mutableFields + mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchUserMatches(userId: String): Result<List<UserCloudMatch>> {
        val path = "users/$userId/matches"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user match fetch" }
            val snap = db.collection("users")
                .document(userId)
                .collection("matches")
                .orderBy("playedAtMs", Query.Direction.DESCENDING)
                .limit(ScoreRepository.MAX_RETAINED_MATCHES.toLong())
                .get()
                .await()
            val cutoffMs = ScoreRepository.oneMonthCutoffMs()
            val matches = snap.toObjects(
                UserCloudMatch::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
                .filter { it.playedAtMs >= cutoffMs }
                .sortedByDescending { it.playedAtMs }
                .take(ScoreRepository.MAX_RETAINED_MATCHES)
            Result.success(matches)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun uploadUserMatch(
        userId: String,
        match: UserCloudMatch
    ): Result<String> {
        val safePlayedAtMs = match.playedAtMs.coerceIn(1_700_000_000_000L, System.currentTimeMillis())
        val matchDocId = "m_$safePlayedAtMs"
        val path = "users/$userId/matches/$matchDocId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user match write" }
            val docRef = db.collection("users")
                .document(userId)
                .collection("matches")
                .document(matchDocId)

            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.success(matchDocId)
            }

            val validMode = GameMode.entries.firstOrNull { it.name == match.gameMode }?.name
                ?: GameMode.STANDARD.name
            val validBall = BallTheme.entries.firstOrNull { it.name == match.ballThemeName }?.name
                ?: BallTheme.CORAL_SWIRL.name

            val playerCount = if (validMode == GameMode.KNOCKOUT.name) {
                match.playerCount.coerceIn(2L, 6L)
            } else {
                match.playerCount.coerceIn(1L, 6L)
            }
            val frameCount = when (validMode) {
                GameMode.QUICK_5.name -> 5L
                GameMode.CHALLENGE.name -> if (match.frameCount == 5L) 5L else 10L
                GameMode.KNOCKOUT.name -> (playerCount - 1L) * 3L
                else -> 10L
            }
            val maxScore = frameCount * 30L
            val safeStrikes = match.strikes.coerceIn(0L, frameCount + 2L)
            val maxSpares = if (safeStrikes >= frameCount + 2L) 0L else minOf(frameCount, (frameCount + 1L) - safeStrikes).coerceAtLeast(0L)
            val safeSpares = match.spares.coerceIn(0L, maxSpares)
            val safeFinalScore = match.finalScore.coerceIn(0L, maxScore)
            val safeWinnerScore = match.winnerScore.coerceIn(0L, maxScore)
            val safeTotalStrikes = match.totalStrikes.coerceIn(safeStrikes, playerCount * (frameCount + 2L))
            val safeLane = sanitizeSpecialLaneId(validMode, match.specialLaneId)

            val payload = mapOf<String, Any>(
                "userId" to uid,
                "playerName" to sanitizeName(match.playerName, "Player 1"),
                "winnerName" to sanitizeName(match.winnerName, "Player 1"),
                "winnerScore" to safeWinnerScore,
                "finalScore" to safeFinalScore,
                "strikes" to safeStrikes,
                "spares" to safeSpares,
                "totalStrikes" to safeTotalStrikes,
                "playerCount" to playerCount,
                "bumpersUsed" to match.bumpersUsed,
                "ballThemeName" to validBall,
                "gameMode" to validMode,
                "frameCount" to frameCount,
                "specialLaneId" to safeLane,
                "playedAtMs" to safePlayedAtMs,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(matchDocId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeGlobalLeaderboard(activeUserId: String): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        check(uid == activeUserId) { "Session user mismatch for leaderboard" }
        val path = "leaderboard_entries"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "PUBLIC")
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<LeaderboardEntry> { it.highScore }
                            .thenByDescending { it.strikes }
                            .thenByDescending { it.spares }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitLeaderboardScore(
        userId: String,
        entry: LeaderboardEntry,
        ownedCosmeticIds: Set<String>
    ): Result<Unit> {
        if (entry.gameMode !in COMPETITIVE_MODES) {
            return Result.success(Unit)
        }
        val sourceMatchId = entry.sourceMatchId.trim()
        if (sourceMatchId.isBlank()) {
            return Result.failure(IllegalArgumentException("Verified sourceMatchId is required for leaderboard submissions"))
        }
        val entryId = "${userId}_${entry.gameMode}"
        val path = "leaderboard_entries/$entryId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user leaderboard write" }
            val docRef = db.collection("leaderboard_entries").document(entryId)
            val existingSnap = docRef.get().await()

            val validBall = BallTheme.entries.firstOrNull { it.name == entry.ballThemeName }?.name
                ?: BallTheme.CORAL_SWIRL.name
            val safeName = sanitizeName(entry.displayName)
            val maxModeScore = when (entry.gameMode) {
                GameMode.QUICK_5.name -> 150L
                GameMode.KNOCKOUT.name -> 450L
                else -> 300L
            }
            val maxModeStrikes = when (entry.gameMode) {
                GameMode.QUICK_5.name -> 7L
                GameMode.KNOCKOUT.name -> 17L
                else -> 12L
            }
            val maxModeSpares = when (entry.gameMode) {
                GameMode.QUICK_5.name -> 5L
                GameMode.KNOCKOUT.name -> 15L
                else -> 10L
            }
            val clampedScore = entry.highScore.coerceIn(0L, maxModeScore)
            val clampedStrikes = entry.strikes.coerceIn(0L, maxModeStrikes)
            val clampedSpares = entry.spares.coerceIn(0L, maxModeSpares)
            val safeLane = sanitizeSpecialLaneId(entry.gameMode, entry.specialLaneId)

            val safeHat = sanitizeEquippedItem(entry.hatId, CosmeticCategory.HAT, "hat_none", ownedCosmeticIds)
            val safeCostume = sanitizeEquippedItem(entry.costumeId, CosmeticCategory.COSTUME, "costume_classic_polo", ownedCosmeticIds)
            val safeEyewear = sanitizeEquippedItem(entry.eyewearId, CosmeticCategory.EYEWEAR, "eye_none", ownedCosmeticIds)
            val safeTitle = sanitizeEquippedItem(entry.titleId, CosmeticCategory.TITLE, "title_rookie", ownedCosmeticIds)

            if (!existingSnap.exists()) {
                val createPayload = mapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "visibility" to "PUBLIC",
                    "gameMode" to entry.gameMode,
                    "highScore" to clampedScore,
                    "strikes" to clampedStrikes,
                    "spares" to clampedSpares,
                    "bumpersUsed" to entry.bumpersUsed,
                    "ballThemeName" to validBall,
                    "specialLaneId" to safeLane,
                    "titleId" to safeTitle,
                    "hatId" to safeHat,
                    "costumeId" to safeCostume,
                    "eyewearId" to safeEyewear,
                    "skinToneIndex" to entry.skinToneIndex.coerceIn(0L, 4L),
                    "hairColorIndex" to entry.hairColorIndex.coerceIn(0L, 5L),
                    "sourceMatchId" to sourceMatchId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            } else {
                val prevScore = existingSnap.getLong("highScore") ?: 0L
                val prevSourceMatchId = existingSnap.getString("sourceMatchId").orEmpty()
                val isNewBest = clampedScore > prevScore && sourceMatchId != prevSourceMatchId
                val updatePayload = if (isNewBest) {
                    mapOf<String, Any>(
                        "displayName" to safeName,
                        "highScore" to clampedScore,
                        "strikes" to clampedStrikes,
                        "spares" to clampedSpares,
                        "bumpersUsed" to entry.bumpersUsed,
                        "ballThemeName" to validBall,
                        "specialLaneId" to safeLane,
                        "titleId" to safeTitle,
                        "hatId" to safeHat,
                        "costumeId" to safeCostume,
                        "eyewearId" to safeEyewear,
                        "skinToneIndex" to entry.skinToneIndex.coerceIn(0L, 4L),
                        "hairColorIndex" to entry.hairColorIndex.coerceIn(0L, 5L),
                        "sourceMatchId" to sourceMatchId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    // Action 2: Preserve personal best score & sourceMatchId while refreshing verified avatar/name
                    mapOf<String, Any>(
                        "displayName" to safeName,
                        "titleId" to safeTitle,
                        "hatId" to safeHat,
                        "costumeId" to safeCostume,
                        "eyewearId" to safeEyewear,
                        "skinToneIndex" to entry.skinToneIndex.coerceIn(0L, 4L),
                        "hairColorIndex" to entry.hairColorIndex.coerceIn(0L, 5L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun refreshLeaderboardAvatar(
        userId: String,
        displayName: String,
        loadout: BowlerLoadout,
        ownedCosmeticIds: Set<String>
    ): Result<Unit> {
        val safeName = sanitizeName(displayName)
        val safeHat = sanitizeEquippedItem(loadout.hatId, CosmeticCategory.HAT, "hat_none", ownedCosmeticIds)
        val safeCostume = sanitizeEquippedItem(loadout.costumeId, CosmeticCategory.COSTUME, "costume_classic_polo", ownedCosmeticIds)
        val safeEyewear = sanitizeEquippedItem(loadout.eyewearId, CosmeticCategory.EYEWEAR, "eye_none", ownedCosmeticIds)
        val safeTitle = sanitizeEquippedItem(loadout.titleId, CosmeticCategory.TITLE, "title_rookie", ownedCosmeticIds)

        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user leaderboard refresh" }
            for (mode in COMPETITIVE_MODES) {
                val entryId = "${userId}_$mode"
                val docRef = db.collection("leaderboard_entries").document(entryId)
                val snap = docRef.get().await()
                if (snap.exists()) {
                    docRef.update(
                        mapOf<String, Any>(
                            "displayName" to safeName,
                            "titleId" to safeTitle,
                            "hatId" to safeHat,
                            "costumeId" to safeCostume,
                            "eyewearId" to safeEyewear,
                            "skinToneIndex" to loadout.skinToneIndex.toLong().coerceIn(0L, 4L),
                            "hairColorIndex" to loadout.hairColorIndex.toLong().coerceIn(0L, 5L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "leaderboard_entries")
            Result.failure(e)
        }
    }

    private companion object {
        val COMPETITIVE_MODES: Set<String> = setOf(
            GameMode.STANDARD.name,
            GameMode.QUICK_5.name,
            GameMode.SPECIAL.name,
            GameMode.KNOCKOUT.name,
            GameMode.CHALLENGE.name
        )

        val VALID_SPECIAL_LANE_IDS: Set<String> = setOf(
            "B1", "B2", "B3", "I1", "I2", "I3", "I4", "A1", "A2", "A3", "A4"
        )

        val VALID_OWNED_COSMETIC_KEYS: Set<String> = buildSet {
            CosmeticCatalog.allItems.forEach { add(it.id) }
            BallTheme.entries.forEach { add(CosmeticCatalog.ballCoinKey(it)) }
            LaneTheme.entries.forEach { add(CosmeticCatalog.laneCoinKey(it)) }
            PinSetTheme.entries.forEach { add(CosmeticCatalog.pinCoinKey(it)) }
        }

        val VALID_GIFT_BOARD_KEYS: Set<String> = buildSet {
            CosmeticCatalog.giftBoards.forEach { board ->
                board.itemIds.forEach { itemId ->
                    add("${board.id}::$itemId")
                }
            }
        }

        val VALID_ACHIEVEMENT_IDS: Set<String> = AchievementId.entries.map { it.name }.toSet()

        val VALID_MID_MATCH_ACHIEVEMENT_IDS: Set<String> = setOf(
            AchievementId.FIRST_STRIKE.name,
            AchievementId.DOUBLE_STRIKE.name,
            AchievementId.TURKEY.name,
            AchievementId.SLIDE_STRIKE.name,
            AchievementId.CHALLENGE_TURKEY.name,
            AchievementId.CHALLENGE_SPARES.name,
            AchievementId.CHALLENGE_CLEAN_140.name,
            AchievementId.CHALLENGE_SLIDER.name,
            AchievementId.CHALLENGE_STORM.name
        )
    }
}
