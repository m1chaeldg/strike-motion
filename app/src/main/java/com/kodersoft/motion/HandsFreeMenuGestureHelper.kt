package com.kodersoft.motion

import com.kodersoft.model.JointPoint
import com.kodersoft.model.PoseSnapshot
import kotlin.math.abs

data class PostGameGestureState(
    val overheadProgress: Float = 0f,
    val overheadConfirmed: Boolean = false,
    val exitHomeProgress: Float = 0f,
    val exitHomeConfirmed: Boolean = false
)

/**
 * Shared hands-free post-game & menu gesture detector used across Bowling, Court, Soccer, and Juglr:
 * - Raise one or both hands overhead (~1.3 s) -> Rematch / Ready
 * - Hold both arms out wide in a T-Pose (~1.3 s) -> Exit to Home
 */
class PostGameGestureTracker(
    private val holdDurationMs: Long = 1300L
) {
    private var overheadStartMs: Long = 0L
    private var overheadTriggered: Boolean = false
    private var exitStartMs: Long = 0L
    private var exitTriggered: Boolean = false

    fun reset() {
        overheadStartMs = 0L
        overheadTriggered = false
        exitStartMs = 0L
        exitTriggered = false
    }

    fun update(
        pose: PoseSnapshot?,
        nowMs: Long,
        allowOverhead: Boolean,
        allowExitHome: Boolean,
        handsFreeMode: Boolean
    ): PostGameGestureState {
        if (pose == null || !handsFreeMode) {
            reset()
            return PostGameGestureState()
        }

        val lw = pose.leftWrist?.takeIf { it.confidence > 0.35f }
        val rw = pose.rightWrist?.takeIf { it.confidence > 0.35f }
        val ls = pose.leftShoulder?.takeIf { it.confidence > 0.35f }
        val rs = pose.rightShoulder?.takeIf { it.confidence > 0.35f }
        val nose = pose.nose?.takeIf { it.confidence > 0.35f }

        val shoulderSpan = if (ls != null && rs != null) {
            abs(rs.x - ls.x).coerceIn(0.08f, 0.45f)
        } else 0.18f

        val overheadThresholdY = when {
            nose != null -> nose.y - 0.04f
            ls != null && rs != null -> minOf(ls.y, rs.y) - shoulderSpan * 0.45f
            ls != null -> ls.y - shoulderSpan * 0.45f
            rs != null -> rs.y - shoulderSpan * 0.45f
            else -> null
        }

        val isOverheadNow = allowOverhead && overheadThresholdY != null &&
            ((lw != null && lw.y < overheadThresholdY) || (rw != null && rw.y < overheadThresholdY))

        var overheadProgress = 0f
        var overheadConfirmed = false
        if (isOverheadNow) {
            if (overheadStartMs == 0L) overheadStartMs = nowMs
            val held = (nowMs - overheadStartMs).coerceAtLeast(0L)
            overheadProgress = (held / holdDurationMs.toFloat()).coerceIn(0f, 1f)
            if (held >= holdDurationMs && !overheadTriggered) {
                overheadTriggered = true
                overheadConfirmed = true
            }
        } else {
            overheadStartMs = 0L
            overheadTriggered = false
        }

        val isTPoseNow = allowExitHome && !isOverheadNow &&
            lw != null && rw != null && ls != null && rs != null &&
            abs(lw.y - ls.y) < shoulderSpan * 0.65f &&
            abs(rw.y - rs.y) < shoulderSpan * 0.65f &&
            abs(lw.x - rw.x) > shoulderSpan * 2.15f

        var exitProgress = 0f
        var exitConfirmed = false
        if (isTPoseNow) {
            if (exitStartMs == 0L) exitStartMs = nowMs
            val held = (nowMs - exitStartMs).coerceAtLeast(0L)
            exitProgress = (held / holdDurationMs.toFloat()).coerceIn(0f, 1f)
            if (held >= holdDurationMs && !exitTriggered) {
                exitTriggered = true
                exitConfirmed = true
            }
        } else {
            exitStartMs = 0L
            exitTriggered = false
        }

        return PostGameGestureState(
            overheadProgress = overheadProgress,
            overheadConfirmed = overheadConfirmed,
            exitHomeProgress = exitProgress,
            exitHomeConfirmed = exitConfirmed
        )
    }
}

data class LobbyGestureResult(
    val isFramed: Boolean = false,
    val launchProgress: Float = 0f,
    val launchTriggered: Boolean = false,
    val prevGameProgress: Float = 0f,
    val prevGameTriggered: Boolean = false,
    val nextGameProgress: Float = 0f,
    val nextGameTriggered: Boolean = false,
    val backHomeProgress: Float = 0f,
    val backHomeTriggered: Boolean = false
)

/**
 * Hands-free TV lobby & setup screen navigation:
 * - Both hands overhead (1.25 s) -> Start / Launch selected game
 * - Left hand raised alone (0.65 s) -> Previous game (Home only)
 * - Right hand raised alone (0.65 s) -> Next game (Home only)
 * - Arms wide T-Pose (1.25 s) -> Back to Home (Setup screens)
 */
