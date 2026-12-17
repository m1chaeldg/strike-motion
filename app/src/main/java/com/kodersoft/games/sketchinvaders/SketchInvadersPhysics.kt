package com.kodersoft.games.sketchinvaders

import kotlin.math.hypot

object SketchInvadersPhysics {
    const val SHIP_RADIUS_SH = 0.045f
    const val ENEMY_RADIUS_SH = 0.042f
    const val BOSS_RADIUS_SH = 0.09f

    fun buildWave(wave: Int, bossRush: Boolean): List<SketchEnemy> {
        if (bossRush || wave % 3 == 0) {
            val hp = 12 + wave * 6
            return listOf(SketchEnemy(id = wave * 100L + 1L, x = 0.5f, y = 0.24f, vx = 0.14f + wave * 0.02f, hp = hp, maxHp = hp, isBoss = true))
        }
        val rows = 2 + (wave / 2).coerceAtMost(2)
        val cols = 5
        val list = mutableListOf<SketchEnemy>()
        var id = wave * 100L
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val x = 0.20f + c * 0.15f
                val y = 0.18f + r * 0.10f
                val hp = if (r == 0 && wave >= 2) 2 else 1
                list.add(SketchEnemy(id = id++, x = x, y = y, vx = 0.08f + wave * 0.015f, hp = hp, maxHp = hp))
            }
        }
        return list
    }

    fun hitsCircle(ax: Float, ay: Float, bx: Float, by: Float, radiusSh: Float, aspectRatio: Float): Boolean {
        return hypot((ax - bx) * aspectRatio, ay - by) <= radiusSh
    }
}
