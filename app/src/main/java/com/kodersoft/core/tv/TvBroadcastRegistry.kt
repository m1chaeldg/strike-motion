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

    fun register(route: String, content: @Composable (displayName: String) -> Unit) {
        _activeBroadcast.value = TvBroadcastRegistration(route = route, content = content)
    }

    fun unregister(route: String) {
        val current = _activeBroadcast.value
        if (current != null && current.route == route) {
            _activeBroadcast.value = null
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
