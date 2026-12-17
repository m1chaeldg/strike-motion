package com.kodersoft.games.chompfrenzy

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint

@Composable
fun ChompFrenzyArenaCanvas(
    state: ChompFrenzyUiState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val cx = w * 0.5f
        val cy = h * 0.5f
        val pitRadius = minOf(w, h) * 0.34f

        drawRect(brush = Brush.radialGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A))))

        // Center marble pit
        drawCircle(color = Color(0xFF0B132B), radius = pitRadius, center = Offset(cx, cy))
        drawCircle(color = ArcadeAqua.copy(alpha = 0.5f), radius = pitRadius, center = Offset(cx, cy), style = Stroke(width = 6f))

        // Pit marbles & peppers
        state.items.forEach { item ->
            val ix = w * item.x
            val iy = h * item.y
            val color = when (item.type) {
                PitItemType.MARBLE -> ArcadeAqua
                PitItemType.GOLDEN -> ArcadeGold
                PitItemType.PEPPER -> ArcadeCoral
            }
            val r = if (item.type == PitItemType.GOLDEN) 14f else 11f
            drawCircle(color = color, radius = r, center = Offset(ix, iy))
            drawCircle(color = Color.White.copy(alpha = 0.65f), radius = r * 0.35f, center = Offset(ix - 3f, iy - 3f))
        }

        // Hippo necks & heads
        val colors = listOf(ArcadeMint, ArcadeAqua, ArcadeGold, ArcadeCoral)
        state.hippos.forEachIndexed { idx, hippo ->
            val base = Offset(w * hippo.cornerX, h * hippo.cornerY)
            val (mxNorm, myNorm) = ChompFrenzyPhysics.hippoMouthPosition(hippo)
            val mouth = Offset(w * mxNorm, h * myNorm)
            val color = if (hippo.stunSec > 0f) Color.Gray else colors[idx % colors.size]
            drawLine(color = color, start = base, end = mouth, strokeWidth = 28f, cap = StrokeCap.Round)
            drawCircle(color = color, radius = 28f, center = mouth)
            drawCircle(color = Color.White, radius = 28f, center = mouth, style = Stroke(width = 3f))
        }
    }
}
