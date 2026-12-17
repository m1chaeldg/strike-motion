package com.kodersoft.games.slapshotblitz

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

data class SlapshotStepResult(
    val p1ScoreDelta: Int = 0,
    val p2ScoreDelta: Int = 0,
    val p1GoalScored: Boolean = false,
    val p2GoalScored: Boolean = false,
    val reboundTriggered: Boolean = false,
    val blockedCount: Int = 0,
    val targetsCleared: Boolean = false
)

object SlapshotBlitzPhysics {
    const val NET_LEFT = 0.24f
    const val NET_RIGHT = 0.76f
    const val NET_TOP = 0.16f
    const val NET_BOTTOM = 0.36f
    const val LAUNCH_Y = 0.86f

    fun createCornerTargets(
        wave: Int,
        difficulty: SlapshotDifficulty,
        nextId: () -> Long
    ): List<RinkTarget> {
        val r = (0.048f * difficulty.targetScale).coerceIn(0.03f, 0.065f)
        val moveSpeed = if (wave >= 2) 0.06f * (wave - 1).coerceAtMost(3) else 0f
        return listOf(
            RinkTarget(nextId(), NET_LEFT + 0.07f, NET_TOP + 0.05f, r, 150, isBonus = true, vx = moveSpeed),
            RinkTarget(nextId(), NET_RIGHT - 0.07f, NET_TOP + 0.05f, r, 150, isBonus = true, vx = -moveSpeed),
            RinkTarget(nextId(), NET_LEFT + 0.08f, NET_BOTTOM - 0.05f, r, 100),
            RinkTarget(nextId(), NET_RIGHT - 0.08f, NET_BOTTOM - 0.05f, r, 100)
        )
    }

    fun createBlockers(wave: Int, nextId: () -> Long): List<RinkBlocker> {
        if (wave < 2) return emptyList()
        val count = (wave - 1).coerceAtMost(2)
        return List(count) { idx ->
            val dir = if (idx % 2 == 0) 1f else -1f
            RinkBlocker(
                id = nextId(),
                x = 0.35f + idx * 0.3f,
                y = 0.48f + idx * 0.06f,
                width = 0.11f,
                vx = dir * (0.22f + wave * 0.04f)
            )
        }
    }

    fun launchPuck(
        id: Long,
        playerIndex: Int,
        aimX: Float,
        aimY: Float,
        power: Float,
        isOneTimer: Boolean,
        isTwoPlayer: Boolean
    ): ActivePuck {
        val startX = if (isTwoPlayer) {
            if (playerIndex == 0) 0.28f else 0.72f
        } else {
            0.5f
        }
        val clampedAimX = aimX.coerceIn(0.14f, 0.86f)
        val clampedAimY = aimY.coerceIn(NET_TOP - 0.02f, NET_BOTTOM + 0.04f)
        val dx = clampedAimX - startX
        val dy = clampedAimY - LAUNCH_Y
        val dist = hypot(dx, dy).coerceAtLeast(0.01f)
        val speed = (0.95f + power.coerceIn(0f, 1f) * 0.85f) * if (isOneTimer) 1.2f else 1f
        val mph = (58 + (power.coerceIn(0f, 1f) * 48f) + if (isOneTimer) 12f else 0f).toInt()
        return ActivePuck(
            id = id,
            playerIndex = playerIndex,
            x = startX,
            y = LAUNCH_Y,
            z = 0f,
            vx = (dx / dist) * speed,
            vy = (dy / dist) * speed,
            vz = 1.15f,
            speedMph = mph,
            isRebound = false,
            isOneTimerWindow = isOneTimer,
            trail = listOf(startX to LAUNCH_Y)
        )
    }

    fun stepFrame(
        state: SlapshotBlitzUiState,
        dt: Float,
        random: Random,
        nextId: () -> Long
    ): Pair<SlapshotBlitzUiState, SlapshotStepResult> {
        val movedTargets = advanceTargets(state.targets, dt)
        val movedBlockers = advanceBlockers(state.blockers, dt)
        val goalie = stepGoalie(state.goalie, state.pucks, state.setup.difficulty, state.wave, dt)

        val remainingPucks = mutableListOf<ActivePuck>()
        val remainingTargets = movedTargets.toMutableList()
        val acc = StepAccumulator(state.p1Combo, state.p2Combo)

        for (puck in state.pucks) {
            processPuck(puck, dt, goalie, movedBlockers, remainingTargets, remainingPucks, acc, random)
        }

        val targetsCleared = state.targets.isNotEmpty() && remainingTargets.isEmpty()
        val nextWave = if (targetsCleared) state.wave + 1 else state.wave
        val finalTargets = if (targetsCleared) {
            createCornerTargets(nextWave, state.setup.difficulty, nextId)
        } else {
            remainingTargets
        }
        val finalBlockers = if (targetsCleared) createBlockers(nextWave, nextId) else movedBlockers

        val updated = state.copy(
            p1Score = state.p1Score + acc.p1Delta,
            p2Score = state.p2Score + acc.p2Delta,
            p1Goals = state.p1Goals + if (acc.p1Goal) 1 else 0,
            p2Goals = state.p2Goals + if (acc.p2Goal) 1 else 0,
            p1Combo = acc.p1Combo,
            p2Combo = acc.p2Combo,
            wave = nextWave,
            goalLightTimer = if (acc.p1Goal || acc.p2Goal) 0.9f else (state.goalLightTimer - dt).coerceAtLeast(0f),
            reboundBannerTimer = if (acc.rebound) 1.4f else (state.reboundBannerTimer - dt).coerceAtLeast(0f),
            goalie = goalie,
            pucks = remainingPucks,
            targets = finalTargets,
            blockers = finalBlockers
        )
        val result = SlapshotStepResult(
            p1ScoreDelta = acc.p1Delta,
            p2ScoreDelta = acc.p2Delta,
            p1GoalScored = acc.p1Goal,
            p2GoalScored = acc.p2Goal,
            reboundTriggered = acc.rebound,
            blockedCount = acc.blocked,
            targetsCleared = targetsCleared
        )
        return updated to result
    }

