package com.kodersoft.games.barnyardblitz

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold

@Composable
fun BarnyardBlitzArenaCanvas(
    state: BarnyardUiState,
    liveArFrame: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF3E2723))
    ) {
        if (state.setup.backdrop == BarnyardBackdrop.LIVE_AR && liveArFrame != null) {
            Image(
                bitmap = liveArFrame,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            if (state.setup.backdrop == BarnyardBackdrop.BARN_PARTY || liveArFrame == null) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF4E342E), Color(0xFF6D4C41), Color(0xFF3E2723))
                    )
                )
            } else {
                drawRect(color = Color.Black.copy(alpha = 0.25f))
            }

            // Split-screen center divider
            drawLine(
                color = Color.White.copy(alpha = 0.45f),
                start = Offset(w * 0.5f, h * 0.14f),
                end = Offset(w * 0.5f, h * 0.94f),
                strokeWidth = 5f
            )

            // Visual meter per player (balloon / mud / balance / flap gauge)
            fun drawPlayerGauge(centerX: Float, score: Float, color: Color) {
                val frac = (score / 120f).coerceIn(0.05f, 1f)
                val barW = w * 0.16f
                val barH = h * 0.38f
                val top = h * 0.34f
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.45f),
                    topLeft = Offset(centerX - barW * 0.5f, top),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(18f, 18f)
                )
                val fillH = barH * frac
                drawRoundRect(
                    color = color,
                    topLeft = Offset(centerX - barW * 0.5f, top + (barH - fillH)),
                    size = Size(barW, fillH),
                    cornerRadius = CornerRadius(18f, 18f)
                )
                // Balloon / icon orb above bar
                drawCircle(
                    color = color,
                    radius = h * (0.045f + frac * 0.055f),
                    center = Offset(centerX, h * 0.27f)
                )
            }

            drawPlayerGauge(w * 0.25f, state.p1RoundScore, ArcadeAqua)
            drawPlayerGauge(w * 0.75f, state.p2RoundScore, ArcadeCoral)

            // Mud splats in MUD_WIPE
            if (state.currentMicroGame == BarnyardMicroGame.MUD_WIPE && state.phase == BarnyardPhase.PLAYING) {
                val p1Alpha = (1f - state.p1RoundScore / 100f).coerceIn(0.05f, 0.65f)
                val p2Alpha = (1f - state.p2RoundScore / 100f).coerceIn(0.05f, 0.65f)
                drawCircle(Color(0xFF3E2723).copy(alpha = p1Alpha), radius = h * 0.14f, center = Offset(w * 0.25f, h * 0.55f))
                drawCircle(Color(0xFF3E2723).copy(alpha = p2Alpha), radius = h * 0.14f, center = Offset(w * 0.75f, h * 0.55f))
            }

            // Confetti
            state.confetti.forEach { c ->
                drawCircle(
                    color = c.color,
                    radius = c.size,
                    center = Offset(c.x * w, c.y * h)
                )
            }
        }
    }
}
