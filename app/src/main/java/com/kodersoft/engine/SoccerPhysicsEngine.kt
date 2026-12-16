package com.kodersoft.engine

import com.kodersoft.model.DifficultyLevel
import com.kodersoft.model.GoalTargetZone
import com.kodersoft.model.GoalkeeperState
import com.kodersoft.model.SoccerBallState
import com.kodersoft.model.SoccerKickImpulse
import com.kodersoft.model.SoccerShotOutcome
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.random.Random

/**
 * 3D-projected penalty shootout physics engine.
 *
 * Coordinate convention:
 * - x in [-1.0, +1.0]: goal mouth posts (goalposts at x = -1.0 and x = +1.0)
 * - y in [0.0, 2.44]: height in meters (crossbar at y = 2.44m)
 * - z in [0.08, 1.04]: 0.08 = penalty spot, 0.94 = goal line, 1.04 = back of net
 */
object SoccerPhysicsEngine {

    const val SPOT_Z = 0.08f
    const val GOAL_LINE_Z = 0.94f
    const val NET_BACK_Z = 1.03f
    const val GOAL_HALF_WIDTH = 1.00f
    const val CROSSBAR_HEIGHT_M = 2.44f
    const val BALL_RADIUS_M = 0.11f
    const val POST_RADIUS = 0.055f

    private const val GRAVITY = 9.8f

    sealed class StepEvent {
        data object PostOrBarClang : StepEvent()
        data class TargetHit(val targetId: Int, val bonusPoints: Int) : StepEvent()
        data class ShotResolved(
            val outcome: SoccerShotOutcome,
            val impactX: Float,
            val impactY: Float,
            val hitTargetBonus: Boolean
        ) : StepEvent()
    }

    data class StepResult(
        val ball: SoccerBallState,
        val keeper: GoalkeeperState,
        val targets: List<GoalTargetZone>,
        val events: List<StepEvent>
    )

    data class LaunchSetup(
        val ball: SoccerBallState,
        val keeper: GoalkeeperState,
        val estimatedSpeedKph: Int
    )

    fun launchPenaltyKick(
        impulse: SoccerKickImpulse,
        difficulty: DifficultyLevel,
        isGoldenBall: Boolean,
        currentKeeper: GoalkeeperState
    ): LaunchSetup {
        val power = impulse.powerNorm.coerceIn(0.45f, 1.0f)
        val isPowerShot = power >= 0.82f

        // Flight time to goal line (~0.42s for thunderbolt power kick, ~0.78s for placed shot)
        val flightTime = (0.82f - power * 0.38f).coerceIn(0.40f, 0.84f)
        val targetX = (impulse.aimX * 1.06f).coerceIn(-1.32f, 1.32f)
        val targetY = (0.20f + impulse.loftNorm.coerceIn(0f, 1f) * 2.34f).coerceIn(0.14f, 2.75f)

        val dz = GOAL_LINE_Z - SPOT_Z
        val vz = dz / flightTime

        val curlAccel = impulse.curlSpin.coerceIn(-1f, 1f) * 1.45f * power
        // Compensate initial vx slightly so curl bends toward aim point while visibly curving
        val vx = ((targetX - 0f) - 0.35f * curlAccel * flightTime * flightTime) / flightTime
        val vy = (targetY - 0.11f + 0.5f * GRAVITY * flightTime * flightTime) / flightTime

        // Decide AI Goalkeeper dive plan based on difficulty
        val (keeperDir, keeperTargetX, keeperTargetY, reactionDelay) = planKeeperDive(
            predictedTargetX = targetX,
            predictedTargetY = targetY,
            difficulty = difficulty
        )

        val speedKph = (64 + (power * 58f).toInt()).coerceIn(62, 126)

        val ball = SoccerBallState(
            x = 0f,
            y = 0.11f,
            z = SPOT_Z,
            vx = vx,
            vy = vy,
            vz = vz,
            spinX = curlAccel,
            rollDeg = 0f,
            isInFlight = true,
            isPowerShot = isPowerShot,
            isGoldenBall = isGoldenBall,
            trail = listOf(Triple(0f, 0.11f, SPOT_Z))
        )

        val keeper = currentKeeper.copy(
            targetX = keeperTargetX,
            targetY = keeperTargetY,
            diveDirection = keeperDir,
            diveReachY = keeperTargetY,
            reactionRemainingSec = reactionDelay,
            hasCommittedDive = false,
            hasTouchedBall = false,
            diveProgress = 0f
        )

        return LaunchSetup(ball = ball, keeper = keeper, estimatedSpeedKph = speedKph)
    }

