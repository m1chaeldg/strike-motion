package com.kodersoft.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.input.pointer.pointerInput
import com.kodersoft.engine.BowlingPhysicsEngine
import com.kodersoft.model.BallState
import com.kodersoft.model.BallTheme
import com.kodersoft.model.ConfettiParticle
import com.kodersoft.model.PinState
import com.kodersoft.model.ThrowImpulse
import com.kodersoft.ui.theme.AlleyWallDark
import com.kodersoft.ui.theme.AlleyWallMid
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.BumperGlow
import com.kodersoft.ui.theme.GutterSlate
import com.kodersoft.ui.theme.LaneMapleDeep
import com.kodersoft.ui.theme.LaneMapleLight
import com.kodersoft.ui.theme.LaneMapleMid
import com.kodersoft.ui.theme.PinRedStripe
import com.kodersoft.ui.theme.PinWhite
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

@Composable
fun BowlingAlleyCanvas(
    ball: BallState,
    ballTheme: BallTheme,
    pins: List<PinState>,
    bumpersEnabled: Boolean,
    showAimGuide: Boolean,
    aimOffset: Float,
    spinPreview: Float,
    chargePower: Float,
    confetti: List<ConfettiParticle>,
    cameraShake: Float,
    touchControlsEnabled: Boolean,
    onTouchPreview: (aim: Float, spin: Float, charge: Float) -> Unit,
    onTouchRelease: (ThrowImpulse) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragStartOffset by remember { mutableFloatStateOf(0f) }
    var dragStartY by remember { mutableFloatStateOf(0f) }
    var dragDeltaX by remember { mutableFloatStateOf(0f) }
    var dragDeltaY by remember { mutableFloatStateOf(0f) }
    var currentAim by remember { mutableFloatStateOf(aimOffset) }

    val pointerMod = if (touchControlsEnabled) {
        Modifier.pointerInput(touchControlsEnabled, showAimGuide) {
            detectDragGestures(
                onDragStart = { start ->
                    dragStartOffset = ((start.x / size.width) - 0.5f) * 2.2f
                    dragStartY = start.y
                    dragDeltaX = 0f
                    dragDeltaY = 0f
                    currentAim = dragStartOffset.coerceIn(-0.80f, 0.80f)
                    onTouchPreview(currentAim, 0f, 0.25f)
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    dragDeltaX += dragAmount.x
                    dragDeltaY += dragAmount.y
                    val aim = (((change.position.x / size.width) - 0.5f) * 2.1f).coerceIn(-0.80f, 0.80f)
                    val swipeUp = (-dragDeltaY / (size.height * 0.35f)).coerceIn(0f, 1f)
                    val spin = (dragDeltaX / (size.width * 0.32f)).coerceIn(-1f, 1f)
                    currentAim = aim
                    onTouchPreview(aim, spin, swipeUp)
                },
                onDragEnd = {
                    val upwardDist = -dragDeltaY
                    if (upwardDist > 45f && showAimGuide) {
                        val speedRatio = (upwardDist / (size.height * 0.42f)).coerceIn(0.15f, 1f)
                        val speedMph = 11.0f + speedRatio * 10.5f
                        val spin = (dragDeltaX / (size.width * 0.32f)).coerceIn(-1f, 1f)
                        val launchAngle = (dragDeltaX / (size.width * 3.5f)).coerceIn(-0.08f, 0.08f)
                        onTouchRelease(
                            ThrowImpulse(
                                aimOffset = currentAim,
                                launchAngleRad = launchAngle,
                                speedMph = speedMph,
                                spinNormalized = spin
                            )
                        )
                    } else {
                        onTouchPreview(currentAim, 0f, 0f)
                    }
                }
            )
        }
    } else {
        Modifier
    }

    Canvas(modifier = modifier.fillMaxSize().then(pointerMod)) {
        val w = size.width
        val h = size.height
        val shakeX = if (cameraShake > 0.01f) sin(cameraShake * 55f) * cameraShake * 14f else 0f
        val shakeY = if (cameraShake > 0.01f) cos(cameraShake * 48f) * cameraShake * 10f else 0f

        val horizonY = h * 0.16f + shakeY
        val foulLineY = h * 0.90f + shakeY
        val centerX = w * 0.5f + shakeX
        val farHalfWidth = w * 0.165f
        val nearHalfWidth = w * 0.415f

        fun project(laneX: Float, laneZ: Float): Offset {
            val depth = laneZ.coerceIn(-0.06f, 1.12f)
            val t = (1f - depth).coerceIn(0f, 1.1f).pow(1.22f)
            val y = horizonY + (foulLineY - horizonY) * t
            val halfW = farHalfWidth + (nearHalfWidth - farHalfWidth) * t
            val x = centerX + laneX * halfW
            return Offset(x, y)
        }

        fun scaleAt(laneZ: Float): Float {
            val depth = laneZ.coerceIn(0f, 1.1f)
            val t = (1f - depth).coerceIn(0.05f, 1f).pow(1.15f)
            return 0.36f + 0.64f * t
        }

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(AlleyWallDark, AlleyWallMid, Color(0xFF284170)),
                startY = 0f,
                endY = h
            )
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ArcadeGold.copy(alpha = 0.28f), ArcadeCoral.copy(alpha = 0.10f), Color.Transparent),
                center = Offset(centerX, horizonY + h * 0.04f),
                radius = w * 0.52f
            ),
            radius = w * 0.52f,
            center = Offset(centerX, horizonY + h * 0.04f)
        )

        val pitTopLeft = project(-1.26f, 1.04f)
        val pitTopRight = project(1.26f, 1.04f)
        val pitBotLeft = project(-1.26f, 0.74f)
        drawRoundRect(
            color = Color(0xFF0D172B),
            topLeft = Offset(pitTopLeft.x - w * 0.03f, horizonY - h * 0.11f),
            size = Size((pitTopRight.x - pitTopLeft.x) + w * 0.06f, (pitBotLeft.y - (horizonY - h * 0.11f))),
            cornerRadius = CornerRadius(18f, 18f)
        )
        drawLine(
            color = ArcadeAqua.copy(alpha = 0.85f),
            start = Offset(pitTopLeft.x, horizonY - h * 0.075f),
            end = Offset(pitTopRight.x, horizonY - h * 0.075f),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )

        drawLaneQuad(::project, -1.24f, -0.96f, 0f, 1.02f, GutterSlate)
        drawLaneQuad(::project, 0.96f, 1.24f, 0f, 1.02f, GutterSlate)

        val lanePath = Path().apply {
            val bl = project(-0.96f, 0f)
            val br = project(0.96f, 0f)
            val tr = project(0.96f, 1.02f)
            val tl = project(-0.96f, 1.02f)
            moveTo(bl.x, bl.y)
            lineTo(br.x, br.y)
            lineTo(tr.x, tr.y)
            lineTo(tl.x, tl.y)
            close()
        }
        drawPath(
            path = lanePath,
            brush = Brush.verticalGradient(
                colors = listOf(LaneMapleDeep, LaneMapleMid, LaneMapleLight),
                startY = horizonY,
                endY = foulLineY
            )
        )

        for (board in -6..6) {
            val bx = board * 0.145f
            val p0 = project(bx, 0f)
            val p1 = project(bx, 1.02f)
            drawLine(
                color = Color(0xFFAD6D29).copy(alpha = 0.22f),
                start = p0,
                end = p1,
                strokeWidth = 1.5f
            )
        }
        drawPath(
            path = Path().apply {
                val bl = project(-0.45f, 0f)
                val br = project(0.45f, 0f)
                val tr = project(0.32f, 0.68f)
                val tl = project(-0.32f, 0.68f)
                moveTo(bl.x, bl.y)
                lineTo(br.x, br.y)
                lineTo(tr.x, tr.y)
                lineTo(tl.x, tl.y)
                close()
            },
            brush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f)),
                startY = project(0f, 0.68f).y,
                endY = foulLineY
            )
        )

        val arrowOffsets = floatArrayOf(-0.66f, -0.44f, -0.22f, 0f, 0.22f, 0.44f, 0.66f)
        arrowOffsets.forEachIndexed { idx, ax ->
            val az = 0.24f + (3 - abs(idx - 3)) * 0.022f
            val tip = project(ax, az + 0.032f)
            val left = project(ax - 0.045f, az)
            val right = project(ax + 0.045f, az)
            drawPath(
                path = Path().apply {
                    moveTo(tip.x, tip.y)
                    lineTo(right.x, right.y)
                    lineTo(left.x, left.y)
                    close()
                },
                color = if (idx == 3) ArcadeCoral.copy(alpha = 0.85f) else Color(0xFF7B4818).copy(alpha = 0.55f)
            )
        }

        val flLeft = project(-0.96f, 0.01f)
        val flRight = project(0.96f, 0.01f)
        drawLine(
            color = ArcadeCoral,
            start = flLeft,
            end = flRight,
            strokeWidth = 6f
        )

        if (bumpersEnabled) {
            drawBumperRail(::project, side = -1, flashed = ball.bumperFlashSide == -1)
            drawBumperRail(::project, side = 1, flashed = ball.bumperFlashSide == 1)
        }

        if (showAimGuide && !ball.isRolling) {
            val previewPoints = BowlingPhysicsEngine.predictTrajectoryPoints(
                aimOffset = aimOffset,
                spinNormalized = spinPreview,
                bumpersEnabled = bumpersEnabled
            )
            val ribbonColor = if (chargePower > 0.15f) ArcadeGold else ArcadeAqua
            for (i in 0 until previewPoints.size - 1) {
                val p0 = project(previewPoints[i].first, previewPoints[i].second)
                val p1 = project(previewPoints[i + 1].first, previewPoints[i + 1].second)
                val alpha = (1f - i / previewPoints.size.toFloat()) * 0.85f
                drawLine(
                    color = ribbonColor.copy(alpha = alpha),
                    start = p0,
                    end = p1,
                    strokeWidth = (10f * scaleAt(previewPoints[i].second)).coerceAtLeast(3f),
                    cap = StrokeCap.Round
                )
            }
            previewPoints.lastOrNull()?.let { end ->
                val endPt = project(end.first, end.second)
                drawCircle(color = ribbonColor.copy(alpha = 0.35f), radius = 18f, center = endPt)
                drawCircle(color = Color.White, radius = 7f, center = endPt, style = Stroke(width = 3f))
            }
        }

        if (ball.trail.size >= 2) {
            for (i in 0 until ball.trail.size - 1) {
                val t0 = ball.trail[i]
                val t1 = ball.trail[i + 1]
                val p0 = project(t0.first, t0.second)
                val p1 = project(t1.first, t1.second)
                val frac = (i + 1f) / ball.trail.size
                drawLine(
                    color = ballTheme.highlightColor.copy(alpha = frac * 0.55f),
                    start = p0,
                    end = p1,
                    strokeWidth = 22f * scaleAt(t1.second) * frac,
                    cap = StrokeCap.Round
                )
            }
        }

        val visiblePins = pins.filter { !it.wasAlreadyDown }.sortedByDescending { it.z }
        val ballDrawnBehindPins = ball.z > 0.86f
        if (ballDrawnBehindPins && ball.z < 1.07f) {
            drawBowlingBall(ball, ballTheme, ::project, ::scaleAt, w)
        }

        visiblePins.forEach { pin ->
            drawBowlingPin(pin, ::project, ::scaleAt, h)
        }

        if (!ballDrawnBehindPins && ball.z < 1.07f) {
            drawBowlingBall(ball, ballTheme, ::project, ::scaleAt, w)
        }

        confetti.forEach { c ->
            val pos = Offset(c.x * w, c.y * h)
            rotate(degrees = c.rotation, pivot = pos) {
                drawRoundRect(
                    color = c.color,
                    topLeft = Offset(pos.x - c.size * 0.6f, pos.y - c.size * 0.35f),
                    size = Size(c.size * 1.2f, c.size * 0.7f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }
    }
}

private fun DrawScope.drawLaneQuad(
    project: (Float, Float) -> Offset,
    xLeft: Float,
    xRight: Float,
    zNear: Float,
    zFar: Float,
    color: Color
) {
    val path = Path().apply {
        val bl = project(xLeft, zNear)
        val br = project(xRight, zNear)
        val tr = project(xRight, zFar)
        val tl = project(xLeft, zFar)
        moveTo(bl.x, bl.y)
        lineTo(br.x, br.y)
        lineTo(tr.x, tr.y)
        lineTo(tl.x, tl.y)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawBumperRail(
    project: (Float, Float) -> Offset,
    side: Int,
    flashed: Boolean
) {
    val xOuter = side * 1.04f
    val xInner = side * 0.90f
    val baseColor = if (flashed) ArcadeGold else BumperGlow
    val pNear = project((xOuter + xInner) * 0.5f, 0.01f)
    val pFar = project((xOuter + xInner) * 0.5f, 0.98f)
    drawLine(
        color = baseColor.copy(alpha = if (flashed) 0.55f else 0.28f),
        start = pNear,
        end = pFar,
        strokeWidth = if (flashed) 26f else 18f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = baseColor,
        start = pNear,
        end = pFar,
        strokeWidth = 9f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White.copy(alpha = 0.75f),
        start = Offset(pNear.x - side * 2f, pNear.y),
        end = Offset(pFar.x - side * 1f, pFar.y),
        strokeWidth = 2.5f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawBowlingPin(
    pin: PinState,
    project: (Float, Float) -> Offset,
    scaleAt: (Float) -> Float,
    canvasHeight: Float
) {
    val base = project(pin.x, pin.z)
    val s = scaleAt(pin.z)
    val pinHeight = canvasHeight * 0.145f * s
    val pinWidth = pinHeight * 0.34f

    drawOval(
        color = Color.Black.copy(alpha = 0.25f * (1f - pin.fallProgress * 0.5f)),
        topLeft = Offset(base.x - pinWidth * 0.7f, base.y - pinWidth * 0.2f),
        size = Size(pinWidth * 1.4f, pinWidth * 0.45f)
    )

    val tiltDeg = if (pin.isStanding) 0f else pin.fallAngleDeg * pin.fallProgress
    val alpha = (1f - (pin.fallProgress - 0.72f).coerceAtLeast(0f) * 2.2f).coerceIn(0.25f, 1f)

    rotate(degrees = tiltDeg, pivot = base) {
        val bodyPath = Path().apply {
            moveTo(base.x - pinWidth * 0.36f, base.y)
            cubicTo(
                base.x - pinWidth * 0.62f, base.y - pinHeight * 0.28f,
                base.x - pinWidth * 0.50f, base.y - pinHeight * 0.55f,
                base.x - pinWidth * 0.20f, base.y - pinHeight * 0.72f
            )
            cubicTo(
                base.x - pinWidth * 0.30f, base.y - pinHeight * 0.85f,
                base.x - pinWidth * 0.26f, base.y - pinHeight,
                base.x, base.y - pinHeight
            )
            cubicTo(
                base.x + pinWidth * 0.26f, base.y - pinHeight,
                base.x + pinWidth * 0.30f, base.y - pinHeight * 0.85f,
                base.x + pinWidth * 0.20f, base.y - pinHeight * 0.72f
            )
            cubicTo(
                base.x + pinWidth * 0.50f, base.y - pinHeight * 0.55f,
                base.x + pinWidth * 0.62f, base.y - pinHeight * 0.28f,
                base.x + pinWidth * 0.36f, base.y
            )
            close()
        }

        drawPath(
            path = bodyPath,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFDCE3F0).copy(alpha = alpha), PinWhite.copy(alpha = alpha), Color(0xFFCED8EB).copy(alpha = alpha)),
                startX = base.x - pinWidth * 0.6f,
                endX = base.x + pinWidth * 0.6f
            )
        )

        val neckY1 = base.y - pinHeight * 0.68f
        val neckY2 = base.y - pinHeight * 0.74f
        drawLine(
            color = PinRedStripe.copy(alpha = alpha),
            start = Offset(base.x - pinWidth * 0.24f, neckY1),
            end = Offset(base.x + pinWidth * 0.24f, neckY1),
            strokeWidth = (pinHeight * 0.055f).coerceAtLeast(2f)
        )
        drawLine(
            color = PinRedStripe.copy(alpha = alpha),
            start = Offset(base.x - pinWidth * 0.21f, neckY2),
            end = Offset(base.x + pinWidth * 0.21f, neckY2),
            strokeWidth = (pinHeight * 0.045f).coerceAtLeast(1.8f)
        )
    }
}

private fun DrawScope.drawBowlingBall(
    ball: BallState,
    theme: BallTheme,
    project: (Float, Float) -> Offset,
    scaleAt: (Float) -> Float,
    canvasWidth: Float
) {
    val groundPt = project(ball.x, ball.z)
    val s = scaleAt(ball.z)
    val radius = (canvasWidth * 0.072f * s).coerceIn(14f, 68f)
    val center = Offset(groundPt.x, groundPt.y - radius * 0.78f)

    drawOval(
        color = Color.Black.copy(alpha = 0.32f),
        topLeft = Offset(groundPt.x - radius * 0.95f, groundPt.y - radius * 0.24f),
        size = Size(radius * 1.9f, radius * 0.48f)
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(theme.highlightColor, theme.primaryColor, theme.accentColor),
            center = Offset(center.x - radius * 0.30f, center.y - radius * 0.30f),
            radius = radius * 1.38f
        ),
        radius = radius,
        center = center
    )

    val rad = Math.toRadians(ball.rollAngleDeg.toDouble())
    val holeYOffset = sin(rad).toFloat() * radius * 0.36f
    val holeXSpin = ball.spin * radius * 0.22f
    if (cos(rad) > -0.25) {
        val holeColor = Color(0xFF101B33).copy(alpha = 0.72f)
        val holeR = radius * 0.12f
        drawCircle(holeColor, holeR, Offset(center.x - radius * 0.16f + holeXSpin, center.y + holeYOffset - radius * 0.10f))
        drawCircle(holeColor, holeR, Offset(center.x + radius * 0.16f + holeXSpin, center.y + holeYOffset - radius * 0.10f))
        drawCircle(holeColor, holeR * 1.15f, Offset(center.x + holeXSpin, center.y + holeYOffset + radius * 0.18f))
    }

    drawCircle(
        color = Color.White.copy(alpha = 0.55f),
        radius = radius * 0.16f,
        center = Offset(center.x - radius * 0.36f, center.y - radius * 0.38f)
    )
}
