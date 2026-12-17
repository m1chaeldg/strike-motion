package com.kodersoft.games.juglr

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.CelebrationCallout
import com.kodersoft.core.model.ConfettiParticle
import com.kodersoft.core.model.MatchRewardSummary
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint

enum class JuglrGameMode(
    val label: String,
    val subtitle: String,
    val isTwoPlayer: Boolean,
    val isSplitScreen: Boolean,
    val usesLives: Boolean
) {
    ENDLESS(
        label = "Endless (Classic)",
        subtitle = "Start with 1 ball • Escalating speed & spawns until 3 lives lost",
        isTwoPlayer = false,
        isSplitScreen = false,
        usesLives = true
    ),
    TIME_ATTACK(
        label = "Time Attack (60s / 90s)",
        subtitle = "Unlimited lives • Drops deduct 50 pts & reset multiplier",
        isTwoPlayer = false,
        isSplitScreen = false,
        usesLives = false
    ),
    COOP_2P(
        label = "2-Player Co-op",
        subtitle = "Shared full-screen arena • Pass between players for 2x Pass Bonus",
        isTwoPlayer = true,
        isSplitScreen = false,
        usesLives = true
    ),
    VERSUS_2P(
        label = "2-Player Versus",
        subtitle = "Split-screen showdown • 10-hit combo sends Hazard or ball to opponent",
        isTwoPlayer = true,
        isSplitScreen = true,
        usesLives = true
    )
}

enum class JuglrTimeAttackDuration(val seconds: Int, val label: String) {
    SEC_60(60, "60s Blitz"),
    SEC_90(90, "90s Marathon")
}

enum class JuglrDifficulty(
    val label: String,
    val subtitle: String,
    val spawnRateScale: Float,
    val colliderForgiveness: Float,
    val speedScale: Float
) {
    CASUAL(
        label = "Casual",
        subtitle = "Relaxed spawns • Generous limb colliders",
        spawnRateScale = 1.22f,
        colliderForgiveness = 1.20f,
        speedScale = 0.88f
    ),
    ARCADE(
        label = "Arcade",
        subtitle = "Balanced Nex-style pace & physics",
        spawnRateScale = 1.0f,
        colliderForgiveness = 1.0f,
        speedScale = 1.0f
    ),
    PRO(
        label = "Pro Juggler",
        subtitle = "Faster waves • Precision limb hits",
        spawnRateScale = 0.82f,
        colliderForgiveness = 0.90f,
        speedScale = 1.12f
    )
}

enum class JuglrArenaTheme(
    val displayName: String,
    val skyTop: Color,
    val skyBottom: Color,
    val floorTop: Color,
    val floorBottom: Color,
    val accentColor: Color,
    val isLiveCameraAr: Boolean = false
) {
    LIVE_ROOM(
        displayName = "Live Room AR",
        skyTop = Color(0xFF0F172A),
        skyBottom = Color(0xFF1E293B),
        floorTop = Color(0xFF14B8A6),
        floorBottom = Color(0xFF0F172A),
        accentColor = ArcadeMint,
        isLiveCameraAr = true
    ),
    NEON_DOJO(
        displayName = "Neon Dojo",
        skyTop = Color(0xFF0B1026),
        skyBottom = Color(0xFF1E1B4B),
        floorTop = Color(0xFF312E81),
        floorBottom = Color(0xFF090D1F),
        accentColor = ArcadeAqua
    ),
    ROOFTOP_SUNSET(
        displayName = "Rooftop Court",
        skyTop = Color(0xFF4C1D95),
        skyBottom = Color(0xFFEA580C),
        floorTop = Color(0xFF1E293B),
        floorBottom = Color(0xFF0F172A),
        accentColor = ArcadeGold
    ),
    CYBER_ARENA(
        displayName = "Cyber Grid",
        skyTop = Color(0xFF042F2E),
        skyBottom = Color(0xFF0F172A),
        floorTop = Color(0xFF065F46),
        floorBottom = Color(0xFF022C22),
        accentColor = ArcadeMint
    )
}

enum class JuglrObjectType(
    val label: String,
    val gravityScale: Float,
    val restitution: Float,
    val basePoints: Int,
    val radiusNorm: Float,
    val isHazard: Boolean = false
) {
    STANDARD_BALL(
        label = "Beach Ball",
        gravityScale = 1.0f,
        restitution = 0.85f,
        basePoints = 10,
        radiusNorm = 0.048f
    ),
    BALLOON(
        label = "Float Balloon",
        gravityScale = 0.35f,
        restitution = 0.95f,
        basePoints = 10,
        radiusNorm = 0.058f
    ),
    HEAVY_BALL(
        label = "Medicine Ball",
        gravityScale = 1.6f,
        restitution = 0.55f,
        basePoints = 20, // 2x baseline points!
        radiusNorm = 0.050f
    ),
    SUPER_BALL(
        label = "Super Ball",
        gravityScale = 1.1f,
        restitution = 1.15f,
        basePoints = 15,
        radiusNorm = 0.036f
    ),
    BOMB(
        label = "Bomb",
        gravityScale = 1.0f,
        restitution = 0.0f,
        basePoints = 0,
        radiusNorm = 0.045f,
        isHazard = true
    ),
    GOLDEN_STAR(
        label = "Golden Star",
        gravityScale = 0.8f,
        restitution = 0.90f,
        basePoints = 25,
        radiusNorm = 0.050f
    )
}

