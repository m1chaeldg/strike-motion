package com.kodersoft.games.hoopstreak

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold

@Composable
fun HoopStreakArenaCanvas(
    state: HoopUiState,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().background(Color(0xFF1A1423))) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            drawRect(Brush.verticalGradient(listOf(Color(0xFF1D1E33), Color(0xFF2B223C), Color(0xFF4A2E1B))))
            // Hardwood court floor
            drawRect(Color(0xFF8D5524).copy(alpha = 0.65f), topLeft = Offset(0f, h * 0.72f), size = Size(w, h * 0.28f))

            // Backboard & Rim
            val hx = state.hoopX * w
            val hy = state.hoopY * h
            val boardW = h * 0.34f
            val boardH = h * 0.22f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.90f),
                topLeft = Offset(hx - boardW * 0.5f, hy - boardH * 0.78f),
                size = Size(boardW, boardH),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = if (state.isOnFire) ArcadeGold else ArcadeCoral,
                topLeft = Offset(hx - boardW * 0.20f, hy - boardH * 0.44f),
                size = Size(boardW * 0.40f, boardH * 0.40f),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(5f)
            )
            // Rim
            val rimRx = h * HoopStreakPhysics.RIM_RADIUS_X
            val rimRy = h * 0.025f
            drawOval(
                color = if (state.isOnFire) ArcadeGold else Color(0xFFFF5722),
                topLeft = Offset(hx - rimRx, hy - rimRy),
                size = Size(rimRx * 2f, rimRy * 2f),
                style = Stroke(7f)
            )

            // Flying Basketballs
            state.balls.forEach { b ->
                val depthScale = (1f - (b.z / 10f) * 0.55f).coerceIn(0.45f, 1f)
                val r = h * 0.055f * depthScale
                val bx = b.x * w
                val by = b.y * h
                if (state.isOnFire) {
                    drawCircle(ArcadeGold.copy(alpha = 0.35f), radius = r * 1.4f, center = Offset(bx, by))
                }
                drawCircle(
                    color = if (b.isMoneyBall) ArcadeGold else Color(0xFFE65100),
                    radius = r,
                    center = Offset(bx, by)
                )
                drawCircle(Color.Black.copy(alpha = 0.6f), radius = r, center = Offset(bx, by), style = Stroke(3f))
            }
        }
    }
}
