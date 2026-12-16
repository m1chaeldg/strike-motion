package com.kodersoft.engine

import com.kodersoft.games.airslash.AirSlashBeatNote
import com.kodersoft.games.airslash.AirSlashHand
import com.kodersoft.games.airslash.AirSlashJudgment
import com.kodersoft.games.airslash.AirSlashNoteRuntime
import com.kodersoft.games.airslash.AirSlashNoteType
import com.kodersoft.games.airslash.AirSlashPlayMode
import com.kodersoft.games.airslash.AirSlashPlayerState
import com.kodersoft.games.airslash.AirSlashRank
import com.kodersoft.games.airslash.AirSlashTempoChange
import com.kodersoft.games.airslash.AirSlashWallZone
import com.kodersoft.core.model.JointPoint
import com.kodersoft.games.airslash.AirSlashGestureProcessor
import com.kodersoft.games.airslash.AirSlashProcessedPose
import com.kodersoft.games.airslash.AirSlashRhythmEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AirSlashRhythmEngineTest {

    @Test
    fun beatToTimeSec_handlesTempoChangesAndOffset() {
        val changes = listOf(AirSlashTempoChange(beat = 4f, bpm = 120f))
        // First 4 beats at 60 BPM = 4.0s, next 2 beats at 120 BPM = 1.0s, + 50ms offset = 5.05s
        val t = AirSlashRhythmEngine.beatToTimeSec(
            beat = 6f,
            baseBpm = 60f,
            tempoChanges = changes,
            offsetMs = 50
        )
        assertEquals(5.05f, t, 0.001f)
    }

    @Test
    fun classifyJudgment_respectsCameraCompensatedWindows() {
        assertEquals(AirSlashJudgment.PERFECT, AirSlashRhythmEngine.classifyJudgment(0.050f))
        assertEquals(AirSlashJudgment.GREAT, AirSlashRhythmEngine.classifyJudgment(0.090f))
        assertEquals(AirSlashJudgment.GOOD, AirSlashRhythmEngine.classifyJudgment(0.150f))
        assertNull(AirSlashRhythmEngine.classifyJudgment(0.160f))
    }

    @Test
    fun computeScore_appliesComboMultiplierAndImpactBonus() {
        val base = AirSlashRhythmEngine.computeScore(
            judgment = AirSlashJudgment.PERFECT,
            comboBeforeHit = 0,
            swingSpeedSw = 2.2f,
            isSlashMode = true
        )
        assertEquals(100, base)

        val maxImpact = AirSlashRhythmEngine.computeScore(
            judgment = AirSlashJudgment.PERFECT,
            comboBeforeHit = 20, // 4x multiplier
            swingSpeedSw = 6.5f, // +30% impact bonus = +30
            isSlashMode = true
        )
        assertEquals(430, maxImpact)
    }

    @Test
    fun sweptCollision_catchesFastTunnelingSlash() {
        // Segment passes straight through circle center (0.5, 0.5) without endpoints inside
        assertTrue(
            AirSlashGestureProcessor.segmentIntersectsCircle(
                ax = 0.1f, ay = 0.5f,
                bx = 0.9f, by = 0.5f,
                cx = 0.5f, cy = 0.5f,
                radius = 0.10f
            )
        )
        assertFalse(
            AirSlashGestureProcessor.segmentIntersectsCircle(
                ax = 0.1f, ay = 0.2f,
                bx = 0.9f, by = 0.2f,
                cx = 0.5f, cy = 0.5f,
                radius = 0.10f
            )
        )
    }

    @Test
    fun matchesSlashDirection_enforces45DegreeTolerance() {
        // Target 90 deg (South: vx=0, vy=1)
        assertTrue(AirSlashGestureProcessor.matchesSlashDirection(0f, 3f, 90f))
        assertTrue(AirSlashGestureProcessor.matchesSlashDirection(2f, 2.5f, 90f)) // ~38 deg
        assertFalse(AirSlashGestureProcessor.matchesSlashDirection(3f, 0.5f, 90f)) // ~80 deg
    }

    @Test
    fun stepPlayer_hitsDirectionalSlashAndUpdatesRank() {
        val note = AirSlashBeatNote(
            id = 1L,
            beat = 4f,
            type = AirSlashNoteType.DIRECTIONAL_SLASH,
            hand = AirSlashHand.RIGHT,
            posX = 0.7f,
            posY = 0.5f,
            dirDeg = 90f
        )
        val player = AirSlashPlayerState(
            notes = listOf(AirSlashNoteRuntime(note = note, hitTimeSec = 2.0f, endTimeSec = 2.0f))
        )
        val pose = AirSlashProcessedPose(
            timestampMs = 2000L,
            rightWristPrevNorm = JointPoint(0.7f, 0.3f, 1f),
            rightWristNorm = JointPoint(0.7f, 0.7f, 1f),
            rightVxSw = 0f,
            rightVySw = 4.5f,
            rightSpeedSw = 4.5f
        )

        var fbId = 1L
        val res = AirSlashRhythmEngine.stepPlayer(
            player = player,
            pose = pose,
            songTimeSec = 2.01f,
            avOffsetMs = 0,
            playMode = AirSlashPlayMode.SLASH,
            dtSec = 0.016f,
            nextFeedbackId = { fbId++ }
        )

        assertEquals(1, res.playerState.perfectCount)
        assertEquals(1, res.playerState.combo)
        assertEquals(AirSlashRank.S_PLUS, res.playerState.rank)
        assertTrue(res.playerState.score > 100)
    }

    @Test
    fun stepPlayer_wallDodgeAwardsPerfectWhenHeadOutsideHazard() {
        val wall = AirSlashBeatNote(
            id = 2L,
            beat = 4f,
            type = AirSlashNoteType.OBSTACLE_WALL,
            wallZone = AirSlashWallZone.LEFT_HALF,
            durationBeats = 1f
        )
        val player = AirSlashPlayerState(
            notes = listOf(AirSlashNoteRuntime(note = wall, hitTimeSec = 2.0f, endTimeSec = 2.5f))
        )
        val pose = AirSlashProcessedPose(
            timestampMs = 2500L,
            headCenterNorm = JointPoint(0.72f, 0.35f, 1f),
            shoulderSpanNorm = 0.24f
        )

        var fbId = 1L
        val res = AirSlashRhythmEngine.stepPlayer(
            player = player,
            pose = pose,
            songTimeSec = 2.52f,
            avOffsetMs = 0,
            playMode = AirSlashPlayMode.SLASH,
            dtSec = 0.016f,
            nextFeedbackId = { fbId++ }
        )

        assertEquals(1, res.playerState.perfectCount)
        assertEquals(0, res.playerState.missCount)
    }
}
