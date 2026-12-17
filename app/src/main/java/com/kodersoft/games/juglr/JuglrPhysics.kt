package com.kodersoft.games.juglr

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

object JuglrPhysics {

    /** Base downward acceleration in normalized screen-height units / sec^2 */
    const val BASE_GRAVITY_NORM = 0.56f
    const val TRAMPOLINE_Y_NORM = 0.94f
    const val BOTTOM_FAIL_Y_NORM = 1.04f
    const val HIT_COOLDOWN_MS = 145L
    const val MAX_SUPER_BALL_SPEED = 1.60f

    data class BounceOutcome(
        val updatedObject: JuglrObjectEntity?,
        val hitPlayerSlot: Int,
        val bodyPart: JuglrBodyPart,
        val pointsAwarded: Int,
        val flowBonusAwarded: Boolean,
        val passBonusTriggered: Boolean,
        val goldenStarPopped: Boolean,
        val triggeredPowerUp: JuglrPowerUpType?,
        val hitBomb: Boolean,
        val versusAttackTriggered: Boolean,
        val impactX: Float,
        val impactY: Float
    )

    data class ClosestPointResult(
        val closestX: Float,
        val closestY: Float,
        val distance: Float
    )

    fun closestPointOnSegment(
        px: Float,
        py: Float,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float
    ): ClosestPointResult {
        if (!px.isFinite() || !py.isFinite() ||
            !x1.isFinite() || !y1.isFinite() ||
            !x2.isFinite() || !y2.isFinite()
        ) {
            return ClosestPointResult(0f, 0f, Float.POSITIVE_INFINITY)
        }
        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (!lenSq.isFinite() || lenSq <= 1e-6f) {
            return ClosestPointResult(x1, y1, hypot(px - x1, py - y1))
        }
        val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
        val cx = x1 + t * dx
        val cy = y1 + t * dy
        return ClosestPointResult(cx, cy, hypot(px - cx, py - cy))
    }

    /**
     * Advances a single airborne object for [physicsDt] seconds (already scaled by Slow-Mo 0.5x).
     * Returns null if it fell past the bottom boundary (or notifies via [onBottomCrossed]).
     */
    fun stepObjectMotion(
        obj: JuglrObjectEntity,
        physicsDt: Float,
        globalGravityScale: Float,
        globalSpeedScale: Float,
        isSplitScreen: Boolean,
        trampolineActive: Boolean,
        onTrampolineBounce: (JuglrObjectEntity) -> Unit,
        onBottomCrossed: (JuglrObjectEntity) -> Unit
    ): JuglrObjectEntity? {
        if (!physicsDt.isFinite() || physicsDt <= 0f) return obj
        if (!obj.x.isFinite() || !obj.y.isFinite()) return null
        val safeGravityScale = if (globalGravityScale.isFinite()) globalGravityScale else 1f
        val safeSpeedScale = if (globalSpeedScale.isFinite()) globalSpeedScale else 1f

        val profile = obj.type
        val gravity = BASE_GRAVITY_NORM * profile.gravityScale * safeGravityScale

        var vx = if (obj.vx.isFinite()) obj.vx else 0f
        var vy = (if (obj.vy.isFinite()) obj.vy else 0f) + gravity * physicsDt
        var nextDriftPhase = if (obj.driftPhase.isFinite()) obj.driftPhase else 0f

        // Balloon air resistance & gentle lateral sway
        if (profile == JuglrObjectType.BALLOON) {
            val drag = exp(-1.55f * physicsDt)
            vx *= drag
            vy *= exp(-0.55f * physicsDt)
            nextDriftPhase = (nextDriftPhase + physicsDt * 2.4f) % (2f * kotlin.math.PI.toFloat())
            vx += sin(nextDriftPhase) * 0.14f * physicsDt
            vy = vy.coerceIn(-0.68f, 0.36f)
        } else {
            vy = vy.coerceIn(-1.65f, 1.45f * safeSpeedScale)
        }

        var nx = obj.x + vx * physicsDt
        var ny = obj.y + vy * physicsDt
        if (!nx.isFinite() || !ny.isFinite()) return null
        val r = obj.radiusNorm.coerceIn(0.02f, 0.14f)

        // Horizontal bounds (full screen or Versus split-screen half)
        val minX = if (isSplitScreen && obj.zoneOwner == 2) 0.5f + r else r
        val maxX = if (isSplitScreen && obj.zoneOwner == 1) 0.5f - r else 1f - r

        if (nx < minX) {
            nx = minX
            val wallRestitution = if (profile == JuglrObjectType.SUPER_BALL) 1.06f else 0.86f
            vx = abs(vx) * wallRestitution
        } else if (nx > maxX) {
            nx = maxX
            val wallRestitution = if (profile == JuglrObjectType.SUPER_BALL) 1.06f else 0.86f
            vx = -abs(vx) * wallRestitution
        }

        // Top ceiling interaction: Super Ball ricochets fast; others gently rebound inside arena
        val minY = 0.08f + r
        if (ny < minY) {
            ny = minY
            if (profile == JuglrObjectType.SUPER_BALL) {
                vy = max(0.32f, abs(vy) * 1.08f)
            } else {
                vy = max(0.12f, abs(vy) * 0.42f)
            }
        }

        // Clamp Super Ball speed so it stays energetic yet playable
        if (profile == JuglrObjectType.SUPER_BALL) {
            val spd = hypot(vx, vy)
            if (spd > MAX_SUPER_BALL_SPEED) {
                val factor = MAX_SUPER_BALL_SPEED / spd
                vx *= factor
                vy *= factor
            }
        }

        // Floor Trampoline barrier (non-hazard objects bounce off bottom safely!)
        if (trampolineActive && !profile.isHazard && ny + r >= TRAMPOLINE_Y_NORM && vy > 0f) {
            ny = TRAMPOLINE_Y_NORM - r
            val launchSpeed = max(0.76f, abs(vy) * max(0.92f, profile.restitution))
            vy = -launchSpeed.coerceAtMost(1.25f)
            vx = (vx + (obj.x - 0.5f) * -0.05f).coerceIn(-0.65f, 0.65f)
            val bounced = obj.copy(
                x = nx,
                y = ny,
                vx = vx,
                vy = vy,
                rotationDeg = (obj.rotationDeg + obj.angularVelDeg * physicsDt) % 360f,
                driftPhase = nextDriftPhase,
                bounceCount = obj.bounceCount + 1,
                trail = updateTrail(obj.trail, nx, ny, profile)
            )
            onTrampolineBounce(bounced)
            return bounced
        }

        // Bottom boundary check
        if (ny - r > BOTTOM_FAIL_Y_NORM) {
            onBottomCrossed(obj)
            return null
        }

        val nextRot = (obj.rotationDeg + obj.angularVelDeg * physicsDt) % 360f
        return obj.copy(
            x = nx,
            y = ny,
            vx = vx,
            vy = vy,
            rotationDeg = nextRot,
            driftPhase = nextDriftPhase,
            trail = updateTrail(obj.trail, nx, ny, profile)
        )
    }

