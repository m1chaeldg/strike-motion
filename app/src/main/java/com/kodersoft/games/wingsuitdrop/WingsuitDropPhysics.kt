package com.kodersoft.games.wingsuitdrop

import kotlin.math.hypot
import kotlin.random.Random

data class WingsuitStepResult(
    val hoopCleared: Boolean = false,
    val hitHazard: Boolean = false,
    val gameOver: Boolean = false
)

object WingsuitDropPhysics {
    fun spawnEntity(id: Long, random: Random): SkyHoopEntity {
        val roll = random.nextFloat()
        val kind = when {
            roll < 0.62f -> "HOOP"
            roll < 0.82f -> "BOOST"
            else -> "HAZARD"
        }
        return SkyHoopEntity(
            id = id,
            x = 0.20f + random.nextFloat() * 0.60f,
            y = 0.16f + random.nextFloat() * 0.45f,
            zDepth = 0f,
            radius = if (kind == "HAZARD") 0.06f else 0.09f,
            kind = kind
        )
    }

    fun stepFrame(
        state: WingsuitDropUiState,
        dt: Float,
        random: Random,
        nextId: () -> Long
    ): Pair<WingsuitDropUiState, WingsuitStepResult> {
        val baseMph = if (state.isTucked) 168 else 108
        val approachRate = if (state.isTucked) 0.56f else 0.36f
        val nextAlt = (state.altitudeMeters - baseMph * 0.42f * dt).coerceAtLeast(0f)
        val nextTime = if (state.setup.mode == WingsuitDropMode.HOOP_SLALOM) {
            (state.timeRemainingSec - dt).coerceAtLeast(0f)
        } else {
            state.timeRemainingSec
        }
        val ended = (state.setup.mode == WingsuitDropMode.VERTICAL_GRAND_PRIX && nextAlt <= 0f) ||
            (state.setup.mode == WingsuitDropMode.HOOP_SLALOM && nextTime <= 0f)
        if (ended) {
            return state.copy(
                altitudeMeters = nextAlt,
                timeRemainingSec = nextTime,
                phase = WingsuitDropPhase.GAME_OVER,
                calloutText = "LANDED!"
            ) to WingsuitStepResult(gameOver = true)
        }

        val acc = StepAcc(state.p1Score, state.combo, state.calloutText)
        val remaining = advanceEntities(state, approachRate * dt, acc, random, nextId)
        val p2Score = if (state.setup.mode.isTwoPlayer && state.p2Pose == null && random.nextFloat() < dt * 1.8f) {
            state.p2Score + 90
        } else {
            state.p2Score
        }

        return state.copy(
            altitudeMeters = nextAlt,
            timeRemainingSec = nextTime,
            speedMph = baseMph,
            p1Score = acc.p1Score + if (state.isTucked) 3 else 1,
            p2Score = p2Score,
            combo = acc.combo,
            entities = remaining,
            calloutText = acc.callout
        ) to WingsuitStepResult(hoopCleared = acc.hoopCleared, hitHazard = acc.hitHazard)
    }

    private data class StepAcc(
        var p1Score: Int,
        var combo: Int,
        var callout: String?,
        var hoopCleared: Boolean = false,
        var hitHazard: Boolean = false
    )

    private fun advanceEntities(
        state: WingsuitDropUiState,
        dz: Float,
        acc: StepAcc,
        random: Random,
        nextId: () -> Long
    ): List<SkyHoopEntity> {
        val remaining = mutableListOf<SkyHoopEntity>()
        for (e in state.entities) {
            val nz = e.zDepth + dz
            if (nz < 1.0f) {
                remaining.add(e.copy(zDepth = nz))
                continue
            }
            if (hypot(state.p1X - e.x, state.p1Y - e.y) <= e.radius + 0.06f) {
                when (e.kind) {
                    "HOOP" -> {
                        acc.combo++
                        acc.p1Score += 150 + acc.combo * 25
                        acc.hoopCleared = true
                        acc.callout = "HOOP x${acc.combo}!"
                    }
                    "BOOST" -> {
                        acc.p1Score += 200
                        acc.hoopCleared = true
                        acc.callout = "WIND TUNNEL +200!"
                    }
                    else -> {
                        acc.combo = 0
                        acc.hitHazard = true
                        acc.callout = "UPDRAFT HIT!"
                    }
                }
            }
        }
        if (remaining.size < 4 && (remaining.isEmpty() || remaining.minOf { it.zDepth } > 0.25f)) {
            remaining.add(spawnEntity(nextId(), random))
        }
        return remaining
    }
}
