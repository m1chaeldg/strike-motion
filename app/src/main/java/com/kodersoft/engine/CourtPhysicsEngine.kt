package com.kodersoft.engine

import com.kodersoft.model.CourtSport
import com.kodersoft.model.CourtTeam
import com.kodersoft.model.ProjectileState
import com.kodersoft.model.RacketSwingImpulse
import com.kodersoft.model.ShotType
import com.kodersoft.model.SwingTimingRating
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Deterministic 3D-projected court physics engine for Tennis and Badminton.
 *
 * Coordinate convention:
 * - x in [-1.0, +1.0]: normalized court width (singles sidelines at +/-0.82, doubles at +/-1.0)
 * - z in [0.0, 1.0]: 0.0 = near player baseline, 0.5 = net, 1.0 = far opponent baseline
 * - y >= 0.0: vertical height in meters
 */
object CourtPhysicsEngine {

    const val NET_Z = 0.50f
    const val SINGLES_HALF_WIDTH = 0.82f
    const val DOUBLES_HALF_WIDTH = 1.00f

    private const val TENNIS_GRAVITY = 9.8f
    private const val TENNIS_NET_HEIGHT = 0.72f
    private const val TENNIS_RESTITUTION = 0.76f

    private const val BADMINTON_GRAVITY = 8.1f
    private const val BADMINTON_NET_HEIGHT = 1.08f
    private const val BADMINTON_AIR_DRAG = 1.65f

    sealed class StepEvent {
        data object NetClipped : StepEvent()
        data class Bounced(val x: Float, val z: Float, val isInBounds: Boolean) : StepEvent()
        data class PointEnded(
            val winnerTeam: CourtTeam,
            val reason: String,
            val impactX: Float,
            val impactZ: Float,
            val isOut: Boolean,
            val isNetFault: Boolean
        ) : StepEvent()
    }

    data class StepResult(
        val projectile: ProjectileState,
        val events: List<StepEvent>
    )

    fun halfWidthFor(isDoubles: Boolean): Float =
        if (isDoubles) DOUBLES_HALF_WIDTH else SINGLES_HALF_WIDTH

    fun isInCourtBounds(x: Float, z: Float, isDoubles: Boolean, margin: Float = 0.02f): Boolean {
        val hw = halfWidthFor(isDoubles) + margin
        return abs(x) <= hw && z in -0.02f..1.02f
    }

