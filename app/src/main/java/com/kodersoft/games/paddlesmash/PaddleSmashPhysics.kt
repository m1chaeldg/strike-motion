package com.kodersoft.games.paddlesmash

import androidx.compose.ui.graphics.Color
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

data class PaddleSmashStepResult(
    val paddles: List<PaddleSmashPaddle>,
    val balls: List<PaddleSmashBall>,
    val bricks: List<PaddleSmashBrick>,
    val bumpers: List<PaddleSmashBumper>,
    val fallingPowerUps: List<PaddleSmashFallingPowerUp>,
    val laserBolts: List<PaddleSmashLaserBolt>,
    val particles: List<PaddleSmashParticle>,
    val popups: List<PaddleSmashScorePopup>,
    val scoreDelta: Int,
    val combo: Int,
    val bricksBrokenDelta: Int,
    val powerUpsCaughtDelta: Int,
    val paddleHitCount: Int,
    val brickHitCount: Int,
    val brickBreakCount: Int,
    val bumperHitCount: Int,
    val laserFiredCount: Int,
    val caughtPowerUps: List<PaddleSmashPowerUpType>,
    val lifeLost: Boolean,
    val nextEntityId: Long
)

object PaddleSmashPhysics {

    private const val WALL_LEFT = 0.025f
    private const val WALL_RIGHT = 0.975f
    private const val WALL_TOP = 0.085f
    private const val FLOOR_Y = 1.03f
    private const val MAX_TRAIL_POINTS = 7
    private const val MAX_BALLS = 9
    private const val POWERUP_DROP_CHANCE = 0.22f
    private const val WIDE_DURATION_MS = 12_000L
    private const val LASER_DURATION_MS = 10_000L
    private const val LASER_COOLDOWN_MS = 450L

