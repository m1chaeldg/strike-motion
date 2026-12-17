package com.kodersoft.games.bowling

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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import com.kodersoft.core.model.BallState
import com.kodersoft.core.model.BallTheme
import com.kodersoft.core.model.ConfettiParticle
import com.kodersoft.core.model.LaneObstacle
import com.kodersoft.core.model.LaneTheme
import com.kodersoft.core.model.ObstacleType
import com.kodersoft.core.model.PinSetTheme
import com.kodersoft.core.model.PinState
import com.kodersoft.core.model.ThrowImpulse
import com.kodersoft.core.model.TrajectoryPreviewMode
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.BumperGlow
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private data class Camera3D(
    val camX: Float,
    val camY: Float,
    val camZ: Float,
    val pitchRad: Float,
    val focalPx: Float,
    val centerX: Float,
    val centerY: Float
) {
    private val cosP = cos(pitchRad)
    private val sinP = sin(pitchRad)

    fun project(wx: Float, wy: Float, wz: Float): Offset? {
        val dx = wx - camX
        val dy = wy - camY
        val dz = wz - camZ
        // Rotate by camera pitch around X axis (positive pitch looks downward toward lane)
        val ry = dy * cosP + dz * sinP
        val rz = -dy * sinP + dz * cosP
        if (rz <= 0.25f) return null
        val sx = centerX + (dx / rz) * focalPx
        val sy = centerY - (ry / rz) * focalPx
        return Offset(sx, sy)
    }

    fun projectClamped(wx: Float, wy: Float, wz: Float): Offset {
        val safeZ = maxOf(wz, camZ + 0.45f)
        val dx = wx - camX
        val dy = wy - camY
        val dz = safeZ - camZ
        val ry = dy * cosP + dz * sinP
        val rz = (-dy * sinP + dz * cosP).coerceAtLeast(0.35f)
        val sx = centerX + (dx / rz) * focalPx
        val sy = centerY - (ry / rz) * focalPx
        return Offset(sx, sy)
    }

    fun pixelsPerMeterAt(wz: Float, wy: Float = 0f): Float {
        val dz = (wz - camZ).coerceAtLeast(0.45f)
        val dy = wy - camY
        val rz = (-dy * sinP + dz * cosP).coerceAtLeast(0.45f)
        return focalPx / rz
    }
}

