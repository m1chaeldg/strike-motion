package com.kodersoft.games.court

import com.kodersoft.core.model.AiSkillLevel
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.CosmeticCatalog
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PlayerAvatar
import kotlin.math.abs
import kotlin.math.sign
import kotlin.random.Random

/**
 * Pure AI positioning, shot selection, and roster construction helpers for [CourtViewModel].
 */
internal object CourtAiAndRosterHelper {

    fun movePlayersInRally(
        players: List<CourtPlayerState>,
        proj: ProjectileState,
        isDoubles: Boolean,
        isTouchMode: Boolean,
        lastBodyCenterNorm: Float,
        lastP2BodyCenterNorm: Float,
        aiMoveSpeed: Float,
        dt: Float
    ): List<CourtPlayerState> {
        val hw = CourtPhysicsEngine.halfWidthFor(isDoubles) * 0.90f
        return players.map { p ->
            val desiredX = computeDesiredX(
                p = p,
                proj = proj,
                isDoubles = isDoubles,
                isTouchMode = isTouchMode,
                lastBodyCenterNorm = lastBodyCenterNorm,
                lastP2BodyCenterNorm = lastP2BodyCenterNorm,
                hw = hw
            )
            val baseZ = if (p.team == CourtTeam.PLAYER) {
                if (p.isFrontNetPlayer) 0.24f else 0.08f
            } else {
                if (p.isFrontNetPlayer) 0.76f else 0.92f
            }
            val desiredZ = if (!isDoubles) {
                when {
                    p.team == CourtTeam.PLAYER && proj.lastHitterTeam == CourtTeam.OPPONENT ->
                        proj.predictedLandingZ.coerceIn(0.08f, 0.34f)
                    p.team == CourtTeam.OPPONENT && proj.lastHitterTeam == CourtTeam.PLAYER ->
                        proj.predictedLandingZ.coerceIn(0.66f, 0.92f)
                    else -> baseZ
                }
            } else {
                baseZ
            }

            val speed = if (p.isHuman) 2.8f else aiMoveSpeed
            val maxStep = speed * dt
            val dx = desiredX - p.x
            val dz = desiredZ - p.z
            val nextX = if (abs(dx) <= maxStep) desiredX else p.x + sign(dx) * maxStep
            val nextZ = if (abs(dz) <= maxStep * 0.45f) desiredZ else p.z + sign(dz) * maxStep * 0.45f
            p.copy(x = nextX, z = nextZ, targetX = desiredX, targetZ = desiredZ)
        }
    }

    private fun computeDesiredX(
        p: CourtPlayerState,
        proj: ProjectileState,
        isDoubles: Boolean,
        isTouchMode: Boolean,
        lastBodyCenterNorm: Float,
        lastP2BodyCenterNorm: Float,
        hw: Float
    ): Float {
        val chasingOpponentShot = (p.team == CourtTeam.PLAYER && proj.lastHitterTeam == CourtTeam.OPPONENT) ||
            (p.team == CourtTeam.OPPONENT && proj.lastHitterTeam == CourtTeam.PLAYER)

        if (chasingOpponentShot) {
            if (!isDoubles) return proj.predictedLandingX.coerceIn(-hw, hw)
            val isRightShot = proj.predictedLandingX >= 0f
            return if ((p.isFrontNetPlayer && isRightShot) || (!p.isFrontNetPlayer && !isRightShot)) {
                proj.predictedLandingX.coerceIn(-hw, hw)
            } else if (p.isFrontNetPlayer) {
                0.42f
            } else {
                -0.42f
            }
        }

        if (p.team == CourtTeam.PLAYER) {
            if (p.isHuman && !isTouchMode) {
                val centerNorm = if (p.id == 2) lastP2BodyCenterNorm else lastBodyCenterNorm
                return if (isDoubles) {
                    val base = if (p.isFrontNetPlayer) 0.40f else -0.40f
                    (base + (centerNorm - 0.5f) * 0.45f).coerceIn(-hw, hw)
                } else {
                    ((centerNorm - 0.5f) * 1.1f).coerceIn(-0.6f, 0.6f)
                }
            }
            return if (isDoubles) if (p.isFrontNetPlayer) 0.40f else -0.40f else 0f
        }

        if (p.isHuman && !isTouchMode) {
            return (-((lastP2BodyCenterNorm - 0.5f) * 1.1f)).coerceIn(-0.6f, 0.6f)
        }
        return if (isDoubles) if (p.isFrontNetPlayer) 0.38f else -0.38f else 0f
    }

