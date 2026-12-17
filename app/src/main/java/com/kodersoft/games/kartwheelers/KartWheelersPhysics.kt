package com.kodersoft.games.kartwheelers

import kotlin.math.abs
import kotlin.random.Random

data class KartStepResult(
    val pickedItem: Boolean = false,
    val hitBoost: Boolean = false,
    val hitHazard: Boolean = false,
    val lapCompleted: Boolean = false,
    val raceFinished: Boolean = false
)

object KartWheelersPhysics {
    fun spawnObject(id: Long, random: Random): TrackObject {
        val x = 0.22f + random.nextFloat() * 0.56f
        val roll = random.nextFloat()
        val kind = when {
            roll < 0.30f -> "BOOST_PAD"
            roll < 0.55f -> "ITEM_BOX"
            roll < 0.78f -> "OIL_SLICK"
            else -> "RIVAL"
        }
        return TrackObject(id = id, x = x, y = -0.08f, kind = kind)
    }

    fun stepFrame(
        state: KartWheelersUiState,
        dt: Float,
        random: Random,
        nextId: () -> Long
    ): Pair<KartWheelersUiState, KartStepResult> {
        val nextBoost = (state.boostTimer - dt).coerceAtLeast(0f)
        val speedKmh = if (nextBoost > 0f) 185 else 125
        val scrollRate = (speedKmh / 240f)
        val nextTime = if (state.setup.mode == KartWheelersMode.TIME_TRIAL) {
            (state.timeRemainingSec - dt).coerceAtLeast(0f)
        } else {
            state.timeRemainingSec
        }

        var nextLap = state.lap
        var nextLapProg = state.lapProgress + dt * (scrollRate * 0.14f)
        var lapDone = false
        if (nextLapProg >= 1f) {
            nextLapProg -= 1f
            nextLap++
            lapDone = true
        }
        val finished = (state.setup.mode != KartWheelersMode.TIME_TRIAL && nextLap > state.maxLaps) ||
            (state.setup.mode == KartWheelersMode.TIME_TRIAL && nextTime <= 0f)
        if (finished) {
            return state.copy(
                timeRemainingSec = nextTime,
                lap = state.maxLaps,
                phase = KartWheelersPhase.GAME_OVER,
                calloutText = "CHECKERED FLAG!"
            ) to KartStepResult(lapCompleted = lapDone, raceFinished = true)
        }

        val acc = KartStepAcc(nextBoost, state.heldItem, state.p1Score, state.calloutText)
        val remaining = advanceObjects(state, scrollRate * dt, acc, random, nextId)
        val pos = (8 - (acc.score / 250).coerceIn(0, 7)).coerceIn(1, 8)
        val p2Score = if (state.setup.mode.isTwoPlayer && state.p2Pose == null && random.nextFloat() < dt * 2f) {
            state.p2Score + 35
        } else {
            state.p2Score
        }

        return state.copy(
            timeRemainingSec = nextTime,
            lap = nextLap,
            lapProgress = nextLapProg,
            position = pos,
            speedKmh = speedKmh,
            boostTimer = acc.boostTimer,
            heldItem = acc.item,
            p1Score = acc.score + if (nextBoost > 0f) 4 else 2,
            p2Score = p2Score,
            objects = remaining,
            calloutText = if (lapDone) "LAP $nextLap!" else acc.callout
        ) to KartStepResult(
            pickedItem = acc.pickedItem,
            hitBoost = acc.hitBoost,
            hitHazard = acc.hitHazard,
            lapCompleted = lapDone
        )
    }

    private data class KartStepAcc(
        var boostTimer: Float,
        var item: KartItem,
        var score: Int,
        var callout: String?,
        var pickedItem: Boolean = false,
        var hitBoost: Boolean = false,
        var hitHazard: Boolean = false
    )

    private fun advanceObjects(
        state: KartWheelersUiState,
        dy: Float,
        acc: KartStepAcc,
        random: Random,
        nextId: () -> Long
    ): List<TrackObject> {
        val remaining = mutableListOf<TrackObject>()
        for (o in state.objects) {
            val ny = o.y + dy
            if (ny > 1.05f) continue
            if (abs(o.x - state.p1X) < 0.09f && abs(ny - 0.78f) < 0.07f) {
                when (o.kind) {
                    "BOOST_PAD" -> {
                        acc.boostTimer = 1.6f
                        acc.score += 100
                        acc.hitBoost = true
                        acc.callout = "TURBO PAD!"
                    }
                    "ITEM_BOX" -> {
                        acc.item = listOf(KartItem.TURBO, KartItem.SHIELD, KartItem.ZAP)[random.nextInt(3)]
                        acc.score += 60
                        acc.pickedItem = true
                        acc.callout = "ITEM: ${acc.item.label}!"
                    }
                    else -> {
                        acc.boostTimer = 0f
                        acc.hitHazard = true
                        acc.callout = "SPIN OUT!"
                    }
                }
            } else {
                remaining.add(o.copy(y = ny))
            }
        }
        if (remaining.size < 4 && (remaining.isEmpty() || remaining.minOf { it.y } > 0.25f)) {
            remaining.add(spawnObject(nextId(), random))
        }
        return remaining
    }
}