    fun launchShot(
        sport: CourtSport,
        hitterTeam: CourtTeam,
        startX: Float,
        startY: Float,
        startZ: Float,
        impulse: RacketSwingImpulse,
        timingRating: SwingTimingRating,
        isDoubles: Boolean,
        isServe: Boolean
    ): ProjectileState {
        val dirSign = if (hitterTeam == CourtTeam.PLAYER) 1f else -1f
        val maxHalfWidth = halfWidthFor(isDoubles) * 0.90f
        val targetX = (impulse.aimX.coerceIn(-1f, 1f) * maxHalfWidth)

        val power = (impulse.speedNorm * timingRating.speedMultiplier).coerceIn(0.35f, 1.25f)

        val (targetZ, flightTime, peakApexExtra, shotTypeUsed) = when (sport) {
            CourtSport.TENNIS -> computeTennisArcParams(
                hitterTeam = hitterTeam,
                shotType = impulse.shotType,
                power = power,
                isServe = isServe
            )
            CourtSport.BADMINTON -> computeBadmintonArcParams(
                hitterTeam = hitterTeam,
                shotType = impulse.shotType,
                power = power,
                isServe = isServe
            )
        }

        val dz = targetZ - startZ
        val dx = targetX - startX

        val (vx, vy, vz, spinX) = if (sport == CourtSport.TENNIS) {
            val g = TENNIS_GRAVITY
            val t = flightTime.coerceAtLeast(0.35f)
            val vxVal = dx / t
            val vzVal = dz / t
            val endBounceY = 0.04f
            // Solve y(t) = startY + vy*t - 0.5*g*t^2 = endBounceY, boosted if needed to clear net
            var vyVal = (endBounceY - startY + 0.5f * g * t * t) / t
            val tNet = if (abs(vzVal) > 0.01f) ((NET_Z - startZ) / vzVal).coerceIn(0.05f, t - 0.05f) else t * 0.5f
            val yAtNet = startY + vyVal * tNet - 0.5f * g * tNet * tNet
            val minNetClear = TENNIS_NET_HEIGHT + peakApexExtra
            if (yAtNet < minNetClear) {
                vyVal += (minNetClear - yAtNet) / tNet
            }
            val spin = when (shotTypeUsed) {
                ShotType.FOREHAND -> -0.14f * dirSign
                ShotType.BACKHAND -> 0.14f * dirSign
                else -> 0f
            }
            Quad(vxVal, vyVal, vzVal, spin)
        } else {
            // Badminton shuttlecock experiences strong exponential drag
            val t = flightTime.coerceAtLeast(0.32f)
            val dragFactor = (1f - exp(-BADMINTON_AIR_DRAG * t)) / BADMINTON_AIR_DRAG
            val vxVal = dx / dragFactor
            val vzVal = dz / dragFactor
            val g = BADMINTON_GRAVITY
            var vyVal = (0.04f - startY + 0.5f * g * t * t) / t
            val tNet = (t * 0.44f).coerceIn(0.08f, t - 0.06f)
            val yAtNet = startY + vyVal * tNet - 0.5f * g * tNet * tNet
            val minNetClear = BADMINTON_NET_HEIGHT + peakApexExtra
            if (yAtNet < minNetClear && shotTypeUsed != ShotType.SMASH) {
                vyVal += (minNetClear - yAtNet) / tNet
            } else if (shotTypeUsed == ShotType.SMASH) {
                // Steep downward slam from high altitude
                vyVal = min(vyVal, -1.2f)
            }
            Quad(vxVal, vyVal, vzVal, 0f)
        }

        val isChanceShot = shotTypeUsed == ShotType.LOB_CLEAR ||
            (timingRating == SwingTimingRating.LATE && sport == CourtSport.BADMINTON)

        return ProjectileState(
            x = startX,
            y = startY.coerceAtLeast(0.35f),
            z = startZ,
            vx = vx,
            vy = vy,
            vz = vz,
            spinX = spinX,
            isInFlight = true,
            lastHitterTeam = hitterTeam,
            lastShotType = shotTypeUsed,
            bounceCountOnSide = 0,
            hasCrossedNet = false,
            isSmashChance = isChanceShot,
            isServeShot = isServe,
            predictedLandingX = targetX.coerceIn(-1.05f, 1.05f),
            predictedLandingZ = targetZ.coerceIn(0.02f, 0.98f),
            trail = listOf(Triple(startX, startY, startZ))
        )
    }

    private data class ArcParams(
        val targetZ: Float,
        val flightTime: Float,
        val netClearMargin: Float,
        val shotType: ShotType
    )

    private data class Quad(val a: Float, val b: Float, val c: Float, val d: Float)

    private fun computeTennisArcParams(
        hitterTeam: CourtTeam,
        shotType: ShotType,
        power: Float,
        isServe: Boolean
    ): ArcParams {
        val farSide = hitterTeam == CourtTeam.PLAYER
        if (isServe) {
            val tz = if (farSide) 0.72f else 0.28f
            val time = (0.68f / power).coerceIn(0.45f, 0.85f)
            return ArcParams(tz, time, 0.14f, ShotType.SERVE)
        }
        return when (shotType) {
            ShotType.SMASH -> ArcParams(
                targetZ = if (farSide) 0.74f else 0.26f,
                flightTime = (0.48f / power).coerceIn(0.36f, 0.62f),
                netClearMargin = 0.08f,
                shotType = ShotType.SMASH
            )
            ShotType.DROP_SHOT -> ArcParams(
                targetZ = if (farSide) 0.61f else 0.39f,
                flightTime = 0.78f,
                netClearMargin = 0.16f,
                shotType = ShotType.DROP_SHOT
            )
            ShotType.LOB_CLEAR -> ArcParams(
                targetZ = if (farSide) 0.91f else 0.09f,
                flightTime = 1.24f,
                netClearMargin = 1.05f,
                shotType = ShotType.LOB_CLEAR
            )
            else -> {
                val depth = (0.78f + (power - 0.7f) * 0.18f).coerceIn(0.68f, 0.95f)
                val tz = if (farSide) depth else (1f - depth)
                val time = (0.86f / power).coerceIn(0.56f, 1.05f)
                ArcParams(tz, time, 0.24f, shotType)
            }
        }
    }

