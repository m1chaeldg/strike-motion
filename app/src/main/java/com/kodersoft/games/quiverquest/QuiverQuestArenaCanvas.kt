package com.kodersoft.games.quiverquest

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold

@Composable
fun QuiverQuestArenaCanvas(
    state: QuiverUiState,
    liveArFrame: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().background(Color(0xFF1B3A24))) {
        if (state.setup.backdrop == QuiverBackdrop.LIVE_AR && liveArFrame != null) {
            Image(bitmap = liveArFrame, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            if (state.setup.backdrop == QuiverBackdrop.FOREST_RANGE || liveArFrame == null) {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF153243), Color(0xFF1E4D32), Color(0xFF2E6B38))))
            } else {
                drawRect(color = Color.Black.copy(alpha = 0.25f))
            }

            // Targets
            state.targets.forEach { tgt ->
                val cx = tgt.x * w
                val cy = tgt.y * h
                val r = tgt.radiusSh * h
                if (tgt.isBalloon) {
                    drawCircle(tgt.color, radius = r, center = Offset(cx, cy))
                    drawCircle(Color.White.copy(alpha = 0.4f), radius = r * 0.28f, center = Offset(cx - r * 0.3f, cy - r * 0.3f))
                } else {
                    drawCircle(Color.White, radius = r, center = Offset(cx, cy))
                    drawCircle(Color(0xFF1E88E5), radius = r * 0.72f, center = Offset(cx, cy))
                    drawCircle(ArcadeCoral, radius = r * 0.46f, center = Offset(cx, cy))
                    drawCircle(ArcadeGold, radius = r * 0.24f, center = Offset(cx, cy))
                }
            }

            // Flying Arrows (Z=10 -> Z=0)
            state.arrows.forEach { arrow ->
                val frac = (1f - arrow.z / QuiverQuestPhysics.ARROW_START_Z).coerceIn(0.1f, 1f)
                val r = h * (0.025f - 0.015f * frac)
                drawCircle(ArcadeGold, radius = r, center = Offset(arrow.x * w, arrow.y * h))
                drawCircle(Color.White, radius = r * 0.45f, center = Offset(arrow.x * w, arrow.y * h))
            }

            // Dynamic reticles with draw-tension ring
            state.reticles.forEach { ret ->
                val cx = ret.x * w
                val cy = ret.y * h
                val baseR = h * 0.055f
                val color = if (ret.ownerSlot == 0) ArcadeAqua else ArcadeGold
                drawCircle(color, radius = baseR, center = Offset(cx, cy), style = Stroke(3f))
                drawArc(
                    color = ArcadeGold,
                    startAngle = -90f,
                    sweepAngle = 360f * ret.tension,
                    useCenter = false,
                    topLeft = Offset(cx - baseR * 1.2f, cy - baseR * 1.2f),
                    size = androidx.compose.ui.geometry.Size(baseR * 2.4f, baseR * 2.4f),
                    style = Stroke(5f)
                )
            }
        }
    }
}
