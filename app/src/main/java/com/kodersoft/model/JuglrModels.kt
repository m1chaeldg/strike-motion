package com.kodersoft.model

enum class JuglrArenaTheme(val label: String, val subtitle: String) {
    NEON_ARCADE("Neon Arcade", "Glowing cyber grid & high-contrast HUD"),
    ROOFTOP_SUNSET("Rooftop Sunset", "Golden-hour skyline & warm bounce trails"),
    CYBER_DOJO("Cyber Dojo", "Crisp cyan-magenta training arena")
}

enum class JuglrPhase(
    val label: String,
    val startTimeSec: Float,
    val spawnIntervalSec: Float,
    val maxActiveObjects: Int
) {
    WARM_UP("WARM-UP", 0f, 15f, 1),
    RHYTHM("RHYTHM", 20f, 12f, 3),
    JUGGLER("JUGGLER", 60f, 10f, 4),
    CHAOS("CHAOS", 120f, 8f, 6)
}

enum class JuglrObjectKind(
    val label: String,
    val gravityScale: Float,
    val bounceScale: Float,
    val radiusSh: Float,
    val basePoints: Int,
    val isHazard: Boolean = false,
    val isPowerUp: Boolean = false
) {
    STANDARD_BALL("Standard", 1.0f, 1.0f, 0.046f, 100),
    BALLOON("Balloon", 0.36f, 0.92f, 0.058f, 75),
    SUPER_BALL("Super Ball", 1.05f, 1.32f, 0.038f, 150),
    HEAVY_BALL("Heavy Ball", 1.48f, 0.86f, 0.054f, 220),
    BOMB("Bomb", 0.92f, 1.0f, 0.046f, 0, isHazard = true),
    POWER_UP_HEART("Extra Heart", 0.55f, 1.0f, 0.044f, 150, isPowerUp = true),
    POWER_UP_FEVER("2x Fever", 0.55f, 1.0f, 0.044f, 150, isPowerUp = true)
}

enum class JuglrLimbKind(
    val calloutTag: String,
    val baseBonus: Int,
    val isPassive: Boolean = false
) {
    HEAD("HEAD", 200),
    HAND_LEFT("HAND", 100),
    HAND_RIGHT("HAND", 100),
    ARM_LEFT("ARM", 120),
    ARM_RIGHT("ARM", 120),
    TORSO("CHEST", 50, isPassive = true),
    KNEE_LEFT("KNEE", 300),
    KNEE_RIGHT("KNEE", 300),
    FOOT_LEFT("FOOT", 350),
    FOOT_RIGHT("FOOT", 350)
}

sealed interface JuglrCollider {
    val limb: JuglrLimbKind
    val vx: Float
    val vy: Float

    data class Circle(
        override val limb: JuglrLimbKind,
        val x: Float,
        val y: Float,
        val radius: Float,
        override val vx: Float = 0f,
        override val vy: Float = 0f
    ) : JuglrCollider

    data class Capsule(
        override val limb: JuglrLimbKind,
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float,
        val radius: Float,
        override val vx: Float = 0f,
        override val vy: Float = 0f
    ) : JuglrCollider
}

data class JuglrObject(
    val id: Long,
    val kind: JuglrObjectKind,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float = kind.radiusSh,
    val rotationDeg: Float = 0f,
    val spinDegPerSec: Float = 90f,
    val limbCooldowns: Map<JuglrLimbKind, Float> = emptyMap(),
    val spawnGraceSec: Float = 0.35f
)

data class JuglrParticle(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val colorHex: Long,
    val lifeSec: Float,
    val maxLifeSec: Float
)

data class JuglrFloatingText(
    val id: Long,
    val text: String,
    val x: Float,
    val y: Float,
    val colorHex: Long,
    val lifeSec: Float,
    val maxLifeSec: Float
)

enum class JuglrMatchPhase {
    CALIBRATING,
    PLAYING,
    PAUSED,
    GAME_OVER
}

data class JuglrSetupConfig(
    val arenaTheme: JuglrArenaTheme = JuglrArenaTheme.NEON_ARCADE,
    val playerName: String = "Player 1",
    val startInCalibration: Boolean = true,
    val showSkeletonOverlay: Boolean = true
)

data class JuglrUiState(
    val setup: JuglrSetupConfig = JuglrSetupConfig(),
    val matchPhase: JuglrMatchPhase = JuglrMatchPhase.CALIBRATING,
    val difficultyPhase: JuglrPhase = JuglrPhase.WARM_UP,
    val score: Int = 0,
    val bestScore: Int = 0,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val lives: Int = 3,
    val maxLives: Int = 3,
    val elapsedSec: Float = 0f,
    val feverRemainingSec: Float = 0f,
    val gravityMultiplier: Float = 1.0f,
    val objects: List<JuglrObject> = emptyList(),
    val colliders: List<JuglrCollider> = emptyList(),
    val particles: List<JuglrParticle> = emptyList(),
    val floatingTexts: List<JuglrFloatingText> = emptyList(),
    val hitStopSec: Float = 0f,
    val calibrationProgress: Float = 0f,
    val calibrationHint: String = "Step back so your head and knees fit inside the frame",
    val overheadPauseProgress: Float = 0f,
    val overheadRematchProgress: Float = 0f,
    val exitHomeHoldProgress: Float = 0f,
    val hoveredButtonId: String? = null,
    val hoverProgress: Float = 0f,
    val poseSnapshot: PoseSnapshot? = null,
    val cameraLens: CameraLensOption = CameraLensOption.FRONT,
    val mirrorTracking: Boolean = true,
    val touchFallbackEnabled: Boolean = false,
    val soundEnabled: Boolean = true,
    val totalHits: Int = 0
)
