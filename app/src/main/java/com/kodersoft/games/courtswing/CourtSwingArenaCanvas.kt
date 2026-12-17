package com.kodersoft.games.courtswing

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
import com.kodersoft.core.ui.theme.ArcadeMint

@Composable
fun CourtSwingArenaCanvas(
    state: CourtSwingUiState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawTennisCourt()
        drawPlayerPaddle(state.p2X, CourtSwingPhysics.TOP_BASELINE, ArcadeCoral, isTop = true)
        drawPlayerPaddle(state.p1X, CourtSwingPhysics.BOTTOM_BASELINE, ArcadeAqua, isTop = false)
        if (state.ball.inPlay) {
            drawBounceRing(state.ball)
            drawTennisBall(state.ball)
        }
    }
}

private fun DrawScope.drawTennisCourt() {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF0F2942), Color(0xFF1E3A5F)))
    )
    val courtPath = Path().apply {
        moveTo(w * 0.18f, h * 0.14f)
        lineTo(w * 0.82f, h * 0.14f)
        lineTo(w * 0.94f, h * 0.90f)
        lineTo(w * 0.06f, h * 0.90f)
        close()
    }
    drawPath(
        path = courtPath,
        brush = Brush.verticalGradient(listOf(Color(0xFF15803D), Color(0xFF16A34A)))
    )
    drawPath(path = courtPath, color = Color.White, style = Stroke(width = 5f))
    drawLine(Color.White.copy(alpha = 0.8f), Offset(w * 0.12f, h * 0.50f), Offset(w * 0.88f, h * 0.50f), 6f)
    drawLine(Color.White.copy(alpha = 0.6f), Offset(w * 0.50f, h * 0.30f), Offset(w * 0.50f, h * 0.72f), 3f)
    drawLine(Color.White.copy(alpha = 0.6f), Offset(w * 0.16f, h * 0.30f), Offset(w * 0.84f, h * 0.30f), 3f)
    drawLine(Color.White.copy(alpha = 0.6f), Offset(w * 0.10f, h * 0.72f), Offset(w * 0.90f, h * 0.72f), 3f)
}

private fun DrawScope.drawPlayerPaddle(normX: Float, normY: Float, accent: Color, isTop: Boolean) {
    val cx = size.width * normX
    val cy = size.height * normY
    val r = if (isTop) 26f else 34f
    drawCircle(accent.copy(alpha = 0.3f), radius = r * 1.45f, center = Offset(cx, cy))
    drawCircle(accent, radius = r, center = Offset(cx, cy))
    drawCircle(Color.White, radius = r * 0.55f, center = Offset(cx, cy), style = Stroke(width = 3f))
}

private fun DrawScope.drawBounceRing(ball: TennisBallState) {
    val bx = size.width * ball.bounceTargetX
    val by = size.height * ball.bounceTargetY
    drawOval(
        color = ArcadeGold.copy(alpha = 0.7f),
        topLeft = Offset(bx - 26f, by - 12f),
        size = Size(52f, 24f),
        style = Stroke(width = 4f)
    )
}

private fun DrawScope.drawTennisBall(ball: TennisBallState) {
    ball.trail.forEachIndexed { idx, (tx, ty) ->
        val alpha = ((idx + 1f) / (ball.trail.size + 1f)) * 0.4f
        drawCircle(
            color = ArcadeMint.copy(alpha = alpha),
            radius = 8f + idx,
            center = Offset(size.width * tx, size.height * ty)
        )
    }
    val bx = size.width * ball.x
    val by = size.height * ball.y - ball.z * 28f
    val shadowY = size.height * ball.y
    drawOval(
        color = Color.Black.copy(alpha = 0.3f),
        topLeft = Offset(bx - 12f, shadowY - 6f),
        size = Size(24f, 12f)
    )
    drawCircle(Color(0xFFD9F99D), radius = 14f + ball.z * 8f, center = Offset(bx, by))
    drawCircle(Color.White, radius = 10f + ball.z * 6f, center = Offset(bx, by), style = Stroke(width = 2f))
}
