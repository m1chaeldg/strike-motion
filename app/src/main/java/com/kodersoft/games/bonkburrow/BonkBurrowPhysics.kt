package com.kodersoft.games.bonkburrow

import kotlin.math.hypot
import kotlin.random.Random

/**
 * Pure physics, progression, and collision rules for Bonk Burrow.
 * Uses aspect-corrected Screen-Height (SH) units so 0.06 SH mallet radius
 * behaves identically on phones, tablets, and 16:9 TVs.
 */
object BonkBurrowPhysics {

    const val MALLET_RADIUS_SH = 0.06f
    const val CRITTER_RADIUS_SH = 0.055f
    const val MIN_DWELL_SEC = 0.55f
    const val MAX_DWELL_SEC = 1.40f
    const val SPIKE_TIME_PENALTY_SEC = 3.0f
    const val RISE_DURATION_SEC = 0.14f
    const val RETREAT_DURATION_SEC = 0.14f
    const val BONKED_DURATION_SEC = 0.22f

    fun dwellDurationForElapsed(elapsedSec: Float): Float {
        val t = (elapsedSec / 75f).coerceIn(0f, 1f)
        return MAX_DWELL_SEC - (MAX_DWELL_SEC - MIN_DWELL_SEC) * t
    }

    fun maxSimultaneousPopups(elapsedSec: Float): Int = when {
        elapsedSec < 12f -> 1
        elapsedSec < 28f -> 2
        elapsedSec < 46f -> 3
        else -> 4
    }

    fun spawnIntervalForElapsed(elapsedSec: Float): Float {
        val t = (elapsedSec / 75f).coerceIn(0f, 1f)
        return 0.95f - 0.50f * t
    }

    fun buildHoles(
        gridSize: BonkBurrowGridSize,
        isCompetitive2P: Boolean
    ): List<BurrowHole> {
        if (!isCompetitive2P) {
            val cols = gridSize.cols
            val rows = gridSize.rows
            val xMin = 0.20f
            val xMax = 0.80f
            val yMin = 0.28f
            val yMax = 0.78f
            val out = ArrayList<BurrowHole>(cols * rows)
            var id = 0
            for (r in 0 until rows) {
                val fy = if (rows == 1) 0.5f else r.toFloat() / (rows - 1)
                val y = yMin + (yMax - yMin) * fy
                for (c in 0 until cols) {
                    val fx = if (cols == 1) 0.5f else c.toFloat() / (cols - 1)
                    val x = xMin + (xMax - xMin) * fx
                    out.add(BurrowHole(id = id++, ownerSlot = 0, row = r, col = c, x = x, y = y))
                }
            }
            return out
        }

        // 2P Competitive: 3x3 per side (left half P1, right half P2)
        val cols = 3
        val rows = 3
        val out = ArrayList<BurrowHole>(18)
        var id = 0
        for (slot in 0..1) {
            val xMin = if (slot == 0) 0.10f else 0.58f
            val xMax = if (slot == 0) 0.42f else 0.90f
            val yMin = 0.30f
            val yMax = 0.78f
            for (r in 0 until rows) {
                val y = yMin + (yMax - yMin) * (r.toFloat() / (rows - 1))
                for (c in 0 until cols) {
                    val x = xMin + (xMax - xMin) * (c.toFloat() / (cols - 1))
                    out.add(BurrowHole(id = id++, ownerSlot = slot, row = r, col = c, x = x, y = y))
                }
            }
        }
        return out
    }

    fun isMalletOverlappingCritter(
        malletX: Float,
        malletY: Float,
        malletRadiusSh: Float,
        holeX: Float,
        holeY: Float,
        critterRadiusSh: Float = CRITTER_RADIUS_SH,
        aspectRatio: Float = 16f / 9f
    ): Boolean {
        val dxSh = (malletX - holeX) * aspectRatio
        val dySh = (malletY - holeY)
        return hypot(dxSh, dySh) <= (malletRadiusSh + critterRadiusSh)
    }

    fun pickCritterType(elapsedSec: Float, random: Random): CritterType {
        val spikeChance = (0.08f + (elapsedSec / 90f) * 0.14f).coerceIn(0.08f, 0.22f)
        val goldenChance = 0.16f
        val roll = random.nextFloat()
        return when {
            roll < spikeChance -> CritterType.SPIKED
            roll < spikeChance + goldenChance -> CritterType.GOLDEN
            else -> CritterType.NORMAL
        }
    }

    fun scoreForBonk(type: CritterType, nextCombo: Int): Int {
        if (type == CritterType.SPIKED) return type.basePoints
        val multiplier = 1 + (nextCombo / 5).coerceAtMost(3)
        return type.basePoints * multiplier
    }
}
