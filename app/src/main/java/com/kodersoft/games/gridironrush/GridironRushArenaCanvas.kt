package com.kodersoft.games.gridironrush

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
fun GridironRushArenaCanvas(
    state: GridironRushUiState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawTurf()
        drawDefenders(state.defenders)
        if (state.playStage == GridironPlayStage.QB_PASS) {
            drawReceivers(state.receivers)
            drawPlayerToken(0.5f, 0.84f, ArcadeAqua, hurdle = false)
        } else if (state.playStage == GridironPlayStage.BALL_IN_AIR) {
            drawReceivers(state.receivers)
            drawFootball(state.passBallX, state.passBallY)
        } else {
            drawPlayerToken(state.runnerX, state.runnerY, ArcadeMint, hurdle = state.hurdleTimer > 0f)
        }
    }
}

private fun DrawScope.drawTurf() {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(listOf(Color(0xFF14532D), Color(0xFF166534), Color(0xFF15803D))))
    drawRect(color = ArcadeGold.copy(alpha = 0.28f), topLeft = Offset(0f, 0f), size = Size(w, h * 0.14f))
    for (i in 1..7) {
        val y = h * (0.14f + i * 0.11f)
        drawLine(Color.White.copy(alpha = 0.45f), Offset(0f, y), Offset(w, y), 3f)
    }
}

private fun DrawScope.drawReceivers(receivers: List<GridironReceiver>) {
    receivers.forEach { r ->
        val cx = size.width * r.x
        val cy = size.height * r.y
        drawCircle(ArcadeGold.copy(alpha = 0.28f), radius = 36f, center = Offset(cx, cy))
        drawCircle(ArcadeAqua, radius = 22f, center = Offset(cx, cy))
        drawCircle(Color.White, radius = 14f, center = Offset(cx, cy), style = Stroke(width = 3f))
    }
}

private fun DrawScope.drawDefenders(defenders: List<GridironDefender>) {
    defenders.forEach { d ->
        val cx = size.width * d.x
        val cy = size.height * d.y
        drawCircle(ArcadeCoral, radius = 24f, center = Offset(cx, cy))
        drawCircle(Color.White, radius = 14f, center = Offset(cx, cy), style = Stroke(width = 3f))
    }
}

private fun DrawScope.drawPlayerToken(normX: Float, normY: Float, color: Color, hurdle: Boolean) {
    val cx = size.width * normX
    val cy = size.height * normY - if (hurdle) 28f else 0f
    drawCircle(color.copy(alpha = 0.3f), radius = 40f, center = Offset(cx, cy))
    drawCircle(color, radius = 26f, center = Offset(cx, cy))
    drawCircle(ArcadeGold, radius = 16f, center = Offset(cx, cy), style = Stroke(width = 4f))
}

private fun DrawScope.drawFootball(normX: Float, normY: Float) {
    val cx = size.width * normX
    val cy = size.height * normY
    drawOval(Color(0xFF92400E), topLeft = Offset(cx - 18f, cy - 11f), size = Size(36f, 22f))
    drawLine(Color.White, Offset(cx - 6f, cy), Offset(cx + 6f, cy), 3f)
}
