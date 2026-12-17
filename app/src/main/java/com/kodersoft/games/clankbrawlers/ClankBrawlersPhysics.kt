package com.kodersoft.games.clankbrawlers

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object ClankBrawlersPhysics {
    const val ARM_LENGTH_SH = 0.16f
    const val HEAD_BUTTON_OFFSET_SH = 0.11f
    const val HEAD_BUTTON_RADIUS_SH = 0.055f
    const val SPRING_STIFFNESS = 12f

    fun stepSpringArmAngle(current: Float, target: Float, dtSec: Float): Float {
        val alpha = (SPRING_STIFFNESS * dtSec).coerceIn(0f, 1f)
        return current + (target - current) * alpha
    }

    fun fistPosition(robot: ClankRobot, isRightArm: Boolean, aspectRatio: Float): Pair<Float, Float> {
        val angle = if (isRightArm) robot.rightArmAngleRad else robot.leftArmAngleRad
        val shoulderX = robot.x + (if (isRightArm) 0.03f else -0.03f)
        val shoulderY = robot.y - 0.05f
        val fx = shoulderX + (cos(angle) * ARM_LENGTH_SH) / aspectRatio
        val fy = shoulderY + sin(angle) * ARM_LENGTH_SH
        return fx to fy
    }

    fun hitsHeadButton(fistX: Float, fistY: Float, targetBot: ClankRobot, aspectRatio: Float): Boolean {
        val headX = targetBot.x
        val headY = targetBot.y - HEAD_BUTTON_OFFSET_SH
        return hypot((fistX - headX) * aspectRatio, fistY - headY) <= HEAD_BUTTON_RADIUS_SH + 0.03f
    }

    fun hazardForRound(round: Int): ClankHazard = when ((round - 1) % 3) {
        0 -> ClankHazard.NONE
        1 -> ClankHazard.CONVEYOR
        else -> ClankHazard.LOW_GRAVITY
    }
}
