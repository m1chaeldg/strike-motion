package com.kodersoft.games.mazechomper

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

object MazeChomperPhysics {
    const val COLS = 13
    const val ROWS = 9
    const val DEADZONE_DEG = 15f

    /**
     * Quantize shoulder-to-wrist vector into 4 cardinal directions with a 15° deadzone
     * around the 45° diagonal boundaries so accidental diagonal wobble doesn't flip turns.
     */
    fun quantizeArmDirection(dx: Float, dy: Float): MazeDirection? {
        if (hypot(dx, dy) < 0.06f) return null
        val deg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
        val absDeg = abs(deg)
        return when {
            absDeg <= 45f - DEADZONE_DEG -> MazeDirection.RIGHT
            absDeg >= 135f + DEADZONE_DEG -> MazeDirection.LEFT
            deg in (45f + DEADZONE_DEG)..(135f - DEADZONE_DEG) -> MazeDirection.DOWN
            deg in -(135f - DEADZONE_DEG)..-(45f + DEADZONE_DEG) -> MazeDirection.UP
            else -> null
        }
    }

    fun buildDefaultMaze(): Triple<Set<Pair<Int, Int>>, Set<Pair<Int, Int>>, Set<Pair<Int, Int>>> {
        val walls = mutableSetOf<Pair<Int, Int>>()
        for (c in 0 until COLS) {
            walls.add(c to 0)
            walls.add(c to (ROWS - 1))
        }
        for (r in 0 until ROWS) {
            walls.add(0 to r)
            walls.add((COLS - 1) to r)
        }
        // Symmetric interior pillars
        val pillars = listOf(
            2 to 2, 3 to 2, 9 to 2, 10 to 2,
            5 to 2, 7 to 2,
            2 to 4, 10 to 4,
            2 to 6, 3 to 6, 9 to 6, 10 to 6,
            5 to 6, 7 to 6,
            6 to 4
        )
        walls.addAll(pillars)

        val power = setOf(1 to 1, (COLS - 2) to 1, 1 to (ROWS - 2), (COLS - 2) to (ROWS - 2))
        val pellets = mutableSetOf<Pair<Int, Int>>()
        for (r in 1 until ROWS - 1) {
            for (c in 1 until COLS - 1) {
                val cell = c to r
                if (cell !in walls && cell !in power) pellets.add(cell)
            }
        }
        return Triple(walls, pellets, power)
    }

    fun ghostSpeedForLevel(level: Int): Float = (2.6f + (level - 1) * 0.45f).coerceAtMost(5.2f)

    fun powerDurationForLevel(level: Int): Float = (6.5f - (level - 1) * 0.7f).coerceAtLeast(3.0f)
}