    private data class KeeperPlan(
        val dir: Int,
        val targetX: Float,
        val targetY: Float,
        val delaySec: Float
    )

    private fun planKeeperDive(
        predictedTargetX: Float,
        predictedTargetY: Float,
        difficulty: DifficultyLevel
    ): KeeperPlan {
        val readAccuracy = when (difficulty) {
            DifficultyLevel.EASY -> 0.38f
            DifficultyLevel.NORMAL -> 0.60f
            DifficultyLevel.HARD -> 0.80f
        }
        val readsCorrectly = Random.nextFloat() < readAccuracy
        val shotZone = when {
            predictedTargetX < -0.22f -> -1
            predictedTargetX > 0.22f -> 1
            else -> 0
        }
        val chosenDir = if (readsCorrectly) {
            shotZone
        } else {
            val options = listOf(-1, 0, 1).filter { it != shotZone }
            options.random()
        }

        val reach = when (difficulty) {
            DifficultyLevel.EASY -> 0.58f
            DifficultyLevel.NORMAL -> 0.72f
            DifficultyLevel.HARD -> 0.84f
        }
        val targetX = when (chosenDir) {
            -1 -> -reach
            1 -> reach
            else -> (Random.nextFloat() - 0.5f) * 0.20f
        }
        val targetY = if (readsCorrectly) {
            predictedTargetY.coerceIn(0.45f, 1.85f)
        } else {
            0.75f + Random.nextFloat() * 0.85f
        }
        val delay = when (difficulty) {
            DifficultyLevel.EASY -> 0.21f
            DifficultyLevel.NORMAL -> 0.12f
            DifficultyLevel.HARD -> 0.055f
        }
        return KeeperPlan(chosenDir, targetX, targetY, delay)
    }

