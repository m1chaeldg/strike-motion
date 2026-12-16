package com.kodersoft.games.bowling

import com.kodersoft.core.model.BallState
import com.kodersoft.core.model.LaneObstacle
import com.kodersoft.core.model.ObstacleType
import com.kodersoft.core.model.PinState
import com.kodersoft.core.model.SpareDrillPreset
import com.kodersoft.core.model.ThrowImpulse
import com.kodersoft.core.model.TrajectoryPreviewMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Meter-space bowling physics & deterministic obstacle engine.
 * Units: meters, Y up, Z toward pins.
 * - Foul line: z = 0.0 m
 * - Alignment dots: z = 2.0 m
 * - Target arrows: z = 4.5 m
 * - Oil pattern: z < 12.0 m (0.15) -> ramps to 1.0 by z = 15.0 m
 * - Pin-deck camera cut: z = 16.0 m
 * - Head pin: z = 18.29 m, Pit: z = 19.5 m
 * - Lane width: 1.05 m (39 boards of 2.7 cm), Gutters: 0.23 m wide, 0.04 m deep
 * - Ball: r = 0.108 m, mass = 6.0 kg
 * - Pin: height = 0.38 m, mass = 1.2 / 1.5 / 1.7 kg, triangle spacing = 0.30 m
 */
object BowlingPhysicsEngine {

    const val FOUL_LINE_Z = 0f
    const val DOTS_Z = 2.0f
    const val ARROWS_Z = 4.5f
    const val OIL_END_Z = 12.0f
    const val DRY_START_Z = 15.0f
    const val PIN_DECK_CUT_Z = 16.0f
    const val HEAD_PIN_Z = 18.29f
    const val PIT_Z = 19.5f

    const val LANE_WIDTH = 1.05f
    const val LANE_HALF_WIDTH = LANE_WIDTH * 0.5f // 0.525 m
    const val BOARD_COUNT = 39
    const val BOARD_WIDTH = 0.027f
    const val GUTTER_WIDTH = 0.23f
    const val GUTTER_DEPTH = 0.04f
    const val GUTTER_CENTER_X = LANE_HALF_WIDTH + GUTTER_WIDTH * 0.5f // 0.64 m

    const val BALL_RADIUS = 0.108f
    const val BALL_MASS = 6.0f
    const val PIN_HEIGHT = 0.38f
    const val PIN_RADIUS = 0.060f
    const val PIN_SPACING = 0.30f
    const val DEFAULT_PIN_MASS = 1.5f

    const val BUMPER_RAIL_X = LANE_HALF_WIDTH - BALL_RADIUS // 0.417 m
    const val BUMPER_HEIGHT = 0.12f
    const val BUMPER_RESTITUTION = 0.35f
    const val BUMPER_SPEED_RETENTION = 0.96f // Lose 4% forward speed per hit

    const val MIN_SPEED_MPS = 4.0f
    const val MAX_SPEED_MPS = 9.0f
    const val HOOK_STRENGTH_NORMAL = 2.5f // m/s^2

    private const val GRAVITY = 9.81f
    private const val POCKET_OFFSET_X = 0.075f // Midpoint between head pin (0) and pin 2/3 (±0.15 m)
    private const val AIM_MAGNET_CAPTURE_M = 0.06f // 6 cm

    data class StepEvents(
        val newPinHits: Int = 0,
        val bumperBounce: Boolean = false,
        val obstacleHit: Boolean = false,
        val boostTriggered: Boolean = false,
        val droppedInGutter: Boolean = false,
        val rollFinished: Boolean = false
    )

    data class StepResult(
        val ball: BallState,
        val pins: List<PinState>,
        val obstacles: List<LaneObstacle> = emptyList(),
        val events: StepEvents
    )

    fun oilFactor(z: Float): Float {
        return when {
            z < OIL_END_Z -> 0.15f
            z >= DRY_START_Z -> 1.0f
            else -> {
                val t = (z - OIL_END_Z) / (DRY_START_Z - OIL_END_Z)
                0.15f + 0.85f * t
            }
        }
    }

