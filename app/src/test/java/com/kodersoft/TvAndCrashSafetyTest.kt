package com.kodersoft

import com.kodersoft.core.data.BowlerProfileEntity
import com.kodersoft.core.data.CareerStatsSummary
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.ExternalDisplayInfo
import com.kodersoft.core.model.ExternalTvState
import com.kodersoft.core.tv.TvBroadcastRegistry
import com.kodersoft.core.tv.TvLobbyContextFlows
import com.kodersoft.core.tv.TvLobbyUiState
import com.kodersoft.games.jumptrivia.JumpTriviaPhysics
import com.kodersoft.games.registry.DashboardSortMode
import com.kodersoft.games.registry.DashboardTvState
import com.kodersoft.games.registry.GameCatalog
import com.kodersoft.games.registry.GameId
import com.kodersoft.games.registry.GameUsageRecord
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class TvAndCrashSafetyTest {

    private fun createRegistry(): TvBroadcastRegistry {
        val flows = TvLobbyContextFlows(
            settingsFlow = MutableStateFlow(AppSettings()),
            savedProfilesFlow = MutableStateFlow(emptyList<BowlerProfileEntity>()),
            careerStatsFlow = MutableStateFlow(CareerStatsSummary()),
            dashboardTvStateFlow = MutableStateFlow(DashboardTvState()),
            tvLobbyStateFlow = MutableStateFlow(TvLobbyUiState())
        )
        return TvBroadcastRegistry(flows)
    }

    @Test
    fun `unregistering stale route does not clear newly registered tv broadcast`() {
        val registry = createRegistry()
        assertNull(registry.activeBroadcast.value)

        registry.register("route_balloon") { _ -> }
        assertEquals("route_balloon", registry.activeBroadcast.value?.route)

        // Simulate navigation switching quickly to a new route before the old DisposableEffect disposes
        registry.register("route_juglr") { _ -> }
        assertEquals("route_juglr", registry.activeBroadcast.value?.route)

        // Stale route unregister must be ignored
        registry.unregister("route_balloon")
        assertNotNull(registry.activeBroadcast.value)
        assertEquals("route_juglr", registry.activeBroadcast.value?.route)

        // Matching route unregister clears it
        registry.unregister("route_juglr")
        assertNull(registry.activeBroadcast.value)
    }

    @Test
    fun `live frame consumer ref counting stays true until last release and never underflows`() {
        val registry = createRegistry()
        assertFalse(registry.hasLiveFrameConsumer.value)

        // Calling release when already zero must be a safe no-op
        registry.releaseLiveFrameConsumer()
        assertFalse(registry.hasLiveFrameConsumer.value)

        registry.acquireLiveFrameConsumer()
        assertTrue(registry.hasLiveFrameConsumer.value)

        registry.acquireLiveFrameConsumer()
        assertTrue(registry.hasLiveFrameConsumer.value)

        registry.releaseLiveFrameConsumer()
        assertTrue(registry.hasLiveFrameConsumer.value)

        registry.releaseLiveFrameConsumer()
        assertFalse(registry.hasLiveFrameConsumer.value)

        // Subsequent acquire still works cleanly (no negative count underflow)
        registry.releaseLiveFrameConsumer()
        registry.acquireLiveFrameConsumer()
        assertTrue(registry.hasLiveFrameConsumer.value)
        registry.releaseLiveFrameConsumer()
        assertFalse(registry.hasLiveFrameConsumer.value)
    }

    @Test
    fun `live frame consumer ref counting is thread safe under concurrent acquire and release`() {
        val registry = createRegistry()
        val threads = 8
        val iterations = 250
        val executor = Executors.newFixedThreadPool(threads)
        val startGate = CountDownLatch(1)
        val doneGate = CountDownLatch(threads)

        try {
            repeat(threads) {
                executor.submit {
                    try {
                        startGate.await()
                        repeat(iterations) {
                            registry.acquireLiveFrameConsumer()
                            registry.releaseLiveFrameConsumer()
                        }
                    } finally {
                        doneGate.countDown()
                    }
                }
            }
            startGate.countDown()
            assertTrue(doneGate.await(10, TimeUnit.SECONDS))
            assertFalse(registry.hasLiveFrameConsumer.value)

            registry.acquireLiveFrameConsumer()
            assertTrue(registry.hasLiveFrameConsumer.value)
            registry.releaseLiveFrameConsumer()
            assertFalse(registry.hasLiveFrameConsumer.value)
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun `external tv state defaults and display info snapshots are well formed`() {
        val defaultState = ExternalTvState()
        assertTrue(defaultState.availableDisplays.isEmpty())
        assertFalse(defaultState.isExternalDisplayConnected)
        assertFalse(defaultState.isTvModeActive)
        assertNull(defaultState.activeDisplayName)

        val display = ExternalDisplayInfo(
            displayId = 2,
            name = "Living Room HDMI",
            width = 1920,
            height = 1080,
            refreshRate = 60f
        )
        val activeState = ExternalTvState(
            availableDisplays = listOf(display),
            isExternalDisplayConnected = true,
            isTvModeActive = true,
            activeDisplayName = display.name
        )
        assertTrue(activeState.isExternalDisplayConnected)
        assertTrue(activeState.isTvModeActive)
        assertEquals("Living Room HDMI", activeState.activeDisplayName)
        assertEquals(1, activeState.availableDisplays.size)
    }

    @Test
    fun `jump trivia zone mapping and catalog category filtering handle edge inputs safely`() {
        assertEquals(0, JumpTriviaPhysics.xToZoneIndex(-0.5f))
        assertEquals(0, JumpTriviaPhysics.xToZoneIndex(0f))
        assertEquals(1, JumpTriviaPhysics.xToZoneIndex(0.25f))
        assertEquals(2, JumpTriviaPhysics.xToZoneIndex(0.6f))
        assertEquals(3, JumpTriviaPhysics.xToZoneIndex(1.0f))
        assertEquals(3, JumpTriviaPhysics.xToZoneIndex(Float.POSITIVE_INFINITY))
        assertEquals(0, JumpTriviaPhysics.xToZoneIndex(Float.NaN))

        val items = GameCatalog.buildSortedItems(
            usageByGame = mapOf(GameId.BOWLING to GameUsageRecord(playCount = 3, lastPlayedMs = 100L)),
            sortMode = DashboardSortMode.FEATURED
        )
        val blankFilterGroups = GameCatalog.groupItemsByCategory(
            items = items,
            sortMode = DashboardSortMode.FEATURED,
            selectedCategory = "   "
        )
        assertEquals(GameCatalog.categoryOrder, blankFilterGroups.map { it.category })

        val unknownFilterGroups = GameCatalog.groupItemsByCategory(
            items = items,
            sortMode = DashboardSortMode.FEATURED,
            selectedCategory = "NonExistentCategory"
        )
        assertTrue(unknownFilterGroups.isEmpty())
    }

    @Test
    fun `strike motion view model exposes single argument application constructor`() {
        val ctor = com.kodersoft.games.bowling.StrikeMotionViewModel::class.java
            .getConstructor(android.app.Application::class.java)
        assertNotNull(ctor)
    }
}
