package com.kodersoft.games.courtkings

import kotlin.math.abs
import kotlin.random.Random

data class CourtKingsStepResult(
    val shotMade: Boolean = false,
    val shotMissed: Boolean = false,
    val turnover: Boolean = false,
    val matchEnded: Boolean = false
)

object CourtKingsPhysics {
    const val HOOP_X = 0.50f
    const val HOOP_Y = 0.22f

    fun attemptShot(
        state: CourtKingsUiState,
        shooterIndex: Int,
        shooterX: Float,
        heat: Float,
        defenderX: Float,
        defenderContesting: Boolean,
        random: Random
    ): BallArcState {
        val isThree = abs(shooterX - HOOP_X) > 0.24f || (if (shooterIndex == 0) state.p1Y else state.p2Y) > 0.72f
        val pts = if (isThree) 3 else 2
        val baseChance = if (isThree) 0.58f else 0.76f
        val heatBonus = heat * 0.22f
        val contestPenalty = if (defenderContesting && abs(shooterX - defenderX) < 0.14f && state.ankleBrokenTimer <= 0f) {
            0.35f
        } else {
            0f
        }
        val makeProb = (baseChance + heatBonus - contestPenalty).coerceIn(0.18f, 0.96f)
        val willMake = random.nextFloat() <= makeProb
        val startY = if (shooterIndex == 0) state.p1Y else state.p2Y
        return BallArcState(
            active = true,
            shooterIndex = shooterIndex,
            x = shooterX,
            y = startY,
            startX = shooterX,
            startY = startY,
            progress = 0f,
            pointsValue = pts,
            willMake = willMake
        )
    }

    fun stepFrame(
        state: CourtKingsUiState,
        dt: Float,
        random: Random
    ): Pair<CourtKingsUiState, CourtKingsStepResult> {
        val nextAnkle = (state.ankleBrokenTimer - dt).coerceAtLeast(0f)
        val nextTime = if (state.setup.mode == CourtKingsMode.TWO_MIN_QUARTER) {
            (state.timeRemainingSec - dt).coerceAtLeast(0f)
        } else {
            state.timeRemainingSec
        }
        if (state.setup.mode == CourtKingsMode.TWO_MIN_QUARTER && nextTime <= 0f) {
            return state.copy(timeRemainingSec = 0f, phase = CourtKingsPhase.GAME_OVER, calloutText = "BUZZER!") to
                CourtKingsStepResult(matchEnded = true)
        }

        val updatedAi = stepAiDefenderOrOffense(state, dt, random)
        val arc = updatedAi.ballArc
        if (arc.active) {
            val nextProg = (arc.progress + dt * 1.45f).coerceAtMost(1f)
            val bx = arc.startX + (HOOP_X - arc.startX) * nextProg
            val by = arc.startY + (HOOP_Y - arc.startY) * nextProg - kotlin.math.sin(nextProg * kotlin.math.PI.toFloat()) * 0.16f
            if (nextProg >= 1f) {
                return resolveShotLanding(updatedAi.copy(ankleBrokenTimer = nextAnkle, timeRemainingSec = nextTime), arc)
            }
            return updatedAi.copy(
                ankleBrokenTimer = nextAnkle,
                timeRemainingSec = nextTime,
                ballArc = arc.copy(x = bx, y = by, progress = nextProg)
            ) to CourtKingsStepResult()
        }

        val nextShotClock = (updatedAi.shotClockSec - dt).coerceAtLeast(0f)
        if (nextShotClock <= 0f) {
            return updatedAi.copy(
                possessionIndex = 1 - updatedAi.possessionIndex,
                shotClockSec = 24f,
                ankleBrokenTimer = nextAnkle,
                timeRemainingSec = nextTime,
                calloutText = "SHOT CLOCK VIOLATION!"
            ) to CourtKingsStepResult(turnover = true)
        }

        return updatedAi.copy(
            shotClockSec = nextShotClock,
            ankleBrokenTimer = nextAnkle,
            timeRemainingSec = nextTime
        ) to CourtKingsStepResult()
    }

    private fun stepAiDefenderOrOffense(
        state: CourtKingsUiState,
        dt: Float,
        random: Random
    ): CourtKingsUiState {
        if (state.setup.mode.isTwoPlayer) return state
        val aiSpeed = (0.36f + state.ladderTier * 0.08f) * dt
        return if (state.possessionIndex == 0) {
            val desiredX = if (state.ankleBrokenTimer > 0f) state.p2X else state.p1X
            val nx = (state.p2X + (desiredX - state.p2X).coerceIn(-aiSpeed, aiSpeed)).coerceIn(0.20f, 0.80f)
            val contesting = abs(nx - state.p1X) < 0.12f && state.ankleBrokenTimer <= 0f
            state.copy(p2X = nx, p2Contesting = contesting)
        } else {
            val nx = (state.p2X + (HOOP_X - state.p2X).coerceIn(-aiSpeed, aiSpeed)).coerceIn(0.22f, 0.78f)
            val shouldShoot = !state.ballArc.active && state.shotClockSec < 19.5f && random.nextFloat() < dt * 1.4f
            val arc = if (shouldShoot) {
                attemptShot(state, 1, nx, state.p2Heat, state.p1X, state.p1Contesting, random)
            } else {
                state.ballArc
            }
            state.copy(p2X = nx, ballArc = arc)
        }
    }

    private fun resolveShotLanding(
        state: CourtKingsUiState,
        arc: BallArcState
    ): Pair<CourtKingsUiState, CourtKingsStepResult> {
        val made = arc.willMake
        val p1Score = state.p1Score + if (made && arc.shooterIndex == 0) arc.pointsValue else 0
        val p2Score = state.p2Score + if (made && arc.shooterIndex == 1) arc.pointsValue else 0
        val targetWin = state.setup.mode == CourtKingsMode.FIRST_TO_11 || state.setup.mode == CourtKingsMode.LOCAL_VERSUS
        val matchWon = targetWin && (p1Score >= 11 || p2Score >= 11)
        val ladderWon = state.setup.mode == CourtKingsMode.AI_LADDER && p1Score >= 7
        val nextLadder = if (ladderWon && state.ladderTier < 3) state.ladderTier + 1 else state.ladderTier
        val ladderDone = state.setup.mode == CourtKingsMode.AI_LADDER && (p2Score >= 7 || (ladderWon && state.ladderTier >= 3))
        val ended = matchWon || ladderDone

        val nextState = state.copy(
            p1Score = if (nextLadder > state.ladderTier) 0 else p1Score,
            p2Score = if (nextLadder > state.ladderTier) 0 else p2Score,
            ladderTier = nextLadder,
            possessionIndex = 1 - arc.shooterIndex,
            shotClockSec = 24f,
            ballArc = BallArcState(active = false),
            phase = if (ended) CourtKingsPhase.GAME_OVER else state.phase,
            calloutText = when {
                nextLadder > state.ladderTier -> "BOSS ${nextLadder}!"
                made && arc.pointsValue == 3 -> "SPLASH 3PT!"
                made -> "BUCKET! +${arc.pointsValue}"
                else -> "CLANK!"
            }
        )
        return nextState to CourtKingsStepResult(shotMade = made, shotMissed = !made, matchEnded = ended)
    }
}
