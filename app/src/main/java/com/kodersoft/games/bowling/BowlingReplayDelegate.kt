package com.kodersoft.games.bowling

import com.kodersoft.core.model.BowlingUiState
import com.kodersoft.core.model.MatchPhase
import com.kodersoft.core.model.ReplayFrame
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Manages shot replay frame buffering and playback coroutine lifecycle.
 */
class BowlingReplayDelegate(
    private val scope: CoroutineScope,
    private val gameState: MutableStateFlow<BowlingUiState>
) {
    private var lastRollReplayFrames: List<ReplayFrame> = emptyList()
    private var replayJob: Job? = null

    fun recordFrames(frames: List<ReplayFrame>) {
        lastRollReplayFrames = frames
    }

    fun hasReplayFrames(): Boolean = lastRollReplayFrames.size >= 8

    fun clear() {
        replayJob?.cancel()
        lastRollReplayFrames = emptyList()
    }

    fun playLastShotReplay() {
        val frames = lastRollReplayFrames
        val state = gameState.value
        if (frames.size < 6 || state.matchPhase == MatchPhase.ROLLING || state.matchPhase == MatchPhase.REPLAYING) return

        val savedBall = state.ball
        val savedPins = state.pins
        val savedObstacles = state.obstacles
        val returnPhase = state.matchPhase

        replayJob?.cancel()
        replayJob = scope.launch {
            try {
                runReplayPlayback(frames)
            } finally {
                gameState.update {
                    it.copy(
                        matchPhase = returnPhase,
                        ball = savedBall,
                        pins = savedPins,
                        obstacles = savedObstacles,
                        cameraFollowProgress = 0f,
                        isPinDeckCloseUp = false,
                        replayProgress = 0f
                    )
                }
            }
        }
    }

    fun skipReplay() {
        replayJob?.cancel()
    }

    suspend fun playAutoReplayIfAvailable() {
        val frames = lastRollReplayFrames
        if (frames.size < 8) return
        replayJob?.cancel()
        val job = scope.launch { runReplayPlayback(frames) }
        replayJob = job
        job.join()
    }

    suspend fun runReplayPlayback(frames: List<ReplayFrame>) {
        if (frames.isEmpty()) return
        gameState.update { it.copy(matchPhase = MatchPhase.REPLAYING, replayProgress = 0f) }
        try {
            frames.forEachIndexed { idx, frame ->
                while (gameState.value.isPaused) delay(50L)
                val progress = (idx + 1f) / frames.size
                gameState.update {
                    it.copy(
                        ball = frame.ball,
                        pins = frame.pins,
                        obstacles = frame.obstacles,
                        cameraFollowProgress = (frame.ball.z / BowlingPhysicsEngine.HEAD_PIN_Z).coerceIn(0f, 1f),
                        isPinDeckCloseUp = frame.ball.z >= BowlingPhysicsEngine.PIN_DECK_CUT_Z,
                        replayProgress = progress
                    )
                }
                delay(40L)
            }
            delay(260L)
        } finally {
            gameState.update { it.copy(cameraFollowProgress = 0f, isPinDeckCloseUp = false, replayProgress = 0f) }
        }
    }
}
