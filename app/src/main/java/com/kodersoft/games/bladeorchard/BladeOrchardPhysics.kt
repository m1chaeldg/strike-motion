package com.kodersoft.games.bladeorchard

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure physics, swept-segment collision, and difficulty scaling for Blade Orchard.
 * Coordinates are normalized [0..1] with Screen-Height (SH) relative velocity/radius units.
 */
object BladeOrchardPhysics {

    const val GRAVITY_SH_PER_SEC2 = 1.45f
    const val BLADE_ACTIVE_THRESHOLD_SH_PER_SEC = 1.2f
    const val MAX_MISSES_CLASSIC = 3
    const val COMBO_MIN_FRUITS = 3
    const val ARCADE_BOMB_PENALTY = 10

    /**
     * Swept line-segment vs circle intersection in aspect-corrected space.
     * Prevents tunneling when hands swipe quickly across the screen.
     *
     * @param x0 previous blade X in [0..1]
     * @param y0 previous blade Y in [0..1]
     * @param x1 current blade X in [0..1]
     * @param y1 current blade Y in [0..1]
     * @param cx circle center X in [0..1]
     * @param cy circle center Y in [0..1]
     * @param radiusSh circle radius in screen-height units
     * @param aspectRatio screen width / height
     */
    fun segmentIntersectsCircle(
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        cx: Float,
        cy: Float,
        radiusSh: Float,
        aspectRatio: Float
    ): Boolean {
        val ax = x0 * aspectRatio
        val ay = y0
        val bx = x1 * aspectRatio
        val by = y1
        val px = cx * aspectRatio
        val py = cy

        val abx = bx - ax
        val aby = by - ay
        val abLenSq = abx * abx + aby * aby

        val closestX: Float
        val closestY: Float
        if (abLenSq <= 1e-7f) {
            closestX = ax
            closestY = ay
        } else {
            val t = (((px - ax) * abx + (py - ay) * aby) / abLenSq).coerceIn(0f, 1f)
            closestX = ax + t * abx
            closestY = ay + t * aby
        }

        val dx = px - closestX
        val dy = py - closestY
        return (dx * dx + dy * dy) <= (radiusSh * radiusSh)
    }

    /**
     * Computes blade speed in Screen-Height units per second (SH/s).
     */
    fun computeSpeedShPerSec(
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        dtSec: Float,
        aspectRatio: Float
    ): Float {
        if (dtSec <= 1e-4f) return 0f
        val dx = (x1 - x0) * aspectRatio
        val dy = y1 - y0
        return hypot(dx.toDouble(), dy.toDouble()).toFloat() / dtSec
    }

    /**
     * Wave spawn count scales from 2 to 8 items per volley over 2 minutes.
     */
    fun volleyCountForElapsed(elapsedSec: Float, isFrenzy: Boolean, random: Random = Random.Default): Int {
        if (isFrenzy) return random.nextInt(4, 7)
        val progress = (elapsedSec / 120f).coerceIn(0f, 1f)
        val minCount = (2 + (progress * 2f)).toInt().coerceIn(2, 4)
        val maxCount = (3 + (progress * 5f)).toInt().coerceIn(minCount, 8)
        return random.nextInt(minCount, maxCount + 1)
    }

    /**
     * Bomb ratio increases from 10% to 25% over 2 minutes in Classic.
     * Zen has 0% bombs. Arcade has 12%..18% bombs.
     */
    fun bombRatioForMode(mode: BladeOrchardGameMode, elapsedSec: Float): Float {
        return when (mode) {
            BladeOrchardGameMode.ZEN -> 0f
            BladeOrchardGameMode.CLASSIC -> {
                val progress = (elapsedSec / 120f).coerceIn(0f, 1f)
                0.10f + 0.15f * progress
            }
            BladeOrchardGameMode.ARCADE -> {
                val progress = (elapsedSec / 60f).coerceIn(0f, 1f)
                0.12f + 0.06f * progress
            }
        }
    }

    fun volleyIntervalSec(elapsedSec: Float, isFrenzy: Boolean): Float {
        if (isFrenzy) return 0.75f
        val progress = (elapsedSec / 120f).coerceIn(0f, 1f)
        return (2.25f - 0.95f * progress).coerceIn(1.25f, 2.25f)
    }

