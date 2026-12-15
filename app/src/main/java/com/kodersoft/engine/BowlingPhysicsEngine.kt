package com.kodersoft.engine

import com.kodersoft.model.BallState
import com.kodersoft.model.PinState
import com.kodersoft.model.ThrowImpulse
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin

object BowlingPhysicsEngine {

    private const val BALL_RADIUS_X = 0.145f
    private const val BALL_RADIUS_Z = 0.036f
    private const val PIN_RADIUS_X = 0.068f
    private const val PIN_RADIUS_Z = 0.017f
    private const val BUMPER_WALL_X = 0.85f
    private const val GUTTER_EDGE_X = 0.94f
    private const val GUTTER_CHANNEL_X = 1.08f

    data class StepEvents(
        val newPinHits: Int = 0,
        val bumperBounce: Boolean = false,
        val droppedInGutter: Boolean = false,
        val rollFinished: Boolean = false
    )

    data class StepResult(
        val ball: BallState,
        val pins: List<PinState>,
        val events: StepEvents
    )

    fun createFreshPinRack(): List<PinState> {
        val rowZ = floatArrayOf(0.775f, 0.822f, 0.869f, 0.916f)
        val colSpacing = 0.205f
        return listOf(
            PinState(number = 1, x = 0f, z = rowZ[0]),
            PinState(number = 2, x = -colSpacing * 0.5f, z = rowZ[1]),
            PinState(number = 3, x = colSpacing * 0.5f, z = rowZ[1]),
            PinState(number = 4, x = -colSpacing, z = rowZ[2]),
            PinState(number = 5, x = 0f, z = rowZ[2]),
            PinState(number = 6, x = colSpacing, z = rowZ[2]),
            PinState(number = 7, x = -colSpacing * 1.5f, z = rowZ[3]),
            PinState(number = 8, x = -colSpacing * 0.5f, z = rowZ[3]),
            PinState(number = 9, x = colSpacing * 0.5f, z = rowZ[3]),
            PinState(number = 10, x = colSpacing * 1.5f, z = rowZ[3])
        )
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

    fun launchBall(impulse: ThrowImpulse): BallState {
        val vz = (0.50f + (impulse.speedMph - 9.5f) * 0.052f).coerceIn(0.52f, 1.18f)
        val vx = (sin(impulse.launchAngleRad) * vz * 1.85f).coerceIn(-0.9f, 0.9f)
        return BallState(
            x = impulse.aimOffset.coerceIn(-0.80f, 0.80f),
            z = 0.02f,
            vx = vx,
            vz = vz,
            spin = impulse.spinNormalized.coerceIn(-1f, 1f),
            rollAngleDeg = 0f,
            isRolling = true,
            inGutter = false,
            bumperFlashSide = 0,
            trail = listOf(impulse.aimOffset.coerceIn(-0.80f, 0.80f) to 0.02f)
        )
    }

    fun predictTrajectoryPoints(
        aimOffset: Float,
        spinNormalized: Float,
        bumpersEnabled: Boolean,
        steps: Int = 22
    ): List<Pair<Float, Float>> {
        val points = ArrayList<Pair<Float, Float>>(steps)
        var x = aimOffset.coerceIn(-0.80f, 0.80f)
        var z = 0.03f
        var vx = 0f
        val vz = 0.82f
        val dt = 0.042f

        for (i in 0 until steps) {
            points.add(x to z)
            val oilGrip = if (z < 0.56f) 0.25f else 1.25f
            vx += spinNormalized * 0.72f * oilGrip * dt
            x += vx * dt
            z += vz * dt
            if (bumpersEnabled && abs(x) > BUMPER_WALL_X) {
                x = if (x > 0f) BUMPER_WALL_X else -BUMPER_WALL_X
                vx = -vx * 0.76f
            } else if (!bumpersEnabled) {
                x = x.coerceIn(-GUTTER_CHANNEL_X, GUTTER_CHANNEL_X)
            }
            if (z >= 0.80f) break
        }
        return points
    }

    fun step(
        ball: BallState,
        pins: List<PinState>,
        bumpersEnabled: Boolean,
        dt: Float,
        settleTimerSec: Float
    ): StepResult {
        var bx = ball.x
        var bz = ball.z
        var bvx = ball.vx
        var bvz = ball.vz
        var bSpin = ball.spin
        var inGutter = ball.inGutter
        var bumperFlash = 0
        var bumperBounce = false
        var droppedInGutter = false
        var newPinHits = 0

        if (ball.isRolling && bz < 1.07f) {
            if (!inGutter) {
                val gripFactor = when {
                    bz < 0.45f -> 0.22f
                    bz < 0.65f -> 0.65f
                    else -> 1.38f
                }
                bvx += bSpin * 0.78f * gripFactor * dt
                bvz *= (1f - 0.055f * dt)
            } else {
                val targetGutterX = if (bx < 0f) -GUTTER_CHANNEL_X else GUTTER_CHANNEL_X
                bx += (targetGutterX - bx) * 0.28f
                bvx = 0f
                bSpin = 0f
            }

            bx += bvx * dt
            bz += bvz * dt

            if (!inGutter) {
                if (bumpersEnabled && abs(bx) > BUMPER_WALL_X) {
                    val side = if (bx > 0f) 1 else -1
                    bx = side * BUMPER_WALL_X
                    bvx = -bvx * 0.78f - side * 0.14f
                    bSpin *= 0.65f
                    bumperFlash = side
                    bumperBounce = true
                } else if (!bumpersEnabled && abs(bx) > GUTTER_EDGE_X) {
                    inGutter = true
                    bvx = 0f
                    droppedInGutter = true
                }
            }
        }

        val mutablePins = pins.toMutableList()

        if (ball.isRolling && !inGutter && bz in 0.70f..1.02f) {
            for (i in mutablePins.indices) {
                val p = mutablePins[i]
                if (p.wasAlreadyDown) continue

                val dx = (p.x - bx) / (BALL_RADIUS_X + PIN_RADIUS_X)
                val dz = (p.z - bz) / (BALL_RADIUS_Z + PIN_RADIUS_Z)
                val distSq = dx * dx + dz * dz

                if (distSq < 1.08f) {
                    val dist = hypot(dx.toDouble(), dz.toDouble()).toFloat().coerceAtLeast(0.05f)
                    val nx = dx / dist
                    val nz = dz / dist

                    val impactPower = (bvz * 1.45f + abs(bSpin) * 0.22f).coerceIn(0.75f, 1.95f)
                    val scatterVx = (nx * impactPower * 1.45f + bvx * 0.55f + bSpin * 0.18f).coerceIn(-2.8f, 2.8f)
                    val scatterVz = (nz * impactPower * 0.42f + bvz * 0.38f).coerceIn(0.14f, 0.95f)

                    if (p.isStanding) {
                        newPinHits++
                    }

                    val fallDir = atan2(scatterVx.toDouble(), scatterVz.toDouble()).toFloat() * (180f / PI.toFloat())
                    mutablePins[i] = p.copy(
                        isStanding = false,
                        vx = p.vx + scatterVx,
                        vz = p.vz + scatterVz,
                        fallAngleDeg = fallDir.coerceIn(-88f, 88f),
                        fallProgress = maxOf(p.fallProgress, 0.12f)
                    )

                    bvx -= nx * 0.045f
                    bvz *= 0.965f
                }
            }
        }

        for (i in mutablePins.indices) {
            val a = mutablePins[i]
            if (a.wasAlreadyDown) continue
            val aSpeed = hypot(a.vx.toDouble(), (a.vz * 3.8f).toDouble()).toFloat()
            if (a.isStanding || aSpeed < 0.22f) continue

            for (j in mutablePins.indices) {
                if (i == j) continue
                val b = mutablePins[j]
                if (b.wasAlreadyDown) continue

                val dx = (b.x - a.x) / (PIN_RADIUS_X * 2.45f)
                val dz = (b.z - a.z) / (PIN_RADIUS_Z * 2.45f)
                val distSq = dx * dx + dz * dz

                if (distSq < 1.15f) {
                    val dist = hypot(dx.toDouble(), dz.toDouble()).toFloat().coerceAtLeast(0.08f)
                    val nx = dx / dist
                    val nz = dz / dist

                    val transfer = (aSpeed * 0.78f).coerceIn(0.45f, 1.85f)
                    val newVx = b.vx + nx * transfer * 0.95f + a.vx * 0.35f
                    val newVz = b.vz + nz * transfer * 0.26f + a.vz * 0.35f

                    if (b.isStanding) {
                        newPinHits++
                    }

                    val fallDir = atan2(newVx.toDouble(), (newVz + 0.15f).toDouble()).toFloat() * (180f / PI.toFloat())
                    mutablePins[j] = b.copy(
                        isStanding = false,
                        vx = newVx.coerceIn(-2.5f, 2.5f),
                        vz = newVz.coerceIn(-0.2f, 0.85f),
                        fallAngleDeg = fallDir.coerceIn(-88f, 88f),
                        fallProgress = maxOf(b.fallProgress, 0.10f)
                    )
                    mutablePins[i] = a.copy(vx = a.vx * 0.72f, vz = a.vz * 0.78f)
                }
            }
        }

        var anyPinMoving = false
        for (i in mutablePins.indices) {
            val p = mutablePins[i]
            if (p.wasAlreadyDown || p.isStanding) continue

            val nextX = (p.x + p.vx * dt).coerceIn(-1.28f, 1.28f)
            val nextZ = (p.z + p.vz * dt).coerceIn(0.68f, 1.08f)
            val nextVx = p.vx * (1f - 2.4f * dt)
            val nextVz = p.vz * (1f - 2.4f * dt)
            val nextFall = (p.fallProgress + dt * 3.1f).coerceAtMost(1f)

            if (nextFall < 0.98f || abs(nextVx) > 0.08f || abs(nextVz) > 0.03f) {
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

        val updatedTrail = if (ball.isRolling && bz <= 0.98f) {
            (ball.trail + (bx to bz)).takeLast(24)
        } else {
            ball.trail
        }

        val nextBall = ball.copy(
            x = bx,
            z = bz,
            vx = bvx,
            vz = bvz,
            spin = bSpin,
            rollAngleDeg = (ball.rollAngleDeg + bvz * dt * 720f) % 360f,
            isRolling = ball.isRolling && bz < 1.07f,
            inGutter = inGutter,
            bumperFlashSide = bumperFlash,
            trail = updatedTrail
        )

        val ballReachedPit = bz >= 1.05f
        val rollFinished = ballReachedPit && (!anyPinMoving || settleTimerSec >= 1.15f)

        return StepResult(
            ball = nextBall,
            pins = mutablePins,
            events = StepEvents(
                newPinHits = newPinHits,
                bumperBounce = bumperBounce,
                droppedInGutter = droppedInGutter,
                rollFinished = rollFinished
            )
        )
    }
}
