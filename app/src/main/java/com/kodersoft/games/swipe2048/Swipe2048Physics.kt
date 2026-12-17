package com.kodersoft.games.swipe2048

import kotlin.random.Random

object Swipe2048Physics {

    data class MoveResult(
        val grid: List<Int>,
        val pointsEarned: Int,
        val moved: Boolean
    )

    fun spawnRandomTile(grid: List<Int>, random: Random = Random): List<Int> {
        val emptyIndices = grid.indices.filter { grid[it] == 0 }
        if (emptyIndices.isEmpty()) return grid
        val idx = emptyIndices[random.nextInt(emptyIndices.size)]
        val next = grid.toMutableList()
        next[idx] = if (random.nextFloat() < 0.9f) 2 else 4
        return next
    }

    fun slideLine(line: List<Int>): Pair<List<Int>, Int> {
        val nonZero = line.filter { it != 0 }
        val merged = mutableListOf<Int>()
        var points = 0
        var i = 0
        while (i < nonZero.size) {
            if (i + 1 < nonZero.size && nonZero[i] == nonZero[i + 1]) {
                val valMerged = nonZero[i] * 2
                merged.add(valMerged)
                points += valMerged
                i += 2
            } else {
                merged.add(nonZero[i])
                i++
            }
        }
        while (merged.size < 4) merged.add(0)
        return merged to points
    }

    fun move(grid: List<Int>, direction: SwipeDirection): MoveResult {
        val next = MutableList(16) { 0 }
        var totalPoints = 0

        for (i in 0 until 4) {
            val line = when (direction) {
                SwipeDirection.LEFT -> List(4) { c -> grid[i * 4 + c] }
                SwipeDirection.RIGHT -> List(4) { c -> grid[i * 4 + (3 - c)] }
                SwipeDirection.UP -> List(4) { r -> grid[r * 4 + i] }
                SwipeDirection.DOWN -> List(4) { r -> grid[(3 - r) * 4 + i] }
            }
            val (slid, pts) = slideLine(line)
            totalPoints += pts
            for (k in 0 until 4) {
                when (direction) {
                    SwipeDirection.LEFT -> next[i * 4 + k] = slid[k]
                    SwipeDirection.RIGHT -> next[i * 4 + (3 - k)] = slid[k]
                    SwipeDirection.UP -> next[k * 4 + i] = slid[k]
                    SwipeDirection.DOWN -> next[(3 - k) * 4 + i] = slid[k]
                }
            }
        }
        return MoveResult(next, totalPoints, moved = next != grid)
    }

    fun canMove(grid: List<Int>): Boolean {
        if (grid.any { it == 0 }) return true
        for (r in 0 until 4) {
            for (c in 0 until 4) {
                val v = grid[r * 4 + c]
                if (c < 3 && grid[r * 4 + c + 1] == v) return true
                if (r < 3 && grid[(r + 1) * 4 + c] == v) return true
            }
        }
        return false
    }
}
