package com.kodersoft.games.skyalphabet

import kotlin.math.hypot

object SkyAlphabetPhysics {
    const val GRAVITY = 0.42f
    const val FLAP_IMPULSE = -0.36f
    const val CLOUD_HIT_RADIUS = 0.11f

    val cvcWords = listOf("CAT", "DOG", "SUN", "HAT", "PIG", "BUG", "FOX", "MAP")

    fun stepFlyer(x: Float, y: Float, vy: Float, steerX: Float, flapped: Boolean, dtSec: Float): Triple<Float, Float, Float> {
        val nextVy = if (flapped) FLAP_IMPULSE else (vy + GRAVITY * dtSec).coerceIn(-0.6f, 0.5f)
        val nextY = (y + nextVy * dtSec).coerceIn(0.14f, 0.86f)
        val nextX = (x + (steerX - x) * (dtSec * 6f).coerceIn(0f, 1f)).coerceIn(0.12f, 0.88f)
        return Triple(nextX, nextY, nextVy)
    }

    fun isCloudHit(flyerX: Float, flyerY: Float, cloud: LetterCloud): Boolean {
        return hypot(flyerX - cloud.x, flyerY - cloud.y) <= CLOUD_HIT_RADIUS
    }
}