    private fun computeBadmintonArcParams(
        hitterTeam: CourtTeam,
        shotType: ShotType,
        power: Float,
        isServe: Boolean
    ): ArcParams {
        val farSide = hitterTeam == CourtTeam.PLAYER
        if (isServe) {
            val tz = if (farSide) 0.73f else 0.27f
            return ArcParams(tz, 0.78f, 0.34f, ShotType.SERVE)
        }
        return when (shotType) {
            ShotType.SMASH -> ArcParams(
                targetZ = if (farSide) 0.74f else 0.26f,
                flightTime = (0.40f / power).coerceIn(0.30f, 0.52f),
                netClearMargin = 0.06f,
                shotType = ShotType.SMASH
            )
            ShotType.DROP_SHOT -> ArcParams(
                targetZ = if (farSide) 0.59f else 0.41f,
                flightTime = 0.70f,
                netClearMargin = 0.14f,
                shotType = ShotType.DROP_SHOT
            )
            ShotType.LOB_CLEAR -> ArcParams(
                targetZ = if (farSide) 0.93f else 0.07f,
                flightTime = 1.18f,
                netClearMargin = 1.45f,
                shotType = ShotType.LOB_CLEAR
            )
            else -> {
                val depth = (0.80f + (power - 0.7f) * 0.16f).coerceIn(0.66f, 0.96f)
                val tz = if (farSide) depth else (1f - depth)
                val time = (0.76f / power).coerceIn(0.48f, 0.95f)
                ArcParams(tz, time, 0.42f, shotType)
            }
        }
    }

