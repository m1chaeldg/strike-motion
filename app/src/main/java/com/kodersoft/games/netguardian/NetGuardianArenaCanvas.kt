package com.kodersoft.games.netguardian

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint

@Composable
fun NetGuardianArenaCanvas(
    state: NetGuardianUiState,
    liveArFrame: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A192F))
    ) {
        if (state.setup.backdrop == NetGuardianBackdrop.LIVE_AR && liveArFrame != null) {
            Image(
                bitmap = liveArFrame,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            if (state.setup.backdrop == NetGuardianBackdrop.STADIUM_NET || liveArFrame == null) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF081426), Color(0xFF102A43), Color(0xFF154734))
                    )
                )
                // Pitch horizon
                drawRect(
                    color = Color(0xFF1B5E20).copy(alpha = 0.65f),
                    topLeft = Offset(0f, h * 0.62f),
                    size = Size(w, h * 0.38f)
                )
            } else {
                drawRect(color = Color.Black.copy(alpha = 0.25f))
            }

            // Goalpost frame overlay
            val goalLeft = w * 0.08f
            val goalRight = w * 0.92f
            val goalTop = h * 0.14f
            val goalBottom = h * 0.88f

            // Subtle net mesh
            val cols = 12
            val rows = 7
            for (c in 1 until cols) {
                val x = goalLeft + (goalRight - goalLeft) * (c.toFloat() / cols)
                drawLine(Color.White.copy(alpha = 0.10f), Offset(x, goalTop), Offset(x, goalBottom), strokeWidth = 1.5f)
            }
            for (r in 1 until rows) {
                val y = goalTop + (goalBottom - goalTop) * (r.toFloat() / rows)
                drawLine(Color.White.copy(alpha = 0.10f), Offset(goalLeft, y), Offset(goalRight, y), strokeWidth = 1.5f)
            }
            // Crossbar & posts
            drawLine(Color.White, Offset(goalLeft, goalBottom), Offset(goalLeft, goalTop), strokeWidth = 10f, cap = StrokeCap.Round)
            drawLine(Color.White, Offset(goalLeft, goalTop), Offset(goalRight, goalTop), strokeWidth = 10f, cap = StrokeCap.Round)
            drawLine(Color.White, Offset(goalRight, goalTop), Offset(goalRight, goalBottom), strokeWidth = 10f, cap = StrokeCap.Round)

            // Decoy strikers
            state.decoys.forEach { decoy ->
                drawCircle(
                    color = Color.White.copy(alpha = 0.28f),
                    radius = h * 0.032f,
                    center = Offset(decoy.x * w, decoy.y * h),
                    style = Stroke(width = 3f)
                )
            }

            // Player limb capsules
            state.capsules.forEach { cap ->
                val color = if (cap.ownerSlot == 0) ArcadeAqua else ArcadeGold
                val strokeW = (cap.radiusSh * h * 1.4f).coerceAtLeast(8f)
                drawLine(
                    color = color.copy(alpha = if (cap.isHand) 0.72f else 0.45f),
                    start = Offset(cap.x0 * w, cap.y0 * h),
                    end = Offset(cap.x1 * w, cap.y1 * h),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                if (cap.isHand) {
                    drawCircle(
                        color = if (cap.ownerSlot == 0) ArcadeMint else ArcadeGold,
                        radius = cap.radiusSh * h,
                        center = Offset(cap.x1 * w, cap.y1 * h),
                        style = Stroke(width = 4f)
                    )
                }
            }

            // Incoming 3D-to-2D shots + shrinking target ring
            state.shots.sortedByDescending { it.z }.forEach { shot ->
                val depthFrac = (1f - (shot.z / NetGuardianPhysics.START_Z)).coerceIn(0.05f, 1f)
                val tx = shot.targetX * w
                val ty = shot.targetY * h
                val ringRadius = h * (0.13f - 0.075f * depthFrac)
                drawCircle(
                    color = when (shot.spinType) {
                        ShotSpinType.STRAIGHT -> ArcadeGold
                        ShotSpinType.CURVEBALL -> ArcadeAqua
                        ShotSpinType.KNUCKLEBALL -> ArcadeCoral
                    }.copy(alpha = 0.55f + 0.4f * depthFrac),
                    radius = ringRadius,
                    center = Offset(tx, ty),
                    style = Stroke(width = 4f)
                )

                val bx = shot.currentX * w
                val by = shot.currentY * h
                val ballR = h * NetGuardianPhysics.BALL_RADIUS_SH * (0.28f + 0.72f * depthFrac)

                // Trajectory glow
                drawLine(
                    color = ArcadeGold.copy(alpha = 0.25f),
                    start = Offset(shot.startX * w, shot.startY * h),
                    end = Offset(bx, by),
                    strokeWidth = (ballR * 0.6f).coerceAtLeast(3f)
                )

                // Soccer ball
                drawCircle(color = Color.White, radius = ballR, center = Offset(bx, by))
                drawCircle(color = Color(0xFF1A237E), radius = ballR * 0.36f, center = Offset(bx, by))
                drawCircle(color = Color.Black, radius = ballR, center = Offset(bx, by), style = Stroke(width = 3f))
            }

            // Callout bursts
            state.bursts.forEach { burst ->
                val p = (burst.ageSec / burst.maxAgeSec).coerceIn(0f, 1f)
                val alpha = (1f - p).coerceIn(0f, 1f)
                val layout = textMeasurer.measure(
                    text = burst.text,
                    style = TextStyle(color = burst.color.copy(alpha = alpha), fontSize = 20.sp, fontWeight = FontWeight.Black)
                )
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(
                        (burst.x * w - layout.size.width / 2f).coerceIn(12f, w - layout.size.width - 12f),
                        (burst.y * h - p * h * 0.06f).coerceIn(24f, h - 40f)
                    )
                )
            }
        }
    }
}
