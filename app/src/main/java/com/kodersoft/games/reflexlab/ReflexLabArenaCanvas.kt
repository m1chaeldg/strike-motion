package com.kodersoft.games.reflexlab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint

@Composable
fun ReflexLabArenaCanvas(
    state: ReflexUiState,
    liveArFrame: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().background(Color(0xFF0A0F1E))) {
        if (state.setup.backdrop == ReflexBackdrop.LIVE_AR && liveArFrame != null) {
            Image(bitmap = liveArFrame, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            if (state.setup.backdrop == ReflexBackdrop.NEON_LAB || liveArFrame == null) {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF0B1020), Color(0xFF141E36))))
                val step = w / 10f
                for (i in 1..9) {
                    drawLine(Color.White.copy(alpha = 0.05f), Offset(i * step, 0f), Offset(i * step, h), strokeWidth = 1.5f)
                }
            } else {
                drawRect(color = Color.Black.copy(alpha = 0.25f))
            }

            // Box Touch targets
            state.boxes.forEach { box ->
                val r = h * box.radiusSh
                drawRoundRect(
                    color = ArcadeAqua.copy(alpha = 0.30f),
                    topLeft = Offset(box.x * w - r, box.y * h - r),
                    size = Size(r * 2f, r * 2f),
                    cornerRadius = CornerRadius(18f, 18f)
                )
                drawRoundRect(
                    color = ArcadeAqua,
                    topLeft = Offset(box.x * w - r, box.y * h - r),
                    size = Size(r * 2f, r * 2f),
                    cornerRadius = CornerRadius(18f, 18f),
                    style = Stroke(width = 5f)
                )
            }

            // Laser Dodge beams
            state.lasers.forEach { laser ->
                val y = laser.y * h
                drawLine(ArcadeCoral.copy(alpha = 0.35f), Offset(0f, y), Offset(w, y), strokeWidth = h * laser.thicknessSh * 2f)
                drawLine(Color.White, Offset(0f, y), Offset(w, y), strokeWidth = 5f)
            }

            // Cone Sprint zones
            if (state.activeDrill == ReflexDrill.CONE_SPRINT && state.phase == ReflexPhase.PLAYING) {
                val leftColor = if (state.coneTargetLeft) ArcadeMint else Color.White.copy(alpha = 0.15f)
                val rightColor = if (!state.coneTargetLeft) ArcadeMint else Color.White.copy(alpha = 0.15f)
                drawRoundRect(leftColor.copy(alpha = 0.22f), Offset(w * 0.06f, h * 0.22f), Size(w * 0.26f, h * 0.66f), CornerRadius(24f, 24f))
                drawRoundRect(leftColor, Offset(w * 0.06f, h * 0.22f), Size(w * 0.26f, h * 0.66f), CornerRadius(24f, 24f), style = Stroke(5f))
                drawRoundRect(rightColor.copy(alpha = 0.22f), Offset(w * 0.68f, h * 0.22f), Size(w * 0.26f, h * 0.66f), CornerRadius(24f, 24f))
                drawRoundRect(rightColor, Offset(w * 0.68f, h * 0.22f), Size(w * 0.26f, h * 0.66f), CornerRadius(24f, 24f), style = Stroke(5f))
            }

            // Wrist cursors
            state.wristCursors.forEach { (cx, cy) ->
                drawCircle(ArcadeGold.copy(alpha = 0.30f), radius = h * 0.045f, center = Offset(cx * w, cy * h))
                drawCircle(ArcadeGold, radius = h * 0.045f, center = Offset(cx * w, cy * h), style = Stroke(4f))
            }
            state.hipMid?.let { (hx, hy) ->
                drawCircle(ArcadeMint, radius = h * 0.03f, center = Offset(hx * w, hy * h))
            }
        }
    }
}
