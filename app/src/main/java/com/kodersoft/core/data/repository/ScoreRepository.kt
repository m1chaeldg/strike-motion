package com.kodersoft.core.data

import com.kodersoft.core.model.AchievementId
import com.kodersoft.core.model.BallTheme
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.GameMode
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.MatchConfig
import com.kodersoft.core.model.MatchScorecardDetail
import com.kodersoft.core.model.PlayerAvatar
import com.kodersoft.core.model.PlayerMatchState
import com.kodersoft.core.model.PlayerScorecardEntry
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

/**
 * Coordinates persistence for bowling matches, bowler profiles, career wallet, cosmetics,
 * and arcade mini-game match records.
 */
class ScoreRepository(private val dao: BowlingDao) {

    val topScores: Flow<List<PlayerScoreEntity>> = dao.getTopScores()
    val allPlayerScores: Flow<List<PlayerScoreEntity>> = dao.observeAllPlayerScores()
    val recentMatches: Flow<List<MatchRecordEntity>> = dao.getRecentMatches()
    val courtMatches: Flow<List<CourtMatchRecordEntity>> = dao.observeCourtMatches()
    val soccerMatches: Flow<List<SoccerMatchRecordEntity>> = dao.observeSoccerMatches()
    val balloonMatches: Flow<List<BalloonMatchRecordEntity>> = dao.observeBalloonMatches()
    val juglrMatches: Flow<List<JuglrMatchRecordEntity>> = dao.observeJuglrMatches()
    val paddleSmashMatches: Flow<List<PaddleSmashMatchRecordEntity>> = dao.observePaddleSmashMatches()
    val bladeOrchardMatches: Flow<List<BladeOrchardMatchRecordEntity>> = dao.observeBladeOrchardMatches()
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
        val defaults = defaultBowlerProfiles(player1Name, player1Loadout)
        val missing = defaults.filter { it.slotIndex !in existing }
        if (missing.isNotEmpty()) {
            dao.upsertBowlerProfiles(missing)
        }
        return dao.getBowlerProfilesOnce()
    }

    private fun defaultBowlerProfiles(
        player1Name: String?,
        player1Loadout: BowlerLoadout
    ): List<BowlerProfileEntity> {
        data class SlotPreset(
            val slot: Int,
            val name: String,
            val ball: BallTheme,
            val avatar: PlayerAvatar,
            val skin: Int,
            val hair: Int
        )

        val slot1 = BowlerProfileEntity(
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
        )
        val presets = listOf(
            SlotPreset(2, "Player 2", BallTheme.AQUA_WAVE, PlayerAvatar.BOLT, skin = 2, hair = 1),
            SlotPreset(3, "Player 3", BallTheme.SOLAR_GOLD, PlayerAvatar.WAVE, skin = 0, hair = 2),
            SlotPreset(4, "Player 4", BallTheme.BERRY_POP, PlayerAvatar.MINT, skin = 3, hair = 3),
            SlotPreset(5, "Player 5", BallTheme.MINT_TURBO, PlayerAvatar.STAR, skin = 4, hair = 0),
            SlotPreset(6, "Player 6", BallTheme.CORAL_SWIRL, PlayerAvatar.CROWN, skin = 1, hair = 4)
        )
        return listOf(slot1) + presets.map { preset ->
            BowlerProfileEntity(
                slotIndex = preset.slot,
                name = preset.name,
                ballThemeName = preset.ball.name,
                avatarName = preset.avatar.name,
                handednessName = Handedness.RIGHT.name,
                bumpersEnabled = false,
                costumeId = "costume_classic_polo",
                skinToneIndex = preset.skin,
                hairColorIndex = preset.hair
            )
        }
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
                ballTheme = BallTheme.entries.firstOrNull { it.name == row.ballThemeName }
                    ?: BallTheme.CORAL_SWIRL,
                loadout = ScorecardSerializer.decodeLoadout(row.loadoutJson),
                handedness = Handedness.entries.firstOrNull { it.name == row.handednessName }
                    ?: Handedness.RIGHT,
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

    suspend fun updateWallet(
        transform: (CareerWalletEntity) -> CareerWalletEntity
    ): CareerWalletEntity {
        val current = ensureWalletInitialized()
        val updated = transform(current)
        dao.upsertWallet(updated)
        return updated
    }

    suspend fun grantCosmetic(itemId: String): Boolean =
        dao.insertOwnedCosmetic(OwnedCosmeticEntity(itemId = itemId)) != -1L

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
        val winner = resolveMatchWinner(players, config.mode)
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
        dao.insertPlayerScores(
            players.map { p ->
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
        )

        updateHumanBowlerProfiles(players, winner, config.mode, now)
        updateWallet { current ->
            current.copy(
                careerMatches = current.careerMatches + 1,
                careerStrikes = current.careerStrikes + matchStrikes
            )
        }
        pruneOldMatches(now)
        return now
    }

    private fun resolveMatchWinner(
        players: List<PlayerMatchState>,
        mode: GameMode
    ): PlayerMatchState {
        return if (mode == GameMode.KNOCKOUT) {
            players.sortedWith(
                compareBy<PlayerMatchState> { it.isEliminated }
                    .thenByDescending { it.totalScore }
            ).first()
        } else {
            players.maxByOrNull { it.totalScore } ?: players.first()
        }
    }

    private suspend fun updateHumanBowlerProfiles(
        players: List<PlayerMatchState>,
        winner: PlayerMatchState,
        mode: GameMode,
        now: Long
    ) {
        val winningScore = winner.totalScore
        val isMultiPlayer = players.size > 1
        players.filter { !it.isAi && it.id in 1..6 }.forEach { player ->
            val existing = dao.getBowlerProfile(player.id)
            val isWin = if (isMultiPlayer) {
                if (mode == GameMode.KNOCKOUT) !player.isEliminated && player.id == winner.id
                else player.totalScore == winningScore
            } else {
                player.totalScore >= 120
            }
            val encodedCal = if (player.calibration.isCalibrated) {
                ScorecardSerializer.encodeBodyCalibration(player.calibration)
            } else {
                existing?.poseSignatureJson ?: ""
            }
            val updatedProfile = BowlerProfileEntity(
                slotIndex = player.id,
                name = player.name,
                ballThemeName = player.ballTheme.name,
                avatarName = player.avatar.name,
                handednessName = player.handedness.name,
                bumpersEnabled = player.bumpersEnabled,
                hatId = player.loadout.hatId,
                costumeId = player.loadout.costumeId,
                eyewearId = player.loadout.eyewearId,
                titleId = player.loadout.titleId,
                skinToneIndex = player.loadout.skinToneIndex,
                hairColorIndex = player.loadout.hairColorIndex,
                matchesPlayed = (existing?.matchesPlayed ?: 0) + 1,
                highScore = maxOf(existing?.highScore ?: 0, player.totalScore),
                totalPins = (existing?.totalPins ?: 0) + player.totalScore,
                totalStrikes = (existing?.totalStrikes ?: 0) + player.strikes,
                totalSpares = (existing?.totalSpares ?: 0) + player.spares,
                wins = (existing?.wins ?: 0) + if (isWin) 1 else 0,
                updatedAtMs = now,
                poseSignatureJson = encodedCal
            )
            dao.upsertBowlerProfile(updatedProfile)
        }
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
        val normalizedLaneId = specialLaneId?.takeIf { it.isNotBlank() }
        val matchId = dao.insertMatch(
            MatchRecordEntity(
                timestampMs = timestampMs,
                playerCount = playerCount,
                winnerName = winnerName,
                winnerScore = winnerScore,
                totalStrikes = totalStrikes,
                gameMode = gameMode,
                frameCount = frameCount,
                specialLaneId = normalizedLaneId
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
                    specialLaneId = normalizedLaneId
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
}
