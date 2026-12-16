package com.kodersoft.engine

import com.kodersoft.model.JointPoint
import com.kodersoft.model.JuglrCollider
import com.kodersoft.model.JuglrLimbKind
import com.kodersoft.model.JuglrObject
import com.kodersoft.model.JuglrObjectKind
import com.kodersoft.model.JuglrPhase
import com.kodersoft.model.PoseSnapshot
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

object JuglrPhysicsEngine {

    const val BASE_GRAVITY_SH = 1.28f
    const val TERMINAL_VELOCITY_SH = 1.65f
    const val MIN_POP_VELOCITY_SH = 0.78f
    const val MAX_BOUNCE_SPEED_SH = 1.85f
    const val MAX_UPWARD_ANGLE_DEV_DEG = 48f
    const val LIMB_VELOCITY_BLEND = 0.42f
    const val DOUBLE_HIT_COOLDOWN_SEC = 0.15f
    const val WALL_RESTITUTION = 0.80f
    const val HAND_RADIUS_SH = 0.045f
    const val PASSIVE_TORSO_RESTITUTION = 0.35f
    const val CHAOS_GRAVITY_STEP_SEC = 30f
    const val CHAOS_GRAVITY_STEP_SCALE = 0.08f
    const val MAX_GRAVITY_SCALE = 1.80f
    const val MIN_CONFIDENCE = 0.45f

    sealed interface StepEvent {
        data class ObjectHit(
            val obj: JuglrObject,
            val limb: JuglrLimbKind,
            val contactX: Float,
            val contactY: Float,
            val points: Int
        ) : StepEvent

        data class HazardHit(
            val obj: JuglrObject,
            val limb: JuglrLimbKind,
            val contactX: Float,
            val contactY: Float
        ) : StepEvent

        data class PowerUpCollected(
            val obj: JuglrObject,
            val limb: JuglrLimbKind,
            val contactX: Float,
            val contactY: Float
        ) : StepEvent

        data class ObjectDropped(val obj: JuglrObject) : StepEvent
    }

    data class StepResult(
        val objects: List<JuglrObject>,
        val events: List<StepEvent>
    )

    fun phaseForTime(elapsedSec: Float): JuglrPhase = when {
        elapsedSec >= JuglrPhase.CHAOS.startTimeSec -> JuglrPhase.CHAOS
        elapsedSec >= JuglrPhase.JUGGLER.startTimeSec -> JuglrPhase.JUGGLER
        elapsedSec >= JuglrPhase.RHYTHM.startTimeSec -> JuglrPhase.RHYTHM
        else -> JuglrPhase.WARM_UP
    }

    fun gravityMultiplierForTime(elapsedSec: Float): Float {
        if (elapsedSec < JuglrPhase.CHAOS.startTimeSec) return 1.0f
        val chaosElapsed = elapsedSec - JuglrPhase.CHAOS.startTimeSec
        val steps = (chaosElapsed / CHAOS_GRAVITY_STEP_SEC).toInt()
        return (1.0f + steps * CHAOS_GRAVITY_STEP_SCALE).coerceAtMost(MAX_GRAVITY_SCALE)
    }

    fun pickNextSpawnKind(phase: JuglrPhase, random: Random = Random.Default): JuglrObjectKind {
        val roll = random.nextFloat()
        return when (phase) {
            JuglrPhase.WARM_UP -> JuglrObjectKind.STANDARD_BALL
            JuglrPhase.RHYTHM -> when {
                roll < 0.45f -> JuglrObjectKind.STANDARD_BALL
                roll < 0.75f -> JuglrObjectKind.BALLOON
                else -> JuglrObjectKind.SUPER_BALL
            }
            JuglrPhase.JUGGLER -> when {
                roll < 0.30f -> JuglrObjectKind.STANDARD_BALL
                roll < 0.50f -> JuglrObjectKind.BALLOON
                roll < 0.70f -> JuglrObjectKind.SUPER_BALL
                roll < 0.85f -> JuglrObjectKind.HEAVY_BALL
                else -> JuglrObjectKind.BOMB
            }
            JuglrPhase.CHAOS -> when {
                roll < 0.22f -> JuglrObjectKind.STANDARD_BALL
                roll < 0.36f -> JuglrObjectKind.BALLOON
                roll < 0.54f -> JuglrObjectKind.SUPER_BALL
                roll < 0.70f -> JuglrObjectKind.HEAVY_BALL
                roll < 0.86f -> JuglrObjectKind.BOMB
                roll < 0.93f -> JuglrObjectKind.POWER_UP_FEVER
                else -> JuglrObjectKind.POWER_UP_HEART
            }
        }
    }