enum class JuglrPowerUpType(
    val label: String,
    val durationSec: Float,
    val accentColor: Color
) {
    SLOW_MO(
        label = "Slow-Mo",
        durationSec = 5.0f,
        accentColor = ArcadeAqua
    ),
    GIANT_HANDS(
        label = "Giant Hands",
        durationSec = 8.0f,
        accentColor = ArcadeCoral
    ),
    FLOOR_TRAMPOLINE(
        label = "Floor Trampoline",
        durationSec = 6.0f,
        accentColor = ArcadeMint
    )
}

enum class JuglrBodyPart(
    val label: String,
    val multiplier: Int,
    val calloutLabel: String?,
    val badgeColor: Color
) {
    HAND_FOREARM(
        label = "Hand",
        multiplier = 1,
        calloutLabel = null,
        badgeColor = ArcadeAqua
    ),
    HEAD_SHOULDER(
        label = "Head",
        multiplier = 2,
        calloutLabel = "HEADER!",
        badgeColor = ArcadeGold
    ),
    KNEE_FOOT(
        label = "Knee/Foot",
        multiplier = 3,
        calloutLabel = "HACKY SACK!",
        badgeColor = ArcadeMint
    ),
    TRAMPOLINE(
        label = "Trampoline",
        multiplier = 1,
        calloutLabel = "BOUNCE SAVE!",
        badgeColor = ArcadeMint
    )
}

data class JuglrBodyCollider(
    val id: String,
    val playerSlot: Int, // 1 or 2
    val bodyPart: JuglrBodyPart,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val radiusNorm: Float,
    val vx: Float,
    val vy: Float
) {
    val speedNorm: Float
        get() = kotlin.math.hypot(vx, vy)
}

data class JuglrSilhouetteJoint(
    val x: Float,
    val y: Float
)

data class JuglrSilhouetteRig(
    val playerSlot: Int,
    val accentColor: Color,
    val head: JuglrSilhouetteJoint? = null,
    val headRadius: Float = 0.042f,
    val leftShoulder: JuglrSilhouetteJoint? = null,
    val rightShoulder: JuglrSilhouetteJoint? = null,
    val leftElbow: JuglrSilhouetteJoint? = null,
    val rightElbow: JuglrSilhouetteJoint? = null,
    val leftHand: JuglrSilhouetteJoint? = null,
    val rightHand: JuglrSilhouetteJoint? = null,
    val leftHip: JuglrSilhouetteJoint? = null,
    val rightHip: JuglrSilhouetteJoint? = null,
    val leftKnee: JuglrSilhouetteJoint? = null,
    val rightKnee: JuglrSilhouetteJoint? = null,
    val leftFoot: JuglrSilhouetteJoint? = null,
    val rightFoot: JuglrSilhouetteJoint? = null,
    val giantHandsActive: Boolean = false
)

data class JuglrObjectEntity(
    val id: Long,
    val type: JuglrObjectType,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radiusNorm: Float,
    val rotationDeg: Float = 0f,
    val angularVelDeg: Float = 0f,
    val driftPhase: Float = 0f,
    val goldenBounces: Int = 0, // 0..2; 3rd pops for +500 or Power-Up!
    val lastTouchPlayerSlot: Int = 0, // 0 = none, 1 = P1, 2 = P2
    val lastHitAtMs: Long = 0L,
    val zoneOwner: Int = 0, // 0 = shared, 1 = P1 left half, 2 = P2 right half
    val bounceCount: Int = 0,
    val trail: List<Pair<Float, Float>> = emptyList()
)

data class JuglrPowerUpEntity(
    val id: Long,
    val type: JuglrPowerUpType,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radiusNorm: Float = 0.046f,
    val bobPhase: Float = 0f,
    val zoneOwner: Int = 0
)

data class JuglrParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val color: Color,
    val alpha: Float = 1f,
    val rotation: Float = 0f
)

data class JuglrRingEffect(
    val x: Float,
    val y: Float,
    val progress: Float = 0f,
    val maxRadiusNorm: Float,
    val color: Color
)

