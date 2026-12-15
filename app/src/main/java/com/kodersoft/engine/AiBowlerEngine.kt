package com.kodersoft.engine

import com.kodersoft.model.AiSkillLevel
import com.kodersoft.model.LaneObstacle
import com.kodersoft.model.ObstacleType
import com.kodersoft.model.PinState
import com.kodersoft.model.ThrowImpulse
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Generates realistic AI bowling throws using Gaussian noise on aim (σ 3.0°/1.8°/0.9°)
 * and speed (σ 0.8/0.5/0.3 m/s), targeting Easy ~120, Normal ~170, Hard ~220 averages
 * when executed through the exact same BowlingPhysicsEngine.
 */
object AiBowlerEngine {

    fun computeThrow(
        skill: AiSkillLevel,
        standingPins: List<PinState>,
        obstacles: List<LaneObstacle>,
        random: Random = Random.Default
    ): ThrowImpulse {
        val activePins = standingPins.filter { it.isStanding }
        val isFullRack = activePins.size == 10

        val targetX = when {
            isFullRack -> 0.075f // Classic right-handed 1-3 strike pocket
            activePins.isNotEmpty() -> activePins.map { it.x }.average().toFloat().coerceIn(-0.42f, 0.42f)
            else -> 0f
        }

        // Base speed in m/s + Gaussian noise (σ 0.8 / 0.5 / 0.3 m/s)
        val baseSpeedMps = when (skill) {
            AiSkillLevel.EASY -> 6.0f
            AiSkillLevel.NORMAL -> 7.0f
            AiSkillLevel.HARD -> 7.8f
        }
        val speedMps = (baseSpeedMps + nextGaussian(random) * skill.speedSigmaMps)
            .coerceIn(BowlingPhysicsEngine.MIN_SPEED_MPS, BowlingPhysicsEngine.MAX_SPEED_MPS)

        // Check if a solid obstacle blocks the center line (e.g. Block, Post, Spinner)
        val centerBlocked = obstacles.any {
            it.type != ObstacleType.CONVEYOR &&
                it.type != ObstacleType.BOOST_PAD &&
                abs(it.x) < 0.18f
        }

        val startAimX: Float
        val spin: Float

        if (centerBlocked && skill != AiSkillLevel.EASY) {
            // Skilled bots start wide and curve around center posts/blocks using oil hook
            val goRight = if (random.nextBoolean()) 1f else -1f
            startAimX = (goRight * 0.28f).coerceIn(-0.38f, 0.38f)
            spin = (-goRight * (0.60f + random.nextFloat() * 0.25f)).coerceIn(-0.95f, 0.95f)
        } else {
            val baseSpin = when (skill) {
                AiSkillLevel.EASY -> (nextGaussian(random) * 0.18f).coerceIn(-0.45f, 0.45f)
                AiSkillLevel.NORMAL -> (-0.28f + nextGaussian(random) * 0.08f).coerceIn(-0.85f, 0.85f)
                AiSkillLevel.HARD -> (-0.36f + nextGaussian(random) * 0.04f).coerceIn(-0.95f, 0.95f)
            }
            // Start slightly right to let late dry-board hook bring the ball into the pocket
            val estimatedHookDrift = estimateLateralHookDrift(baseSpin, speedMps)
            startAimX = (targetX - estimatedHookDrift * 0.55f).coerceIn(-0.36f, 0.36f)
            spin = baseSpin
        }

        // Compute ideal straight aim angle from startAimX to compensated target, then add Gaussian aim noise
        val estimatedHookDrift = estimateLateralHookDrift(spin, speedMps)
        val idealDx = (targetX - estimatedHookDrift) - startAimX
        val idealAngleRad = atan2(idealDx.toDouble(), BowlingPhysicsEngine.HEAD_PIN_Z.toDouble()).toFloat()
        val aimNoiseDeg = nextGaussian(random) * skill.aimSigmaDeg
        val aimNoiseRad = Math.toRadians(aimNoiseDeg.toDouble()).toFloat()
        val finalAngleRad = (idealAngleRad + aimNoiseRad).coerceIn(-0.16f, 0.16f)

        return ThrowImpulse(
            aimOffsetMeters = startAimX,
            launchAngleRad = finalAngleRad,
            speedMps = speedMps,
            spinNormalized = spin,
            lungeBoostPercent = if (skill == AiSkillLevel.HARD && random.nextFloat() > 0.72f) 10 else 0
        )
    }

    /**
     * Quick analytical estimate of total lateral hook drift from z=0 to z=18.29 m
     * under the oilFactor(z) model so Normal/Hard AI bots compensate accurately.
     */
    private fun estimateLateralHookDrift(spin: Float, speedMps: Float): Float {
        var vx = 0f
        var x = 0f
        var z = 0f
        val dt = 0.05f
        while (z < BowlingPhysicsEngine.HEAD_PIN_Z) {
            vx += spin * BowlingPhysicsEngine.HOOK_STRENGTH_NORMAL * BowlingPhysicsEngine.oilFactor(z) * dt
            x += vx * dt
            z += speedMps * dt
        }
        return x
    }

    private fun nextGaussian(random: Random): Float {
        val u1 = random.nextDouble().coerceAtLeast(1e-7)
        val u2 = random.nextDouble()
        return (sqrt(-2.0 * ln(u1)) * cos(2.0 * PI * u2)).toFloat()
    }
}
