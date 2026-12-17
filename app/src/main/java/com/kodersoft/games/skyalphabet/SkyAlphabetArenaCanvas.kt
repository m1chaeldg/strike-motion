package com.kodersoft.games.skyalphabet

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeNavy

@Composable
fun SkyAlphabetArenaCanvas(
    state: SkyAlphabetUiState,
    modifier: Modifier = Modifier
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val targetChar = state.targetWord.getOrElse(state.letterProgressIndex) { 'A' }
    val cloudPx = with(LocalDensity.current) { 74.dp.toPx() }

    Box(modifier = modifier.onSizeChanged { boxSize = it }) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas
            drawRect(brush = Brush.verticalGradient(listOf(Color(0xFF0284C7), Color(0xFF38BDF8), Color(0xFFBAE6FD))))

            // Rainbow trail behind flyer
            val fx = w * state.flyerX
            val fy = h * state.flyerY
            drawLine(color = ArcadeCoral.copy(alpha = 0.6f), start = Offset(fx - 70f, fy + 8f), end = Offset(fx, fy), strokeWidth = 10f)
            drawLine(color = ArcadeGold.copy(alpha = 0.6f), start = Offset(fx - 70f, fy + 18f), end = Offset(fx, fy + 10f), strokeWidth = 10f)

            // Flyer
            drawCircle(color = ArcadeGold, radius = 26f, center = Offset(fx, fy))
            drawCircle(color = Color.White, radius = 26f, center = Offset(fx, fy), style = Stroke(width = 4f))
        }

        if (boxSize.width > 0 && boxSize.height > 0) {
            state.clouds.forEach { cloud ->
                val isTarget = cloud.letter == targetChar
                Surface(
                    modifier = Modifier
                        .size(74.dp)
                        .offset {
                            IntOffset(
                                x = (cloud.x * boxSize.width - cloudPx / 2f).toInt(),
                                y = (cloud.y * boxSize.height - cloudPx / 2f).toInt()
                            )
                        },
                    shape = CircleShape,
                    color = if (isTarget) ArcadeGold else Color.White.copy(alpha = 0.92f),
                    shadowElevation = 6.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = cloud.letter.toString(),
                            color = if (isTarget) ArcadeNavy else ArcadeAqua,
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                }
            }
        }
    }
}
