package com.kodersoft.games.bowling

import com.kodersoft.core.data.BowlerProfileEntity
import com.kodersoft.core.data.ScoreRepository
import com.kodersoft.core.data.ScorecardSerializer
import com.kodersoft.core.data.SettingsRepository
import com.kodersoft.core.model.AiSkillLevel
import com.kodersoft.core.model.BallTheme
import com.kodersoft.core.model.BodyCalibration
import com.kodersoft.core.model.CosmeticCatalog
import com.kodersoft.core.model.DifficultyLevel
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PlayerAvatar
import com.kodersoft.core.model.PlayerSetupDraft

/**
 * Handles bowler profile defaults, setup draft mapping, and body calibration persistence.
 */
class BowlingProfileDelegate(
    private val settingsRepository: SettingsRepository,
    private val scoreRepository: ScoreRepository
) {
    suspend fun persistCalibration(slot: Int, calibration: BodyCalibration) {
        if (slot == 1) {
            settingsRepository.saveCalibration(calibration)
        }
        val existing = scoreRepository.getBowlerProfile(slot) ?: defaultProfileEntityForSlot(slot, DifficultyLevel.NORMAL)
        scoreRepository.saveBowlerProfile(
            existing.copy(
                handednessName = calibration.dominantHand.name,
                poseSignatureJson = ScorecardSerializer.encodeBodyCalibration(calibration)
            )
        )
    }

    suspend fun clearCalibration(slot: Int) {
        if (slot == 1) {
            settingsRepository.clearCalibration()
        }
        val existing = scoreRepository.getBowlerProfile(slot)
        if (existing != null) {
            scoreRepository.saveBowlerProfile(existing.copy(poseSignatureJson = ""))
        }
    }

    suspend fun seedDefaultPlayerName(trimmedName: String) {
        val p1 = scoreRepository.getBowlerProfile(1)
        if (p1 == null) {
            scoreRepository.ensureDefaultProfilesInitialized(player1Name = trimmedName)
        } else if (p1.name == "Player 1") {
            scoreRepository.saveBowlerProfile(p1.copy(name = trimmedName))
        }
    }

    suspend fun persistHumanProfileField(
        playerId: Int,
        difficulty: DifficultyLevel,
        transform: (BowlerProfileEntity) -> BowlerProfileEntity
    ) {
        val current = scoreRepository.getBowlerProfile(playerId) ?: defaultProfileEntityForSlot(playerId, difficulty)
        scoreRepository.saveBowlerProfile(transform(current))
    }

    fun toSetupDraft(entity: BowlerProfileEntity, defaultAiSkill: AiSkillLevel): PlayerSetupDraft {
        val unlockedBall = BallTheme.entries.firstOrNull { it.name == entity.ballThemeName } ?: BallTheme.CORAL_SWIRL
        val resolvedAvatar = PlayerAvatar.entries.firstOrNull { it.name == entity.avatarName } ?: PlayerAvatar.STRIKER
        val resolvedHand = Handedness.entries.firstOrNull { it.name == entity.handednessName } ?: Handedness.RIGHT
        return PlayerSetupDraft(
            id = entity.slotIndex,
            name = entity.name,
            ballTheme = unlockedBall,
            avatar = resolvedAvatar,
            loadout = entity.toLoadout(),
            handedness = resolvedHand,
            bumpersEnabled = entity.bumpersEnabled,
            isAi = false,
            aiSkill = defaultAiSkill,
            profileStats = entity.toStats(),
            calibration = entity.toCalibration()
        )
    }

    fun defaultDraftForSlot(slot: Int, difficulty: DifficultyLevel): PlayerSetupDraft {
        val balls = listOf(
            BallTheme.CORAL_SWIRL,
            BallTheme.AQUA_WAVE,
            BallTheme.SOLAR_GOLD,
            BallTheme.BERRY_POP,
            BallTheme.MINT_TURBO,
            BallTheme.CORAL_SWIRL
        )
        val avatars = listOf(
            PlayerAvatar.STRIKER,
            PlayerAvatar.BOLT,
            PlayerAvatar.WAVE,
            PlayerAvatar.MINT,
            PlayerAvatar.STAR,
            PlayerAvatar.CROWN
        )
        val idx = (slot - 1).coerceIn(0, 5)
        return PlayerSetupDraft(
            id = slot,
            name = "Player $slot",
            ballTheme = balls[idx],
            avatar = avatars[idx],
            loadout = CosmeticCatalog.presetLoadoutForPlayer(avatars[idx], isAi = false),
            handedness = Handedness.RIGHT,
            bumpersEnabled = difficulty.defaultBumpers,
            isAi = false,
            aiSkill = difficulty.defaultAiSkill
        )
    }

    fun defaultProfileEntityForSlot(slot: Int, difficulty: DifficultyLevel): BowlerProfileEntity {
        val d = defaultDraftForSlot(slot, difficulty)
        return BowlerProfileEntity(
            slotIndex = slot,
            name = d.name,
            ballThemeName = d.ballTheme.name,
            avatarName = d.avatar.name,
            handednessName = d.handedness.name,
            bumpersEnabled = d.bumpersEnabled,
            hatId = d.loadout.hatId,
            costumeId = d.loadout.costumeId,
            eyewearId = d.loadout.eyewearId,
            titleId = d.loadout.titleId,
            skinToneIndex = d.loadout.skinToneIndex,
            hairColorIndex = d.loadout.hairColorIndex
        )
    }
}
