package com.kodersoft.games.hoopstreak

import kotlin.math.abs
import kotlin.math.sin

object HoopStreakPhysics {
    const val DURATION_SEC = 60f
    const val RIM_RADIUS_X = 0.085f
    const val RIM_RADIUS_Y = 0.085f

    fun hoopXForElapsed(elapsedSec: Float): Float {
        if (elapsedSec < 30f) return 0.50f
        return 0.50f + 0.22f * sin((elapsedSec - 30f) * 1.4f)
    }

    fun isMoneyBallShot(shotIndex: Int): Boolean = shotIndex > 0 && shotIndex % 5 == 0

    fun pointsForMake(isMoneyBall: Boolean, nextStreak: Int): Int {
        val base = if (isMoneyBall) 4 else 2
        val onFireMult = if (nextStreak >= 3) 2 else 1
        return base * onFireMult
    }

    fun advanceBall(ball: HoopBall, dtSec: Float): HoopBall {
        return ball.copy(
            x = (ball.x + ball.vx * dtSec).coerceIn(0.05f, 0.95f),
            y = (ball.y + ball.vy * dtSec).coerceIn(0.05f, 0.95f),
            vy = ball.vy + 0.95f * dtSec,
            z = ball.z + ball.vz * dtSec
        )
    }

    fun isSwish(ballX: Float, ballY: Float, hoopX: Float, hoopY: Float): Boolean {
        return abs(ballX - hoopX) <= RIM_RADIUS_X && abs(ballY - hoopY) <= RIM_RADIUS_Y
    }
}
