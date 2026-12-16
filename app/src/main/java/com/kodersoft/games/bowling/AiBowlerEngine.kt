package com.kodersoft.games.bowling

import com.kodersoft.core.model.AiSkillLevel
import com.kodersoft.core.model.LaneObstacle
import com.kodersoft.core.model.ObstacleType
import com.kodersoft.core.model.PinState
import com.kodersoft.core.model.ThrowImpulse
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Generates realistic AI bowling throws using Gaussian noise on aim (σ 3.0°/1.8°/0.9°)
 * and speed (σ 0.8/0.5/0.3 m/s), targeting Easy ~120, Normal ~170, Hard ~220 averages
 * when executed through the exact same BowlingPhysicsEngine.
 * Skilled bots also predict moving sliders/gates at arrival time and compensate for conveyors.
 */
object AiBowlerEngine {

    fun computeThrow(
        skill: AiSkillLevel,
        standingPins: List<PinState>,
        obstacles: List<LaneObstacle>,
        elapsedSec: Float = 0f,
        random: Random = Random.Default
    ): ThrowImpulse {
        val activePins = standingPins.filter { it.isStanding }
        val isFullRack = activePins.size == 10

        var targetX = when {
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

        // Compensate for lateral conveyor belts (Normal compensates partially, Hard nearly fully)
        val conveyorCompensationWeight = when (skill) {
            AiSkillLevel.EASY -> 0.15f
            AiSkillLevel.NORMAL -> 0.65f
            AiSkillLevel.HARD -> 0.92f
        }
        if (obstacles.isNotEmpty()) {
            var predictedConveyorShift = 0f
            obstacles.filter { it.type == ObstacleType.CONVEYOR }.forEach { conv ->
                val dwellTimeSec = ((conv.halfDepth * 2f) / speedMps.coerceAtLeast(4f)).coerceIn(0.05f, 0.65f)
                predictedConveyorShift += conv.lateralVel * dwellTimeSec
            }
            targetX = (targetX - predictedConveyorShift * conveyorCompensationWeight).coerceIn(-0.42f, 0.42f)
        }

        // Predict solid obstacles at the moment the ball will reach each obstacle's Z coordinate
        var predictedCenterBlocked = false
        var preferredClearSide = if (random.nextBoolean()) 1f else -1f

        obstacles.forEach { obs ->
            if (obs.type == ObstacleType.CONVEYOR || obs.type == ObstacleType.BOOST_PAD) return@forEach
            val arrivalTime = elapsedSec + (obs.z / speedMps.coerceAtLeast(4f))
            val predictedX = when (obs.type) {
                ObstacleType.SLIDER -> {
                    val omega = (2.0 * PI / obs.periodSec.coerceAtLeast(0.5f)).toFloat()
                    obs.baseX + obs.amplitude * sin(arrivalTime * omega + obs.phaseOffset)
                }
                else -> obs.x
            }
            val blocksCenter = when (obs.type) {
                ObstacleType.GATE_PAIR -> {
                    val omega = (2.0 * PI / obs.periodSec.coerceAtLeast(0.5f)).toFloat()
                    val openFactor = 0.5f + 0.5f * sin(arrivalTime * omega + obs.phaseOffset)
                    val predictedGap = obs.gapWidth * (0.28f + 0.72f * openFactor)
                    predictedGap < 0.28f
                }
                else -> abs(predictedX) < (obs.halfWidth + 0.12f)
            }
            if (blocksCenter) {
                predictedCenterBlocked = true
                // Bias around the wider open side of the predicted obstacle
                preferredClearSide = if (predictedX >= 0f) -1f else 1f
            }
        }

        val startAimX: Float
        val spin: Float

        if (predictedCenterBlocked && skill != AiSkillLevel.EASY) {
            // Skilled bots start wide on the clearer side and curve around predicted blocks/sliders
            startAimX = (preferredClearSide * 0.30f).coerceIn(-0.38f, 0.38f)
            spin = (-preferredClearSide * (0.62f + random.nextFloat() * 0.22f)).coerceIn(-0.95f, 0.95f)
        } else {
            val baseSpin = when (skill) {
                AiSkillLevel.EASY -> (nextGaussian(random) * 0.18f).coerceIn(-0.45f, 0.45f)
                AiSkillLevel.NORMAL -> (-0.28f + nextGaussian(random) * 0.08f).coerceIn(-0.85f, 0.85f)
                AiSkillLevel.HARD -> (-0.36f + nextGaussian(random) * 0.04f).coerceIn(-0.95f, 0.95f)
            }
            val estimatedHookDrift = estimateLateralHookDrift(baseSpin, speedMps)
            startAimX = (targetX - estimatedHookDrift * 0.55f).coerceIn(-0.36f, 0.36f)
            spin = baseSpin
        }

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