data class JuglrPopupEffect(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val subtext: String? = null,
    val color: Color,
    val progress: Float = 0f
)

data class JuglrPlayerState(
    val slotNumber: Int,
    val name: String,
    val loadout: BowlerLoadout = BowlerLoadout(),
    val accentColor: Color = ArcadeAqua,
    val score: Int = 0,
    val lives: Int = 3,
    val comboCount: Int = 0,
    val bestCombo: Int = 0,
    val totalBounces: Int = 0,
    val headerCount: Int = 0,
    val hackySackCount: Int = 0,
    val flowBonuses: Int = 0,
    val passBonuses: Int = 0,
    val goldenStarsPopped: Int = 0,
    val flowChain: List<JuglrBodyPart> = emptyList()
) {
    val streakMultiplier: Int
        get() = when {
            comboCount >= 30 -> 5
            comboCount >= 20 -> 3
            comboCount >= 10 -> 2
            else -> 1
        }
}

data class JuglrMotionState(
    val isBodyFramed: Boolean = false,
    val p2BodyFramed: Boolean = false,
    val isFullBodyVisible: Boolean = false,
    val framingHint: String = "Step back so hands, head & knees are visible!",
    val pose: PoseSnapshot? = null,
    val p2Pose: PoseSnapshot? = null,
    val isTouchFallback: Boolean = false,
    val colliders: List<JuglrBodyCollider> = emptyList(),
    val silhouettes: List<JuglrSilhouetteRig> = emptyList()
)

enum class JuglrMatchPhase {
    COUNTDOWN,
    PLAYING,
    MATCH_COMPLETE
}

data class JuglrSetupConfig(
    val mode: JuglrGameMode = JuglrGameMode.ENDLESS,
    val timeAttackDuration: JuglrTimeAttackDuration = JuglrTimeAttackDuration.SEC_60,
    val difficulty: JuglrDifficulty = JuglrDifficulty.ARCADE,
    val theme: JuglrArenaTheme = JuglrArenaTheme.NEON_DOJO,
    val lastVirtualTheme: JuglrArenaTheme = JuglrArenaTheme.NEON_DOJO,
    val playerNames: List<String> = listOf("Player 1", "Player 2"),
    val playerLoadouts: List<BowlerLoadout> = listOf(
        BowlerLoadout(),
        BowlerLoadout(skinToneIndex = 2, hairColorIndex = 1)
    )
)

data class JuglrUiState(
    val config: JuglrSetupConfig = JuglrSetupConfig(),
    val phase: JuglrMatchPhase = JuglrMatchPhase.COUNTDOWN,
    val isPaused: Boolean = false,
    val countdownSeconds: Int = 3,
    val timeRemainingSec: Float = 60f,
    val totalElapsedSec: Float = 0f,
    val currentSpeedScale: Float = 1.0f,
    val currentGravityScale: Float = 1.0f,
    val players: List<JuglrPlayerState> = listOf(JuglrPlayerState(slotNumber = 1, name = "Player 1")),
    val objects: List<JuglrObjectEntity> = emptyList(),
    val powerUps: List<JuglrPowerUpEntity> = emptyList(),
    val particles: List<JuglrParticle> = emptyList(),
    val rings: List<JuglrRingEffect> = emptyList(),
    val popups: List<JuglrPopupEffect> = emptyList(),
    val confetti: List<ConfettiParticle> = emptyList(),
    val slowMoRemainingSec: Float = 0f,
    val giantHandsRemainingSec: Float = 0f,
    val trampolineRemainingSec: Float = 0f,
    val screenShake: Float = 0f,
    val motion: JuglrMotionState = JuglrMotionState(),
    val callout: CelebrationCallout? = null,
    val lastMatchReward: MatchRewardSummary? = null,
    val statusBanner: String = "Keep balls aloft with hands, head & knees!",
    val overheadHoldProgress: Float = 0f,
    val exitHomeHoldProgress: Float = 0f
) {
    val primaryPlayer: JuglrPlayerState
        get() = players.firstOrNull() ?: JuglrPlayerState(1, "Player 1")

    val teamScore: Int
        get() = players.sumOf { it.score }

    val teamLives: Int
        get() = primaryPlayer.lives

    val activePowerUpSummary: String?
        get() = buildList {
            if (slowMoRemainingSec > 0f) add("SLOW-MO ${kotlin.math.ceil(slowMoRemainingSec).toInt()}s")
            if (giantHandsRemainingSec > 0f) add("GIANT HANDS ${kotlin.math.ceil(giantHandsRemainingSec).toInt()}s")
            if (trampolineRemainingSec > 0f) add("TRAMPOLINE ${kotlin.math.ceil(trampolineRemainingSec).toInt()}s")
        }.takeIf { it.isNotEmpty() }?.joinToString(" • ")
}