    fun step(
        ball: SoccerBallState,
        keeper: GoalkeeperState,
        targets: List<GoalTargetZone>,
        difficulty: DifficultyLevel,
        isGoldenBall: Boolean,
        dtSec: Float
    ): StepResult {
        val dt = dtSec.coerceIn(0.001f, 0.035f)
        val events = mutableListOf<StepEvent>()

        // Update goalkeeper motion
        var nextKeeper = updateKeeper(keeper, ball.isInFlight, difficulty, dt)

        if (!ball.isInFlight) {
            return StepResult(ball, nextKeeper, targets, events)
        }

        var x = ball.x
        var y = ball.y
        var z = ball.z
        var vx = ball.vx
        var vy = ball.vy
        var vz = ball.vz

        vx += ball.spinX * dt
        vy -= GRAVITY * dt
        x += vx * dt
        y += vy * dt
        z += vz * dt

        if (y < 0.11f) {
            y = 0.11f
            vy = abs(vy) * 0.58f
        }

        val rollDeg = (ball.rollDeg + vz * dt * 620f) % 360f
        val updatedTrail = (ball.trail + Triple(x, y, z)).takeLast(16)

        // Check goalkeeper save just before goal line
        if (!nextKeeper.hasTouchedBall && vz > 0f && z in 0.84f..0.95f) {
            val keeperReachX = when (difficulty) {
                DifficultyLevel.EASY -> 0.24f
                DifficultyLevel.NORMAL -> 0.29f
                DifficultyLevel.HARD -> 0.34f
            }
            val keeperReachY = when (difficulty) {
                DifficultyLevel.EASY -> 0.48f
                DifficultyLevel.NORMAL -> 0.58f
                DifficultyLevel.HARD -> 0.66f
            }
            val keeperCenterY = (nextKeeper.y + 0.85f).coerceIn(0.65f, 1.95f)
            val dxK = abs(x - nextKeeper.x)
            val dyK = abs(y - keeperCenterY)

            // Power shots can occasionally blast past the keeper on edge fingertips
            val fingertipSlip = ball.isPowerShot && dxK > keeperReachX * 0.82f
            if (!fingertipSlip && dxK <= keeperReachX && dyK <= keeperReachY &&
                abs(x) <= GOAL_HALF_WIDTH && y <= CROSSBAR_HEIGHT_M
            ) {
                nextKeeper = nextKeeper.copy(hasTouchedBall = true)
                val deflectVx = (x - nextKeeper.x) * 3.5f + if (x >= 0f) 0.9f else -0.9f
                val bouncedBall = ball.copy(
                    x = x,
                    y = y,
                    z = 0.86f,
                    vx = deflectVx,
                    vy = 2.8f,
                    vz = -abs(vz) * 0.48f,
                    spinX = 0f,
                    rollDeg = rollDeg,
                    isInFlight = false,
                    trail = updatedTrail
                )
                events.add(
                    StepEvent.ShotResolved(
                        outcome = SoccerShotOutcome.SAVED,
                        impactX = x,
                        impactY = y,
                        hitTargetBonus = false
                    )
                )
                return StepResult(bouncedBall, nextKeeper, targets, events)
            }
        }

        // Check goal line crossing
        if (vz > 0f && z >= GOAL_LINE_Z) {
            // 1. Left or Right Post clang?
            val hitsLeftPost = abs(x + GOAL_HALF_WIDTH) <= POST_RADIUS && y <= CROSSBAR_HEIGHT_M + POST_RADIUS
            val hitsRightPost = abs(x - GOAL_HALF_WIDTH) <= POST_RADIUS && y <= CROSSBAR_HEIGHT_M + POST_RADIUS
            val hitsCrossbar = abs(x) <= GOAL_HALF_WIDTH + POST_RADIUS &&
                abs(y - CROSSBAR_HEIGHT_M) <= 0.14f

            if (hitsLeftPost || hitsRightPost) {
                events.add(StepEvent.PostOrBarClang)
                events.add(
                    StepEvent.ShotResolved(
                        outcome = SoccerShotOutcome.POST_HIT,
                        impactX = x.coerceIn(-GOAL_HALF_WIDTH, GOAL_HALF_WIDTH),
                        impactY = y.coerceIn(0.15f, CROSSBAR_HEIGHT_M),
                        hitTargetBonus = false
                    )
                )
                return StepResult(
                    ball.copy(
                        x = if (hitsLeftPost) -GOAL_HALF_WIDTH else GOAL_HALF_WIDTH,
                        y = y,
                        z = GOAL_LINE_Z - 0.03f,
                        vx = if (hitsLeftPost) -1.2f else 1.2f,
                        vy = 2.4f,
                        vz = -abs(vz) * 0.45f,
                        isInFlight = false,
                        rollDeg = rollDeg,
                        trail = updatedTrail
                    ),
                    nextKeeper,
                    targets,
                    events
                )
            }

            if (hitsCrossbar) {
                events.add(StepEvent.PostOrBarClang)
                events.add(
                    StepEvent.ShotResolved(
                        outcome = SoccerShotOutcome.CROSSBAR_HIT,
                        impactX = x,
                        impactY = CROSSBAR_HEIGHT_M,
                        hitTargetBonus = false
                    )
                )
                return StepResult(
                    ball.copy(
                        x = x,
                        y = CROSSBAR_HEIGHT_M,
                        z = GOAL_LINE_Z - 0.03f,
                        vx = vx * 0.4f,
                        vy = 3.2f,
                        vz = -abs(vz) * 0.45f,
                        isInFlight = false,
                        rollDeg = rollDeg,
                        trail = updatedTrail
                    ),
                    nextKeeper,
                    targets,
                    events
                )
            }

            val insideGoal = abs(x) < GOAL_HALF_WIDTH - POST_RADIUS * 0.5f &&
                y < CROSSBAR_HEIGHT_M - 0.08f

            if (insideGoal) {
                var hitTargetBonus = false
                val updatedTargets = targets.map { t ->
                    if (!t.isHit && hypot(x - t.x, y - t.y) <= t.radius + 0.14f) {
                        hitTargetBonus = true
                        events.add(StepEvent.TargetHit(t.id, t.bonusPoints))
                        t.copy(isHit = true)
                    } else t
                }
                val isTopBin = abs(x) >= 0.56f && y >= 1.56f
                val outcome = when {
                    isGoldenBall -> SoccerShotOutcome.GOLDEN_GOAL
                    isTopBin -> SoccerShotOutcome.TOP_BIN_GOAL
                    ball.isPowerShot -> SoccerShotOutcome.POWER_GOAL
                    else -> SoccerShotOutcome.GOAL
                }
                events.add(
                    StepEvent.ShotResolved(
                        outcome = outcome,
                        impactX = x,
                        impactY = y,
                        hitTargetBonus = hitTargetBonus
                    )
                )
                return StepResult(
                    ball.copy(
                        x = x,
                        y = y,
                        z = NET_BACK_Z,
                        vx = vx * 0.15f,
                        vy = -0.5f,
                        vz = 0f,
                        isInFlight = false,
                        rollDeg = rollDeg,
                        trail = updatedTrail
                    ),
                    nextKeeper,
                    updatedTargets,
                    events
                )
            } else {
                events.add(
                    StepEvent.ShotResolved(
                        outcome = SoccerShotOutcome.WIDE_MISS,
                        impactX = x,
                        impactY = y,
                        hitTargetBonus = false
                    )
                )
                return StepResult(
                    ball.copy(
                        x = x,
                        y = y,
                        z = NET_BACK_Z + 0.06f,
                        isInFlight = false,
                        rollDeg = rollDeg,
                        trail = updatedTrail
                    ),
                    nextKeeper,
                    targets,
                    events
                )
            }
        }

        return StepResult(
            ball.copy(
                x = x,
                y = y,
                z = z,
                vx = vx,
                vy = vy,
                vz = vz,
                rollDeg = rollDeg,
                trail = updatedTrail
            ),
            nextKeeper,
            targets,
            events
        )
    }

