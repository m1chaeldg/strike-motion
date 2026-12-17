package com.kodersoft.games.constellationmatch

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint

@Composable
fun ConstellationArenaCanvas(
    state: ConstellationUiState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        drawRect(brush = Brush.verticalGradient(listOf(Color(0xFF030712), Color(0xFF0F172A), Color(0xFF1E1B4B))))

        val nodes = state.pattern.nodes
        if (nodes.size >= 2) {
            for (i in nodes.indices) {
                val a = nodes[i]
                val b = nodes[(i + 1) % nodes.size]
                val bothConnected = a.connected && b.connected
                drawLine(
                    color = if (bothConnected) ArcadeMint else ArcadeAqua.copy(alpha = 0.28f),
                    start = Offset(w * a.x, h * a.y),
                    end = Offset(w * b.x, h * b.y),
                    strokeWidth = if (bothConnected) 8f else 3f
                )
            }
        }

        nodes.forEach { node ->
            val center = Offset(w * node.x, h * node.y)
            val color = if (node.connected) ArcadeGold else ArcadeAqua
            drawCircle(color = color.copy(alpha = 0.24f), radius = 40f, center = center)
            drawCircle(color = color, radius = 22f, center = center)
            drawCircle(color = Color.White, radius = 22f, center = center, style = Stroke(width = 3f))
        }

        // Player hand cursors
        drawCircle(color = ArcadeMint.copy(alpha = 0.7f), radius = 18f, center = Offset(w * state.leftHandX, h * state.leftHandY))
        drawCircle(color = ArcadeMint.copy(alpha = 0.7f), radius = 18f, center = Offset(w * state.rightHandX, h * state.rightHandY))
    }
}
