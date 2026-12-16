package com.kodersoft.games.airslash

import com.kodersoft.games.airslash.AirSlashDifficulty
import com.kodersoft.games.airslash.AirSlashFloatingFeedback
import com.kodersoft.games.airslash.AirSlashHand
import com.kodersoft.games.airslash.AirSlashJudgment
import com.kodersoft.games.airslash.AirSlashNoteRuntime
import com.kodersoft.games.airslash.AirSlashNoteType
import com.kodersoft.games.airslash.AirSlashPlayMode
import com.kodersoft.games.airslash.AirSlashPlayerState
import com.kodersoft.games.airslash.AirSlashSongTrack
import com.kodersoft.games.airslash.AirSlashTempoChange
import com.kodersoft.games.airslash.AirSlashWallZone
import com.kodersoft.core.model.JointPoint
import com.kodersoft.games.airslash.AirSlashGestureProcessor
import com.kodersoft.games.airslash.AirSlashProcessedPose
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sign

data class AirSlashStepResult(
    val playerState: AirSlashPlayerState,
    val triggeredHits: List<Pair<AirSlashNoteType, AirSlashJudgment>> = emptyList()
)

/**
 * Core rhythm judgment, beat-to-time conversion, and scoring engine for AirSlash.
 *
 * Implements camera-compensated judgment windows:
 * - Perfect: +-55 ms (100%)
 * - Great:   +-105 ms (70%)
 * - Good:    +-155 ms (40%)
 * - Miss:    > 155 ms (0%, resets combo)
 */
object AirSlashRhythmEngine {

    const val PERFECT_WINDOW_SEC = 0.055f
    const val GREAT_WINDOW_SEC = 0.105f
    const val GOOD_WINDOW_SEC = 0.155f
    const val SUSTAIN_GRACE_MS = 100L

    private const val BASE_SCORE = 100f
    private const val HIT_RADIUS_NORM = 0.125f

    fun beatToTimeSec(
        beat: Float,
        baseBpm: Float,
        tempoChanges: List<AirSlashTempoChange>,
        offsetMs: Int
    ): Float {
        if (tempoChanges.isEmpty()) {
            return (beat * 60f / baseBpm) + (offsetMs / 1000f)
        }
        var currentBeat = 0f
        var currentBpm = baseBpm
        var accSec = offsetMs / 1000f

        for (tc in tempoChanges) {
            if (tc.beat >= beat) break
            if (tc.beat > currentBeat) {
                accSec += (tc.beat - currentBeat) * 60f / currentBpm
                currentBeat = tc.beat
            }
            currentBpm = tc.bpm
        }
        accSec += (beat - currentBeat) * 60f / currentBpm
        return accSec
    }

    fun buildRuntimeNotes(
        track: AirSlashSongTrack,
        mode: AirSlashPlayMode,
        difficulty: AirSlashDifficulty
    ): List<AirSlashNoteRuntime> {
        val raw = if (mode == AirSlashPlayMode.SLASH) track.slashNotes else track.catchNotes
        val filtered = if (difficulty.densityStep <= 1) {
            raw
        } else {
            raw.filterIndexed { index, note ->
                index % difficulty.densityStep == 0 || note.type == AirSlashNoteType.OBSTACLE_WALL
            }
        }
        return filtered.map { note ->
            val hitSec = beatToTimeSec(note.beat, track.bpm, track.tempoChanges, track.offsetMs)
            val endSec = if (note.durationBeats > 0f) {
                beatToTimeSec(note.beat + note.durationBeats, track.bpm, track.tempoChanges, track.offsetMs)
            } else {
                hitSec
            }
            AirSlashNoteRuntime(
                note = note,
                hitTimeSec = hitSec,
                endTimeSec = endSec
            )
        }
    }

    fun comboMultiplier(combo: Int): Int {
        return when {
            combo >= 30 -> 8
            combo >= 20 -> 4
            combo >= 10 -> 2
            else -> 1
        }
    }

    fun classifyJudgment(absDeltaSec: Float): AirSlashJudgment? {
        return when {
            absDeltaSec <= PERFECT_WINDOW_SEC -> AirSlashJudgment.PERFECT
            absDeltaSec <= GREAT_WINDOW_SEC -> AirSlashJudgment.GREAT
            absDeltaSec <= GOOD_WINDOW_SEC -> AirSlashJudgment.GOOD
            else -> null
        }
    }