    fun createSpawnedObject(
        id: Long,
        kind: JuglrObjectKind,
        random: Random = Random.Default
    ): JuglrObject {
        val spawnX = 0.22f + random.nextFloat() * 0.56f
        val vx = (random.nextFloat() - 0.5f) * 0.32f
        val vy = -0.22f - random.nextFloat() * 0.16f
        return JuglrObject(
            id = id,
            kind = kind,
            x = spawnX,
            y = 0.06f,
            vx = vx,
            vy = vy,
            spinDegPerSec = (if (random.nextBoolean()) 1f else -1f) * (70f + random.nextFloat() * 110f)
        )
    }

    fun interpolatePose(from: PoseSnapshot?, to: PoseSnapshot?, alpha: Float): PoseSnapshot? {
        if (to == null) return null
        if (from == null) return to
        val t = alpha.coerceIn(0f, 1f)
        fun lerpJoint(a: JointPoint?, b: JointPoint?): JointPoint? {
            if (b == null) return null
            if (a == null) return b
            return JointPoint(
                x = a.x + (b.x - a.x) * t,
                y = a.y + (b.y - a.y) * t,
                confidence = b.confidence
            )
        }
        return PoseSnapshot(
            timestampMs = to.timestampMs,
            nose = lerpJoint(from.nose, to.nose),
            leftEar = lerpJoint(from.leftEar, to.leftEar),
            rightEar = lerpJoint(from.rightEar, to.rightEar),
            leftShoulder = lerpJoint(from.leftShoulder, to.leftShoulder),
            rightShoulder = lerpJoint(from.rightShoulder, to.rightShoulder),
            leftElbow = lerpJoint(from.leftElbow, to.leftElbow),
            rightElbow = lerpJoint(from.rightElbow, to.rightElbow),
            leftWrist = lerpJoint(from.leftWrist, to.leftWrist),
            rightWrist = lerpJoint(from.rightWrist, to.rightWrist),
            leftHip = lerpJoint(from.leftHip, to.leftHip),
            rightHip = lerpJoint(from.rightHip, to.rightHip),
            leftKnee = lerpJoint(from.leftKnee, to.leftKnee),
            rightKnee = lerpJoint(from.rightKnee, to.rightKnee),
            leftAnkle = lerpJoint(from.leftAnkle, to.leftAnkle),
            rightAnkle = lerpJoint(from.rightAnkle, to.rightAnkle),
            leftIndex = lerpJoint(from.leftIndex, to.leftIndex),
            rightIndex = lerpJoint(from.rightIndex, to.rightIndex),
            leftPinky = lerpJoint(from.leftPinky, to.leftPinky),
            rightPinky = lerpJoint(from.rightPinky, to.rightPinky),
            imageAspectRatio = to.imageAspectRatio,
            torsoColorRgb = to.torsoColorRgb
        )
    }

