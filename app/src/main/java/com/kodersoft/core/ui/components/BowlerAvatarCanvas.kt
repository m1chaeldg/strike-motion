package com.kodersoft.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kodersoft.core.model.AvatarMood
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.CosmeticCatalog
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeNavy
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Procedural Nintendo Switch Sports-inspired stylized bowler avatar.
 * Combines customizable skin tone, hair color, expressions, costumes, eyewear, and hats
 * crisply at any size from 34dp HUD badges up to 170dp Wardrobe showcases.
 */
@Composable
fun StylizedBowlerAvatar(
    loadout: BowlerLoadout,
    mood: AvatarMood = AvatarMood.NEUTRAL,
    size: Dp = 64.dp,
    ringColor: Color = ArcadeGold,
    backdropColor: Color = ArcadeNavy,
    modifier: Modifier = Modifier
) {
    val skin = CosmeticCatalog.skinTones.getOrElse(loadout.skinToneIndex) { CosmeticCatalog.skinTones[1] }
    val hair = CosmeticCatalog.hairColors.getOrElse(loadout.hairColorIndex) { CosmeticCatalog.hairColors[0] }
    val hat = CosmeticCatalog.byId(loadout.hatId)
    val costume = CosmeticCatalog.byId(loadout.costumeId)
    val eyewear = CosmeticCatalog.byId(loadout.eyewearId)

    Surface(
        shape = CircleShape,
        color = backdropColor,
        border = BorderStroke(if (size >= 80.dp) 3.dp else 2.dp, ringColor),
        shadowElevation = if (size >= 80.dp) 6.dp else 2.dp,
        modifier = modifier.size(size)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val cx = w * 0.5f

                // Radial studio backdrop glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            (costume?.primaryColor ?: ArcadeAqua).copy(alpha = 0.42f),
                            backdropColor
                        ),
                        center = Offset(cx, h * 0.45f),
                        radius = w * 0.62f
                    ),
                    radius = w * 0.5f,
                    center = Offset(cx, h * 0.5f)
                )

                // 1. Torso & Costume
                drawCostume(
                    costumeId = loadout.costumeId,
                    primary = costume?.primaryColor ?: ArcadeAqua,
                    secondary = costume?.secondaryColor ?: Color.White,
                    cx = cx,
                    w = w,
                    h = h
                )

                // 2. Neck
                drawRoundRect(
                    color = skin.copy(alpha = 0.90f),
                    topLeft = Offset(cx - w * 0.08f, h * 0.56f),
                    size = Size(w * 0.16f, h * 0.14f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                )

                // 3. Ears & Head
                val headCenter = Offset(cx, h * 0.45f)
                val headRadius = w * 0.21f
                drawCircle(color = skin, radius = headRadius * 0.24f, center = Offset(cx - headRadius * 0.96f, headCenter.y + headRadius * 0.08f))
                drawCircle(color = skin, radius = headRadius * 0.24f, center = Offset(cx + headRadius * 0.96f, headCenter.y + headRadius * 0.08f))

                // Back hair volume
                drawCircle(
                    color = hair,
                    radius = headRadius * 1.07f,
                    center = Offset(cx, headCenter.y - headRadius * 0.10f)
                )

                // Main face circle
                drawCircle(color = skin, radius = headRadius, center = headCenter)

                // Rosy sporty cheek highlights
                val blushColor = ArcadeCoral.copy(alpha = 0.22f)
                drawCircle(color = blushColor, radius = headRadius * 0.18f, center = Offset(cx - headRadius * 0.55f, headCenter.y + headRadius * 0.24f))
                drawCircle(color = blushColor, radius = headRadius * 0.18f, center = Offset(cx + headRadius * 0.55f, headCenter.y + headRadius * 0.24f))

                // Hair bangs (unless covered fully by helmet/beanie)
                if (loadout.hatId != "hat_cyber_helm" && loadout.hatId != "hat_beanie") {
                    val bangsPath = Path().apply {
                        moveTo(cx - headRadius * 0.95f, headCenter.y - headRadius * 0.18f)
                        quadraticTo(cx - headRadius * 0.45f, headCenter.y - headRadius * 1.08f, cx + headRadius * 0.15f, headCenter.y - headRadius * 0.72f)
                        quadraticTo(cx + headRadius * 0.65f, headCenter.y - headRadius * 1.02f, cx + headRadius * 0.95f, headCenter.y - headRadius * 0.22f)
                        quadraticTo(cx + headRadius * 0.45f, headCenter.y - headRadius * 0.56f, cx, headCenter.y - headRadius * 0.46f)
                        quadraticTo(cx - headRadius * 0.50f, headCenter.y - headRadius * 0.52f, cx - headRadius * 0.95f, headCenter.y - headRadius * 0.18f)
                        close()
                    }
                    drawPath(path = bangsPath, color = hair)
                }

                // 4. Eyes & Expression
                drawFaceExpression(headCenter, headRadius, mood)

                // 5. Eyewear / Glasses
                if (loadout.eyewearId != "eye_none" && eyewear != null) {
                    drawEyewear(
                        eyewearId = loadout.eyewearId,
                        primary = eyewear.primaryColor,
                        secondary = eyewear.secondaryColor,
                        headCenter = headCenter,
                        headRadius = headRadius
                    )
                }

                // 6. Hat / Headgear
                if (loadout.hatId != "hat_none" && hat != null) {
                    drawHat(
                        hatId = loadout.hatId,
                        primary = hat.primaryColor,
                        secondary = hat.secondaryColor,
                        headCenter = headCenter,
                        headRadius = headRadius
                    )
                }

                // Cheer sparkles on strike/winner mood
                if (mood == AvatarMood.CHEER) {
                    drawSparkle(Offset(w * 0.17f, h * 0.24f), w * 0.06f, ArcadeGold)
                    drawSparkle(Offset(w * 0.83f, h * 0.22f), w * 0.055f, ArcadeAqua)
                }
            }
        }
    }
}