    private fun updateTrail(
        current: List<Pair<Float, Float>>,
        nx: Float,
        ny: Float,
        type: JuglrObjectType
    ): List<Pair<Float, Float>> {
        if (type != JuglrObjectType.SUPER_BALL && type != JuglrObjectType.GOLDEN_STAR) {
            return emptyList()
        }
        return (current + (nx to ny)).takeLast(8)
    }

    /**
     * Checks if [obj] collides with [collider].
     * Returns null if no collision or still in cooldown.
     */
    fun checkBodyCollision(
        obj: JuglrObjectEntity,
        collider: JuglrBodyCollider,
        nowMs: Long,
        isSplitScreen: Boolean
    ): ClosestPointResult? {
        if (nowMs - obj.lastHitAtMs < HIT_COOLDOWN_MS) return null
        if (isSplitScreen && obj.zoneOwner != 0 && obj.zoneOwner != collider.playerSlot) {
            return null
        }
        // Account slightly for screen aspect ratio (~9:16 portrait or 16:9) gently
        val hitDist = obj.radiusNorm + collider.radiusNorm
        val res = closestPointOnSegment(
            px = obj.x,
            py = obj.y,
            x1 = collider.x1,
            y1 = collider.y1,
            x2 = collider.x2,
            y2 = collider.y2
        )
        return if (res.distance <= hitDist) res else null
    }

    /**
     * Computes bounce physics when [obj] hits [collider] at [contact].
     */
    fun applyBodyBounce(
        obj: JuglrObjectEntity,
        collider: JuglrBodyCollider,
        contact: ClosestPointResult,
        nowMs: Long,
        globalSpeedScale: Float,
        isSplitScreen: Boolean
    ): JuglrObjectEntity {
        val profile = obj.type
        val safeObjX = if (obj.x.isFinite()) obj.x else 0.5f
        val safeObjY = if (obj.y.isFinite()) obj.y else 0.5f
        val safeContactX = if (contact.closestX.isFinite()) contact.closestX else safeObjX
        val safeContactY = if (contact.closestY.isFinite()) contact.closestY else safeObjY
        val safeGlobalSpeed = if (globalSpeedScale.isFinite()) globalSpeedScale else 1f

        val dx = safeObjX - safeContactX
        val dy = safeObjY - safeContactY
        val len = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)

        var nx = dx / len
        var ny = dy / len

        // Bias bounce upward so juggling feels responsive and fair in living-room camera play
        if (ny > -0.58f) {
            ny = -0.68f
            val horizSign = if (abs(dx) < 0.005f) 0f else (dx / abs(dx))
            nx = (nx * 0.72f + horizSign * 0.28f).coerceIn(-0.68f, 0.68f)
            val normLen = sqrt(nx * nx + ny * ny).coerceAtLeast(0.001f)
            nx /= normLen
            ny /= normLen
        }

