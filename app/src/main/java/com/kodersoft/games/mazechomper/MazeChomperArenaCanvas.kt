package com.kodersoft.games.mazechomper

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeGold

@Composable
fun MazeChomperArenaCanvas(
    state: MazeUiState,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().background(Color(0xFF06091A))) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f || state.cols <= 0 || state.rows <= 0) return@Canvas
            val padX = w * 0.06f
            val padY = h * 0.14f
            val boardW = w - padX * 2f
            val boardH = h - padY * 1.4f
            val cellW = boardW / state.cols
            val cellH = boardH / state.rows
            val cellMin = minOf(cellW, cellH)

            // Maze walls
            state.walls.forEach { (c, r) ->
                val left = padX + c * cellW
                val top = padY + r * cellH
                drawRoundRect(
                    color = Color(0xFF1A237E),
                    topLeft = Offset(left + 2f, top + 2f),
                    size = Size(cellW - 4f, cellH - 4f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = ArcadeAqua.copy(alpha = 0.7f),
                    topLeft = Offset(left + 2f, top + 2f),
                    size = Size(cellW - 4f, cellH - 4f),
                    cornerRadius = CornerRadius(8f, 8f),
                    style = Stroke(2f)
                )
            }

            // Pellets
            state.pellets.forEach { (c, r) ->
                val cx = padX + (c + 0.5f) * cellW
                val cy = padY + (r + 0.5f) * cellH
                drawCircle(Color(0xFFFFF59D), radius = cellMin * 0.10f, center = Offset(cx, cy))
            }
            state.powerPellets.forEach { (c, r) ->
                val cx = padX + (c + 0.5f) * cellW
                val cy = padY + (r + 0.5f) * cellH
                drawCircle(ArcadeGold, radius = cellMin * 0.24f, center = Offset(cx, cy))
            }

            // Ghosts
            state.ghosts.forEach { g ->
                val gx = padX + g.x * cellW
                val gy = padY + g.y * cellH
                val color = if (g.vulnerableSec > 0f) Color(0xFF2979FF) else g.color
                drawCircle(color, radius = cellMin * 0.36f, center = Offset(gx, gy))
                drawCircle(Color.White, radius = cellMin * 0.08f, center = Offset(gx - cellMin * 0.12f, gy - cellMin * 0.08f))
                drawCircle(Color.White, radius = cellMin * 0.08f, center = Offset(gx + cellMin * 0.12f, gy - cellMin * 0.08f))
            }

            // Players
            state.players.forEach { p ->
                val px = padX + p.x * cellW
                val py = padY + p.y * cellH
                val scale = if (p.jumpRemainingSec > 0f) 1.32f else 1.0f
                val startAngle = when (p.dir) {
                    MazeDirection.RIGHT -> 30f
                    MazeDirection.DOWN -> 120f
                    MazeDirection.LEFT -> 210f
                    MazeDirection.UP -> 300f
                }
                val r = cellMin * 0.38f * scale
                drawArc(
                    color = if (p.slot == 0) ArcadeGold else ArcadeAqua,
                    startAngle = startAngle,
                    sweepAngle = 300f,
                    useCenter = true,
                    topLeft = Offset(px - r, py - r),
                    size = Size(r * 2f, r * 2f)
                )
            }
        }
    }
}
