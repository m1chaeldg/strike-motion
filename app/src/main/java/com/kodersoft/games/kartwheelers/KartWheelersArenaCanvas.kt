package com.kodersoft.games.kartwheelers

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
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
fun KartWheelersArenaCanvas(
    state: KartWheelersUiState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawCircuitTrack()
        drawTrackObjects(state.objects)
        drawPlayerKart(state.p1X, state.boostTimer > 0f)
    }
}

private fun DrawScope.drawCircuitTrack() {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF15803D))))
    val road = Path().apply {
        moveTo(w * 0.28f, 0f)
        lineTo(w * 0.72f, 0f)
        lineTo(w * 0.94f, h)
        lineTo(w * 0.06f, h)
        close()
    }
    drawPath(road, color = Color(0xFF334155))
    drawLine(Color.White.copy(alpha = 0.7f), Offset(w * 0.50f, 0f), Offset(w * 0.50f, h), 4f)
}

private fun DrawScope.drawTrackObjects(objects: List<TrackObject>) {
    objects.forEach { o ->
        val cx = size.width * o.x
        val cy = size.height * o.y
        when (o.kind) {
            "BOOST_PAD" -> drawRoundRect(
                color = ArcadeAqua,
                topLeft = Offset(cx - 26f, cy - 16f),
                size = Size(52f, 32f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            "ITEM_BOX" -> drawRoundRect(
                color = ArcadeGold,
                topLeft = Offset(cx - 20f, cy - 20f),
                size = Size(40f, 40f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            "OIL_SLICK" -> drawOval(Color(0xFF0F172A), topLeft = Offset(cx - 24f, cy - 14f), size = Size(48f, 28f))
            else -> drawRoundRect(
                color = ArcadeCoral,
                topLeft = Offset(cx - 20f, cy - 26f),
                size = Size(40f, 52f),
                cornerRadius = CornerRadius(12f, 12f)
            )
        }
    }
}

private fun DrawScope.drawPlayerKart(normX: Float, boosting: Boolean) {
    val cx = size.width * normX
    val cy = size.height * 0.78f
    if (boosting) {
        drawCircle(ArcadeGold.copy(alpha = 0.45f), radius = 48f, center = Offset(cx, cy + 20f))
    }
    drawRoundRect(
        color = ArcadeMint,
        topLeft = Offset(cx - 24f, cy - 34f),
        size = Size(48f, 68f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    drawCircle(Color.White, radius = 14f, center = Offset(cx, cy), style = Stroke(width = 3f))
}
