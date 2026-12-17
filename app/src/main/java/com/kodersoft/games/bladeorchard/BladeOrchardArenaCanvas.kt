package com.kodersoft.games.bladeorchard

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BladeOrchardArenaCanvas(
    state: BladeOrchardUiState,
    liveArFrame: ImageBitmap? = null,
    modifier: Modifier = Modifier
) {
    val calloutPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // Screen shake offset on bomb hit
        val shakeX = if (state.screenShakeMagnitude > 0.2f) {
            ((System.nanoTime() % 13) - 6) * (state.screenShakeMagnitude / 6f)
        } else 0f
        val shakeY = if (state.screenShakeMagnitude > 0.2f) {
            ((System.nanoTime() % 11) - 5) * (state.screenShakeMagnitude / 6f)
        } else 0f

        // 1. Backdrop (Dojo or Live Room AR)
        if (state.setup.backdrop == BladeOrchardBackdrop.LIVE_AR && liveArFrame != null) {
            drawImage(
                image = liveArFrame,
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1))
            )
            drawRect(
                color = Color(0xFF0A0E17).copy(alpha = 0.30f),
                size = size
            )
        } else {
            drawDojoBackdrop(w, h)
        }

        // Freeze / Frenzy atmosphere tint
        if (state.freezeRemainingSec > 0f) {
            drawRect(
                color = Color(0xFF00E5FF).copy(alpha = 0.14f),
                size = size
            )
        }
        if (state.frenzyRemainingSec > 0f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0xFFFF3D00).copy(alpha = 0.24f)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = maxOf(w, h) * 0.65f
                ),
                size = size
            )
        }

        // Split-screen center divider
        if (state.setup.playerMode.isSplitScreen) {
            drawLine(
                color = Color(0xFFFFD600).copy(alpha = 0.55f),
                start = Offset(w * 0.5f, 0f),
                end = Offset(w * 0.5f, h),
                strokeWidth = 4f
            )
        }

        // 2. Juice Splatters
        for (splat in state.splatters) {
            drawJuiceSplatter(splat, w, h, shakeX, shakeY)
        }

        // 3. Sliced Fruit Halves
        for (half in state.slicedHalves) {
            drawSlicedHalf(half, w, h, shakeX, shakeY)
        }

        // 4. Active Arcing Produce & Bombs
        for (entity in state.entities) {
            drawProduceEntity(entity, w, h, shakeX, shakeY)
        }

        // 5. Katana Blade Trails & Hand Reticles
        for (cursor in state.cursors) {
            drawBladeTrail(cursor, w, h)
        }

        // 6. Floating Score & Combo Blitz Callouts
        for (callout in state.callouts) {
            drawFloatingCallout(callout, calloutPaint, w, h)
        }

        // 7. Bomb Flash Overlay
        if (state.bombFlashAlpha > 0.01f) {
            drawRect(
                color = Color.White.copy(alpha = state.bombFlashAlpha.coerceIn(0f, 0.9f)),
                size = size
            )
        }
    }
}

private fun DrawScope.drawDojoBackdrop(w: Float, h: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF3E2414), Color(0xFF5C351E), Color(0xFF2B170C))
        ),
        size = size
    )
    // Vertical wood plank seams
    val plankCount = 8
    val plankW = w / plankCount
    for (i in 1 until plankCount) {
        val x = i * plankW
        drawLine(
            color = Color(0xFF1F1008).copy(alpha = 0.55f),
            start = Offset(x, 0f),
            end = Offset(x, h),
            strokeWidth = 3f
        )
    }
    // Subtle warm lantern glow in upper center
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFB74D).copy(alpha = 0.22f), Color.Transparent),
            center = Offset(w * 0.5f, h * 0.25f),
            radius = h * 0.55f
        ),
        center = Offset(w * 0.5f, h * 0.25f),
        radius = h * 0.55f
    )
}

private fun DrawScope.drawJuiceSplatter(
    splat: JuiceSplatter,
    w: Float,
    h: Float,
    shakeX: Float,
    shakeY: Float
) {
    val cx = splat.x * w + shakeX
    val cy = splat.y * h + shakeY
    val r = splat.radiusSh * h
    drawCircle(
        color = splat.color.copy(alpha = splat.alpha * 0.45f),
        radius = r,
        center = Offset(cx, cy)
    )
    for (i in 0 until 6) {
        val angle = ((splat.seed * 37 + i * 60) % 360) * (Math.PI / 180.0)
        val dist = r * (0.85f + (i % 3) * 0.32f)
        val dx = (cos(angle) * dist).toFloat()
        val dy = (sin(angle) * dist).toFloat()
        drawCircle(
            color = splat.color.copy(alpha = splat.alpha * 0.55f),
            radius = r * (0.18f + (i % 2) * 0.10f),
            center = Offset(cx + dx, cy + dy)
        )
    }
}

