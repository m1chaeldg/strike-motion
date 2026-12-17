package com.kodersoft.games.wingsuitdrop

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint

@Composable
fun WingsuitDropArenaCanvas(
    state: WingsuitDropUiState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawSkyTunnel(state.isTucked)
        drawHoops(state.entities)
        drawWingsuitFlier(state.p1X, state.p1Y, state.isTucked)
    }
}

private fun DrawScope.drawSkyTunnel(isTucked: Boolean) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF0284C7), Color(0xFF0369A1), Color(0xFF1E3A8A))
        )
    )
    if (isTucked) {
        for (i in 0..5) {
            val y = size.height * (0.12f + i * 0.16f)
            drawLine(Color.White.copy(alpha = 0.25f), Offset(0f, y), Offset(size.width * 0.08f, y + 30f), 4f)
            drawLine(Color.White.copy(alpha = 0.25f), Offset(size.width, y), Offset(size.width * 0.92f, y + 30f), 4f)
        }
    }
}

private fun DrawScope.drawHoops(entities: List<SkyHoopEntity>) {
    entities.sortedBy { it.zDepth }.forEach { e ->
        val scale = 0.25f + e.zDepth * 0.95f
        val cx = size.width * e.x
        val cy = size.height * e.y
        val r = size.width * e.radius * scale
        when (e.kind) {
            "HOOP" -> drawCircle(ArcadeGold, radius = r, center = Offset(cx, cy), style = Stroke(width = 8f * scale))
            "BOOST" -> drawCircle(ArcadeAqua, radius = r, center = Offset(cx, cy), style = Stroke(width = 10f * scale))
            else -> drawCircle(ArcadeCoral.copy(alpha = 0.8f), radius = r, center = Offset(cx, cy))
        }
    }
}

private fun DrawScope.drawWingsuitFlier(normX: Float, normY: Float, isTucked: Boolean) {
    val cx = size.width * normX
    val cy = size.height * normY
    val span = if (isTucked) 22f else 52f
    drawLine(ArcadeMint, Offset(cx - span, cy), Offset(cx + span, cy), 12f)
    drawCircle(Color.White, radius = 16f, center = Offset(cx, cy))
}