    fun createFreshPinRack(preset: SpareDrillPreset = SpareDrillPreset.FULL_RACK): List<PinState> {
        val rowDz = PIN_SPACING * (sqrt(3.0).toFloat() * 0.5f) // ~0.2598 m
        val halfCol = PIN_SPACING * 0.5f // 0.15 m
        val allPins = listOf(
            PinState(number = 1, x = 0f, z = HEAD_PIN_Z),
            PinState(number = 2, x = -halfCol, z = HEAD_PIN_Z + rowDz),
            PinState(number = 3, x = halfCol, z = HEAD_PIN_Z + rowDz),
            PinState(number = 4, x = -PIN_SPACING, z = HEAD_PIN_Z + rowDz * 2f),
            PinState(number = 5, x = 0f, z = HEAD_PIN_Z + rowDz * 2f),
            PinState(number = 6, x = PIN_SPACING, z = HEAD_PIN_Z + rowDz * 2f),
            PinState(number = 7, x = -PIN_SPACING * 1.5f, z = HEAD_PIN_Z + rowDz * 3f),
            PinState(number = 8, x = -halfCol, z = HEAD_PIN_Z + rowDz * 3f),
            PinState(number = 9, x = halfCol, z = HEAD_PIN_Z + rowDz * 3f),
            PinState(number = 10, x = PIN_SPACING * 1.5f, z = HEAD_PIN_Z + rowDz * 3f)
        )
        return allPins.map { pin ->
            if (pin.number in preset.standingPinNumbers) {
                pin
            } else {
                pin.copy(isStanding = false, wasAlreadyDown = true, fallProgress = 1f)
            }
        }
    }

    fun preparePinsForSecondBall(previousPins: List<PinState>): List<PinState> {
        return previousPins.map { pin ->
            if (pin.isStanding) {
                pin.copy(vx = 0f, vz = 0f, wobblePhase = 0f)
            } else {
                pin.copy(wasAlreadyDown = true, vx = 0f, vz = 0f, fallProgress = 1f)
            }
        }
    }

    /**
     * Evaluates all obstacles as deterministic functions of elapsed time t (seconds).
     */
    fun stepObstacles(
        obstacles: List<LaneObstacle>,
        elapsedSec: Float,
        dt: Float
    ): List<LaneObstacle> {
        if (obstacles.isEmpty()) return emptyList()
        return obstacles.map { obs ->
            val nextFlash = (obs.hitFlash - dt * 3.2f).coerceAtLeast(0f)
            when (obs.type) {
                ObstacleType.SLIDER -> {
                    val period = obs.periodSec.coerceAtLeast(0.5f)
                    val omega = (2.0 * PI / period).toFloat()
                    val nextX = (obs.baseX + obs.amplitude * sin(omega * elapsedSec + obs.phaseOffset))
                        .coerceIn(-LANE_HALF_WIDTH + obs.halfWidth, LANE_HALF_WIDTH - obs.halfWidth)
                    obs.copy(x = nextX, hitFlash = nextFlash)
                }
                ObstacleType.GATE_PAIR -> {
                    val period = obs.periodSec.coerceAtLeast(0.8f)
                    val phaseCycles = (obs.phaseOffset / (2.0 * PI)).toFloat()
                    var u = ((elapsedSec / period) + phaseCycles) % 1f
                    if (u < 0f) u += 1f
                    // Open for at least 45% of cycle (>= 40% spec), smooth transition, closed for 15%
                    val openFrac = when {
                        u < 0.45f -> 1f
                        u < 0.65f -> 1f - ((u - 0.45f) / 0.20f)
                        u < 0.80f -> 0f
                        else -> (u - 0.80f) / 0.20f
                    }
                    val minGap = 0.05f
                    val currentGap = minGap + (obs.gapWidth - minGap) * openFrac
                    obs.copy(currentOpenGap = currentGap, hitFlash = nextFlash)
                }
                ObstacleType.SPINNER -> {
                    val initialDeg = Math.toDegrees(obs.phaseOffset.toDouble()).toFloat()
                    val nextAngle = (initialDeg + obs.speedDegPerSec * elapsedSec) % 360f
                    obs.copy(angleDeg = nextAngle, hitFlash = nextFlash)
                }
                else -> obs.copy(hitFlash = nextFlash)
            }
        }
    }

