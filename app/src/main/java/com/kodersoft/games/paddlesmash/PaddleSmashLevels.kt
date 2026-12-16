package com.kodersoft.games.paddlesmash

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint

data class StageDefinition(
    val stageNumber: Int,
    val name: String,
    val baseBallSpeed: Float,
    val bricks: List<PaddleSmashBrick>,
    val bumpers: List<PaddleSmashBumper>
)

object PaddleSmashLevels {

    const val TOTAL_STAGES = 30
    const val GRID_COLS = 10
    private const val GRID_LEFT = 0.055f
    private const val GRID_RIGHT = 0.945f
    private const val GRID_TOP = 0.125f
    private const val BRICK_HEIGHT = 0.036f
    private const val BRICK_GAP_X = 0.008f
    private const val BRICK_GAP_Y = 0.010f

    private val neonPalette = listOf(
        ArcadeCoral,
        ArcadeGold,
        ArcadeMint,
        ArcadeAqua,
        ArcadeBerry,
        Color(0xFF818CF8)
    )

    private val stageNames = listOf(
        "Neon Gate", "Twin Pillars", "Diamond Core", "Cyber Arch", "Laser Grid",
        "Armored Bastion", "Wave Breaker", "Prism Vault", "Orbital Ring", "Citadel X",
        "Pulse Matrix", "Hyper Chevron", "Synth Fortress", "Flux Corridor", "Quantum Shield",
        "Starlight Wall", "Reactor Core", "Vector Maze", "Nebula Crown", "Titan Gate",
        "Plasma Cascade", "Solar Flare", "Eclipse Spire", "Apex Grid", "Vortex Chamber",
        "Infinity Mirror", "Nova Rampart", "Overdrive", "Final Horizon", "Omega Citadel"
    )

    fun buildStage(stageNumber: Int, idStart: Long = 1000L): Pair<StageDefinition, Long> {
        val stage = stageNumber.coerceIn(1, TOTAL_STAGES)
        var nextId = idStart
        val totalWidth = GRID_RIGHT - GRID_LEFT
        val cellWidth = (totalWidth - BRICK_GAP_X * (GRID_COLS - 1)) / GRID_COLS

        val rows = when {
            stage <= 4 -> 5
            stage <= 12 -> 6
            stage <= 22 -> 7
            else -> 8
        }

        val bricks = mutableListOf<PaddleSmashBrick>()
        for (r in 0 until rows) {
            for (c in 0 until GRID_COLS) {
                val cellCode = samplePatternCell(stage, r, c, rows, GRID_COLS)
                if (cellCode <= 0) continue

                val hp = cellCode.coerceIn(1, 4)
                val x = GRID_LEFT + c * (cellWidth + BRICK_GAP_X) + cellWidth / 2f
                val y = GRID_TOP + r * (BRICK_HEIGHT + BRICK_GAP_Y) + BRICK_HEIGHT / 2f
                val baseColor = neonPalette[(r + stage) % neonPalette.size]
                val color = if (hp >= 3) Color(0xFFE2E8F0) else if (hp == 2) ArcadeGold else baseColor

                bricks.add(
                    PaddleSmashBrick(
                        id = nextId++,
                        row = r,
                        col = c,
                        x = x,
                        y = y,
                        width = cellWidth,
                        height = BRICK_HEIGHT,
                        hp = hp,
                        maxHp = hp,
                        color = color,
                        isArmored = hp > 1,
                        points = 50 * hp
                    )
                )
            }
        }

        // Guarantee non-empty stage
        if (bricks.isEmpty()) {
            for (c in 1 until GRID_COLS - 1) {
                val x = GRID_LEFT + c * (cellWidth + BRICK_GAP_X) + cellWidth / 2f
                val y = GRID_TOP + BRICK_HEIGHT / 2f
                bricks.add(
                    PaddleSmashBrick(
                        id = nextId++,
                        row = 0,
                        col = c,
                        x = x,
                        y = y,
                        width = cellWidth,
                        height = BRICK_HEIGHT,
                        hp = 1,
                        maxHp = 1,
                        color = ArcadeAqua
                    )
                )
            }
        }

        val bumpers = buildBumpersForStage(stage, nextId)
        nextId += bumpers.size

        val baseSpeed = (0.56f + (stage - 1) * 0.013f).coerceAtMost(0.94f)
        val title = "$stage. ${stageNames[(stage - 1) % stageNames.size]}"

        return StageDefinition(
            stageNumber = stage,
            name = title,
            baseBallSpeed = baseSpeed,
            bricks = bricks,
            bumpers = bumpers
        ) to nextId
    }

    fun buildEndlessInitialBricks(idStart: Long = 1000L): Pair<List<PaddleSmashBrick>, Long> {
        var nextId = idStart
        val bricks = mutableListOf<PaddleSmashBrick>()
        for (r in 0 until 5) {
            val (rowBricks, updatedId) = buildEndlessWaveRow(waveNumber = r + 1, rowIndex = r, idStart = nextId)
            bricks.addAll(rowBricks)
            nextId = updatedId
        }
        return bricks to nextId
    }

