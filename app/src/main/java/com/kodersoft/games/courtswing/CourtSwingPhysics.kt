package com.kodersoft.games.courtswing

import kotlin.math.abs
import kotlin.random.Random

data class CourtStepResult(
    val bounced: Boolean = false,
    val pointWinner: Int? = null,
    val gameWinner: Int? = null,
    val matchEnded: Boolean = false
)

object CourtSwingPhysics {
    const val TOP_BASELINE = 0.18f
    const val BOTTOM_BASELINE = 0.84f
    const val NET_Y = 0.50f

    fun serveBall(
        playerIndex: Int,
        playerX: Float,
        aimX: Float,
        shotType: CourtSwingShotType
    ): TennisBallState {
        val towardTop = playerIndex == 0
        val startY = if (towardTop) BOTTOM_BASELINE - 0.04f else TOP_BASELINE + 0.04f
        val targetY = if (towardTop) 0.28f else 0.72f
        val targetX = aimX.coerceIn(0.20f, 0.80f)
        val vy = (if (towardTop) -0.78f else 0.78f) * shotType.speedMult
        val vx = (targetX - playerX) * 0.95f
        return TennisBallState(
            x = playerX,
            y = startY,
            z = 0.65f,
            vx = vx,
            vy = vy,
            vz = -0.5f,
            movingTowardTop = towardTop,
            inPlay = true,
            bounceTargetX = targetX,
            bounceTargetY = targetY,
            trail = listOf(playerX to startY)
        )
    }

    fun tryReturnShot(
        state: CourtSwingUiState,
        playerIndex: Int,
        aimX: Float,
        shotType: CourtSwingShotType
    ): TennisBallState? {
        val ball = state.ball
        if (!ball.inPlay) return null
        val isPlayerSide = (playerIndex == 0 && !ball.movingTowardTop && ball.y >= 0.58f) ||
            (playerIndex == 1 && ball.movingTowardTop && ball.y <= 0.42f)
        if (!isPlayerSide) return null

        val px = if (playerIndex == 0) state.p1X else state.p2X
        if (abs(ball.x - px) > 0.24f) return null

        val towardTop = playerIndex == 0
        val rallyBoost = (1f + state.rallyCount * 0.025f).coerceAtMost(1.45f)
        val targetX = aimX.coerceIn(0.18f, 0.82f)
        val targetY = if (towardTop) 0.24f else 0.76f
        val vy = (if (towardTop) -0.74f else 0.74f) * shotType.speedMult * rallyBoost
        val vx = (targetX - ball.x) * 1.15f * rallyBoost
        return ball.copy(
            vx = vx,
            vy = vy,
            vz = 0.85f,
            movingTowardTop = towardTop,
            bounceTargetX = targetX,
            bounceTargetY = targetY
        )
    }

