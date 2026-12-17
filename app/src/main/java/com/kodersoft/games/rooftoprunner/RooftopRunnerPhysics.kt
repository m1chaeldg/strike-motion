package com.kodersoft.games.rooftoprunner

import kotlin.math.abs
import kotlin.random.Random

data class RooftopStepResult(
    val collectedToken: Boolean = false,
    val hitObstacle: Boolean = false,
    val gameOver: Boolean = false
)

object RooftopRunnerPhysics {
    fun laneToX(lane: Int): Float = when (lane.coerceIn(0, 2)) {
        0 -> 0.22f
        1 -> 0.50f
        else -> 0.78f
    }

    fun spawnObstacle(id: Long, random: Random): RooftopObstacle {
        val lane = random.nextInt(3)
        val roll = random.nextFloat()
        val kind = when {
            roll < 0.40f -> "TOKEN"
            roll < 0.65f -> "CHIMNEY"
            roll < 0.85f -> "CLOTHESLINE"
            else -> "GRAPPLE"
        }
        return RooftopObstacle(id = id, lane = lane, y = -0.08f, kind = kind)
    }

    fun stepFrame(
        state: RooftopRunnerUiState,
        dt: Float,
        random: Random,
        nextId: () -> Long
    ): Pair<RooftopRunnerUiState, RooftopStepResult> {
        val speed = (0.45f + (state.distanceMeters / 500) * 0.08f).coerceAtMost(0.85f)
        val nextAir = (state.airTimer - dt).coerceAtLeast(0f)
        val nextDuck = (state.duckTimer - dt).coerceAtLeast(0f)
        val nextGrapple = (state.grappleTimer - dt).coerceAtLeast(0f)
        val nextDist = state.distanceMeters + (speed * 28f * dt).toInt().coerceAtLeast(1)

        val acc = RooftopAcc(state.tokens, state.lives, state.score, state.calloutText)
        val remaining = advanceObstacles(state, speed * dt, nextAir, nextDuck, nextGrapple, acc, random, nextId)
        val ended = acc.lives <= 0

        return state.copy(
            airTimer = nextAir,
            duckTimer = nextDuck,
            grappleTimer = nextGrapple,
            distanceMeters = nextDist,
            tokens = acc.tokens,
            lives = acc.lives,
            score = acc.score + 2,
            speed = speed,
            obstacles = remaining,
            phase = if (ended) RooftopPhase.GAME_OVER else state.phase,
            calloutText = if (ended) "WIPEOUT!" else acc.callout
        ) to RooftopStepResult(
            collectedToken = acc.collectedToken,
            hitObstacle = acc.hitObstacle,
            gameOver = ended
        )
    }

    private data class RooftopAcc(
        var tokens: Int,
        var lives: Int,
        var score: Int,
        var callout: String?,
        var collectedToken: Boolean = false,
        var hitObstacle: Boolean = false
    )

    private fun advanceObstacles(
        state: RooftopRunnerUiState,
        dy: Float,
        air: Float,
        duck: Float,
        grapple: Float,
        acc: RooftopAcc,
        random: Random,
        nextId: () -> Long
    ): List<RooftopObstacle> {
        val remaining = mutableListOf<RooftopObstacle>()
        for (o in state.obstacles) {
            val ny = o.y + dy
            if (ny > 1.06f) continue
            if (o.lane == state.lane && abs(ny - 0.78f) < 0.065f) {
                when (o.kind) {
                    "TOKEN" -> {
                        acc.tokens++
                        acc.score += 50
                        acc.collectedToken = true
                        acc.callout = "TOKEN +50!"
                    }
                    "CHIMNEY" -> if (air <= 0f && grapple <= 0f) {
                        acc.lives--
                        acc.hitObstacle = true
                        acc.callout = "HIT CHIMNEY!"
                    } else {
                        acc.score += 35
                    }
                    "CLOTHESLINE" -> if (duck <= 0f && grapple <= 0f) {
                        acc.lives--
                        acc.hitObstacle = true
                        acc.callout = "DUCK!"
                    } else {
                        acc.score += 35
                    }
                    "GRAPPLE" -> if (grapple > 0f || air > 0f) {
                        acc.score += 120
                        acc.collectedToken = true
                        acc.callout = "GRAPPLE SWING +120!"
                    }
                }
            } else {
                remaining.add(o.copy(y = ny))
            }
        }
        if (remaining.size < 4 && (remaining.isEmpty() || remaining.minOf { it.y } > 0.24f)) {
            remaining.add(spawnObstacle(nextId(), random))
        }
        return remaining
    }
}
