package com.kodersoft.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.kodersoft.engine.CourtPhysicsEngine
import com.kodersoft.model.CosmeticCatalog
import com.kodersoft.model.CourtCameraPerspective
import com.kodersoft.model.CourtPlayerState
import com.kodersoft.model.CourtSport
import com.kodersoft.model.CourtTeam
import com.kodersoft.model.CourtUiState
import com.kodersoft.model.Handedness
import com.kodersoft.model.ShotSpinType
import com.kodersoft.model.ShotType
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.ArcadeMint
import com.kodersoft.ui.theme.ArcadeNavy
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-bleed 3D-perspective Tennis & Badminton stadium Canvas.
 * Projects normalized court coordinates (x in [-1, 1], z in [0, 1], y in meters) into
 * crisp arcade perspective with articulated avatars, swinging rackets, net flex, and smash trails.
 */
@Composable
fun CourtArenaCanvas(
    state: CourtUiState,
    perspective: CourtCameraPerspective = CourtCameraPerspective.NEAR_PLAYER,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val shakeX = if (state.cameraShake > 0.01f) {
            sin(state.cameraShake * 38f) * 8f * state.cameraShake
        } else 0f
        val shakeY = if (state.cameraShake > 0.01f) {
            cos(state.cameraShake * 31f) * 6f * state.cameraShake
        } else 0f

        val theme = state.config.surfaceTheme
        val sport = state.config.sport
        val isDoubles = state.config.playMode.isDoubles
        val isFarPerspective = perspective == CourtCameraPerspective.FAR_PLAYER

        // Perspective geometry anchors
        val topY = h * 0.25f + shakeY
        val bottomY = h * 0.87f + shakeY
        val topHalfW = w * 0.23f
        val bottomHalfW = w * 0.46f
        val centerX = w * 0.5f + shakeX

        fun project(cx: Float, cz: Float, cy: Float = 0f): Offset {
            val vx = if (isFarPerspective) -cx else cx
            val vz = if (isFarPerspective) 1f - cz else cz
            val clampedZ = vz.coerceIn(-0.25f, 1.25f)
            // Perspective depth mapping: z=0 (near) -> 0, z=1 (far) -> 1 with foreshortening
            val depthT = clampedZ / (1f + (1f - clampedZ) * 0.12f)
            val screenYFloor = bottomY - (bottomY - topY) * depthT
            val halfWAtZ = bottomHalfW + (topHalfW - bottomHalfW) * depthT
            val screenX = centerX + vx * halfWAtZ
            val heightScale = (h * 0.095f) * (1f - depthT * 0.45f)
            return Offset(screenX, screenYFloor - cy * heightScale)
        }

        // 1. Stadium Backdrop & Arena Lights
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(theme.stadiumTop, theme.stadiumMid, theme.courtApron),
                startY = 0f,
                endY = h
            )
        )
        drawStadiumLights(w, topY, theme.netAccent)

        // 2. Court Apron & Playing Surface
        val apronFL = project(-1.35f, -0.09f)
        val apronFR = project(1.35f, -0.09f)
        val apronBR = project(1.35f, 1.09f)
        val apronBL = project(-1.35f, 1.09f)
        drawQuad(apronFL, apronFR, apronBR, apronBL, theme.courtApron)

        val courtHW = CourtPhysicsEngine.halfWidthFor(isDoubles = true)
        val cFL = project(-courtHW, 0f)
        val cFR = project(courtHW, 0f)
        val cBR = project(courtHW, 1f)
        val cBL = project(-courtHW, 1f)
        drawQuad(cFL, cFR, cBR, cBL, theme.courtPrimary)

        // Subtle court sheen
        drawQuad(
            cFL, cFR, cBR, cBL,
            brush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.09f), Color.Transparent, Color.Black.copy(alpha = 0.12f)),
                startY = topY,
                endY = bottomY
            )
        )

        // 3. Authentic Court Markings (Singles/Doubles lines + Service Boxes)
        val lineStroke = 2.6f
        val lc = theme.lineColor
        // Outer doubles boundary
        drawLine(lc, cFL, cFR, strokeWidth = lineStroke)
        drawLine(lc, cFR, cBR, strokeWidth = lineStroke)
        drawLine(lc, cBR, cBL, strokeWidth = lineStroke)
        drawLine(lc, cBL, cFL, strokeWidth = lineStroke)

        // Singles inner sidelines
        val singlesHW = CourtPhysicsEngine.SINGLES_HALF_WIDTH
        drawLine(lc.copy(alpha = 0.9f), project(-singlesHW, 0f), project(-singlesHW, 1f), strokeWidth = lineStroke * 0.85f)
        drawLine(lc.copy(alpha = 0.9f), project(singlesHW, 0f), project(singlesHW, 1f), strokeWidth = lineStroke * 0.85f)

        // Service lines
        val serviceNearZ = if (sport == CourtSport.TENNIS) 0.24f else 0.34f
        val serviceFarZ = if (sport == CourtSport.TENNIS) 0.76f else 0.66f
        val serviceSideLimit = if (sport == CourtSport.TENNIS) singlesHW else courtHW
        drawLine(lc, project(-serviceSideLimit, serviceNearZ), project(serviceSideLimit, serviceNearZ), strokeWidth = lineStroke * 0.85f)
        drawLine(lc, project(-serviceSideLimit, serviceFarZ), project(serviceSideLimit, serviceFarZ), strokeWidth = lineStroke * 0.85f)

        if (sport == CourtSport.TENNIS) {
            // Center service line + baseline center mark
            drawLine(lc, project(0f, serviceNearZ), project(0f, serviceFarZ), strokeWidth = lineStroke * 0.85f)
            drawLine(lc, project(0f, 0f), project(0f, 0.03f), strokeWidth = lineStroke)
            drawLine(lc, project(0f, 0.97f), project(0f, 1f), strokeWidth = lineStroke)
        } else {
            // Badminton front & back service boxes + center line
            drawLine(lc, project(0f, 0f), project(0f, serviceNearZ), strokeWidth = lineStroke * 0.85f)
            drawLine(lc, project(0f, serviceFarZ), project(0f, 1f), strokeWidth = lineStroke * 0.85f)
            drawLine(lc, project(-courtHW, 0.08f), project(courtHW, 0.08f), strokeWidth = lineStroke * 0.75f)
            drawLine(lc, project(-courtHW, 0.92f), project(courtHW, 0.92f), strokeWidth = lineStroke * 0.75f)
        }

        // 4. Predicted Landing / Smash Chance Ring
        if (state.projectile.isInFlight) {
            val land = project(state.projectile.predictedLandingX, state.projectile.predictedLandingZ)
            val isSmash = state.projectile.isSmashChance
            val ringColor = if (isSmash) ArcadeCoral else ArcadeGold
            drawCircle(
                color = ringColor.copy(alpha = if (isSmash) 0.34f else 0.16f),
                radius = if (isSmash) 28f else 18f,
                center = land
            )
            drawCircle(
                color = ringColor.copy(alpha = if (isSmash) 0.92f else 0.55f),
                radius = if (isSmash) 28f else 18f,
                center = land,
                style = Stroke(width = if (isSmash) 3.5f else 2f)
            )
        }

        val farTeam = if (isFarPerspective) CourtTeam.PLAYER else CourtTeam.OPPONENT
        val nearTeam = if (isFarPerspective) CourtTeam.OPPONENT else CourtTeam.PLAYER

        // 5. Far Players (behind the net from active camera perspective)
        state.players.filter { it.team == farTeam }
            .sortedByDescending { if (isFarPerspective) 1f - it.z else it.z }
            .forEach { p ->
                val viewZ = if (isFarPerspective) 1f - p.z else p.z
                val pos = project(p.x, p.z)
                val scale = (0.62f + (1f - viewZ) * 0.45f).coerceIn(0.55f, 1.15f)
                drawCourtPlayer(p, pos, scale, isNearSide = false, sport = sport)
            }

        // 6. Net with posts and dynamic flex
        drawCourtNet(
            project = ::project,
            sport = sport,
            netAccent = theme.netAccent,
            netShake = state.netShake
        )

        // 7. Near Players (in front of the net from active camera perspective)
        state.players.filter { it.team == nearTeam }
            .sortedByDescending { if (isFarPerspective) 1f - it.z else it.z }
            .forEach { p ->
                val viewZ = if (isFarPerspective) 1f - p.z else p.z
                val pos = project(p.x, p.z)
                val scale = (0.78f + (1f - viewZ) * 0.48f).coerceIn(0.75f, 1.32f)
                drawCourtPlayer(p, pos, scale, isNearSide = true, sport = sport)
            }

        // 8. Projectile Shadow + Flight Trail + Ball / Shuttlecock
        val proj = state.projectile
        val floorShadow = project(proj.x, proj.z, 0f)
        val shadowRadius = (11f - proj.y * 2.2f).coerceIn(4f, 12f)
        drawOval(
            color = Color.Black.copy(alpha = 0.32f),
            topLeft = Offset(floorShadow.x - shadowRadius * 1.25f, floorShadow.y - shadowRadius * 0.5f),
            size = Size(shadowRadius * 2.5f, shadowRadius)
        )

        if (proj.trail.size >= 2) {
            val trailColor = when {
                proj.lastShotType == ShotType.SMASH -> ArcadeCoral
                proj.lastShotType == ShotType.DROP_SHOT -> ArcadeGold
                proj.spinType != ShotSpinType.FLAT -> proj.spinType.accentColor
                else -> ArcadeAqua
            }
            for (i in 1 until proj.trail.size) {
                val p0 = proj.trail[i - 1]
                val p1 = proj.trail[i]
                val baseAlpha = when {
                    proj.lastShotType == ShotType.SMASH -> 0.85f
                    proj.spinType != ShotSpinType.FLAT -> 0.65f
                    else -> 0.45f
                }
                val a = (i.toFloat() / proj.trail.size) * baseAlpha
                drawLine(
                    color = trailColor.copy(alpha = a),
                    start = project(p0.first, p0.third, p0.second),
                    end = project(p1.first, p1.third, p1.second),
                    strokeWidth = if (proj.lastShotType == ShotType.SMASH) 7f else if (proj.spinType != ShotSpinType.FLAT) 5.2f else 4f,
                    cap = StrokeCap.Round
                )
            }
        }

        val ballPos = project(proj.x, proj.z, proj.y)
        val viewBallZ = if (isFarPerspective) 1f - proj.z else proj.z
        val ballScale = (1f - viewBallZ * 0.42f + proj.y * 0.08f).coerceIn(0.55f, 1.35f)
        if (sport == CourtSport.TENNIS) {
            drawTennisBall(
                pos = ballPos,
                radius = 10.5f * ballScale,
                isSmash = proj.lastShotType == ShotType.SMASH,
                spinY = proj.spinY,
                spinColor = proj.spinType.accentColor,
                rotationDeg = proj.ballRotationDeg
            )
        } else {
            val movingAway = if (isFarPerspective) proj.vz <= 0f else proj.vz >= 0f
            val viewVx = if (isFarPerspective) -proj.vx else proj.vx
            drawShuttlecock(
                pos = ballPos,
                scale = ballScale,
                movingAway = movingAway,
                pitchDeg = proj.ballRotationDeg,
                lateralTiltDeg = (viewVx * 22f).coerceIn(-35f, 35f),
                isSmash = proj.lastShotType == ShotType.SMASH,
                isInFlight = proj.isInFlight
            )
        }

        // 9. Impact Rings & Point Burst Effects
        state.impacts.forEach { eff ->
            val center = project(eff.x, eff.z, 0.05f)
            val r = 16f + eff.progress * 44f
            val alpha = (1f - eff.progress).coerceIn(0f, 1f)
            drawCircle(
                color = eff.color.copy(alpha = alpha),
                radius = r,
                center = center,
                style = Stroke(width = 4f * (1f - eff.progress * 0.5f))
            )
        }

        // 10. Victory Confetti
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
    }
}

