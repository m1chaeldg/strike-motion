package com.kodersoft.games.neongrind

import kotlin.math.abs
import kotlin.random.Random

data class NeonStepResult(
    val grindScored: Boolean = false,
    val hitHazard: Boolean = false,
    val gameOver: Boolean = false
)

object NeonGrindPhysics {
    fun spawnItem(id: Long, random: Random): GrindRailItem {
        val laneX = listOf(0.22f, 0.50f, 0.78f)[random.nextInt(3)]
        val hazard = random.nextFloat() < 0.25f
        return GrindRailItem(id = id, x = laneX, y = -0.10f, length = 0.16f, isHazard = hazard)
    }

    fun stepFrame(
        state: NeonGrindUiState,
        dt: Float,
        random: Random,
        nextId: () -> Long
    ): Pair<NeonGrindUiState, NeonStepResult> {
        val nextTime = (state.timeRemainingSec - dt).coerceAtLeast(0f)
        if (nextTime <= 0f) {
            return state.copy(timeRemainingSec = 0f, phase = NeonGrindPhase.GAME_OVER, calloutText = "TIME UP!") to
                NeonStepResult(gameOver = true)
        }

        val speed = (state.scrollSpeed + (60f - nextTime) * 0.004f).coerceAtMost(0.75f)
        val nextAir = (state.p1AirTimer - dt).coerceAtLeast(0f)
        val moved = state.rails.map { it.copy(y = it.y + speed * dt) }.filter { it.y < 1.15f }.toMutableList()
        if (moved.size < 4 && (moved.isEmpty() || moved.minOf { it.y } > 0.22f)) {
            moved.add(spawnItem(nextId(), random))
        }

        var grinding = false
        var grindScored = false
        var hitHazard = false
        var p1Score = state.p1Score
        var combo = state.combo
        var callout = state.calloutText

        for (item in moved) {
            if (abs(item.x - state.p1X) < 0.11f && abs(item.y - 0.76f) < 0.08f) {
                if (item.isHazard && nextAir <= 0f) {
                    combo = 0
                    hitHazard = true
                    callout = "WIPEOUT!"
                } else if (!item.isHazard) {
                    grinding = true
                    combo++
                    p1Score += (12 + combo * 2)
                    grindScored = true
                    callout = "NEON GRIND x$combo!"
                }
            }
        }

        val nextTrail = (state.inkTrail.map { (x, y) -> x to (y + speed * dt) }.filter { it.second < 1.0f } +
            (state.p1X to 0.76f)).takeLast(18)
        val cov = ((p1Score / 45).coerceIn(0, 100))
        val p2Score = if (state.setup.mode.isTwoPlayer && state.p2Pose == null) {
            state.p2Score + if (random.nextFloat() < dt * 2.5f) 18 else 0
        } else {
            state.p2Score
        }

        return state.copy(
            timeRemainingSec = nextTime,
            p1AirTimer = nextAir,
            p1Grinding = grinding,
            p1Score = p1Score + 1,
            p2Score = p2Score,
            combo = combo,
            paintCoveragePct = cov,
            scrollSpeed = speed,
            rails = moved,
            inkTrail = nextTrail,
            calloutText = callout
        ) to NeonStepResult(grindScored = grindScored, hitHazard = hitHazard)
    }
}
