package com.kodersoft.games.stuntshotarena

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class StuntStepResult(
    val bounced: Boolean = false,
    val scoredTarget: Boolean = false,
    val missed: Boolean = false
)

object StuntShotArenaPhysics {
    const val LAUNCH_X = 0.16f
    const val LAUNCH_Y = 0.74f

    fun buildStage(stage: Int): Triple<Float, Float, List<StuntObstacle>> {
        val targetX = (0.74f + ((stage % 4) * 0.04f)).coerceAtMost(0.88f)
        val targetY = (0.28f + ((stage % 5) * 0.08f)).coerceAtMost(0.66f)
        val obs = mutableListOf<StuntObstacle>()
        obs.add(StuntObstacle(1L, 0.46f, 0.78f, 0.16f, "TRAMPOLINE", vx = if (stage >= 4) 0.12f else 0f))
        if (stage >= 2) {
            obs.add(StuntObstacle(2L, 0.62f, 0.62f, 0.12f, "FAN"))
        }
        if (stage >= 3) {
            obs.add(StuntObstacle(3L, 0.36f, 0.42f, 0.14f, "RAMP", vx = if (stage >= 6) -0.10f else 0f))
        }
        return Triple(targetX, targetY, obs)
    }

    fun computeTrajectoryPreview(
        angleDeg: Float,
        power: Float,
        projectileType: StuntProjectileType
    ): List<Pair<Float, Float>> {
        val rad = angleDeg * (PI.toFloat() / 180f)
        val speed = 0.75f + power.coerceIn(0.2f, 1f) * 0.75f
        var vx = cos(rad) * speed
        var vy = sin(rad) * speed
        var x = LAUNCH_X
        var y = LAUNCH_Y
        val pts = mutableListOf<Pair<Float, Float>>()
        val step = 0.04f
        repeat(16) {
            x += vx * step
            y += vy * step
            vy += projectileType.gravity * step
            pts.add(x to y)
        }
        return pts
    }

    fun launchProjectile(
        playerIndex: Int,
        angleDeg: Float,
        power: Float
    ): StuntProjectileState {
        val rad = angleDeg * (PI.toFloat() / 180f)
        val speed = 0.75f + power.coerceIn(0.2f, 1f) * 0.75f
        return StuntProjectileState(
            playerIndex = playerIndex,
            x = LAUNCH_X,
            y = LAUNCH_Y,
            vx = cos(rad) * speed,
            vy = sin(rad) * speed,
            active = true,
            bounces = 0,
            trail = listOf(LAUNCH_X to LAUNCH_Y)
        )
    }

    fun stepFrame(
        state: StuntShotUiState,
        dt: Float
    ): Pair<StuntShotUiState, StuntStepResult> {
        val movedObs = advanceObstacles(state.obstacles, dt)
        val p = state.projectile
        if (!p.active) return state.copy(obstacles = movedObs) to StuntStepResult()

        val type = state.setup.projectile
        val step = advanceProjectile(p, type, movedObs, dt)

        if (hypot(step.nx - state.targetX, step.ny - state.targetY) <= 0.068f) {
            return handleTargetHit(state, p.playerIndex, step.bounces, step.bounced)
        }

        val outOfBounds = step.nx > 1.05f || step.nx < -0.05f || step.ny > 1.02f || step.bounces > 6
        if (outOfBounds) {
            val nextShots = (state.shotsRemaining - 1).coerceAtLeast(0)
            val ended = state.setup.mode != StuntShotMode.FREESTYLE_TRICK && nextShots <= 0
            return state.copy(
                shotsRemaining = nextShots,
                obstacles = movedObs,
                projectile = StuntProjectileState(active = false),
                phase = if (ended) StuntShotPhase.GAME_OVER else state.phase,
                calloutText = "TRY AGAIN!"
            ) to StuntStepResult(bounced = step.bounced, missed = true)
        }

        val nextProj = p.copy(
            x = step.nx,
            y = step.ny,
            vx = step.vx,
            vy = step.vy,
            bounces = step.bounces,
            trail = (p.trail + (step.nx to step.ny)).takeLast(14)
        )
        return state.copy(obstacles = movedObs, projectile = nextProj) to StuntStepResult(bounced = step.bounced)
    }

    private data class ProjStep(val nx: Float, val ny: Float, val vx: Float, val vy: Float, val bounces: Int, val bounced: Boolean)

    private fun advanceObstacles(obstacles: List<StuntObstacle>, dt: Float): List<StuntObstacle> = obstacles.map { o ->
        if (o.vx == 0f) o else {
            var nx = o.x + o.vx * dt
            var nvx = o.vx
            if (nx < 0.28f || nx > 0.74f) {
                nvx = -nvx
                nx = nx.coerceIn(0.28f, 0.74f)
            }
            o.copy(x = nx, vx = nvx)
        }
    }

    private fun advanceProjectile(
        p: StuntProjectileState,
        type: StuntProjectileType,
        obstacles: List<StuntObstacle>,
        dt: Float
    ): ProjStep {
        var vx = p.vx
        var vy = p.vy + type.gravity * dt
        val nx = p.x + vx * dt
        var ny = p.y + vy * dt
        var bounces = p.bounces
        var bounced = false
        for (o in obstacles) {
            if (abs(nx - o.x) <= o.width * 0.55f && abs(ny - o.y) <= 0.04f) {
                when (o.kind) {
                    "TRAMPOLINE" -> if (vy > 0f) {
                        vy = -abs(vy) * (type.bounce + 0.28f)
                        ny = o.y - 0.04f
                        bounces++
                        bounced = true
                    }
                    "FAN" -> {
                        vy -= 2.4f * dt
                        vx += 0.35f * dt
                    }
                    "RAMP" -> if (vy > 0f) {
                        vy = -abs(vy) * type.bounce
                        vx += 0.14f
                        bounces++
                        bounced = true
                    }
                }
            }
        }
        if (ny >= 0.90f && vy > 0f) {
            vy = -vy * type.bounce
            ny = 0.89f
            bounces++
            bounced = true
        }
        return ProjStep(nx, ny, vx, vy, bounces, bounced)
    }

    private fun handleTargetHit(
        state: StuntShotUiState,
        playerIndex: Int,
        bounces: Int,
        bounced: Boolean
    ): Pair<StuntShotUiState, StuntStepResult> {
        val pts = 150 + bounces * 75 + state.stageNumber * 20
        val nextStage = (state.stageNumber + 1).coerceAtMost(state.maxStages)
        val (tx, ty, obs) = buildStage(nextStage)
        return state.copy(
            p1Score = state.p1Score + if (playerIndex == 0) pts else 0,
            p2Score = state.p2Score + if (playerIndex == 1) pts else 0,
            stageNumber = nextStage,
            targetX = tx,
            targetY = ty,
            obstacles = obs,
            projectile = StuntProjectileState(active = false),
            calloutText = if (bounces >= 2) "SICK SHOT! +$pts" else "SWISH! +$pts"
        ) to StuntStepResult(bounced = bounced, scoredTarget = true)
    }
}
