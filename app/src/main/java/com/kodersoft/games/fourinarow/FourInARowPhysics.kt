package com.kodersoft.games.fourinarow

object FourInARowPhysics {
    const val COLS = 7
    const val ROWS = 6

    fun torsoXToColumn(torsoX: Float): Int {
        return (torsoX.coerceIn(0.1f, 0.9f) - 0.1f).let { ((it / 0.8f) * COLS).toInt().coerceIn(0, COLS - 1) }
    }

    fun dropDisc(grid: List<Int>, col: Int, player: Int): Pair<List<Int>, Int>? {
        if (col !in 0 until COLS) return null
        for (r in (ROWS - 1) downTo 0) {
            val idx = r * COLS + col
            if (grid[idx] == 0) {
                val next = grid.toMutableList()
                next[idx] = player
                return next to idx
            }
        }
        return null
    }

    fun findWinningCells(grid: List<Int>, player: Int): Set<Int> {
        val dirs = listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)
        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                if (grid[r * COLS + c] != player) continue
                for ((dc, dr) in dirs) {
                    val cells = mutableListOf<Int>()
                    for (k in 0..3) {
                        val nc = c + dc * k
                        val nr = r + dr * k
                        if (nc in 0 until COLS && nr in 0 until ROWS && grid[nr * COLS + nc] == player) {
                            cells.add(nr * COLS + nc)
                        } else break
                    }
                    if (cells.size == 4) return cells.toSet()
                }
            }
        }
        return emptySet()
    }

    fun chooseAiColumn(grid: List<Int>, difficulty: FourInARowDifficulty): Int {
        val validCols = (0 until COLS).filter { grid[it] == 0 }
        if (validCols.isEmpty()) return 3
        if (difficulty != FourInARowDifficulty.EASY) {
            for (col in validCols) {
                val next = dropDisc(grid, col, 2)?.first ?: continue
                if (findWinningCells(next, 2).isNotEmpty()) return col
            }
            for (col in validCols) {
                val next = dropDisc(grid, col, 1)?.first ?: continue
                if (findWinningCells(next, 1).isNotEmpty()) return col
            }
        }
        val preferred = listOf(3, 2, 4, 1, 5, 0, 6)
        return if (difficulty == FourInARowDifficulty.HARD) {
            preferred.first { it in validCols }
        } else {
            validCols.random()
        }
    }
}
