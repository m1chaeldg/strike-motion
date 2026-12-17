package com.kodersoft.games.sketchinvaders

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold

@Composable
fun SketchInvadersArenaCanvas(
    state: SketchUiState,
    liveArFrame: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().background(Color(0xFFFDF8E7))) {
        if (state.setup.backdrop == SketchBackdrop.LIVE_AR && liveArFrame != null) {
            Image(bitmap = liveArFrame, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            if (state.setup.backdrop == SketchBackdrop.NOTEBOOK || liveArFrame == null) {
                drawRect(Color(0xFFFDF8E7))
                val spacing = h / 16f
                for (i in 1..15) {
                    drawLine(Color(0xFF90CAF9).copy(alpha = 0.55f), Offset(0f, i * spacing), Offset(w, i * spacing), strokeWidth = 2f)
                }
                drawLine(Color(0xFFEF9A9A), Offset(w * 0.08f, 0f), Offset(w * 0.08f, h), strokeWidth = 3f)
            } else {
                drawRect(color = Color.Black.copy(alpha = 0.2f))
            }

            val inkColor = if (state.setup.backdrop == SketchBackdrop.NOTEBOOK) Color(0xFF1A237E) else Color.White

            // Doodle Enemies
            state.enemies.forEach { e ->
                val cx = e.x * w
                val cy = e.y * h
                val r = h * (if (e.isBoss) SketchInvadersPhysics.BOSS_RADIUS_SH else SketchInvadersPhysics.ENEMY_RADIUS_SH)
                drawCircle(ArcadeCoral.copy(alpha = 0.25f), radius = r, center = Offset(cx, cy))
                drawCircle(inkColor, radius = r, center = Offset(cx, cy), style = Stroke(4f))
                drawCircle(inkColor, radius = r * 0.14f, center = Offset(cx - r * 0.3f, cy - r * 0.15f))
                drawCircle(inkColor, radius = r * 0.14f, center = Offset(cx + r * 0.3f, cy - r * 0.15f))
            }

            // Bullets
            state.bullets.forEach { b ->
                val bx = b.x * w
                val by = b.y * h
                val color = when {
                    b.isEnemy -> ArcadeCoral
                    b.isMega -> ArcadeGold
                    else -> ArcadeAqua
                }
                drawCircle(color, radius = if (b.isMega) 12f else 7f, center = Offset(bx, by))
            }

            // Player Doodle Ships
            state.ships.forEach { ship ->
                val sx = ship.x * w
                val sy = ship.y * h
                val r = h * SketchInvadersPhysics.SHIP_RADIUS_SH
                val path = Path().apply {
                    moveTo(sx, sy - r)
                    lineTo(sx - r * 0.9f, sy + r * 0.8f)
                    lineTo(sx + r * 0.9f, sy + r * 0.8f)
                    close()
                }
                drawPath(path, color = if (ship.slot == 0) ArcadeAqua.copy(alpha = 0.35f) else ArcadeGold.copy(alpha = 0.35f))
                drawPath(path, color = inkColor, style = Stroke(4f))
            }
        }
    }
}
