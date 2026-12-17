package com.kodersoft.games.airslash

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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.kodersoft.games.airslash.AirSlashHand
import com.kodersoft.games.airslash.AirSlashNoteRuntime
import com.kodersoft.games.airslash.AirSlashNoteType
import com.kodersoft.games.airslash.AirSlashPlayMode
import com.kodersoft.games.airslash.AirSlashPlayerState
import com.kodersoft.games.airslash.AirSlashSetupConfig
import com.kodersoft.games.airslash.AirSlashWallZone
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AirSlashArenaCanvas(
    setup: AirSlashSetupConfig,
    songTimeSec: Float,
    p1: AirSlashPlayerState,
    p2: AirSlashPlayerState?,
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // Stage background
        drawRect(
            brush = Brush.verticalGradient(listOf(setup.stageTheme.bgTop, setup.stageTheme.bgBottom)),
            size = size
        )

        if (setup.stageLightsAndCrowd) {
            drawStageLightsAndCrowd(w, h, songTimeSec, setup.stageTheme.accent)
        }

        if (p2 == null) {
            drawPlayerViewport(
                vx = 0f,
                vy = 0f,
                vw = w,
                vh = h,
                setup = setup,
                songTimeSec = songTimeSec,
                player = p1,
                labelPaint = labelPaint
            )
        } else {
            val halfW = w * 0.5f
            clipRect(left = 0f, top = 0f, right = halfW, bottom = h) {
                drawPlayerViewport(0f, 0f, halfW, h, setup, songTimeSec, p1, labelPaint)
            }
            clipRect(left = halfW, top = 0f, right = w, bottom = h) {
                drawPlayerViewport(halfW, 0f, halfW, h, setup, songTimeSec, p2, labelPaint)
            }
            // Center split divider
            drawLine(
                color = setup.stageTheme.accent.copy(alpha = 0.7f),
                start = Offset(halfW, 0f),
                end = Offset(halfW, h),
                strokeWidth = 4f
            )
        }
    }
}

private fun DrawScope.drawStageLightsAndCrowd(w: Float, h: Float, songTimeSec: Float, accent: Color) {
    val sway = sin(songTimeSec * 2.4f) * 0.14f
    val beamColors = listOf(accent.copy(alpha = 0.13f), ArcadeCoral.copy(alpha = 0.10f))
    for (i in 0..1) {
        val originX = if (i == 0) w * 0.18f else w * 0.82f
        val targetX = w * (0.35f + i * 0.30f + sway * (if (i == 0) 1f else -1f))
        val path = Path().apply {
            moveTo(originX, 0f)
            lineTo(targetX - w * 0.12f, h)
            lineTo(targetX + w * 0.12f, h)
            close()
        }
        drawPath(path, color = beamColors[i])
    }

    // Subtle virtual crowd silhouettes at the bottom edge
    val crowdY = h * 0.94f
    val count = 18
    val step = w / count
    val bounce = kotlin.math.abs(sin(songTimeSec * 6.5f)) * 6f
    for (i in 0 until count) {
        val cx = step * (i + 0.5f)
        val bob = if (i % 2 == 0) bounce else -bounce * 0.5f
        drawCircle(
            color = Color.Black.copy(alpha = 0.36f),
            radius = step * 0.32f,
            center = Offset(cx, crowdY + bob)
        )
    }
}