    /**
     * Aim magnet: simulates predicted path to the head pin (z = 18.29 m).
     * If it crosses either pocket (x = ±0.075 m) within 6 cm, nudges launchAngleRad toward it,
     * capped at maxCorrectionDeg (Easy 2.0°, Normal 0.8°, Hard 0°).
     */
    fun applyAimMagnet(
        impulse: ThrowImpulse,
        maxCorrectionDeg: Float,
        bumpersEnabled: Boolean,
        standingPins: List<PinState> = emptyList()
    ): ThrowImpulse {
        if (maxCorrectionDeg <= 0.001f) return impulse

        val predictedXAtPins = simulatePathXAtZ(
            startX = impulse.aimOffsetMeters,
            launchAngleRad = impulse.launchAngleRad,
            speedMps = impulse.speedMps.coerceIn(MIN_SPEED_MPS, MAX_SPEED_MPS),
            spin = impulse.spinNormalized.coerceIn(-1f, 1f),
            bumpersEnabled = bumpersEnabled,
            targetZ = HEAD_PIN_Z
        )

        // Check standard strike pockets when head pin is standing, else nearest standing pin
        val headPinStanding = standingPins.isEmpty() || standingPins.any { it.number == 1 && it.isStanding }
        val candidateTargets = if (headPinStanding) {
            listOf(-POCKET_OFFSET_X, POCKET_OFFSET_X)
        } else {
            standingPins.filter { it.isStanding }.map { it.x }.ifEmpty { listOf(0f) }
        }

        val nearestTarget = candidateTargets.minByOrNull { abs(it - predictedXAtPins) } ?: return impulse
        val errorM = nearestTarget - predictedXAtPins
        if (abs(errorM) > AIM_MAGNET_CAPTURE_M) return impulse

        val neededAngleRad = atan2(errorM.toDouble(), HEAD_PIN_Z.toDouble()).toFloat()
        val maxRad = Math.toRadians(maxCorrectionDeg.toDouble()).toFloat()
        val clampedNudge = neededAngleRad.coerceIn(-maxRad, maxRad)
        return impulse.copy(
            launchAngleRad = (impulse.launchAngleRad + clampedNudge).coerceIn(-0.18f, 0.18f)
        )
    }

    private fun simulatePathXAtZ(
        startX: Float,
        launchAngleRad: Float,
        speedMps: Float,
        spin: Float,
        bumpersEnabled: Boolean,
        targetZ: Float
    ): Float {
        var x = startX.coerceIn(-BUMPER_RAIL_X, BUMPER_RAIL_X)
        var z = 0f
        var vx = sin(launchAngleRad) * speedMps
        var vz = (cos(launchAngleRad) * speedMps).coerceAtLeast(MIN_SPEED_MPS)
        var s = spin
        val dt = 1f / 60f
        var steps = 0
        while (z < targetZ && steps < 420) {
            vx += s * HOOK_STRENGTH_NORMAL * oilFactor(z) * dt
            x += vx * dt
            z += vz * dt
            if (bumpersEnabled && abs(x) > BUMPER_RAIL_X) {
                val side = if (x > 0f) 1f else -1f
                x = side * BUMPER_RAIL_X
                vx = -vx * BUMPER_RESTITUTION
                vz = (vz * BUMPER_SPEED_RETENTION).coerceAtLeast(MIN_SPEED_MPS * 0.7f)
                s = 0f
            } else if (!bumpersEnabled && abs(x) > LANE_HALF_WIDTH) {
                return if (x > 0f) GUTTER_CENTER_X else -GUTTER_CENTER_X
            }
            steps++
        }
        return x
    }

    fun launchBall(
        impulse: ThrowImpulse,
        aimMagnetMaxDeg: Float = 0f,
        bumpersEnabled: Boolean = false,
        standingPins: List<PinState> = emptyList()
    ): BallState {
        val adjusted = applyAimMagnet(impulse, aimMagnetMaxDeg, bumpersEnabled, standingPins)
        val clampedSpeed = adjusted.speedMps.coerceIn(MIN_SPEED_MPS, MAX_SPEED_MPS)
        val vx = sin(adjusted.launchAngleRad) * clampedSpeed
        val vz = (cos(adjusted.launchAngleRad) * clampedSpeed).coerceAtLeast(MIN_SPEED_MPS * 0.92f)
        val startX = adjusted.aimOffsetMeters.coerceIn(-BUMPER_RAIL_X, BUMPER_RAIL_X)
        return BallState(
            x = startX,
            y = BALL_RADIUS,
            z = FOUL_LINE_Z,
            vx = vx,
            vy = 0f,
            vz = vz,
            spin = adjusted.spinNormalized.coerceIn(-1f, 1f),
            rollAngleDeg = 0f,
            isRolling = true,
            inGutter = false,
            bumperFlashSide = 0,
            boostedObstacleIds = emptySet(),
            trail = listOf(startX to FOUL_LINE_Z)
        )
    }

