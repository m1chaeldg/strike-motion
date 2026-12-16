package com.kodersoft

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.kodersoft.core.data.BowlingDatabase
import com.kodersoft.core.data.ScoreRepository
import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.ui.screens.PlayHistoryStatsCalculator
import com.kodersoft.games.juglr.JuglrBodyCollider
import com.kodersoft.games.juglr.JuglrBodyPart
import com.kodersoft.games.juglr.JuglrObjectEntity
import com.kodersoft.games.juglr.JuglrObjectType
import com.kodersoft.games.juglr.JuglrPhysics
import com.kodersoft.games.juglr.JuglrPlayerState
import com.kodersoft.games.juglr.JuglrPoseProcessor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class JuglrPhysicsUnitTest {

    @Test
    fun `body part multipliers and streak tiers match Juglr specification`() {
        assertEquals(1, JuglrBodyPart.HAND_FOREARM.multiplier)
        assertEquals(2, JuglrBodyPart.HEAD_SHOULDER.multiplier)
        assertEquals(3, JuglrBodyPart.KNEE_FOOT.multiplier)

        assertEquals(1, JuglrPlayerState(1, "P1", comboCount = 9).streakMultiplier)
        assertEquals(2, JuglrPlayerState(1, "P1", comboCount = 10).streakMultiplier)
        assertEquals(3, JuglrPlayerState(1, "P1", comboCount = 20).streakMultiplier)
        assertEquals(5, JuglrPlayerState(1, "P1", comboCount = 30).streakMultiplier)
        assertEquals(5, JuglrPlayerState(1, "P1", comboCount = 55).streakMultiplier)
    }

    @Test
    fun `flow bonus triggers after 3 distinct body parts`() {
        var chain = emptyList<JuglrBodyPart>()
        var bonus = false

        val step1 = JuglrPhysics.advanceFlowChain(chain, JuglrBodyPart.HAND_FOREARM)
        chain = step1.first
        assertFalse(step1.second)
        assertEquals(1, chain.size)

        // Repeating same body part resets chain
        val repeat = JuglrPhysics.advanceFlowChain(chain, JuglrBodyPart.HAND_FOREARM)
        chain = repeat.first
        assertFalse(repeat.second)
        assertEquals(1, chain.size)

        val step2 = JuglrPhysics.advanceFlowChain(chain, JuglrBodyPart.HEAD_SHOULDER)
        chain = step2.first
        assertFalse(step2.second)

        val step3 = JuglrPhysics.advanceFlowChain(chain, JuglrBodyPart.KNEE_FOOT)
        chain = step3.first
        bonus = step3.second
        assertTrue(bonus)
        assertTrue(chain.isEmpty())
    }

    @Test
    fun `floor trampoline saves balls but lets bombs fall safely`() {
        val ball = JuglrObjectEntity(
            id = 1L,
            type = JuglrObjectType.STANDARD_BALL,
            x = 0.5f,
            y = 0.91f,
            vx = 0f,
            vy = 0.5f,
            radiusNorm = 0.048f
        )
        var bounced = false
        val afterBall = JuglrPhysics.stepObjectMotion(
            obj = ball,
            physicsDt = 0.03f,
            globalGravityScale = 1f,
            globalSpeedScale = 1f,
            isSplitScreen = false,
            trampolineActive = true,
            onTrampolineBounce = { bounced = true },
            onBottomCrossed = {}
        )
        assertTrue(bounced)
        assertNotNull(afterBall)
        assertTrue(afterBall!!.vy < 0f)

        val bomb = JuglrObjectEntity(
            id = 2L,
            type = JuglrObjectType.BOMB,
            x = 0.5f,
            y = 1.07f,
            vx = 0f,
            vy = 0.6f,
            radiusNorm = 0.045f
        )
        var bombTrampolined = false
        var bombExited = false
        val afterBomb = JuglrPhysics.stepObjectMotion(
            obj = bomb,
            physicsDt = 0.05f,
            globalGravityScale = 1f,
            globalSpeedScale = 1f,
            isSplitScreen = false,
            trampolineActive = true,
            onTrampolineBounce = { bombTrampolined = true },
            onBottomCrossed = { bombExited = true }
        )
        assertFalse(bombTrampolined)
        assertTrue(bombExited)
        assertNull(afterBomb)
    }

    @Test
    fun `heavy ball launches higher with high velocity strike than gentle tap`() {
        val heavy = JuglrObjectEntity(
            id = 10L,
            type = JuglrObjectType.HEAVY_BALL,
            x = 0.5f,
            y = 0.5f,
            vx = 0f,
            vy = 0.35f,
            radiusNorm = 0.05f
        )
        val slowCollider = JuglrBodyCollider("c1", 1, JuglrBodyPart.HAND_FOREARM, 0.5f, 0.54f, 0.5f, 0.54f, 0.04f, 0f, -0.05f)
        val fastCollider = JuglrBodyCollider("c2", 1, JuglrBodyPart.HAND_FOREARM, 0.5f, 0.54f, 0.5f, 0.54f, 0.04f, 0f, -1.20f)

        val slowContact = JuglrPhysics.checkBodyCollision(heavy, slowCollider, 1000L, isSplitScreen = false)!!
        val fastContact = JuglrPhysics.checkBodyCollision(heavy, fastCollider, 1000L, isSplitScreen = false)!!

        val slowResult = JuglrPhysics.applyBodyBounce(heavy, slowCollider, slowContact, 1000L, 1f, false)
        val fastResult = JuglrPhysics.applyBodyBounce(heavy, fastCollider, fastContact, 1000L, 1f, false)

        assertTrue(fastResult.vy < slowResult.vy)
    }

    @Test
    fun `pose processor produces full body colliders and scales giant hands`() {
        val processor = JuglrPoseProcessor()
        val pose = PoseSnapshot(
            timestampMs = 1000L,
            nose = JointPoint(0.5f, 0.20f, 0.95f),
            leftShoulder = JointPoint(0.42f, 0.32f, 0.95f),
            rightShoulder = JointPoint(0.58f, 0.32f, 0.95f),
            leftElbow = JointPoint(0.36f, 0.44f, 0.95f),
            rightElbow = JointPoint(0.64f, 0.44f, 0.95f),
            leftWrist = JointPoint(0.30f, 0.52f, 0.95f),
            rightWrist = JointPoint(0.70f, 0.52f, 0.95f),
            leftHip = JointPoint(0.44f, 0.56f, 0.95f),
            rightHip = JointPoint(0.56f, 0.56f, 0.95f),
            leftKnee = JointPoint(0.42f, 0.74f, 0.95f),
            rightKnee = JointPoint(0.58f, 0.74f, 0.95f),
            leftAnkle = JointPoint(0.41f, 0.90f, 0.95f),
            rightAnkle = JointPoint(0.59f, 0.90f, 0.95f)
        )

        val normal = processor.processSinglePlayerFrame(
            pose = pose,
            swingSensitivity = 1f,
            isTouchFallback = false,
            isLiveRoomAr = false,
            giantHandsActive = false,
            colliderForgiveness = 1f
        )
        assertTrue(normal.isBodyFramed)
        assertTrue(normal.isFullBodyVisible)
        assertTrue(normal.colliders.any { it.bodyPart == JuglrBodyPart.HEAD_SHOULDER })
        assertTrue(normal.colliders.any { it.bodyPart == JuglrBodyPart.HAND_FOREARM })
        assertTrue(normal.colliders.any { it.bodyPart == JuglrBodyPart.KNEE_FOOT })

        val normalHandRadius = normal.colliders.first { it.id == "p1_l_hand" }.radiusNorm
        val giant = processor.processSinglePlayerFrame(
            pose = pose.copy(timestampMs = 1040L),
            swingSensitivity = 1f,
            isTouchFallback = false,
            isLiveRoomAr = false,
            giantHandsActive = true,
            colliderForgiveness = 1f
        )
        val giantHandRadius = giant.colliders.first { it.id == "p1_l_hand" }.radiusNorm
        assertEquals(normalHandRadius * 2f, giantHandRadius, 0.002f)
    }

    @Test
    fun `juglr match record saves and aggregates in history stats`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, BowlingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ScoreRepository(db.bowlingDao())
            repo.saveCompletedJuglrMatch(
                playModeLabel = "Endless (Classic)",
                difficultyName = "ARCADE",
                player1Name = "Alex",
                winnerName = "Alex",
                playerWon = true,
                scoreSummary = "980 Pts (42 Hits)",
                topScore = 980,
                totalBounces = 42,
                bestCombo = 24,
                flowBonuses = 4,
                goldenStarsPopped = 1
            )
            val saved = repo.juglrMatches.first()
            assertEquals(1, saved.size)
            val stats = PlayHistoryStatsCalculator.computeJuglrStats(saved)
            assertEquals(1, stats.matchesPlayed)
            assertEquals(980, stats.highScore)
            assertEquals(42, stats.totalBounces)
            assertEquals(4, stats.totalFlowBonuses)
            assertEquals(24, stats.bestCombo)
        } finally {
            db.close()
        }
    }
}
