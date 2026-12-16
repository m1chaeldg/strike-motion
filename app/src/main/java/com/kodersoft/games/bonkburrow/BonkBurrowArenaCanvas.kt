package com.kodersoft.games.bonkburrow

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BonkBurrowArenaCanvas(
    state: BonkBurrowUiState,
    liveArFrame: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1A3A1E))
    ) {
        if (state.setup.backdrop == BonkBurrowBackdrop.LIVE_AR && liveArFrame != null) {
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
            val shakeOffset = if (state.screenShake > 0.01f) {
                val mag = state.screenShake * h * 0.014f
                Offset(
                    x = sin(state.elapsedSec * 90f) * mag,
                    y = cos(state.elapsedSec * 110f) * mag
                )
            } else Offset.Zero

            translate(left = shakeOffset.x, top = shakeOffset.y) {
                if (state.setup.backdrop == BonkBurrowBackdrop.MEADOW_BURROW || liveArFrame == null) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1F4D2B),
                                Color(0xFF2E6B38),
                                Color(0xFF214B28)
                            )
                        )
                    )
                    // Subtle lawn stripes for TV readability
                    val stripeCount = 6
                    val stripeH = h / stripeCount
                    for (i in 0 until stripeCount step 2) {
                        drawRect(
                            color = Color.White.copy(alpha = 0.035f),
                            topLeft = Offset(0f, i * stripeH),
                            size = Size(w, stripeH)
                        )
                    }
                } else {
                    drawRect(color = Color.Black.copy(alpha = 0.25f))
                }

                // 2P split divider
                if (state.setup.gameMode == BonkBurrowGameMode.COMPETITIVE_2P) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.35f),
                        start = Offset(w * 0.5f, h * 0.14f),
                        end = Offset(w * 0.5f, h * 0.92f),
                        strokeWidth = 4f
                    )
                }

                // Draw burrow holes and critters
                state.holes.forEach { hole ->
                    val cx = hole.x * w
                    val cy = hole.y * h
                    val holeRx = h * 0.085f
                    val holeRy = h * 0.034f

                    // Dirt rim
                    drawOval(
                        color = Color(0xFF5D4037),
                        topLeft = Offset(cx - holeRx * 1.15f, cy - holeRy * 1.15f),
                        size = Size(holeRx * 2.3f, holeRy * 2.3f)
                    )
                    // Dark burrow pit
                    drawOval(
                        color = Color(0xFF1B100C),
                        topLeft = Offset(cx - holeRx, cy - holeRy),
                        size = Size(holeRx * 2f, holeRy * 2f)
                    )

                    if (hole.state != HoleCritterState.EMPTY && hole.popProgress > 0.02f) {
                        val critterR = h * BonkBurrowPhysics.CRITTER_RADIUS_SH
                        val popOffset = critterR * 1.45f * hole.popProgress
                        val critterCenter = Offset(cx, cy - popOffset * 0.55f)

                        // Body
                        drawCircle(
                            color = hole.critterType.furColor,
                            radius = critterR,
                            center = critterCenter
                        )
                        // Belly
                        drawCircle(
                            color = hole.critterType.bellyColor,
                            radius = critterR * 0.55f,
                            center = Offset(critterCenter.x, critterCenter.y + critterR * 0.22f)
                        )

                        if (hole.critterType == CritterType.SPIKED) {
                            // Helmet dome + metallic spikes
                            drawArc(
                                color = Color(0xFF37474F),
                                startAngle = 180f,
                                sweepAngle = 180f,
                                useCenter = true,
                                topLeft = Offset(critterCenter.x - critterR * 0.95f, critterCenter.y - critterR * 1.02f),
                                size = Size(critterR * 1.9f, critterR * 1.2f)
                            )
                            val spikeAngles = listOf(-135.0, -90.0, -45.0)
                            spikeAngles.forEach { deg ->
                                val rad = Math.toRadians(deg)
                                val base = Offset(
                                    critterCenter.x + (cos(rad) * critterR * 0.85f).toFloat(),
                                    critterCenter.y + (sin(rad) * critterR * 0.85f).toFloat()
                                )
                                val tip = Offset(
                                    critterCenter.x + (cos(rad) * critterR * 1.38f).toFloat(),
                                    critterCenter.y + (sin(rad) * critterR * 1.38f).toFloat()
                                )
                                drawLine(
                                    color = Color(0xFFECEFF1),
                                    start = base,
                                    end = tip,
                                    strokeWidth = 6f
                                )
                            }
                        } else {
                            // Cute mole eyes & nose
                            val eyeOffsetX = critterR * 0.30f
                            val eyeY = critterCenter.y - critterR * 0.22f
                            drawCircle(Color.Black, radius = critterR * 0.11f, center = Offset(critterCenter.x - eyeOffsetX, eyeY))
                            drawCircle(Color.Black, radius = critterR * 0.11f, center = Offset(critterCenter.x + eyeOffsetX, eyeY))
                            drawCircle(
                                color = if (hole.critterType == CritterType.GOLDEN) Color(0xFFFF6F00) else Color(0xFFE57373),
                                radius = critterR * 0.18f,
                                center = Offset(critterCenter.x, critterCenter.y - critterR * 0.02f)
                            )
                            if (hole.critterType == CritterType.GOLDEN) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.65f),
                                    radius = critterR * 1.12f,
                                    center = critterCenter,
                                    style = Stroke(width = 4f)
                                )
                            }
                        }

                        if (hole.state == HoleCritterState.BONKED) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.45f),
                                radius = critterR * 1.2f,
                                center = critterCenter
                            )
                        }
                    }
                }

                // Draw Comic Impact Stars ('BONK!')
                state.bursts.forEach { burst ->
                    val p = (burst.ageSec / burst.maxAgeSec).coerceIn(0f, 1f)
                    val bx = burst.x * w
                    val by = (burst.y - p * 0.05f) * h
                    val starR = h * (0.045f + p * 0.025f)
                    val alpha = (1f - p).coerceIn(0f, 1f)

                    val starPath = Path().apply {
                        val spikes = 10
                        for (i in 0 until spikes * 2) {
                            val r = if (i % 2 == 0) starR * 1.35f else starR * 0.65f
                            val angle = i * PI / spikes
                            val px = bx + (cos(angle) * r).toFloat()
                            val py = by + (sin(angle) * r).toFloat()
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(starPath, color = burst.color.copy(alpha = alpha * 0.85f))

                    val layout = textMeasurer.measure(
                        text = burst.text,
                        style = TextStyle(
                            color = Color.White.copy(alpha = alpha),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                    )
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(bx - layout.size.width / 2f, by - layout.size.height / 2f)
                    )
                }

                // Draw 2D Mallet Cursors (0.06 SH hitbox)
                state.mallets.forEach { mallet ->
                    val mx = mallet.x * w
                    val my = mallet.y * h
                    val r = h * mallet.radiusSh
                    val rimColor = if (mallet.ownerSlot == 0) ArcadeAqua else ArcadeCoral

                    drawCircle(
                        color = rimColor.copy(alpha = 0.24f),
                        radius = r,
                        center = Offset(mx, my)
                    )
                    drawCircle(
                        color = rimColor,
                        radius = r,
                        center = Offset(mx, my),
                        style = Stroke(width = 4f)
                    )
                    // Wooden mallet head
                    drawRoundRect(
                        color = Color(0xFFD84315),
                        topLeft = Offset(mx - r * 0.55f, my - r * 0.35f),
                        size = Size(r * 1.10f, r * 0.65f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = Color(0xFFFFCC80),
                        topLeft = Offset(mx - r * 0.14f, my + r * 0.25f),
                        size = Size(r * 0.28f, r * 0.65f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
        }
    }
}
