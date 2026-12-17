package com.kodersoft.games.paddlesmash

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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint

@Composable
fun PaddleSmashArenaCanvas(
    state: PaddleSmashUiState,
    liveArFrame: ImageBitmap? = null,
    modifier: Modifier = Modifier
) {
    val popupPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val badgePaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = android.graphics.Color.WHITE
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val theme = state.config.theme

        // 1. Background (Live Room AR or Retro Neon Grid)
        if (theme.isLiveCameraAr && liveArFrame != null) {
            drawImage(
                image = liveArFrame,
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1))
            )
            drawRect(Color(0xFF060A18).copy(alpha = 0.42f))
        } else {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(theme.bgTop, theme.bgBottom)
                )
            )
        }

        // Retro neon perspective/grid lines
        val gridAlpha = if (theme.isLiveCameraAr) 0.14f else 0.18f
        val cols = 12
        val rows = 18
        for (i in 1 until cols) {
            val gx = w * (i.toFloat() / cols)
            drawLine(
                color = theme.gridColor.copy(alpha = gridAlpha),
                start = Offset(gx, h * 0.085f),
                end = Offset(gx, h),
                strokeWidth = 1.2f
            )
        }
        for (j in 1 until rows) {
            val gy = h * (0.085f + (j.toFloat() / rows) * 0.915f)
            drawLine(
                color = theme.gridColor.copy(alpha = gridAlpha * 0.85f),
                start = Offset(w * 0.025f, gy),
                end = Offset(w * 0.975f, gy),
                strokeWidth = 1.2f
            )
        }

        // Playfield neon border
        drawRoundRect(
            color = theme.accentColor.copy(alpha = 0.55f),
            topLeft = Offset(w * 0.025f, h * 0.085f),
            size = Size(w * 0.95f, h * 0.90f),
            cornerRadius = CornerRadius(14f, 14f),
            style = Stroke(width = 3f)
        )

        // 2. Bricks
        for (brick in state.bricks) {
            val bw = brick.width * w
            val bh = brick.height * h
            val left = brick.x * w - bw / 2f
            val top = brick.y * h - bh / 2f
            val baseColor = if (brick.hitFlashMs > 0L) Color.White else brick.color

            // Outer neon glow
            drawRoundRect(
                color = baseColor.copy(alpha = 0.25f),
                topLeft = Offset(left - 3f, top - 3f),
                size = Size(bw + 6f, bh + 6f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            // Brick body
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(baseColor, baseColor.copy(alpha = 0.72f))
                ),
                topLeft = Offset(left, top),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // Top specular highlight
            drawRoundRect(
                color = Color.White.copy(alpha = 0.35f),
                topLeft = Offset(left + 3f, top + 2f),
                size = Size((bw - 6f).coerceAtLeast(2f), (bh * 0.28f).coerceAtLeast(2f)),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Armored rim & HP pips
            if (brick.isArmored) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.78f),
                    topLeft = Offset(left, top),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(6f, 6f),
                    style = Stroke(width = 2.2f)
                )
                val pipSpacing = 9f
                val startPipX = brick.x * w - ((brick.hp - 1) * pipSpacing) / 2f
                for (p in 0 until brick.hp) {
                    drawCircle(
                        color = Color(0xFF0F172A),
                        radius = 3.2f,
                        center = Offset(startPipX + p * pipSpacing, brick.y * h)
                    )
                }
            }
        }

        // 3. Moving Bumpers
        for (bumper in state.bumpers) {
            val bw = bumper.width * w
            val bh = bumper.height * h
            val left = bumper.x * w - bw / 2f
            val top = bumper.y * h - bh / 2f
            val col = if (bumper.hitFlashMs > 0L) Color.White else bumper.color

            drawRoundRect(
                color = col.copy(alpha = 0.32f),
                topLeft = Offset(left - 5f, top - 5f),
                size = Size(bw + 10f, bh + 10f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = col,
                topLeft = Offset(left, top),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.7f),
                topLeft = Offset(left + 6f, top + bh * 0.35f),
                size = Size((bw - 12f).coerceAtLeast(4f), bh * 0.3f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }

        // 4. Falling Power-Ups
        for (pu in state.fallingPowerUps) {
            val cx = pu.x * w
            val cy = pu.y * h
            val rx = pu.radius * w * 1.45f
            val ry = pu.radius * w * 0.85f
            drawRoundRect(
                color = pu.type.color.copy(alpha = 0.30f),
                topLeft = Offset(cx - rx - 4f, cy - ry - 4f),
                size = Size(rx * 2f + 8f, ry * 2f + 8f),
                cornerRadius = CornerRadius(ry + 4f, ry + 4f)
            )
            drawRoundRect(
                color = pu.type.color,
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
                cornerRadius = CornerRadius(ry, ry)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.85f),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
                cornerRadius = CornerRadius(ry, ry),
                style = Stroke(width = 2f)
            )
            badgePaint.textSize = (ry * 1.15f).coerceIn(18f, 34f)
            drawContext.canvas.nativeCanvas.drawText(
                pu.type.badge,
                cx,
                cy + badgePaint.textSize * 0.35f,
                badgePaint
            )
        }

        // 5. Laser Bolts
        for (laser in state.laserBolts) {
            val lx = laser.x * w
            val ly = laser.y * h
            drawLine(
                color = laser.color.copy(alpha = 0.45f),
                start = Offset(lx, ly),
                end = Offset(lx, ly + 28f),
                strokeWidth = 9f
            )
            drawLine(
                color = Color.White,
                start = Offset(lx, ly),
                end = Offset(lx, ly + 22f),
                strokeWidth = 3.5f
            )
        }

        // 6. Paddles with Energy Glow
        for (paddle in state.paddles) {
            val pw = paddle.width * w
            val ph = paddle.height * h
            val left = paddle.x * w - pw / 2f
            val top = paddle.y * h - ph / 2f
            val glowBoost = if (paddle.hitGlowMs > 0L) 0.55f else 0.28f
            val activeColor = when {
                paddle.laserTimerMs > 0L -> ArcadeCoral
                paddle.wideTimerMs > 0L -> ArcadeMint
                else -> paddle.color
            }

            // Outer energy aura
            drawRoundRect(
                color = activeColor.copy(alpha = glowBoost),
                topLeft = Offset(left - 10f, top - 8f),
                size = Size(pw + 20f, ph + 16f),
                cornerRadius = CornerRadius(ph, ph)
            )
            // Paddle core
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        activeColor.copy(alpha = 0.85f),
                        Color.White.copy(alpha = 0.95f),
                        activeColor.copy(alpha = 0.85f)
                    ),
                    startX = left,
                    endX = left + pw
                ),
                topLeft = Offset(left, top),
                size = Size(pw, ph),
                cornerRadius = CornerRadius(ph / 2f, ph / 2f)
            )
            // Laser emitter pods
            if (paddle.laserTimerMs > 0L) {
                val podRadius = 6f
                drawCircle(ArcadeCoral, podRadius, Offset(left + pw * 0.14f, top - 3f))
                drawCircle(ArcadeCoral, podRadius, Offset(left + pw * 0.86f, top - 3f))
            }
            // 2P player tag
            if (state.config.mode.isTwoPlayer) {
                badgePaint.textSize = 22f
                drawContext.canvas.nativeCanvas.drawText(
                    "P${paddle.playerIndex + 1}",
                    paddle.x * w,
                    top + ph + 24f,
                    badgePaint
                )
            }
        }

        // 7. Balls & Trails
        for (ball in state.balls) {
            val r = ball.radius * w.coerceAtMost(h)
            val trailSize = ball.trail.size
            ball.trail.forEachIndexed { idx, (tx, ty) ->
                val frac = (idx + 1).toFloat() / (trailSize + 1)
                drawCircle(
                    color = ArcadeAqua.copy(alpha = frac * 0.35f),
                    radius = r * (0.45f + frac * 0.45f),
                    center = Offset(tx * w, ty * h)
                )
            }
            val cx = ball.x * w
            val cy = ball.y * h
            drawCircle(
                color = ArcadeAqua.copy(alpha = 0.38f),
                radius = r * 1.55f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = ball.color,
                radius = r,
                center = Offset(cx, cy)
            )
            if (ball.attachedToPlayer != null) {
                drawLine(
                    color = ArcadeGold.copy(alpha = 0.75f),
                    start = Offset(cx, cy - r - 6f),
                    end = Offset(cx, cy - r - 42f),
                    strokeWidth = 3f
                )
            }
        }

        // 8. Particles
        for (pt in state.particles) {
            drawCircle(
                color = pt.color.copy(alpha = pt.alpha),
                radius = pt.radius * w,
                center = Offset(pt.x * w, pt.y * h)
            )
        }

        // 9. Floating Score Popups
        for (pop in state.popups) {
            popupPaint.textSize = 28f
            popupPaint.color = pop.color.toArgb()
            popupPaint.alpha = ((pop.lifeMs / 700f).coerceIn(0f, 1f) * 255).toInt()
            drawContext.canvas.nativeCanvas.drawText(
                pop.text,
                pop.x * w,
                pop.y * h,
                popupPaint
            )
        }
    }
}
