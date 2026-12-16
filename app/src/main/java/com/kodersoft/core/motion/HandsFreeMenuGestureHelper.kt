package com.kodersoft.core.motion

import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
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
    val checkInProgress: Float = 0f,
    val checkInTriggered: Boolean = false,
    val skipOrUndoProgress: Float = 0f,
    val skipCheckInTriggered: Boolean = false,
    val undoCheckInTriggered: Boolean = false,
    val backHomeProgress: Float = 0f,
    val backHomeTriggered: Boolean = false
)

/**
 * Hands-free lobby & setup screen navigation:
 * Home screen:
 * - Both hands overhead (1.25 s) -> Open selected game's Lobby / Setup
 * - Left hand raised alone (0.65 s) -> Previous game
 * - Right hand raised alone (0.65 s) -> Next game
 *
 * Setup / Check-In Lobby:
 * - Both hands overhead (1.15 s) -> Player Check-In (lock onto player & add to match)
 * - Left hand raised alone (0.85 s) -> Skip Check-In & Start (0 checked in) OR Undo last player (>=1 checked in)
 * - Right hand raised alone (0.95 s) -> Start Match (>=1 checked in)
 * - Arms wide T-Pose (1.25 s) -> Back to Home
 */
class LobbyGestureTracker(
    private val launchHoldMs: Long = 1250L,
    private val checkInHoldMs: Long = 1150L,
    private val navHoldMs: Long = 650L,
    private val setupActionHoldMs: Long = 900L,
    private val navCooldownMs: Long = 700L,
    private val checkInCooldownMs: Long = 1500L
) {
    private var launchStartMs: Long = 0L
    private var launchTriggered: Boolean = false
    private var checkInStartMs: Long = 0L
    private var checkInTriggered: Boolean = false
    private var checkInCooldownUntilMs: Long = 0L
    private var leftStartMs: Long = 0L
    private var rightStartMs: Long = 0L
    private var navCooldownUntilMs: Long = 0L
    private var backStartMs: Long = 0L
    private var backTriggered: Boolean = false

    fun reset() {
        launchStartMs = 0L
        launchTriggered = false
        checkInStartMs = 0L
        checkInTriggered = false
        checkInCooldownUntilMs = 0L
        leftStartMs = 0L
        rightStartMs = 0L
        navCooldownUntilMs = 0L
        backStartMs = 0L
        backTriggered = false
    }

    fun update(
        pose: PoseSnapshot?,
        nowMs: Long,
        isSetupScreen: Boolean,
        checkedInCount: Int = 0
    ): LobbyGestureResult {
        if (pose == null) {
            launchStartMs = 0L
            launchTriggered = false
            checkInStartMs = 0L
            checkInTriggered = false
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
        var checkInProgress = 0f
        var checkInNow = false

        if (bothRaised) {
            leftStartMs = 0L
            rightStartMs = 0L
            if (!isSetupScreen) {
                if (launchStartMs == 0L) launchStartMs = nowMs
                val held = (nowMs - launchStartMs).coerceAtLeast(0L)
                launchProgress = (held / launchHoldMs.toFloat()).coerceIn(0f, 1f)
                if (held >= launchHoldMs && !launchTriggered) {
                    launchTriggered = true
                    launchNow = true
                }
            } else if (nowMs >= checkInCooldownUntilMs) {
                if (checkInStartMs == 0L) checkInStartMs = nowMs
                val held = (nowMs - checkInStartMs).coerceAtLeast(0L)
                checkInProgress = (held / checkInHoldMs.toFloat()).coerceIn(0f, 1f)
                if (held >= checkInHoldMs && !checkInTriggered) {
                    checkInTriggered = true
                    checkInNow = true
                    checkInCooldownUntilMs = nowMs + checkInCooldownMs
                }
            }
        } else {
            if (!isSetupScreen) {
                launchStartMs = 0L
                launchTriggered = false
            }
            checkInStartMs = 0L
            checkInTriggered = false
        }

        var prevProgress = 0f
        var prevNow = false
        var nextProgress = 0f
        var nextNow = false
        var skipOrUndoProgress = 0f
        var skipNow = false
        var undoNow = false

        if (!bothRaised && nowMs >= navCooldownUntilMs) {
            if (!isSetupScreen) {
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
            } else {
                // Setup / Check-in lobby:
                // Left hand = Skip Check-In & Start (when 0 checked in) OR Undo last checked-in player (>= 1)
                if (leftRaised && !rightRaised) {
                    if (leftStartMs == 0L) leftStartMs = nowMs
                    val held = (nowMs - leftStartMs).coerceAtLeast(0L)
                    skipOrUndoProgress = (held / setupActionHoldMs.toFloat()).coerceIn(0f, 1f)
                    if (held >= setupActionHoldMs) {
                        if (checkedInCount == 0) {
                            skipNow = true
                        } else {
                            undoNow = true
                        }
                        leftStartMs = 0L
                        navCooldownUntilMs = nowMs + navCooldownMs
                    }
                } else {
                    leftStartMs = 0L
                }

                // Right hand = Start Match (only when >= 1 player checked in)
                if (checkedInCount > 0 && rightRaised && !leftRaised) {
                    if (rightStartMs == 0L) rightStartMs = nowMs
                    val held = (nowMs - rightStartMs).coerceAtLeast(0L)
                    launchProgress = (held / setupActionHoldMs.toFloat()).coerceIn(0f, 1f)
                    if (held >= setupActionHoldMs && !launchTriggered) {
                        launchTriggered = true
                        launchNow = true
                        rightStartMs = 0L
                        navCooldownUntilMs = nowMs + navCooldownMs
                    }
                } else {
                    rightStartMs = 0L
                    if (!bothRaised) launchTriggered = false
                }
            }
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
            checkInProgress = checkInProgress,
            checkInTriggered = checkInNow,
            skipOrUndoProgress = skipOrUndoProgress,
            skipCheckInTriggered = skipNow,
            undoCheckInTriggered = undoNow,
            backHomeProgress = backProgress,
            backHomeTriggered = backNow
        )
    }
}