private fun DrawScope.drawStadiumLights(w: Float, topY: Float, accent: Color) {
    val lightY = topY * 0.42f
    val centers = listOf(w * 0.16f, w * 0.50f, w * 0.84f)
    centers.forEach { cx ->
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(cx, lightY),
                radius = w * 0.20f
            ),
            radius = w * 0.20f,
            center = Offset(cx, lightY)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.20f),
            topLeft = Offset(cx - 26f, lightY - 6f),
            size = Size(52f, 12f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
        )
    }
}

private fun DrawScope.drawQuad(
    fl: Offset,
    fr: Offset,
    br: Offset,
    bl: Offset,
    color: Color
) {
    val path = Path().apply {
        moveTo(fl.x, fl.y)
        lineTo(fr.x, fr.y)
        lineTo(br.x, br.y)
        lineTo(bl.x, bl.y)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawQuad(
    fl: Offset,
    fr: Offset,
    br: Offset,
    bl: Offset,
    brush: Brush
) {
    val path = Path().apply {
        moveTo(fl.x, fl.y)
        lineTo(fr.x, fr.y)
        lineTo(br.x, br.y)
        lineTo(bl.x, bl.y)
        close()
    }
    drawPath(path, brush = brush)
}

private fun DrawScope.drawCourtNet(
    project: (Float, Float, Float) -> Offset,
    sport: CourtSport,
    netAccent: Color,
    netShake: Float
) {
    val hw = 1.07f
    val netH = if (sport == CourtSport.TENNIS) CourtPhysicsEngine.TENNIS_NET_HEIGHT else CourtPhysicsEngine.BADMINTON_NET_HEIGHT
    val bottomH = if (sport == CourtSport.TENNIS) 0f else 0.56f
    val flexOffset = if (netShake > 0.01f) sin(netShake * 35f) * 0.05f * netShake else 0f

    val bl = project(-hw, CourtPhysicsEngine.NET_Z, bottomH)
    val br = project(hw, CourtPhysicsEngine.NET_Z, bottomH)
    val tl = project(-hw, CourtPhysicsEngine.NET_Z, netH)
    val tr = project(hw, CourtPhysicsEngine.NET_Z, netH)
    val midTop = project(0f, CourtPhysicsEngine.NET_Z + flexOffset, netH - 0.06f)

    // Floor shadow beneath net
    drawLine(
        color = Color.Black.copy(alpha = 0.28f),
        start = project(-hw, CourtPhysicsEngine.NET_Z, 0f),
        end = project(hw, CourtPhysicsEngine.NET_Z, 0f),
        strokeWidth = 7f
    )

    // Semi-transparent net mesh body
    val meshPath = Path().apply {
        moveTo(bl.x, bl.y)
        lineTo(tl.x, tl.y)
        quadraticTo(midTop.x, midTop.y, tr.x, tr.y)
        lineTo(br.x, br.y)
        close()
    }
    drawPath(meshPath, color = Color(0xFF0F172A).copy(alpha = 0.42f))

    // Vertical mesh lines
    for (i in -8..8) {
        val nx = (i / 8f) * hw
        val pBot = project(nx, CourtPhysicsEngine.NET_Z, bottomH)
        val pTop = project(nx, CourtPhysicsEngine.NET_Z, netH - 0.03f)
        drawLine(Color.White.copy(alpha = 0.24f), pBot, pTop, strokeWidth = 1.2f)
    }

    // Crisp white top net tape
    val tapePath = Path().apply {
        moveTo(tl.x, tl.y)
        quadraticTo(midTop.x, midTop.y, tr.x, tr.y)
    }
    drawPath(tapePath, color = Color.White, style = Stroke(width = 5f, cap = StrokeCap.Round))

    // Posts
    val postLBot = project(-hw, CourtPhysicsEngine.NET_Z, 0f)
    val postRBot = project(hw, CourtPhysicsEngine.NET_Z, 0f)
    drawLine(netAccent, postLBot, tl, strokeWidth = 6f, cap = StrokeCap.Round)
    drawLine(netAccent, postRBot, tr, strokeWidth = 6f, cap = StrokeCap.Round)
}

private fun DrawScope.drawCourtPlayer(
    player: CourtPlayerState,
    feetPos: Offset,
    scale: Float,
    isNearSide: Boolean,
    sport: CourtSport
) {
    val costume = CosmeticCatalog.byId(player.loadout.costumeId)
    val shirtColor = costume?.primaryColor ?: if (isNearSide) ArcadeAqua else ArcadeCoral
    val trimColor = costume?.secondaryColor ?: Color.White
    val skin = CosmeticCatalog.skinTones.getOrElse(player.loadout.skinToneIndex) { CosmeticCatalog.skinTones[1] }
    val hair = CosmeticCatalog.hairColors.getOrElse(player.loadout.hairColorIndex) { CosmeticCatalog.hairColors[0] }
    val hat = CosmeticCatalog.byId(player.loadout.hatId)

    val s = 48f * scale

    // Ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.28f),
        topLeft = Offset(feetPos.x - s * 0.42f, feetPos.y - s * 0.12f),
        size = Size(s * 0.84f, s * 0.24f)
    )

    // Legs
    drawLine(
        color = ArcadeNavy,
        start = Offset(feetPos.x - s * 0.14f, feetPos.y - s * 0.42f),
        end = Offset(feetPos.x - s * 0.18f, feetPos.y),
        strokeWidth = s * 0.14f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = ArcadeNavy,
        start = Offset(feetPos.x + s * 0.14f, feetPos.y - s * 0.42f),
        end = Offset(feetPos.x + s * 0.18f, feetPos.y),
        strokeWidth = s * 0.14f,
        cap = StrokeCap.Round
    )

    // Torso
    val torsoTop = feetPos.y - s * 0.96f
    drawRoundRect(
        color = shirtColor,
        topLeft = Offset(feetPos.x - s * 0.26f, torsoTop),
        size = Size(s * 0.52f, s * 0.56f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(s * 0.14f, s * 0.14f)
    )
    // Trim stripe
    drawLine(
        color = trimColor.copy(alpha = 0.9f),
        start = Offset(feetPos.x - s * 0.22f, torsoTop + s * 0.22f),
        end = Offset(feetPos.x + s * 0.22f, torsoTop + s * 0.22f),
        strokeWidth = s * 0.08f
    )

    // Head
    val headCenter = Offset(feetPos.x, torsoTop - s * 0.20f)
    val headRadius = s * 0.22f
    drawCircle(color = skin, radius = headRadius, center = headCenter)

    // Hair cap
    drawArc(
        color = hair,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(headCenter.x - headRadius * 1.02f, headCenter.y - headRadius * 1.04f),
        size = Size(headRadius * 2.04f, headRadius * 1.4f)
    )

    // Hat badge if equipped
    if (hat != null && hat.id != "hat_none") {
        drawRoundRect(
            color = hat.primaryColor,
            topLeft = Offset(headCenter.x - headRadius * 0.95f, headCenter.y - headRadius * 1.15f),
            size = Size(headRadius * 1.9f, headRadius * 0.55f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(headRadius * 0.3f, headRadius * 0.3f)
        )
    }

    // Animated Swinging Racket Arm
    val handSide = if (player.handedness == Handedness.RIGHT) 1f else -1f
    val shoulder = Offset(feetPos.x + handSide * s * 0.24f, torsoTop + s * 0.10f)
    val swingAngle = when {
        player.isSmashPose && player.swingAnimProgress > 0f ->
            -90f + (1f - player.swingAnimProgress) * 140f * handSide
        player.swingAnimProgress > 0f -> {
            val dir = if (player.lastShotType == ShotType.BACKHAND) -handSide else handSide
            (60f - player.swingAnimProgress * 150f) * dir
        }
        else -> 25f * handSide
    }

    val rad = swingAngle * (PI.toFloat() / 180f)
    val armLen = s * 0.42f
    val handPos = Offset(
        shoulder.x + sin(rad) * armLen,
        shoulder.y + (if (player.isSmashPose) -cos(rad) else cos(rad) * 0.4f) * armLen
    )

    drawLine(
        color = skin,
        start = shoulder,
        end = handPos,
        strokeWidth = s * 0.10f,
        cap = StrokeCap.Round
    )

    // Racket shaft + head
    val racketDir = Offset(handPos.x - shoulder.x, handPos.y - shoulder.y)
    val norm = kotlin.math.hypot(racketDir.x, racketDir.y).coerceAtLeast(1f)
    val ux = racketDir.x / norm
    val uy = racketDir.y / norm
    val racketNeck = Offset(handPos.x + ux * s * 0.24f, handPos.y + uy * s * 0.24f)
    val racketHeadCenter = Offset(handPos.x + ux * s * 0.44f, handPos.y + uy * s * 0.44f)

    drawLine(
        color = player.racketTheme.gripColor,
        start = handPos,
        end = racketNeck,
        strokeWidth = s * 0.07f,
        cap = StrokeCap.Round
    )

    // Swing motion trail arc
    if (player.swingAnimProgress > 0.15f) {
        drawCircle(
            color = player.racketTheme.trailColor.copy(alpha = player.swingAnimProgress * 0.45f),
            radius = s * 0.26f,
            center = racketHeadCenter
        )
    }

    val headW = if (sport == CourtSport.TENNIS) s * 0.24f else s * 0.19f
    val headH = if (sport == CourtSport.TENNIS) s * 0.30f else s * 0.26f
    drawOval(
        color = Color.White.copy(alpha = 0.32f),
        topLeft = Offset(racketHeadCenter.x - headW, racketHeadCenter.y - headH),
        size = Size(headW * 2f, headH * 2f)
    )
    drawOval(
        color = player.racketTheme.frameColor,
        topLeft = Offset(racketHeadCenter.x - headW, racketHeadCenter.y - headH),
        size = Size(headW * 2f, headH * 2f),
        style = Stroke(width = s * 0.06f)
    )
}

private fun DrawScope.drawTennisBall(
    pos: Offset,
    radius: Float,
    isSmash: Boolean,
    spinY: Float,
    spinColor: Color,
    rotationDeg: Float
) {
    if (isSmash) {
        drawCircle(
            color = ArcadeCoral.copy(alpha = 0.40f),
            radius = radius * 1.65f,
            center = pos
        )
    } else if (kotlin.math.abs(spinY) >= 0.35f) {
        drawCircle(
            color = spinColor.copy(alpha = 0.28f),
            radius = radius * 1.45f,
            center = pos
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFF6FF7A), Color(0xFFD6E600), Color(0xFF9CAF00)),
            center = Offset(pos.x - radius * 0.25f, pos.y - radius * 0.25f),
            radius = radius * 1.3f
        ),
        radius = radius,
        center = pos
    )
    drawArc(
        color = Color.White.copy(alpha = 0.85f),
        startAngle = 25f + rotationDeg,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(pos.x - radius * 0.72f, pos.y - radius * 0.72f),
        size = Size(radius * 1.44f, radius * 1.44f),
        style = Stroke(width = (radius * 0.18f).coerceAtLeast(1.5f))
    )
}

private fun DrawScope.drawShuttlecock(
    pos: Offset,
    scale: Float,
    movingAway: Boolean,
    pitchDeg: Float,
    lateralTiltDeg: Float,
    isSmash: Boolean,
    isInFlight: Boolean
) {
    val r = 7.5f * scale
    if (isSmash && isInFlight) {
        drawCircle(
            color = ArcadeCoral.copy(alpha = 0.36f),
            radius = r * 1.8f,
            center = pos
        )
    }
    // Base direction: pointing up/away when climbing or away, cork-down during steep drop
    val baseRot = when {
        !isInFlight -> 0f
        movingAway -> (pitchDeg * 0.65f + lateralTiltDeg).coerceIn(-75f, 75f)
        else -> (180f - pitchDeg * 0.65f - lateralTiltDeg)
    }
    rotate(degrees = baseRot, pivot = pos) {
        val skirt = Path().apply {
            moveTo(pos.x - r * 0.42f, pos.y)
            lineTo(pos.x + r * 0.42f, pos.y)
            lineTo(pos.x + r * 1.38f, pos.y - r * 2.0f)
            lineTo(pos.x - r * 1.38f, pos.y - r * 2.0f)
            close()
        }
        drawPath(skirt, color = Color(0xFFF8FAFC))
        drawPath(skirt, color = ArcadeAqua.copy(alpha = 0.62f), style = Stroke(width = 1.5f))
        // Feather rib lines
        drawLine(
            color = ArcadeAqua.copy(alpha = 0.38f),
            start = Offset(pos.x, pos.y),
            end = Offset(pos.x, pos.y - r * 1.95f),
            strokeWidth = 1.1f
        )
        drawCircle(color = ArcadeCoral, radius = r * 0.58f, center = pos)
        drawCircle(color = Color.White.copy(alpha = 0.55f), radius = r * 0.22f, center = Offset(pos.x - r * 0.16f, pos.y - r * 0.16f))
    }
}
