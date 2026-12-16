package com.kodersoft.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import com.kodersoft.engine.SoccerPhysicsEngine
import com.kodersoft.model.BowlerLoadout
import com.kodersoft.model.CosmeticCatalog
import com.kodersoft.model.GoalTargetZone
import com.kodersoft.model.GoalkeeperState
import com.kodersoft.model.PreferredFoot
import com.kodersoft.model.SoccerBallStyle
import com.kodersoft.model.SoccerMatchPhase
import com.kodersoft.model.SoccerNetImpact
import com.kodersoft.model.SoccerUiState
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.ArcadeMint
import com.kodersoft.ui.theme.ArcadeNavy
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Full-bleed 3D-perspective Soccer Penalty Shootout Stadium Canvas.
 * Projects x in [-1.4, +1.4], z in [0, 1.05], y in meters [0, 2.8] into arcade stadium perspective.
 */
@Composable
fun SoccerArenaCanvas(
    state: SoccerUiState,
    kickerLoadout: BowlerLoadout,
    touchDragAim: Pair<Float, Float>? = null,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val shakeX = if (state.cameraShake > 0.01f) sin(state.cameraShake * 42f) * 9f * state.cameraShake else 0f
        val shakeY = if (state.cameraShake > 0.01f) cos(state.cameraShake * 35f) * 7f * state.cameraShake else 0f

        val theme = state.config.stadiumTheme
        val horizonY = h * 0.34f + shakeY
        val bottomY = h * 0.90f + shakeY
        val topHalfW = w * 0.25f
        val bottomHalfW = w * 0.56f
        val centerX = w * 0.5f + shakeX

        fun project(wx: Float, wz: Float, wy: Float = 0f): Offset {
            val zClamped = wz.coerceIn(-0.20f, 1.25f)
            val depthT = zClamped / (1f + (1f - zClamped) * 0.16f)
            val floorY = bottomY - (bottomY - horizonY) * depthT
            val halfWAtZ = bottomHalfW + (topHalfW - bottomHalfW) * depthT
            val screenX = centerX + wx * halfWAtZ
            val meterHeightPx = (h * 0.125f) * (1f - depthT * 0.42f)
            return Offset(screenX, floorY - wy * meterHeightPx)
        }

        // 1. Stadium Sky & Floodlights
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(theme.skyTop, theme.skyBottom, theme.trackApron),
                startY = 0f,
                endY = horizonY + h * 0.06f
            )
        )
        drawFloodlightTowers(w, horizonY, theme.stadiumAccent)
        drawStadiumStandsAndBoards(w, horizonY, theme.stadiumAccent, state.isGoldenBallRound)

        // 2. Striped Mowed Grass Pitch
        val pitchBackLeft = project(-2.6f, 1.18f)
        val pitchBackRight = project(2.6f, 1.18f)
        val pitchFrontRight = project(2.6f, -0.15f)
        val pitchFrontLeft = project(-2.6f, -0.15f)
        drawQuad(pitchFrontLeft, pitchFrontRight, pitchBackRight, pitchBackLeft, theme.pitchDark)

        val stripeCount = 8
        for (i in 0 until stripeCount) {
            if (i % 2 == 0) {
                val z0 = -0.12f + i * (1.28f / stripeCount)
                val z1 = z0 + (1.28f / stripeCount)
                drawQuad(
                    project(-2.4f, z0),
                    project(2.4f, z0),
                    project(2.4f, z1),
                    project(-2.4f, z1),
                    theme.pitchLight
                )
            }
        }

        // 3. Crisp Penalty Box & Pitch Markings
        val lineColor = Color.White.copy(alpha = 0.86f)
        // Goal line
        drawLine(lineColor, project(-2.3f, SoccerPhysicsEngine.GOAL_LINE_Z), project(2.3f, SoccerPhysicsEngine.GOAL_LINE_Z), strokeWidth = 3f)
        // 18-yard penalty area
        val boxHW = 1.65f
        val boxFrontZ = 0.20f
        drawLine(lineColor, project(-boxHW, SoccerPhysicsEngine.GOAL_LINE_Z), project(-boxHW, boxFrontZ), strokeWidth = 2.6f)
        drawLine(lineColor, project(boxHW, SoccerPhysicsEngine.GOAL_LINE_Z), project(boxHW, boxFrontZ), strokeWidth = 2.6f)
        drawLine(lineColor, project(-boxHW, boxFrontZ), project(boxHW, boxFrontZ), strokeWidth = 2.6f)
        // 6-yard goal box
        val sixHW = 1.15f
        val sixZ = 0.68f
        drawLine(lineColor, project(-sixHW, SoccerPhysicsEngine.GOAL_LINE_Z), project(-sixHW, sixZ), strokeWidth = 2.2f)
        drawLine(lineColor, project(sixHW, SoccerPhysicsEngine.GOAL_LINE_Z), project(sixHW, sixZ), strokeWidth = 2.2f)
        drawLine(lineColor, project(-sixHW, sixZ), project(sixHW, sixZ), strokeWidth = 2.2f)

        // Penalty spot
        val spotCenter = project(0f, SoccerPhysicsEngine.SPOT_Z)
        drawOval(
            color = Color.White,
            topLeft = Offset(spotCenter.x - 9f, spotCenter.y - 4f),
            size = Size(18f, 8f)
        )

        // 4. Target Rush Corner Targets (inside goal mouth)
        drawGoalTargets(state.targets, ::project)

        // 5. Back Net & Goal Frame (drawn behind goalkeeper/ball? Net behind keeper, posts in front of back net)
        drawSoccerGoalBackNet(
            project = ::project,
            netImpact = state.netImpact,
            accent = theme.stadiumAccent
        )

        // 6. Live Aim Reticle & Dotted Trajectory Preview while Ready to Kick
        if (state.phase == SoccerMatchPhase.READY_TO_KICK) {
            val aimX = touchDragAim?.first ?: state.motion.liveAimX
            val loftNorm = touchDragAim?.second ?: state.motion.liveLoftNorm
            val targetGoalY = (0.22f + loftNorm * 2.15f).coerceIn(0.20f, 2.32f)
            drawLiveAimGuide(
                aimX = aimX,
                targetY = targetGoalY,
                windup = state.motion.windupProgress,
                isGolden = state.isGoldenBallRound,
                project = ::project
            )
        }

        // 7. Goalkeeper on goal line
        drawGoalkeeper(
            keeper = state.keeper,
            project = ::project
        )

        // 8. Front Goalposts & Crossbar
        drawSoccerGoalPosts(project = ::project)

        // 9. Soccer Ball Shadow, Flight Trail & Spinning Ball
        val ball = state.ball
        val shadowPos = project(ball.x, ball.z, 0f)
        val shadowScale = (1f - ball.z * 0.42f) * (1f - (ball.y * 0.14f)).coerceIn(0.45f, 1.0f)
        drawOval(
            color = Color.Black.copy(alpha = 0.36f),
            topLeft = Offset(shadowPos.x - 16f * shadowScale, shadowPos.y - 6f * shadowScale),
            size = Size(32f * shadowScale, 12f * shadowScale)
        )

        if (ball.trail.size >= 2) {
            val trailColor = when {
                ball.isGoldenBall -> ArcadeGold
                ball.isPowerShot -> ArcadeCoral
                else -> state.config.ballStyle.trailColor
            }
            for (i in 1 until ball.trail.size) {
                val p0 = ball.trail[i - 1]
                val p1 = ball.trail[i]
                val alpha = (i.toFloat() / ball.trail.size) * if (ball.isPowerShot || ball.isGoldenBall) 0.90f else 0.55f
                drawLine(
                    color = trailColor.copy(alpha = alpha),
                    start = project(p0.first, p0.third, p0.second),
                    end = project(p1.first, p1.third, p1.second),
                    strokeWidth = if (ball.isPowerShot) 10f else 6f,
                    cap = StrokeCap.Round
                )
            }
        }

        val ballScreen = project(ball.x, ball.z, ball.y)
        val ballPerspectiveScale = (1.12f - ball.z * 0.54f).coerceIn(0.48f, 1.20f)
        drawSoccerBall(
            center = ballScreen,
            radius = 19f * ballPerspectiveScale,
            rollDeg = ball.rollDeg,
            style = state.config.ballStyle,
            isGoldenBall = ball.isGoldenBall,
            isPowerShot = ball.isPowerShot
        )

        // 10. Kicker Avatar at Penalty Spot (offset left/right depending on kicking foot)
        val kickerSideX = if (state.motion.detectedFoot == PreferredFoot.LEFT) 0.32f else -0.32f
        val kickerPos = project(kickerSideX, SoccerPhysicsEngine.SPOT_Z - 0.04f, 0f)
        drawKickerAvatar(
            feetPos = kickerPos,
            loadout = kickerLoadout,
            kickingLeft = state.motion.detectedFoot == PreferredFoot.LEFT,
            windupAmount = state.kickerWindupAmount,
            kickAnimProgress = state.kickerAnimProgress,
            scale = 1.15f
        )

        // 11. Victory / Goal Confetti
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

