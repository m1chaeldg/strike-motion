package com.kodersoft.core.tv

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import com.kodersoft.core.data.BowlerProfileEntity
import com.kodersoft.core.data.CareerStatsSummary
import com.kodersoft.core.model.AppSettings
import com.kodersoft.games.registry.DashboardTvState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared lobby/settings flows used by [TvAlleyPresentation] for theme and standby display.
 */
data class TvLobbyContextFlows(
    val settingsFlow: StateFlow<AppSettings>,
    val savedProfilesFlow: StateFlow<List<BowlerProfileEntity>>,
    val careerStatsFlow: StateFlow<CareerStatsSummary>,
    val dashboardTvStateFlow: StateFlow<DashboardTvState>,
    val tvLobbyStateFlow: StateFlow<TvLobbyUiState>
)

/**
 * Active per-route TV broadcast registration.
 */
data class TvBroadcastRegistration(
    val route: String,
    val content: @Composable (displayName: String) -> Unit
)

/**
 * Registry that lets active arena routes register their own external-TV broadcast composable
 * on demand, avoiding eager collection of all game states at the presentation root.
 */
class TvBroadcastRegistry(
    val lobbyFlows: TvLobbyContextFlows
) {
    private val _activeBroadcast = MutableStateFlow<TvBroadcastRegistration?>(null)
    val activeBroadcast: StateFlow<TvBroadcastRegistration?> = _activeBroadcast.asStateFlow()

    private val _liveFrameConsumerCount = MutableStateFlow(0)
    private val _hasLiveFrameConsumer = MutableStateFlow(false)
    val hasLiveFrameConsumer: StateFlow<Boolean> = _hasLiveFrameConsumer.asStateFlow()

    fun register(route: String, content: @Composable (displayName: String) -> Unit) {
        _activeBroadcast.value = TvBroadcastRegistration(route = route, content = content)
    }

    fun unregister(route: String) {
        val current = _activeBroadcast.value
        if (current != null && current.route == route) {
            _activeBroadcast.value = null
        }
    }

    private val liveFrameLock = Any()

    fun acquireLiveFrameConsumer() {
        synchronized(liveFrameLock) {
            val next = _liveFrameConsumerCount.value + 1
            _liveFrameConsumerCount.value = next
            _hasLiveFrameConsumer.value = next > 0
        }
    }

    fun releaseLiveFrameConsumer() {
        synchronized(liveFrameLock) {
            val next = (_liveFrameConsumerCount.value - 1).coerceAtLeast(0)
            _liveFrameConsumerCount.value = next
            _hasLiveFrameConsumer.value = next > 0
        }
    }
}

/**
 * Registers [content] with [registry] while the calling arena composable is in composition.
 */
@Composable
fun RegisterTvBroadcast(
    registry: TvBroadcastRegistry,
    route: String,
    content: @Composable (displayName: String) -> Unit
) {
    DisposableEffect(registry, route) {
        registry.register(route, content)
        onDispose { registry.unregister(route) }
    }
}

@Composable
fun TrackTvLiveFrameConsumer(registry: TvBroadcastRegistry) {
    DisposableEffect(registry) {
        registry.acquireLiveFrameConsumer()
        onDispose { registry.releaseLiveFrameConsumer() }
    }
}