    fun stepFrame(
        state: CourtSwingUiState,
        dt: Float,
        random: Random
    ): Pair<CourtSwingUiState, CourtStepResult> {
        val ball = state.ball
        if (!ball.inPlay) return state to CourtStepResult()

        val nx = ball.x + ball.vx * dt
        val ny = ball.y + ball.vy * dt
        var nz = ball.z + ball.vz * dt
        var nvz = ball.vz - 1.7f * dt
        var bounced = false
        if (nz <= 0f) {
            nz = 0f
            nvz = 0.55f
            bounced = true
        }
        val movedBall = ball.copy(
            x = nx.coerceIn(0.08f, 0.92f),
            y = ny,
            z = nz,
            vz = nvz,
            trail = (ball.trail + (nx to ny)).takeLast(10)
        )

        var nextP2X = state.p2X
        if (!state.setup.mode.isTwoPlayer) {
            val aiSpeed = (0.42f + state.roundNumber * 0.1f + state.rallyCount * 0.01f) * dt
            val targetX = if (movedBall.movingTowardTop) movedBall.x else 0.5f
            nextP2X = (state.p2X + (targetX - state.p2X).coerceIn(-aiSpeed, aiSpeed)).coerceIn(0.20f, 0.80f)
        }

        // AI auto-return when ball reaches top court
        if (!state.setup.mode.isTwoPlayer && movedBall.movingTowardTop && movedBall.y <= TOP_BASELINE + 0.06f) {
            if (abs(movedBall.x - nextP2X) <= 0.16f) {
                val aiAim = 0.22f + random.nextFloat() * 0.56f
                val returned = tryReturnShot(state.copy(p2X = nextP2X, ball = movedBall), 1, aiAim, CourtSwingShotType.FOREHAND)
                if (returned != null) {
                    return state.copy(
                        p2X = nextP2X,
                        ball = returned,
                        rallyCount = state.rallyCount + 1,
                        bestRally = maxOf(state.bestRally, state.rallyCount + 1)
                    ) to CourtStepResult(bounced = bounced)
                }
            }
        }

        if (ny < TOP_BASELINE - 0.06f) {
            return applyPointWon(state.copy(p2X = nextP2X), winner = 0)
        }
        if (ny > BOTTOM_BASELINE + 0.06f) {
            return applyPointWon(state.copy(p2X = nextP2X), winner = 1)
        }

        return state.copy(p2X = nextP2X, ball = movedBall) to CourtStepResult(bounced = bounced)
    }

    private fun applyPointWon(
        state: CourtSwingUiState,
        winner: Int
    ): Pair<CourtSwingUiState, CourtStepResult> {
        if (state.setup.mode == CourtSwingMode.RALLY_SURVIVAL) {
            val ended = winner == 1
            return state.copy(
                phase = if (ended) CourtSwingPhase.GAME_OVER else state.phase,
                waitingForServe = true,
                ball = TennisBallState(inPlay = false),
                calloutText = if (ended) "RALLY OVER • ${state.rallyCount} HITS!" else "KEEP GOING!"
            ) to CourtStepResult(pointWinner = winner, matchEnded = ended)
        }

        val p1Next = state.p1Points + if (winner == 0) 1 else 0
        val p2Next = state.p2Points + if (winner == 1) 1 else 0
        val gameWinner = when {
            p1Next >= 4 && p1Next - p2Next >= 2 -> 0
            p2Next >= 4 && p2Next - p1Next >= 2 -> 1
            else -> null
        }

        val p1Games = state.p1Games + if (gameWinner == 0) 1 else 0
        val p2Games = state.p2Games + if (gameWinner == 1) 1 else 0
        val matchEnded = p1Games >= 2 || p2Games >= 2
        val nextRound = if (matchEnded && state.setup.mode == CourtSwingMode.TOURNAMENT_CUP && p1Games > p2Games && state.roundNumber < 3) {
            state.roundNumber + 1
        } else {
            state.roundNumber
        }
        val finalEnded = matchEnded && (state.setup.mode != CourtSwingMode.TOURNAMENT_CUP || p2Games >= 2 || state.roundNumber >= 3)

        val nextState = state.copy(
            p1Points = if (gameWinner != null) 0 else p1Next,
            p2Points = if (gameWinner != null) 0 else p2Next,
            p1Games = if (nextRound > state.roundNumber) 0 else p1Games,
            p2Games = if (nextRound > state.roundNumber) 0 else p2Games,
            roundNumber = nextRound,
            rallyCount = 0,
            waitingForServe = true,
            serverIndex = if (gameWinner != null) 1 - state.serverIndex else state.serverIndex,
            ball = TennisBallState(inPlay = false),
            phase = if (finalEnded) CourtSwingPhase.GAME_OVER else state.phase,
            calloutText = when {
                finalEnded -> if (p1Games >= p2Games) "MATCH WON!" else "SET COMPLETE"
                gameWinner == 0 -> "GAME P1!"
                gameWinner == 1 -> "GAME P2!"
                winner == 0 -> "POINT P1!"
                else -> "POINT P2!"
            }
        )
        return nextState to CourtStepResult(
            pointWinner = winner,
            gameWinner = gameWinner,
            matchEnded = finalEnded
        )
    }
}