private fun DrawScope.drawPlayerViewport(
    vx: Float,
    vy: Float,
    vw: Float,
    vh: Float,
    setup: AirSlashSetupConfig,
    songTimeSec: Float,
    player: AirSlashPlayerState,
    labelPaint: Paint
) {
    val effectiveTime = songTimeSec + setup.avOffsetMs / 1000f
    val approachWindowSec = (1.65f * setup.noteDistanceMultiplier /
        (setup.noteSpeedMultiplier * setup.difficulty.speedScale)).coerceIn(0.45f, 3.2f)

    // Calibrated 4x3 playspace rectangle
    val padX = vw * 0.08f
    val padY = vh * 0.12f
    val gridW = vw - padX * 2f
    val gridH = vh - padY * 2f
    val gridLeft = vx + padX
    val gridTop = vy + padY

    // Faint outer-reach arcs & 4x3 grid
    drawPlayspaceGrid(gridLeft, gridTop, gridW, gridH, setup.stageTheme.accent)

    if (setup.playMode == AirSlashPlayMode.SLASH) {
        draw3DSlashHighway(vx, vy, vw, vh, gridLeft, gridTop, gridW, gridH, setup.stageTheme.accent)
    }

    // Draw upcoming/active notes (far-to-near so closer notes draw on top)
    val visibleNotes = player.notes.filter { rt ->
        !rt.resolved &&
            rt.hitTimeSec - effectiveTime <= approachWindowSec &&
            effectiveTime - rt.endTimeSec <= 0.25f
    }.sortedByDescending { it.hitTimeSec }

    for (rt in visibleNotes) {
        if (setup.playMode == AirSlashPlayMode.SLASH) {
            drawSlashModeNote(
                rt = rt,
                effectiveTime = effectiveTime,
                approachWindowSec = approachWindowSec,
                vx = vx,
                vy = vy,
                vw = vw,
                vh = vh,
                gridLeft = gridLeft,
                gridTop = gridTop,
                gridW = gridW,
                gridH = gridH,
                highContrast = setup.highContrastNotes
            )
        } else {
            drawCatchModeNote(
                rt = rt,
                effectiveTime = effectiveTime,
                approachWindowSec = approachWindowSec,
                gridLeft = gridLeft,
                gridTop = gridTop,
                gridW = gridW,
                gridH = gridH,
                highContrast = setup.highContrastNotes
            )
        }
    }

    // Draw player's head dodge box indicator (subtle)
    player.headBoxCenter?.let { head ->
        val hx = gridLeft + head.x * gridW
        val hy = gridTop + head.y * gridH
        drawCircle(
            color = Color.White.copy(alpha = 0.28f),
            radius = gridW * 0.045f,
            center = Offset(hx, hy),
            style = Stroke(width = 2.5f)
        )
    }

    // Draw hand sabers / orbs + swept motion trails
    drawHandCursor(
        curr = player.leftWristNorm,
        prev = player.leftWristPrevNorm,
        speedSw = player.leftWristSpeedSw,
        color = ArcadeAqua,
        gridLeft = gridLeft,
        gridTop = gridTop,
        gridW = gridW,
        gridH = gridH,
        isSlashMode = setup.playMode == AirSlashPlayMode.SLASH
    )
    drawHandCursor(
        curr = player.rightWristNorm,
        prev = player.rightWristPrevNorm,
        speedSw = player.rightWristSpeedSw,
        color = ArcadeCoral,
        gridLeft = gridLeft,
        gridTop = gridTop,
        gridW = gridW,
        gridH = gridH,
        isSlashMode = setup.playMode == AirSlashPlayMode.SLASH
    )

    // Floating judgment callouts
    for (fb in player.feedbacks) {
        val alpha = (1f - fb.ageSec / 0.75f).coerceIn(0f, 1f)
        val fx = gridLeft + fb.x * gridW
        val fy = gridTop + fb.y * gridH
        drawFloatingLabel(fx, fy, fb.text, fb.subText, fb.color.copy(alpha = alpha), labelPaint)
    }
}

private fun DrawScope.drawPlayspaceGrid(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    accent: Color
) {
    // Faint outer-reach arc
    drawOval(
        color = accent.copy(alpha = 0.14f),
        topLeft = Offset(left - width * 0.04f, top - height * 0.04f),
        size = Size(width * 1.08f, height * 1.08f),
        style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f)))
    )

    // 4x3 hit grid
    val gridColor = Color.White.copy(alpha = 0.10f)
    for (col in 0..4) {
        val x = left + width * (col / 4f)
        drawLine(gridColor, Offset(x, top), Offset(x, top + height), strokeWidth = 1.5f)
    }
    for (row in 0..3) {
        val y = top + height * (row / 3f)
        drawLine(gridColor, Offset(left, y), Offset(left + width, y), strokeWidth = 1.5f)
    }
}