    private data class StepAccumulator(
        var p1Combo: Int,
        var p2Combo: Int,
        var p1Delta: Int = 0,
        var p2Delta: Int = 0,
        var p1Goal: Boolean = false,
        var p2Goal: Boolean = false,
        var rebound: Boolean = false,
        var blocked: Int = 0
    )

    private fun advanceTargets(targets: List<RinkTarget>, dt: Float): List<RinkTarget> = targets.map { t ->
        if (t.vx == 0f) t else {
            var nx = t.x + t.vx * dt
            var nvx = t.vx
            if (nx < NET_LEFT + 0.05f || nx > NET_RIGHT - 0.05f) {
                nvx = -nvx
                nx = nx.coerceIn(NET_LEFT + 0.05f, NET_RIGHT - 0.05f)
            }
            t.copy(x = nx, vx = nvx)
        }
    }

    private fun advanceBlockers(blockers: List<RinkBlocker>, dt: Float): List<RinkBlocker> = blockers.map { b ->
        var nx = b.x + b.vx * dt
        var nvx = b.vx
        if (nx < 0.22f || nx > 0.78f) {
            nvx = -nvx
            nx = nx.coerceIn(0.22f, 0.78f)
        }
        b.copy(x = nx, vx = nvx)
    }

    private fun processPuck(
        puck: ActivePuck,
        dt: Float,
        goalie: GoalieState,
        blockers: List<RinkBlocker>,
        remainingTargets: MutableList<RinkTarget>,
        remainingPucks: MutableList<ActivePuck>,
        acc: StepAccumulator,
        random: Random
    ) {
        val nx = puck.x + puck.vx * dt
        val ny = puck.y + puck.vy * dt
        val nz = (puck.z + puck.vz * dt).coerceIn(0f, 1f)
        val moved = puck.copy(x = nx, y = ny, z = nz, trail = (puck.trail + (nx to ny)).takeLast(8))

        if (moved.isRebound) {
            if (ny <= 0.92f) remainingPucks.add(moved)
            return
        }

        val hitBlocker = blockers.any { b -> abs(nx - b.x) <= b.width * 0.55f && abs(ny - b.y) <= 0.035f }
        if (hitBlocker) {
            acc.blocked++
            acc.rebound = true
            resetCombo(moved.playerIndex, acc)
            remainingPucks.add(moved.copy(vx = (random.nextFloat() - 0.5f) * 0.5f, vy = 0.65f, isRebound = true))
            return
        }

        if (ny <= NET_BOTTOM && ny >= NET_TOP - 0.04f && nx in NET_LEFT..NET_RIGHT) {
            val hitGoalie = abs(nx - goalie.x) <= goalie.width * 0.5f && ny >= NET_BOTTOM - 0.08f
            if (hitGoalie) {
                acc.blocked++
                acc.rebound = true
                resetCombo(moved.playerIndex, acc)
                remainingPucks.add(moved.copy(vx = (nx - goalie.x) * 2.2f, vy = 0.72f, isRebound = true))
                return
            }
            scoreNetHit(moved, nx, ny, remainingTargets, acc)
            return
        }

        if (ny < 0.05f || nx < 0.05f || nx > 0.95f) {
            resetCombo(moved.playerIndex, acc)
            return
        }
        remainingPucks.add(moved)
    }

    private fun resetCombo(playerIndex: Int, acc: StepAccumulator) {
        if (playerIndex == 0) acc.p1Combo = 0 else acc.p2Combo = 0
    }

    private fun scoreNetHit(
        puck: ActivePuck,
        nx: Float,
        ny: Float,
        remainingTargets: MutableList<RinkTarget>,
        acc: StepAccumulator
    ) {
        val targetIdx = remainingTargets.indexOfFirst { t -> hypot(nx - t.x, ny - t.y) <= t.radius + 0.03f }
        val basePts = if (targetIdx >= 0) remainingTargets.removeAt(targetIdx).points else 75
        val oneTimerMult = if (puck.isOneTimerWindow) 2 else 1
        val combo = if (puck.playerIndex == 0) ++acc.p1Combo else ++acc.p2Combo
        val pts = (basePts + (combo - 1) * 25) * oneTimerMult
        if (puck.playerIndex == 0) {
            acc.p1Delta += pts
            acc.p1Goal = true
        } else {
            acc.p2Delta += pts
            acc.p2Goal = true
        }
    }

    private fun stepGoalie(
        goalie: GoalieState,
        pucks: List<ActivePuck>,
        difficulty: SlapshotDifficulty,
        wave: Int,
        dt: Float
    ): GoalieState {
        val incoming = pucks.filter { !it.isRebound }.minByOrNull { it.y }
        val desiredX = incoming?.x?.coerceIn(NET_LEFT + 0.08f, NET_RIGHT - 0.08f) ?: 0.5f
        val maxStep = (difficulty.goalieSpeed + (wave - 1) * 0.06f) * dt
        val diff = desiredX - goalie.x
        val nx = (goalie.x + diff.coerceIn(-maxStep, maxStep)).coerceIn(NET_LEFT + 0.07f, NET_RIGHT - 0.07f)
        return goalie.copy(x = nx, targetX = desiredX)
    }
}