        val limbSpeed = if (collider.speedNorm.isFinite()) collider.speedNorm.coerceIn(0f, 5f) else 0f
        val safeColliderVx = if (collider.vx.isFinite()) collider.vx.coerceIn(-3.5f, 3.5f) else 0f
        val safeColliderVy = if (collider.vy.isFinite()) collider.vy.coerceIn(-3.5f, 3.5f) else 0f
        val upwardLimbBoost = (-safeColliderVy).coerceAtLeast(0f)

        val launchSpeed = when (profile) {
            JuglrObjectType.STANDARD_BALL -> {
                (0.76f * profile.restitution + upwardLimbBoost * 0.34f + limbSpeed * 0.14f)
                    .coerceIn(0.68f, 1.15f) * safeGlobalSpeed.coerceAtMost(1.30f)
            }
            JuglrObjectType.BALLOON -> {
                (0.42f * profile.restitution + upwardLimbBoost * 0.18f)
                    .coerceIn(0.36f, 0.66f)
            }
            JuglrObjectType.HEAVY_BALL -> {
                // Heavy ball rewards high-velocity limb strikes!
                val baseHop = 0.56f * profile.restitution // ~0.31 passive
                val strikePower = (upwardLimbBoost * 0.68f + limbSpeed * 0.42f)
                (baseHop + strikePower + 0.26f).coerceIn(0.52f, 1.24f)
            }
            JuglrObjectType.SUPER_BALL -> {
                val safeVx = if (obj.vx.isFinite()) obj.vx else 0f
                val safeVy = if (obj.vy.isFinite()) obj.vy else 0f
                val curSpd = hypot(safeVx, safeVy).coerceAtLeast(0.55f)
                (curSpd * profile.restitution + upwardLimbBoost * 0.18f)
                    .coerceIn(0.82f, MAX_SUPER_BALL_SPEED)
            }
            JuglrObjectType.GOLDEN_STAR -> {
                (0.74f * profile.restitution + upwardLimbBoost * 0.28f)
                    .coerceIn(0.66f, 1.05f)
            }
            JuglrObjectType.BOMB -> 0f
        }

        var newVx = (nx * launchSpeed + safeColliderVx * 0.32f).coerceIn(-0.92f, 0.92f)
        var newVy = (-abs(ny) * launchSpeed).coerceIn(-1.45f, -0.34f)

        if (profile == JuglrObjectType.SUPER_BALL) {
            val spd = hypot(newVx, newVy)
            if (spd > MAX_SUPER_BALL_SPEED && spd.isFinite()) {
                val s = MAX_SUPER_BALL_SPEED / spd
                newVx *= s
                newVy *= s
            }
        }

        // Push object cleanly outside collider radius to avoid sticking
        val pushDist = obj.radiusNorm + collider.radiusNorm + 0.012f
        val pushedX = (safeContactX + nx * pushDist).let { px ->
            val minX = if (isSplitScreen && obj.zoneOwner == 2) 0.5f + obj.radiusNorm else obj.radiusNorm
            val maxX = if (isSplitScreen && obj.zoneOwner == 1) 0.5f - obj.radiusNorm else 1f - obj.radiusNorm
            px.coerceIn(minX, maxX)
        }
        val pushedY = (safeContactY + ny * pushDist).coerceIn(0.10f, 0.92f)

        val safePrevVx = if (obj.vx.isFinite()) obj.vx else 0f
        val newSpin = ((newVx - safePrevVx) * 320f).coerceIn(-420f, 420f)
        val nextGoldenBounces = if (profile == JuglrObjectType.GOLDEN_STAR) obj.goldenBounces + 1 else obj.goldenBounces

        return obj.copy(
            x = pushedX,
            y = pushedY,
            vx = if (newVx.isFinite()) newVx else 0f,
            vy = if (newVy.isFinite()) newVy else -0.65f,
            angularVelDeg = newSpin,
            goldenBounces = nextGoldenBounces,
            lastTouchPlayerSlot = collider.playerSlot,
            lastHitAtMs = nowMs,
            bounceCount = obj.bounceCount + 1
        )
    }

    /**
     * Evaluates updated flow chain (`Hand -> Head -> Knee`) when hitting with [bodyPart].
     * Returns `(newChain, awardedFlowBonus)`.
     */
    fun advanceFlowChain(
        currentChain: List<JuglrBodyPart>,
        bodyPart: JuglrBodyPart
    ): Pair<List<JuglrBodyPart>, Boolean> {
        if (bodyPart == JuglrBodyPart.TRAMPOLINE) return currentChain to false
        return if (bodyPart !in currentChain) {
            val updated = currentChain + bodyPart
            if (updated.size >= 3) {
                emptyList<JuglrBodyPart>() to true
            } else {
                updated to false
            }
        } else {
            listOf(bodyPart) to false
        }
    }
}
