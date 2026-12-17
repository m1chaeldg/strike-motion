package com.kodersoft.games.courtkings

import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.OneEuroFilter
import kotlin.math.abs

data class CourtKingsPoseAction(
    val playerX: Float,
    val dribbled: Boolean = false,
    val crossover: Boolean = false,
    val shotTriggered: Boolean = false,
    val contesting: Boolean = false
)

class CourtKingsGestureProcessor {
    private val hipXFilter = OneEuroFilter(minCutoff = 1.3f, beta = 0.05f)
    private val wristYFilter = OneEuroFilter(minCutoff = 1.5f, beta = 0.06f)

    private var prevHipX: Float? = null
    private var prevWristY: Float? = null
    private var prevTimeMs: Long = 0L
    private var lastActionMs: Long = 0L

    fun reset() {
        hipXFilter.reset()
        wristYFilter.reset()
        prevHipX = null
        prevWristY = null
        prevTimeMs = 0L
        lastActionMs = 0L
    }

    fun processPose(pose: PoseSnapshot?): CourtKingsPoseAction? {
        if (pose == null) return null
        val nowMs = pose.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        val lHip = pose.leftHip
        val rHip = pose.rightHip
        val rawHipX = when {
            lHip != null && rHip != null -> (lHip.x + rHip.x) * 0.5f
            lHip != null -> lHip.x
            rHip != null -> rHip.x
            else -> 0.5f
        }
        val sx = hipXFilter.filter(rawHipX, nowMs).coerceIn(0.18f, 0.82f)
        val wrist = pose.rightWrist ?: pose.leftWrist
        val shoulderY = pose.rightShoulder?.y ?: pose.leftShoulder?.y ?: 0.35f
        val sy = wrist?.let { wristYFilter.filter(it.y, nowMs) } ?: 0.55f

        val contesting = sy < shoulderY
        var dribbled = false
        var crossover = false
        var shot = false

        val py = prevWristY
        val px = prevHipX
        if (py != null && px != null && nowMs - lastActionMs >= 320L) {
            val dt = ((nowMs - prevTimeMs).coerceAtLeast(8L)) / 1000f
            val vy = (sy - py) / dt
            val vx = (sx - px) / dt
            when {
                vy < -0.95f && sy < shoulderY + 0.04f -> {
                    shot = true
                    lastActionMs = nowMs
                }
                abs(vx) > 0.75f -> {
                    crossover = true
                    lastActionMs = nowMs
                }
                vy > 0.65f && sy > 0.52f -> {
                    dribbled = true
                    lastActionMs = nowMs
                }
            }
        }
        prevHipX = sx
        prevWristY = sy
        prevTimeMs = nowMs
        return CourtKingsPoseAction(
            playerX = sx,
            dribbled = dribbled,
            crossover = crossover,
            shotTriggered = shot,
            contesting = contesting
        )
    }
}