    fun predictTrajectoryPoints(
        aimOffsetMeters: Float,
        spinNormalized: Float,
        bumpersEnabled: Boolean,
        previewMode: TrajectoryPreviewMode = TrajectoryPreviewMode.FULL,
        previewSpeedMps: Float = 6.5f
    ): List<Pair<Float, Float>> {
        if (previewMode == TrajectoryPreviewMode.NONE) return emptyList()
        val maxZ = when (previewMode) {
            TrajectoryPreviewMode.FULL -> HEAD_PIN_Z
            TrajectoryPreviewMode.SHORT_3M -> 3.0f
            TrajectoryPreviewMode.NONE -> return emptyList()
        }
        val points = ArrayList<Pair<Float, Float>>(48)
        var x = aimOffsetMeters.coerceIn(-BUMPER_RAIL_X, BUMPER_RAIL_X)
        var z = 0f
        var vx = 0f
        var vz = previewSpeedMps.coerceIn(MIN_SPEED_MPS, MAX_SPEED_MPS)
        var spin = spinNormalized.coerceIn(-1f, 1f)
        val dt = 0.045f

        var iter = 0
        while (z <= maxZ && iter < 90) {
            points.add(x to z)
            vx += spin * HOOK_STRENGTH_NORMAL * oilFactor(z) * dt
            x += vx * dt
            z += vz * dt
            if (bumpersEnabled && abs(x) > BUMPER_RAIL_X) {
                val side = if (x > 0f) 1f else -1f
                x = side * BUMPER_RAIL_X
                vx = -vx * BUMPER_RESTITUTION
                vz *= BUMPER_SPEED_RETENTION
                spin = 0f
            } else if (!bumpersEnabled && abs(x) > LANE_HALF_WIDTH) {
                val gutterX = if (x > 0f) GUTTER_CENTER_X else -GUTTER_CENTER_X
                points.add(gutterX to z)
                break
            }
            iter++
        }
        return points
    }