private fun DrawScope.drawFloodlightTowers(w: Float, horizonY: Float, accent: Color) {
    val towerXs = listOf(w * 0.14f, w * 0.86f)
    towerXs.forEach { tx ->
        drawLine(
            color = Color(0xFF334155),
            start = Offset(tx, horizonY),
            end = Offset(tx, horizonY * 0.24f),
            strokeWidth = 7f,
            cap = StrokeCap.Round
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.55f), accent.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(tx, horizonY * 0.24f),
                radius = w * 0.18f
            ),
            radius = w * 0.18f,
            center = Offset(tx, horizonY * 0.24f)
        )
        drawRoundRect(
            color = Color(0xFFF8FAFC),
            topLeft = Offset(tx - 24f, horizonY * 0.24f - 10f),
            size = Size(48f, 18f),
            cornerRadius = CornerRadius(5f, 5f)
        )
    }
}

private fun DrawScope.drawStadiumStandsAndBoards(
    w: Float,
    horizonY: Float,
    accent: Color,
    isGoldenRound: Boolean
) {
    // Distant stands silhouette
    drawRect(
        color = Color(0xFF0B1324).copy(alpha = 0.85f),
        topLeft = Offset(0f, horizonY - 46f),
        size = Size(w, 46f)
    )
    // LED perimeter boards
    val boardColor = if (isGoldenRound) ArcadeGold else accent
    drawRect(
        color = ArcadeNavy,
        topLeft = Offset(0f, horizonY - 14f),
        size = Size(w, 16f)
    )
    val dashCount = 12
    val dashW = w / dashCount
    for (i in 0 until dashCount) {
        if (i % 2 == 0) {
            drawRect(
                color = boardColor.copy(alpha = 0.80f),
                topLeft = Offset(i * dashW + 4f, horizonY - 10f),
                size = Size(dashW - 8f, 8f)
            )
        }
    }
}

