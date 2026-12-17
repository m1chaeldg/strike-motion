package com.kodersoft.games.neongrind

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint

@Composable
fun NeonGrindArenaCanvas(
    state: NeonGrindUiState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawUrbanTrack()
        drawInkTrail(state.inkTrail)
        drawRails(state.rails)
        drawSkater(state.p1X, state.p1AirTimer > 0f, state.p1Grinding)
    }
}

private fun DrawScope.drawUrbanTrack() {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(listOf(Color(0xFF090D1A), Color(0xFF1E1B4B), Color(0xFF312E81))))
    listOf(0.22f, 0.50f, 0.78f).forEach { lx ->
        drawLine(ArcadeAqua.copy(alpha = 0.25f), Offset(w * lx, 0f), Offset(w * lx, h), 4f)
    }
}

private fun DrawScope.drawInkTrail(trail: List<Pair<Float, Float>>) {
    trail.forEachIndexed { idx, (tx, ty) ->
        val alpha = ((idx + 1f) / (trail.size + 1f)) * 0.65f
        drawCircle(ArcadeMint.copy(alpha = alpha), radius = 16f, center = Offset(size.width * tx, size.height * ty))
    }
}

private fun DrawScope.drawRails(rails: List<GrindRailItem>) {
    rails.forEach { r ->
        val cx = size.width * r.x
        val cy = size.height * r.y
        val rh = size.height * r.length
        if (r.isHazard) {
            drawRoundRect(
                color = ArcadeCoral,
                topLeft = Offset(cx - 28f, cy - 16f),
                size = Size(56f, 32f),
                cornerRadius = CornerRadius(10f, 10f)
            )
        } else {
            drawRoundRect(
                color = ArcadeGold,
                topLeft = Offset(cx - 10f, cy - rh * 0.5f),
                size = Size(20f, rh),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }
    }
}

private fun DrawScope.drawSkater(normX: Float, inAir: Boolean, grinding: Boolean) {
    val cx = size.width * normX
    val cy = size.height * 0.76f - if (inAir) 36f else 0f
    if (grinding) {
        drawCircle(ArcadeGold.copy(alpha = 0.45f), radius = 44f, center = Offset(cx, cy))
    }
    drawRoundRect(
        color = ArcadeAqua,
        topLeft = Offset(cx - 18f, cy - 30f),
        size = Size(36f, 60f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    drawCircle(Color.White, radius = 14f, center = Offset(cx, cy), style = Stroke(width = 3f))
}
