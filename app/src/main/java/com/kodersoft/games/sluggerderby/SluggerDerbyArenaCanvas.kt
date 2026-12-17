package com.kodersoft.games.sluggerderby

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold

@Composable
fun SluggerDerbyArenaCanvas(
    state: SluggerUiState,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().background(Color(0xFF0D2818))) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            drawRect(Brush.verticalGradient(listOf(Color(0xFF0B132B), Color(0xFF1C2541), Color(0xFF1B5E20))))
            // Outfield turf
            drawRect(Color(0xFF2E7D32), topLeft = Offset(0f, h * 0.56f), size = Size(w, h * 0.44f))
            // Strike zone target
            drawRect(
                color = Color.White.copy(alpha = 0.45f),
                topLeft = Offset(w * 0.42f, h * 0.46f),
                size = Size(w * 0.16f, h * 0.20f),
                style = Stroke(4f)
            )

            // Incoming Pitch + shrinking strike ring
            state.pitch?.let { p ->
                val frac = (1f - p.z / 10f).coerceIn(0.05f, 1f)
                val ringR = h * (0.14f - 0.09f * frac)
                drawCircle(ArcadeGold.copy(alpha = 0.65f), radius = ringR, center = Offset(p.x * w, p.y * h), style = Stroke(4f))
                val ballR = h * (0.018f + 0.036f * frac)
                drawCircle(Color.White, radius = ballR, center = Offset(p.x * w, p.y * h))
                drawCircle(ArcadeCoral, radius = ballR, center = Offset(p.x * w, p.y * h), style = Stroke(2.5f))
            }

            // Fiery Home Run Trails
            state.hitTrails.forEach { t ->
                val alpha = (1f - t.ageSec / 1.2f).coerceIn(0f, 1f)
                val r = h * (if (t.isHomeRun) 0.038f else 0.024f) * alpha
                drawCircle(
                    color = (if (t.isHomeRun) ArcadeGold else Color.White).copy(alpha = alpha),
                    radius = r,
                    center = Offset(t.x * w, t.y * h)
                )
            }
        }
    }
}