private fun DrawScope.draw3DSlashHighway(
    vx: Float,
    vy: Float,
    vw: Float,
    vh: Float,
    gridLeft: Float,
    gridTop: Float,
    gridW: Float,
    gridH: Float,
    accent: Color
) {
    val vanishX = vx + vw * 0.5f
    val vanishY = vy + vh * 0.28f
    val bottomY = gridTop + gridH

    // Highway rails from vanishing point to hit plane
    val railColor = accent.copy(alpha = 0.30f)
    drawLine(railColor, Offset(vanishX - vw * 0.05f, vanishY), Offset(gridLeft, bottomY), strokeWidth = 3f)
    drawLine(railColor, Offset(vanishX + vw * 0.05f, vanishY), Offset(gridLeft + gridW, bottomY), strokeWidth = 3f)
    drawLine(railColor.copy(alpha = 0.18f), Offset(vanishX, vanishY), Offset(vx + vw * 0.5f, bottomY), strokeWidth = 2f)

    // 2D hit-plane frame
    drawRoundRect(
        color = accent.copy(alpha = 0.28f),
        topLeft = Offset(gridLeft, gridTop),
        size = Size(gridW, gridH),
        cornerRadius = CornerRadius(18f, 18f),
        style = Stroke(width = 3f)
    )
}

private fun DrawScope.drawSlashModeNote(
    rt: AirSlashNoteRuntime,
    effectiveTime: Float,
    approachWindowSec: Float,
    vx: Float,
    vy: Float,
    vw: Float,
    vh: Float,
    gridLeft: Float,
    gridTop: Float,
    gridW: Float,
    gridH: Float,
    highContrast: Boolean
) {
    val note = rt.note
    val zNorm = ((rt.hitTimeSec - effectiveTime) / approachWindowSec).coerceIn(0f, 1f)
    val persp = (1f - zNorm * 0.78f).coerceIn(0.22f, 1f)

    val vanishX = vx + vw * 0.5f
    val vanishY = vy + vh * 0.28f

    if (note.type == AirSlashNoteType.OBSTACLE_WALL) {
        drawWallBarrier(note.wallZone, gridLeft, gridTop, gridW, gridH, persp, highContrast)
        return
    }

    val targetX = gridLeft + note.posX * gridW
    val targetY = gridTop + note.posY * gridH
    val cx = vanishX + (targetX - vanishX) * persp
    val cy = vanishY + (targetY - vanishY) * persp
    val baseRadius = (gridW.coerceAtMost(gridH) * 0.11f) * persp
    val color = noteColor(note.hand, note.type)

    if (note.type == AirSlashNoteType.SUSTAIN_SLIDE) {
        val endTargetX = gridLeft + note.endPosX * gridW
        val endTargetY = gridTop + note.endPosY * gridH
        val ex = vanishX + (endTargetX - vanishX) * persp
        val ey = vanishY + (endTargetY - vanishY) * persp
        drawLine(
            color = color.copy(alpha = 0.65f),
            start = Offset(cx, cy),
            end = Offset(ex, ey),
            strokeWidth = baseRadius * 0.65f,
            cap = StrokeCap.Round
        )
    }

    drawNoteBody(
        note = note,
        rt = rt,
        cx = cx,
        cy = cy,
        radius = baseRadius,
        color = color,
        highContrast = highContrast
    )
}

