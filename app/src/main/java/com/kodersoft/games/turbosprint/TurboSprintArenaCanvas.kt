package com.kodersoft.games.turbosprint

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
fun TurboSprintArenaCanvas(
    state: TurboSprintUiState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawTurboHighway()
        drawTurboItems(state.items)
        drawSprinter(state.lane, state.airTimer > 0f, state.turboTimer > 0f)
    }
}

private fun DrawScope.drawTurboHighway() {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(listOf(Color(0xFF0A192F), Color(0xFF1E3A8A), Color(0xFF0F172A))))
    listOf(0.22f, 0.50f, 0.78f).forEach { lx ->
        drawLine(ArcadeAqua.copy(alpha = 0.25f), Offset(w * lx, 0f), Offset(w * lx, h), 4f)
    }
}

private fun DrawScope.drawTurboItems(items: List<TurboTrackItem>) {
    items.forEach { item ->
        val cx = size.width * TurboSprintPhysics.laneToX(item.lane)
        val cy = size.height * item.y
        when (item.kind) {
            "RING" -> drawCircle(ArcadeGold, radius = 18f, center = Offset(cx, cy), style = Stroke(width = 6f))
            "SPEED_PAD" -> drawRoundRect(
                color = ArcadeAqua,
                topLeft = Offset(cx - 26f, cy - 14f),
                size = Size(52f, 28f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            "LASER" -> drawLine(ArcadeCoral, Offset(cx - 38f, cy), Offset(cx + 38f, cy), 10f)
            else -> drawCircle(ArcadeCoral, radius = 22f, center = Offset(cx, cy))
        }
    }
}

private fun DrawScope.drawSprinter(lane: Int, inAir: Boolean, turbo: Boolean) {
    val cx = size.width * TurboSprintPhysics.laneToX(lane)
    val cy = size.height * 0.78f - if (inAir) 36f else 0f
    if (turbo) {
        drawCircle(ArcadeGold.copy(alpha = 0.5f), radius = 48f, center = Offset(cx, cy))
    }
    drawCircle(ArcadeAqua, radius = 26f, center = Offset(cx, cy))
    drawCircle(Color.White, radius = 14f, center = Offset(cx, cy), style = Stroke(width = 3f))
}