@Composable
fun BowlingAlleyCanvas(
    ball: BallState,
    ballTheme: BallTheme,
    pins: List<PinState>,
    obstacles: List<LaneObstacle> = emptyList(),
    laneTheme: LaneTheme = LaneTheme.SUNLIT_MAPLE,
    pinSetTheme: PinSetTheme = PinSetTheme.CLASSIC_RED,
    bumpersEnabled: Boolean,
    showAimGuide: Boolean,
    trajectoryPreviewMode: TrajectoryPreviewMode = TrajectoryPreviewMode.FULL,
    lastThrowTrail: List<Pair<Float, Float>> = emptyList(),
    aimOffsetMeters: Float,
    spinPreview: Float,
    chargePower: Float,
    confetti: List<ConfettiParticle>,
    cameraShake: Float,
    cameraFollowProgress: Float = 0f,
    isPinDeckCloseUp: Boolean = false,
    obstacleAnimPhase: Float = 0f,
    touchControlsEnabled: Boolean,
    onTouchPreview: (aimMeters: Float, spin: Float, charge: Float) -> Unit,
    onTouchRelease: (ThrowImpulse) -> Unit,
    topHudClearanceFraction: Float = 0.10f,
    modifier: Modifier = Modifier
) {
    var launchOriginAimM by remember { mutableFloatStateOf(aimOffsetMeters) }
    var isFlingingUp by remember { mutableFloatStateOf(0f) }
    var curveDragX by remember { mutableFloatStateOf(0f) }
    var dragDeltaY by remember { mutableFloatStateOf(0f) }
    var currentAimM by remember { mutableFloatStateOf(aimOffsetMeters) }

    val maxAimM = BowlingPhysicsEngine.BUMPER_RAIL_X * 0.96f

    val pointerMod = if (touchControlsEnabled) {
        Modifier.pointerInput(touchControlsEnabled, showAimGuide) {
            detectDragGestures(
                onDragStart = { start ->
                    val safeW = size.width.coerceAtLeast(1).toFloat()
                    val startAim = (((start.x / safeW) - 0.5f) * 1.15f).coerceIn(-maxAimM, maxAimM)
                    launchOriginAimM = startAim
                    currentAimM = startAim
                    isFlingingUp = 0f
                    curveDragX = 0f
                    dragDeltaY = 0f
                    onTouchPreview(currentAimM, 0f, 0.15f)
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    val safeW = size.width.coerceAtLeast(1).toFloat()
                    val safeH = size.height.coerceAtLeast(1).toFloat()
                    dragDeltaY += dragAmount.y
                    val upwardDist = -dragDeltaY
                    if (isFlingingUp < 0.5f && upwardDist < 34f) {
                        // Horizontal slide adjusts stance offset cleanly without inducing accidental spin
                        val aim = (((change.position.x / safeW) - 0.5f) * 1.10f).coerceIn(-maxAimM, maxAimM)
                        currentAimM = aim
                        launchOriginAimM = aim
                        onTouchPreview(currentAimM, 0f, (upwardDist / 160f).coerceIn(0f, 0.25f))
                    } else {
                        // Once swiping upward, lock launch stance and use horizontal bend strictly for spin & angle
                        isFlingingUp = 1f
                        curveDragX += dragAmount.x
                        val swipeUp = (upwardDist / (safeH * 0.35f)).coerceIn(0f, 1f)
                        val spin = (curveDragX / (safeW * 0.28f)).coerceIn(-1f, 1f)
                        onTouchPreview(launchOriginAimM, spin, swipeUp)
                    }
                },
                onDragEnd = {
                    val safeW = size.width.coerceAtLeast(1).toFloat()
                    val safeH = size.height.coerceAtLeast(1).toFloat()
                    val upwardDist = -dragDeltaY
                    if (upwardDist > 42f && showAimGuide) {
                        val speedRatio = (upwardDist / (safeH * 0.42f)).coerceIn(0.05f, 1f)
                        val speedMps = (BowlingPhysicsEngine.MIN_SPEED_MPS +
                            speedRatio * (BowlingPhysicsEngine.MAX_SPEED_MPS - BowlingPhysicsEngine.MIN_SPEED_MPS))
                            .coerceIn(BowlingPhysicsEngine.MIN_SPEED_MPS, BowlingPhysicsEngine.MAX_SPEED_MPS)
                        val spin = (curveDragX / (safeW * 0.28f)).coerceIn(-1f, 1f)
                        val launchAngle = (curveDragX / (safeW * 5.2f)).coerceIn(-0.09f, 0.09f)
                        onTouchRelease(
                            ThrowImpulse(
                                aimOffsetMeters = launchOriginAimM,
                                launchAngleRad = launchAngle,
                                speedMps = speedMps,
                                spinNormalized = spin
                            )
                        )
                    } else {
                        onTouchPreview(currentAimM, 0f, 0f)
                    }
                    isFlingingUp = 0f
                    curveDragX = 0f
                    dragDeltaY = 0f
                }
            )
        }
    } else {
        Modifier
    }

    Canvas(modifier = modifier.fillMaxSize().then(pointerMod)) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val shakeX = if (cameraShake > 0.01f) sin(cameraShake * 55f) * cameraShake * 13f else 0f
        val shakeY = if (cameraShake > 0.01f) cos(cameraShake * 48f) * cameraShake * 9f else 0f

        // Nintendo Switch Sports-style 3-stage smooth follow camera with top-HUD pin clearance:
        // 1) Approach stance view (pins lowered clearly below top scoreboard, approach floor visible)
        // 2) Smooth dive into low dynamic ball-chase tracking lateral hook & speed
        // 3) Smooth lift into 3/4 pin-deck impact angle for pin scatter
        val hudDropPx = h * topHudClearanceFraction.coerceIn(0f, 0.28f)
        val baseFocal = minOf(w * 1.56f, h * 1.24f)
        val closeUpFocal = minOf(w * 1.72f, h * 1.38f)

        val tApproachToChase = when {
            ball.isRolling -> smoothstep(0.05f, 2.85f, ball.z)
            isPinDeckCloseUp -> 1f
            else -> smoothstep(0.05f, 0.95f, cameraFollowProgress)
        }
        val tChaseToImpact = when {
            isPinDeckCloseUp -> 1f
            ball.isRolling -> smoothstep(13.6f, 16.0f, ball.z)
            else -> 0f
        }

        val approachCamX = (aimOffsetMeters * 0.20f).coerceIn(-0.14f, 0.14f)
        val approachCamY = 1.56f
        val approachCamZ = -3.55f
        val approachPitch = 0.215f
        val approachCenterY = h * 0.49f + hudDropPx * 0.56f

        val chaseTargetZ = if (ball.isRolling) {
            (ball.z - 2.55f).coerceIn(-2.45f, 13.8f)
        } else {
            (-3.2f + cameraFollowProgress.coerceIn(0f, 1f) * 3.4f)
        }
        val chaseCamX = if (ball.isRolling) (ball.x * 0.56f).coerceIn(-0.34f, 0.34f) else approachCamX
        val chaseCamY = 0.88f
        val chasePitch = 0.165f
        val chaseCenterY = h * 0.47f + hudDropPx * 0.48f

        val impactCamX = (ball.x * 0.36f).coerceIn(-0.24f, 0.24f)
        val impactCamY = 0.96f
        val impactCamZ = 14.05f
        val impactPitch = 0.175f
        val impactCenterY = h * 0.50f + hudDropPx * 0.52f

        val midCamX = lerpFloat(approachCamX, chaseCamX, tApproachToChase)
        val midCamY = lerpFloat(approachCamY, chaseCamY, tApproachToChase)
        val midCamZ = lerpFloat(approachCamZ, chaseTargetZ, tApproachToChase)
        val midPitch = lerpFloat(approachPitch, chasePitch, tApproachToChase)
        val midCenterY = lerpFloat(approachCenterY, chaseCenterY, tApproachToChase)
        val midFocal = lerpFloat(baseFocal, baseFocal * 1.05f, tApproachToChase)

        val cam = Camera3D(
            camX = lerpFloat(midCamX, impactCamX, tChaseToImpact),
            camY = lerpFloat(midCamY, impactCamY, tChaseToImpact),
            camZ = lerpFloat(midCamZ, impactCamZ, tChaseToImpact),
            pitchRad = lerpFloat(midPitch, impactPitch, tChaseToImpact),
            focalPx = lerpFloat(midFocal, closeUpFocal, tChaseToImpact),
            centerX = w * 0.5f + shakeX,
            centerY = lerpFloat(midCenterY, impactCenterY, tChaseToImpact) + shakeY
        )

        val nearVisibleZ = (cam.camZ + 0.55f).coerceAtLeast(-1.65f)
        val laneNearZ = nearVisibleZ.coerceAtLeast(BowlingPhysicsEngine.FOUL_LINE_Z)
        val laneFarZ = BowlingPhysicsEngine.PIT_Z

        // 1. Alley backdrop wall & ambient glow
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(laneTheme.wallTop, laneTheme.wallMid, laneTheme.wallTop.copy(alpha = 0.95f)),
                startY = 0f,
                endY = h
            )
        )

        val horizonPt = cam.projectClamped(0f, 0.45f, BowlingPhysicsEngine.PIT_Z)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    laneTheme.pitGlow.copy(alpha = 0.30f),
                    laneTheme.arrowAccent.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = Offset(horizonPt.x, horizonPt.y),
                radius = w * 0.55f
            ),
            radius = w * 0.55f,
            center = Offset(horizonPt.x, horizonPt.y)
        )

        // 2. Pin-deck back hood & pit neon bar
        val halfTotal = BowlingPhysicsEngine.LANE_HALF_WIDTH + BowlingPhysicsEngine.GUTTER_WIDTH
        val hoodTL = cam.projectClamped(-halfTotal - 0.12f, 0.72f, laneFarZ + 0.4f)
        val hoodTR = cam.projectClamped(halfTotal + 0.12f, 0.72f, laneFarZ + 0.4f)
        val hoodBL = cam.projectClamped(-halfTotal - 0.12f, -0.05f, laneFarZ)
        val hoodW = (hoodTR.x - hoodTL.x).coerceAtLeast(40f)
        val hoodH = (hoodBL.y - hoodTL.y).coerceAtLeast(24f)
        drawRoundRect(
            color = Color(0xFF0C162A),
            topLeft = Offset(hoodTL.x, hoodTL.y),
            size = Size(hoodW, hoodH),
            cornerRadius = CornerRadius(16f, 16f)
        )
        drawLine(
            color = laneTheme.pitGlow.copy(alpha = 0.90f),
            start = Offset(hoodTL.x + 8f, hoodTL.y + hoodH * 0.22f),
            end = Offset(hoodTR.x - 8f, hoodTR.y + hoodH * 0.22f),
            strokeWidth = 5.5f,
            cap = StrokeCap.Round
        )

        // 3. Recessed gutters (0.23 m wide, 0.04 m deep on both sides)
        val lw = BowlingPhysicsEngine.LANE_HALF_WIDTH
        val gw = BowlingPhysicsEngine.GUTTER_WIDTH
        val gd = -BowlingPhysicsEngine.GUTTER_DEPTH
        drawQuad3D(cam, -lw - gw, -lw, gd, laneNearZ, laneFarZ, laneTheme.gutterColor)
        drawQuad3D(cam, lw, lw + gw, gd, laneNearZ, laneFarZ, laneTheme.gutterColor)
        // Inner gutter walls for crisp 3D depth
        drawQuad3D(cam, -lw - 0.015f, -lw, 0f, laneNearZ, laneFarZ, Color.Black.copy(alpha = 0.35f))
        drawQuad3D(cam, lw, lw + 0.015f, 0f, laneNearZ, laneFarZ, Color.Black.copy(alpha = 0.35f))

        // 3b. Approach deck behind foul line (z = -1.65..0 m) so the bowler avatar has a grounded floor
        if (nearVisibleZ < BowlingPhysicsEngine.FOUL_LINE_Z) {
            val appNear = nearVisibleZ
            val appFar = BowlingPhysicsEngine.FOUL_LINE_Z
            val appHalfW = lw + gw
            drawQuad3D(cam, -appHalfW, appHalfW, -0.002f, appNear, appFar, laneTheme.laneLight.copy(alpha = 0.82f))
            for (board in 0..BowlingPhysicsEngine.BOARD_COUNT step 5) {
                val bx = -lw + board * (BowlingPhysicsEngine.LANE_WIDTH / BowlingPhysicsEngine.BOARD_COUNT)
                val pN = cam.projectClamped(bx, 0f, appNear)
                val pF = cam.projectClamped(bx, 0f, appFar)
                drawLine(
                    color = laneTheme.boardLineColor.copy(alpha = 0.22f),
                    start = pN,
                    end = pF,
                    strokeWidth = 1.2f
                )
            }
            // Approach stance guide dots at z = -0.55 m
            if (appNear < -0.55f) {
                val appDotR = (cam.pixelsPerMeterAt(-0.55f) * 0.015f).coerceIn(2.5f, 6.5f)
                intArrayOf(10, 15, 20, 25, 30).forEachIndexed { idx, boardNum ->
                    val dx = -lw + (boardNum - 0.5f) * (BowlingPhysicsEngine.LANE_WIDTH / BowlingPhysicsEngine.BOARD_COUNT)
                    cam.project(dx, 0.002f, -0.55f)?.let { pt ->
                        drawCircle(
                            color = if (idx == 2) laneTheme.arrowAccent.copy(alpha = 0.78f) else laneTheme.boardLineColor.copy(alpha = 0.52f),
                            radius = appDotR,
                            center = pt
                        )
                    }
                }
            }
        }

        // 4. Main lane maple deck (1.05 m wide, z = 0..19.5 m)
        val deckBL = cam.projectClamped(-lw, 0f, laneNearZ)
        val deckBR = cam.projectClamped(lw, 0f, laneNearZ)
        val deckTR = cam.projectClamped(lw, 0f, laneFarZ)
        val deckTL = cam.projectClamped(-lw, 0f, laneFarZ)
        val deckPath = Path().apply {
            moveTo(deckBL.x, deckBL.y)
            lineTo(deckBR.x, deckBR.y)
            lineTo(deckTR.x, deckTR.y)
            lineTo(deckTL.x, deckTL.y)
            close()
        }
        drawPath(
            path = deckPath,
            brush = Brush.verticalGradient(
                colors = listOf(laneTheme.laneDeep, laneTheme.laneMid, laneTheme.laneLight),
                startY = deckTL.y,
                endY = deckBL.y
            )
        )

        // 5. All 39 board lines (2.7 cm each across 1.05 m width)
        for (board in 1 until BowlingPhysicsEngine.BOARD_COUNT) {
            val bx = -lw + board * (BowlingPhysicsEngine.LANE_WIDTH / BowlingPhysicsEngine.BOARD_COUNT)
            val pNear = cam.projectClamped(bx, 0f, laneNearZ)
            val pFar = cam.projectClamped(bx, 0f, laneFarZ)
            val isMajorBoard = board % 5 == 0
            drawLine(
                color = laneTheme.boardLineColor.copy(alpha = if (isMajorBoard) 0.34f else 0.14f),
                start = pNear,
                end = pFar,
                strokeWidth = if (isMajorBoard) 1.5f else 0.85f
            )
        }

        // 6. Oil zone sheen (z = 0..12 m oiled, fading to dry by z = 15 m)
        if (laneNearZ < BowlingPhysicsEngine.DRY_START_Z) {
            val oilNear = laneNearZ.coerceAtLeast(0f)
            val oilFar = BowlingPhysicsEngine.DRY_START_Z
            val oBL = cam.projectClamped(-0.36f, 0.002f, oilNear)
            val oBR = cam.projectClamped(0.36f, 0.002f, oilNear)
            val oTR = cam.projectClamped(0.28f, 0.002f, oilFar)
            val oTL = cam.projectClamped(-0.28f, 0.002f, oilFar)
            drawPath(
                path = Path().apply {
                    moveTo(oBL.x, oBL.y)
                    lineTo(oBR.x, oBR.y)
                    lineTo(oTR.x, oTR.y)
                    lineTo(oTL.x, oTL.y)
                    close()
                },
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.03f), Color.White.copy(alpha = 0.16f)),
                    startY = oTL.y,
                    endY = oBL.y
                )
            )
        }

        // 7. Foul line at z = 0 m
        if (cam.camZ < BowlingPhysicsEngine.FOUL_LINE_Z - 0.3f) {
            val flL = cam.projectClamped(-lw, 0.003f, BowlingPhysicsEngine.FOUL_LINE_Z)
            val flR = cam.projectClamped(lw, 0.003f, BowlingPhysicsEngine.FOUL_LINE_Z)
            drawLine(
                color = laneTheme.arrowAccent,
                start = flL,
                end = flR,
                strokeWidth = 6f
            )
        }

        // 8. Alignment dots at z = 2.0 m (7 dots across boards 5, 10, 15, 20, 25, 30, 35)
        if (cam.camZ < BowlingPhysicsEngine.DOTS_Z - 0.4f) {
            val dotBoards = intArrayOf(5, 10, 15, 20, 25, 30, 35)
            val dotR = (cam.pixelsPerMeterAt(BowlingPhysicsEngine.DOTS_Z) * 0.015f).coerceIn(2.5f, 7f)
            dotBoards.forEachIndexed { idx, boardNum ->
                val dx = -lw + (boardNum - 0.5f) * (BowlingPhysicsEngine.LANE_WIDTH / BowlingPhysicsEngine.BOARD_COUNT)
                cam.project(dx, 0.003f, BowlingPhysicsEngine.DOTS_Z)?.let { pt ->
                    drawCircle(
                        color = if (idx == 3) laneTheme.arrowAccent else laneTheme.boardLineColor.copy(alpha = 0.78f),
                        radius = if (idx == 3) dotR * 1.25f else dotR,
                        center = pt
                    )
                }
            }
        }

        // 9. Target arrows at z = 4.5 m (7 arrows in chevron pattern)
        if (cam.camZ < BowlingPhysicsEngine.ARROWS_Z - 0.4f) {
            val arrowBoards = intArrayOf(5, 10, 15, 20, 25, 30, 35)
            arrowBoards.forEachIndexed { idx, boardNum ->
                val ax = -lw + (boardNum - 0.5f) * (BowlingPhysicsEngine.LANE_WIDTH / BowlingPhysicsEngine.BOARD_COUNT)
                val az = BowlingPhysicsEngine.ARROWS_Z + (3 - abs(idx - 3)) * 0.14f
                val tip = cam.project(ax, 0.003f, az + 0.34f)
                val left = cam.project(ax - 0.028f, 0.003f, az)
                val right = cam.project(ax + 0.028f, 0.003f, az)
                if (tip != null && left != null && right != null) {
                    drawPath(
                        path = Path().apply {
                            moveTo(tip.x, tip.y)
                            lineTo(right.x, right.y)
                            lineTo(left.x, left.y)
                            close()
                        },
                        color = if (idx == 3) laneTheme.arrowAccent.copy(alpha = 0.92f)
                        else laneTheme.boardLineColor.copy(alpha = 0.68f)
                    )
                }
            }
        }

        // 10. Flat lane zones first (Conveyor strips & Boost pads) so trails/ball draw on top
        obstacles.filter { it.type == ObstacleType.CONVEYOR || it.type == ObstacleType.BOOST_PAD }.forEach { obs ->
            if (obs.type == ObstacleType.CONVEYOR) {
                drawConveyorStrip(cam, obs, obstacleAnimPhase)
            } else {
                drawBoostPad(cam, obs, obstacleAnimPhase)
            }
        }

        // 11. Padded Bumper Rails over gutters (height 0.12 m)
        if (bumpersEnabled) {
            drawPaddedBumperRail(cam, side = -1, nearZ = laneNearZ, farZ = laneFarZ, flashed = ball.bumperFlashSide == -1)
            drawPaddedBumperRail(cam, side = 1, nearZ = laneNearZ, farZ = laneFarZ, flashed = ball.bumperFlashSide == 1)
        }

        // 12. Ghost line of last throw (translucent dashed white/aqua trace)
        if (lastThrowTrail.size >= 2 && !ball.isRolling) {
            val ghostPath = Path()
            var started = false
            lastThrowTrail.forEach { (gx, gz) ->
                val pt = cam.project(gx, 0.015f, gz)
                if (pt != null) {
                    if (!started) {
                        ghostPath.moveTo(pt.x, pt.y)
                        started = true
                    } else {
                        ghostPath.lineTo(pt.x, pt.y)
                    }
                }
            }
            if (started) {
                drawPath(
                    path = ghostPath,
                    color = Color.White.copy(alpha = 0.42f),
                    style = Stroke(
                        width = 4.5f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                    )
                )
            }
        }

        // 13. Trajectory aim preview (respecting Easy=Full, Normal=First 3m, Hard=None)
        if (showAimGuide && !ball.isRolling && trajectoryPreviewMode != TrajectoryPreviewMode.NONE) {
            val previewPoints = BowlingPhysicsEngine.predictTrajectoryPoints(
                aimOffsetMeters = aimOffsetMeters,
                spinNormalized = spinPreview,
                bumpersEnabled = bumpersEnabled,
                previewMode = trajectoryPreviewMode
            )
            val ribbonColor = if (chargePower > 0.15f) ArcadeGold else ArcadeAqua
            for (i in 0 until previewPoints.size - 1) {
                val p0 = cam.project(previewPoints[i].first, 0.02f, previewPoints[i].second)
                val p1 = cam.project(previewPoints[i + 1].first, 0.02f, previewPoints[i + 1].second)
                if (p0 != null && p1 != null) {
                    val alpha = (1f - i / previewPoints.size.toFloat()) * 0.85f
                    val strokeW = (cam.pixelsPerMeterAt(previewPoints[i].second) * 0.045f).coerceIn(2.5f, 12f)
                    drawLine(
                        color = ribbonColor.copy(alpha = alpha),
                        start = p0,
                        end = p1,
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
            }
            previewPoints.lastOrNull()?.let { end ->
                cam.project(end.first, 0.02f, end.second)?.let { endPt ->
                    drawCircle(color = ribbonColor.copy(alpha = 0.35f), radius = 14f, center = endPt)
                    drawCircle(color = Color.White, radius = 6f, center = endPt, style = Stroke(width = 2.5f))
                }
            }
        }

        // 14. Active rolling ball motion trail
        if (ball.trail.size >= 2) {
            for (i in 0 until ball.trail.size - 1) {
                val t0 = ball.trail[i]
                val t1 = ball.trail[i + 1]
                val p0 = cam.project(t0.first, 0.02f, t0.second)
                val p1 = cam.project(t1.first, 0.02f, t1.second)
                if (p0 != null && p1 != null) {
                    val frac = (i + 1f) / ball.trail.size
                    val sw = (cam.pixelsPerMeterAt(t1.second) * 0.11f * frac).coerceIn(2f, 24f)
                    drawLine(
                        color = ballTheme.highlightColor.copy(alpha = frac * 0.52f),
                        start = p0,
                        end = p1,
                        strokeWidth = sw,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // 15. Depth-sorted 3D entities (far -> near): pins, solid obstacles, bowling ball
        val solidObstacles = obstacles.filter {
            it.type != ObstacleType.CONVEYOR && it.type != ObstacleType.BOOST_PAD
        }.sortedByDescending { it.z }

        // Draw slider guide tracks first
        solidObstacles.filter { it.type == ObstacleType.SLIDER }.forEach { obs ->
            val leftX = (obs.baseX - obs.amplitude - obs.halfWidth).coerceAtLeast(-lw)
            val rightX = (obs.baseX + obs.amplitude + obs.halfWidth).coerceAtMost(lw)
            val pL = cam.project(leftX, 0.008f, obs.z)
            val pR = cam.project(rightX, 0.008f, obs.z)
            if (pL != null && pR != null) {
                drawLine(
                    color = Color(0xFF0E1B33).copy(alpha = 0.52f),
                    start = pL,
                    end = pR,
                    strokeWidth = (cam.pixelsPerMeterAt(obs.z) * 0.05f).coerceIn(3f, 9f),
                    cap = StrokeCap.Round
                )
            }
        }

        val visiblePins = pins.filter { !it.wasAlreadyDown }.sortedByDescending { it.z }
        val ballBehindPins = ball.z > BowlingPhysicsEngine.HEAD_PIN_Z + 0.35f

        if (ballBehindPins && ball.z < BowlingPhysicsEngine.PIT_Z) {
            drawBowlingBall3D(cam, ball, ballTheme)
        }

        visiblePins.forEach { pin ->
            drawBowlingPin3D(cam, pin, pinSetTheme)
        }

        // Solid obstacles behind ball
        solidObstacles.filter { it.z >= ball.z }.forEach { obs ->
            drawSolidObstacle3D(cam, obs)
        }

        if (!ballBehindPins && ball.z < BowlingPhysicsEngine.PIT_Z) {
            drawBowlingBall3D(cam, ball, ballTheme)
        }

        // Solid obstacles in front of ball
        solidObstacles.filter { it.z < ball.z }.forEach { obs ->
            drawSolidObstacle3D(cam, obs)
        }

        // 16. Confetti particles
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

private fun DrawScope.drawQuad3D(
    cam: Camera3D,
    xLeft: Float,
    xRight: Float,
    y: Float,
    zNear: Float,
    zFar: Float,
    color: Color
) {
    val bl = cam.projectClamped(xLeft, y, zNear)
    val br = cam.projectClamped(xRight, y, zNear)
    val tr = cam.projectClamped(xRight, y, zFar)
    val tl = cam.projectClamped(xLeft, y, zFar)
    val path = Path().apply {
        moveTo(bl.x, bl.y)
        lineTo(br.x, br.y)
        lineTo(tr.x, tr.y)
        lineTo(tl.x, tl.y)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawPaddedBumperRail(
    cam: Camera3D,
    side: Int,
    nearZ: Float,
    farZ: Float,
    flashed: Boolean
) {
    val lw = BowlingPhysicsEngine.LANE_HALF_WIDTH
    val barX = side * (lw + 0.045f)
    val h = BowlingPhysicsEngine.BUMPER_HEIGHT
    val pNearBot = cam.projectClamped(barX, 0.01f, nearZ)
    val pFarBot = cam.projectClamped(barX, 0.01f, farZ)
    val pNearTop = cam.projectClamped(barX, h, nearZ)
    val pFarTop = cam.projectClamped(barX, h, farZ)

    val baseColor = if (flashed) ArcadeGold else BumperGlow
    // Padded cushion body spanning the gutter
    val padPath = Path().apply {
        moveTo(pNearBot.x, pNearBot.y)
        lineTo(pNearTop.x, pNearTop.y)
        lineTo(pFarTop.x, pFarTop.y)
        lineTo(pFarBot.x, pFarBot.y)
        close()
    }
    drawPath(padPath, color = baseColor.copy(alpha = if (flashed) 0.92f else 0.72f))
    drawLine(
        color = Color.White.copy(alpha = 0.80f),
        start = pNearTop,
        end = pFarTop,
        strokeWidth = if (flashed) 5f else 3f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawConveyorStrip(
    cam: Camera3D,
    obs: LaneObstacle,
    animPhase: Float
) {
    val zNear = (obs.z - obs.halfDepth).coerceAtLeast(cam.camZ + 0.5f)
    val zFar = obs.z + obs.halfDepth
    if (zFar <= cam.camZ + 0.5f) return

    val xL = (obs.x - obs.halfWidth).coerceAtLeast(-BowlingPhysicsEngine.LANE_HALF_WIDTH)
    val xR = (obs.x + obs.halfWidth).coerceAtMost(BowlingPhysicsEngine.LANE_HALF_WIDTH)
    val tint = if (obs.hitFlash > 0.1f) ArcadeGold else ArcadeAqua
    drawQuad3D(cam, xL, xR, 0.005f, zNear, zFar, tint.copy(alpha = 0.28f))

    // Animated directional chevrons pointing left or right
    val dir = if (obs.lateralVel >= 0f) 1f else -1f
    val shift = ((animPhase * 1.1f) % 1f) * dir
    for (row in 0..2) {
        val rz = zNear + (zFar - zNear) * ((row + 0.5f) / 3f)
        for (col in -2..2) {
            var cx = col * 0.22f + shift * 0.22f
            if (cx > xR - 0.06f) cx -= 1.0f
            if (cx < xL + 0.06f) cx += 1.0f
            if (cx !in (xL + 0.04f)..(xR - 0.04f)) continue
            val tip = cam.project(cx + dir * 0.055f, 0.008f, rz)
            val top = cam.project(cx - dir * 0.035f, 0.008f, rz + 0.12f)
            val bot = cam.project(cx - dir * 0.035f, 0.008f, rz - 0.12f)
            if (tip != null && top != null && bot != null) {
                drawLine(Color.White.copy(alpha = 0.80f), top, tip, strokeWidth = 2.6f, cap = StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.80f), bot, tip, strokeWidth = 2.6f, cap = StrokeCap.Round)
            }
        }
    }
}

private fun DrawScope.drawBoostPad(
    cam: Camera3D,
    obs: LaneObstacle,
    animPhase: Float
) {
    val zNear = (obs.z - obs.halfDepth).coerceAtLeast(cam.camZ + 0.5f)
    val zFar = obs.z + obs.halfDepth
    if (zFar <= cam.camZ + 0.5f) return

    val xL = obs.x - obs.halfWidth
    val xR = obs.x + obs.halfWidth
    val color = if (obs.hitFlash > 0.1f) ArcadeGold else ArcadeMint
    drawQuad3D(cam, xL, xR, 0.006f, zNear, zFar, color.copy(alpha = 0.34f))

    // Animated forward speed chevrons (+20% speed)
    val shift = (animPhase * 1.4f) % 1f
    for (i in 0..2) {
        val frac = ((i / 3f) + shift * 0.33f) % 1f
        val cz = zNear + (zFar - zNear) * frac
        val tip = cam.project(obs.x, 0.009f, cz + 0.20f)
        val left = cam.project(obs.x - obs.halfWidth * 0.65f, 0.009f, cz)
        val right = cam.project(obs.x + obs.halfWidth * 0.65f, 0.009f, cz)
        if (tip != null && left != null && right != null) {
            drawLine(color, left, tip, strokeWidth = 3.5f, cap = StrokeCap.Round)
            drawLine(color, right, tip, strokeWidth = 3.5f, cap = StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawSolidObstacle3D(cam: Camera3D, obs: LaneObstacle) {
    if (obs.z <= cam.camZ + 0.45f) return
    when (obs.type) {
        ObstacleType.BLOCK, ObstacleType.SLIDER -> {
            drawBlockBox3D(
                cam = cam,
                centerX = obs.x,
                z = obs.z,
                halfW = obs.halfWidth,
                heightM = 0.24f,
                topColor = when {
                    obs.hitFlash > 0.1f -> ArcadeGold
                    obs.type == ObstacleType.SLIDER -> ArcadeCoral
                    else -> Color(0xFF283A63)
                },
                rimColor = when {
                    obs.hitFlash > 0.1f -> Color.White
                    obs.type == ObstacleType.SLIDER -> ArcadeGold
                    else -> ArcadeAqua
                }
            )
        }
        ObstacleType.GATE_PAIR -> {
            val lw = BowlingPhysicsEngine.LANE_HALF_WIDTH
            val halfGap = obs.currentOpenGap * 0.5f
            val panelW = (lw - halfGap).coerceAtLeast(0.03f)
            val isOpenWide = obs.currentOpenGap >= obs.gapWidth * 0.78f
            val trimColor = if (isOpenWide) ArcadeMint else ArcadeCoral
            // Left gate panel
            drawBlockBox3D(
                cam = cam,
                centerX = -halfGap - panelW * 0.5f,
                z = obs.z,
                halfW = panelW * 0.5f,
                heightM = 0.26f,
                topColor = if (obs.hitFlash > 0.1f) ArcadeGold else Color(0xFF1F2F52),
                rimColor = trimColor
            )
            // Right gate panel
            drawBlockBox3D(
                cam = cam,
                centerX = halfGap + panelW * 0.5f,
                z = obs.z,
                halfW = panelW * 0.5f,
                heightM = 0.26f,
                topColor = if (obs.hitFlash > 0.1f) ArcadeGold else Color(0xFF1F2F52),
                rimColor = trimColor
            )
        }
        ObstacleType.POST -> {
            val base = cam.project(obs.x, 0f, obs.z) ?: return
            val top = cam.project(obs.x, 0.28f, obs.z) ?: return
            val ppm = cam.pixelsPerMeterAt(obs.z)
            val rPx = (obs.radius * ppm).coerceIn(8f, 44f)
            val hPx = (base.y - top.y).coerceAtLeast(14f)
            val ringColor = if (obs.hitFlash > 0.1f) Color.White else ArcadeCoral

            drawOval(
                color = Color.Black.copy(alpha = 0.30f),
                topLeft = Offset(base.x - rPx * 1.1f, base.y - rPx * 0.3f),
                size = Size(rPx * 2.2f, rPx * 0.65f)
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF2B1C4E), Color(0xFF5D3FD3), Color(0xFF2B1C4E)),
                    startX = base.x - rPx,
                    endX = base.x + rPx
                ),
                topLeft = Offset(base.x - rPx, top.y),
                size = Size(rPx * 2f, hPx),
                cornerRadius = CornerRadius(rPx * 0.45f, rPx * 0.45f)
            )
            // Pinball bumper glowing top cap
            drawOval(
                color = if (obs.hitFlash > 0.1f) ArcadeGold else ArcadeAqua,
                topLeft = Offset(top.x - rPx, top.y - rPx * 0.35f),
                size = Size(rPx * 2f, rPx * 0.70f)
            )
            drawOval(
                color = ringColor,
                topLeft = Offset(top.x - rPx, top.y - rPx * 0.35f),
                size = Size(rPx * 2f, rPx * 0.70f),
                style = Stroke(width = 3f)
            )
        }
        ObstacleType.SPINNER -> {
            val hub = cam.project(obs.x, 0.14f, obs.z) ?: return
            val rad = Math.toRadians(obs.angleDeg.toDouble()).toFloat()
            val dx = cos(rad) * obs.halfWidth
            val dz = sin(rad) * obs.halfWidth
            val p1 = cam.project(obs.x - dx, 0.14f, obs.z - dz)
            val p2 = cam.project(obs.x + dx, 0.14f, obs.z + dz)
            val ppm = cam.pixelsPerMeterAt(obs.z)
            val bladeThick = (ppm * 0.085f).coerceIn(5f, 18f)
            if (p1 != null && p2 != null) {
                // Ground shadow
                val s1 = cam.project(obs.x - dx, 0.01f, obs.z - dz)
                val s2 = cam.project(obs.x + dx, 0.01f, obs.z + dz)
                if (s1 != null && s2 != null) {
                    drawLine(Color.Black.copy(alpha = 0.28f), s1, s2, strokeWidth = bladeThick, cap = StrokeCap.Round)
                }
                // Spinning paddle blade
                drawLine(
                    color = if (obs.hitFlash > 0.1f) Color.White else ArcadeGold,
                    start = p1,
                    end = p2,
                    strokeWidth = bladeThick + 3f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = ArcadeCoral,
                    start = p1,
                    end = p2,
                    strokeWidth = bladeThick * 0.65f,
                    cap = StrokeCap.Round
                )
            }
            val hubR = (ppm * 0.065f).coerceIn(5f, 16f)
            drawCircle(color = Color(0xFF13203B), radius = hubR, center = hub)
            drawCircle(color = ArcadeAqua, radius = hubR * 0.6f, center = hub)
        }
        else -> {}
    }
}

private fun DrawScope.drawBlockBox3D(
    cam: Camera3D,
    centerX: Float,
    z: Float,
    halfW: Float,
    heightM: Float,
    topColor: Color,
    rimColor: Color
) {
    val bl = cam.project(centerX - halfW, 0f, z) ?: return
    val br = cam.project(centerX + halfW, 0f, z) ?: return
    val tl = cam.project(centerX - halfW, heightM, z) ?: return
    val widthPx = (br.x - bl.x).coerceAtLeast(10f)
    val heightPx = (bl.y - tl.y).coerceAtLeast(10f)
    val corner = (heightPx * 0.22f).coerceIn(4f, 14f)

    drawRoundRect(
        color = Color.Black.copy(alpha = 0.28f),
        topLeft = Offset(bl.x - 3f, bl.y - 3f),
        size = Size(widthPx + 6f, (heightPx * 0.26f).coerceIn(4f, 12f)),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(topColor, Color(0xFF13203B)),
            startY = tl.y,
            endY = bl.y
        ),
        topLeft = Offset(bl.x, tl.y),
        size = Size(widthPx, heightPx),
        cornerRadius = CornerRadius(corner, corner)
    )
    drawRoundRect(
        color = rimColor,
        topLeft = Offset(bl.x, tl.y),
        size = Size(widthPx, heightPx),
        cornerRadius = CornerRadius(corner, corner),
        style = Stroke(width = 2.4f)
    )
}

private fun DrawScope.drawBowlingPin3D(
    cam: Camera3D,
    pin: PinState,
    pinSetTheme: PinSetTheme
) {
    val base = cam.project(pin.x, 0f, pin.z) ?: return
    val top = cam.project(pin.x, BowlingPhysicsEngine.PIN_HEIGHT, pin.z) ?: return
    val pinHeight = (base.y - top.y).coerceIn(14f, 220f)
    val pinWidth = pinHeight * 0.34f

    drawOval(
        color = Color.Black.copy(alpha = 0.26f * (1f - pin.fallProgress * 0.5f)),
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
                colors = listOf(
                    pinSetTheme.bodyShadow.copy(alpha = alpha),
                    pinSetTheme.bodyLight.copy(alpha = alpha),
                    pinSetTheme.bodyShadow.copy(alpha = alpha)
                ),
                startX = base.x - pinWidth * 0.6f,
                endX = base.x + pinWidth * 0.6f
            )
        )

        val neckY1 = base.y - pinHeight * 0.68f
        val neckY2 = base.y - pinHeight * 0.74f
        drawLine(
            color = pinSetTheme.stripeColor.copy(alpha = alpha),
            start = Offset(base.x - pinWidth * 0.24f, neckY1),
            end = Offset(base.x + pinWidth * 0.24f, neckY1),
            strokeWidth = (pinHeight * 0.055f).coerceAtLeast(2f)
        )
        drawLine(
            color = pinSetTheme.stripeColor.copy(alpha = alpha),
            start = Offset(base.x - pinWidth * 0.21f, neckY2),
            end = Offset(base.x + pinWidth * 0.21f, neckY2),
            strokeWidth = (pinHeight * 0.045f).coerceAtLeast(1.8f)
        )
    }
}

private fun DrawScope.drawBowlingBall3D(
    cam: Camera3D,
    ball: BallState,
    theme: BallTheme
) {
    val groundY = if (ball.inGutter) -BowlingPhysicsEngine.GUTTER_DEPTH else 0f
    val groundPt = cam.project(ball.x, groundY, ball.z) ?: return
    val centerPt = cam.project(ball.x, ball.y, ball.z) ?: return
    val radius = (cam.pixelsPerMeterAt(ball.z, ball.y) * BowlingPhysicsEngine.BALL_RADIUS).coerceIn(9f, 92f)

    drawOval(
        color = Color.Black.copy(alpha = 0.32f),
        topLeft = Offset(groundPt.x - radius * 0.95f, groundPt.y - radius * 0.24f),
        size = Size(radius * 1.9f, radius * 0.48f)
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(theme.highlightColor, theme.primaryColor, theme.accentColor),
            center = Offset(centerPt.x - radius * 0.30f, centerPt.y - radius * 0.30f),
            radius = radius * 1.38f
        ),
        radius = radius,
        center = centerPt
    )

    val rad = Math.toRadians(ball.rollAngleDeg.toDouble())
    val holeYOffset = sin(rad).toFloat() * radius * 0.36f
    val holeXSpin = ball.spin * radius * 0.22f
    if (cos(rad) > -0.25) {
        val holeColor = Color(0xFF101B33).copy(alpha = 0.72f)
        val holeR = radius * 0.12f
        drawCircle(holeColor, holeR, Offset(centerPt.x - radius * 0.16f + holeXSpin, centerPt.y + holeYOffset - radius * 0.10f))
        drawCircle(holeColor, holeR, Offset(centerPt.x + radius * 0.16f + holeXSpin, centerPt.y + holeYOffset - radius * 0.10f))
        drawCircle(holeColor, holeR * 1.15f, Offset(centerPt.x + holeXSpin, centerPt.y + holeYOffset + radius * 0.18f))
    }

    drawCircle(
        color = Color.White.copy(alpha = 0.55f),
        radius = radius * 0.16f,
        center = Offset(centerPt.x - radius * 0.36f, centerPt.y - radius * 0.38f)
    )
}

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    if (edge1 <= edge0) return if (x >= edge1) 1f else 0f
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

