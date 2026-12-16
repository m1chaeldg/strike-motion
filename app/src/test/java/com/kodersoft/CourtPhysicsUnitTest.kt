package com.kodersoft

import com.kodersoft.games.court.CourtPhysicsEngine
import com.kodersoft.games.court.CourtSport
import com.kodersoft.games.court.CourtSurfaceTheme
import com.kodersoft.games.court.CourtTeam
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.JointPoint
import com.kodersoft.games.court.ProjectileState
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.games.court.RacketSwingImpulse
import com.kodersoft.games.court.ShotSpinType
import com.kodersoft.games.court.ShotType
import com.kodersoft.games.court.SwingTimingRating
import com.kodersoft.games.court.RacketGestureProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CourtPhysicsUnitTest {

    @Test
    fun tennisFlight_appliesAirDragDeceleration() {
        var proj = CourtPhysicsEngine.launchShot(
            sport = CourtSport.TENNIS,
            hitterTeam = CourtTeam.PLAYER,
            startX = 0f,
            startY = 0.95f,
            startZ = 0.08f,
            impulse = RacketSwingImpulse(
                aimX = 0.2f,
                speedNorm = 0.90f,
                shotType = ShotType.FOREHAND,
                spinY = 0.25f,
                spinType = ShotSpinType.FLAT
            ),
            timingRating = SwingTimingRating.PERFECT,
            isDoubles = false,
            isServe = false,
            surfaceTheme = CourtSurfaceTheme.TOURNAMENT_BLUE
        )
        val initialVz = proj.vz
        repeat(20) {
            proj = CourtPhysicsEngine.step(
                projectile = proj,
                sport = CourtSport.TENNIS,
                isDoubles = false,
                dtSec = 0.016f,
                surfaceTheme = CourtSurfaceTheme.TOURNAMENT_BLUE
            ).projectile
        }
        assertTrue(proj.isInFlight)
        assertTrue(
            "Expected tennis horizontal speed to decay via air drag (initial=$initialVz, after=${proj.vz})",
            proj.vz < initialVz * 0.94f
        )
    }

    @Test
    fun clayVsGrass_producesHigherBounceAndSlowerPaceOnClay() {
        val baseShot = ProjectileState(
            x = 0f,
            y = 0.05f,
            z = 0.72f,
            vx = 0f,
            vy = -5.5f,
            vz = 1.10f,
            spinY = 0.55f,
            spinType = ShotSpinType.TOPSPIN,
            isInFlight = true,
            lastHitterTeam = CourtTeam.PLAYER,
            lastShotType = ShotType.FOREHAND,
            hasCrossedNet = true
        )

        val clayStep = CourtPhysicsEngine.step(
            projectile = baseShot,
            sport = CourtSport.TENNIS,
            isDoubles = false,
            dtSec = 0.016f,
            surfaceTheme = CourtSurfaceTheme.ROLAND_CLAY
        )
        val grassStep = CourtPhysicsEngine.step(
            projectile = baseShot,
            sport = CourtSport.TENNIS,
            isDoubles = false,
            dtSec = 0.016f,
            surfaceTheme = CourtSurfaceTheme.WIMBLEDON_GRASS
        )

        assertTrue(
            "Clay bounce vy (${clayStep.projectile.vy}) should exceed Grass (${grassStep.projectile.vy})",
            clayStep.projectile.vy > grassStep.projectile.vy
        )
        assertTrue(
            "Grass skid vz (${grassStep.projectile.vz}) should retain more pace than Clay (${clayStep.projectile.vz})",
            grassStep.projectile.vz > clayStep.projectile.vz
        )
    }

    @Test
    fun topspinVsSlice_kicksHigherOnBounceAndUpdatesSecondBouncePrediction() {
        val topspinImpact = ProjectileState(
            x = 0f,
            y = 0.04f,
            z = 0.74f,
            vx = 0f,
            vy = -5.2f,
            vz = 1.05f,
            spinY = 0.85f,
            spinType = ShotSpinType.TOPSPIN,
            isInFlight = true,
            lastHitterTeam = CourtTeam.PLAYER,
            lastShotType = ShotType.FOREHAND,
            hasCrossedNet = true,
            predictedLandingZ = 0.74f
        )
        val sliceImpact = topspinImpact.copy(
            spinY = -0.80f,
            spinType = ShotSpinType.SLICE
        )

        val topspinBounce = CourtPhysicsEngine.step(
            projectile = topspinImpact,
            sport = CourtSport.TENNIS,
            isDoubles = false,
            dtSec = 0.016f,
            surfaceTheme = CourtSurfaceTheme.TOURNAMENT_BLUE
        )
        val sliceBounce = CourtPhysicsEngine.step(
            projectile = sliceImpact,
            sport = CourtSport.TENNIS,
            isDoubles = false,
            dtSec = 0.016f,
            surfaceTheme = CourtSurfaceTheme.TOURNAMENT_BLUE
        )

        assertEquals(1, topspinBounce.projectile.bounceCountOnSide)
        assertTrue(
            "Topspin bounce vy (${topspinBounce.projectile.vy}) should exceed slice (${sliceBounce.projectile.vy})",
            topspinBounce.projectile.vy > sliceBounce.projectile.vy
        )
        assertTrue(
            "Post-bounce predictedLandingZ (${topspinBounce.projectile.predictedLandingZ}) should project forward beyond first bounce (0.74)",
            topspinBounce.projectile.predictedLandingZ > 0.76f
        )
    }

    @Test
    fun netCordClip_dampensVelocityAndEmitsNetClippedWithoutFaulting() {
        val grazingBall = ProjectileState(
            x = 0f,
            y = CourtPhysicsEngine.TENNIS_NET_HEIGHT + 0.02f,
            z = CourtPhysicsEngine.NET_Z - 0.008f,
            vx = 0f,
            vy = 0.30f,
            vz = 1.20f,
            spinY = 0.60f,
            spinType = ShotSpinType.TOPSPIN,
            isInFlight = true,
            lastHitterTeam = CourtTeam.PLAYER,
            lastShotType = ShotType.FOREHAND,
            hasCrossedNet = false
        )

        val result = CourtPhysicsEngine.step(
            projectile = grazingBall,
            sport = CourtSport.TENNIS,
            isDoubles = false,
            dtSec = 0.016f,
            surfaceTheme = CourtSurfaceTheme.TOURNAMENT_BLUE
        )

        assertTrue(result.events.any { it is CourtPhysicsEngine.StepEvent.NetClipped })
        assertTrue(result.events.none { it is CourtPhysicsEngine.StepEvent.PointEnded })
        assertTrue(result.projectile.isInFlight)
        assertTrue(result.projectile.hasCrossedNet)
        assertTrue(result.projectile.vz < grazingBall.vz * 0.70f)
    }

    @Test
    fun racketGestureProcessor_detectsTopspinOnUpwardBrushAndSliceOnDownwardChop() {
        fun frame(t: Long, wristX: Float, wristY: Float): PoseSnapshot = PoseSnapshot(
            timestampMs = t,
            leftShoulder = JointPoint(0.40f, 0.42f, 0.95f),
            rightShoulder = JointPoint(0.60f, 0.42f, 0.95f),
            rightWrist = JointPoint(wristX, wristY, 0.95f)
        )

        // Low-to-high upward brush (wrist moves right->left AND upward in camera coords)
        val topspinProcessor = RacketGestureProcessor()
        topspinProcessor.processFrame(frame(100L, 0.68f, 0.66f), Handedness.RIGHT, 1.0f, true, false, false, false)
        topspinProcessor.processFrame(frame(135L, 0.56f, 0.56f), Handedness.RIGHT, 1.0f, true, false, false, false)
        val topspinRes = topspinProcessor.processFrame(frame(170L, 0.42f, 0.44f), Handedness.RIGHT, 1.0f, true, false, false, false)
        assertNotNull(topspinRes.swing)
        assertEquals(ShotSpinType.TOPSPIN, topspinRes.swing?.spinType)
        assertTrue((topspinRes.swing?.spinY ?: 0f) > 0.3f)

        // High-to-low downward chop below shoulder -> Slice
        val sliceProcessor = RacketGestureProcessor()
        sliceProcessor.processFrame(frame(100L, 0.66f, 0.46f), Handedness.RIGHT, 1.0f, true, false, false, false)
        sliceProcessor.processFrame(frame(135L, 0.54f, 0.56f), Handedness.RIGHT, 1.0f, true, false, false, false)
        val sliceRes = sliceProcessor.processFrame(frame(170L, 0.40f, 0.66f), Handedness.RIGHT, 1.0f, true, false, false, false)
        assertNotNull(sliceRes.swing)
        assertEquals(ShotSpinType.SLICE, sliceRes.swing?.spinType)
        assertTrue((sliceRes.swing?.spinY ?: 0f) < -0.3f)
    }

    @Test
    fun badmintonClear_exhibitsQuadraticAirDragAndSteepParachuteDrop() {
        var proj = CourtPhysicsEngine.launchShot(
            sport = CourtSport.BADMINTON,
            hitterTeam = CourtTeam.PLAYER,
            startX = 0f,
            startY = 0.85f,
            startZ = 0.12f,
            impulse = RacketSwingImpulse(
                aimX = 0.1f,
                speedNorm = 0.90f,
                shotType = ShotType.LOB_CLEAR,
                spinY = 0.32f,
                spinType = ShotSpinType.TOPSPIN
            ),
            timingRating = SwingTimingRating.PERFECT,
            isDoubles = false,
            isServe = false
        )
        val initialVz = proj.vz
        var maxY = proj.y
        var landedZ = proj.z
        var finalVz = proj.vz
        for (i in 0 until 150) {
            val res = CourtPhysicsEngine.step(
                projectile = proj,
                sport = CourtSport.BADMINTON,
                isDoubles = false,
                dtSec = 0.016f
            )
            proj = res.projectile
            if (proj.y > maxY) maxY = proj.y
            val ended = res.events.filterIsInstance<CourtPhysicsEngine.StepEvent.PointEnded>().firstOrNull()
            if (ended != null) {
                landedZ = ended.impactZ
                finalVz = proj.vz
                break
            }
        }
        assertTrue("Expected high clear apex > 2.2m (got $maxY)", maxY > 2.2f)
        assertTrue("Expected clear to cross net and land deep (got $landedZ)", landedZ in 0.72f..1.02f)
        assertTrue(
            "Expected shuttlecock horizontal speed to drop dramatically via quadratic drag (init=$initialVz, final=$finalVz)",
            finalVz < initialVz * 0.35f
        )
    }

    @Test
    fun badmintonServe_shortServeLandsShallowAndFlickServeLandsDeep() {
        val shortServe = CourtPhysicsEngine.launchShot(
            sport = CourtSport.BADMINTON,
            hitterTeam = CourtTeam.PLAYER,
            startX = 0.25f,
            startY = 0.95f,
            startZ = 0.22f,
            impulse = RacketSwingImpulse(
                aimX = -0.35f,
                speedNorm = 0.56f,
                shotType = ShotType.SERVE,
                spinY = -0.35f,
                spinType = ShotSpinType.SLICE
            ),
            timingRating = SwingTimingRating.NICE,
            isDoubles = false,
            isServe = true
        )
        val flickServe = CourtPhysicsEngine.launchShot(
            sport = CourtSport.BADMINTON,
            hitterTeam = CourtTeam.PLAYER,
            startX = 0.25f,
            startY = 0.95f,
            startZ = 0.22f,
            impulse = RacketSwingImpulse(
                aimX = -0.35f,
                speedNorm = 0.90f,
                shotType = ShotType.SERVE,
                spinY = 0.35f,
                spinType = ShotSpinType.TOPSPIN
            ),
            timingRating = SwingTimingRating.NICE,
            isDoubles = false,
            isServe = true
        )

        assertTrue(
            "Short serve should land near front service court (${shortServe.predictedLandingZ})",
            shortServe.predictedLandingZ in 0.58f..0.73f
        )
        assertTrue(
            "Flick serve should land deeper than short serve (flick=${flickServe.predictedLandingZ}, short=${shortServe.predictedLandingZ})",
            flickServe.predictedLandingZ > shortServe.predictedLandingZ + 0.10f
        )
    }

    @Test
    fun badmintonNetTumble_dampensShuttleAndDropsShort() {
        val grazingShuttle = ProjectileState(
            x = 0f,
            y = CourtPhysicsEngine.BADMINTON_NET_HEIGHT + 0.02f,
            z = CourtPhysicsEngine.NET_Z - 0.008f,
            vx = 0f,
            vy = 0.20f,
            vz = 1.60f,
            isInFlight = true,
            lastHitterTeam = CourtTeam.PLAYER,
            lastShotType = ShotType.DROP_SHOT,
            hasCrossedNet = false
        )

        val result = CourtPhysicsEngine.step(
            projectile = grazingShuttle,
            sport = CourtSport.BADMINTON,
            isDoubles = false,
            dtSec = 0.016f
        )

        assertTrue(result.events.any { it is CourtPhysicsEngine.StepEvent.NetClipped })
        assertTrue(result.events.none { it is CourtPhysicsEngine.StepEvent.PointEnded })
        assertTrue(result.projectile.hasCrossedNet)
        assertTrue(result.projectile.vz < grazingShuttle.vz * 0.55f)
    }

    @Test
    fun racketGestureProcessor_badmintonDetectsClearDropAndSmash() {
        fun frame(t: Long, wristX: Float, wristY: Float): PoseSnapshot = PoseSnapshot(
            timestampMs = t,
            leftShoulder = JointPoint(0.40f, 0.42f, 0.95f),
            rightShoulder = JointPoint(0.60f, 0.42f, 0.95f),
            rightWrist = JointPoint(wristX, wristY, 0.95f)
        )

        // Upward lift -> High Clear
        val clearProc = RacketGestureProcessor()
        clearProc.processFrame(frame(100L, 0.55f, 0.68f), Handedness.RIGHT, 1.0f, true, false, false, false, sport = CourtSport.BADMINTON)
        clearProc.processFrame(frame(135L, 0.52f, 0.56f), Handedness.RIGHT, 1.0f, true, false, false, false, sport = CourtSport.BADMINTON)
        val clearRes = clearProc.processFrame(frame(170L, 0.49f, 0.42f), Handedness.RIGHT, 1.0f, true, false, false, false, sport = CourtSport.BADMINTON)
        assertEquals(ShotType.LOB_CLEAR, clearRes.swing?.shotType)

        // Fast overhead downward whip -> Smash
        val smashProc = RacketGestureProcessor()
        smashProc.processFrame(frame(100L, 0.58f, 0.22f), Handedness.RIGHT, 1.0f, true, true, false, false, sport = CourtSport.BADMINTON)
        smashProc.processFrame(frame(135L, 0.54f, 0.34f), Handedness.RIGHT, 1.0f, true, true, false, false, sport = CourtSport.BADMINTON)
        val smashRes = smashProc.processFrame(frame(170L, 0.48f, 0.48f), Handedness.RIGHT, 1.0f, true, true, false, false, sport = CourtSport.BADMINTON)
        assertEquals(ShotType.SMASH, smashRes.swing?.shotType)
    }

    @Test
    fun tennisAndBadmintonReturns_haveRealisticPlayableFlightTime() {
        val tennisReturn = CourtPhysicsEngine.launchShot(
            sport = CourtSport.TENNIS,
            hitterTeam = CourtTeam.OPPONENT,
            startX = 0f,
            startY = 0.95f,
            startZ = 0.88f,
            impulse = RacketSwingImpulse(
                aimX = 0.15f,
                speedNorm = 0.82f,
                shotType = ShotType.FOREHAND,
                spinY = 0.30f,
                spinType = ShotSpinType.TOPSPIN
            ),
            timingRating = SwingTimingRating.NICE,
            isDoubles = false,
            isServe = false
        )
        // After 0.50s (31 * 0.016s), a normal tennis groundstroke should still be in flight before reaching the near baseline
        var tennisProj = tennisReturn
        repeat(31) {
            tennisProj = CourtPhysicsEngine.step(
                projectile = tennisProj,
                sport = CourtSport.TENNIS,
                isDoubles = false,
                dtSec = 0.016f
            ).projectile
        }
        assertTrue("Tennis return should still be in flight at 0.50s (z=${tennisProj.z})", tennisProj.isInFlight && tennisProj.z > 0.25f)

        val badmintonDrive = CourtPhysicsEngine.launchShot(
            sport = CourtSport.BADMINTON,
            hitterTeam = CourtTeam.OPPONENT,
            startX = 0f,
            startY = 1.25f,
            startZ = 0.82f,
            impulse = RacketSwingImpulse(
                aimX = -0.15f,
                speedNorm = 0.82f,
                shotType = ShotType.FOREHAND,
                spinY = 0.10f,
                spinType = ShotSpinType.FLAT
            ),
            timingRating = SwingTimingRating.NICE,
            isDoubles = false,
            isServe = false
        )
        var shuttleProj = badmintonDrive
        repeat(31) {
            shuttleProj = CourtPhysicsEngine.step(
                projectile = shuttleProj,
                sport = CourtSport.BADMINTON,
                isDoubles = false,
                dtSec = 0.016f
            ).projectile
        }
        assertTrue("Badminton return should still be in flight at 0.50s (z=${shuttleProj.z})", shuttleProj.isInFlight && shuttleProj.z > 0.20f)
    }
}