    fun pickEligibleAiHitter(
        players: List<CourtPlayerState>,
        proj: ProjectileState,
        isDoubles: Boolean
    ): CourtPlayerState? {
        val candidates = players.filter { !it.isHuman && it.team != proj.lastHitterTeam }
        if (candidates.isEmpty()) return null
        return if (isDoubles) {
            candidates.minByOrNull { abs(it.x - proj.x) + abs(it.z - proj.z) }
        } else {
            candidates.first()
        }
    }

    fun buildAiShotImpulse(
        hitter: CourtPlayerState,
        proj: ProjectileState,
        cfg: CourtSetupConfig
    ): RacketSwingImpulse {
        val hw = if (cfg.playMode.isDoubles) 0.90f else 0.74f
        val cornerBias = if (Random.nextBoolean()) 1f else -1f
        val spread = when (hitter.aiSkill) {
            AiSkillLevel.EASY -> 0.48f
            AiSkillLevel.NORMAL -> 0.72f
            AiSkillLevel.HARD -> 0.88f
        }
        val targetX = (cornerBias * spread * hw + (Random.nextFloat() - 0.5f) * 0.25f).coerceIn(-hw, hw)

        val roll = Random.nextFloat()
        val shotType = when {
            proj.isSmashChance && hitter.aiSkill != AiSkillLevel.EASY && roll < 0.48f -> ShotType.SMASH
            proj.y >= 1.65f && roll < 0.28f -> ShotType.SMASH
            roll < 0.16f -> ShotType.DROP_SHOT
            roll < 0.30f -> ShotType.LOB_CLEAR
            targetX > hitter.x -> ShotType.FOREHAND
            else -> ShotType.BACKHAND
        }

        val speedNorm = when (hitter.aiSkill) {
            AiSkillLevel.EASY -> 0.50f + Random.nextFloat() * 0.16f
            AiSkillLevel.NORMAL -> 0.64f + Random.nextFloat() * 0.18f
            AiSkillLevel.HARD -> 0.76f + Random.nextFloat() * 0.18f
        }

        val spinRoll = Random.nextFloat()
        val (spinY, spinType) = when (shotType) {
            ShotType.SMASH -> 0.16f to ShotSpinType.FLAT
            ShotType.DROP_SHOT -> -0.62f to ShotSpinType.SLICE
            ShotType.LOB_CLEAR -> 0.30f to ShotSpinType.TOPSPIN
            else -> when {
                hitter.aiSkill == AiSkillLevel.EASY -> 0.12f to ShotSpinType.FLAT
                spinRoll < 0.55f -> {
                    val top = if (hitter.aiSkill == AiSkillLevel.HARD) 0.72f else 0.48f
                    top to ShotSpinType.TOPSPIN
                }
                spinRoll < 0.80f -> -0.50f to ShotSpinType.SLICE
                else -> 0.08f to ShotSpinType.FLAT
            }
        }

        return RacketSwingImpulse(
            aimX = targetX,
            speedNorm = speedNorm.coerceIn(0.45f, 1.08f),
            shotType = shotType,
            isOverhead = shotType == ShotType.SMASH,
            spinY = spinY,
            spinType = spinType
        )
    }

