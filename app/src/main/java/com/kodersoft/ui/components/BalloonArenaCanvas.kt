package com.kodersoft.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.kodersoft.model.BalloonColorPalette
import com.kodersoft.model.BalloonEntity
import com.kodersoft.model.BalloonHandCursor
import com.kodersoft.model.BalloonKind
import com.kodersoft.model.BalloonTheme
import com.kodersoft.model.BalloonUiState
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeBerry
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.ArcadeMint
import com.kodersoft.ui.theme.ArcadeNavy
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BalloonArenaCanvas(
    state: BalloonUiState,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val rainbowColors = remember {
        listOf(ArcadeCoral, ArcadeGold, ArcadeMint, ArcadeAqua, ArcadeBerry)
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val theme = state.config.theme
        val elapsed = state.totalElapsedSec

        // 1. Sky & Theme Backdrop (transparent pass-through when Live Room AR is active!)
        if (!theme.isLiveCameraAr) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(theme.skyTop, theme.skyBottom),
                    startY = 0f,
                    endY = h * 0.85f
                ),
                size = Size(w, h)
            )

            drawThemeAtmosphere(theme, elapsed, w, h)

            // Rolling Party Meadow / Reef Floor
            val hillPath = Path().apply {
                moveTo(0f, h * 0.87f)
                quadraticTo(w * 0.25f, h * 0.81f, w * 0.52f, h * 0.86f)
                quadraticTo(w * 0.78f, h * 0.91f, w, h * 0.84f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = hillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(theme.groundTop, theme.groundBottom),
                    startY = h * 0.80f,
                    endY = h
                )
            )
        } else {
            // Subtle top & bottom scrim for HUD readability over bright living rooms
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        ArcadeNavy.copy(alpha = 0.28f),
                        Color.Transparent,
                        Color.Transparent,
                        ArcadeNavy.copy(alpha = 0.22f)
                    ),
                    startY = 0f,
                    endY = h
                ),
                size = Size(w, h)
            )
        }

        // Subtle festive bunting flags near top
        drawFestiveBunting(w = w, h = h, elapsed = elapsed, colors = rainbowColors)

        // 2. Fever & Freeze Atmosphere Overlays
        if (state.isFeverActive) {
            val pulse = (sin(elapsed * 8f) * 0.5f + 0.5f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        ArcadeGold.copy(alpha = 0.14f + 0.12f * pulse),
                        ArcadeBerry.copy(alpha = 0.20f)
                    ),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = maxOf(w, h) * 0.75f
                ),
                size = size
            )
        } else if (state.freezeRemainingSec > 0f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, ArcadeAqua.copy(alpha = 0.24f)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = maxOf(w, h) * 0.75f
                ),
                size = size
            )
        }

        // 3. 2-Player Side-by-Side Zone Divider
        if (state.config.playMode.isTwoPlayerSplit) {
            drawLine(
                color = Color.White.copy(alpha = 0.48f),
                start = Offset(w * 0.5f, h * 0.12f),
                end = Offset(w * 0.5f, h * 0.92f),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
        }

        // 4. Pop Expansion Rings
        state.rings.forEach { ring ->
            val cx = ring.x * w
            val cy = ring.y * h
            val r = ring.maxRadiusNorm * size.minDimension * (0.35f + 0.65f * ring.progress)
            val alpha = (1f - ring.progress).coerceIn(0f, 1f)
            drawCircle(
                color = ring.color.copy(alpha = alpha * 0.85f),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 7f * (1f - ring.progress * 0.7f))
            )
        }

        // 5. Floating Balloons
        state.balloons.forEach { balloon ->
            drawBalloon(
                balloon = balloon,
                w = w,
                h = h,
                minDim = size.minDimension,
                elapsed = elapsed,
                rainbowColors = rainbowColors,
                textMeasurer = textMeasurer
            )
        }

        // 6. Pop Shards & Confetti
        state.particles.forEach { p ->
            val px = p.x * w
            val py = p.y * h
            rotate(degrees = p.rotation, pivot = Offset(px, py)) {
                drawRoundRect(
                    color = p.color.copy(alpha = p.alpha.coerceIn(0f, 1f)),
                    topLeft = Offset(px - p.size * 0.5f, py - p.size * 0.35f),
                    size = Size(p.size, p.size * 0.7f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }

        state.confetti.forEach { c ->
            val cx = c.x * w
            val cy = c.y * h
            rotate(degrees = c.rotation, pivot = Offset(cx, cy)) {
                drawRect(
                    color = c.color,
                    topLeft = Offset(cx - c.size * 0.5f, cy - c.size * 0.3f),
                    size = Size(c.size, c.size * 0.6f)
                )
            }
        }

        // 7. Score Popups
        state.popups.forEach { popup ->
            val alpha = (1f - popup.progress).coerceIn(0f, 1f)
            val scale = 0.85f + 0.35f * sin(popup.progress * PI.toFloat()).coerceAtLeast(0f)
            val style = TextStyle(
                color = popup.color.copy(alpha = alpha),
                fontSize = (20f * scale).sp,
                fontWeight = FontWeight.ExtraBold
            )
            val measured = textMeasurer.measure(popup.text, style = style)
            val tx = (popup.x * w - measured.size.width * 0.5f).coerceIn(8f, w - measured.size.width - 8f)
            val ty = (popup.y * h - measured.size.height * 0.5f).coerceIn(8f, h - measured.size.height - 8f)

            // Crisp dark outline shadow for readability on bright skies
            val shadowStyle = style.copy(color = ArcadeNavy.copy(alpha = alpha * 0.75f))
            drawText(
                textMeasurer = textMeasurer,
                text = popup.text,
                topLeft = Offset(tx + 2f, ty + 2f),
                style = shadowStyle
            )
            drawText(
                textMeasurer = textMeasurer,
                text = popup.text,
                topLeft = Offset(tx, ty),
                style = style
            )
        }

        // 8. Live Hand-Tracking Wand Cursors (Camera Motion Mode)
        if (!state.motion.isTouchFallback) {
            state.motion.cursors.forEach { cursor ->
                drawHandWandCursor(cursor = cursor, w = w, h = h, elapsed = elapsed)
            }
        }
    }
}

private fun DrawScope.drawThemeAtmosphere(
    theme: BalloonTheme,
    elapsed: Float,
    w: Float,
    h: Float
) {
    when (theme) {
        BalloonTheme.LIVE_ROOM -> Unit
        BalloonTheme.SUNNY_BACKYARD, BalloonTheme.CARNIVAL_FAIR -> {
            // Soft drifting clouds
            for (i in 0 until 4) {
                val speed = 0.015f + i * 0.005f
                val cx = ((0.18f + i * 0.25f + elapsed * speed) % 1.24f - 0.12f) * w
                val cy = (0.18f + (i % 2) * 0.11f) * h
                val cloudAlpha = if (theme == BalloonTheme.SUNNY_BACKYARD) 0.78f else 0.34f
                val r = w * (0.065f + (i % 2) * 0.015f)
                drawCircle(Color.White.copy(alpha = cloudAlpha), r, Offset(cx, cy))
                drawCircle(Color.White.copy(alpha = cloudAlpha), r * 0.8f, Offset(cx - r * 0.72f, cy + r * 0.15f))
                drawCircle(Color.White.copy(alpha = cloudAlpha), r * 0.78f, Offset(cx + r * 0.75f, cy + r * 0.15f))
            }
        }

        BalloonTheme.SPACE_GLOW -> {
            for (i in 0 until 26) {
                val sx = ((i * 73 % 97) / 97f) * w
                val sy = ((i * 41 % 83) / 100f) * h
                val twinkle = 0.35f + 0.65f * (sin(elapsed * (1.8f + (i % 4) * 0.6f) + i) * 0.5f + 0.5f)
                drawCircle(
                    color = Color.White.copy(alpha = twinkle),
                    radius = if (i % 5 == 0) 4.2f else 2.4f,
                    center = Offset(sx, sy)
                )
            }
        }

        BalloonTheme.UNDERSEA_REEF -> {
            for (i in 0 until 14) {
                val bx = ((i * 61 % 91) / 91f) * w + sin(elapsed * 1.4f + i) * 14f
                val by = h - (((elapsed * (0.08f + (i % 3) * 0.03f) + i * 0.13f) % 1.0f) * h)
                val br = 6f + (i % 4) * 4f
                drawCircle(
                    color = Color.White.copy(alpha = 0.25f),
                    radius = br,
                    center = Offset(bx, by),
                    style = Stroke(width = 2f)
                )
            }
        }
    }
}

private fun DrawScope.drawFestiveBunting(
    w: Float,
    h: Float,
    elapsed: Float,
    colors: List<Color>
) {
    val flagCount = 12
    val step = w / flagCount
    val topY = h * 0.02f
    for (i in 0 until flagCount) {
        val x1 = i * step
        val x2 = (i + 1) * step
        val midX = (x1 + x2) * 0.5f
        val sag = sin((i + 0.5f) / flagCount * PI).toFloat() * h * 0.025f
        val sway = sin(elapsed * 2.2f + i * 0.6f) * 3f
        val path = Path().apply {
            moveTo(x1 + 3f, topY + sag * 0.6f)
            lineTo(x2 - 3f, topY + sag * 0.6f)
            lineTo(midX + sway, topY + sag + h * 0.034f)
            close()
        }
        drawPath(path = path, color = colors[i % colors.size].copy(alpha = 0.85f))
    }
}

private fun DrawScope.drawBalloon(
    balloon: BalloonEntity,
    w: Float,
    h: Float,
    minDim: Float,
    elapsed: Float,
    rainbowColors: List<Color>,
    textMeasurer: TextMeasurer
) {
    val cx = balloon.x * w
    val cy = balloon.y * h
    val popScale = 0.45f + 0.55f * balloon.spawnProgress.coerceIn(0f, 1f)
    val rx = balloon.radiusNorm * minDim * popScale
    val ry = rx * 1.18f

    // 1. Swaying curly string below knot
    val stringStartY = cy + ry + rx * 0.12f
    val swayOffset = sin(balloon.swayPhase) * rx * 0.38f
    val stringPath = Path().apply {
        moveTo(cx, stringStartY)
        cubicTo(
            cx - rx * 0.25f, stringStartY + ry * 0.42f,
            cx + rx * 0.28f + swayOffset, stringStartY + ry * 0.75f,
            cx + swayOffset * 0.8f, stringStartY + ry * 1.18f
        )
    }
    drawPath(
        path = stringPath,
        color = Color.White.copy(alpha = 0.72f),
        style = Stroke(width = 3f, cap = StrokeCap.Round)
    )

    // 2. Special Aura
    if (balloon.kind == BalloonKind.GOLDEN_STAR) {
        val pulse = 1.16f + 0.10f * sin(elapsed * 7f + balloon.id)
        drawCircle(
            color = ArcadeGold.copy(alpha = 0.28f),
            radius = ry * pulse,
            center = Offset(cx, cy)
        )
    } else if (balloon.kind == BalloonKind.RAINBOW_PINATA) {
        val pulse = 1.18f + 0.10f * sin(elapsed * 8f + balloon.id)
        drawCircle(
            color = ArcadeBerry.copy(alpha = 0.24f),
            radius = ry * pulse,
            center = Offset(cx, cy)
        )
    }

    // 3. Soft drop shadow
    drawOval(
        color = ArcadeNavy.copy(alpha = 0.18f),
        topLeft = Offset(cx - rx * 0.92f + 5f, cy - ry * 0.94f + 8f),
        size = Size(rx * 1.84f, ry * 1.88f)
    )

    // 4. Balloon Body
    val bodyBrush = if (balloon.kind == BalloonKind.RAINBOW_PINATA) {
        val shift = ((elapsed * 2f).toInt()) % rainbowColors.size
        val shifted = rainbowColors.drop(shift) + rainbowColors.take(shift)
        Brush.linearGradient(
            colors = shifted,
            start = Offset(cx - rx, cy - ry),
            end = Offset(cx + rx, cy + ry)
        )
    } else if (balloon.kind == BalloonKind.BOMB_OOPS) {
        Brush.radialGradient(
            colors = listOf(Color(0xFF7E22CE), Color(0xFF3B0764), Color(0xFF1E1B4B)),
            center = Offset(cx - rx * 0.28f, cy - ry * 0.28f),
            radius = ry * 1.35f
        )
    } else {
        Brush.radialGradient(
            colors = listOf(balloon.palette.highlight, balloon.palette.fill, balloon.palette.rim),
            center = Offset(cx - rx * 0.30f, cy - ry * 0.28f),
            radius = ry * 1.38f
        )
    }

    // Spiky aura for BOMB_OOPS so kids recognize it instantly
    if (balloon.kind == BalloonKind.BOMB_OOPS) {
        val spikes = 10
        val spikePath = Path()
        for (i in 0 until spikes * 2) {
            val angle = (i.toFloat() / (spikes * 2)) * (2f * PI.toFloat()) + elapsed * 0.7f
            val rad = if (i % 2 == 0) ry * 1.18f else ry * 0.92f
            val px = cx + cos(angle) * rad * 0.92f
            val py = cy + sin(angle) * rad
            if (i == 0) spikePath.moveTo(px, py) else spikePath.lineTo(px, py)
        }
        spikePath.close()
        drawPath(spikePath, color = ArcadeCoral.copy(alpha = 0.85f))
    }

    drawOval(
        brush = bodyBrush,
        topLeft = Offset(cx - rx, cy - ry),
        size = Size(rx * 2f, ry * 2f)
    )

    drawOval(
        color = Color.White.copy(alpha = 0.28f),
        topLeft = Offset(cx - rx, cy - ry),
        size = Size(rx * 2f, ry * 2f),
        style = Stroke(width = 2.5f)
    )

    // Knot triangle at bottom
    val knotColor = if (balloon.kind == BalloonKind.BOMB_OOPS) Color(0xFF3B0764) else balloon.palette.rim
    val knotPath = Path().apply {
        moveTo(cx, cy + ry - 1f)
        lineTo(cx - rx * 0.16f, cy + ry + rx * 0.16f)
        lineTo(cx + rx * 0.16f, cy + ry + rx * 0.16f)
        close()
    }
    drawPath(knotPath, color = knotColor)

    // Glossy specular shine crescent
    rotate(degrees = -24f, pivot = Offset(cx - rx * 0.36f, cy - ry * 0.34f)) {
        drawOval(
            color = Color.White.copy(alpha = 0.56f),
            topLeft = Offset(cx - rx * 0.52f, cy - ry * 0.56f),
            size = Size(rx * 0.32f, ry * 0.44f)
        )
    }

    // 5. Expressive Face or Special Emblem
    when (balloon.kind) {
        BalloonKind.GOLDEN_STAR -> {
            drawStarEmblem(cx, cy, rx * 0.48f, Color.White)
        }
        BalloonKind.RAINBOW_PINATA -> {
            val badgeStyle = TextStyle(
                color = Color.White,
                fontSize = (rx * 0.44f).coerceIn(12f, 24f).sp,
                fontWeight = FontWeight.ExtraBold
            )
            val m = textMeasurer.measure("x5", style = badgeStyle)
            drawText(
                textMeasurer = textMeasurer,
                text = "x5",
                topLeft = Offset(cx - m.size.width * 0.5f, cy - m.size.height * 0.5f),
                style = badgeStyle
            )
        }
        BalloonKind.CLOCK_FREEZE -> {
            drawCircle(
                color = Color.White.copy(alpha = 0.92f),
                radius = rx * 0.40f,
                center = Offset(cx, cy),
                style = Stroke(width = 4f)
            )
            drawLine(
                color = Color.White,
                start = Offset(cx, cy),
                end = Offset(cx, cy - rx * 0.24f),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(cx, cy),
                end = Offset(cx + rx * 0.20f, cy + rx * 0.08f),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
        }
        BalloonKind.BOMB_OOPS -> {
            // Grumpy X eyes & zigzag frown
            val eyeY = cy - ry * 0.10f
            val eyeOffset = rx * 0.30f
            val rEye = rx * 0.13f
            drawLine(ArcadeCoral, Offset(cx - eyeOffset - rEye, eyeY - rEye), Offset(cx - eyeOffset + rEye, eyeY + rEye), 4f, StrokeCap.Round)
            drawLine(ArcadeCoral, Offset(cx - eyeOffset + rEye, eyeY - rEye), Offset(cx - eyeOffset - rEye, eyeY + rEye), 4f, StrokeCap.Round)
            drawLine(ArcadeCoral, Offset(cx + eyeOffset - rEye, eyeY - rEye), Offset(cx + eyeOffset + rEye, eyeY + rEye), 4f, StrokeCap.Round)
            drawLine(ArcadeCoral, Offset(cx + eyeOffset + rEye, eyeY - rEye), Offset(cx + eyeOffset - rEye, eyeY + rEye), 4f, StrokeCap.Round)
            drawArc(
                color = Color.White,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - rx * 0.26f, cy + ry * 0.16f),
                size = Size(rx * 0.52f, ry * 0.28f),
                style = Stroke(width = 4f, cap = StrokeCap.Round)
            )
        }
        BalloonKind.CLASSIC, BalloonKind.MINI_BONUS -> {
            // Cute smiling face kids adore
            val eyeY = cy - ry * 0.05f
            val eyeOffset = rx * 0.24f
            drawCircle(ArcadeNavy.copy(alpha = 0.85f), rx * 0.085f, Offset(cx - eyeOffset, eyeY))
            drawCircle(ArcadeNavy.copy(alpha = 0.85f), rx * 0.085f, Offset(cx + eyeOffset, eyeY))
            drawCircle(Color.White, rx * 0.032f, Offset(cx - eyeOffset - rx * 0.02f, eyeY - rx * 0.02f))
            drawCircle(Color.White, rx * 0.032f, Offset(cx + eyeOffset - rx * 0.02f, eyeY - rx * 0.02f))
            drawArc(
                color = ArcadeNavy.copy(alpha = 0.85f),
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - rx * 0.20f, cy + ry * 0.04f),
                size = Size(rx * 0.40f, ry * 0.22f),
                style = Stroke(width = 3.2f, cap = StrokeCap.Round)
            )
        }
    }
}

private fun DrawScope.drawStarEmblem(cx: Float, cy: Float, outerR: Float, color: Color) {
    val innerR = outerR * 0.46f
    val path = Path()
    for (i in 0 until 10) {
        val angle = -PI.toFloat() / 2f + (i.toFloat() / 10f) * (2f * PI.toFloat())
        val r = if (i % 2 == 0) outerR else innerR
        val x = cx + cos(angle) * r
        val y = cy + sin(angle) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}

private fun DrawScope.drawHandWandCursor(
    cursor: BalloonHandCursor,
    w: Float,
    h: Float,
    elapsed: Float
) {
    val cx = cursor.x * w
    val cy = cursor.y * h
    val pulse = 1f + 0.12f * sin(elapsed * 9f + if (cursor.isLeftHand) 0f else 1.5f)
    val baseR = size.minDimension * 0.036f * pulse

    drawCircle(
        color = cursor.color.copy(alpha = 0.24f),
        radius = baseR * 1.8f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = cursor.color.copy(alpha = 0.85f),
        radius = baseR,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color.White,
        radius = baseR * 0.46f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color.White,
        radius = baseR * 1.15f,
        center = Offset(cx, cy),
        style = Stroke(width = 3f)
    )
}