private fun DrawScope.drawGoalTargets(
    targets: List<GoalTargetZone>,
    project: (Float, Float, Float) -> Offset
) {
    targets.forEach { t ->
        val center = project(t.x, SoccerPhysicsEngine.GOAL_LINE_Z + 0.02f, t.y)
        val r = 24f
        if (!t.isHit) {
            drawCircle(
                color = ArcadeGold.copy(alpha = 0.24f),
                radius = r * 1.25f,
                center = center
            )
            drawCircle(
                color = ArcadeGold,
                radius = r,
                center = center,
                style = Stroke(width = 4f)
            )
            drawCircle(
                color = ArcadeCoral,
                radius = r * 0.45f,
                center = center
            )
        } else {
            drawCircle(
                color = ArcadeMint.copy(alpha = 0.35f),
                radius = r * 1.15f,
                center = center
            )
        }
    }
}

private fun DrawScope.drawSoccerGoalBackNet(
    project: (Float, Float, Float) -> Offset,
    netImpact: SoccerNetImpact?,
    accent: Color
) {
    val hw = SoccerPhysicsEngine.GOAL_HALF_WIDTH
    val hM = SoccerPhysicsEngine.CROSSBAR_HEIGHT_M
    val frontZ = SoccerPhysicsEngine.GOAL_LINE_Z
    val backZ = SoccerPhysicsEngine.NET_BACK_Z

    // Back net quad shading
    val bl = project(-hw, backZ, 0f)
    val br = project(hw, backZ, 0f)
    val tr = project(hw, backZ, hM)
    val tl = project(-hw, backZ, hM)
    drawQuad(bl, br, tr, tl, Color(0xFF0F172A).copy(alpha = 0.35f))

    // Vertical & horizontal net mesh with spring ripple deformation around netImpact
    fun netPoint(nx: Float, ny: Float): Offset {
        var extraZ = 0f
        if (netImpact != null) {
            val d = hypot(nx - netImpact.x, ny - netImpact.y)
            val wave = sin(netImpact.progress * 18f) * (1f - netImpact.progress)
            extraZ = exp(-d * 3.5f) * 0.08f * netImpact.strength * (0.4f + abs(wave))
        }
        return project(nx, backZ + extraZ, ny)
    }

    val cols = 14
    for (c in 0..cols) {
        val nx = -hw + (2f * hw * c) / cols
        val p0 = netPoint(nx, 0f)
        val p1 = netPoint(nx, hM * 0.5f)
        val p2 = netPoint(nx, hM)
        drawLine(Color.White.copy(alpha = 0.35f), p0, p1, strokeWidth = 1.4f)
        drawLine(Color.White.copy(alpha = 0.35f), p1, p2, strokeWidth = 1.4f)
    }

    val rows = 7
    for (r in 0..rows) {
        val ny = (hM * r) / rows
        var prev = netPoint(-hw, ny)
        for (c in 1..cols) {
            val nx = -hw + (2f * hw * c) / cols
            val curr = netPoint(nx, ny)
            drawLine(Color.White.copy(alpha = 0.35f), prev, curr, strokeWidth = 1.4f)
            prev = curr
        }
    }

    // Side net stanchions connecting front posts to back net
    val fBL = project(-hw, frontZ, 0f)
    val fTL = project(-hw, frontZ, hM)
    val fBR = project(hw, frontZ, 0f)
    val fTR = project(hw, frontZ, hM)

    drawQuad(fBL, bl, tl, fTL, Color.White.copy(alpha = 0.14f))
    drawQuad(fBR, br, tr, fTR, Color.White.copy(alpha = 0.14f))
    drawQuad(fTL, fTR, tr, tl, Color.White.copy(alpha = 0.14f))

    drawLine(accent.copy(alpha = 0.55f), fBL, bl, strokeWidth = 2.5f)
    drawLine(accent.copy(alpha = 0.55f), fBR, br, strokeWidth = 2.5f)
    drawLine(accent.copy(alpha = 0.55f), fTL, tl, strokeWidth = 2.5f)
    drawLine(accent.copy(alpha = 0.55f), fTR, tr, strokeWidth = 2.5f)
}