    fun step(
        projectile: ProjectileState,
        sport: CourtSport,
        isDoubles: Boolean,
        dtSec: Float
    ): StepResult {
        if (!projectile.isInFlight) return StepResult(projectile, emptyList())

        val events = mutableListOf<StepEvent>()
        val dt = dtSec.coerceIn(0.001f, 0.035f)

        var x = projectile.x
        var y = projectile.y
        var z = projectile.z
        var vx = projectile.vx
        var vy = projectile.vy
        var vz = projectile.vz
        var bounces = projectile.bounceCountOnSide
        var crossedNet = projectile.hasCrossedNet

        val prevZ = z

        if (sport == CourtSport.TENNIS) {
            vx += projectile.spinX * dt
            vy -= TENNIS_GRAVITY * dt
            x += vx * dt
            y += vy * dt
            z += vz * dt
        } else {
            val drag = exp(-BADMINTON_AIR_DRAG * dt)
            vx *= drag
            vz *= drag
            vy -= BADMINTON_GRAVITY * dt
            x += vx * dt
            y += vy * dt
            z += vz * dt
        }

        // Check net crossing
        val crossingNet = (prevZ < NET_Z && z >= NET_Z) || (prevZ > NET_Z && z <= NET_Z)
        if (crossingNet) {
            val netHeight = if (sport == CourtSport.TENNIS) TENNIS_NET_HEIGHT else BADMINTON_NET_HEIGHT
            if (y < netHeight - 0.12f) {
                val winner = if (projectile.lastHitterTeam == CourtTeam.PLAYER) {
                    CourtTeam.OPPONENT
                } else {
                    CourtTeam.PLAYER
                }
                events.add(StepEvent.NetClipped)
                events.add(
                    StepEvent.PointEnded(
                        winnerTeam = winner,
                        reason = "NET!",
                        impactX = x,
                        impactZ = NET_Z,
                        isOut = false,
                        isNetFault = true
                    )
                )
                return StepResult(
                    projectile.copy(
                        x = x,
                        y = max(0.05f, y),
                        z = NET_Z,
                        isInFlight = false
                    ),
                    events
                )
            } else {
                if (y < netHeight + 0.05f) {
                    events.add(StepEvent.NetClipped)
                }
                crossedNet = true
            }
        }

        // Floor contact check
        if (y <= 0.03f) {
            if (sport == CourtSport.BADMINTON) {
                val inBounds = isInCourtBounds(x, z, isDoubles)
                val landedOnPlayerSide = z < NET_Z
                val winner = when {
                    !crossedNet -> if (projectile.lastHitterTeam == CourtTeam.PLAYER) CourtTeam.OPPONENT else CourtTeam.PLAYER
                    !inBounds -> if (projectile.lastHitterTeam == CourtTeam.PLAYER) CourtTeam.OPPONENT else CourtTeam.PLAYER
                    landedOnPlayerSide -> CourtTeam.OPPONENT
                    else -> CourtTeam.PLAYER
                }
                val reason = when {
                    !inBounds -> "OUT!"
                    projectile.lastShotType == ShotType.SMASH -> "SMASH WINNER!"
                    projectile.lastShotType == ShotType.DROP_SHOT -> "DROP WINNER!"
                    else -> "WINNER!"
                }
                events.add(
                    StepEvent.PointEnded(
                        winnerTeam = winner,
                        reason = reason,
                        impactX = x,
                        impactZ = z,
                        isOut = !inBounds,
                        isNetFault = false
                    )
                )
                return StepResult(
                    projectile.copy(
                        x = x,
                        y = 0.03f,
                        z = z,
                        isInFlight = false,
                        hasCrossedNet = crossedNet
                    ),
                    events
                )
            } else {
                // TENNIS bounce physics
                y = 0.03f
                vy = abs(vy) * TENNIS_RESTITUTION
                vx *= 0.92f
                vz *= 0.92f
                bounces += 1

                if (bounces == 1) {
                    val inBounds = isInCourtBounds(x, z, isDoubles)
                    events.add(StepEvent.Bounced(x, z, inBounds))
                    if (!crossedNet || !inBounds) {
                        val winner = if (projectile.lastHitterTeam == CourtTeam.PLAYER) {
                            CourtTeam.OPPONENT
                        } else {
                            CourtTeam.PLAYER
                        }
                        events.add(
                            StepEvent.PointEnded(
                                winnerTeam = winner,
                                reason = if (!inBounds) "OUT!" else "SHORT!",
                                impactX = x,
                                impactZ = z,
                                isOut = !inBounds,
                                isNetFault = false
                            )
                        )
                        return StepResult(
                            projectile.copy(
                                x = x,
                                y = 0.03f,
                                z = z,
                                isInFlight = false,
                                bounceCountOnSide = bounces,
                                hasCrossedNet = crossedNet
                            ),
                            events
                        )
                    }
                } else if (bounces >= 2) {
                    val winner = projectile.lastHitterTeam
                    val reason = when {
                        projectile.isServeShot -> "ACE!"
                        projectile.lastShotType == ShotType.SMASH -> "SMASH WINNER!"
                        projectile.lastShotType == ShotType.DROP_SHOT -> "DROP WINNER!"
                        else -> "WINNER!"
                    }
                    events.add(
                        StepEvent.PointEnded(
                            winnerTeam = winner,
                            reason = reason,
                            impactX = x,
                            impactZ = z,
                            isOut = false,
                            isNetFault = false
                        )
                    )
                    return StepResult(
                        projectile.copy(
                            x = x,
                            y = 0.03f,
                            z = z,
                            isInFlight = false,
                            bounceCountOnSide = bounces,
                            hasCrossedNet = crossedNet
                        ),
                        events
                    )
                }
            }
        }

        // Far out-of-bounds safety cutoff if shot sails past court backstop
        if (z < -0.20f || z > 1.20f || abs(x) > 1.45f) {
            val winner = if (projectile.lastHitterTeam == CourtTeam.PLAYER) {
                CourtTeam.OPPONENT
            } else {
                CourtTeam.PLAYER
            }
            events.add(
                StepEvent.PointEnded(
                    winnerTeam = winner,
                    reason = "OUT!",
                    impactX = x.coerceIn(-1.2f, 1.2f),
                    impactZ = z.coerceIn(-0.08f, 1.08f),
                    isOut = true,
                    isNetFault = false
                )
            )
            return StepResult(
                projectile.copy(x = x, y = y, z = z, isInFlight = false),
                events
            )
        }

        val updatedTrail = (projectile.trail + Triple(x, y, z)).takeLast(14)

        return StepResult(
            projectile.copy(
                x = x,
                y = y,
                z = z,
                vx = vx,
                vy = vy,
                vz = vz,
                bounceCountOnSide = bounces,
                hasCrossedNet = crossedNet,
                trail = updatedTrail
            ),
            events
        )
    }

    fun evaluateTiming(projectile: ProjectileState, playerZ: Float): SwingTimingRating {
        val dist = abs(projectile.z - playerZ)
        return when {
            dist <= 0.09f -> SwingTimingRating.PERFECT
            dist <= 0.17f -> SwingTimingRating.NICE
            projectile.z > playerZ -> SwingTimingRating.EARLY
            else -> SwingTimingRating.LATE
        }
    }

    fun isInHittingWindow(projectile: ProjectileState, team: CourtTeam, playerZ: Float): Boolean {
        if (!projectile.isInFlight) return false
        if (projectile.lastHitterTeam == team) return false
        return if (team == CourtTeam.PLAYER) {
            projectile.z in -0.05f..0.46f && abs(projectile.z - playerZ) <= 0.28f
        } else {
            projectile.z in 0.54f..1.05f && abs(projectile.z - playerZ) <= 0.28f
        }
    }
}
