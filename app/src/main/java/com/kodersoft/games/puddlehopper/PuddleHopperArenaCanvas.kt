package com.kodersoft.games.puddlehopper

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
fun PuddleHopperArenaCanvas(
    state: PuddleHopperUiState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // Meadow sky & grass
        drawRect(brush = Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFFBAE6FD), Color(0xFF4ADE80))))
        drawRect(color = Color(0xFF16A34A), topLeft = Offset(0f, h * 0.65f), size = Size(w, h * 0.35f))

        // Rainbow arc based on progress
        if (state.rainbowProgress > 0.02f) {
            val sweep = 180f * state.rainbowProgress
            val arcSize = Size(w * 0.8f, h * 0.6f)
            val topLeft = Offset(w * 0.1f, h * 0.14f)
            drawArc(color = ArcadeCoral, startAngle = 180f, sweepAngle = sweep, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(width = 12f))
            drawArc(color = ArcadeGold, startAngle = 180f, sweepAngle = sweep, useCenter = false, topLeft = Offset(w * 0.1f + 14f, h * 0.14f + 14f), size = Size((arcSize.width - 28f).coerceAtLeast(1f), (arcSize.height - 28f).coerceAtLeast(1f)), style = Stroke(width = 12f))
            drawArc(color = ArcadeMint, startAngle = 180f, sweepAngle = sweep, useCenter = false, topLeft = Offset(w * 0.1f + 28f, h * 0.14f + 28f), size = Size((arcSize.width - 56f).coerceAtLeast(1f), (arcSize.height - 56f).coerceAtLeast(1f)), style = Stroke(width = 12f))
        }

        // Muddy puddle
        drawOval(
            color = Color(0xFF78350F),
            topLeft = Offset(w * 0.24f, h * 0.72f),
            size = Size(w * 0.52f, h * 0.16f)
        )
        drawOval(
            color = Color(0xFF92400E),
            topLeft = Offset(w * 0.28f, h * 0.74f),
            size = Size(w * 0.44f, h * 0.12f)
        )

        // Splash particles
        state.splashes.forEach { sp ->
            drawCircle(
                color = Color(0xFFB45309).copy(alpha = (1f - sp.ageSec / 0.7f).coerceIn(0f, 1f)),
                radius = 12f,
                center = Offset(w * sp.x, h * sp.y)
            )
        }

        // Floating bubbles
        state.bubbles.forEach { b ->
            val center = Offset(w * b.x, h * b.y)
            val rad = minOf(w, h) * b.radius
            drawCircle(color = ArcadeAqua.copy(alpha = 0.28f), radius = rad, center = center)
            drawCircle(color = Color.White, radius = rad, center = center, style = Stroke(width = 4f))
        }
    }
}