    fun step(
        ball: BallState,
        pins: List<PinState>,
        bumpersEnabled: Boolean,
        dt: Float,
        settleTimerSec: Float,
        obstacles: List<LaneObstacle> = emptyList(),
        pinMassKg: Float = DEFAULT_PIN_MASS,
        elapsedSec: Float = 0f
    ): StepResult {
        var bx = ball.x
        var by = ball.y
        var bz = ball.z
        var bvx = ball.vx
        var bvy = ball.vy
        var bvz = ball.vz
        var bSpin = ball.spin
        var inGutter = ball.inGutter
        var bumperFlash = 0
        var bumperBounce = false
        var obstacleHit = false
        var boostTriggered = false
        var droppedInGutter = false
        var newPinHits = 0
        var boostedIds = ball.boostedObstacleIds

        val steppedObstacles = stepObstacles(obstacles, elapsedSec, dt).toMutableList()

        if (ball.isRolling && bz < PIT_Z) {
            if (!inGutter) {
                // Custom hook model: lateralAccel = spin * hookStrength * oilFactor(z)
                val latAccel = bSpin * HOOK_STRENGTH_NORMAL * oilFactor(bz)
                bvx += latAccel * dt
                // Subtle rolling resistance on wood/oil
                bvz *= (1f - 0.015f * dt)

                // Check Conveyor strips & Boost pads (continuous zones)
                for (i in steppedObstacles.indices) {
                    val obs = steppedObstacles[i]
                    if (obs.type == ObstacleType.CONVEYOR) {
                        if (abs(bx - obs.x) <= obs.halfWidth && abs(bz - obs.z) <= obs.halfDepth) {
                            // Adds ±1.2 m/s lateral velocity smoothly while inside conveyor strip
                            bx += obs.lateralVel * dt
                            bvx += obs.lateralVel * 1.35f * dt
                            steppedObstacles[i] = obs.copy(hitFlash = 0.55f)
                        }
                    } else if (obs.type == ObstacleType.BOOST_PAD) {
                        if (obs.id !in boostedIds && abs(bx - obs.x) <= obs.halfWidth && abs(bz - obs.z) <= obs.halfDepth) {
                            // +20% speed (amplifies lateral error too, risking gutter if poorly aimed!)
                            bvx *= obs.boostFactor
                            bvz = (bvz * obs.boostFactor).coerceAtMost(MAX_SPEED_MPS * 1.25f)
                            boostedIds = boostedIds + obs.id
                            boostTriggered = true
                            steppedObstacles[i] = obs.copy(hitFlash = 1f)
                        }
                    }
                }

                // Integrate XZ
                bx += bvx * dt
                bz += bvz * dt

                // Solid obstacle collisions (Block, Slider, Gate Pair, Spinner, Post)
                for (i in steppedObstacles.indices) {
                    val obs = steppedObstacles[i]
                    when (obs.type) {
                        ObstacleType.BLOCK, ObstacleType.SLIDER -> {
                            val hit = collideBallWithBox(
                                bx = bx, bz = bz, bvx = bvx, bvz = bvz,
                                boxCenterX = obs.x, boxCenterZ = obs.z,
                                halfW = obs.halfWidth, halfD = obs.halfDepth,
                                restitution = 0.5f
                            )
                            if (hit != null) {
                                bx = hit.x
                                bz = hit.z
                                bvx = hit.vx
                                bvz = hit.vz
                                bSpin *= 0.4f
                                obstacleHit = true
                                steppedObstacles[i] = obs.copy(hitFlash = 1f)
                            }
                        }
                        ObstacleType.GATE_PAIR -> {
                            val halfGap = obs.currentOpenGap * 0.5f
                            val panelWidth = (LANE_HALF_WIDTH - halfGap).coerceAtLeast(0.02f)
                            val leftCenterX = -halfGap - panelWidth * 0.5f
                            val rightCenterX = halfGap + panelWidth * 0.5f
                            val hitLeft = collideBallWithBox(
                                bx, bz, bvx, bvz,
                                leftCenterX, obs.z, panelWidth * 0.5f, obs.halfDepth,
                                restitution = 0.5f
                            )
                            val hitRight = if (hitLeft == null) {
                                collideBallWithBox(
                                    bx, bz, bvx, bvz,
                                    rightCenterX, obs.z, panelWidth * 0.5f, obs.halfDepth,
                                    restitution = 0.5f
                                )
                            } else null
                            val hit = hitLeft ?: hitRight
                            if (hit != null) {
                                bx = hit.x
                                bz = hit.z
                                bvx = hit.vx
                                bvz = hit.vz
                                bSpin *= 0.35f
                                obstacleHit = true
                                steppedObstacles[i] = obs.copy(hitFlash = 1f)
                            }
                        }
                        ObstacleType.POST -> {
                            val dx = bx - obs.x
                            val dz = bz - obs.z
                            val dist = hypot(dx.toDouble(), dz.toDouble()).toFloat()
                            val minDist = BALL_RADIUS + obs.radius
                            if (dist < minDist && dist > 0.0001f) {
                                val nx = dx / dist
                                val nz = dz / dist
                                bx = obs.x + nx * (minDist + 0.003f)
                                bz = obs.z + nz * (minDist + 0.003f)
                                val vn = bvx * nx + bvz * nz
                                if (vn < 0f) {
                                    // Pinball bumper style elastic bounce
                                    val impulse = -(1f + 0.85f) * vn
                                    bvx += nx * (impulse + 0.75f)
                                    bvz = (bvz + nz * impulse).coerceAtLeast(MIN_SPEED_MPS * 0.45f)
                                }
                                bSpin *= 0.5f
                                obstacleHit = true
                                steppedObstacles[i] = obs.copy(hitFlash = 1f)
                            }
                        }
                        ObstacleType.SPINNER -> {
                            val rad = Math.toRadians(obs.angleDeg.toDouble()).toFloat()
                            val cosA = cos(rad)
                            val sinA = sin(rad)
                            // Transform ball position into paddle local frame
                            val relX = bx - obs.x
                            val relZ = bz - obs.z
                            val localX = relX * cosA + relZ * sinA
                            val localZ = -relX * sinA + relZ * cosA
                            val clampedX = localX.coerceIn(-obs.halfWidth, obs.halfWidth)
                            val clampedZ = localZ.coerceIn(-obs.halfDepth, obs.halfDepth)
                            val dLocalX = localX - clampedX
                            val dLocalZ = localZ - clampedZ
                            val dist = hypot(dLocalX.toDouble(), dLocalZ.toDouble()).toFloat()
                            if (dist < BALL_RADIUS) {
                                val (nLocalX, nLocalZ) = if (dist > 0.0001f) {
                                    (dLocalX / dist) to (dLocalZ / dist)
                                } else {
                                    0f to (if (localZ >= 0f) 1f else -1f)
                                }
                                // Push out in world frame
                                val worldNx = nLocalX * cosA - nLocalZ * sinA
                                val worldNz = nLocalX * sinA + nLocalZ * cosA
                                val penetration = BALL_RADIUS - dist + 0.004f
                                bx += worldNx * penetration
                                bz += worldNz * penetration
                                // Deflect by contact angle + paddle rotational sweep velocity
                                val omegaRad = Math.toRadians(obs.speedDegPerSec.toDouble()).toFloat()
                                val paddleVx = -omegaRad * relZ
                                val paddleVz = omegaRad * relX
                                val relVx = bvx - paddleVx
                                val relVz = bvz - paddleVz
                                val vn = relVx * worldNx + relVz * worldNz
                                if (vn < 0f) {
                                    val j = -(1f + 0.65f) * vn
                                    bvx += worldNx * j + paddleVx * 0.55f
                                    bvz = (bvz + worldNz * j + paddleVz * 0.35f).coerceAtLeast(MIN_SPEED_MPS * 0.4f)
                                }
                                bSpin = (bSpin + (omegaRad * 0.18f)).coerceIn(-1f, 1f)
                                obstacleHit = true
                                steppedObstacles[i] = obs.copy(hitFlash = 1f)
                            }
                        }
                        else -> {}
                    }
                }

                // Bumpers vs Gutter drop physics
                if (bumpersEnabled) {
                    if (abs(bx) > BUMPER_RAIL_X) {
                        val side = if (bx > 0f) 1 else -1
                        bx = side * BUMPER_RAIL_X
                        bvx = -bvx * BUMPER_RESTITUTION
                        bvz = (bvz * BUMPER_SPEED_RETENTION).coerceAtLeast(MIN_SPEED_MPS * 0.5f)
                        bSpin = 0f // Cap spin at 0 on bumper hit
                        bumperFlash = side
                        bumperBounce = true
                    }
                    by = BALL_RADIUS
                    bvy = 0f
                } else {
                    if (abs(bx) > LANE_HALF_WIDTH) {
                        // Ball passes lane edge -> drops under gravity into the 0.04 m deep gutter
                        bvy -= GRAVITY * dt
                        by += bvy * dt
                        if (by < 0.05f || abs(bx) > LANE_HALF_WIDTH + BALL_RADIUS * 0.65f) {
                            inGutter = true
                            droppedInGutter = true
                            val side = if (bx > 0f) 1f else -1f
                            bx = side * GUTTER_CENTER_X
                            by = BALL_RADIUS - GUTTER_DEPTH
                            bvx = 0f
                            bvy = 0f
                            bSpin = 0f
                        }
                    } else {
                        by = BALL_RADIUS
                        bvy = 0f
                    }
                }
            } else {
                // Locked in gutter, sliding straight to pit
                val targetGutterX = if (bx < 0f) -GUTTER_CENTER_X else GUTTER_CENTER_X
                bx += (targetGutterX - bx) * 0.35f
                by = BALL_RADIUS - GUTTER_DEPTH
                bvx = 0f
                bSpin = 0f
                bz += bvz * dt
            }
        }

        // Rigid-body style Ball -> Pin & Pin -> Pin collisions with real mass ratio (6.0 kg ball vs 1.2/1.5/1.7 kg pins)
        val mutablePins = pins.toMutableList()
        val massRatio = BALL_MASS / pinMassKg.coerceIn(0.8f, 2.5f)
        // Impulse factor scaled by mass ratio (lighter pins scatter further, heavier 1.7 kg pins resist glancing blows)
        val ballToPinFactor = (2f * BALL_MASS) / (BALL_MASS + pinMassKg)
        val pinToBallRecoil = pinMassKg / (BALL_MASS + pinMassKg)

        if (ball.isRolling && !inGutter && bz >= HEAD_PIN_Z - 0.35f && bz <= PIT_Z + 0.1f) {
            val contactDist = BALL_RADIUS + PIN_RADIUS
            val contactDistSq = contactDist * contactDist
            for (i in mutablePins.indices) {
                val p = mutablePins[i]
                if (p.wasAlreadyDown) continue

                val dx = p.x - bx
                val dz = p.z - bz
                val distSq = dx * dx + dz * dz
                if (distSq < contactDistSq * 1.12f) {
                    val dist = sqrt(distSq.toDouble()).toFloat().coerceAtLeast(0.01f)
                    val nx = dx / dist
                    val nz = dz / dist

                    val relVx = bvx - p.vx
                    val relVz = bvz - p.vz
                    val impactSpeed = (relVx * nx + relVz * nz).coerceAtLeast(bvz * 0.42f)

                    // Heavier pins need stronger impact to cleanly topple on thin grazes
                    val scatterMag = impactSpeed * ballToPinFactor * (0.72f + (massRatio * 0.055f))
                    val scatterVx = (nx * scatterMag * 1.18f + bvx * 0.35f + bSpin * 0.45f).coerceIn(-6.5f, 6.5f)
                    val scatterVz = (nz * scatterMag * 0.95f + bvz * 0.25f).coerceIn(0.4f, 6.2f)

                    if (p.isStanding) {
                        newPinHits++
                    }

                    val fallDir = atan2(scatterVx.toDouble(), scatterVz.toDouble()).toFloat() * (180f / PI.toFloat())
                    mutablePins[i] = p.copy(
                        isStanding = false,
                        vx = p.vx + scatterVx,
                        vz = p.vz + scatterVz,
                        fallAngleDeg = fallDir.coerceIn(-88f, 88f),
                        fallProgress = maxOf(p.fallProgress, 0.14f)
                    )

                    // Deflect ball according to pin mass
                    bvx -= nx * impactSpeed * pinToBallRecoil * 0.55f
                    bvz = (bvz - nz * impactSpeed * pinToBallRecoil * 0.35f).coerceAtLeast(MIN_SPEED_MPS * 0.4f)
                }
            }
        }

        // Pin -> Pin chain reaction collisions
        val pinContactDist = PIN_RADIUS * 2.45f // Accounts for tilted/tumbling pin sweep radius
        val pinContactDistSq = pinContactDist * pinContactDist
        val massTransferScale = (DEFAULT_PIN_MASS / pinMassKg).coerceIn(0.76f, 1.32f)

        for (i in mutablePins.indices) {
            val a = mutablePins[i]
            if (a.wasAlreadyDown) continue
            val aSpeed = hypot(a.vx.toDouble(), a.vz.toDouble()).toFloat()
            if (a.isStanding || aSpeed < 0.75f) continue

            for (j in mutablePins.indices) {
                if (i == j) continue
                val b = mutablePins[j]
                if (b.wasAlreadyDown) continue

                val dx = b.x - a.x
                val dz = b.z - a.z
                val distSq = dx * dx + dz * dz
                if (distSq < pinContactDistSq) {
                    val dist = sqrt(distSq.toDouble()).toFloat().coerceAtLeast(0.01f)
                    val nx = dx / dist
                    val nz = dz / dist

                    val transfer = aSpeed * 0.72f * massTransferScale
                    if (transfer < 0.65f && b.isStanding) continue // Heavy pin resists tiny tap

                    val newVx = (b.vx + nx * transfer + a.vx * 0.25f).coerceIn(-5.5f, 5.5f)
                    val newVz = (b.vz + nz * transfer + a.vz * 0.25f).coerceIn(-1.2f, 5.5f)

                    if (b.isStanding) {
                        newPinHits++
                    }

                    val fallDir = atan2(newVx.toDouble(), (newVz + 0.3f).toDouble()).toFloat() * (180f / PI.toFloat())
                    mutablePins[j] = b.copy(
                        isStanding = false,
                        vx = newVx,
                        vz = newVz,
                        fallAngleDeg = fallDir.coerceIn(-88f, 88f),
                        fallProgress = maxOf(b.fallProgress, 0.12f)
                    )
                    mutablePins[i] = a.copy(vx = a.vx * 0.68f, vz = a.vz * 0.72f)
                }
            }
        }

        // Integrate falling pins
        var anyPinMoving = false
        for (i in mutablePins.indices) {
            val p = mutablePins[i]
            if (p.wasAlreadyDown || p.isStanding) continue

            val nextX = (p.x + p.vx * dt).coerceIn(-0.85f, 0.85f)
            val nextZ = (p.z + p.vz * dt).coerceIn(HEAD_PIN_Z - 0.6f, PIT_Z + 0.25f)
            val nextVx = p.vx * (1f - 2.3f * dt)
            val nextVz = p.vz * (1f - 2.3f * dt)
            val nextFall = (p.fallProgress + dt * 3.0f).coerceAtMost(1f)

            if (nextFall < 0.98f || abs(nextVx) > 0.22f || abs(nextVz) > 0.22f) {
                anyPinMoving = true
            }

            mutablePins[i] = p.copy(
                x = nextX,
                z = nextZ,
                vx = nextVx,
                vz = nextVz,
                fallProgress = nextFall
            )
        }

        // Keep full path trail in meters for ghost line & visual ribbon
        val updatedTrail = if (ball.isRolling && bz <= HEAD_PIN_Z + 0.8f) {
            val last = ball.trail.lastOrNull()
            if (last == null || abs(bz - last.second) >= 0.35f) {
                (ball.trail + (bx to bz)).takeLast(64)
            } else {
                ball.trail
            }
        } else {
            ball.trail
        }

        val rollDegStep = ((bvz * dt) / BALL_RADIUS) * (180f / PI.toFloat())
        val nextBall = ball.copy(
            x = bx,
            y = by,
            z = bz,
            vx = bvx,
            vy = bvy,
            vz = bvz,
            spin = bSpin,
            rollAngleDeg = (ball.rollAngleDeg + rollDegStep) % 360f,
            isRolling = ball.isRolling && bz < PIT_Z,
            inGutter = inGutter,
            bumperFlashSide = bumperFlash,
            boostedObstacleIds = boostedIds,
            trail = updatedTrail
        )

        val ballReachedPit = bz >= PIT_Z - 0.1f
        val rollFinished = ballReachedPit && (!anyPinMoving || settleTimerSec >= 1.1f)

        return StepResult(
            ball = nextBall,
            pins = mutablePins,
            obstacles = steppedObstacles,
            events = StepEvents(
                newPinHits = newPinHits,
                bumperBounce = bumperBounce,
                obstacleHit = obstacleHit,
                boostTriggered = boostTriggered,
                droppedInGutter = droppedInGutter,
                rollFinished = rollFinished
            )
        )
    }