    fun buildColliders(
        current: PoseSnapshot?,
        previous: PoseSnapshot?,
        dtSec: Float,
        aspectRatio: Float
    ): List<JuglrCollider> {
        if (current == null) return emptyList()
        val safeDt = dtSec.coerceIn(1f / 120f, 0.1f)
        val ar = aspectRatio.coerceIn(0.4f, 2.5f)
        val out = ArrayList<JuglrCollider>(14)

        fun JointPoint?.valid(): JointPoint? = this?.takeIf { it.confidence >= MIN_CONFIDENCE }

        fun velocityOf(curr: JointPoint, prev: JointPoint?): Pair<Float, Float> {
            if (prev == null) return 0f to 0f
            val vx = (((curr.x - prev.x) * ar) / safeDt).coerceIn(-2.5f, 2.5f)
            val vy = ((curr.y - prev.y) / safeDt).coerceIn(-2.5f, 2.5f)
            return vx to vy
        }

        // Head circle: Nose (0) with radius from Ears (7, 8)
        val nose = current.nose.valid()
        if (nose != null) {
            val le = current.leftEar.valid()
            val re = current.rightEar.valid()
            val headRadius = if (le != null && re != null) {
                (hypot((le.x - re.x) * ar, le.y - re.y) * 0.68f).coerceIn(0.045f, 0.090f)
            } else {
                0.062f
            }
            val (vx, vy) = velocityOf(nose, previous?.nose.valid())
            out += JuglrCollider.Circle(JuglrLimbKind.HEAD, nose.x, nose.y, headRadius, vx, vy)
        }

        // Torso passive capsule: Shoulders (11,12) midpoint to Hips (23,24) midpoint
        val ls = current.leftShoulder.valid()
        val rs = current.rightShoulder.valid()
        val lh = current.leftHip.valid()
        val rh = current.rightHip.valid()
        if (ls != null && rs != null && lh != null && rh != null) {
            val sx = (ls.x + rs.x) * 0.5f
            val sy = (ls.y + rs.y) * 0.5f
            val hx = (lh.x + rh.x) * 0.5f
            val hy = (lh.y + rh.y) * 0.5f
            out += JuglrCollider.Capsule(JuglrLimbKind.TORSO, sx, sy, hx, hy, radius = 0.072f)
        }

        // Arms: Upper Arm + Forearm capsules, Hand circles
        val le = current.leftElbow.valid()
        val re = current.rightElbow.valid()
        val lw = current.leftWrist.valid()
        val rw = current.rightWrist.valid()

        if (ls != null && le != null) {
            val (vx, vy) = velocityOf(le, previous?.leftElbow.valid())
            out += JuglrCollider.Capsule(JuglrLimbKind.ARM_LEFT, ls.x, ls.y, le.x, le.y, 0.030f, vx, vy)
        }
        if (le != null && lw != null) {
            val (vx, vy) = velocityOf(lw, previous?.leftWrist.valid())
            out += JuglrCollider.Capsule(JuglrLimbKind.ARM_LEFT, le.x, le.y, lw.x, lw.y, 0.032f, vx, vy)
        }
        if (lw != null) {
            val (vx, vy) = velocityOf(lw, previous?.leftWrist.valid())
            out += JuglrCollider.Circle(JuglrLimbKind.HAND_LEFT, lw.x, lw.y, HAND_RADIUS_SH, vx, vy)
        }

        if (rs != null && re != null) {
            val (vx, vy) = velocityOf(re, previous?.rightElbow.valid())
            out += JuglrCollider.Capsule(JuglrLimbKind.ARM_RIGHT, rs.x, rs.y, re.x, re.y, 0.030f, vx, vy)
        }
        if (re != null && rw != null) {
            val (vx, vy) = velocityOf(rw, previous?.rightWrist.valid())
            out += JuglrCollider.Capsule(JuglrLimbKind.ARM_RIGHT, re.x, re.y, rw.x, rw.y, 0.032f, vx, vy)
        }
        if (rw != null) {
            val (vx, vy) = velocityOf(rw, previous?.rightWrist.valid())
            out += JuglrCollider.Circle(JuglrLimbKind.HAND_RIGHT, rw.x, rw.y, HAND_RADIUS_SH, vx, vy)
        }

        // Legs: Thigh capsules, Knee circles, Ankle/Foot circles
        val lk = current.leftKnee.valid()
        val rk = current.rightKnee.valid()
        val la = current.leftAnkle.valid()
        val ra = current.rightAnkle.valid()

        if (lh != null && lk != null) {
            val (vx, vy) = velocityOf(lk, previous?.leftKnee.valid())
            out += JuglrCollider.Capsule(JuglrLimbKind.KNEE_LEFT, lh.x, lh.y, lk.x, lk.y, 0.036f, vx, vy)
        }
        if (lk != null) {
            val (vx, vy) = velocityOf(lk, previous?.leftKnee.valid())
            out += JuglrCollider.Circle(JuglrLimbKind.KNEE_LEFT, lk.x, lk.y, 0.042f, vx, vy)
        }
        if (la != null) {
            val (vx, vy) = velocityOf(la, previous?.leftAnkle.valid())
            out += JuglrCollider.Circle(JuglrLimbKind.FOOT_LEFT, la.x, la.y, 0.044f, vx, vy)
        }

        if (rh != null && rk != null) {
            val (vx, vy) = velocityOf(rk, previous?.rightKnee.valid())
            out += JuglrCollider.Capsule(JuglrLimbKind.KNEE_RIGHT, rh.x, rh.y, rk.x, rk.y, 0.036f, vx, vy)
        }
        if (rk != null) {
            val (vx, vy) = velocityOf(rk, previous?.rightKnee.valid())
            out += JuglrCollider.Circle(JuglrLimbKind.KNEE_RIGHT, rk.x, rk.y, 0.042f, vx, vy)
        }
        if (ra != null) {
            val (vx, vy) = velocityOf(ra, previous?.rightAnkle.valid())
            out += JuglrCollider.Circle(JuglrLimbKind.FOOT_RIGHT, ra.x, ra.y, 0.044f, vx, vy)
        }

        return out
    }

