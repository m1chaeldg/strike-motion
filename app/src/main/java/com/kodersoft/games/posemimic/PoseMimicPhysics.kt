package com.kodersoft.games.posemimic

import kotlin.math.sqrt

object PoseMimicPhysics {
    const val MATCH_THRESHOLD = 0.85f
    const val HOLD_DURATION_SEC = 0.8f

    val targetPoses: List<TargetLimbVectors> = listOf(
        TargetLimbVectors("T-Pose", -1f, 0f, 1f, 0f),
        TargetLimbVectors("Victory V", -0.7f, -0.7f, 0.7f, -0.7f),
        TargetLimbVectors("Star Reach", -0.8f, -0.6f, 0.8f, -0.6f),
        TargetLimbVectors("Right Salute", 0f, 1f, 0.7f, -0.7f),
        TargetLimbVectors("Left Salute", -0.7f, -0.7f, 0f, 1f),
        TargetLimbVectors("Disco Point", -0.8f, 0.5f, 0.7f, -0.7f),
        TargetLimbVectors("Power Guard", -0.5f, -0.8f, 0.5f, 0.8f),
        TargetLimbVectors("Low V", -0.7f, 0.7f, 0.7f, 0.7f)
    )

    fun cosineSimilarity(ax: Float, ay: Float, bx: Float, by: Float): Float {
        val magA = sqrt(ax * ax + ay * ay)
        val magB = sqrt(bx * bx + by * by)
        if (magA < 1e-4f || magB < 1e-4f) return 0f
        return ((ax * bx + ay * by) / (magA * magB)).coerceIn(-1f, 1f)
    }

    fun evaluatePoseMatch(
        leftArmDx: Float,
        leftArmDy: Float,
        rightArmDx: Float,
        rightArmDy: Float,
        target: TargetLimbVectors
    ): Float {
        val simL = cosineSimilarity(leftArmDx, leftArmDy, target.leftArmDx, target.leftArmDy)
        val simR = cosineSimilarity(rightArmDx, rightArmDy, target.rightArmDx, target.rightArmDy)
        return (((simL + simR) * 0.5f) + 1f) * 0.5f
    }
}
