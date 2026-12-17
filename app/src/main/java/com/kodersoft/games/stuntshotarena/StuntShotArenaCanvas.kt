package com.kodersoft.games.stuntshotarena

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
fun StuntShotArenaCanvas(
    state: StuntShotUiState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawArenaBackdrop()
        drawTargetHoop(state.targetX, state.targetY)
        drawObstacles(state.obstacles)
        if (!state.projectile.active) {
            drawTrajectoryPreview(state)
        } else {
            drawProjectile(state.projectile, state.setup.projectile)
        }
    }
}

private fun DrawScope.drawArenaBackdrop() {
    drawRect(brush = Brush.verticalGradient(listOf(Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFF0F172A))))
    drawRect(
        color = Color(0xFF334155),
        topLeft = Offset(0f, size.height * 0.90f),
        size = Size(size.width, size.height * 0.10f)
    )
    drawCircle(
        color = ArcadeAqua.copy(alpha = 0.35f),
        radius = 28f,
        center = Offset(size.width * StuntShotArenaPhysics.LAUNCH_X, size.height * StuntShotArenaPhysics.LAUNCH_Y)
    )
}

private fun DrawScope.drawTargetHoop(tx: Float, ty: Float) {
    val cx = size.width * tx
    val cy = size.height * ty
    drawCircle(ArcadeGold.copy(alpha = 0.25f), radius = 48f, center = Offset(cx, cy))
    drawCircle(ArcadeGold, radius = 32f, center = Offset(cx, cy), style = Stroke(width = 8f))
    drawCircle(ArcadeCoral, radius = 16f, center = Offset(cx, cy))
}

private fun DrawScope.drawObstacles(obstacles: List<StuntObstacle>) {
    obstacles.forEach { o ->
        val ow = size.width * o.width
        val oh = size.height * 0.03f
        val left = size.width * o.x - ow * 0.5f
        val top = size.height * o.y - oh * 0.5f
        val color = when (o.kind) {
            "TRAMPOLINE" -> ArcadeMint
            "FAN" -> ArcadeAqua
            else -> ArcadeGold
        }
        drawRoundRect(color = color, topLeft = Offset(left, top), size = Size(ow, oh), cornerRadius = CornerRadius(10f, 10f))
    }
}

private fun DrawScope.drawTrajectoryPreview(state: StuntShotUiState) {
    val pts = StuntShotArenaPhysics.computeTrajectoryPreview(state.aimAngleDeg, state.aimPower, state.setup.projectile)
    pts.forEachIndexed { idx, (px, py) ->
        val alpha = (1f - idx / 18f).coerceIn(0.15f, 0.85f)
        drawCircle(
            color = ArcadeGold.copy(alpha = alpha),
            radius = 6f,
            center = Offset(size.width * px, size.height * py)
        )
    }
}

private fun DrawScope.drawProjectile(p: StuntProjectileState, type: StuntProjectileType) {
    p.trail.forEachIndexed { idx, (tx, ty) ->
        drawCircle(
            color = ArcadeAqua.copy(alpha = ((idx + 1f) / 16f) * 0.45f),
            radius = 8f + idx * 0.7f,
            center = Offset(size.width * tx, size.height * ty)
        )
    }
    val color = when (type) {
        StuntProjectileType.BASKETBALL -> Color(0xFFF97316)
        StuntProjectileType.FRISBEE -> ArcadeAqua
        StuntProjectileType.PING_PONG -> Color.White
    }
    drawCircle(color, radius = 18f, center = Offset(size.width * p.x, size.height * p.y))
}
