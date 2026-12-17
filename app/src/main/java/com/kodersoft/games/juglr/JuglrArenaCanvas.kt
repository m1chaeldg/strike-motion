package com.kodersoft.games.juglr

import android.graphics.Paint
import android.graphics.Typeface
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.sp
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun JuglrArenaCanvas(
    state: JuglrUiState,
    modifier: Modifier = Modifier
) {
    val popupPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val popupSubPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val shadowPaint = remember {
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
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val minDim = size.minDimension
        val elapsed = state.totalElapsedSec
        val theme = state.config.theme

        val shakeDx = if (state.screenShake > 0.01f) sin(elapsed * 58f) * 14f * state.screenShake else 0f
        val shakeDy = if (state.screenShake > 0.01f) cos(elapsed * 47f) * 10f * state.screenShake else 0f

        translate(left = shakeDx, top = shakeDy) {
            // 1. Arena Backdrop
            if (!theme.isLiveCameraAr) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(theme.skyTop, theme.skyBottom),
                        startY = 0f,
                        endY = h * 0.78f
                    ),
                    size = Size(w, h)
                )

                // Floor horizon & neon perspective grid
                val floorY = h * 0.78f
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(theme.floorTop, theme.floorBottom),
                        startY = floorY,
                        endY = h
                    ),
                    topLeft = Offset(0f, floorY),
                    size = Size(w, h - floorY)
                )
                drawLine(
                    color = theme.accentColor.copy(alpha = 0.55f),
                    start = Offset(0f, floorY),
                    end = Offset(w, floorY),
                    strokeWidth = 3f
                )
                for (i in -3..11) {
                    val topX = w * 0.5f + (i - 4) * (w * 0.07f)
                    val botX = (i / 8f) * w
                    drawLine(
                        color = theme.accentColor.copy(alpha = 0.16f),
                        start = Offset(topX, floorY),
                        end = Offset(botX, h),
                        strokeWidth = 2f
                    )
                }
                for (row in 1..4) {
                    val t = row / 4f
                    val y = floorY + (h - floorY) * (t * t)
                    drawLine(
                        color = theme.accentColor.copy(alpha = 0.14f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.5f
                    )
                }
            } else {
                // Live Room AR readability scrim
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            ArcadeNavy.copy(alpha = 0.34f),
                            Color.Transparent,
                            Color.Transparent,
                            ArcadeNavy.copy(alpha = 0.28f)
                        ),
                        startY = 0f,
                        endY = h
                    ),
                    size = Size(w, h)
                )
            }

            // 2. Slow-Mo Atmosphere Overlay
            if (state.slowMoRemainingSec > 0f) {
                val pulse = 0.5f + 0.5f * sin(elapsed * 5f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            ArcadeAqua.copy(alpha = 0.18f + 0.08f * pulse)
                        ),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = maxOf(w, h) * 0.75f
                    ),
                    size = Size(w, h)
                )
            }

            // 3. Mode Zone Dividers (Split Versus vs Co-op Pass Line)
            if (state.config.mode.isSplitScreen) {
                drawLine(
                    color = ArcadeGold.copy(alpha = 0.75f),
                    start = Offset(w * 0.5f, h * 0.12f),
                    end = Offset(w * 0.5f, h * 0.94f),
                    strokeWidth = 5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), elapsed * 40f),
                    cap = StrokeCap.Round
                )
            } else if (state.config.mode == JuglrGameMode.COOP_2P) {
                drawLine(
                    color = ArcadeMint.copy(alpha = 0.30f),
                    start = Offset(w * 0.5f, h * 0.16f),
                    end = Offset(w * 0.5f, h * 0.90f),
                    strokeWidth = 2.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 14f), 0f)
                )
            }

            // 4. Floor Trampoline Power-Up Barrier
            if (state.trampolineRemainingSec > 0f) {
                val trampY = h * JuglrPhysics.TRAMPOLINE_Y_NORM
                val bounceWave = sin(elapsed * 10f) * 4f
                drawLine(
                    color = ArcadeMint.copy(alpha = 0.35f),
                    start = Offset(w * 0.03f, trampY),
                    end = Offset(w * 0.97f, trampY),
                    strokeWidth = 18f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = ArcadeMint,
                    start = Offset(w * 0.03f, trampY + bounceWave * 0.4f),
                    end = Offset(w * 0.97f, trampY + bounceWave * 0.4f),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
                val coilStep = w / 16f
                for (i in 1..15) {
                    val cx = i * coilStep
                    drawLine(
                        color = Color.White.copy(alpha = 0.72f),
                        start = Offset(cx, trampY),
                        end = Offset(cx, trampY + 14f),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // 5. Full-Body Neon Silhouettes & Multiplier Colliders
            state.motion.silhouettes.forEach { rig ->
                drawSilhouetteRig(
                    rig = rig,
                    w = w,
                    h = h,
                    minDim = minDim,
                    elapsed = elapsed
                )
            }

            // 6. Floating Power-Up Orbs
            state.powerUps.forEach { pu ->
                drawPowerUpOrb(
                    pu = pu,
                    w = w,
                    h = h,
                    minDim = minDim,
                    elapsed = elapsed,
                    badgePaint = badgePaint
                )
            }

            // 7. Expanding Rings
            state.rings.forEach { ring ->
                if (!ring.x.isFinite() || !ring.y.isFinite() || !ring.progress.isFinite()) return@forEach
                val prog = ring.progress.coerceIn(0f, 1f)
                val cx = ring.x * w
                val cy = ring.y * h
                val r = (ring.maxRadiusNorm * minDim * (0.35f + 0.65f * prog)).coerceAtLeast(1f)
                val alpha = (1f - prog).coerceIn(0f, 1f)
                drawCircle(
                    color = ring.color.copy(alpha = alpha * 0.88f),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = (7f * (1f - prog * 0.65f)).coerceAtLeast(1f))
                )
            }

            // 8. Juggling Objects (with trails)
            state.objects.forEach { obj ->
                drawObjectTrail(obj, w, h, minDim)
                drawJuglrObject(
                    obj = obj,
                    w = w,
                    h = h,
                    minDim = minDim,
                    elapsed = elapsed,
                    badgePaint = badgePaint
                )
            }

            // 9. Particles & Confetti
            state.particles.forEach { p ->
                if (!p.x.isFinite() || !p.y.isFinite() || !p.size.isFinite()) return@forEach
                val px = p.x * w
                val py = p.y * h
                val sz = p.size.coerceAtLeast(1f)
                rotate(degrees = if (p.rotation.isFinite()) p.rotation else 0f, pivot = Offset(px, py)) {
                    drawRoundRect(
                        color = p.color.copy(alpha = p.alpha.coerceIn(0f, 1f)),
                        topLeft = Offset(px - sz * 0.5f, py - sz * 0.35f),
                        size = Size(sz, sz * 0.7f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
            }

            state.confetti.forEach { c ->
                if (!c.x.isFinite() || !c.y.isFinite() || !c.size.isFinite()) return@forEach
                val cx = c.x * w
                val cy = c.y * h
                val sz = c.size.coerceAtLeast(1f)
                rotate(degrees = if (c.rotation.isFinite()) c.rotation else 0f, pivot = Offset(cx, cy)) {
                    drawRect(
                        color = c.color,
                        topLeft = Offset(cx - sz * 0.5f, cy - sz * 0.3f),
                        size = Size(sz, sz * 0.6f)
                    )
                }
            }

            // 10. Floating Score & Style Popups
            val nc = drawContext.canvas.nativeCanvas
            state.popups.forEach { popup ->
                if (!popup.x.isFinite() || !popup.y.isFinite() || !popup.progress.isFinite()) return@forEach
                val prog = popup.progress.coerceIn(0f, 1f)
                val alpha = (1f - prog).coerceIn(0f, 1f)
                if (alpha <= 0.01f) return@forEach
                val popScale = 0.88f + 0.28f * sin(prog * PI.toFloat()).coerceAtLeast(0f)
                val titlePx = (20f * popScale).sp.toPx().coerceAtLeast(10f)
                popupPaint.textSize = titlePx
                val halfTitleW = popupPaint.measureText(popup.text) * 0.5f
                val tx = (popup.x * w).coerceIn(halfTitleW + 10f, (w - halfTitleW - 10f).coerceAtLeast(halfTitleW + 10f))
                val ty = (popup.y * h).coerceIn(titlePx + 8f, (h - 28f).coerceAtLeast(titlePx + 8f))
                val titleBaseline = ty - (popupPaint.descent() + popupPaint.ascent()) * 0.5f

                shadowPaint.textSize = titlePx
                shadowPaint.color = ArcadeNavy.copy(alpha = alpha * 0.82f).toArgb()
                popupPaint.color = popup.color.copy(alpha = alpha).toArgb()

                nc.drawText(popup.text, tx + 2f, titleBaseline + 2f, shadowPaint)
                nc.drawText(popup.text, tx, titleBaseline, popupPaint)

                popup.subtext?.let { sub ->
                    val subPx = 12.sp.toPx()
                    popupSubPaint.textSize = subPx
                    val halfSubW = popupSubPaint.measureText(sub) * 0.5f
                    val sx = (popup.x * w).coerceIn(halfSubW + 10f, (w - halfSubW - 10f).coerceAtLeast(halfSubW + 10f))
                    val sy = (ty + titlePx * 0.72f + 6f).coerceAtMost((h - 14f).coerceAtLeast(14f))
                    val subBaseline = sy - (popupSubPaint.descent() + popupSubPaint.ascent()) * 0.5f

                    shadowPaint.textSize = subPx
                    shadowPaint.color = ArcadeNavy.copy(alpha = alpha * 0.85f).toArgb()
                    popupSubPaint.color = Color.White.copy(alpha = alpha).toArgb()

                    nc.drawText(sub, sx + 1.5f, subBaseline + 1.5f, shadowPaint)
                    nc.drawText(sub, sx, subBaseline, popupSubPaint)
                }
            }
        }
    }
}

private fun DrawScope.drawSilhouetteRig(
    rig: JuglrSilhouetteRig,
    w: Float,
    h: Float,
    minDim: Float,
    elapsed: Float
) {
    val accent = rig.accentColor
    fun pt(j: JuglrSilhouetteJoint?): Offset? = j?.let { Offset(it.x * w, it.y * h) }

    val headPt = pt(rig.head)
    val ls = pt(rig.leftShoulder)
    val rs = pt(rig.rightShoulder)
    val le = pt(rig.leftElbow)
    val re = pt(rig.rightElbow)
    val lh = pt(rig.leftHand)
    val rh = pt(rig.rightHand)
    val lHip = pt(rig.leftHip)
    val rHip = pt(rig.rightHip)
    val lk = pt(rig.leftKnee)
    val rk = pt(rig.rightKnee)
    val lf = pt(rig.leftFoot)
    val rf = pt(rig.rightFoot)

    // Torso silhouette fill
    if (ls != null && rs != null && lHip != null && rHip != null) {
        val torsoPath = Path().apply {
            moveTo(ls.x, ls.y)
            lineTo(rs.x, rs.y)
            lineTo(rHip.x, rHip.y)
            lineTo(lHip.x, lHip.y)
            close()
        }
        drawPath(
            path = torsoPath,
            color = accent.copy(alpha = 0.22f)
        )
        drawPath(
            path = torsoPath,
            color = accent.copy(alpha = 0.65f),
            style = Stroke(width = 4f)
        )
    } else if (ls != null && rs != null) {
        // Shoulder bridge (2x Head/Shoulder zone!)
        drawLine(
            color = ArcadeGold.copy(alpha = 0.35f),
            start = ls,
            end = rs,
            strokeWidth = 22f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = ArcadeGold,
            start = ls,
            end = rs,
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )
    }

    fun drawLimb(a: Offset?, b: Offset?, color: Color, outerWidth: Float, innerWidth: Float) {
        if (a == null || b == null) return
        drawLine(color = color.copy(alpha = 0.28f), start = a, end = b, strokeWidth = outerWidth, cap = StrokeCap.Round)
        drawLine(color = color.copy(alpha = 0.88f), start = a, end = b, strokeWidth = innerWidth, cap = StrokeCap.Round)
    }

    val forearmOuter = if (rig.giantHandsActive) 34f else 22f
    // Upper arms
    drawLimb(ls, le, accent, 20f, 7f)
    drawLimb(rs, re, accent, 20f, 7f)
    // Forearms (1x collider)
    drawLimb(le ?: ls, lh, ArcadeAqua, forearmOuter, 8f)
    drawLimb(re ?: rs, rh, ArcadeAqua, forearmOuter, 8f)
    // Thighs & shins (Knee/Foot 3x zones)
    drawLimb(lHip ?: ls, lk, accent, 22f, 7f)
    drawLimb(rHip ?: rs, rk, accent, 22f, 7f)
    drawLimb(lk, lf, ArcadeMint, 22f, 8f)
    drawLimb(rk, rf, ArcadeMint, 22f, 8f)

    // Head (2x Header Zone)
    if (headPt != null) {
        val hr = rig.headRadius * minDim
        drawCircle(color = ArcadeGold.copy(alpha = 0.25f), radius = hr * 1.25f, center = headPt)
        drawCircle(color = ArcadeNavy.copy(alpha = 0.55f), radius = hr, center = headPt)
        drawCircle(color = ArcadeGold, radius = hr, center = headPt, style = Stroke(width = 4.5f))
    }

    // Shoulders (2x Zone)
    listOfNotNull(ls, rs).forEach { s ->
        drawCircle(color = ArcadeGold.copy(alpha = 0.45f), radius = 14f, center = s)
        drawCircle(color = Color.White, radius = 6f, center = s)
    }

    // Hands / Giant Hands Gauntlets (1x)
    val handRadiusPx = (if (rig.giantHandsActive) 0.088f else 0.044f) * minDim
    val handColor = if (rig.giantHandsActive) ArcadeCoral else ArcadeAqua
    val handPulse = if (rig.giantHandsActive) 1f + 0.08f * sin(elapsed * 9f) else 1f
    listOfNotNull(lh, rh).forEach { hPt ->
        drawCircle(
            color = handColor.copy(alpha = 0.28f),
            radius = handRadiusPx * 1.18f * handPulse,
            center = hPt
        )
        drawCircle(
            color = handColor,
            radius = handRadiusPx * handPulse,
            center = hPt,
            style = Stroke(width = if (rig.giantHandsActive) 5f else 3.5f)
        )
        drawCircle(color = Color.White, radius = 6f, center = hPt)
    }

    // Knees & Feet (3x Hacky Sack Zone)
    val lowerRadiusPx = 0.042f * minDim
    listOfNotNull(lk, rk, lf, rf).forEach { kPt ->
        drawCircle(color = ArcadeMint.copy(alpha = 0.26f), radius = lowerRadiusPx, center = kPt)
        drawCircle(color = ArcadeMint, radius = lowerRadiusPx * 0.85f, center = kPt, style = Stroke(width = 3.5f))
        drawCircle(color = Color.White, radius = 5.5f, center = kPt)
    }
}

private fun DrawScope.drawObjectTrail(
    obj: JuglrObjectEntity,
    w: Float,
    h: Float,
    minDim: Float
) {
    if (obj.trail.isEmpty()) return
    val trailColor = if (obj.type == JuglrObjectType.GOLDEN_STAR) ArcadeGold else ArcadeAqua
    val r = obj.radiusNorm * minDim
    obj.trail.forEachIndexed { idx, (tx, ty) ->
        val frac = (idx + 1f) / obj.trail.size.toFloat()
        drawCircle(
            color = trailColor.copy(alpha = frac * 0.28f),
            radius = r * frac * 0.82f,
            center = Offset(tx * w, ty * h)
        )
    }
}

private fun DrawScope.drawJuglrObject(
    obj: JuglrObjectEntity,
    w: Float,
    h: Float,
    minDim: Float,
    elapsed: Float,
    badgePaint: Paint
) {
    if (!obj.x.isFinite() || !obj.y.isFinite() || !obj.radiusNorm.isFinite()) return
    val cx = obj.x * w
    val cy = obj.y * h
    val center = Offset(cx, cy)
    val r = (obj.radiusNorm * minDim).coerceAtLeast(2f)

    when (obj.type) {
        JuglrObjectType.STANDARD_BALL -> {
            rotate(degrees = obj.rotationDeg, pivot = center) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, ArcadeAqua, Color(0xFF0284C7)),
                        center = Offset(cx - r * 0.3f, cy - r * 0.3f),
                        radius = r * 1.4f
                    ),
                    radius = r,
                    center = center
                )
                // Beach / Soccer stripe arcs
                drawArc(
                    color = ArcadeCoral,
                    startAngle = -35f,
                    sweepAngle = 70f,
                    useCenter = true,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f)
                )
                drawArc(
                    color = ArcadeGold,
                    startAngle = 145f,
                    sweepAngle = 70f,
                    useCenter = true,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f)
                )
                drawCircle(color = Color.White, radius = r, center = center, style = Stroke(width = 3f))
            }
        }

        JuglrObjectType.BALLOON -> {
            // String below balloon
            val stringWave = sin(elapsed * 5f + obj.driftPhase) * (r * 0.25f)
            val path = Path().apply {
                moveTo(cx, cy + r * 1.05f)
                quadraticTo(cx + stringWave, cy + r * 1.55f, cx - stringWave * 0.5f, cy + r * 2.0f)
            }
            drawPath(path = path, color = Color.White.copy(alpha = 0.72f), style = Stroke(width = 2.5f))

            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, ArcadeBerry, Color(0xFF7E22CE)),
                    center = Offset(cx - r * 0.28f, cy - r * 0.32f),
                    radius = r * 1.5f
                ),
                topLeft = Offset(cx - r * 0.88f, cy - r * 1.08f),
                size = Size(r * 1.76f, r * 2.12f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.60f),
                radius = r * 0.20f,
                center = Offset(cx - r * 0.32f, cy - r * 0.42f)
            )
        }

        JuglrObjectType.HEAVY_BALL -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF94A3B8), Color(0xFF334155), Color(0xFF0F172A)),
                    center = Offset(cx - r * 0.3f, cy - r * 0.35f),
                    radius = r * 1.4f
                ),
                radius = r,
                center = center
            )
            drawCircle(
                color = ArcadeGold,
                radius = r,
                center = center,
                style = Stroke(width = 4f)
            )
            badgePaint.color = ArcadeGold.toArgb()
            badgePaint.textSize = 13.sp.toPx()
            val baselineY = cy - (badgePaint.descent() + badgePaint.ascent()) * 0.5f
            drawContext.canvas.nativeCanvas.drawText("2x", cx, baselineY, badgePaint)
        }

        JuglrObjectType.SUPER_BALL -> {
            val pulse = 1f + 0.08f * sin(elapsed * 14f)
            drawCircle(
                color = ArcadeMint.copy(alpha = 0.28f),
                radius = r * 1.38f * pulse,
                center = center
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, ArcadeMint, ArcadeAqua),
                    center = Offset(cx - r * 0.22f, cy - r * 0.22f),
                    radius = r * 1.25f
                ),
                radius = r,
                center = center
            )
            drawCircle(
                color = Color.White,
                radius = r,
                center = center,
                style = Stroke(width = 3f)
            )
        }

        JuglrObjectType.BOMB -> {
            val flash = sin(elapsed * 16f) > 0f
            val auraColor = if (flash) ArcadeCoral else Color(0xFFDC2626)
            // Danger pulse aura
            drawCircle(
                color = auraColor.copy(alpha = 0.34f),
                radius = r * 1.45f,
                center = center
            )
            // Fuse cap & spark
            drawLine(
                color = Color(0xFFFDE68A),
                start = Offset(cx + r * 0.25f, cy - r * 0.85f),
                end = Offset(cx + r * 0.65f, cy - r * 1.35f),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = if (flash) ArcadeGold else ArcadeCoral,
                radius = r * 0.24f,
                center = Offset(cx + r * 0.68f, cy - r * 1.38f)
            )
            // Bomb sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF475569), Color(0xFF0F172A)),
                    center = Offset(cx - r * 0.3f, cy - r * 0.3f),
                    radius = r * 1.3f
                ),
                radius = r,
                center = center
            )
            drawCircle(
                color = auraColor,
                radius = r,
                center = center,
                style = Stroke(width = 4.5f)
            )
            // Warning X
            val xr = r * 0.38f
            drawLine(
                color = auraColor,
                start = Offset(cx - xr, cy - xr),
                end = Offset(cx + xr, cy + xr),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = auraColor,
                start = Offset(cx + xr, cy - xr),
                end = Offset(cx - xr, cy + xr),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
        }

        JuglrObjectType.GOLDEN_STAR -> {
            drawCircle(
                color = ArcadeGold.copy(alpha = 0.26f),
                radius = r * 1.35f,
                center = center
            )
            rotate(degrees = obj.rotationDeg, pivot = center) {
                val starPath = buildStarPath(center, outerR = r * 1.08f, innerR = r * 0.48f)
                drawPath(
                    path = starPath,
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, ArcadeGold, Color(0xFFD97706)),
                        center = center,
                        radius = r * 1.1f
                    )
                )
                drawPath(
                    path = starPath,
                    color = Color.White,
                    style = Stroke(width = 3f)
                )
            }
            // Show hit counter pips (0..2 of 3)
            for (pip in 0 until 3) {
                val filled = pip < obj.goldenBounces
                val px = cx + (pip - 1) * (r * 0.48f)
                val py = cy + r * 1.28f
                drawCircle(
                    color = if (filled) ArcadeGold else Color.White.copy(alpha = 0.35f),
                    radius = 5.5f,
                    center = Offset(px, py)
                )
            }
        }
    }
}

