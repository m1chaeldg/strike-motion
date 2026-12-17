package com.kodersoft.games.rooftoprunner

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
fun RooftopRunnerArenaCanvas(
    state: RooftopRunnerUiState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawSkylineTrack()
        drawRooftopObstacles(state.obstacles)
        drawRunner(state.lane, state.airTimer > 0f, state.duckTimer > 0f, state.grappleTimer > 0f)
    }
}

private fun DrawScope.drawSkylineTrack() {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(listOf(Color(0xFF1E1B4B), Color(0xFF4C1D95), Color(0xFF0F172A))))
    listOf(0.22f, 0.50f, 0.78f).forEach { lx ->
        drawLine(Color.White.copy(alpha = 0.22f), Offset(w * lx, 0f), Offset(w * lx, h), 4f)
    }
}

private fun DrawScope.drawRooftopObstacles(obstacles: List<RooftopObstacle>) {
    obstacles.forEach { o ->
        val cx = size.width * RooftopRunnerPhysics.laneToX(o.lane)
        val cy = size.height * o.y
        when (o.kind) {
            "TOKEN" -> drawCircle(ArcadeGold, radius = 18f, center = Offset(cx, cy))
            "CHIMNEY" -> drawRoundRect(
                color = ArcadeCoral,
                topLeft = Offset(cx - 28f, cy - 22f),
                size = Size(56f, 44f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            "CLOTHESLINE" -> drawLine(Color.White, Offset(cx - 42f, cy), Offset(cx + 42f, cy), 8f)
            else -> drawCircle(ArcadeAqua, radius = 22f, center = Offset(cx, cy), style = Stroke(width = 6f))
        }
    }
}

private fun DrawScope.drawRunner(lane: Int, air: Boolean, duck: Boolean, grapple: Boolean) {
    val cx = size.width * RooftopRunnerPhysics.laneToX(lane)
    val cy = size.height * 0.78f - if (air || grapple) 34f else if (duck) -12f else 0f
    if (grapple) {
        drawLine(ArcadeGold, Offset(cx, cy), Offset(cx, 0f), 4f)
    }
    drawCircle(ArcadeMint, radius = if (duck) 18f else 26f, center = Offset(cx, cy))
    drawCircle(Color.White, radius = 14f, center = Offset(cx, cy), style = Stroke(width = 3f))
}
