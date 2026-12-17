package com.kodersoft.games.skyglider

import kotlin.math.hypot
import kotlin.math.sin

object SkyGliderPhysics {
    const val BASE_SPEED_KTS = 140f
    const val BOOST_SPEED_KTS = 225f
    const val RING_HIT_Z = 0.12f

    fun stepGlider(
        glider: GliderState,
        bankRad: Float,
        pitchInput: Float,
        windX: Float,
        dtSec: Float
    ): GliderState {
        val nextBoost = (glider.boostRemainingSec - dtSec).coerceAtLeast(0f)
        val targetSpeed = if (nextBoost > 0f) BOOST_SPEED_KTS else BASE_SPEED_KTS
        val speed = glider.speedKts + (targetSpeed - glider.speedKts) * (dtSec * 4f).coerceIn(0f, 1f)

        val vx = bankRad * 0.65f + windX * 0.14f
        val vy = -pitchInput * 0.55f
        val nextX = (glider.x + vx * dtSec).coerceIn(0.10f, 0.90f)
        val nextY = (glider.y + vy * dtSec).coerceIn(0.14f, 0.86f)

        return glider.copy(
            x = nextX,
            y = nextY,
            bankRad = bankRad,
            pitchInput = pitchInput,
            speedKts = speed,
            boostRemainingSec = nextBoost
        )
    }

    fun advanceRing(ring: SkyRing, speedKts: Float, elapsedSec: Float, dtSec: Float): SkyRing {
        val zSpeed = (speedKts / BASE_SPEED_KTS) * 0.85f
        val nextZ = ring.z - zSpeed * dtSec
        val sway = if (ring.moveAmpX > 0f) sin(elapsedSec * 2.1f + ring.movePhase) * ring.moveAmpX else 0f
        val nextX = (ring.x + sway * dtSec).coerceIn(0.18f, 0.82f)
        return ring.copy(z = nextZ, x = nextX)
    }

    fun checkRingPass(glider: GliderState, ring: SkyRing): Boolean {
        if (ring.z > RING_HIT_Z || ring.z < -0.08f) return false
        val dist = hypot(glider.x - ring.x, glider.y - ring.y)
        return dist <= ring.radius + 0.04f
    }

    fun scoreForRing(combo: Int, isGolden: Boolean): Int {
        val base = if (isGolden) 200 else 100
        val multiplier = 1 + (combo.coerceAtMost(8) / 2)
        return base * multiplier
    }
}
