package com.kodersoft.games.puddlehopper

import kotlin.math.hypot

object PuddleHopperPhysics {
    const val BUBBLE_POP_RADIUS = 0.11f

    fun stepBubble(bubble: FloatingBubble, dtSec: Float): FloatingBubble {
        return bubble.copy(y = bubble.y + bubble.vy * dtSec)
    }

    fun isBubblePopped(bubble: FloatingBubble, handX: Float, handY: Float): Boolean {
        return hypot(bubble.x - handX, bubble.y - handY) <= BUBBLE_POP_RADIUS
    }

    fun scoreSplash(combo: Int): Int {
        return 50 + (combo.coerceAtMost(8) * 15)
    }
}
