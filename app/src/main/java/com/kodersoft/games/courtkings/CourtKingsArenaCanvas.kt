package com.kodersoft.games.courtkings

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold

@Composable
fun CourtKingsArenaCanvas(
    state: CourtKingsUiState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawHalfCourt()
        drawHoop()
        drawPlayer(state.p2X, state.p2Y, ArcadeCoral, state.p2Contesting, state.ankleBrokenTimer > 0f)
        drawPlayer(state.p1X, state.p1Y, ArcadeAqua, state.p1Contesting, false)
        if (state.ballArc.active) {
            drawBasketball(state.ballArc.x, state.ballArc.y, 18f)
        } else {
            val holderX = if (state.possessionIndex == 0) state.p1X + 0.04f else state.p2X - 0.04f
            val holderY = if (state.possessionIndex == 0) state.p1Y else state.p2Y
            drawBasketball(holderX, holderY, 15f)
        }
    }
}

private fun DrawScope.drawHalfCourt() {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B))))
    val floor = Path().apply {
        moveTo(w * 0.14f, h * 0.18f)
        lineTo(w * 0.86f, h * 0.18f)
        lineTo(w * 0.96f, h * 0.92f)
        lineTo(w * 0.04f, h * 0.92f)
        close()
    }
    drawPath(floor, brush = Brush.verticalGradient(listOf(Color(0xFFD97706), Color(0xFFB45309))))
    drawPath(floor, color = Color.White, style = Stroke(width = 4f))
    drawRect(
        color = Color(0xFF1E293B).copy(alpha = 0.45f),
        topLeft = Offset(w * 0.36f, h * 0.18f),
        size = Size(w * 0.28f, h * 0.30f)
    )
    drawArc(
        color = Color.White,
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.18f, h * 0.26f),
        size = Size(w * 0.64f, h * 0.46f),
        style = Stroke(width = 4f)
    )
}

private fun DrawScope.drawHoop() {
    val hx = size.width * CourtKingsPhysics.HOOP_X
    val hy = size.height * CourtKingsPhysics.HOOP_Y
    drawRect(Color.White.copy(alpha = 0.9f), topLeft = Offset(hx - 64f, hy - 48f), size = Size(128f, 52f))
    drawRect(ArcadeCoral, topLeft = Offset(hx - 24f, hy - 30f), size = Size(48f, 28f), style = Stroke(width = 4f))
    drawOval(ArcadeGold, topLeft = Offset(hx - 26f, hy - 4f), size = Size(52f, 16f), style = Stroke(width = 5f))
}

private fun DrawScope.drawPlayer(normX: Float, normY: Float, color: Color, contesting: Boolean, ankleBroken: Boolean) {
    val cx = size.width * normX
    val cy = size.height * normY
    if (contesting) {
        drawCircle(ArcadeGold.copy(alpha = 0.3f), radius = 48f, center = Offset(cx, cy))
    }
    drawCircle(if (ankleBroken) Color.Gray else color, radius = 30f, center = Offset(cx, cy))
    drawCircle(Color.White, radius = 16f, center = Offset(cx, cy - 34f))
}

private fun DrawScope.drawBasketball(normX: Float, normY: Float, radius: Float) {
    val cx = size.width * normX
    val cy = size.height * normY
    drawCircle(Color(0xFFF97316), radius = radius, center = Offset(cx, cy))
    drawCircle(Color(0xFF431407), radius = radius, center = Offset(cx, cy), style = Stroke(width = 2.5f))
}