    private fun updateKeeper(
        keeper: GoalkeeperState,
        ballInFlight: Boolean,
        difficulty: DifficultyLevel,
        dt: Float
    ): GoalkeeperState {
        if (!ballInFlight) {
            val nextPhase = (keeper.idlePhase + dt * 3.4f) % 6.28318f
            return keeper.copy(idlePhase = nextPhase)
        }

        if (!keeper.hasCommittedDive) {
            val rem = keeper.reactionRemainingSec - dt
            if (rem > 0f) {
                return keeper.copy(reactionRemainingSec = rem)
            }
        }

        val diveSpeed = when (difficulty) {
            DifficultyLevel.EASY -> 2.1f
            DifficultyLevel.NORMAL -> 2.8f
            DifficultyLevel.HARD -> 3.6f
        }
        val nextProgress = (keeper.diveProgress + dt * diveSpeed).coerceIn(0f, 1f)
        val eased = 1f - (1f - nextProgress) * (1f - nextProgress)
        val nx = keeper.targetX * eased
        val ny = (keeper.targetY - 0.85f).coerceAtLeast(0f) * eased * 0.65f

        return keeper.copy(
            x = nx,
            y = ny,
            diveProgress = nextProgress,
            hasCommittedDive = true,
            reactionRemainingSec = 0f
        )
    }

    fun buildTargetRushZones(): List<GoalTargetZone> = listOf(
        GoalTargetZone(id = 1, x = -0.72f, y = 1.88f, radius = 0.28f, bonusPoints = 2),
        GoalTargetZone(id = 2, x = 0.72f, y = 1.88f, radius = 0.28f, bonusPoints = 2),
        GoalTargetZone(id = 3, x = -0.74f, y = 0.56f, radius = 0.28f, bonusPoints = 1),
        GoalTargetZone(id = 4, x = 0.74f, y = 0.56f, radius = 0.28f, bonusPoints = 1)
    )
}