private fun DrawScope.drawSoccerGoalPosts(
    project: (Float, Float, Float) -> Offset
) {
    val hw = SoccerPhysicsEngine.GOAL_HALF_WIDTH
    val hM = SoccerPhysicsEngine.CROSSBAR_HEIGHT_M
    val z = SoccerPhysicsEngine.GOAL_LINE_Z

    val pBL = project(-hw, z, 0f)
    val pTL = project(-hw, z, hM)
    val pTR = project(hw, z, hM)
    val pBR = project(hw, z, 0f)

    // Subtle dark outline behind white posts for crisp contrast
    drawLine(Color(0xFF0F172A), pBL, pTL, strokeWidth = 10f, cap = StrokeCap.Round)
    drawLine(Color(0xFF0F172A), pTL, pTR, strokeWidth = 10f, cap = StrokeCap.Round)
    drawLine(Color(0xFF0F172A), pTR, pBR, strokeWidth = 10f, cap = StrokeCap.Round)

    drawLine(Color.White, pBL, pTL, strokeWidth = 6.5f, cap = StrokeCap.Round)
    drawLine(Color.White, pTL, pTR, strokeWidth = 6.5f, cap = StrokeCap.Round)
    drawLine(Color.White, pTR, pBR, strokeWidth = 6.5f, cap = StrokeCap.Round)
}

private fun DrawScope.drawLiveAimGuide(
    aimX: Float,
    targetY: Float,
    windup: Float,
    isGolden: Boolean,
    project: (Float, Float, Float) -> Offset
) {
    val clampedX = aimX.coerceIn(-1.12f, 1.12f)
    val clampedY = targetY.coerceIn(0.18f, 2.48f)
    val reticle = project(clampedX, SoccerPhysicsEngine.GOAL_LINE_Z, clampedY)
    val spot = project(0f, SoccerPhysicsEngine.SPOT_Z, 0.14f)

    val guideColor = when {
        windup >= 0.55f -> ArcadeCoral
        isGolden -> ArcadeGold
        else -> ArcadeAqua
    }

    // Dotted trajectory arc from ball to aim reticle
    drawLine(
        color = guideColor.copy(alpha = 0.72f),
        start = spot,
        end = reticle,
        strokeWidth = 3.5f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f),
        cap = StrokeCap.Round
    )

    val ringRadius = 18f + windup * 10f
    drawCircle(
        color = guideColor.copy(alpha = 0.25f),
        radius = ringRadius,
        center = reticle
    )
    drawCircle(
        color = guideColor,
        radius = ringRadius,
        center = reticle,
        style = Stroke(width = 3f)
    )
    drawLine(guideColor, Offset(reticle.x - 10f, reticle.y), Offset(reticle.x + 10f, reticle.y), strokeWidth = 2.5f)
    drawLine(guideColor, Offset(reticle.x, reticle.y - 10f), Offset(reticle.x, reticle.y + 10f), strokeWidth = 2.5f)
}

