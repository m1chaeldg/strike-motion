package com.kodersoft.games.chompfrenzy

import kotlin.math.hypot

object ChompFrenzyPhysics {
    const val CHOMP_REACH_RADIUS = 0.24f
    const val PEPPER_STUN_SEC = 1.5f

    fun stepItem(item: PitItem, dtSec: Float): PitItem {
        var nx = item.x + item.vx * dtSec
        var ny = item.y + item.vy * dtSec
        var nvx = item.vx
        var nvy = item.vy
        if (nx < 0.24f || nx > 0.76f) {
            nvx = -nvx
            nx = nx.coerceIn(0.24f, 0.76f)
        }
        if (ny < 0.24f || ny > 0.76f) {
            nvy = -nvy
            ny = ny.coerceIn(0.24f, 0.76f)
        }
        return item.copy(x = nx, y = ny, vx = nvx, vy = nvy)
    }

    fun hippoMouthPosition(hippo: HippoSlot): Pair<Float, Float> {
        val ext = hippo.neckExtension.coerceIn(0f, 1f) * 0.34f
        val mx = hippo.cornerX + (0.5f - hippo.cornerX) * ext * 2.1f
        val my = hippo.cornerY + (0.5f - hippo.cornerY) * ext * 2.1f
        return mx to my
    }

    fun isSwallowed(hippo: HippoSlot, item: PitItem): Boolean {
        if (hippo.neckExtension < 0.35f || hippo.stunSec > 0f) return false
        val (mx, my) = hippoMouthPosition(hippo)
        return hypot(mx - item.x, my - item.y) <= CHOMP_REACH_RADIUS * 0.48f
    }

    fun pointsForItem(type: PitItemType): Int = when (type) {
        PitItemType.MARBLE -> 1
        PitItemType.GOLDEN -> 3
        PitItemType.PEPPER -> 0
    }
}
