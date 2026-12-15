package com.kodersoft.engine

import com.kodersoft.model.FrameScore
import com.kodersoft.model.PlayerMatchState

object BowlingRulesEngine {

    fun recordRoll(
        player: PlayerMatchState,
        frameIndex: Int,
        pinsKnocked: Int
    ): PlayerMatchState {
        val totalFrames = player.frames.size.coerceAtLeast(1)
        val lastFrameIdx = totalFrames - 1
        val clampedPins = pinsKnocked.coerceIn(0, 10)
        val updatedFrames = player.frames.toMutableList()
        val current = updatedFrames[frameIndex]
        val newRolls = current.rolls + clampedPins
        updatedFrames[frameIndex] = current.copy(rolls = newRolls)

        val allRolls = flattenRollsWithFrameStart(updatedFrames)
        var runningTotal = 0
        var totalStrikes = 0
        var totalSpares = 0

        for (i in 0 until totalFrames) {
            val f = updatedFrames[i]
            val startIdx = allRolls.frameStartIndices[i]
            val r = f.rolls

            if (i < lastFrameIdx) {
                if (r.isNotEmpty() && r[0] == 10) {
                    totalStrikes++
                    val bonus1 = allRolls.rolls.getOrNull(startIdx + 1)
                    val bonus2 = allRolls.rolls.getOrNull(startIdx + 2)
                    if (bonus1 != null && bonus2 != null) {
                        runningTotal += 10 + bonus1 + bonus2
                        updatedFrames[i] = f.copy(cumulativeScore = runningTotal)
                    } else {
                        updatedFrames[i] = f.copy(cumulativeScore = null)
                    }
                } else if (r.size >= 2) {
                    val framePins = r[0] + r[1]
                    if (framePins == 10) {
                        totalSpares++
                        val bonus1 = allRolls.rolls.getOrNull(startIdx + 2)
                        if (bonus1 != null) {
                            runningTotal += 10 + bonus1
                            updatedFrames[i] = f.copy(cumulativeScore = runningTotal)
                        } else {
                            updatedFrames[i] = f.copy(cumulativeScore = null)
                        }
                    } else {
                        runningTotal += framePins
                        updatedFrames[i] = f.copy(cumulativeScore = runningTotal)
                    }
                } else {
                    updatedFrames[i] = f.copy(cumulativeScore = null)
                }
            } else {
                if (r.isNotEmpty() && r[0] == 10) totalStrikes++
                if (r.size >= 2 && r[0] == 10 && r[1] == 10) totalStrikes++
                if (r.size >= 3 && r[2] == 10 && (r[1] == 10 || r[0] + r[1] == 10)) totalStrikes++
                if (r.size >= 2 && r[0] < 10 && r[0] + r[1] == 10) totalSpares++
                if (r.size >= 3 && r[0] == 10 && r[1] < 10 && r[1] + r[2] == 10) totalSpares++

                if (isFrameComplete(totalFrames, r, totalFrames)) {
                    runningTotal += r.sum()
                    updatedFrames[i] = f.copy(cumulativeScore = runningTotal)
                } else {
                    updatedFrames[i] = f.copy(cumulativeScore = null)
                }
            }
        }

        val isStrikeRoll = when {
            frameIndex < lastFrameIdx -> newRolls.size == 1 && clampedPins == 10
            else -> clampedPins == 10 && (
                newRolls.size == 1 ||
                    (newRolls.size == 2 && newRolls[0] == 10) ||
                    (newRolls.size == 3 && (newRolls[1] == 10 || newRolls[0] + newRolls[1] == 10))
                )
        }
        val isSpareRoll = when {
            frameIndex < lastFrameIdx -> newRolls.size == 2 && newRolls[0] < 10 && (newRolls[0] + newRolls[1] == 10)
            else -> (newRolls.size == 2 && newRolls[0] < 10 && newRolls[0] + newRolls[1] == 10) ||
                (newRolls.size == 3 && newRolls[0] == 10 && newRolls[1] < 10 && newRolls[1] + newRolls[2] == 10)
        }
        val frameDone = isFrameComplete(frameIndex + 1, newRolls, totalFrames)

        val nextStrikeStreak = if (isStrikeRoll) player.consecutiveStrikes + 1 else 0
        val nextMarkStreak = when {
            isStrikeRoll || isSpareRoll -> player.consecutiveMarks + 1
            frameDone -> 0 // Open frame resets mark streak
            else -> player.consecutiveMarks // First non-strike ball still has a chance for spare
        }

        val bestDisplayTotal = updatedFrames.mapNotNull { it.cumulativeScore }.lastOrNull()
            ?: (runningTotal + currentUnresolvedPins(updatedFrames))

        return player.copy(
            frames = updatedFrames,
            totalScore = updatedFrames.mapNotNull { it.cumulativeScore }.lastOrNull() ?: bestDisplayTotal,
            strikes = totalStrikes,
            spares = totalSpares,
            consecutiveStrikes = nextStrikeStreak,
            consecutiveMarks = nextMarkStreak
        )
    }