    fun step(
        objects: List<JuglrObject>,
        colliders: List<JuglrCollider>,
        dtSec: Float,
        gravityScale: Float,
        aspectRatio: Float,
        combo: Int,
        feverActive: Boolean
    ): StepResult {
        val ar = aspectRatio.coerceIn(0.4f, 2.5f)
        val subSteps = 2
        val subDt = dtSec / subSteps
        val events = mutableListOf<StepEvent>()
        val surviving = mutableListOf<JuglrObject>()

        for (initialObj in objects) {
            var obj = initialObj
            var consumed = false
            var dropped = false

            // Tick cooldowns once per frame
            val updatedCooldowns = obj.limbCooldowns
                .mapValues { (_, t) -> t - dtSec }
                .filterValues { it > 0f }
            obj = obj.copy(
                limbCooldowns = updatedCooldowns,
                spawnGraceSec = (obj.spawnGraceSec - dtSec).coerceAtLeast(0f)
            )

            repeat(subSteps) {
                if (consumed || dropped) return@repeat

                // Gravity & Terminal Velocity (in SH/s)
                val g = BASE_GRAVITY_SH * gravityScale * obj.kind.gravityScale
                val newVy = (obj.vy + g * subDt).coerceAtMost(TERMINAL_VELOCITY_SH)
                var newX = obj.x + (obj.vx * subDt) / ar
                var newY = obj.y + newVy * subDt
                var newVx = obj.vx
                var curVy = newVy

                // Left & Right wall boundaries (solid bouncy walls, restitution 0.8)
                val minX = obj.radius / ar
                val maxX = 1f - minX
                if (newX < minX) {
                    newX = minX
                    newVx = abs(newVx) * WALL_RESTITUTION
                } else if (newX > maxX) {
                    newX = maxX
                    newVx = -abs(newVx) * WALL_RESTITUTION
                }

                // Top edge is open; bottom edge drops the object
                if (newY - obj.radius > 1.03f) {
                    dropped = true
                    events += StepEvent.ObjectDropped(obj)
                    return@repeat
                }

                obj = obj.copy(
                    x = newX,
                    y = newY,
                    vx = newVx,
                    vy = curVy,
                    rotationDeg = (obj.rotationDeg + obj.spinDegPerSec * subDt) % 360f
                )

                // Collider checks
                if (obj.spawnGraceSec <= 0f) {
                    for (collider in colliders) {
                        if (obj.limbCooldowns.containsKey(collider.limb)) continue
                        val hit = testCollision(obj, collider, ar) ?: continue

                        if (obj.kind.isHazard) {
                            consumed = true
                            events += StepEvent.HazardHit(obj, collider.limb, hit.contactX, hit.contactY)
                            break
                        }
                        if (obj.kind.isPowerUp) {
                            consumed = true
                            events += StepEvent.PowerUpCollected(obj, collider.limb, hit.contactX, hit.contactY)
                            break
                        }

                        obj = applyBounce(obj, collider, hit, ar)
                        val mult = (1 + combo / 5).coerceAtMost(5) * (if (feverActive) 2 else 1)
                        val pts = (obj.kind.basePoints + collider.limb.baseBonus) * mult
                        events += StepEvent.ObjectHit(obj, collider.limb, hit.contactX, hit.contactY, pts)
                        break
                    }
                }
            }

            if (!consumed && !dropped) {
                surviving += obj
            }
        }

        return StepResult(objects = surviving, events = events)
    }

    private data class CollisionContact(
        val contactX: Float,
        val contactY: Float,
        val normalX: Float,
        val normalY: Float,
        val penetration: Float
    )