private fun DrawScope.drawCatchModeNote(
    rt: AirSlashNoteRuntime,
    effectiveTime: Float,
    approachWindowSec: Float,
    gridLeft: Float,
    gridTop: Float,
    gridW: Float,
    gridH: Float,
    highContrast: Boolean
) {
    val note = rt.note
    if (note.type == AirSlashNoteType.OBSTACLE_WALL) {
        val zNorm = ((rt.hitTimeSec - effectiveTime) / approachWindowSec).coerceIn(0f, 1f)
        drawWallBarrier(note.wallZone, gridLeft, gridTop, gridW, gridH, 1f - zNorm * 0.5f, highContrast)
        return
    }

    val cx = gridLeft + note.posX * gridW
    val cy = gridTop + note.posY * gridH
    val baseRadius = gridW.coerceAtMost(gridH) * 0.095f
    val color = noteColor(note.hand, note.type)

    // Shrinking approach ring
    val tRemaining = ((rt.hitTimeSec - effectiveTime) / approachWindowSec).coerceIn(0f, 1f)
    if (tRemaining > 0f) {
        drawCircle(
            color = color.copy(alpha = 0.75f),
            radius = baseRadius * (1f + tRemaining * 1.45f),
            center = Offset(cx, cy),
            style = Stroke(width = 4f)
        )
    }

    if (note.type == AirSlashNoteType.SUSTAIN_SLIDE) {
        val ex = gridLeft + note.endPosX * gridW
        val ey = gridTop + note.endPosY * gridH
        drawLine(
            color = color.copy(alpha = 0.55f),
            start = Offset(cx, cy),
            end = Offset(ex, ey),
            strokeWidth = baseRadius * 0.7f,
            cap = StrokeCap.Round
        )
        val dur = (rt.endTimeSec - rt.hitTimeSec).coerceAtLeast(0.25f)
        val prog = ((effectiveTime - rt.hitTimeSec) / dur).coerceIn(0f, 1f)
        val runnerX = cx + (ex - cx) * prog
        val runnerY = cy + (ey - cy) * prog
        drawNoteBody(note, rt, runnerX, runnerY, baseRadius, color, highContrast)
        return
    }

    drawNoteBody(note, rt, cx, cy, baseRadius, color, highContrast)
}

private fun DrawScope.drawWallBarrier(
    zone: AirSlashWallZone,
    gridLeft: Float,
    gridTop: Float,
    gridW: Float,
    gridH: Float,
    scale: Float,
    highContrast: Boolean
) {
    val wallColor = ArcadeCoral.copy(alpha = 0.34f * scale)
    val borderColor = if (highContrast) Color.White else ArcadeCoral
    val rectTopLeft: Offset
    val rectSize: Size

    when (zone) {
        AirSlashWallZone.LEFT_HALF -> {
            rectTopLeft = Offset(gridLeft, gridTop)
            rectSize = Size(gridW * 0.48f, gridH)
        }
        AirSlashWallZone.RIGHT_HALF -> {
            rectTopLeft = Offset(gridLeft + gridW * 0.52f, gridTop)
            rectSize = Size(gridW * 0.48f, gridH)
        }
        AirSlashWallZone.TOP_BAR -> {
            rectTopLeft = Offset(gridLeft, gridTop)
            rectSize = Size(gridW, gridH * 0.44f)
        }
    }

    drawRoundRect(
        color = wallColor,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = CornerRadius(14f, 14f)
    )
    drawRoundRect(
        color = borderColor.copy(alpha = 0.85f),
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = CornerRadius(14f, 14f),
        style = Stroke(width = if (highContrast) 5f else 3f)
    )
}

private fun DrawScope.drawNoteBody(
    note: AirSlashBeatNote,
    rt: AirSlashNoteRuntime,
    cx: Float,
    cy: Float,
    radius: Float,
    color: Color,
    highContrast: Boolean
) {
    // High-contrast outer halo
    if (highContrast) {
        drawCircle(
            color = Color.White,
            radius = radius * 1.15f,
            center = Offset(cx, cy),
            style = Stroke(width = 5f)
        )
    }

    // Base orb/block
    drawCircle(
        color = color.copy(alpha = 0.88f),
        radius = radius,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = radius,
        center = Offset(cx, cy),
        style = Stroke(width = 3f)
    )

    when (note.type) {
        AirSlashNoteType.DIRECTIONAL_SLASH -> {
            drawArrow(cx, cy, radius * 0.72f, note.dirDeg, Color.White)
        }
        AirSlashNoteType.CROSS_SLASH -> {
            drawArrow(cx - radius * 0.25f, cy, radius * 0.5f, 0f, Color.White)
            drawArrow(cx + radius * 0.25f, cy, radius * 0.5f, 180f, Color.White)
        }
        AirSlashNoteType.WHEEL_SPIRAL -> {
            val sweep = (rt.wheelAccumDeg / 240f).coerceIn(0f, 1f) * 360f
            drawArc(
                color = Color.White,
                startAngle = -90f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(cx - radius * 0.62f, cy - radius * 0.62f),
                size = Size(radius * 1.24f, radius * 1.24f),
                style = Stroke(width = 5f, cap = StrokeCap.Round)
            )
            if (sweep > 5f) {
                drawArc(
                    color = ArcadeGold,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(cx - radius * 1.15f, cy - radius * 1.15f),
                    size = Size(radius * 2.3f, radius * 2.3f),
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )
            }
        }
        AirSlashNoteType.BIG_STAR_DRUM -> {
            val pulse = 1f + 0.15f * sin(rt.drumReversals * 1.4f)
            drawCircle(
                color = ArcadeGold.copy(alpha = 0.38f),
                radius = radius * 1.35f * pulse,
                center = Offset(cx, cy)
            )
            drawCircle(color = Color.White, radius = radius * 0.35f, center = Offset(cx, cy))
        }
        else -> {
            drawCircle(color = Color.White.copy(alpha = 0.6f), radius = radius * 0.32f, center = Offset(cx, cy))
        }
    }
}

