package com.kodersoft

import com.kodersoft.core.motion.OneEuroFilter
import com.kodersoft.core.motion.applyDeadZone
import com.kodersoft.games.juglr.JuglrBodyCollider
import com.kodersoft.games.juglr.JuglrBodyPart
import com.kodersoft.games.juglr.JuglrObjectEntity
import com.kodersoft.games.juglr.JuglrObjectType
import com.kodersoft.games.juglr.JuglrPhysics
import com.kodersoft.games.registry.DashboardSortMode
import com.kodersoft.games.registry.GameCatalog
import com.kodersoft.games.registry.GameId
import com.kodersoft.games.registry.GameUsageRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardCategoryAndSafetyTest {

    @Test
    fun `catalog maps all 28 games into 5 balanced categories`() {
        assertEquals(28, GameCatalog.entries.size)
        val expectedCategories = GameCatalog.categoryOrder.toSet()
        assertEquals(5, expectedCategories.size)

        GameCatalog.entries.forEach { entry ->
            assertTrue(
                "Unexpected category '${entry.category}' for ${entry.id}",
                entry.category in expectedCategories
            )
        }

        val counts = GameCatalog.entries.groupingBy { it.category }.eachCount()
        expectedCategories.forEach { category ->
            val count = counts[category] ?: 0
            assertTrue("Category '$category' has too few games ($count)", count >= 4)
        }
    }

    @Test
    fun `category sort orders items by category rank then popularity`() {
        val usage = mapOf(
            GameId.SWIPE_2048 to GameUsageRecord(playCount = 25, lastPlayedMs = 5000L),
            GameId.COURT to GameUsageRecord(playCount = 10, lastPlayedMs = 3000L),
            GameId.BOWLING to GameUsageRecord(playCount = 2, lastPlayedMs = 1000L)
        )

        val sorted = GameCatalog.buildSortedItems(usage, DashboardSortMode.CATEGORY)
        val categoryRanks = sorted.map { GameCatalog.categorySortRank(it.entry.category) }
        assertEquals(categoryRanks.sorted(), categoryRanks)

        val sportsItems = sorted.filter { it.entry.category == "Sports" }
        assertEquals(GameId.COURT, sportsItems.first().entry.id)
        assertEquals(GameId.BOWLING, sportsItems[1].entry.id)
    }

    @Test
    fun `groupItemsByCategory organizes groups and filters by selectedCategory`() {
        val usage = mapOf(
            GameId.BALLOON to GameUsageRecord(playCount = 9, lastPlayedMs = 900L),
            GameId.JUGLR to GameUsageRecord(playCount = 7, lastPlayedMs = 800L)
        )
        val items = GameCatalog.buildSortedItems(usage, DashboardSortMode.MOST_PLAYED)

        val allGroups = GameCatalog.groupItemsByCategory(
            items = items,
            sortMode = DashboardSortMode.MOST_PLAYED,
            selectedCategory = null
        )
        assertEquals(GameCatalog.categoryOrder, allGroups.map { it.category })
        assertEquals(28, allGroups.sumOf { it.items.size })

        val filteredGroups = GameCatalog.groupItemsByCategory(
            items = items,
            sortMode = DashboardSortMode.MOST_PLAYED,
            selectedCategory = "Action & Reflex"
        )
        assertEquals(1, filteredGroups.size)
        assertEquals("Action & Reflex", filteredGroups.first().category)
        assertEquals(GameId.BALLOON, filteredGroups.first().items.first().entry.id)
    }

    @Test
    fun `one euro filter and deadzone recover cleanly from NaN and Infinity`() {
        val filter = OneEuroFilter()
        val first = filter.filter(0.45f, 1000L)
        assertTrue(first.isFinite())

        val afterNan = filter.filter(Float.NaN, 1030L)
        assertTrue(afterNan.isFinite())
        assertEquals(0.45f, afterNan, 0.001f)

        val afterInf = filter.filter(Float.POSITIVE_INFINITY, 1060L)
        assertTrue(afterInf.isFinite())

        val recovered = filter.filter(0.60f, 1090L)
        assertTrue(recovered.isFinite())

        assertEquals(0f, applyDeadZone(Float.NaN), 0.0001f)
        assertEquals(0f, applyDeadZone(Float.NEGATIVE_INFINITY), 0.0001f)
    }

    @Test
    fun `juglr physics guards non-finite segment, motion step, and bounce values`() {
        val badClosest = JuglrPhysics.closestPointOnSegment(Float.NaN, 0.5f, 0f, 0f, 1f, 1f)
        assertTrue(badClosest.closestX.isFinite())
        assertTrue(badClosest.closestY.isFinite())
        assertTrue(badClosest.distance.isInfinite())

        val badObj = JuglrObjectEntity(
            id = 99L,
            type = JuglrObjectType.BALLOON,
            x = Float.NaN,
            y = 0.5f,
            vx = Float.POSITIVE_INFINITY,
            vy = Float.NaN,
            radiusNorm = 0.048f
        )
        val steppedBad = JuglrPhysics.stepObjectMotion(
            obj = badObj,
            physicsDt = 0.03f,
            globalGravityScale = 1f,
            globalSpeedScale = 1f,
            isSplitScreen = false,
            trampolineActive = false,
            onTrampolineBounce = {},
            onBottomCrossed = {}
        )
        assertNull(steppedBad)

        val recoveredObj = JuglrObjectEntity(
            id = 100L,
            type = JuglrObjectType.STANDARD_BALL,
            x = 0.5f,
            y = 0.5f,
            vx = Float.NaN,
            vy = Float.POSITIVE_INFINITY,
            radiusNorm = 0.048f
        )
        val collider = JuglrBodyCollider(
            id = "c1",
            playerSlot = 1,
            bodyPart = JuglrBodyPart.HAND_FOREARM,
            x1 = 0.5f,
            y1 = 0.54f,
            x2 = 0.5f,
            y2 = 0.54f,
            radiusNorm = 0.05f,
            vx = Float.NaN,
            vy = Float.NEGATIVE_INFINITY
        )
        val bounced = JuglrPhysics.applyBodyBounce(
            obj = recoveredObj,
            collider = collider,
            contact = JuglrPhysics.ClosestPointResult(0.5f, 0.54f, 0.04f),
            nowMs = 2000L,
            globalSpeedScale = Float.NaN,
            isSplitScreen = false
        )
        assertNotNull(bounced)
        assertTrue(bounced.x.isFinite())
        assertTrue(bounced.y.isFinite())
        assertTrue(bounced.vx.isFinite())
        assertTrue(bounced.vy.isFinite())
        assertTrue(bounced.angularVelDeg.isFinite())
    }
}
