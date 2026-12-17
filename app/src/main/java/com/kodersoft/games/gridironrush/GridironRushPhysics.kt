package com.kodersoft.games.gridironrush

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

data class GridironStepResult(
    val passCompleted: Boolean = false,
    val touchdown: Boolean = false,
    val flagPulled: Boolean = false,
    val gameOver: Boolean = false
)

object GridironRushPhysics {
    fun buildPlayEntities(ballOnYard: Int, random: Random): Pair<List<GridironReceiver>, List<GridironDefender>> {
        val receivers = listOf(
            GridironReceiver(0, 0.22f, 0.36f, "WR1"),
            GridironReceiver(1, 0.50f, 0.30f, "TE"),
            GridironReceiver(2, 0.78f, 0.36f, "WR2")
        )
        val defenderCount = if (ballOnYard >= 60) 4 else 3
        val defenders = List(defenderCount) { idx ->
            GridironDefender(
                id = idx + 1L,
                x = 0.20f + idx * 0.22f + random.nextFloat() * 0.05f,
                y = 0.22f + (idx % 2) * 0.14f,
                speed = 0.18f + (ballOnYard / 250f)
            )
        }
        return receivers to defenders
    }

    fun launchPass(state: GridironRushUiState, aimX: Float): GridironRushUiState {
        val nearest = state.receivers.minByOrNull { abs(it.x - aimX) } ?: GridironReceiver(1, 0.5f, 0.34f, "TE")
        return state.copy(
            playStage = GridironPlayStage.BALL_IN_AIR,
            passTargetX = nearest.x,
            passTargetY = nearest.y,
            passBallX = 0.5f,
            passBallY = 0.80f,
            passProgress = 0f,
            calloutText = "PASS TO ${nearest.label}!"
        )
    }

    fun stepFrame(
        state: GridironRushUiState,
        dt: Float,
        random: Random
    ): Pair<GridironRushUiState, GridironStepResult> {
        val nextTime = if (state.setup.mode == GridironMode.FOUR_QUARTER) {
            (state.timeRemainingSec - dt).coerceAtLeast(0f)
        } else {
            state.timeRemainingSec
        }
        if (state.setup.mode == GridironMode.FOUR_QUARTER && nextTime <= 0f) {
            if (state.quarter < 4) {
                return state.copy(quarter = state.quarter + 1, timeRemainingSec = 45f, calloutText = "Q${state.quarter + 1}!") to
                    GridironStepResult()
            }
            return state.copy(timeRemainingSec = 0f, phase = GridironPhase.GAME_OVER, calloutText = "FINAL!") to
                GridironStepResult(gameOver = true)
        }

        return when (state.playStage) {
            GridironPlayStage.QB_PASS -> stepQbStage(state.copy(timeRemainingSec = nextTime), dt)
            GridironPlayStage.BALL_IN_AIR -> stepPassInAir(state.copy(timeRemainingSec = nextTime), dt)
            GridironPlayStage.RUNNER_RUSH -> stepRunnerStage(state.copy(timeRemainingSec = nextTime), dt, random)
        }
    }

    private fun stepQbStage(state: GridironRushUiState, dt: Float): Pair<GridironRushUiState, GridironStepResult> {
        val movedReceivers = state.receivers.map { r ->
            val ny = (r.y - dt * 0.05f).coerceAtLeast(0.18f)
            r.copy(y = ny)
        }
        return state.copy(receivers = movedReceivers) to GridironStepResult()
    }

    private fun stepPassInAir(state: GridironRushUiState, dt: Float): Pair<GridironRushUiState, GridironStepResult> {
        val nextProg = (state.passProgress + dt * 2.1f).coerceAtMost(1f)
        val bx = 0.5f + (state.passTargetX - 0.5f) * nextProg
        val by = 0.80f + (state.passTargetY - 0.80f) * nextProg
        if (nextProg >= 1f) {
            return state.copy(
                playStage = GridironPlayStage.RUNNER_RUSH,
                runnerX = state.passTargetX,
                runnerY = 0.68f,
                passBallX = bx,
                passBallY = by,
                passProgress = 1f,
                calloutText = "CAUGHT! SPRINT & JUKE!"
            ) to GridironStepResult(passCompleted = true)
        }
        return state.copy(passBallX = bx, passBallY = by, passProgress = nextProg) to GridironStepResult()
    }

    private fun stepRunnerStage(
        state: GridironRushUiState,
        dt: Float,
        random: Random
    ): Pair<GridironRushUiState, GridironStepResult> {
        val nextHurdle = (state.hurdleTimer - dt).coerceAtLeast(0f)
        val advanceRate = (6f + state.sprintBoost * 10f) * dt
        val nextYard = (state.ballOnYard + advanceRate).toInt().coerceAtMost(100)
        val nextYardsToGo = (state.yardsToGo - advanceRate.toInt()).coerceAtLeast(0)

        val movedDefenders = state.defenders.map { d ->
            val dx = (state.runnerX - d.x).coerceIn(-d.speed * dt, d.speed * dt)
            val dy = (state.runnerY - d.y).coerceIn(-d.speed * dt, d.speed * dt)
            d.copy(x = (d.x + dx).coerceIn(0.10f, 0.90f), y = (d.y + dy).coerceIn(0.12f, 0.88f))
        }

        if (nextYard >= 100) {
            val (recs, defs) = buildPlayEntities(25, random)
            return state.copy(
                playStage = GridironPlayStage.QB_PASS,
                ballOnYard = 25,
                down = 1,
                yardsToGo = 10,
                score = state.score + 7,
                touchdowns = state.touchdowns + 1,
                receivers = recs,
                defenders = defs,
                hurdleTimer = 0f,
                calloutText = "TOUCHDOWN! +7"
            ) to GridironStepResult(touchdown = true)
        }

        val flagPulled = nextHurdle <= 0f && movedDefenders.any { d ->
            hypot(d.x - state.runnerX, d.y - state.runnerY) <= 0.055f
        }
        if (flagPulled) {
            val gotFirstDown = nextYardsToGo <= 0
            val nextDown = if (gotFirstDown) 1 else state.down + 1
            val turnoverOnDowns = nextDown > 4
            val resetYard = if (turnoverOnDowns) 25 else nextYard
            val (recs, defs) = buildPlayEntities(resetYard, random)
            val ended = turnoverOnDowns && state.setup.mode == GridironMode.QUICK_DRIVE
            return state.copy(
                playStage = GridironPlayStage.QB_PASS,
                down = if (turnoverOnDowns) 1 else nextDown,
                yardsToGo = if (gotFirstDown || turnoverOnDowns) 10 else nextYardsToGo.coerceAtLeast(1),
                ballOnYard = resetYard,
                score = state.score + if (gotFirstDown) 2 else 0,
                receivers = recs,
                defenders = defs,
                hurdleTimer = 0f,
                phase = if (ended) GridironPhase.GAME_OVER else state.phase,
                calloutText = when {
                    ended -> "TURNOVER ON DOWNS!"
                    gotFirstDown -> "FIRST DOWN! +2"
                    else -> "FLAG PULLED! ${nextDown}th DOWN"
                }
            ) to GridironStepResult(flagPulled = true, gameOver = ended)
        }

        return state.copy(
            ballOnYard = nextYard,
            yardsToGo = if (nextYardsToGo <= 0) 10 else nextYardsToGo,
            down = if (nextYardsToGo <= 0) 1 else state.down,
            hurdleTimer = nextHurdle,
            defenders = movedDefenders
        ) to GridironStepResult()
    }
}