    fun buildEndlessWaveRow(
        waveNumber: Int,
        rowIndex: Int = 0,
        idStart: Long
    ): Pair<List<PaddleSmashBrick>, Long> {
        var nextId = idStart
        val totalWidth = GRID_RIGHT - GRID_LEFT
        val cellWidth = (totalWidth - BRICK_GAP_X * (GRID_COLS - 1)) / GRID_COLS
        val y = GRID_TOP + rowIndex * (BRICK_HEIGHT + BRICK_GAP_Y) + BRICK_HEIGHT / 2f

        val bricks = mutableListOf<PaddleSmashBrick>()
        for (c in 0 until GRID_COLS) {
            // Leave occasional gaps so endless mode feels rhythmic and playable
            if ((waveNumber + c) % 7 == 0 && waveNumber % 2 == 0) continue

            val armorChance = (waveNumber / 4).coerceAtMost(3)
            val hp = when {
                armorChance >= 3 && (c + waveNumber) % 4 == 0 -> 3
                armorChance >= 1 && (c + waveNumber) % 3 == 0 -> 2
                else -> 1
            }
            val x = GRID_LEFT + c * (cellWidth + BRICK_GAP_X) + cellWidth / 2f
            val baseColor = neonPalette[(waveNumber + c) % neonPalette.size]
            val color = if (hp >= 3) Color(0xFFE2E8F0) else if (hp == 2) ArcadeGold else baseColor

            bricks.add(
                PaddleSmashBrick(
                    id = nextId++,
                    row = rowIndex,
                    col = c,
                    x = x,
                    y = y,
                    width = cellWidth,
                    height = BRICK_HEIGHT,
                    hp = hp,
                    maxHp = hp,
                    color = color,
                    isArmored = hp > 1,
                    points = 50 * hp
                )
            )
        }
        return bricks to nextId
    }

    fun endlessRowStepY(): Float = BRICK_HEIGHT + BRICK_GAP_Y

    private fun samplePatternCell(stage: Int, r: Int, c: Int, rows: Int, cols: Int): Int {
        val armorBonus = when {
            stage <= 2 -> 0
            stage <= 8 -> 1
            stage <= 18 -> 2
            else -> 3
        }
        val midC = (cols - 1) / 2f
        val midR = (rows - 1) / 2f
        val distC = kotlin.math.abs(c - midC)
        val distR = kotlin.math.abs(r - midR)

        return when ((stage - 1) % 10) {
            0 -> { // Gate / Classic Wall
                if (r == rows - 1 && (c == 4 || c == 5)) 0
                else if (r == 0 && armorBonus > 0 && c % 2 == 0) 1 + (armorBonus.coerceAtMost(2))
                else 1
            }
            1 -> { // Twin Pillars
                if (c in 4..5) 0
                else if (c == 0 || c == cols - 1) 1 + (armorBonus.coerceAtMost(1))
                else 1
            }
            2 -> { // Diamond Core
                if (distC / 2f + distR <= rows * 0.62f) {
                    if (distC < 1.2f && distR < 1.0f) 1 + armorBonus.coerceAtMost(2) else 1
                } else 0
            }
            3 -> { // Cyber Arch
                if (r >= rows - 2 && c in 3..6) 0
                else if (r == 0 || c == 0 || c == cols - 1) 1 + armorBonus.coerceAtMost(2)
                else 1
            }
            4 -> { // Checkerboard Laser Grid
                if ((r + c) % 2 == 0) {
                    if (r == rows - 1 && armorBonus > 0) 2 else 1
                } else if (stage > 10 && r % 2 == 0) 2 else 0
            }
            5 -> { // Armored Bastion
                if (r == rows - 1) 1 + armorBonus.coerceAtMost(2)
                else if (c in 1..(cols - 2)) 1
                else 0
            }
            6 -> { // Wave / Zigzag
                val wave = ((c + r) % 3)
                if (wave == 0) 1 + (if (r == 0 && armorBonus > 0) 1 else 0)
                else if (wave == 1) 1
                else 0
            }
            7 -> { // Prism Vault
                val isBorder = r == 0 || r == rows - 1 || c == 1 || c == cols - 2
                if (c == 0 || c == cols - 1) 0
                else if (isBorder) 1 + armorBonus.coerceAtMost(2)
                else if (c in 4..5) 2.coerceAtMost(1 + armorBonus)
                else 0
            }
            8 -> { // Orbital Ring
                val ring = kotlin.math.hypot((c - midC) / 2.2f, r - midR)
                if (ring in 1.1f..2.6f) 1 + (if (ring < 1.6f && armorBonus > 0) 1 else 0)
                else if (ring < 0.7f) 1 + armorBonus.coerceAtMost(3)
                else 0
            }
            else -> { // Omega Citadel
                val isCore = c in 3..6 && r in 1..(rows - 2)
                if (isCore) 1 + armorBonus.coerceAtMost(3)
                else if ((r + c) % 2 == 0) 1 + armorBonus.coerceAtMost(1)
                else 0
            }
        }
    }

    private fun buildBumpersForStage(stage: Int, idStart: Long): List<PaddleSmashBumper> {
        if (stage < 5) return emptyList()
        val count = when {
            stage < 12 -> 1
            stage < 22 -> 2
            else -> 3
        }
        val bumpers = mutableListOf<PaddleSmashBumper>()
        val speedScale = 0.16f + (stage - 5) * 0.008f
        for (i in 0 until count) {
            val y = when (i) {
                0 -> 0.56f
                1 -> 0.64f
                else -> 0.49f
            }
            val startX = if (i % 2 == 0) 0.30f else 0.70f
            val dir = if (i % 2 == 0) 1f else -1f
            bumpers.add(
                PaddleSmashBumper(
                    id = idStart + i,
                    x = startX,
                    y = y,
                    width = 0.12f,
                    height = 0.022f,
                    vx = dir * (speedScale + i * 0.04f),
                    minX = 0.12f,
                    maxX = 0.88f,
                    color = if (i == 1) ArcadeBerry else ArcadeGold
                )
            )
        }
        return bumpers
    }
}
