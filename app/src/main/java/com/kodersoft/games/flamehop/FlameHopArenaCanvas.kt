package com.kodersoft.games.flamehop

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint

@Composable
fun FlameHopArenaCanvas(
    state: FlameHopUiState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val floorY = h * 0.78f

        drawRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF1F0A0A), Color(0xFF3E1510), Color(0xFF1A0905)))
        )

        // Arena floor line
        drawLine(
            color = ArcadeCoral.copy(alpha = 0.55f),
            start = Offset(0f, floorY),
            end = Offset(w, floorY),
            strokeWidth = 6f
        )

        // Player avatar rings & jumpers
        val colors = listOf(ArcadeAqua, ArcadeGold, ArcadeMint, ArcadeCoral)
        state.players.forEachIndexed { idx, p ->
            val px = w * p.x
            val jumpLift = (p.jumpHeightSh * h * 1.8f).coerceAtMost(h * 0.32f)
            val py = floorY - jumpLift
            val color = if (p.alive) colors[idx % colors.size] else Color.Gray.copy(alpha = 0.45f)

            // Foot ring on floor
            drawCircle(
                color = color.copy(alpha = 0.35f),
                radius = w * 0.055f,
                center = Offset(px, floorY),
                style = Stroke(width = 5f)
            )
            // Jumper avatar
            drawCircle(color = color, radius = w * 0.042f, center = Offset(px, py - w * 0.05f))
            drawCircle(color = Color.White, radius = w * 0.042f, center = Offset(px, py - w * 0.05f), style = Stroke(width = 3f))
        }

        // Sweeping flame bars
        state.sweepers.forEach { sw ->
            val sx = w * sw.x
            drawLine(
                color = ArcadeGold,
                start = Offset(sx, floorY - h * 0.09f),
                end = Offset(sx, floorY + 8f),
                strokeWidth = 18f,
                cap = StrokeCap.Round
            )
            drawCircle(color = ArcadeCoral, radius = 20f, center = Offset(sx, floorY - h * 0.045f))
            if (sw.isDoubleBar) {
                drawCircle(color = ArcadeGold, radius = 14f, center = Offset(sx, floorY - h * 0.12f))
            }
        }
    }
}
