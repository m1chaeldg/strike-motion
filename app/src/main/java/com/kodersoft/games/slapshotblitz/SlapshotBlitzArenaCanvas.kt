package com.kodersoft.games.slapshotblitz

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
fun SlapshotBlitzArenaCanvas(
    state: SlapshotBlitzUiState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawIceRink(state.goalLightTimer)
        drawGoalNet(state.goalLightTimer)
        drawTargets(state.targets)
        drawBlockers(state.blockers)
        drawGoalie(state.goalie)
        drawPucks(state.pucks)
    }
}

private fun DrawScope.drawIceRink(goalLightTimer: Float) {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF0A1628), Color(0xFF132A4A), Color(0xFFCEE8FA))
        )
    )
    val icePath = Path().apply {
        moveTo(w * 0.14f, h * 0.14f)
        lineTo(w * 0.86f, h * 0.14f)
        lineTo(w * 0.98f, h)
        lineTo(w * 0.02f, h)
        close()
    }
    drawPath(
        path = icePath,
        brush = Brush.verticalGradient(listOf(Color(0xFFDFF3FF), Color(0xFFB5DCF7)))
    )
    drawLine(Color(0xFF2563EB).copy(alpha = 0.5f), Offset(w * 0.1f, h * 0.55f), Offset(w * 0.9f, h * 0.55f), 6f)
    drawLine(Color(0xFFDC2626).copy(alpha = 0.55f), Offset(w * 0.06f, h * 0.72f), Offset(w * 0.94f, h * 0.72f), 8f)
    drawCircle(
        color = Color(0xFF2563EB).copy(alpha = 0.25f),
        radius = w * 0.12f,
        center = Offset(w * 0.5f, h * 0.64f),
        style = Stroke(width = 4f)
    )
    if (goalLightTimer > 0f) {
        drawRect(
            color = ArcadeCoral.copy(alpha = (goalLightTimer * 0.35f).coerceIn(0f, 0.35f)),
            size = Size(w, h * 0.25f)
        )
    }
}

private fun DrawScope.drawGoalNet(goalLightTimer: Float) {
    val w = size.width
    val h = size.height
    val left = w * SlapshotBlitzPhysics.NET_LEFT
    val right = w * SlapshotBlitzPhysics.NET_RIGHT
    val top = h * SlapshotBlitzPhysics.NET_TOP
    val bottom = h * SlapshotBlitzPhysics.NET_BOTTOM

    drawArc(
        color = Color(0xFF38BDF8).copy(alpha = 0.45f),
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(left + (right - left) * 0.15f, bottom - h * 0.06f),
        size = Size((right - left) * 0.7f, h * 0.12f)
    )
    drawRect(
        color = Color(0xFF0F172A).copy(alpha = 0.42f),
        topLeft = Offset(left, top),
        size = Size(right - left, bottom - top)
    )
    for (i in 1..6) {
        val x = left + (right - left) * (i / 7f)
        drawLine(Color.White.copy(alpha = 0.22f), Offset(x, top), Offset(x, bottom), 2f)
    }
    for (j in 1..3) {
        val y = top + (bottom - top) * (j / 4f)
        drawLine(Color.White.copy(alpha = 0.22f), Offset(left, y), Offset(right, y), 2f)
    }
    val postColor = if (goalLightTimer > 0f) ArcadeGold else Color(0xFFEF4444)
    drawRect(
        color = postColor,
        topLeft = Offset(left, top),
        size = Size(right - left, bottom - top),
        style = Stroke(width = 8f)
    )
}

private fun DrawScope.drawTargets(targets: List<RinkTarget>) {
    targets.forEach { t ->
        val cx = size.width * t.x
        val cy = size.height * t.y
        val r = size.width * t.radius
        val outer = if (t.isBonus) ArcadeGold else ArcadeCoral
        drawCircle(outer, radius = r, center = Offset(cx, cy))
        drawCircle(Color.White, radius = r * 0.62f, center = Offset(cx, cy))
        drawCircle(outer, radius = r * 0.3f, center = Offset(cx, cy))
    }
}

private fun DrawScope.drawBlockers(blockers: List<RinkBlocker>) {
    blockers.forEach { b ->
        val bw = size.width * b.width
        val bh = size.height * 0.032f
        drawRoundRect(
            color = Color(0xFF1E293B),
            topLeft = Offset(size.width * b.x - bw * 0.5f, size.height * b.y - bh * 0.5f),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = ArcadeAqua,
            topLeft = Offset(size.width * b.x - bw * 0.5f, size.height * b.y - bh * 0.5f),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(12f, 12f),
            style = Stroke(width = 3f)
        )
    }
}

private fun DrawScope.drawGoalie(goalie: GoalieState) {
    val gx = size.width * goalie.x
    val gy = size.height * (SlapshotBlitzPhysics.NET_BOTTOM - 0.03f)
    val gw = size.width * goalie.width
    val gh = size.height * 0.11f
    drawRoundRect(
        color = Color(0xFF0F172A),
        topLeft = Offset(gx - gw * 0.5f, gy - gh * 0.65f),
        size = Size(gw, gh),
        cornerRadius = CornerRadius(16f, 16f)
    )
    drawCircle(
        color = Color.White,
        radius = gw * 0.24f,
        center = Offset(gx, gy - gh * 0.72f)
    )
    drawRoundRect(
        color = ArcadeMint,
        topLeft = Offset(gx - gw * 0.45f, gy - gh * 0.2f),
        size = Size(gw * 0.9f, gh * 0.42f),
        cornerRadius = CornerRadius(8f, 8f)
    )
}

private fun DrawScope.drawPucks(pucks: List<ActivePuck>) {
    pucks.forEach { p ->
        val trailColor = if (p.playerIndex == 0) ArcadeAqua else ArcadeGold
        p.trail.forEachIndexed { idx, (tx, ty) ->
            val alpha = ((idx + 1f) / (p.trail.size + 1f)) * 0.45f
            drawCircle(
                color = trailColor.copy(alpha = alpha),
                radius = 10f + idx * 1.4f,
                center = Offset(size.width * tx, size.height * ty)
            )
        }
        val px = size.width * p.x
        val py = size.height * p.y
        val r = (22f - p.z * 8f).coerceAtLeast(11f)
        drawCircle(Color(0xFF0F172A), radius = r, center = Offset(px, py))
        drawCircle(trailColor, radius = r * 0.55f, center = Offset(px, py), style = Stroke(width = 3f))
    }
}
