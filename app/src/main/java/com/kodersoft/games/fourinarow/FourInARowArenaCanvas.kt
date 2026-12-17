package com.kodersoft.games.fourinarow

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint

@Composable
fun FourInARowArenaCanvas(
    state: FourInARowUiState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        drawRect(brush = Brush.verticalGradient(listOf(Color(0xFF0B132B), Color(0xFF1C2541), Color(0xFF0B132B))))

        val boardW = minOf(w * 0.86f, h * 0.72f * (7f / 6f))
        val boardH = boardW * (6f / 7f)
        val left = (w - boardW) * 0.5f
        val top = (h - boardH) * 0.54f
        val cellW = boardW / 7f
        val cellH = boardH / 6f

        // Selected column indicator above board
        val selX = left + (state.selectedCol + 0.5f) * cellW
        val indicatorColor = if (state.currentTurn == 1) ArcadeCoral else ArcadeGold
        drawCircle(color = indicatorColor, radius = cellW * 0.30f, center = Offset(selX, top - cellH * 0.45f))

        // Board frame
        drawRoundRect(
            color = Color(0xFF1D4ED8),
            topLeft = Offset(left - 12f, top - 12f),
            size = Size(boardW + 24f, boardH + 24f),
            cornerRadius = CornerRadius(24f, 24f)
        )
        drawRoundRect(
            color = ArcadeAqua.copy(alpha = 0.45f),
            topLeft = Offset(left - 12f, top - 12f),
            size = Size(boardW + 24f, boardH + 24f),
            cornerRadius = CornerRadius(24f, 24f),
            style = Stroke(width = 4f)
        )

        // Highlight active column
        drawRect(
            color = Color.White.copy(alpha = 0.08f),
            topLeft = Offset(left + state.selectedCol * cellW, top),
            size = Size(cellW, boardH)
        )

        // Discs & slots
        for (r in 0 until FourInARowPhysics.ROWS) {
            for (c in 0 until FourInARowPhysics.COLS) {
                val idx = r * FourInARowPhysics.COLS + c
                val cx = left + (c + 0.5f) * cellW
                val cy = top + (r + 0.5f) * cellH
                val radius = minOf(cellW, cellH) * 0.38f
                val cellVal = state.grid.getOrElse(idx) { 0 }
                val fill = when (cellVal) {
                    1 -> ArcadeCoral
                    2 -> ArcadeGold
                    else -> Color(0xFF0B132B)
                }
                drawCircle(color = fill, radius = radius, center = Offset(cx, cy))
                if (idx in state.winningCells) {
                    drawCircle(color = ArcadeMint, radius = radius * 1.12f, center = Offset(cx, cy), style = Stroke(width = 6f))
                }
            }
        }
    }
}
