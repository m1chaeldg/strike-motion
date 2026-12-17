package com.kodersoft.games.turbosprint

import kotlin.math.abs
import kotlin.random.Random

data class TurboStepResult(
    val collectedRing: Boolean = false,
    val hitSpeedPad: Boolean = false,
    val hitLaser: Boolean = false,
    val raceFinished: Boolean = false
)

object TurboSprintPhysics {
    fun laneToX(lane: Int): Float = when (lane.coerceIn(0, 2)) {
        0 -> 0.22f
        1 -> 0.50f
        else -> 0.78f
    }

    fun spawnItem(id: Long, random: Random): TurboTrackItem {
        val lane = random.nextInt(3)
        val roll = random.nextFloat()
        val kind = when {
            roll < 0.48f -> "RING"
            roll < 0.68f -> "SPEED_PAD"
            roll < 0.88f -> "LASER"
            else -> "RIVAL"
        }
        return TurboTrackItem(id = id, lane = lane, y = -0.08f, kind = kind)
    }

    fun stepFrame(
        state: TurboSprintUiState,
        dt: Float,
        random: Random,
        nextId: () -> Long
    ): Pair<TurboSprintUiState, TurboStepResult> {
        val nextAir = (state.airTimer - dt).coerceAtLeast(0f)
        val nextTurbo = (state.turboTimer - dt).coerceAtLeast(0f)
        val baseSpeed = if (nextTurbo > 0f) 0.88f else (0.50f + state.distanceMeters / 6000f).coerceAtMost(0.78f)
        val nextDist = state.distanceMeters + (baseSpeed * 42f * dt).toInt().coerceAtLeast(1)

        if (state.setup.mode == TurboSprintMode.RIVAL_RACE && nextDist >= state.targetDistanceMeters) {
            return state.copy(
                distanceMeters = state.targetDistanceMeters,
                phase = TurboSprintPhase.GAME_OVER,
                calloutText = "FINISH!"
            ) to TurboStepResult(raceFinished = true)
        }

        val acc = TurboAcc(state.rings, state.boostMeter, state.p1Score, nextTurbo, state.calloutText)
        val remaining = advanceItems(state, baseSpeed * dt, nextAir, acc, random, nextId)
        val ended = state.setup.mode == TurboSprintMode.ENDLESS_SPRINT && acc.hitLaser && state.rings <= 0
        val placement = if (acc.score > 900 || nextTurbo > 0f) 1 else 2
        val p2Score = if (state.setup.mode.isTwoPlayer && state.p2Pose == null && random.nextFloat() < dt * 2f) {
            state.p2Score + 30
        } else {
            state.p2Score
        }

        return state.copy(
            airTimer = nextAir,
            turboTimer = acc.turboTimer,
            boostMeter = acc.boostMeter,
            rings = acc.rings,
            distanceMeters = nextDist,
            placement = placement,
            p1Score = acc.score + if (nextTurbo > 0f) 5 else 2,
            p2Score = p2Score,
            items = remaining,
            phase = if (ended) TurboSprintPhase.GAME_OVER else state.phase,
            calloutText = if (ended) "WIPED OUT!" else acc.callout
        ) to TurboStepResult(
            collectedRing = acc.collectedRing,
            hitSpeedPad = acc.hitSpeedPad,
            hitLaser = acc.hitLaser,
            raceFinished = ended
        )
    }

    private data class TurboAcc(
        var rings: Int,
        var boostMeter: Float,
        var score: Int,
        var turboTimer: Float,
        var callout: String?,
        var collectedRing: Boolean = false,
        var hitSpeedPad: Boolean = false,
        var hitLaser: Boolean = false
    )

    private fun advanceItems(
        state: TurboSprintUiState,
        dy: Float,
        air: Float,
        acc: TurboAcc,
        random: Random,
        nextId: () -> Long
    ): List<TurboTrackItem> {
        val remaining = mutableListOf<TurboTrackItem>()
        for (item in state.items) {
            val ny = item.y + dy
            if (ny > 1.06f) continue
            if (item.lane == state.lane && abs(ny - 0.78f) < 0.065f) {
                when (item.kind) {
                    "RING" -> {
                        acc.rings++
                        acc.boostMeter = (acc.boostMeter + 0.22f).coerceAtMost(1f)
                        acc.score += 50
                        acc.collectedRing = true
                        acc.callout = "RING +50!"
                    }
                    "SPEED_PAD" -> {
                        acc.turboTimer = maxOf(acc.turboTimer, 1.4f)
                        acc.score += 100
                        acc.hitSpeedPad = true
                        acc.callout = "SPEED PAD!"
                    }
                    else -> if (acc.turboTimer <= 0f && air <= 0f) {
                        acc.rings = (acc.rings - 3).coerceAtLeast(0)
                        acc.hitLaser = true
                        acc.callout = "LASER HIT!"
                    } else {
                        acc.score += 40
                    }
                }
            } else {
                remaining.add(item.copy(y = ny))
            }
        }
        if (remaining.size < 4 && (remaining.isEmpty() || remaining.minOf { it.y } > 0.24f)) {
            remaining.add(spawnItem(nextId(), random))
        }
        return remaining
    }
}