    private fun currentUnresolvedPins(frames: List<FrameScore>): Int {
        return frames.filter { it.cumulativeScore == null }.sumOf { it.rolls.sum() }
    }

    fun isFrameComplete(frameNumber: Int, rolls: List<Int>, totalFrames: Int = 10): Boolean {
        if (frameNumber < totalFrames) {
            return (rolls.size == 1 && rolls[0] == 10) || rolls.size >= 2
        }
        if (rolls.size < 2) return false
        val firstTwo = rolls[0] + rolls[1]
        val earnedThird = rolls[0] == 10 || firstTwo >= 10
        return if (earnedThird) rolls.size >= 3 else true
    }

    fun needsPinResetBeforeNextRoll(frameNumber: Int, rolls: List<Int>, totalFrames: Int = 10): Boolean {
        if (rolls.isEmpty()) return true
        if (frameNumber < totalFrames) return false
        return when (rolls.size) {
            1 -> rolls[0] == 10
            2 -> rolls[1] == 10 || (rolls[0] < 10 && rolls[0] + rolls[1] == 10)
            else -> false
        }
    }

    fun formatRollSymbol(frameNumber: Int, rollIndex: Int, rolls: List<Int>, totalFrames: Int = 10): String {
        val value = rolls.getOrNull(rollIndex) ?: return ""
        if (frameNumber < totalFrames) {
            return when {
                rollIndex == 0 && value == 10 -> "X"
                rollIndex == 1 && rolls[0] + value == 10 -> "/"
                value == 0 -> "-"
                else -> value.toString()
            }
        }
        return when (rollIndex) {
            0 -> when (value) {
                10 -> "X"
                0 -> "-"
                else -> value.toString()
            }
            1 -> when {
                rolls[0] == 10 && value == 10 -> "X"
                rolls[0] < 10 && rolls[0] + value == 10 -> "/"
                value == 0 -> "-"
                else -> value.toString()
            }
            2 -> when {
                (rolls[1] == 10 || (rolls[0] < 10 && rolls[0] + rolls[1] == 10)) && value == 10 -> "X"
                rolls[0] == 10 && rolls[1] < 10 && rolls[1] + value == 10 -> "/"
                value == 0 -> "-"
                else -> value.toString()
            }
            else -> ""
        }
    }

    private data class FlattenedRolls(
        val rolls: List<Int>,
        val frameStartIndices: IntArray
    )

    private fun flattenRollsWithFrameStart(frames: List<FrameScore>): FlattenedRolls {
        val all = ArrayList<Int>(frames.size * 2 + 1)
        val starts = IntArray(frames.size)
        for (i in frames.indices) {
            starts[i] = all.size
            all.addAll(frames[i].rolls)
        }
        return FlattenedRolls(all, starts)
    }
}
