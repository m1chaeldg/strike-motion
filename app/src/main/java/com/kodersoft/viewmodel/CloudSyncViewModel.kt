package com.kodersoft.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import com.kodersoft.data.CloudSyncRepository
import com.kodersoft.data.CloudUiState
import com.kodersoft.data.ScoreRepository
import com.kodersoft.data.SettingsRepository
import com.kodersoft.model.AchievementId
import com.kodersoft.model.BowlerLoadout
import com.kodersoft.model.CloudAccountState
import com.kodersoft.model.CloudSyncStatus
import com.kodersoft.model.CosmeticCatalog
import com.kodersoft.model.GameMode
import com.kodersoft.model.LaneTheme
import com.kodersoft.model.LeaderboardEntry
import com.kodersoft.model.PinSetTheme
import com.kodersoft.model.UserCloudMatch
import com.kodersoft.model.UserCloudProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CloudSyncViewModel(
    private val cloudRepository: CloudSyncRepository,
    private val scoreRepository: ScoreRepository,
    private val settingsRepository: SettingsRepository,
    private val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String
) : ViewModel() {

    private val displayNameClean = initialDisplayName.trim().take(40).ifBlank { "Bowler" }

    private val _accountState = MutableStateFlow(
        CloudAccountState(
            userId = currentUserId,
            displayName = displayNameClean,
            email = initialEmail.trim(),
            syncStatus = CloudSyncStatus.SYNCING
        )
    )
    val accountState: StateFlow<CloudAccountState> = _accountState.asStateFlow()

    private val leaderboardRetryTrigger = MutableStateFlow(0)

    val globalLeaderboard: StateFlow<CloudUiState<List<LeaderboardEntry>>> =
        leaderboardRetryTrigger
            .flatMapLatest {
                cloudRepository.observeGlobalLeaderboard(currentUserId)
                    .map<List<LeaderboardEntry>, CloudUiState<List<LeaderboardEntry>>> {
                        CloudUiState.Success(it)
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing global leaderboard", rootError)
                        emit(
                            CloudUiState.Error(
                                rootError.localizedMessage ?: "Unable to load online leaderboard"
                            )
                        )
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = CloudUiState.Loading
            )

    private var initialMergeCompleted = false
    private var lastSyncedSignature: String? = null
    private var lastSyncedLoadoutSignature: String? = null
    private var syncedMatchTimestamps = mutableSetOf<Long>()
    private var pendingPushJob: Job? = null

    init {
        viewModelScope.launch {
            performFullCloudSync(isInitial = true)
            startReactiveSyncObserver()
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            performFullCloudSync(isInitial = !initialMergeCompleted)
        }
    }

    fun retryLeaderboard() {
        leaderboardRetryTrigger.update { it + 1 }
    }

    private fun startReactiveSyncObserver() {
        viewModelScope.launch {
            combine(
                scoreRepository.wallet,
                scoreRepository.ownedCosmeticIds,
                scoreRepository.giftBoardUnlocks,
                scoreRepository.unlockedAchievements,
                scoreRepository.topScores,
                settingsRepository.bowlerLoadoutFlow,
                settingsRepository.settingsFlow
            ) { values ->
                val wallet = values[0]
                val owned = values[1]
                val boards = values[2]
                val achs = values[3]
                val scores = values[4]
                val loadout = values[5] as BowlerLoadout
                val appSettings = values[6] as com.kodersoft.model.AppSettings
                Triple(
                    listOf(
                        wallet,
                        owned,
                        boards,
                        achs,
                        scores,
                        loadout,
                        appSettings.selectedLaneTheme,
                        appSettings.selectedPinSetTheme
                    ).hashCode().toString(),
                    "${loadout.hatId}|${loadout.costumeId}|${loadout.eyewearId}|${loadout.titleId}|${loadout.skinToneIndex}|${loadout.hairColorIndex}",
                    loadout
                )
            }.collect { (sig, loadoutSig, loadout) ->
                if (!initialMergeCompleted) return@collect
                if (sig == lastSyncedSignature) return@collect

                pendingPushJob?.cancel()
                pendingPushJob = viewModelScope.launch {
                    delay(700L)
                    pushLocalStateToCloud(
                        loadoutChanged = loadoutSig != lastSyncedLoadoutSignature,
                        loadout = loadout
                    )
                    lastSyncedSignature = sig
                    lastSyncedLoadoutSignature = loadoutSig
                }
            }
        }
    }

    private suspend fun performFullCloudSync(isInitial: Boolean) {
        _accountState.update { it.copy(syncStatus = CloudSyncStatus.SYNCING, lastError = null) }

        val profileResult = cloudRepository.fetchUserProfile(currentUserId)
        if (profileResult.isFailure) {
            val msg = profileResult.exceptionOrNull()?.localizedMessage ?: "Cloud sync unavailable"
            _accountState.update {
                it.copy(syncStatus = CloudSyncStatus.OFFLINE_OR_ERROR, lastError = msg)
            }
            return
        }

        val cloudProfile = profileResult.getOrNull()
        val localWallet = scoreRepository.ensureWalletInitialized()
        val localOwned = scoreRepository.getOwnedCosmeticIdsOnce().toSet()
        val localBoardUnlocks = scoreRepository.getGiftBoardUnlocksOnce()
        val localAchievements = scoreRepository.getUnlockedAchievementsOnce()
        val localLoadout = settingsRepository.bowlerLoadoutFlow.first()
        val localSettings = settingsRepository.settingsFlow.first()

        if (cloudProfile != null) {
            // Merge cloud achievements into local Room
            cloudProfile.unlockedAchievementIds.forEach { achName ->
                val ach = AchievementId.entries.firstOrNull { it.name == achName }
                if (ach != null) {
                    scoreRepository.unlockAchievementIfNew(ach)
                }
            }

            // Merge cloud cosmetics into local Room
            cloudProfile.ownedCosmeticIds.forEach { itemId ->
                if (itemId.isNotBlank()) {
                    scoreRepository.grantCosmetic(itemId)
                }
            }

            // Merge cloud gift board unlocks into local Room
            cloudProfile.giftBoardUnlockKeys.forEach { key ->
                val parts = key.split("::", limit = 2)
                if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                    scoreRepository.recordGiftBoardUnlock(parts[0], parts[1])
                }
            }

            // Merge wallet safely: restore cloud wallet on fresh install, otherwise preserve max progress
            val isFreshLocalDevice = localWallet.careerMatches == 0 &&
                localWallet.strikeCoins == 0 &&
                localOwned.isEmpty() &&
                localAchievements.isEmpty()

            scoreRepository.updateWallet { current ->
                if (isFreshLocalDevice) {
                    current.copy(
                        careerMatches = cloudProfile.careerMatches.toInt(),
                        careerStrikes = cloudProfile.careerStrikes.toInt(),
                        strikeCoins = cloudProfile.strikeCoins.toInt(),
                        giftTokens = cloudProfile.giftTokens.toInt(),
                        rewardMeterPoints = cloudProfile.rewardMeterPoints.toInt().coerceIn(0, 99),
                        dailyStreak = cloudProfile.dailyStreak.toInt(),
                        lastPlayEpochDay = cloudProfile.lastPlayEpochDay
                    )
                } else {
                    current.copy(
                        careerMatches = maxOf(current.careerMatches, cloudProfile.careerMatches.toInt()),
                        careerStrikes = maxOf(current.careerStrikes, cloudProfile.careerStrikes.toInt()),
                        strikeCoins = maxOf(current.strikeCoins, cloudProfile.strikeCoins.toInt()),
                        giftTokens = maxOf(current.giftTokens, cloudProfile.giftTokens.toInt()),
                        rewardMeterPoints = maxOf(current.rewardMeterPoints, cloudProfile.rewardMeterPoints.toInt()).coerceIn(0, 99),
                        dailyStreak = maxOf(current.dailyStreak, cloudProfile.dailyStreak.toInt()),
                        lastPlayEpochDay = maxOf(current.lastPlayEpochDay, cloudProfile.lastPlayEpochDay)
                    )
                }
            }

            // Restore cloud bowler loadout & themes if local is still default
            val defaultLoadout = BowlerLoadout()
            if (isInitial && localLoadout == defaultLoadout) {
                settingsRepository.saveBowlerLoadout(
                    BowlerLoadout(
                        hatId = cloudProfile.loadoutHatId.ifBlank { defaultLoadout.hatId },
                        costumeId = cloudProfile.loadoutCostumeId.ifBlank { defaultLoadout.costumeId },
                        eyewearId = cloudProfile.loadoutEyewearId.ifBlank { defaultLoadout.eyewearId },
                        titleId = cloudProfile.loadoutTitleId.ifBlank { defaultLoadout.titleId },
                        skinToneIndex = cloudProfile.loadoutSkinTone.toInt().coerceIn(0, CosmeticCatalog.skinTones.lastIndex),
                        hairColorIndex = cloudProfile.loadoutHairColor.toInt().coerceIn(0, CosmeticCatalog.hairColors.lastIndex)
                    )
                )
            }
            if (isInitial && localSettings.selectedLaneTheme == LaneTheme.SUNLIT_MAPLE) {
                LaneTheme.entries.firstOrNull { it.name == cloudProfile.selectedLaneTheme }?.let {
                    settingsRepository.setSelectedLaneTheme(it)
                }
            }
            if (isInitial && localSettings.selectedPinSetTheme == PinSetTheme.CLASSIC_RED) {
                PinSetTheme.entries.firstOrNull { it.name == cloudProfile.selectedPinSetTheme }?.let {
                    settingsRepository.setSelectedPinSetTheme(it)
                }
            }
        }

        // Pull cloud match history and merge into local Room
        val cloudMatchesResult = cloudRepository.fetchUserMatches(currentUserId)
        if (cloudMatchesResult.isSuccess) {
            val cloudMatches = cloudMatchesResult.getOrDefault(emptyList())
            cloudMatches.forEach { m ->
                syncedMatchTimestamps.add(m.playedAtMs)
                scoreRepository.importCloudMatchIfMissing(
                    timestampMs = m.playedAtMs,
                    playerCount = m.playerCount.toInt().coerceIn(1, 6),
                    winnerName = m.winnerName,
                    winnerScore = m.winnerScore.toInt().coerceIn(0, 450),
                    totalStrikes = m.totalStrikes.toInt().coerceAtLeast(0),
                    playerName = m.playerName,
                    ballThemeName = m.ballThemeName,
                    finalScore = m.finalScore.toInt().coerceIn(0, 450),
                    strikes = m.strikes.toInt().coerceIn(0, 17),
                    spares = m.spares.toInt().coerceIn(0, 15),
                    bumpersUsed = m.bumpersUsed,
                    gameMode = m.gameMode,
                    frameCount = m.frameCount.toInt().coerceIn(3, 15),
                    specialLaneId = m.specialLaneId.ifBlank { null }
                )
            }
            scoreRepository.pruneOldMatches()
        }

        // Push merged state back up to Firestore (profile, unsynced matches, and leaderboard personal bests)
        val finalLoadout = settingsRepository.bowlerLoadoutFlow.first()
        val pushSuccess = pushLocalStateToCloud(loadoutChanged = false, loadout = finalLoadout)
        if (pushSuccess) {
            initialMergeCompleted = true
            lastSyncedLoadoutSignature = "${finalLoadout.hatId}|${finalLoadout.costumeId}|${finalLoadout.eyewearId}|${finalLoadout.titleId}|${finalLoadout.skinToneIndex}|${finalLoadout.hairColorIndex}"
        }
    }

    private suspend fun pushLocalStateToCloud(
        loadoutChanged: Boolean,
        loadout: BowlerLoadout
    ): Boolean {
        _accountState.update { it.copy(syncStatus = CloudSyncStatus.SYNCING, lastError = null) }

        val wallet = scoreRepository.ensureWalletInitialized()
        val owned = scoreRepository.getOwnedCosmeticIdsOnce()
        val ownedSet = owned.toSet()
        val boards = scoreRepository.getGiftBoardUnlocksOnce()
        val achievements = scoreRepository.getUnlockedAchievementsOnce()
        val bestScore = scoreRepository.getBestScoreOnce()
        val recentMatches = scoreRepository.getRecentMatchesOnce()
        val topScores = scoreRepository.getTopScoresOnce()
        val appSettings = settingsRepository.settingsFlow.first()

        val achievementStars = achievements.sumOf { it.starsAwarded }
        val gameplayStars = wallet.careerMatches + (wallet.careerStrikes / 3)
        val totalStars = achievementStars + gameplayStars

        val profile = UserCloudProfile(
            userId = currentUserId,
            displayName = displayNameClean,
            bestScore = bestScore.toLong(),
            careerMatches = wallet.careerMatches.toLong(),
            careerStrikes = wallet.careerStrikes.toLong(),
            strikeCoins = wallet.strikeCoins.toLong(),
            giftTokens = wallet.giftTokens.toLong(),
            rewardMeterPoints = wallet.rewardMeterPoints.toLong(),
            dailyStreak = wallet.dailyStreak.toLong(),
            lastPlayEpochDay = wallet.lastPlayEpochDay,
            totalStars = totalStars.toLong(),
            selectedLaneTheme = appSettings.selectedLaneTheme.name,
            selectedPinSetTheme = appSettings.selectedPinSetTheme.name,
            loadoutHatId = loadout.hatId,
            loadoutCostumeId = loadout.costumeId,
            loadoutEyewearId = loadout.eyewearId,
            loadoutTitleId = loadout.titleId,
            loadoutSkinTone = loadout.skinToneIndex.toLong(),
            loadoutHairColor = loadout.hairColorIndex.toLong(),
            ownedCosmeticIds = owned,
            giftBoardUnlockKeys = boards.map { it.tileKey },
            unlockedAchievementIds = achievements.map { it.id }
        )

        val saveProfileResult = cloudRepository.saveUserProfile(currentUserId, profile)
        if (saveProfileResult.isFailure) {
            val errMsg = saveProfileResult.exceptionOrNull()?.localizedMessage ?: "Failed to sync profile"
            _accountState.update {
                it.copy(syncStatus = CloudSyncStatus.OFFLINE_OR_ERROR, lastError = errMsg)
            }
            return false
        }

        // Upload any local recent matches that haven't been synced yet
        val scoresByMatchId = topScores.groupBy { it.matchId }
        val matchesById = recentMatches.associateBy { it.id }
        for (match in recentMatches.take(15)) {
            if (syncedMatchTimestamps.contains(match.timestampMs)) continue
            val bestHumanScore = scoresByMatchId[match.id]?.maxByOrNull { it.finalScore }
            val cloudMatch = UserCloudMatch(
                userId = currentUserId,
                playerName = bestHumanScore?.playerName ?: match.winnerName,
                winnerName = match.winnerName,
                winnerScore = match.winnerScore.toLong(),
                finalScore = (bestHumanScore?.finalScore ?: match.winnerScore).toLong(),
                strikes = (bestHumanScore?.strikes ?: 0).toLong(),
                spares = (bestHumanScore?.spares ?: 0).toLong(),
                totalStrikes = match.totalStrikes.toLong(),
                playerCount = match.playerCount.toLong(),
                bumpersUsed = bestHumanScore?.bumpersUsed ?: false,
                ballThemeName = bestHumanScore?.ballThemeName ?: "CORAL_SWIRL",
                gameMode = match.gameMode,
                frameCount = match.frameCount.toLong(),
                specialLaneId = match.specialLaneId.orEmpty(),
                playedAtMs = match.timestampMs
            )
            val uploadRes = cloudRepository.uploadUserMatch(
                userId = currentUserId,
                match = cloudMatch
            )
            if (uploadRes.isSuccess) {
                syncedMatchTimestamps.add(match.timestampMs)
            }
        }

        // Submit personal best per competitive game mode to global online leaderboards,
        // ensuring the verified source match document exists in Firestore first.
        val competitiveModes = setOf(
            GameMode.STANDARD.name,
            GameMode.QUICK_5.name,
            GameMode.SPECIAL.name,
            GameMode.KNOCKOUT.name,
            GameMode.CHALLENGE.name
        )
        val bestByMode = topScores
            .filter { competitiveModes.contains(it.gameMode) }
            .groupBy { it.gameMode }
            .mapValues { (_, list) -> list.maxByOrNull { it.finalScore } }

        for ((mode, bestEntry) in bestByMode) {
            if (bestEntry == null) continue
            val sourceMatchId = if (syncedMatchTimestamps.contains(bestEntry.timestampMs)) {
                "m_${bestEntry.timestampMs}"
            } else {
                val parentMatch = matchesById[bestEntry.matchId]
                val inferredPlayerCount = when {
                    parentMatch != null -> parentMatch.playerCount.toLong()
                    mode == GameMode.KNOCKOUT.name -> ((bestEntry.frameCount / 3) + 1).coerceIn(2, 6).toLong()
                    else -> 1L
                }
                val matchProof = UserCloudMatch(
                    userId = currentUserId,
                    playerName = bestEntry.playerName,
                    winnerName = parentMatch?.winnerName ?: bestEntry.playerName,
                    winnerScore = (parentMatch?.winnerScore ?: bestEntry.finalScore).toLong(),
                    finalScore = bestEntry.finalScore.toLong(),
                    strikes = bestEntry.strikes.toLong(),
                    spares = bestEntry.spares.toLong(),
                    totalStrikes = (parentMatch?.totalStrikes ?: bestEntry.strikes).toLong(),
                    playerCount = inferredPlayerCount,
                    bumpersUsed = bestEntry.bumpersUsed,
                    ballThemeName = bestEntry.ballThemeName,
                    gameMode = mode,
                    frameCount = bestEntry.frameCount.toLong(),
                    specialLaneId = bestEntry.specialLaneId.orEmpty(),
                    playedAtMs = bestEntry.timestampMs
                )
                val proofUpload = cloudRepository.uploadUserMatch(
                    userId = currentUserId,
                    match = matchProof
                )
                val uploadedId = proofUpload.getOrNull() ?: continue
                syncedMatchTimestamps.add(bestEntry.timestampMs)
                uploadedId
            }

            cloudRepository.submitLeaderboardScore(
                userId = currentUserId,
                entry = LeaderboardEntry(
                    userId = currentUserId,
                    displayName = displayNameClean,
                    visibility = "PUBLIC",
                    gameMode = mode,
                    highScore = bestEntry.finalScore.toLong(),
                    strikes = bestEntry.strikes.toLong(),
                    spares = bestEntry.spares.toLong(),
                    bumpersUsed = bestEntry.bumpersUsed,
                    ballThemeName = bestEntry.ballThemeName,
                    specialLaneId = bestEntry.specialLaneId.orEmpty(),
                    titleId = loadout.titleId,
                    hatId = loadout.hatId,
                    costumeId = loadout.costumeId,
                    eyewearId = loadout.eyewearId,
                    skinToneIndex = loadout.skinToneIndex.toLong(),
                    hairColorIndex = loadout.hairColorIndex.toLong(),
                    sourceMatchId = sourceMatchId
                ),
                ownedCosmeticIds = ownedSet
            )
        }

        if (loadoutChanged) {
            cloudRepository.refreshLeaderboardAvatar(
                userId = currentUserId,
                displayName = displayNameClean,
                loadout = loadout,
                ownedCosmeticIds = ownedSet
            )
        }

        _accountState.update {
            it.copy(
                syncStatus = CloudSyncStatus.SYNCED,
                lastSyncedAtMs = System.currentTimeMillis(),
                lastError = null
            )
        }
        return true
    }

    private companion object {
        const val TAG = "CloudSyncVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