private fun DrawScope.drawArrow(cx: Float, cy: Float, len: Float, dirDeg: Float, color: Color) {
    val rad = dirDeg * PI.toFloat() / 180f
    val dx = cos(rad)
    val dy = sin(rad)
    val tip = Offset(cx + dx * len, cy + dy * len)
    val tail = Offset(cx - dx * len * 0.65f, cy - dy * len * 0.65f)
    drawLine(color, tail, tip, strokeWidth = 6f, cap = StrokeCap.Round)

    val perpX = -dy
    val perpY = dx
    val headLen = len * 0.42f
    val leftWing = Offset(tip.x - dx * headLen + perpX * headLen * 0.6f, tip.y - dy * headLen + perpY * headLen * 0.6f)
    val rightWing = Offset(tip.x - dx * headLen - perpX * headLen * 0.6f, tip.y - dy * headLen - perpY * headLen * 0.6f)
    drawLine(color, tip, leftWing, strokeWidth = 6f, cap = StrokeCap.Round)
    drawLine(color, tip, rightWing, strokeWidth = 6f, cap = StrokeCap.Round)
}

private fun DrawScope.drawHandCursor(
    curr: com.kodersoft.core.model.JointPoint?,
    prev: com.kodersoft.core.model.JointPoint?,
    speedSw: Float,
    color: Color,
    gridLeft: Float,
    gridTop: Float,
    gridW: Float,
    gridH: Float,
    isSlashMode: Boolean
) {
    if (curr == null) return
    val cx = gridLeft + curr.x * gridW
    val cy = gridTop + curr.y * gridH

    if (prev != null) {
        val px = gridLeft + prev.x * gridW
        val py = gridTop + prev.y * gridH
        drawLine(
            color = color.copy(alpha = if (speedSw >= 2.2f) 0.92f else 0.45f),
            start = Offset(px, py),
            end = Offset(cx, cy),
            strokeWidth = if (isSlashMode) 14f else 8f,
            cap = StrokeCap.Round
        )
    }

    drawCircle(color = color.copy(alpha = 0.35f), radius = 34f, center = Offset(cx, cy))
    drawCircle(color = color, radius = 18f, center = Offset(cx, cy))
    drawCircle(color = Color.White, radius = 8f, center = Offset(cx, cy))
}

private fun DrawScope.drawFloatingLabel(x: Float, y: Float, text: String, subText: String, color: Color, paint: Paint) {
    paint.textSize = 38f
    paint.color = color.toArgb()
    drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
    if (subText.isNotEmpty()) {
        paint.textSize = 24f
        drawContext.canvas.nativeCanvas.drawText(subText, x, y + 28f, paint)
    }
}

private fun noteColor(hand: AirSlashHand, type: AirSlashNoteType): Color {
    return when (type) {
        AirSlashNoteType.CROSS_SLASH -> ArcadeGold
        AirSlashNoteType.BIG_STAR_DRUM -> ArcadeGold
        AirSlashNoteType.WHEEL_SPIRAL -> ArcadeMint
        else -> when (hand) {
            AirSlashHand.LEFT -> ArcadeAqua
            AirSlashHand.RIGHT -> ArcadeCoral
            AirSlashHand.BOTH -> ArcadeGold
        }
    }
}
