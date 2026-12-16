package com.kodersoft.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.kodersoft.model.JuglrArenaTheme
import com.kodersoft.model.JuglrCollider
import com.kodersoft.model.JuglrFloatingText
import com.kodersoft.model.JuglrLimbKind
import com.kodersoft.model.JuglrObject
import com.kodersoft.model.JuglrObjectKind
import com.kodersoft.model.JuglrParticle
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeBerry
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.ArcadeMint

@Composable
fun JuglrArenaCanvas(
    theme: JuglrArenaTheme,
    objects: List<JuglrObject>,
    colliders: List<JuglrCollider>,
    particles: List<JuglrParticle>,
    floatingTexts: List<JuglrFloatingText>,
    showColliders: Boolean,
    onTouchBump: (normX: Float, normY: Float) -> Unit,
    onAspectRatioChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (size.width > 0 && size.height > 0) {
                        onTouchBump(
                            offset.x / size.width.toFloat(),
                            offset.y / size.height.toFloat()
                        )
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        onAspectRatioChanged(w / h)

        // Subtle theme tint border
        val borderColor = when (theme) {
            JuglrArenaTheme.NEON_ARCADE -> ArcadeAqua.copy(alpha = 0.28f)
            JuglrArenaTheme.ROOFTOP_SUNSET -> ArcadeGold.copy(alpha = 0.28f)
            JuglrArenaTheme.CYBER_DOJO -> ArcadeBerry.copy(alpha = 0.28f)
        }
        drawRect(
            color = borderColor,
            topLeft = Offset.Zero,
            size = Size(w, h),
            style = Stroke(width = 6f)
        )

        // Hybrid Pose Colliders
        if (showColliders) {
            for (c in colliders) {
                val color = when {
                    c.limb.isPassive -> Color.White.copy(alpha = 0.22f)
                    c.limb == JuglrLimbKind.HEAD -> ArcadeGold.copy(alpha = 0.72f)
                    c.limb == JuglrLimbKind.HAND_LEFT || c.limb == JuglrLimbKind.HAND_RIGHT ->
                        ArcadeAqua.copy(alpha = 0.80f)
                    c.limb == JuglrLimbKind.KNEE_LEFT || c.limb == JuglrLimbKind.KNEE_RIGHT ||
                        c.limb == JuglrLimbKind.FOOT_LEFT || c.limb == JuglrLimbKind.FOOT_RIGHT ->
                        ArcadeMint.copy(alpha = 0.78f)
                    else -> ArcadeAqua.copy(alpha = 0.45f)
                }
                when (c) {
                    is JuglrCollider.Circle -> {
                        val center = Offset(c.x * w, c.y * h)
                        val r = c.radius * h
                        drawCircle(color = color.copy(alpha = 0.16f), radius = r, center = center)
                        drawCircle(
                            color = color,
                            radius = r,
                            center = center,
                            style = Stroke(width = 4f)
                        )
                    }
                    is JuglrCollider.Capsule -> {
                        val p1 = Offset(c.x1 * w, c.y1 * h)
                        val p2 = Offset(c.x2 * w, c.y2 * h)
                        drawLine(
                            color = color.copy(alpha = 0.35f),
                            start = p1,
                            end = p2,
                            strokeWidth = c.radius * h * 2f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = color,
                            start = p1,
                            end = p2,
                            strokeWidth = 4f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        // Active Juggle Objects + Top-Edge Off-Screen Indicators
        for (obj in objects) {
            val cx = obj.x * w
            val cy = obj.y * h
            val r = obj.radius * h

            if (cy + r < 0f) {
                // Draw downward arrow indicator at top edge
                val arrowX = cx.coerceIn(28f, w - 28f)
                val arrowColor = if (obj.kind.isHazard) ArcadeCoral else ArcadeGold
                val arrowPath = Path().apply {
                    moveTo(arrowX, 12f)
                    lineTo(arrowX - 14f, 34f)
                    lineTo(arrowX + 14f, 34f)
                    close()
                }
                drawPath(arrowPath, color = arrowColor)
                continue
            }

            val baseColor = when (obj.kind) {
                JuglrObjectKind.STANDARD_BALL -> ArcadeAqua
                JuglrObjectKind.BALLOON -> ArcadeBerry
                JuglrObjectKind.SUPER_BALL -> ArcadeGold
                JuglrObjectKind.HEAVY_BALL -> Color(0xFF90A4AE)
                JuglrObjectKind.BOMB -> Color(0xFF1F2430)
                JuglrObjectKind.POWER_UP_HEART -> ArcadeCoral
                JuglrObjectKind.POWER_UP_FEVER -> ArcadeMint
            }

            rotate(degrees = obj.rotationDeg, pivot = Offset(cx, cy)) {
                drawCircle(
                    color = baseColor,
                    radius = r,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.7f),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = if (obj.kind.isHazard) 5f else 3f)
                )
                if (obj.kind == JuglrObjectKind.STANDARD_BALL || obj.kind == JuglrObjectKind.SUPER_BALL) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.65f),
                        start = Offset(cx - r * 0.7f, cy),
                        end = Offset(cx + r * 0.7f, cy),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                } else if (obj.kind == JuglrObjectKind.BOMB) {
                    drawCircle(
                        color = ArcadeCoral,
                        radius = r * 0.34f,
                        center = Offset(cx, cy)
                    )
                    drawLine(
                        color = ArcadeGold,
                        start = Offset(cx, cy - r),
                        end = Offset(cx + r * 0.35f, cy - r * 1.45f),
                        strokeWidth = 5f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Hit-stop particles
        for (p in particles) {
            val alpha = (p.lifeSec / p.maxLifeSec).coerceIn(0f, 1f)
            drawCircle(
                color = Color(p.colorHex).copy(alpha = alpha),
                radius = p.radius * h,
                center = Offset(p.x * w, p.y * h)
            )
        }

        // Floating callouts
        for (ft in floatingTexts) {
            val alpha = (ft.lifeSec / ft.maxLifeSec).coerceIn(0f, 1f)
            val measured = textMeasurer.measure(
                text = ft.text,
                style = TextStyle(
                    color = Color(ft.colorHex).copy(alpha = alpha),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    (ft.x * w - measured.size.width / 2f).coerceIn(8f, (w - measured.size.width - 8f).coerceAtLeast(8f)),
                    (ft.y * h - measured.size.height / 2f).coerceIn(8f, (h - measured.size.height - 8f).coerceAtLeast(8f))
                )
            )
        }
    }
}