    fun buildRoster(cfg: CourtSetupConfig, player1Loadout: BowlerLoadout): List<CourtPlayerState> {
        val aiSkill = cfg.difficulty.defaultAiSkill
        if (!cfg.playMode.isDoubles) {
            val isLocalPvp = cfg.playMode.isLocalPvp
            val opponentName = if (isLocalPvp) {
                cfg.player2Name.ifBlank { "Player 2" }
            } else {
                when (aiSkill) {
                    AiSkillLevel.EASY -> "Rookie Bot"
                    AiSkillLevel.NORMAL -> "Ace Bot"
                    AiSkillLevel.HARD -> "Legend Bot"
                }
            }
            return listOf(
                CourtPlayerState(
                    id = 1,
                    name = cfg.player1Name.ifBlank { "Player 1" },
                    team = CourtTeam.PLAYER,
                    isHuman = true,
                    isFrontNetPlayer = false,
                    loadout = player1Loadout,
                    racketTheme = cfg.player1Racket,
                    handedness = cfg.player1Handedness,
                    x = 0f,
                    z = 0.08f
                ),
                CourtPlayerState(
                    id = 2,
                    name = opponentName,
                    team = CourtTeam.OPPONENT,
                    isHuman = isLocalPvp,
                    isFrontNetPlayer = false,
                    loadout = if (isLocalPvp) {
                        CosmeticCatalog.presetLoadoutForPlayer(PlayerAvatar.WAVE, isAi = false)
                    } else {
                        CosmeticCatalog.presetLoadoutForPlayer(PlayerAvatar.CROWN, isAi = true)
                    },
                    racketTheme = if (isLocalPvp) cfg.player2Racket else RacketTheme.BERRY_PULSE,
                    handedness = if (isLocalPvp) cfg.player2Handedness else Handedness.RIGHT,
                    aiSkill = aiSkill,
                    x = 0f,
                    z = 0.92f
                )
            )
        }

        val is2PCoop = cfg.playMode == CourtPlayMode.DOUBLES_COOP
        return listOf(
            CourtPlayerState(
                id = 1,
                name = cfg.player1Name.ifBlank { "Player 1" },
                team = CourtTeam.PLAYER,
                isHuman = true,
                isFrontNetPlayer = false,
                loadout = player1Loadout,
                racketTheme = cfg.player1Racket,
                handedness = cfg.player1Handedness,
                x = -0.38f,
                z = 0.09f
            ),
            CourtPlayerState(
                id = 2,
                name = if (is2PCoop) cfg.player2Name.ifBlank { "Player 2" } else "Partner Bot",
                team = CourtTeam.PLAYER,
                isHuman = is2PCoop,
                isFrontNetPlayer = true,
                loadout = if (is2PCoop) {
                    CosmeticCatalog.presetLoadoutForPlayer(PlayerAvatar.WAVE, isAi = false)
                } else {
                    CosmeticCatalog.presetLoadoutForPlayer(PlayerAvatar.BOLT, isAi = true)
                },
                racketTheme = cfg.player2Racket,
                handedness = cfg.player2Handedness,
                aiSkill = aiSkill,
                x = 0.38f,
                z = 0.24f
            ),
            CourtPlayerState(
                id = 3,
                name = "Rival A",
                team = CourtTeam.OPPONENT,
                isHuman = false,
                isFrontNetPlayer = false,
                loadout = CosmeticCatalog.presetLoadoutForPlayer(PlayerAvatar.STAR, isAi = true),
                racketTheme = RacketTheme.BERRY_PULSE,
                aiSkill = aiSkill,
                x = -0.38f,
                z = 0.91f
            ),
            CourtPlayerState(
                id = 4,
                name = "Rival B",
                team = CourtTeam.OPPONENT,
                isHuman = false,
                isFrontNetPlayer = true,
                loadout = CosmeticCatalog.presetLoadoutForPlayer(PlayerAvatar.FLAME, isAi = true),
                racketTheme = RacketTheme.GOLD_CROWN,
                aiSkill = aiSkill,
                x = 0.38f,
                z = 0.76f
            )
        )
    }

    fun positionPlayersForServe(
        players: List<CourtPlayerState>,
        servingTeam: CourtTeam,
        serveFromRight: Boolean,
        isDoubles: Boolean
    ): List<CourtPlayerState> {
        val serveX = if (serveFromRight) 0.38f else -0.38f
        return players.map { p ->
            val x = if (!isDoubles) {
                if (p.team == servingTeam) {
                    if (p.team == CourtTeam.PLAYER) serveX else -serveX
                } else {
                    if (p.team == CourtTeam.PLAYER) -serveX * 0.85f else serveX * 0.85f
                }
            } else {
                if (p.isFrontNetPlayer) 0.42f else -0.42f
            }
            p.copy(x = x, targetX = x, swingAnimProgress = 0f, isSmashPose = false)
        }
    }

    fun resetBallForServe(
        players: List<CourtPlayerState>,
        servingTeam: CourtTeam,
        servingPlayerSlot: Int = 1
    ): ProjectileState {
        val server = if (servingTeam == CourtTeam.PLAYER) {
            players.firstOrNull { it.team == CourtTeam.PLAYER && it.id == servingPlayerSlot }
                ?: players.firstOrNull { it.team == CourtTeam.PLAYER && !it.isFrontNetPlayer }
                ?: players.first { it.team == servingTeam }
        } else {
            players.firstOrNull { it.team == servingTeam && !it.isFrontNetPlayer }
                ?: players.first { it.team == servingTeam }
        }
        return ProjectileState(
            x = server.x,
            y = 1.05f,
            z = server.z,
            isInFlight = false,
            lastHitterTeam = servingTeam
        )
    }
}
