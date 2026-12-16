package com.kodersoft.engine

import com.kodersoft.model.CourtSport
import com.kodersoft.model.CourtSurfaceTheme
import com.kodersoft.model.CourtTeam
import com.kodersoft.model.ProjectileState
import com.kodersoft.model.RacketSwingImpulse
import com.kodersoft.model.ShotSpinType
import com.kodersoft.model.ShotType
import com.kodersoft.model.SwingTimingRating
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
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

    const val TENNIS_NET_HEIGHT = 0.88f
    private const val TENNIS_GRAVITY = 10.6f
    private const val TENNIS_AIR_DRAG = 0.42f
    private const val TENNIS_MAGNUS_Y = 3.8f
    private const val TENNIS_MAGNUS_X = 0.55f

    const val BADMINTON_NET_HEIGHT = 1.12f
    private const val BADMINTON_GRAVITY = 9.81f
    private const val BADMINTON_QUAD_DRAG = 0.165f // Terminal velocity ~7.7 m/s for feather shuttlecock

    data class SurfacePhysicsProfile(
        val restitution: Float,
        val horizRetention: Float,
        val topspinKickBoost: Float,
        val topspinForwardBoost: Float,
        val sliceSkidRetention: Float,
        val sliceBounceDamp: Float
    )

    fun surfaceProfile(theme: CourtSurfaceTheme): SurfacePhysicsProfile = when (theme) {
        CourtSurfaceTheme.WIMBLEDON_GRASS -> SurfacePhysicsProfile(
            restitution = 0.57f,
            horizRetention = 0.90f,
            topspinKickBoost = 0.08f,
            topspinForwardBoost = 0.04f,
            sliceSkidRetention = 0.95f,
            sliceBounceDamp = 0.14f
        )
        CourtSurfaceTheme.ROLAND_CLAY -> SurfacePhysicsProfile(
            restitution = 0.79f,
            horizRetention = 0.72f,
            topspinKickBoost = 0.22f,
            topspinForwardBoost = 0.09f,
            sliceSkidRetention = 0.75f,
            sliceBounceDamp = 0.10f
        )
        CourtSurfaceTheme.TOURNAMENT_BLUE,
        CourtSurfaceTheme.EMERALD_ARENA,
        CourtSurfaceTheme.NEON_DOME -> SurfacePhysicsProfile(
            restitution = 0.68f,
            horizRetention = 0.82f,
            topspinKickBoost = 0.14f,
            topspinForwardBoost = 0.06f,
            sliceSkidRetention = 0.85f,
            sliceBounceDamp = 0.12f
        )
    }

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
        isServe: Boolean,
        surfaceTheme: CourtSurfaceTheme = CourtSurfaceTheme.TOURNAMENT_BLUE
    ): ProjectileState {
        val dirSign = if (hitterTeam == CourtTeam.PLAYER) 1f else -1f
        val maxHalfWidth = halfWidthFor(isDoubles) * 0.90f
        val targetX = (impulse.aimX.coerceIn(-1f, 1f) * maxHalfWidth)

        val power = (impulse.speedNorm * timingRating.speedMultiplier).coerceIn(0.35f, 1.32f)
        val spinY = impulse.spinY.coerceIn(-1.0f, 1.0f)

        val arc = when (sport) {
            CourtSport.TENNIS -> computeTennisArcParams(
                hitterTeam = hitterTeam,
                shotType = impulse.shotType,
                power = power,
                spinY = spinY,
                timingRating = timingRating,
                isServe = isServe
            )
            CourtSport.BADMINTON -> computeBadmintonArcParams(
                hitterTeam = hitterTeam,
                shotType = impulse.shotType,
                power = power,
                spinY = spinY,
                isServe = isServe
            )
        }

        val dz = arc.targetZ - startZ
        val dx = targetX - startX
        val safeStartY = startY.coerceAtLeast(0.35f)

        val (vx, vy, vz, spinX) = if (sport == CourtSport.TENNIS) {
            val t = arc.flightTime.coerceAtLeast(0.30f)
            val dragFactor = (1f - exp(-TENNIS_AIR_DRAG * t)) / TENNIS_AIR_DRAG
            val vzVal = dz / dragFactor

            val spinXVal = when (arc.shotType) {
                ShotType.FOREHAND -> -0.18f * dirSign
                ShotType.BACKHAND -> 0.18f * dirSign
                ShotType.SERVE -> if (impulse.spinType == ShotSpinType.KICK) 0.24f * dirSign else 0f
                else -> 0f
            }
            val axCurve = spinXVal * TENNIS_MAGNUS_X * power.coerceIn(0.5f, 1.2f)
            val vxVal = (dx - 0.5f * axCurve * t * t) / dragFactor

            val horizSpeedNorm = (hypot(vxVal, vzVal * 1.4f) / 1.1f).coerceIn(0.55f, 1.45f)
            val gEff = (TENNIS_GRAVITY + spinY * TENNIS_MAGNUS_Y * horizSpeedNorm).coerceIn(5.8f, 16.5f)
            val endBounceY = 0.035f
            var vyVal = (endBounceY - safeStartY + 0.5f * gEff * t * t) / t

            val tNet = if (abs(vzVal) > 0.05f) {
                val ratio = (TENNIS_AIR_DRAG * (NET_Z - startZ) / vzVal).coerceIn(0.05f, 0.96f)
                (-ln(1f - ratio) / TENNIS_AIR_DRAG).coerceIn(0.05f, t - 0.04f)
            } else {
                t * 0.5f
            }
            val yAtNet = safeStartY + vyVal * tNet - 0.5f * gEff * tNet * tNet
            val minNetClear = TENNIS_NET_HEIGHT + arc.netClearMargin
            if (yAtNet < minNetClear && arc.shotType != ShotType.SMASH) {
                vyVal += (minNetClear - yAtNet) / tNet
            } else if (arc.shotType == ShotType.SMASH && safeStartY > TENNIS_NET_HEIGHT + 0.45f) {
                vyVal = min(vyVal, -0.8f)
            }
            Quad(vxVal, vyVal, vzVal, spinXVal)
        } else {
            // Badminton feather shuttlecock: 3D quadratic air drag + parachute vertical drop solver
            val t = arc.flightTime.coerceAtLeast(0.25f)
            val estDrag = 2.15f
            val dragFactor = (1f - exp(-estDrag * t)) / estDrag
            var vxVal = dx / dragFactor
            var vzVal = dz / dragFactor
            val minNetClear = BADMINTON_NET_HEIGHT + arc.netClearMargin
            var vyVal = (0.04f - safeStartY + 0.5f * BADMINTON_GRAVITY * t * t) / t
            if (arc.shotType != ShotType.SMASH) {
                vyVal = max(vyVal, (minNetClear - safeStartY) / (t * 0.42f) + 0.30f * BADMINTON_GRAVITY * t)
            } else if (safeStartY > BADMINTON_NET_HEIGHT + 0.55f) {
                vyVal = min(vyVal, -1.6f)
            }

            repeat(6) {
                val sim = simulateBadmintonFlight(safeStartY, startX, startZ, vxVal, vyVal, vzVal)
                if (sim.yAtNet < minNetClear) {
                    vyVal += (minNetClear - sim.yAtNet) * 2.25f
                } else if (arc.shotType == ShotType.SMASH && sim.yAtNet > minNetClear + 0.35f) {
                    vyVal -= (sim.yAtNet - minNetClear) * 0.85f
                } else if (arc.shotType != ShotType.LOB_CLEAR && sim.yAtNet > minNetClear + 0.45f) {
                    vyVal -= (sim.yAtNet - minNetClear) * 0.45f
                }
                val simDz = sim.landZ - startZ
                if (abs(simDz) > 0.04f && simDz * dz > 0f) {
                    vzVal *= (dz / simDz).coerceIn(0.70f, 1.42f)
                }
                vxVal += ((targetX - sim.landX) / dragFactor).coerceIn(-1.4f, 1.4f) * 0.65f
            }
            Quad(vxVal, vyVal, vzVal, 0f)
        }

        val initialPitchDeg = if (sport == CourtSport.BADMINTON) {
            badmintonPitchDeg(vy, vz)
        } else 0f

        val (predX, predZ) = predictLanding(
            startX = startX,
            startY = safeStartY,
            startZ = startZ,
            vx0 = vx,
            vy0 = vy,
            vz0 = vz,
            spinX = spinX,
            spinY = spinY,
            sport = sport
        )

        val isChanceShot = arc.shotType == ShotType.LOB_CLEAR ||
            (timingRating == SwingTimingRating.LATE && sport == CourtSport.BADMINTON)

        return ProjectileState(
            x = startX,
            y = safeStartY,
            z = startZ,
            vx = vx,
            vy = vy,
            vz = vz,
            spinX = spinX,
            spinY = spinY,
            spinType = impulse.spinType,
            ballRotationDeg = initialPitchDeg,
            isInFlight = true,
            lastHitterTeam = hitterTeam,
            lastShotType = arc.shotType,
            bounceCountOnSide = 0,
            hasCrossedNet = false,
            isSmashChance = isChanceShot,
            isServeShot = isServe,
            predictedLandingX = predX.coerceIn(-1.15f, 1.15f),
            predictedLandingZ = predZ.coerceIn(-0.08f, 1.08f),
            trail = listOf(Triple(startX, safeStartY, startZ))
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
        spinY: Float,
        timingRating: SwingTimingRating,
        isServe: Boolean
    ): ArcParams {
        val farSide = hitterTeam == CourtTeam.PLAYER
        if (isServe) {
            val serveDepth = (0.69f + (power - 0.72f) * 0.08f).coerceIn(0.62f, 0.75f)
            val tz = if (farSide) serveDepth else (1f - serveDepth)
            val time = (0.58f / power).coerceIn(0.38f, 0.74f)
            return ArcParams(tz, time, 0.10f, ShotType.SERVE)
        }
        return when (shotType) {
            ShotType.SMASH -> ArcParams(
                targetZ = if (farSide) 0.72f else 0.28f,
                flightTime = (0.42f / power).coerceIn(0.30f, 0.56f),
                netClearMargin = 0.07f,
                shotType = ShotType.SMASH
            )
            ShotType.DROP_SHOT -> ArcParams(
                targetZ = if (farSide) 0.60f else 0.40f,
                flightTime = 0.74f,
                netClearMargin = 0.12f,
                shotType = ShotType.DROP_SHOT
            )
            ShotType.LOB_CLEAR -> ArcParams(
                targetZ = if (farSide) 0.90f else 0.10f,
                flightTime = 1.18f,
                netClearMargin = 1.15f,
                shotType = ShotType.LOB_CLEAR
            )
            else -> {
                // Fast arm swings drive deeper; topspin pulls ball safely inside baseline
                val rawDepth = 0.72f + (power - 0.55f) * 0.34f - (spinY.coerceAtLeast(0f) * 0.06f)
                val mistimedOverdrive = (timingRating == SwingTimingRating.LATE || timingRating == SwingTimingRating.EARLY) &&
                    power > 1.08f && spinY < 0.20f
                val maxDepth = if (mistimedOverdrive) 1.04f else 0.95f
                val depth = rawDepth.coerceIn(0.66f, maxDepth)
                val tz = if (farSide) depth else (1f - depth)
                val time = (0.78f / power).coerceIn(0.46f, 0.98f)
                val netMargin = when {
                    spinY >= 0.30f -> 0.24f
                    spinY <= -0.30f -> 0.09f
                    else -> 0.15f
                }
                ArcParams(tz, time, netMargin, shotType)
            }
        }
    }

    private fun computeBadmintonArcParams(
        hitterTeam: CourtTeam,
        shotType: ShotType,
        power: Float,
        spinY: Float,
        isServe: Boolean
    ): ArcParams {
        val farSide = hitterTeam == CourtTeam.PLAYER
        if (isServe) {
            // Short low serve vs high flick serve
            val isFlickServe = power >= 0.72f || spinY >= 0.15f
            val depth = if (isFlickServe) 0.88f else 0.65f
            val tz = if (farSide) depth else (1f - depth)
            val time = if (isFlickServe) 1.02f else 0.68f
            val margin = if (isFlickServe) 1.18f else 0.08f
            return ArcParams(tz, time, margin, ShotType.SERVE)
        }
        return when (shotType) {
            ShotType.SMASH -> ArcParams(
                targetZ = if (farSide) 0.73f else 0.27f,
                flightTime = (0.36f / power).coerceIn(0.25f, 0.48f),
                netClearMargin = 0.05f,
                shotType = ShotType.SMASH
            )
            ShotType.DROP_SHOT -> ArcParams(
                targetZ = if (farSide) 0.58f else 0.42f,
                flightTime = 0.66f,
                netClearMargin = 0.08f,
                shotType = ShotType.DROP_SHOT
            )
            ShotType.LOB_CLEAR -> {
                val depth = (0.90f + (power - 0.70f) * 0.08f).coerceIn(0.84f, 0.96f)
                ArcParams(
                    targetZ = if (farSide) depth else (1f - depth),
                    flightTime = 1.16f,
                    netClearMargin = 1.55f,
                    shotType = ShotType.LOB_CLEAR
                )
            }
            else -> {
                // Fast flat drive across the net
                val depth = (0.76f + (power - 0.65f) * 0.22f).coerceIn(0.64f, 0.94f)
                val tz = if (farSide) depth else (1f - depth)
                val time = (0.64f / power).coerceIn(0.38f, 0.84f)
                ArcParams(tz, time, 0.14f, shotType)
            }
        }
    }

    fun step(
        projectile: ProjectileState,
        sport: CourtSport,
        isDoubles: Boolean,
        dtSec: Float,
        surfaceTheme: CourtSurfaceTheme = CourtSurfaceTheme.TOURNAMENT_BLUE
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
        var spinY = projectile.spinY
        var ballRot = projectile.ballRotationDeg
        var bounces = projectile.bounceCountOnSide
        var crossedNet = projectile.hasCrossedNet
        var predX = projectile.predictedLandingX
        var predZ = projectile.predictedLandingZ

        val prevZ = z

        if (sport == CourtSport.TENNIS) {
            val drag = exp(-TENNIS_AIR_DRAG * dt)
            val horizSpeedNorm = (hypot(vx, vz * 1.4f) / 1.1f).coerceIn(0.45f, 1.50f)
            vx = vx * drag + (projectile.spinX * TENNIS_MAGNUS_X * horizSpeedNorm) * dt
            vz *= drag
            val gEff = (TENNIS_GRAVITY + spinY * TENNIS_MAGNUS_Y * horizSpeedNorm).coerceIn(5.8f, 16.5f)
            vy -= gEff * dt
            x += vx * dt
            y += vy * dt
            z += vz * dt
            ballRot = (ballRot + (spinY * 920f + 220f) * dt) % 360f
        } else {
            val (nvx, nvy, nvz) = stepBadmintonKinematics(vx, vy, vz, dt)
            vx = nvx
            vy = nvy
            vz = nvz
            x += vx * dt
            y += vy * dt
            z += vz * dt
            ballRot = badmintonPitchDeg(vy, vz)
        }

        // Check net crossing
        val crossingNet = (prevZ < NET_Z && z >= NET_Z) || (prevZ > NET_Z && z <= NET_Z)
        if (crossingNet) {
            val netHeight = if (sport == CourtSport.TENNIS) TENNIS_NET_HEIGHT else BADMINTON_NET_HEIGHT
            if (y < netHeight - 0.05f) {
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
                if (y < netHeight + 0.045f) {
                    // Net cord deflection / shuttle tumble!
                    events.add(StepEvent.NetClipped)
                    if (sport == CourtSport.BADMINTON) {
                        vz *= 0.44f
                        vx *= 0.65f
                        vy = (vy * 0.20f + 0.75f).coerceIn(0.35f, 1.55f)
                    } else {
                        vz *= 0.58f
                        vx *= 0.78f
                        vy = (vy * 0.35f + 1.15f).coerceIn(0.65f, 2.5f)
                    }
                    spinY *= 0.35f
                    val (newPredX, newPredZ) = predictLanding(
                        startX = x,
                        startY = y,
                        startZ = z,
                        vx0 = vx,
                        vy0 = vy,
                        vz0 = vz,
                        spinX = projectile.spinX,
                        spinY = spinY,
                        sport = sport
                    )
                    predX = newPredX.coerceIn(-1.15f, 1.15f)
                    predZ = newPredZ.coerceIn(-0.08f, 1.08f)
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
                // TENNIS surface-aware spin bounce physics
                y = 0.03f
                val profile = surfaceProfile(surfaceTheme)
                val impactVy = abs(vy)
                if (spinY >= 0f) {
                    val bounceRest = (profile.restitution + spinY * profile.topspinKickBoost).coerceIn(0.50f, 0.96f)
                    val horizRet = (profile.horizRetention + spinY * profile.topspinForwardBoost).coerceIn(0.65f, 0.98f)
                    vy = (impactVy * bounceRest).coerceAtLeast(1.8f)
                    vx = vx * horizRet + projectile.spinX * 0.06f
                    vz *= horizRet
                    spinY *= 0.60f
                } else {
                    val sliceAmt = abs(spinY)
                    val bounceRest = (profile.restitution - sliceAmt * profile.sliceBounceDamp).coerceIn(0.42f, 0.78f)
                    val horizRet = profile.horizRetention + (profile.sliceSkidRetention - profile.horizRetention) * sliceAmt
                    vy = (impactVy * bounceRest).coerceAtLeast(1.35f)
                    vx = vx * horizRet + projectile.spinX * 0.04f
                    vz *= horizRet
                    spinY *= 0.40f
                }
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
                    } else {
                        // Update prediction for the 2nd bounce so players/AI track post-bounce trajectory
                        val (nextX, nextZ) = predictLanding(
                            startX = x,
                            startY = 0.04f,
                            startZ = z,
                            vx0 = vx,
                            vy0 = vy,
                            vz0 = vz,
                            spinX = projectile.spinX,
                            spinY = spinY,
                            sport = sport
                        )
                        predX = nextX.coerceIn(-1.15f, 1.15f)
                        predZ = nextZ.coerceIn(-0.08f, 1.08f)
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
                spinY = spinY,
                ballRotationDeg = ballRot,
                bounceCountOnSide = bounces,
                hasCrossedNet = crossedNet,
                predictedLandingX = predX,
                predictedLandingZ = predZ,
                trail = updatedTrail
            ),
            events
        )
    }

    private fun predictLanding(
        startX: Float,
        startY: Float,
        startZ: Float,
        vx0: Float,
        vy0: Float,
        vz0: Float,
        spinX: Float,
        spinY: Float,
        sport: CourtSport
    ): Pair<Float, Float> {
        var x = startX
        var y = startY
        var z = startZ
        var vx = vx0
        var vy = vy0
        var vz = vz0
        val dt = 0.025f
        for (i in 0 until 95) {
            if (sport == CourtSport.TENNIS) {
                val drag = exp(-TENNIS_AIR_DRAG * dt)
                val horizSpeedNorm = (hypot(vx, vz * 1.4f) / 1.1f).coerceIn(0.45f, 1.50f)
                vx = vx * drag + (spinX * TENNIS_MAGNUS_X * horizSpeedNorm) * dt
                vz *= drag
                val gEff = (TENNIS_GRAVITY + spinY * TENNIS_MAGNUS_Y * horizSpeedNorm).coerceIn(5.8f, 16.5f)
                vy -= gEff * dt
            } else {
                val (nvx, nvy, nvz) = stepBadmintonKinematics(vx, vy, vz, dt)
                vx = nvx
                vy = nvy
                vz = nvz
            }
            x += vx * dt
            y += vy * dt
            z += vz * dt
            if (y <= 0.03f) break
        }
        return x to z
    }

    private data class BadmintonSimResult(
        val landX: Float,
        val landZ: Float,
        val yAtNet: Float
    )

    private fun simulateBadmintonFlight(
        startY: Float,
        startX: Float,
        startZ: Float,
        vx0: Float,
        vy0: Float,
        vz0: Float
    ): BadmintonSimResult {
        var x = startX
        var y = startY
        var z = startZ
        var vx = vx0
        var vy = vy0
        var vz = vz0
        var yAtNet = startY
        var recordedNet = false
        val dt = 0.020f
        for (i in 0 until 110) {
            val prevZ = z
            val (nvx, nvy, nvz) = stepBadmintonKinematics(vx, vy, vz, dt)
            vx = nvx
            vy = nvy
            vz = nvz
            x += vx * dt
            y += vy * dt
            z += vz * dt
            if (!recordedNet && ((prevZ < NET_Z && z >= NET_Z) || (prevZ > NET_Z && z <= NET_Z))) {
                yAtNet = y
                recordedNet = true
            }
            if (y <= 0.03f) break
        }
        if (!recordedNet) yAtNet = y
        return BadmintonSimResult(x, z, yAtNet)
    }

    private data class Vec3(val x: Float, val y: Float, val z: Float)

    private fun stepBadmintonKinematics(vx: Float, vy: Float, vz: Float, dt: Float): Vec3 {
        val vxMps = vx * 3.05f
        val vzMps = vz * 13.4f
        val speedMps = sqrt(vxMps * vxMps + vy * vy + vzMps * vzMps)
        val dragDecay = 1f / (1f + BADMINTON_QUAD_DRAG * speedMps * dt)
        return Vec3(
            x = vx * dragDecay,
            y = vy * dragDecay - BADMINTON_GRAVITY * dt,
            z = vz * dragDecay
        )
    }

    private fun badmintonPitchDeg(vy: Float, vz: Float): Float {
        val forwardMps = (abs(vz) * 13.4f).coerceAtLeast(0.25f)
        return atan2(-vy, forwardMps) * (180f / kotlin.math.PI.toFloat())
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
            projectile.z in -0.05f..0.46f && abs(projectile.z - playerZ) <= 0.36f
        } else {
            projectile.z in 0.54f..1.05f && abs(projectile.z - playerZ) <= 0.36f
        }
    }
}