    fun step(
        dtSec: Float,
        dtMs: Long,
        paddlesIn: List<PaddleSmashPaddle>,
        ballsIn: List<PaddleSmashBall>,
        bricksIn: List<PaddleSmashBrick>,
        bumpersIn: List<PaddleSmashBumper>,
        powerUpsIn: List<PaddleSmashFallingPowerUp>,
        lasersIn: List<PaddleSmashLaserBolt>,
        particlesIn: List<PaddleSmashParticle>,
        popupsIn: List<PaddleSmashScorePopup>,
        comboIn: Int,
        idStart: Long,
        random: Random = Random.Default
    ): PaddleSmashStepResult {
        var nextId = idStart
        var scoreDelta = 0
        var combo = comboIn
        var bricksBrokenDelta = 0
        var powerUpsCaughtDelta = 0
        var paddleHitCount = 0
        var brickHitCount = 0
        var brickBreakCount = 0
        var bumperHitCount = 0
        var laserFiredCount = 0
        val caughtPowerUps = mutableListOf<PaddleSmashPowerUpType>()

        val newParticles = particlesIn.mapNotNull { p ->
            val life = p.lifeMs - dtMs
            if (life <= 0L) null
            else {
                val ratio = life.toFloat() / p.maxLifeMs.coerceAtLeast(1L)
                p.copy(
                    x = p.x + p.vx * dtSec,
                    y = p.y + p.vy * dtSec,
                    vy = p.vy + 0.45f * dtSec,
                    alpha = ratio.coerceIn(0f, 1f),
                    lifeMs = life
                )
            }
        }.toMutableList()

        val newPopups = popupsIn.mapNotNull { pop ->
            val life = pop.lifeMs - dtMs
            if (life <= 0L) null
            else pop.copy(y = pop.y - 0.08f * dtSec, lifeMs = life)
        }.toMutableList()

        // 1. Update paddles (timers + auto-fire lasers)
        val newLasers = lasersIn.map { it.copy(y = it.y + it.vy * dtSec) }
            .filter { it.y > WALL_TOP - 0.03f }
            .toMutableList()

        val paddles = paddlesIn.map { p ->
            val newWide = (p.wideTimerMs - dtMs).coerceAtLeast(0L)
            val newLaser = (p.laserTimerMs - dtMs).coerceAtLeast(0L)
            val newGlow = (p.hitGlowMs - dtMs).coerceAtLeast(0L)
            val targetWidth = if (newWide > 0L) (p.baseWidth * 1.55f).coerceAtMost(0.38f) else p.baseWidth
            val smoothWidth = p.width + (targetWidth - p.width) * (dtSec * 12f).coerceIn(0f, 1f)

            var cooldown = (p.laserCooldownMs - dtMs).coerceAtLeast(0L)
            if (newLaser > 0L && cooldown == 0L) {
                val leftX = (p.x - smoothWidth * 0.36f).coerceIn(WALL_LEFT + 0.01f, WALL_RIGHT - 0.01f)
                val rightX = (p.x + smoothWidth * 0.36f).coerceIn(WALL_LEFT + 0.01f, WALL_RIGHT - 0.01f)
                newLasers.add(PaddleSmashLaserBolt(id = nextId++, x = leftX, y = p.y - p.height / 2f, color = ArcadeCoral))
                newLasers.add(PaddleSmashLaserBolt(id = nextId++, x = rightX, y = p.y - p.height / 2f, color = ArcadeCoral))
                laserFiredCount++
                cooldown = LASER_COOLDOWN_MS
            }

            p.copy(
                width = smoothWidth,
                wideTimerMs = newWide,
                laserTimerMs = newLaser,
                laserCooldownMs = cooldown,
                hitGlowMs = newGlow
            )
        }.toMutableList()

        // 2. Update moving bumpers
        val bumpers = bumpersIn.map { b ->
            var nx = b.x + b.vx * dtSec
            var nvx = b.vx
            val halfW = b.width / 2f
            if (nx - halfW < b.minX) {
                nx = b.minX + halfW
                nvx = abs(nvx)
            } else if (nx + halfW > b.maxX) {
                nx = b.maxX - halfW
                nvx = -abs(nvx)
            }
            b.copy(x = nx, vx = nvx, hitFlashMs = (b.hitFlashMs - dtMs).coerceAtLeast(0L))
        }.toMutableList()

        // 3. Mutable bricks & power-ups
        val bricks = bricksIn.map {
            it.copy(hitFlashMs = (it.hitFlashMs - dtMs).coerceAtLeast(0L))
        }.toMutableList()
        val powerUps = powerUpsIn.toMutableList()

        fun damageBrick(index: Int, impactX: Float, impactY: Float) {
            val brick = bricks[index]
            val remainingHp = brick.hp - 1
            if (remainingHp <= 0) {
                bricks.removeAt(index)
                bricksBrokenDelta++
                brickBreakCount++
                combo++
                val gained = brick.points + (combo.coerceAtMost(12) - 1) * 10
                scoreDelta += gained
                newPopups.add(
                    PaddleSmashScorePopup(
                        id = nextId++,
                        x = brick.x,
                        y = brick.y,
                        text = if (combo >= 3) "+$gained ×$combo" else "+$gained",
                        color = brick.color,
                        lifeMs = 700L
                    )
                )
                repeat(9) {
                    val angle = random.nextFloat() * (2f * PI.toFloat())
                    val spd = 0.14f + random.nextFloat() * 0.34f
                    newParticles.add(
                        PaddleSmashParticle(
                            x = impactX,
                            y = impactY,
                            vx = cos(angle) * spd,
                            vy = sin(angle) * spd - 0.10f,
                            color = brick.color,
                            radius = 0.006f + random.nextFloat() * 0.007f,
                            lifeMs = 480L,
                            maxLifeMs = 480L
                        )
                    )
                }
                if (random.nextFloat() < POWERUP_DROP_CHANCE) {
                    val type = PaddleSmashPowerUpType.entries[random.nextInt(PaddleSmashPowerUpType.entries.size)]
                    powerUps.add(
                        PaddleSmashFallingPowerUp(
                            id = nextId++,
                            type = type,
                            x = brick.x,
                            y = brick.y
                        )
                    )
                }
            } else {
                bricks[index] = brick.copy(
                    hp = remainingHp,
                    hitFlashMs = 140L,
                    color = if (remainingHp == 1) ArcadeAqua else ArcadeGold
                )
                brickHitCount++
                scoreDelta += 25
                repeat(4) {
                    val angle = random.nextFloat() * (2f * PI.toFloat())
                    val spd = 0.10f + random.nextFloat() * 0.18f
                    newParticles.add(
                        PaddleSmashParticle(
                            x = impactX,
                            y = impactY,
                            vx = cos(angle) * spd,
                            vy = sin(angle) * spd,
                            color = Color.White,
                            radius = 0.005f,
                            lifeMs = 260L,
                            maxLifeMs = 260L
                        )
                    )
                }
            }
        }

        // 4. Laser bolts vs Bricks & Bumpers
        val survivingLasers = mutableListOf<PaddleSmashLaserBolt>()
        for (laser in newLasers) {
            var consumed = false
            for (bi in bricks.indices) {
                val b = bricks[bi]
                if (abs(laser.x - b.x) <= b.width / 2f + 0.008f &&
                    abs(laser.y - b.y) <= b.height / 2f + 0.015f
                ) {
                    damageBrick(bi, laser.x, laser.y)
                    consumed = true
                    break
                }
            }
            if (!consumed) {
                for (mi in bumpers.indices) {
                    val m = bumpers[mi]
                    if (abs(laser.x - m.x) <= m.width / 2f + 0.006f &&
                        abs(laser.y - m.y) <= m.height / 2f + 0.012f
                    ) {
                        bumpers[mi] = m.copy(hitFlashMs = 100L)
                        bumperHitCount++
                        consumed = true
                        break
                    }
                }
            }
            if (!consumed) survivingLasers.add(laser)
        }

        // 5. Update balls & rigid-body reflections
        val survivingBalls = mutableListOf<PaddleSmashBall>()
        for (ballIn in ballsIn) {
            if (ballIn.attachedToPlayer != null) {
                val owner = paddles.firstOrNull { it.playerIndex == ballIn.attachedToPlayer } ?: paddles.firstOrNull()
                val newTimer = (ballIn.launchTimerMs - dtMs).coerceAtLeast(0L)
                val px = owner?.x ?: ballIn.x
                val py = (owner?.y ?: 0.875f) - (owner?.height ?: 0.024f) / 2f - ballIn.radius - 0.003f
                if (newTimer == 0L) {
                    val launchAngle = (-18f + random.nextFloat() * 36f) * (PI.toFloat() / 180f)
                    survivingBalls.add(
                        ballIn.copy(
                            x = px,
                            y = py,
                            vx = sin(launchAngle) * ballIn.speed,
                            vy = -cos(launchAngle) * ballIn.speed,
                            attachedToPlayer = null,
                            launchTimerMs = 0L,
                            trail = listOf(px to py)
                        )
                    )
                } else {
                    survivingBalls.add(
                        ballIn.copy(
                            x = px,
                            y = py,
                            launchTimerMs = newTimer,
                            trail = emptyList()
                        )
                    )
                }
                continue
            }

            var bx = ballIn.x + ballIn.vx * dtSec
            var by = ballIn.y + ballIn.vy * dtSec
            var bvx = ballIn.vx
            var bvy = ballIn.vy

            // Wall reflections
            if (bx - ballIn.radius < WALL_LEFT) {
                bx = WALL_LEFT + ballIn.radius
                bvx = abs(bvx)
            } else if (bx + ballIn.radius > WALL_RIGHT) {
                bx = WALL_RIGHT - ballIn.radius
                bvx = -abs(bvx)
            }
            if (by - ballIn.radius < WALL_TOP) {
                by = WALL_TOP + ballIn.radius
                bvy = abs(bvy)
            }

            // Floor check (ball lost)
            if (by - ballIn.radius > FLOOR_Y) {
                continue
            }

            // Paddle reflection (only when moving downward)
            if (bvy > 0f) {
                for (pi in paddles.indices) {
                    val p = paddles[pi]
                    val halfW = p.width / 2f + ballIn.radius * 0.55f
                    val halfH = p.height / 2f + ballIn.radius
                    if (abs(bx - p.x) <= halfW && abs(by - p.y) <= halfH && by <= p.y + p.height * 0.6f) {
                        val hitOffset = ((bx - p.x) / (p.width / 2f)).coerceIn(-1f, 1f)
                        val maxBounceRad = 62f * (PI.toFloat() / 180f)
                        val bounceAngle = hitOffset * maxBounceRad
                        val spd = hypot(bvx, bvy).coerceAtLeast(ballIn.speed)
                        bvx = sin(bounceAngle) * spd
                        bvy = -cos(bounceAngle) * spd
                        by = p.y - p.height / 2f - ballIn.radius - 0.002f
                        paddles[pi] = p.copy(hitGlowMs = 180L)
                        paddleHitCount++
                        combo = 0
                        break
                    }
                }
            }

            // Moving bumper reflection
            for (mi in bumpers.indices) {
                val m = bumpers[mi]
                val closestX = bx.coerceIn(m.x - m.width / 2f, m.x + m.width / 2f)
                val closestY = by.coerceIn(m.y - m.height / 2f, m.y + m.height / 2f)
                val dx = bx - closestX
                val dy = by - closestY
                if (dx * dx + dy * dy <= ballIn.radius * ballIn.radius) {
                    val overlapX = (m.width / 2f + ballIn.radius) - abs(bx - m.x)
                    val overlapY = (m.height / 2f + ballIn.radius) - abs(by - m.y)
                    if (overlapX < overlapY) {
                        bvx = if (bx < m.x) -abs(bvx) else abs(bvx)
                        bx += sign(bvx) * 0.004f
                    } else {
                        bvy = if (by < m.y) -abs(bvy) else abs(bvy)
                        by += sign(bvy) * 0.004f
                    }
                    bumpers[mi] = m.copy(hitFlashMs = 140L)
                    bumperHitCount++
                    break
                }
            }

            // Brick collision (at most 1 brick per substep)
            for (bi in bricks.indices) {
                val b = bricks[bi]
                val closestX = bx.coerceIn(b.x - b.width / 2f, b.x + b.width / 2f)
                val closestY = by.coerceIn(b.y - b.height / 2f, b.y + b.height / 2f)
                val dx = bx - closestX
                val dy = by - closestY
                if (dx * dx + dy * dy <= ballIn.radius * ballIn.radius) {
                    val overlapX = (b.width / 2f + ballIn.radius) - abs(bx - b.x)
                    val overlapY = (b.height / 2f + ballIn.radius) - abs(by - b.y)
                    if (overlapX < overlapY) {
                        bvx = if (bx < b.x) -abs(bvx) else abs(bvx)
                    } else {
                        bvy = if (by < b.y) -abs(bvy) else abs(bvy)
                    }
                    damageBrick(bi, closestX, closestY)
                    break
                }
            }

            // Prevent near-horizontal infinite loops
            val spd = hypot(bvx, bvy).coerceAtLeast(0.01f)
            if (abs(bvy) < spd * 0.18f) {
                val sy = if (bvy >= 0f) 1f else -1f
                bvy = sy * spd * 0.22f
                val norm = hypot(bvx, bvy)
                bvx = bvx / norm * spd
                bvy = bvy / norm * spd
            }

            val updatedTrail = (ballIn.trail + (bx to by)).takeLast(MAX_TRAIL_POINTS)
            survivingBalls.add(
                ballIn.copy(
                    x = bx,
                    y = by,
                    vx = bvx,
                    vy = bvy,
                    trail = updatedTrail
                )
            )
        }

        // 6. Falling power-ups vs Paddles
        val survivingPowerUps = mutableListOf<PaddleSmashFallingPowerUp>()
        val spawnedMultiBalls = mutableListOf<PaddleSmashBall>()
        for (pu in powerUps) {
            val ny = pu.y + pu.vy * dtSec
            if (ny > FLOOR_Y) continue
            var catcherIndex = -1
            for (pi in paddles.indices) {
                val p = paddles[pi]
                if (abs(pu.x - p.x) <= p.width / 2f + pu.radius &&
                    abs(ny - p.y) <= p.height / 2f + pu.radius
                ) {
                    catcherIndex = pi
                    break
                }
            }
            if (catcherIndex >= 0) {
                powerUpsCaughtDelta++
                caughtPowerUps.add(pu.type)
                scoreDelta += 100
                val catcher = paddles[catcherIndex]
                newPopups.add(
                    PaddleSmashScorePopup(
                        id = nextId++,
                        x = catcher.x,
                        y = catcher.y - 0.045f,
                        text = pu.type.label.uppercase(),
                        color = pu.type.color,
                        lifeMs = 900L
                    )
                )
                when (pu.type) {
                    PaddleSmashPowerUpType.WIDE_PADDLE -> {
                        paddles[catcherIndex] = catcher.copy(wideTimerMs = WIDE_DURATION_MS)
                    }
                    PaddleSmashPowerUpType.LASER -> {
                        paddles[catcherIndex] = catcher.copy(laserTimerMs = LASER_DURATION_MS, laserCooldownMs = 0L)
                    }
                    PaddleSmashPowerUpType.MULTI_BALL -> {
                        val template = survivingBalls.firstOrNull { it.attachedToPlayer == null } ?: survivingBalls.firstOrNull()
                        if (template != null && survivingBalls.size + spawnedMultiBalls.size < MAX_BALLS) {
                            val angles = listOf(-0.48f, 0.48f)
                            for (offsetAngle in angles) {
                                if (survivingBalls.size + spawnedMultiBalls.size >= MAX_BALLS) break
                                val baseSpeed = hypot(template.vx, template.vy).coerceAtLeast(template.speed)
                                val baseAngle = kotlin.math.atan2(template.vx, -template.vy) + offsetAngle
                                spawnedMultiBalls.add(
                                    template.copy(
                                        id = nextId++,
                                        vx = sin(baseAngle) * baseSpeed,
                                        vy = -cos(baseAngle) * baseSpeed,
                                        attachedToPlayer = null,
                                        launchTimerMs = 0L,
                                        color = ArcadeAqua,
                                        trail = emptyList()
                                    )
                                )
                            }
                        }
                    }
                }
            } else {
                survivingPowerUps.add(pu.copy(y = ny))
            }
        }

        val finalBalls = survivingBalls + spawnedMultiBalls
        val lifeLost = ballsIn.isNotEmpty() && finalBalls.isEmpty()

        return PaddleSmashStepResult(
            paddles = paddles,
            balls = finalBalls,
            bricks = bricks,
            bumpers = bumpers,
            fallingPowerUps = survivingPowerUps,
            laserBolts = survivingLasers,
            particles = newParticles,
            popups = newPopups,
            scoreDelta = scoreDelta,
            combo = combo,
            bricksBrokenDelta = bricksBrokenDelta,
            powerUpsCaughtDelta = powerUpsCaughtDelta,
            paddleHitCount = paddleHitCount,
            brickHitCount = brickHitCount,
            brickBreakCount = brickBreakCount,
            bumperHitCount = bumperHitCount,
            laserFiredCount = laserFiredCount,
            caughtPowerUps = caughtPowerUps,
            lifeLost = lifeLost,
            nextEntityId = nextId
        )
    }
}