private fun DrawScope.drawCostume(
    costumeId: String,
    primary: Color,
    secondary: Color,
    cx: Float,
    w: Float,
    h: Float
) {
    val shoulderTop = h * 0.65f
    val torsoW = w * 0.74f
    val torsoH = h * 0.42f

    // Base rounded shoulders/torso
    drawRoundRect(
        color = primary,
        topLeft = Offset(cx - torsoW * 0.5f, shoulderTop),
        size = Size(torsoW, torsoH),
        cornerRadius = CornerRadius(w * 0.28f, w * 0.28f)
    )

    when (costumeId) {
        "costume_retro_stripes" -> {
            // Classic 2-tone bowling shirt vertical panels
            drawRect(color = secondary, topLeft = Offset(cx - torsoW * 0.24f, shoulderTop), size = Size(torsoW * 0.14f, torsoH))
            drawRect(color = secondary, topLeft = Offset(cx + torsoW * 0.10f, shoulderTop), size = Size(torsoW * 0.14f, torsoH))
            drawCollarV(cx, shoulderTop, w, Color.White)
        }
        "costume_varsity" -> {
            // Contrasting varsity sleeves + snap stripe
            drawRoundRect(
                color = secondary.copy(alpha = 0.92f),
                topLeft = Offset(cx - torsoW * 0.5f, shoulderTop + h * 0.02f),
                size = Size(torsoW * 0.22f, torsoH),
                cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
            )
            drawRoundRect(
                color = secondary.copy(alpha = 0.92f),
                topLeft = Offset(cx + torsoW * 0.28f, shoulderTop + h * 0.02f),
                size = Size(torsoW * 0.22f, torsoH),
                cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
            )
            drawLine(color = Color.White, start = Offset(cx, shoulderTop + h * 0.05f), end = Offset(cx, h), strokeWidth = w * 0.03f)
        }
        "costume_vintage_tux", "costume_royal_blazer" -> {
            // Crisp white dress shirt V + bowtie / lapel
            val shirtV = Path().apply {
                moveTo(cx - w * 0.13f, shoulderTop)
                lineTo(cx + w * 0.13f, shoulderTop)
                lineTo(cx, shoulderTop + h * 0.26f)
                close()
            }
            drawPath(shirtV, Color.White)
            // Bowtie
            val bow = Path().apply {
                moveTo(cx - w * 0.09f, shoulderTop + h * 0.05f)
                lineTo(cx, shoulderTop + h * 0.085f)
                lineTo(cx - w * 0.09f, shoulderTop + h * 0.12f)
                close()
                moveTo(cx + w * 0.09f, shoulderTop + h * 0.05f)
                lineTo(cx, shoulderTop + h * 0.085f)
                lineTo(cx + w * 0.09f, shoulderTop + h * 0.12f)
                close()
            }
            drawPath(bow, secondary)
            drawCircle(color = secondary, radius = w * 0.024f, center = Offset(cx, shoulderTop + h * 0.085f))
        }
        "costume_cyber_jacket", "costume_neon_vest" -> {
            // Glowing neon chevron lines
            val chevron = Path().apply {
                moveTo(cx - torsoW * 0.32f, shoulderTop + h * 0.07f)
                lineTo(cx, shoulderTop + h * 0.18f)
                lineTo(cx + torsoW * 0.32f, shoulderTop + h * 0.07f)
            }
            drawPath(chevron, secondary.copy(alpha = 0.4f), style = Stroke(width = w * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(chevron, secondary, style = Stroke(width = w * 0.03f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        "costume_aloha", "costume_resort_legend" -> {
            // Tropical flower/sun bursts on shirt
            drawCircle(color = secondary, radius = w * 0.045f, center = Offset(cx - w * 0.16f, shoulderTop + h * 0.16f))
            drawCircle(color = Color.White, radius = w * 0.02f, center = Offset(cx - w * 0.16f, shoulderTop + h * 0.16f))
            drawCircle(color = secondary, radius = w * 0.04f, center = Offset(cx + w * 0.15f, shoulderTop + h * 0.12f))
            drawCircle(color = Color.White, radius = w * 0.018f, center = Offset(cx + w * 0.15f, shoulderTop + h * 0.12f))
            drawCollarV(cx, shoulderTop, w, secondary)
        }
        "costume_flame_hoodie" -> {
            // Hoodie drawstrings + glowing chest stripe
            drawLine(color = secondary, start = Offset(cx - w * 0.06f, shoulderTop + h * 0.03f), end = Offset(cx - w * 0.06f, shoulderTop + h * 0.22f), strokeWidth = w * 0.024f, cap = StrokeCap.Round)
            drawLine(color = secondary, start = Offset(cx + w * 0.06f, shoulderTop + h * 0.03f), end = Offset(cx + w * 0.06f, shoulderTop + h * 0.22f), strokeWidth = w * 0.024f, cap = StrokeCap.Round)
        }
        "costume_gold_jersey" -> {
            // Championship gold V trim & star emblem
            drawCollarV(cx, shoulderTop, w, secondary)
            drawSparkle(Offset(cx, shoulderTop + h * 0.18f), w * 0.06f, secondary)
        }
        else -> {
            // Classic sporty polo collar & shoulder stripe
            drawCollarV(cx, shoulderTop, w, secondary)
            drawLine(
                color = secondary.copy(alpha = 0.85f),
                start = Offset(cx - torsoW * 0.42f, shoulderTop + h * 0.14f),
                end = Offset(cx + torsoW * 0.42f, shoulderTop + h * 0.14f),
                strokeWidth = w * 0.032f
            )
        }
    }
}

private fun DrawScope.drawCollarV(cx: Float, shoulderTop: Float, w: Float, color: Color) {
    val path = Path().apply {
        moveTo(cx - w * 0.12f, shoulderTop)
        lineTo(cx, shoulderTop + w * 0.12f)
        lineTo(cx + w * 0.12f, shoulderTop)
    }
    drawPath(path, color, style = Stroke(width = w * 0.036f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawFaceExpression(headCenter: Offset, r: Float, mood: AvatarMood) {
    val eyeY = headCenter.y - r * 0.04f
    val eyeOffsetX = r * 0.36f
    val eyeColor = Color(0xFF1A2238)

    when (mood) {
        AvatarMood.CHEER -> {
            // Happy crescent eyes ^ ^
            for (dir in listOf(-1f, 1f)) {
                val ex = headCenter.x + dir * eyeOffsetX
                val arc = Path().apply {
                    moveTo(ex - r * 0.14f, eyeY + r * 0.03f)
                    quadraticTo(ex, eyeY - r * 0.14f, ex + r * 0.14f, eyeY + r * 0.03f)
                }
                drawPath(arc, eyeColor, style = Stroke(width = r * 0.10f, cap = StrokeCap.Round))
            }
            // Big open joyful smile
            val mouth = Path().apply {
                moveTo(headCenter.x - r * 0.32f, headCenter.y + r * 0.30f)
                quadraticTo(headCenter.x, headCenter.y + r * 0.68f, headCenter.x + r * 0.32f, headCenter.y + r * 0.30f)
                close()
            }
            drawPath(mouth, Color(0xFFD93B1A))
            drawLine(
                color = Color.White,
                start = Offset(headCenter.x - r * 0.22f, headCenter.y + r * 0.34f),
                end = Offset(headCenter.x + r * 0.22f, headCenter.y + r * 0.34f),
                strokeWidth = r * 0.08f,
                cap = StrokeCap.Round
            )
        }
        AvatarMood.SURPRISED -> {
            for (dir in listOf(-1f, 1f)) {
                val ex = headCenter.x + dir * eyeOffsetX
                drawCircle(color = eyeColor, radius = r * 0.12f, center = Offset(ex, eyeY))
                drawCircle(color = Color.White, radius = r * 0.04f, center = Offset(ex - r * 0.04f, eyeY - r * 0.04f))
            }
            drawCircle(color = Color(0xFFD93B1A), radius = r * 0.15f, center = Offset(headCenter.x, headCenter.y + r * 0.40f))
        }
        AvatarMood.FOCUSED -> {
            for (dir in listOf(-1f, 1f)) {
                val ex = headCenter.x + dir * eyeOffsetX
                drawCircle(color = eyeColor, radius = r * 0.10f, center = Offset(ex, eyeY))
                drawCircle(color = Color.White, radius = r * 0.035f, center = Offset(ex - r * 0.03f, eyeY - r * 0.03f))
                // Determined brow
                drawLine(
                    color = eyeColor,
                    start = Offset(ex - dir * r * 0.15f, eyeY - r * 0.16f),
                    end = Offset(ex + dir * r * 0.15f, eyeY - r * 0.23f),
                    strokeWidth = r * 0.075f,
                    cap = StrokeCap.Round
                )
            }
            // Confident slight grin
            val smirk = Path().apply {
                moveTo(headCenter.x - r * 0.22f, headCenter.y + r * 0.38f)
                quadraticTo(headCenter.x + r * 0.04f, headCenter.y + r * 0.48f, headCenter.x + r * 0.26f, headCenter.y + r * 0.32f)
            }
            drawPath(smirk, eyeColor, style = Stroke(width = r * 0.08f, cap = StrokeCap.Round))
        }
        else -> {
            // Friendly bright arcade eyes + warm smile
            for (dir in listOf(-1f, 1f)) {
                val ex = headCenter.x + dir * eyeOffsetX
                drawCircle(color = eyeColor, radius = r * 0.11f, center = Offset(ex, eyeY))
                drawCircle(color = Color.White, radius = r * 0.04f, center = Offset(ex - r * 0.035f, eyeY - r * 0.035f))
            }
            val smile = Path().apply {
                moveTo(headCenter.x - r * 0.26f, headCenter.y + r * 0.32f)
                quadraticTo(headCenter.x, headCenter.y + r * 0.56f, headCenter.x + r * 0.26f, headCenter.y + r * 0.32f)
            }
            drawPath(smile, eyeColor, style = Stroke(width = r * 0.085f, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawEyewear(
    eyewearId: String,
    primary: Color,
    secondary: Color,
    headCenter: Offset,
    headRadius: Float
) {
    val y = headCenter.y - headRadius * 0.05f
    val ex = headRadius * 0.38f

    when (eyewearId) {
        "eye_neon_goggles", "eye_sport_wrap" -> {
            // Sleek wrap-around visor bar
            drawRoundRect(
                color = primary,
                topLeft = Offset(headCenter.x - headRadius * 0.88f, y - headRadius * 0.22f),
                size = Size(headRadius * 1.76f, headRadius * 0.42f),
                cornerRadius = CornerRadius(headRadius * 0.18f, headRadius * 0.18f)
            )
            drawRoundRect(
                color = secondary,
                topLeft = Offset(headCenter.x - headRadius * 0.88f, y - headRadius * 0.22f),
                size = Size(headRadius * 1.76f, headRadius * 0.42f),
                cornerRadius = CornerRadius(headRadius * 0.18f, headRadius * 0.18f),
                style = Stroke(width = headRadius * 0.07f)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.55f),
                start = Offset(headCenter.x - headRadius * 0.65f, y - headRadius * 0.10f),
                end = Offset(headCenter.x - headRadius * 0.10f, y - headRadius * 0.10f),
                strokeWidth = headRadius * 0.06f,
                cap = StrokeCap.Round
            )
        }
        "eye_pixel_visor" -> {
            // 8-bit blocky shades
            drawRect(color = primary, topLeft = Offset(headCenter.x - headRadius * 0.86f, y - headRadius * 0.18f), size = Size(headRadius * 1.72f, headRadius * 0.34f))
            drawRect(color = secondary, topLeft = Offset(headCenter.x - headRadius * 0.65f, y - headRadius * 0.10f), size = Size(headRadius * 0.14f, headRadius * 0.12f))
            drawRect(color = secondary, topLeft = Offset(headCenter.x + headRadius * 0.15f, y - headRadius * 0.10f), size = Size(headRadius * 0.14f, headRadius * 0.12f))
        }
        "eye_monocle" -> {
            // Single gold monocle on right eye + gold chain
            val mx = headCenter.x + ex
            drawCircle(color = secondary.copy(alpha = 0.45f), radius = headRadius * 0.27f, center = Offset(mx, y))
            drawCircle(color = primary, radius = headRadius * 0.27f, center = Offset(mx, y), style = Stroke(width = headRadius * 0.08f))
            drawLine(
                color = primary,
                start = Offset(mx + headRadius * 0.24f, y + headRadius * 0.12f),
                end = Offset(mx + headRadius * 0.34f, headCenter.y + headRadius * 0.72f),
                strokeWidth = headRadius * 0.05f,
                cap = StrokeCap.Round
            )
        }
        "eye_star_frames" -> {
            for (dir in listOf(-1f, 1f)) {
                drawSparkle(Offset(headCenter.x + dir * ex, y), headRadius * 0.36f, primary)
                drawCircle(color = secondary.copy(alpha = 0.65f), radius = headRadius * 0.14f, center = Offset(headCenter.x + dir * ex, y))
            }
            drawLine(color = primary, start = Offset(headCenter.x - ex * 0.35f, y), end = Offset(headCenter.x + ex * 0.35f, y), strokeWidth = headRadius * 0.07f)
        }
        else -> {
            // Aviators & Heart shades
            for (dir in listOf(-1f, 1f)) {
                val lx = headCenter.x + dir * ex
                drawRoundRect(
                    color = primary.copy(alpha = 0.88f),
                    topLeft = Offset(lx - headRadius * 0.32f, y - headRadius * 0.22f),
                    size = Size(headRadius * 0.64f, headRadius * 0.44f),
                    cornerRadius = CornerRadius(headRadius * 0.22f, headRadius * 0.22f)
                )
                drawRoundRect(
                    color = secondary,
                    topLeft = Offset(lx - headRadius * 0.32f, y - headRadius * 0.22f),
                    size = Size(headRadius * 0.64f, headRadius * 0.44f),
                    cornerRadius = CornerRadius(headRadius * 0.22f, headRadius * 0.22f),
                    style = Stroke(width = headRadius * 0.07f)
                )
            }
            drawLine(color = secondary, start = Offset(headCenter.x - headRadius * 0.12f, y - headRadius * 0.06f), end = Offset(headCenter.x + headRadius * 0.12f, y - headRadius * 0.06f), strokeWidth = headRadius * 0.07f)
        }
    }
}

private fun DrawScope.drawHat(
    hatId: String,
    primary: Color,
    secondary: Color,
    headCenter: Offset,
    headRadius: Float
) {
    val topY = headCenter.y - headRadius * 0.82f

    when (hatId) {
        "hat_royal_crown" -> {
            val crown = Path().apply {
                moveTo(headCenter.x - headRadius * 0.72f, topY + headRadius * 0.24f)
                lineTo(headCenter.x - headRadius * 0.80f, topY - headRadius * 0.56f)
                lineTo(headCenter.x - headRadius * 0.34f, topY - headRadius * 0.12f)
                lineTo(headCenter.x, topY - headRadius * 0.72f)
                lineTo(headCenter.x + headRadius * 0.34f, topY - headRadius * 0.12f)
                lineTo(headCenter.x + headRadius * 0.80f, topY - headRadius * 0.56f)
                lineTo(headCenter.x + headRadius * 0.72f, topY + headRadius * 0.24f)
                close()
            }
            drawPath(crown, primary)
            drawPath(crown, Color(0xFF9A6700), style = Stroke(width = headRadius * 0.06f, join = StrokeJoin.Round))
            // Jewels
            drawCircle(color = secondary, radius = headRadius * 0.10f, center = Offset(headCenter.x, topY + headRadius * 0.02f))
            drawCircle(color = ArcadeAqua, radius = headRadius * 0.075f, center = Offset(headCenter.x - headRadius * 0.38f, topY + headRadius * 0.06f))
            drawCircle(color = ArcadeAqua, radius = headRadius * 0.075f, center = Offset(headCenter.x + headRadius * 0.38f, topY + headRadius * 0.06f))
        }
        "hat_halo" -> {
            drawOval(
                color = primary.copy(alpha = 0.35f),
                topLeft = Offset(headCenter.x - headRadius * 0.86f, topY - headRadius * 0.62f),
                size = Size(headRadius * 1.72f, headRadius * 0.42f),
                style = Stroke(width = headRadius * 0.20f)
            )
            drawOval(
                color = primary,
                topLeft = Offset(headCenter.x - headRadius * 0.82f, topY - headRadius * 0.58f),
                size = Size(headRadius * 1.64f, headRadius * 0.34f),
                style = Stroke(width = headRadius * 0.10f)
            )
        }
        "hat_headband" -> {
            drawRoundRect(
                color = primary,
                topLeft = Offset(headCenter.x - headRadius * 1.02f, headCenter.y - headRadius * 0.62f),
                size = Size(headRadius * 2.04f, headRadius * 0.28f),
                cornerRadius = CornerRadius(headRadius * 0.12f, headRadius * 0.12f)
            )
            drawLine(
                color = secondary,
                start = Offset(headCenter.x - headRadius * 0.90f, headCenter.y - headRadius * 0.48f),
                end = Offset(headCenter.x + headRadius * 0.90f, headCenter.y - headRadius * 0.48f),
                strokeWidth = headRadius * 0.07f
            )
        }
        "hat_party_cone" -> {
            val cone = Path().apply {
                moveTo(headCenter.x - headRadius * 0.60f, topY + headRadius * 0.22f)
                lineTo(headCenter.x, topY - headRadius * 0.96f)
                lineTo(headCenter.x + headRadius * 0.60f, topY + headRadius * 0.22f)
                close()
            }
            drawPath(cone, primary)
            drawLine(color = secondary, start = Offset(headCenter.x - headRadius * 0.38f, topY - headRadius * 0.16f), end = Offset(headCenter.x + headRadius * 0.38f, topY - headRadius * 0.16f), strokeWidth = headRadius * 0.12f)
            drawCircle(color = secondary, radius = headRadius * 0.15f, center = Offset(headCenter.x, topY - headRadius * 0.96f))
        }
        "hat_fedora" -> {
            // Brim
            drawRoundRect(
                color = primary,
                topLeft = Offset(headCenter.x - headRadius * 1.28f, topY + headRadius * 0.08f),
                size = Size(headRadius * 2.56f, headRadius * 0.22f),
                cornerRadius = CornerRadius(headRadius * 0.12f, headRadius * 0.12f)
            )
            // Crown
            drawRoundRect(
                color = primary,
                topLeft = Offset(headCenter.x - headRadius * 0.78f, topY - headRadius * 0.56f),
                size = Size(headRadius * 1.56f, headRadius * 0.70f),
                cornerRadius = CornerRadius(headRadius * 0.24f, headRadius * 0.24f)
            )
            // Gold band
            drawRect(
                color = secondary,
                topLeft = Offset(headCenter.x - headRadius * 0.78f, topY - headRadius * 0.06f),
                size = Size(headRadius * 1.56f, headRadius * 0.16f)
            )
        }
        "hat_beanie" -> {
            // Knit dome + pom + cuff
            drawCircle(color = primary, radius = headRadius * 0.98f, center = Offset(headCenter.x, topY + headRadius * 0.40f))
            drawRoundRect(
                color = secondary,
                topLeft = Offset(headCenter.x - headRadius * 1.04f, topY + headRadius * 0.12f),
                size = Size(headRadius * 2.08f, headRadius * 0.34f),
                cornerRadius = CornerRadius(headRadius * 0.16f, headRadius * 0.16f)
            )
            drawCircle(color = secondary, radius = headRadius * 0.20f, center = Offset(headCenter.x, topY - headRadius * 0.62f))
        }
        "hat_bucket" -> {
            val bucket = Path().apply {
                moveTo(headCenter.x - headRadius * 1.24f, topY + headRadius * 0.34f)
                lineTo(headCenter.x - headRadius * 0.84f, topY - headRadius * 0.44f)
                lineTo(headCenter.x + headRadius * 0.84f, topY - headRadius * 0.44f)
                lineTo(headCenter.x + headRadius * 1.24f, topY + headRadius * 0.34f)
                close()
            }
            drawPath(bucket, primary)
            drawLine(color = secondary, start = Offset(headCenter.x - headRadius * 0.95f, topY + headRadius * 0.02f), end = Offset(headCenter.x + headRadius * 0.95f, topY + headRadius * 0.02f), strokeWidth = headRadius * 0.14f)
        }
        "hat_retro_visor" -> {
            // Open-top visor band + curved bill
            drawRoundRect(
                color = primary,
                topLeft = Offset(headCenter.x - headRadius * 1.04f, topY + headRadius * 0.14f),
                size = Size(headRadius * 2.08f, headRadius * 0.26f),
                cornerRadius = CornerRadius(headRadius * 0.12f, headRadius * 0.12f)
            )
            drawRoundRect(
                color = secondary,
                topLeft = Offset(headCenter.x - headRadius * 0.72f, topY + headRadius * 0.32f),
                size = Size(headRadius * 1.92f, headRadius * 0.18f),
                cornerRadius = CornerRadius(headRadius * 0.12f, headRadius * 0.12f)
            )
        }
        else -> {
            // Arcade Cap & Cyber Visor Cap
            drawArc(
                color = primary,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(headCenter.x - headRadius * 1.02f, topY - headRadius * 0.52f),
                size = Size(headRadius * 2.04f, headRadius * 1.48f)
            )
            // Front badge emblem
            drawCircle(color = secondary, radius = headRadius * 0.18f, center = Offset(headCenter.x, topY - headRadius * 0.10f))
            // Cap bill extending right
            drawRoundRect(
                color = secondary,
                topLeft = Offset(headCenter.x - headRadius * 0.92f, topY + headRadius * 0.16f),
                size = Size(headRadius * 2.28f, headRadius * 0.20f),
                cornerRadius = CornerRadius(headRadius * 0.12f, headRadius * 0.12f)
            )
        }
    }
}

private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
    val path = Path()
    for (i in 0 until 8) {
        val angle = (i * PI / 4.0)
        val r = if (i % 2 == 0) radius else radius * 0.36f
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}