    fun computeScore(
        judgment: AirSlashJudgment,
        comboBeforeHit: Int,
        swingSpeedSw: Float,
        isSlashMode: Boolean
    ): Int {
        if (judgment == AirSlashJudgment.MISS) return 0
        val mult = comboMultiplier(comboBeforeHit)
        val impactBonus = if (isSlashMode && swingSpeedSw >= AirSlashGestureProcessor.MIN_SLASH_SPEED_SW_PER_SEC) {
            val t = ((swingSpeedSw - AirSlashGestureProcessor.MIN_SLASH_SPEED_SW_PER_SEC) /
                (AirSlashGestureProcessor.MAX_SLASH_SPEED_SW_PER_SEC - AirSlashGestureProcessor.MIN_SLASH_SPEED_SW_PER_SEC))
                .coerceIn(0f, 1f)
            BASE_SCORE * 0.30f * t
        } else {
            0f
        }
        return ((BASE_SCORE * judgment.weight * mult) + impactBonus).toInt()
    }

    fun stepPlayer(
        player: AirSlashPlayerState,
        pose: AirSlashProcessedPose?,
        songTimeSec: Float,
        avOffsetMs: Int,
        playMode: AirSlashPlayMode,
        dtSec: Float,
        nextFeedbackId: () -> Long
    ): AirSlashStepResult {
        val effectiveTime = songTimeSec + (avOffsetMs / 1000f)
        val nowMs = pose?.timestampMs ?: System.currentTimeMillis()
        val hits = mutableListOf<Pair<AirSlashNoteType, AirSlashJudgment>>()

        var score = player.score
        var combo = player.combo
        var maxCombo = player.maxCombo
        var perfects = player.perfectCount
        var greats = player.greatCount
        var goods = player.goodCount
        var misses = player.missCount

        val newFeedbacks = player.feedbacks
            .mapNotNull { fb ->
                val age = fb.ageSec + dtSec
                if (age >= 0.75f) null else fb.copy(ageSec = age, y = fb.y - dtSec * 0.08f)
            }
            .toMutableList()

        fun applyJudgment(
            judgment: AirSlashJudgment,
            noteType: AirSlashNoteType,
            x: Float,
            y: Float,
            speedSw: Float = 0f,
            extraText: String = ""
        ) {
            if (judgment == AirSlashJudgment.MISS) {
                combo = 0
                misses++
            } else {
                val pts = computeScore(
                    judgment = judgment,
                    comboBeforeHit = combo,
                    swingSpeedSw = speedSw,
                    isSlashMode = playMode == AirSlashPlayMode.SLASH && noteType == AirSlashNoteType.DIRECTIONAL_SLASH
                )
                score += pts
                combo++
                if (combo > maxCombo) maxCombo = combo
                when (judgment) {
                    AirSlashJudgment.PERFECT -> perfects++
                    AirSlashJudgment.GREAT -> greats++
                    AirSlashJudgment.GOOD -> goods++
                    AirSlashJudgment.MISS -> misses++
                }
            }
            hits.add(noteType to judgment)
            newFeedbacks.add(
                AirSlashFloatingFeedback(
                    id = nextFeedbackId(),
                    text = judgment.label,
                    subText = extraText,
                    x = x,
                    y = y,
                    color = judgment.color
                )
            )
        }

        val updatedNotes = player.notes.map { rt ->
            if (rt.resolved) return@map rt
            val note = rt.note
            val delta = effectiveTime - rt.hitTimeSec
            val absDelta = abs(delta)

            when (note.type) {
                AirSlashNoteType.DIRECTIONAL_SLASH -> {
                    if (delta > GOOD_WINDOW_SEC) {
                        applyJudgment(AirSlashJudgment.MISS, note.type, note.posX, note.posY)
                        return@map rt.copy(resolved = true, judgment = AirSlashJudgment.MISS)
                    }
                    val j = classifyJudgment(absDelta)
                    if (j != null && pose != null) {
                        val hitSpeed = checkDirectionalSlash(note.hand, note.posX, note.posY, note.dirDeg, pose)
                        if (hitSpeed != null) {
                            val bonusTag = if (hitSpeed >= 4.2f) "POWER!" else ""
                            applyJudgment(j, note.type, note.posX, note.posY, hitSpeed, bonusTag)
                            return@map rt.copy(resolved = true, judgment = j)
                        }
                    }
                    rt
                }

                AirSlashNoteType.CROSS_SLASH -> {
                    if (delta > GOOD_WINDOW_SEC) {
                        applyJudgment(AirSlashJudgment.MISS, note.type, note.posX, note.posY)
                        return@map rt.copy(resolved = true, judgment = AirSlashJudgment.MISS)
                    }
                    val j = classifyJudgment(absDelta)
                    if (j != null && pose != null && checkCrossSlash(pose)) {
                        val avgSpeed = (pose.leftSpeedSw + pose.rightSpeedSw) * 0.5f
                        applyJudgment(j, note.type, note.posX, note.posY, avgSpeed, "CROSS!")
                        return@map rt.copy(resolved = true, judgment = j)
                    }
                    rt
                }

                AirSlashNoteType.CATCH_TAP -> {
                    if (delta > GOOD_WINDOW_SEC) {
                        applyJudgment(AirSlashJudgment.MISS, note.type, note.posX, note.posY)
                        return@map rt.copy(resolved = true, judgment = AirSlashJudgment.MISS)
                    }
                    val j = classifyJudgment(absDelta)
                    if (j != null && pose != null && checkHandOverlap(note.hand, note.posX, note.posY, pose)) {
                        applyJudgment(j, note.type, note.posX, note.posY)
                        return@map rt.copy(resolved = true, judgment = j)
                    }
                    rt
                }

                AirSlashNoteType.SUSTAIN_SLIDE -> {
                    val totalDur = (rt.endTimeSec - rt.hitTimeSec).coerceAtLeast(0.25f)
                    if (effectiveTime < rt.hitTimeSec - GOOD_WINDOW_SEC) {
                        return@map rt
                    }
                    val progress = ((effectiveTime - rt.hitTimeSec) / totalDur).coerceIn(0f, 1f)
                    val targetX = note.posX + (note.endPosX - note.posX) * progress
                    val targetY = note.posY + (note.endPosY - note.posY) * progress
                    val overlapping = pose != null && checkHandOverlap(note.hand, targetX, targetY, pose, HIT_RADIUS_NORM * 1.25f)
                    val lastOverlap = if (overlapping) nowMs else rt.sustainLastOverlapMs
                    val withinGrace = overlapping || (lastOverlap > 0L && (nowMs - lastOverlap) <= SUSTAIN_GRACE_MS)

                    if (effectiveTime >= rt.endTimeSec) {
                        val j = if (rt.sustainProgress >= 0.55f) AirSlashJudgment.PERFECT else AirSlashJudgment.MISS
                        applyJudgment(j, note.type, targetX, targetY, extraText = if (j != AirSlashJudgment.MISS) "SLIDE!" else "")
                        return@map rt.copy(resolved = true, judgment = j, sustainProgress = progress)
                    }
                    val nextProg = if (withinGrace) (rt.sustainProgress + dtSec / totalDur).coerceIn(0f, 1f) else rt.sustainProgress
                    rt.copy(
                        sustainActive = withinGrace,
                        sustainLastOverlapMs = lastOverlap,
                        sustainProgress = nextProg
                    )
                }

                AirSlashNoteType.WHEEL_SPIRAL -> {
                    if (effectiveTime < rt.hitTimeSec - GOOD_WINDOW_SEC) return@map rt
                    val wrist = selectPrimaryWrist(note.hand, pose)
                    var accum = rt.wheelAccumDeg
                    var prevAng = rt.wheelPrevAngleDeg
                    if (wrist != null) {
                        val ang = AirSlashGestureProcessor.angleDeg(wrist.x - note.posX, wrist.y - note.posY)
                        if (prevAng != null) {
                            accum += abs(AirSlashGestureProcessor.shortestAngleDeltaDeg(prevAng, ang))
                        }
                        prevAng = ang
                    }
                    if (accum >= 240f) {
                        applyJudgment(AirSlashJudgment.PERFECT, note.type, note.posX, note.posY, extraText = "SPIN!")
                        return@map rt.copy(resolved = true, judgment = AirSlashJudgment.PERFECT, wheelAccumDeg = accum)
                    }
                    if (effectiveTime > rt.endTimeSec + GOOD_WINDOW_SEC) {
                        val j = if (accum >= 140f) AirSlashJudgment.GOOD else AirSlashJudgment.MISS
                        applyJudgment(j, note.type, note.posX, note.posY)
                        return@map rt.copy(resolved = true, judgment = j, wheelAccumDeg = accum)
                    }
                    rt.copy(wheelAccumDeg = accum, wheelPrevAngleDeg = prevAng)
                }

                AirSlashNoteType.BIG_STAR_DRUM -> {
                    if (effectiveTime < rt.hitTimeSec - GOOD_WINDOW_SEC) return@map rt
                    var reversals = rt.drumReversals
                    var prevSign = rt.drumPrevVySign
                    if (pose != null) {
                        val vy = (pose.leftVySw + pose.rightVySw) * 0.5f
                        if (abs(vy) >= 1.2f) {
                            val s = sign(vy).toInt()
                            if (prevSign != 0 && s != prevSign) {
                                reversals++
                            }
                            prevSign = s
                        }
                    }
                    if (effectiveTime > rt.endTimeSec + GOOD_WINDOW_SEC) {
                        val j = when {
                            reversals >= 5 -> AirSlashJudgment.PERFECT
                            reversals >= 3 -> AirSlashJudgment.GREAT
                            reversals >= 2 -> AirSlashJudgment.GOOD
                            else -> AirSlashJudgment.MISS
                        }
                        applyJudgment(j, note.type, note.posX, note.posY, extraText = "${reversals}x DRUM!")
                        return@map rt.copy(resolved = true, judgment = j, drumReversals = reversals)
                    }
                    rt.copy(drumReversals = reversals, drumPrevVySign = prevSign)
                }

                AirSlashNoteType.OBSTACLE_WALL -> {
                    if (effectiveTime < rt.hitTimeSec) return@map rt
                    val head = pose?.headCenterNorm
                    val hitNow = if (head != null) isInsideWallHazard(head, pose.shoulderSpanNorm, note.wallZone) else false
                    val everHit = rt.wallHit || hitNow
                    if (effectiveTime >= rt.endTimeSec) {
                        val j = if (!everHit) AirSlashJudgment.PERFECT else AirSlashJudgment.MISS
                        applyJudgment(j, note.type, 0.5f, 0.35f, extraText = if (!everHit) "DODGED!" else "HIT WALL!")
                        return@map rt.copy(resolved = true, judgment = j, wallHit = everHit)
                    }
                    rt.copy(wallHit = everHit)
                }
            }
        }

        // Rough calorie estimate (~0.09 kcal/sec base + arm swing energy)
        val swingEnergy = pose?.let { (it.leftSpeedSw + it.rightSpeedSw) * 0.012f } ?: 0f
        val calories = player.caloriesBurned + (0.065f + swingEnergy) * dtSec

        return AirSlashStepResult(
            playerState = player.copy(
                score = score,
                combo = combo,
                maxCombo = maxCombo,
                multiplier = comboMultiplier(combo),
                perfectCount = perfects,
                greatCount = greats,
                goodCount = goods,
                missCount = misses,
                caloriesBurned = calories,
                leftWristNorm = pose?.leftWristNorm ?: player.leftWristNorm,
                rightWristNorm = pose?.rightWristNorm ?: player.rightWristNorm,
                leftWristPrevNorm = pose?.leftWristPrevNorm ?: player.leftWristPrevNorm,
                rightWristPrevNorm = pose?.rightWristPrevNorm ?: player.rightWristPrevNorm,
                leftWristSpeedSw = pose?.leftSpeedSw ?: 0f,
                rightWristSpeedSw = pose?.rightSpeedSw ?: 0f,
                headBoxCenter = pose?.headCenterNorm ?: player.headBoxCenter,
                notes = updatedNotes,
                feedbacks = newFeedbacks
            ),
            triggeredHits = hits
        )
    }

