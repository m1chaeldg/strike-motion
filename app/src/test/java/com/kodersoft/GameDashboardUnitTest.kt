package com.kodersoft

import com.kodersoft.games.registry.DashboardSortMode
import com.kodersoft.games.registry.GameCatalog
import com.kodersoft.games.registry.GameId
import com.kodersoft.games.registry.GameUsageRecord
import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.motion.DashboardMotionProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameDashboardUnitTest {

    @Test
    fun `most played sorting ranks top play count first and marks most played`() {
        val usage = mapOf(
            GameId.BOWLING to GameUsageRecord(playCount = 3, lastPlayedMs = 100L),
            GameId.COURT to GameUsageRecord(playCount = 12, lastPlayedMs = 200L),
            GameId.SOCCER to GameUsageRecord(playCount = 5, lastPlayedMs = 500L),
            GameId.BALLOON to GameUsageRecord(playCount = 1, lastPlayedMs = 900L)
        )

        val sorted = GameCatalog.buildSortedItems(usage, DashboardSortMode.MOST_PLAYED)
        assertEquals(listOf(GameId.COURT, GameId.SOCCER, GameId.BOWLING, GameId.BALLOON, GameId.JUGLR), sorted.map { it.entry.id })
        assertTrue(sorted.first().isMostPlayed)
        assertFalse(sorted[1].isMostPlayed)
    }

    @Test
    fun `recently played sorting ranks latest timestamp first`() {
        val usage = mapOf(
            GameId.BOWLING to GameUsageRecord(playCount = 10, lastPlayedMs = 100L),
            GameId.BALLOON to GameUsageRecord(playCount = 1, lastPlayedMs = 900L),
            GameId.SOCCER to GameUsageRecord(playCount = 4, lastPlayedMs = 500L)
        )

        val sorted = GameCatalog.buildSortedItems(usage, DashboardSortMode.RECENTLY_PLAYED)
        assertEquals(GameId.BALLOON, sorted.first().entry.id)
        assertEquals(GameId.SOCCER, sorted[1].entry.id)
        assertEquals(GameId.BOWLING, sorted[2].entry.id)
    }

    @Test
    fun `alphabetical sorting orders titles A to Z`() {
        val sorted = GameCatalog.buildSortedItems(emptyMap(), DashboardSortMode.ALPHABETICAL)
        assertEquals(
            listOf("Bowling Alley", "Juglr", "Pop the Balloon", "Soccer Shootout", "Tennis & Badminton"),
            sorted.map { it.entry.title }
        )
    }

    @Test
    fun `dashboard motion processor tracks raised hand cursor and overhead quick launch`() {
        val processor = DashboardMotionProcessor()
        val pose = PoseSnapshot(
            timestampMs = 1000L,
            nose = JointPoint(0.5f, 0.28f, 0.95f),
            leftShoulder = JointPoint(0.42f, 0.38f, 0.95f),
            rightShoulder = JointPoint(0.58f, 0.38f, 0.95f),
            leftWrist = JointPoint(0.35f, 0.16f, 0.95f),
            rightWrist = JointPoint(0.65f, 0.15f, 0.95f)
        )

        val frame1 = processor.process(pose, sensitivity = 1.0f)
        assertTrue(frame1.isHandTracked)
        assertTrue(frame1.cursorX in 0.02f..0.98f)
        assertTrue(frame1.cursorY in 0.02f..0.98f)

        val frame2 = processor.process(pose.copy(timestampMs = 2200L), sensitivity = 1.0f)
        assertEquals(1.0f, frame2.bothHandsOverheadProgress, 0.01f)
    }
}