private fun DrawScope.drawGoalkeeper(
    keeper: GoalkeeperState,
    project: (Float, Float, Float) -> Offset
) {
    val pos = project(keeper.x, SoccerPhysicsEngine.GOAL_LINE_Z - 0.03f, keeper.y)
    val s = 38f
    val bob = if (!keeper.hasCommittedDive) sin(keeper.idlePhase) * 3f else 0f
    val bodyAngle = when {
        !keeper.hasCommittedDive -> sin(keeper.idlePhase * 0.5f) * 4f
        keeper.diveDirection < 0 -> -58f * keeper.diveProgress
        keeper.diveDirection > 0 -> 58f * keeper.diveProgress
        else -> 0f
    }

    // Shadow on goal line
    val floorPos = project(keeper.x, SoccerPhysicsEngine.GOAL_LINE_Z - 0.03f, 0f)
    drawOval(
        color = Color.Black.copy(alpha = 0.30f),
        topLeft = Offset(floorPos.x - s * 0.65f, floorPos.y - s * 0.14f),
        size = Size(s * 1.3f, s * 0.28f)
    )

    val pivot = Offset(pos.x, pos.y - s * 0.55f + bob)
    rotate(degrees = bodyAngle, pivot = pivot) {
        // Legs
        drawLine(
            color = ArcadeNavy,
            start = Offset(pos.x - s * 0.16f, pos.y - s * 0.45f + bob),
            end = Offset(pos.x - s * 0.24f, pos.y + bob),
            strokeWidth = s * 0.16f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = ArcadeNavy,
            start = Offset(pos.x + s * 0.16f, pos.y - s * 0.45f + bob),
            end = Offset(pos.x + s * 0.24f, pos.y + bob),
            strokeWidth = s * 0.16f,
            cap = StrokeCap.Round
        )
        // Torso jersey
        val torsoTop = pos.y - s * 1.05f + bob
        drawRoundRect(
            color = keeper.jerseyColor,
            topLeft = Offset(pos.x - s * 0.30f, torsoTop),
            size = Size(s * 0.60f, s * 0.62f),
            cornerRadius = CornerRadius(s * 0.16f, s * 0.16f)
        )
        // Outstretched arms + keeper gloves
        val armSpread = if (keeper.hasCommittedDive) 0.92f else 0.72f
        val armRaise = if (keeper.hasCommittedDive) -0.25f else 0.08f
        val lHand = Offset(pos.x - s * armSpread, torsoTop + s * armRaise)
        val rHand = Offset(pos.x + s * armSpread, torsoTop + s * armRaise)
        drawLine(keeper.jerseyColor, Offset(pos.x - s * 0.26f, torsoTop + s * 0.12f), lHand, strokeWidth = s * 0.13f, cap = StrokeCap.Round)
        drawLine(keeper.jerseyColor, Offset(pos.x + s * 0.26f, torsoTop + s * 0.12f), rHand, strokeWidth = s * 0.13f, cap = StrokeCap.Round)
        drawCircle(color = Color.White, radius = s * 0.14f, center = lHand)
        drawCircle(color = Color.White, radius = s * 0.14f, center = rHand)
        drawCircle(color = ArcadeMint, radius = s * 0.14f, center = lHand, style = Stroke(width = 2.5f))
        drawCircle(color = ArcadeMint, radius = s * 0.14f, center = rHand, style = Stroke(width = 2.5f))

        // Head
        val headCenter = Offset(pos.x, torsoTop - s * 0.24f)
        drawCircle(color = Color(0xFFF3C6A5), radius = s * 0.24f, center = headCenter)
        drawArc(
            color = Color(0xFF1E293B),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(headCenter.x - s * 0.25f, headCenter.y - s * 0.26f),
            size = Size(s * 0.50f, s * 0.34f)
        )
    }
}