    private fun testCollision(
        obj: JuglrObject,
        collider: JuglrCollider,
        aspectRatio: Float
    ): CollisionContact? {
        return when (collider) {
            is JuglrCollider.Circle -> {
                val dx = (obj.x - collider.x) * aspectRatio
                val dy = obj.y - collider.y
                val dist = hypot(dx, dy)
                val minDist = obj.radius + collider.radius
                if (dist >= minDist) return null
                val nx = if (dist > 1e-4f) dx / dist else 0f
                val ny = if (dist > 1e-4f) dy / dist else -1f
                CollisionContact(
                    contactX = collider.x + (nx * collider.radius) / aspectRatio,
                    contactY = collider.y + ny * collider.radius,
                    normalX = nx,
                    normalY = ny,
                    penetration = minDist - dist
                )
            }
            is JuglrCollider.Capsule -> {
                val ax = collider.x1 * aspectRatio
                val ay = collider.y1
                val bx = collider.x2 * aspectRatio
                val by = collider.y2
                val px = obj.x * aspectRatio
                val py = obj.y

                val abx = bx - ax
                val aby = by - ay
                val abLenSq = abx * abx + aby * aby
                val t = if (abLenSq > 1e-6f) {
                    (((px - ax) * abx + (py - ay) * aby) / abLenSq).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val cx = ax + abx * t
                val cy = ay + aby * t
                val dx = px - cx
                val dy = py - cy
                val dist = hypot(dx, dy)
                val minDist = obj.radius + collider.radius
                if (dist >= minDist) return null
                val nx = if (dist > 1e-4f) dx / dist else 0f
                val ny = if (dist > 1e-4f) dy / dist else -1f
                CollisionContact(
                    contactX = (cx + nx * collider.radius) / aspectRatio,
                    contactY = cy + ny * collider.radius,
                    normalX = nx,
                    normalY = ny,
                    penetration = minDist - dist
                )
            }
        }
    }

    private fun applyBounce(
        obj: JuglrObject,
        collider: JuglrCollider,
        hit: CollisionContact,
        aspectRatio: Float
    ): JuglrObject {
        val pushX = obj.x + (hit.normalX * (hit.penetration + 0.004f)) / aspectRatio
        val pushY = obj.y + hit.normalY * (hit.penetration + 0.004f)
        val cooldowns = obj.limbCooldowns + (collider.limb to DOUBLE_HIT_COOLDOWN_SEC)

        if (collider.limb.isPassive) {
            // Passive torso soft bounce
            val dot = obj.vx * hit.normalX + obj.vy * hit.normalY
            val rx = if (dot < 0f) obj.vx - 2f * dot * hit.normalX else obj.vx
            val ry = if (dot < 0f) obj.vy - 2f * dot * hit.normalY else obj.vy
            return obj.copy(
                x = pushX,
                y = pushY,
                vx = rx * PASSIVE_TORSO_RESTITUTION,
                vy = min(ry * PASSIVE_TORSO_RESTITUTION, -0.30f),
                limbCooldowns = cooldowns
            )
        }

        // Standard reflection + fraction of limb velocity
        val dot = obj.vx * hit.normalX + obj.vy * hit.normalY
        val rx = (if (dot < 0f) obj.vx - 2f * dot * hit.normalX else obj.vx) + collider.vx * LIMB_VELOCITY_BLEND
        val ry = (if (dot < 0f) obj.vy - 2f * dot * hit.normalY else obj.vy) + collider.vy * LIMB_VELOCITY_BLEND

        val speed = max(hypot(rx, ry) * obj.kind.bounceScale, MIN_POP_VELOCITY_SH)
            .coerceAtMost(MAX_BOUNCE_SPEED_SH)

        // Force upward bias: clamp launch angle within +-MAX_UPWARD_ANGLE_DEV_DEG of straight up (-PI/2)
        val rawAngleRad = atan2(ry, rx)
        val straightUp = -PI.toFloat() / 2f
        val maxDevRad = (MAX_UPWARD_ANGLE_DEV_DEG * PI / 180.0).toFloat()

        // Normalize angle relative to straightUp into [-PI, PI]
        var delta = rawAngleRad - straightUp
        while (delta > PI.toFloat()) delta -= (2f * PI.toFloat())
        while (delta < -PI.toFloat()) delta += (2f * PI.toFloat())
        val clampedAngle = straightUp + delta.coerceIn(-maxDevRad, maxDevRad)

        val finalVx = cos(clampedAngle) * speed
        val finalVy = sin(clampedAngle) * speed

        return obj.copy(
            x = pushX,
            y = pushY,
            vx = finalVx,
            vy = finalVy,
            spinDegPerSec = (finalVx * 240f).coerceIn(-360f, 360f),
            limbCooldowns = cooldowns
        )
    }
}