    private fun checkDirectionalSlash(
        hand: AirSlashHand,
        noteX: Float,
        noteY: Float,
        dirDeg: Float,
        pose: AirSlashProcessedPose
    ): Float? {
        val candidates = when (hand) {
            AirSlashHand.LEFT -> listOf(
                Triple(pose.leftWristPrevNorm, pose.leftWristNorm, Triple(pose.leftVxSw, pose.leftVySw, pose.leftSpeedSw))
            )
            AirSlashHand.RIGHT -> listOf(
                Triple(pose.rightWristPrevNorm, pose.rightWristNorm, Triple(pose.rightVxSw, pose.rightVySw, pose.rightSpeedSw))
            )
            AirSlashHand.BOTH -> listOf(
                Triple(pose.leftWristPrevNorm, pose.leftWristNorm, Triple(pose.leftVxSw, pose.leftVySw, pose.leftSpeedSw)),
                Triple(pose.rightWristPrevNorm, pose.rightWristNorm, Triple(pose.rightVxSw, pose.rightVySw, pose.rightSpeedSw))
            )
        }
        for ((prev, curr, vel) in candidates) {
            if (prev == null || curr == null) continue
            val (vx, vy, speed) = vel
            if (speed < AirSlashGestureProcessor.MIN_SLASH_SPEED_SW_PER_SEC) continue
            if (!AirSlashGestureProcessor.matchesSlashDirection(vx, vy, dirDeg)) continue
            if (AirSlashGestureProcessor.segmentIntersectsCircle(prev.x, prev.y, curr.x, curr.y, noteX, noteY, HIT_RADIUS_NORM)) {
                return speed
            }
        }
        return null
    }