private fun DrawScope.drawKickerAvatar(
    feetPos: Offset,
    loadout: BowlerLoadout,
    kickingLeft: Boolean,
    windupAmount: Float,
    kickAnimProgress: Float,
    scale: Float
) {
    val costume = CosmeticCatalog.byId(loadout.costumeId)
    val shirtColor = costume?.primaryColor ?: ArcadeAqua
    val skin = CosmeticCatalog.skinTones.getOrElse(loadout.skinToneIndex) { CosmeticCatalog.skinTones[1] }
    val hair = CosmeticCatalog.hairColors.getOrElse(loadout.hairColorIndex) { CosmeticCatalog.hairColors[0] }
    val s = 54f * scale

    // Shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.26f),
        topLeft = Offset(feetPos.x - s * 0.45f, feetPos.y - s * 0.10f),
        size = Size(s * 0.90f, s * 0.22f)
    )

    // Plant leg vs Kicking leg
    val kickAngleDeg = when {
        kickAnimProgress > 0f -> -75f * kickAnimProgress
        windupAmount > 0.05f -> 45f * windupAmount
        else -> 0f
    }
    val kickRad = kickAngleDeg * (PI.toFloat() / 180f)
    val hipY = feetPos.y - s * 0.48f

    // Plant leg
    val plantX = feetPos.x + (if (kickingLeft) s * 0.18f else -s * 0.18f)
    drawLine(ArcadeNavy, Offset(plantX, hipY), Offset(plantX, feetPos.y), strokeWidth = s * 0.16f, cap = StrokeCap.Round)

    // Kicking leg
    val kickHipX = feetPos.x + (if (kickingLeft) -s * 0.18f else s * 0.18f)
    val legLen = s * 0.48f
    val kickFootEnd = Offset(
        kickHipX + sin(kickRad) * legLen * (if (kickingLeft) -0.45f else 0.45f),
        hipY + cos(kickRad) * legLen
    )
    drawLine(ArcadeNavy, Offset(kickHipX, hipY), kickFootEnd, strokeWidth = s * 0.16f, cap = StrokeCap.Round)
    drawCircle(color = ArcadeCoral, radius = s * 0.11f, center = kickFootEnd)

    // Torso
    val torsoTop = hipY - s * 0.56f
    drawRoundRect(
        color = shirtColor,
        topLeft = Offset(feetPos.x - s * 0.28f, torsoTop),
        size = Size(s * 0.56f, s * 0.58f),
        cornerRadius = CornerRadius(s * 0.16f, s * 0.16f)
    )

    // Head
    val headCenter = Offset(feetPos.x, torsoTop - s * 0.22f)
    drawCircle(color = skin, radius = s * 0.22f, center = headCenter)
    drawArc(
        color = hair,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(headCenter.x - s * 0.23f, headCenter.y - s * 0.24f),
        size = Size(s * 0.46f, s * 0.30f)
    )
}

private fun DrawScope.drawSoccerBall(
    center: Offset,
    radius: Float,
    rollDeg: Float,
    style: SoccerBallStyle,
    isGoldenBall: Boolean,
    isPowerShot: Boolean
) {
    if (isGoldenBall || isPowerShot) {
        val aura = if (isGoldenBall) ArcadeGold else ArcadeCoral
        drawCircle(
            color = aura.copy(alpha = 0.36f),
            radius = radius * 1.55f,
            center = center
        )
    }

    val base = if (isGoldenBall) Color(0xFFFFE57F) else style.baseColor
    val panel = if (isGoldenBall) Color(0xFFB45309) else style.panelColor

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, base, base.copy(alpha = 0.85f)),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
            radius = radius * 1.35f
        ),
        radius = radius,
        center = center
    )

    // Spinning pentagon seam patches
    rotate(degrees = rollDeg, pivot = center) {
        drawCircle(color = panel, radius = radius * 0.34f, center = center)
        for (i in 0 until 5) {
            val ang = (i * 72f) * (PI.toFloat() / 180f)
            val px = center.x + cos(ang) * radius * 0.72f
            val py = center.y + sin(ang) * radius * 0.72f
            drawCircle(color = panel, radius = radius * 0.22f, center = Offset(px, py))
            drawLine(
                color = panel.copy(alpha = 0.75f),
                start = center,
                end = Offset(px, py),
                strokeWidth = (radius * 0.10f).coerceAtLeast(1.4f)
            )
        }
    }

    drawCircle(
        color = Color.Black.copy(alpha = 0.28f),
        radius = radius,
        center = center,
        style = Stroke(width = 1.6f)
    )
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