    fun pickProduceKind(
        mode: BladeOrchardGameMode,
        elapsedSec: Float,
        random: Random = Random.Default
    ): ProduceKind {
        val bombChance = bombRatioForMode(mode, elapsedSec)
        val roll = random.nextFloat()
        if (roll < bombChance) return ProduceKind.BOMB

        if (mode == BladeOrchardGameMode.ARCADE && random.nextFloat() < 0.14f) {
            return when (random.nextInt(3)) {
                0 -> ProduceKind.FREEZE_BANANA
                1 -> ProduceKind.FRENZY_BANANA
                else -> ProduceKind.DOUBLE_BANANA
            }
        }

        val regularFruits = listOf(
            ProduceKind.WATERMELON,
            ProduceKind.APPLE,
            ProduceKind.ORANGE,
            ProduceKind.PINEAPPLE,
            ProduceKind.KIWI,
            ProduceKind.PLUM
        )
        return regularFruits[random.nextInt(regularFruits.size)]
    }

    fun spawnEntity(
        id: Long,
        kind: ProduceKind,
        arenaSide: Int,
        fromSideFrenzy: Boolean,
        random: Random = Random.Default
    ): BladeEntity {
        val minX = when (arenaSide) {
            1 -> 0.08f
            2 -> 0.58f
            else -> 0.14f
        }
        val maxX = when (arenaSide) {
            1 -> 0.42f
            2 -> 0.92f
            else -> 0.86f
        }
        val centerX = (minX + maxX) * 0.5f

        if (fromSideFrenzy) {
            val fromLeft = random.nextBoolean()
            val startX = if (fromLeft) minX - 0.04f else maxX + 0.04f
            val startY = 0.55f + random.nextFloat() * 0.25f
            val speedX = (if (fromLeft) 1f else -1f) * (0.38f + random.nextFloat() * 0.22f) *
                (if (arenaSide == 0) 1f else 0.55f)
            val speedY = -(0.85f + random.nextFloat() * 0.25f)
            return BladeEntity(
                id = id,
                kind = kind,
                x = startX,
                y = startY,
                vx = speedX,
                vy = speedY,
                rotationDeg = random.nextFloat() * 360f,
                angularVelDeg = (random.nextFloat() - 0.5f) * 260f,
                arenaSide = arenaSide,
                hasEnteredPlayableArea = true
            )
        }

        val startX = minX + random.nextFloat() * (maxX - minX)
        val startY = 1.08f
        // Aim gently inward toward the center of the arena half/screen
        val inwardBias = (centerX - startX) * (0.45f + random.nextFloat() * 0.35f)
        val vx = inwardBias + (random.nextFloat() - 0.5f) * 0.14f
        val vy = -(1.25f + random.nextFloat() * 0.32f)

        return BladeEntity(
            id = id,
            kind = kind,
            x = startX,
            y = startY,
            vx = vx,
            vy = vy,
            rotationDeg = random.nextFloat() * 360f,
            angularVelDeg = (random.nextFloat() - 0.5f) * 240f,
            arenaSide = arenaSide
        )
    }

    fun stepEntity(entity: BladeEntity, dtSec: Float, timeScale: Float): BladeEntity {
        val scaledDt = dtSec * timeScale
        val nextX = entity.x + entity.vx * scaledDt
        val nextY = entity.y + entity.vy * scaledDt
        val nextVy = entity.vy + GRAVITY_SH_PER_SEC2 * scaledDt
        val nextRot = (entity.rotationDeg + entity.angularVelDeg * scaledDt) % 360f
        val entered = entity.hasEnteredPlayableArea || nextY < 0.96f
        return entity.copy(
            x = nextX,
            y = nextY,
            vy = nextVy,
            rotationDeg = nextRot,
            hasEnteredPlayableArea = entered
        )
    }

    fun createSlicedHalves(
        entity: BladeEntity,
        nextIdBase: Long,
        sliceVx: Float,
        sliceVy: Float
    ): List<SlicedHalf> {
        val angleRad = atan2(sliceVy.toDouble(), sliceVx.toDouble()).toFloat()
        val perpX = -sin(angleRad)
        val perpY = cos(angleRad)
        val sepSpeed = 0.22f
        return listOf(
            SlicedHalf(
                id = nextIdBase,
                kind = entity.kind,
                x = entity.x,
                y = entity.y,
                vx = entity.vx + perpX * sepSpeed,
                vy = minOf(entity.vy, -0.15f) + perpY * sepSpeed,
                rotationDeg = entity.rotationDeg,
                angularVelDeg = -220f,
                isLeftHalf = true,
                arenaSide = entity.arenaSide
            ),
            SlicedHalf(
                id = nextIdBase + 1,
                kind = entity.kind,
                x = entity.x,
                y = entity.y,
                vx = entity.vx - perpX * sepSpeed,
                vy = minOf(entity.vy, -0.15f) - perpY * sepSpeed,
                rotationDeg = entity.rotationDeg,
                angularVelDeg = 220f,
                isLeftHalf = false,
                arenaSide = entity.arenaSide
            )
        )
    }
}
