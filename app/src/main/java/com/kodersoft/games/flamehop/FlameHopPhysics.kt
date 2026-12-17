package com.kodersoft.games.flamehop

import kotlin.math.abs

object FlameHopPhysics {
    const val JUMP_CLEAR_THRESHOLD_SH = 0.08f
    const val HIT_WINDOW_X = 0.045f

    fun isJumpClearing(baselineHipY: Float, currentHipY: Float): Boolean {
        return (baselineHipY - currentHipY) >= JUMP_CLEAR_THRESHOLD_SH
    }

    fun advanceSweeper(sweeper: FlameSweeper, dtSec: Float): FlameSweeper {
        return sweeper.copy(x = sweeper.x + sweeper.vx * dtSec)
    }

    fun isHazardColliding(sweeperX: Float, playerX: Float, playerJumpSh: Float): Boolean {
        return abs(sweeperX - playerX) <= HIT_WINDOW_X && playerJumpSh < JUMP_CLEAR_THRESHOLD_SH
    }
}
