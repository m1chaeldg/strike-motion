package com.kodersoft.games.posemimic

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint

@Composable
fun PoseMimicArenaCanvas(
    state: PoseMimicUiState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        drawRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF1A0B2E), Color(0xFF2D1B4E), Color(0xFF0F172A)))
        )

        val cx = w * 0.5f
        val cy = h * 0.45f
        val scale = minOf(w, h) * 0.22f
        val isMatched = state.matchRatio >= PoseMimicPhysics.MATCH_THRESHOLD
        val silhouetteColor = if (isMatched) ArcadeMint else ArcadeAqua

        // Target silhouette outline
        drawCircle(
            color = silhouetteColor.copy(alpha = 0.18f),
            radius = scale * 1.45f,
            center = Offset(cx, cy + scale * 0.25f)
        )
        drawCircle(
            color = silhouetteColor,
            radius = scale * 0.28f,
            center = Offset(cx, cy - scale * 0.55f),
            style = Stroke(width = 8f)
        )
        // Torso
        drawLine(
            color = silhouetteColor,
            start = Offset(cx, cy - scale * 0.26f),
            end = Offset(cx, cy + scale * 0.65f),
            strokeWidth = 14f,
            cap = StrokeCap.Round
        )
        // Left & right target arms
        val ls = Offset(cx - scale * 0.24f, cy - scale * 0.18f)
        val rs = Offset(cx + scale * 0.24f, cy - scale * 0.18f)
        val lw = Offset(ls.x + state.targetPose.leftArmDx * scale * 0.85f, ls.y + state.targetPose.leftArmDy * scale * 0.85f)
        val rw = Offset(rs.x + state.targetPose.rightArmDx * scale * 0.85f, rs.y + state.targetPose.rightArmDy * scale * 0.85f)
        drawLine(color = silhouetteColor, start = ls, end = lw, strokeWidth = 14f, cap = StrokeCap.Round)
        drawLine(color = silhouetteColor, start = rs, end = rw, strokeWidth = 14f, cap = StrokeCap.Round)
        drawCircle(color = ArcadeGold, radius = 14f, center = lw)
        drawCircle(color = ArcadeGold, radius = 14f, center = rw)

        // Legs
        drawLine(color = silhouetteColor, start = Offset(cx, cy + scale * 0.65f), end = Offset(cx - scale * 0.3f, cy + scale * 1.35f), strokeWidth = 14f, cap = StrokeCap.Round)
        drawLine(color = silhouetteColor, start = Offset(cx, cy + scale * 0.65f), end = Offset(cx + scale * 0.3f, cy + scale * 1.35f), strokeWidth = 14f, cap = StrokeCap.Round)

        // Hold lock ring
        if (state.holdProgressSec > 0f) {
            val sweep = (state.holdProgressSec / PoseMimicPhysics.HOLD_DURATION_SEC).coerceIn(0f, 1f) * 360f
            drawArc(
                color = ArcadeMint,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(cx - scale * 1.55f, cy - scale * 1.0f),
                size = androidx.compose.ui.geometry.Size(scale * 3.1f, scale * 2.5f),
                style = Stroke(width = 10f, cap = StrokeCap.Round)
            )
        }
    }
}