class LobbyGestureTracker(
    private val launchHoldMs: Long = 1250L,
    private val navHoldMs: Long = 650L,
    private val navCooldownMs: Long = 700L
) {
    private var launchStartMs: Long = 0L
    private var launchTriggered: Boolean = false
    private var leftStartMs: Long = 0L
    private var rightStartMs: Long = 0L
    private var navCooldownUntilMs: Long = 0L
    private var backStartMs: Long = 0L
    private var backTriggered: Boolean = false

    fun reset() {
        launchStartMs = 0L
        launchTriggered = false
        leftStartMs = 0L
        rightStartMs = 0L
        navCooldownUntilMs = 0L
        backStartMs = 0L
        backTriggered = false
    }

    fun update(
        pose: PoseSnapshot?,
        nowMs: Long,
        isSetupScreen: Boolean
    ): LobbyGestureResult {
        if (pose == null) {
            launchStartMs = 0L
            launchTriggered = false
            leftStartMs = 0L
            rightStartMs = 0L
            backStartMs = 0L
            backTriggered = false
            return LobbyGestureResult(isFramed = false)
        }

        val lw = pose.leftWrist?.takeIf { it.confidence > 0.35f }
        val rw = pose.rightWrist?.takeIf { it.confidence > 0.35f }
        val ls = pose.leftShoulder?.takeIf { it.confidence > 0.35f }
        val rs = pose.rightShoulder?.takeIf { it.confidence > 0.35f }
        val nose = pose.nose?.takeIf { it.confidence > 0.35f }

        val isFramed = (ls != null || rs != null) && (nose != null || (lw != null && rw != null))
        val shoulderSpan = if (ls != null && rs != null) {
            abs(rs.x - ls.x).coerceIn(0.08f, 0.45f)
        } else 0.18f

        val thresholdY = when {
            nose != null -> nose.y - 0.03f
            ls != null && rs != null -> minOf(ls.y, rs.y) - shoulderSpan * 0.40f
            ls != null -> ls.y - shoulderSpan * 0.40f
            rs != null -> rs.y - shoulderSpan * 0.40f
            else -> null
        }

        val leftRaised = thresholdY != null && lw != null && lw.y < thresholdY
        val rightRaised = thresholdY != null && rw != null && rw.y < thresholdY
        val bothRaised = leftRaised && rightRaised

        var launchProgress = 0f
        var launchNow = false
        if (bothRaised) {
            if (launchStartMs == 0L) launchStartMs = nowMs
            val held = (nowMs - launchStartMs).coerceAtLeast(0L)
            launchProgress = (held / launchHoldMs.toFloat()).coerceIn(0f, 1f)
            if (held >= launchHoldMs && !launchTriggered) {
                launchTriggered = true
                launchNow = true
            }
            leftStartMs = 0L
            rightStartMs = 0L
        } else {
            launchStartMs = 0L
            launchTriggered = false
        }

        var prevProgress = 0f
        var prevNow = false
        var nextProgress = 0f
        var nextNow = false

        if (!isSetupScreen && !bothRaised && nowMs >= navCooldownUntilMs) {
            if (leftRaised && !rightRaised) {
                if (leftStartMs == 0L) leftStartMs = nowMs
                val held = (nowMs - leftStartMs).coerceAtLeast(0L)
                prevProgress = (held / navHoldMs.toFloat()).coerceIn(0f, 1f)
                if (held >= navHoldMs) {
                    prevNow = true
                    leftStartMs = 0L
                    navCooldownUntilMs = nowMs + navCooldownMs
                }
            } else {
                leftStartMs = 0L
            }

            if (rightRaised && !leftRaised) {
                if (rightStartMs == 0L) rightStartMs = nowMs
                val held = (nowMs - rightStartMs).coerceAtLeast(0L)
                nextProgress = (held / navHoldMs.toFloat()).coerceIn(0f, 1f)
                if (held >= navHoldMs) {
                    nextNow = true
                    rightStartMs = 0L
                    navCooldownUntilMs = nowMs + navCooldownMs
                }
            } else {
                rightStartMs = 0L
            }
        } else if (isSetupScreen) {
            leftStartMs = 0L
            rightStartMs = 0L
        }

        val isTPose = isSetupScreen && !bothRaised &&
            lw != null && rw != null && ls != null && rs != null &&
            abs(lw.y - ls.y) < shoulderSpan * 0.65f &&
            abs(rw.y - rs.y) < shoulderSpan * 0.65f &&
            abs(lw.x - rw.x) > shoulderSpan * 2.15f

        var backProgress = 0f
        var backNow = false
        if (isTPose) {
            if (backStartMs == 0L) backStartMs = nowMs
            val held = (nowMs - backStartMs).coerceAtLeast(0L)
            backProgress = (held / launchHoldMs.toFloat()).coerceIn(0f, 1f)
            if (held >= launchHoldMs && !backTriggered) {
                backTriggered = true
                backNow = true
            }
        } else {
            backStartMs = 0L
            backTriggered = false
        }

        return LobbyGestureResult(
            isFramed = isFramed,
            launchProgress = launchProgress,
            launchTriggered = launchNow,
            prevGameProgress = prevProgress,
            prevGameTriggered = prevNow,
            nextGameProgress = nextProgress,
            nextGameTriggered = nextNow,
            backHomeProgress = backProgress,
            backHomeTriggered = backNow
        )
    }
}
