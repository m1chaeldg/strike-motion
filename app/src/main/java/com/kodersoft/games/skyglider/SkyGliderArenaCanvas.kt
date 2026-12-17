package com.kodersoft.games.skyglider

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import kotlin.math.PI

@Composable
fun SkyGliderArenaCanvas(
    state: SkyGliderUiState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // Sky-to-canyon gradient backdrop
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF0A1931), Color(0xFF185ADB), Color(0xFF0F3460), Color(0xFF2B1B17))
            )
        )

        // Canyon walls converging to horizon
        val horizonY = h * 0.44f
        val leftWall = Path().apply {
            moveTo(0f, h)
            lineTo(0f, horizonY * 0.55f)
            lineTo(w * 0.42f, horizonY)
            lineTo(w * 0.16f, h)
            close()
        }
        val rightWall = Path().apply {
            moveTo(w, h)
            lineTo(w, horizonY * 0.55f)
            lineTo(w * 0.58f, horizonY)
            lineTo(w * 0.84f, h)
            close()
        }
        drawPath(leftWall, Color(0xFF4A2511).copy(alpha = 0.72f))
        drawPath(rightWall, Color(0xFF3E1F0D).copy(alpha = 0.72f))

        // Horizon glow
        drawLine(
            color = ArcadeAqua.copy(alpha = 0.45f),
            start = Offset(0f, horizonY),
            end = Offset(w, horizonY),
            strokeWidth = 3f
        )

        // Draw rings back-to-front
        state.rings.sortedByDescending { it.z }.forEach { ring ->
            val depthScale = (1.15f - ring.z).coerceIn(0.18f, 1.25f)
            val rx = w * ring.x
            val ry = h * ring.y
            val radiusPx = h * ring.radius * depthScale
            val ringColor = if (ring.isGolden) ArcadeGold else ArcadeAqua
            drawCircle(
                color = ringColor.copy(alpha = 0.25f),
                radius = radiusPx * 1.12f,
                center = Offset(rx, ry)
            )
            drawCircle(
                color = ringColor,
                radius = radiusPx,
                center = Offset(rx, ry),
                style = Stroke(width = (6f * depthScale).coerceAtLeast(2.5f))
            )
        }

        // Draw Player 1 glider
        drawGlider(
            x = w * state.p1.x,
            y = h * state.p1.y,
            bankDeg = state.p1.bankRad * (180f / PI.toFloat()),
            wingSpan = w * 0.12f,
            color = if (state.p1.boostRemainingSec > 0f) ArcadeGold else ArcadeMint
        )

        // Draw Player 2 glider in 2P Split Race
        if (state.setup.gameMode == SkyGliderMode.SPLIT_RACE_2P) {
            drawGlider(
                x = w * state.p2.x,
                y = h * state.p2.y,
                bankDeg = state.p2.bankRad * (180f / PI.toFloat()),
                wingSpan = w * 0.10f,
                color = ArcadeCoral
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGlider(
    x: Float,
    y: Float,
    bankDeg: Float,
    wingSpan: Float,
    color: Color
) {
    rotate(degrees = bankDeg, pivot = Offset(x, y)) {
        val wingPath = Path().apply {
            moveTo(x, y - wingSpan * 0.38f)
            lineTo(x + wingSpan, y + wingSpan * 0.18f)
            lineTo(x + wingSpan * 0.25f, y + wingSpan * 0.22f)
            lineTo(x, y + wingSpan * 0.42f)
            lineTo(x - wingSpan * 0.25f, y + wingSpan * 0.22f)
            lineTo(x - wingSpan, y + wingSpan * 0.18f)
            close()
        }
        drawPath(wingPath, color)
        drawPath(wingPath, Color.White, style = Stroke(width = 3f))
    }
}