    private fun checkCrossSlash(pose: AirSlashProcessedPose): Boolean {
        val lp = pose.leftWristPrevNorm ?: return false
        val lc = pose.leftWristNorm ?: return false
        val rp = pose.rightWristPrevNorm ?: return false
        val rc = pose.rightWristNorm ?: return false

        val leftCrossed = (lp.x <= 0.52f && lc.x >= 0.48f) || (lp.x >= 0.48f && lc.x <= 0.52f)
        val rightCrossed = (rp.x >= 0.48f && rc.x <= 0.52f) || (rp.x <= 0.52f && rc.x >= 0.48f)
        val fastEnough = pose.leftSpeedSw >= 1.8f && pose.rightSpeedSw >= 1.8f
        val oppositeX = (pose.leftVxSw * pose.rightVxSw) < 0f
        return leftCrossed && rightCrossed && fastEnough && oppositeX
    }

    private fun checkHandOverlap(
        hand: AirSlashHand,
        noteX: Float,
        noteY: Float,
        pose: AirSlashProcessedPose,
        radius: Float = HIT_RADIUS_NORM
    ): Boolean {
        val wrists = when (hand) {
            AirSlashHand.LEFT -> listOfNotNull(pose.leftWristNorm)
            AirSlashHand.RIGHT -> listOfNotNull(pose.rightWristNorm)
            AirSlashHand.BOTH -> listOfNotNull(pose.leftWristNorm, pose.rightWristNorm)
        }
        return wrists.any { w ->
            hypot((w.x - noteX).toDouble(), (w.y - noteY).toDouble()) <= radius
        }
    }

    private fun selectPrimaryWrist(hand: AirSlashHand, pose: AirSlashProcessedPose?): JointPoint? {
        if (pose == null) return null
        return when (hand) {
            AirSlashHand.LEFT -> pose.leftWristNorm
            AirSlashHand.RIGHT -> pose.rightWristNorm
            AirSlashHand.BOTH -> pose.rightWristNorm ?: pose.leftWristNorm
        }
    }

    private fun isInsideWallHazard(head: JointPoint, shoulderSpan: Float, zone: AirSlashWallZone): Boolean {
        val halfBox = shoulderSpan * 0.45f
        return when (zone) {
            AirSlashWallZone.LEFT_HALF -> (head.x - halfBox) < 0.48f
            AirSlashWallZone.RIGHT_HALF -> (head.x + halfBox) > 0.52f
            AirSlashWallZone.TOP_BAR -> head.y < 0.44f
        }
    }
}