private fun DrawScope.drawPowerUpOrb(
    pu: JuglrPowerUpEntity,
    w: Float,
    h: Float,
    minDim: Float,
    elapsed: Float,
    badgePaint: Paint
) {
    if (!pu.x.isFinite() || !pu.y.isFinite() || !pu.radiusNorm.isFinite()) return
    val cx = pu.x * w
    val cy = pu.y * h
    val center = Offset(cx, cy)
    val r = (pu.radiusNorm * minDim).coerceAtLeast(2f)
    val pulse = 1f + 0.09f * sin(elapsed * 7f + pu.bobPhase)

    drawCircle(
        color = pu.type.accentColor.copy(alpha = 0.28f),
        radius = r * 1.35f * pulse,
        center = center
    )
    drawCircle(
        color = ArcadeNavy.copy(alpha = 0.90f),
        radius = r,
        center = center
    )
    drawCircle(
        color = pu.type.accentColor,
        radius = r,
        center = center,
        style = Stroke(width = 4.5f)
    )

    val tag = when (pu.type) {
        JuglrPowerUpType.SLOW_MO -> "0.5x"
        JuglrPowerUpType.GIANT_HANDS -> "2x HAND"
        JuglrPowerUpType.FLOOR_TRAMPOLINE -> "BOUNCE"
    }
    badgePaint.color = pu.type.accentColor.toArgb()
    badgePaint.textSize = 11.sp.toPx()
    val baselineY = cy - (badgePaint.descent() + badgePaint.ascent()) * 0.5f
    drawContext.canvas.nativeCanvas.drawText(tag, cx, baselineY, badgePaint)
}

private fun buildStarPath(center: Offset, outerR: Float, innerR: Float): Path {
    val path = Path()
    for (i in 0 until 10) {
        val angleRad = (-90.0 + i * 36.0) * PI / 180.0
        val rad = if (i % 2 == 0) outerR else innerR
        val x = center.x + (cos(angleRad) * rad).toFloat()
        val y = center.y + (sin(angleRad) * rad).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}