private fun DrawScope.drawProduceEntity(
    entity: BladeEntity,
    w: Float,
    h: Float,
    shakeX: Float,
    shakeY: Float
) {
    val cx = entity.x * w + shakeX
    val cy = entity.y * h + shakeY
    val r = entity.kind.radiusSh * h

    rotate(degrees = entity.rotationDeg, pivot = Offset(cx, cy)) {
        if (entity.kind.isBomb) {
            // Bomb body + red danger aura + fuse
            drawCircle(
                color = Color(0xFFFF3D00).copy(alpha = 0.22f),
                radius = r * 1.28f,
                center = Offset(cx, cy)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF555555), Color(0xFF1A1A1A)),
                    center = Offset(cx - r * 0.25f, cy - r * 0.25f),
                    radius = r * 1.2f
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            // Red X hazard mark
            val xSize = r * 0.42f
            drawLine(Color(0xFFFF3D00), Offset(cx - xSize, cy - xSize), Offset(cx + xSize, cy + xSize), strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(Color(0xFFFF3D00), Offset(cx + xSize, cy - xSize), Offset(cx - xSize, cy + xSize), strokeWidth = 6f, cap = StrokeCap.Round)
            // Fuse & spark
            drawLine(Color(0xFFD7CCC8), Offset(cx, cy - r * 0.85f), Offset(cx + r * 0.35f, cy - r * 1.30f), strokeWidth = 5f, cap = StrokeCap.Round)
            drawCircle(Color(0xFFFFEA00), radius = r * 0.18f, center = Offset(cx + r * 0.38f, cy - r * 1.32f))
        } else if (entity.kind.isSpecialBanana) {
            // Glowing special banana arc
            drawCircle(
                color = entity.kind.rindColor.copy(alpha = 0.28f),
                radius = r * 1.35f,
                center = Offset(cx, cy)
            )
            drawRoundRect(
                color = entity.kind.rindColor,
                topLeft = Offset(cx - r * 0.95f, cy - r * 0.42f),
                size = Size(r * 1.9f, r * 0.84f),
                cornerRadius = CornerRadius(r * 0.45f, r * 0.45f)
            )
            drawRoundRect(
                color = entity.kind.fleshColor,
                topLeft = Offset(cx - r * 0.72f, cy - r * 0.22f),
                size = Size(r * 1.44f, r * 0.44f),
                cornerRadius = CornerRadius(r * 0.22f, r * 0.22f)
            )
        } else {
            // Rind + inner flesh highlight
            drawCircle(
                color = entity.kind.rindColor,
                radius = r,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = entity.kind.fleshColor.copy(alpha = 0.25f),
                radius = r * 0.74f,
                center = Offset(cx, cy)
            )
            // Specular highlight
            drawCircle(
                color = Color.White.copy(alpha = 0.35f),
                radius = r * 0.24f,
                center = Offset(cx - r * 0.32f, cy - r * 0.32f)
            )
        }
    }
}

private fun DrawScope.drawSlicedHalf(
    half: SlicedHalf,
    w: Float,
    h: Float,
    shakeX: Float,
    shakeY: Float
) {
    val cx = half.x * w + shakeX
    val cy = half.y * h + shakeY
    val r = half.kind.radiusSh * h
    val startAngle = if (half.isLeftHalf) 90f else -90f

    rotate(degrees = half.rotationDeg, pivot = Offset(cx, cy)) {
        drawArc(
            color = half.kind.rindColor.copy(alpha = half.alpha),
            startAngle = startAngle,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(cx - r, cy - r),
            size = Size(r * 2f, r * 2f)
        )
        drawArc(
            color = half.kind.fleshColor.copy(alpha = half.alpha),
            startAngle = startAngle,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(cx - r * 0.82f, cy - r * 0.82f),
            size = Size(r * 1.64f, r * 1.64f)
        )
    }
}

private fun DrawScope.drawBladeTrail(cursor: BladeCursor, w: Float, h: Float) {
    val bladeColor = if (cursor.playerIndex == 1) Color(0xFF00E5FF) else Color(0xFFFF4081)
    val pts = cursor.trail
    if (pts.size >= 2) {
        val path = Path().apply {
            moveTo(pts.first().x * w, pts.first().y * h)
            for (i in 1 until pts.size) {
                lineTo(pts[i].x * w, pts[i].y * h)
            }
        }
        val outerWidth = if (cursor.isActiveBlade) 22f else 9f
        val innerWidth = if (cursor.isActiveBlade) 8f else 3f
        drawPath(
            path = path,
            color = bladeColor.copy(alpha = if (cursor.isActiveBlade) 0.50f else 0.20f),
            style = Stroke(width = outerWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = path,
            color = Color.White.copy(alpha = if (cursor.isActiveBlade) 0.95f else 0.45f),
            style = Stroke(width = innerWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // Reticle at current hand tip
    val tip = Offset(cursor.x * w, cursor.y * h)
    drawCircle(
        color = bladeColor.copy(alpha = if (cursor.isActiveBlade) 0.9f else 0.55f),
        radius = if (cursor.isActiveBlade) 12f else 8f,
        center = tip
    )
    drawCircle(
        color = Color.White,
        radius = 4f,
        center = tip
    )
}

private fun DrawScope.drawFloatingCallout(
    callout: FloatingCallout,
    paint: Paint,
    w: Float,
    h: Float
) {
    paint.textSize = (20f * callout.scale).sp.toPx().coerceAtLeast(12f)
    paint.color = callout.color.toArgb()
    paint.alpha = (callout.alpha.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)
    val tx = (callout.x * w).coerceIn(24f, (w - 24f).coerceAtLeast(24f))
    val ty = (callout.y * h).coerceIn(24f, (h - 24f).coerceAtLeast(24f))
    drawContext.canvas.nativeCanvas.drawText(
        callout.text,
        tx,
        ty,
        paint
    )
}