    private data class BoxHitResult(val x: Float, val z: Float, val vx: Float, val vz: Float)

    private fun collideBallWithBox(
        bx: Float,
        bz: Float,
        bvx: Float,
        bvz: Float,
        boxCenterX: Float,
        boxCenterZ: Float,
        halfW: Float,
        halfD: Float,
        restitution: Float
    ): BoxHitResult? {
        val closestX = bx.coerceIn(boxCenterX - halfW, boxCenterX + halfW)
        val closestZ = bz.coerceIn(boxCenterZ - halfD, boxCenterZ + halfD)
        val dx = bx - closestX
        val dz = bz - closestZ
        val distSq = dx * dx + dz * dz
        if (distSq >= BALL_RADIUS * BALL_RADIUS) return null

        val dist = sqrt(distSq.toDouble()).toFloat()
        val (nx, nz, overlap) = if (dist > 0.0001f) {
            Triple(dx / dist, dz / dist, BALL_RADIUS - dist)
        } else {
            val ox = (halfW + BALL_RADIUS) - abs(bx - boxCenterX)
            val oz = (halfD + BALL_RADIUS) - abs(bz - boxCenterZ)
            if (ox < oz) {
                Triple(if (bx >= boxCenterX) 1f else -1f, 0f, ox)
            } else {
                Triple(0f, if (bz >= boxCenterZ) 1f else -1f, oz)
            }
        }

        val outX = bx + nx * (overlap + 0.004f)
        val outZ = bz + nz * (overlap + 0.004f)
        val vn = bvx * nx + bvz * nz
        var outVx = bvx
        var outVz = bvz
        if (vn < 0f) {
            val j = -(1f + restitution) * vn
            outVx += nx * j
            outVz += nz * j
        }
        // Prevent ball from getting completely stuck moving backward on head-on block hit
        if (outVz < MIN_SPEED_MPS * 0.35f) {
            val nudgeSign = if (bx >= boxCenterX) 1f else -1f
            outVx += nudgeSign * 0.9f
            outVz = min(bvz * 0.65f, MIN_SPEED_MPS * 0.55f).coerceAtLeast(MIN_SPEED_MPS * 0.45f)
        }
        return BoxHitResult(outX, outZ, outVx, outVz)
    }
}
