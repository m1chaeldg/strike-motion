package com.kodersoft.games.bowling

import com.kodersoft.core.data.BalloonMatchRecordEntity
import com.kodersoft.core.data.BladeOrchardMatchRecordEntity
import com.kodersoft.core.data.CareerStatsSummary
import com.kodersoft.core.data.CourtMatchRecordEntity
import com.kodersoft.core.data.JuglrMatchRecordEntity
import com.kodersoft.core.data.MatchRecordEntity
import com.kodersoft.core.data.SettingsRepository
import com.kodersoft.core.data.SoccerMatchRecordEntity
import com.kodersoft.games.registry.DashboardBackgroundTheme
import com.kodersoft.games.registry.DashboardLayoutMode
import com.kodersoft.games.registry.DashboardPreferences
import com.kodersoft.games.registry.DashboardSortMode
import com.kodersoft.games.registry.DashboardTvState
import com.kodersoft.games.registry.GameCatalog
import com.kodersoft.games.registry.GameDashboardItem
import com.kodersoft.games.registry.GameId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Manages Home dashboard layout/sort/theme preferences, game usage ordering,
 * and external-TV motion navigation cursor state.
 */
class BowlingDashboardDelegate(
    private val settingsRepository: SettingsRepository,
    private val scope: CoroutineScope,
    recentMatches: StateFlow<List<MatchRecordEntity>>,
    courtMatches: StateFlow<List<CourtMatchRecordEntity>>,
    soccerMatches: StateFlow<List<SoccerMatchRecordEntity>>,
    balloonMatches: StateFlow<List<BalloonMatchRecordEntity>>,
    juglrMatches: StateFlow<List<JuglrMatchRecordEntity>>,
    careerStats: StateFlow<CareerStatsSummary>,
    bladeOrchardMatches: StateFlow<List<BladeOrchardMatchRecordEntity>>
) {
    private val _selectedCategory = MutableStateFlow<String?>(null)

    val dashboardPreferences: StateFlow<DashboardPreferences> = combine(
        settingsRepository.dashboardPreferencesFlow,
        _selectedCategory
    ) { prefs, selectedCategory ->
        val validCategory = selectedCategory?.takeIf { it in GameCatalog.categoryOrder }
        prefs.copy(selectedCategory = validCategory)
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardPreferences()
    )

    val dashboardGames: StateFlow<List<GameDashboardItem>> = combine(
        dashboardPreferences,
        recentMatches,
        courtMatches,
        soccerMatches,
        balloonMatches,
        juglrMatches,
        careerStats,
        bladeOrchardMatches
    ) { values ->
        val prefs = values[0] as DashboardPreferences
        @Suppress("UNCHECKED_CAST")
        val bowlingList = values[1] as List<MatchRecordEntity>
        @Suppress("UNCHECKED_CAST")
        val courtList = values[2] as List<CourtMatchRecordEntity>
        @Suppress("UNCHECKED_CAST")
        val soccerList = values[3] as List<SoccerMatchRecordEntity>
        @Suppress("UNCHECKED_CAST")
        val balloonList = values[4] as List<BalloonMatchRecordEntity>
        @Suppress("UNCHECKED_CAST")
        val juglrList = values[5] as List<JuglrMatchRecordEntity>
        val stats = values[6] as CareerStatsSummary
        @Suppress("UNCHECKED_CAST")
        val bladeOrchardList = values[7] as List<BladeOrchardMatchRecordEntity>
        DashboardGameBuilder.build(
            prefs = prefs,
            bowlingList = bowlingList,
            courtList = courtList,
            soccerList = soccerList,
            balloonList = balloonList,
            juglrList = juglrList,
            stats = stats,
            bladeOrchardList = bladeOrchardList
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GameCatalog.buildSortedItems(emptyMap(), DashboardSortMode.MOST_PLAYED)
    )

    private val _dashboardCursorState = MutableStateFlow(DashboardTvState())
    val dashboardTvState: StateFlow<DashboardTvState> = combine(
        dashboardGames,
        dashboardPreferences,
        _dashboardCursorState
    ) { items, prefs, cursor ->
        cursor.copy(
            items = items,
            layoutMode = prefs.layoutMode,
            sortMode = prefs.sortMode,
            groupByCategory = prefs.groupByCategory,
            selectedCategory = prefs.selectedCategory,
            backgroundTheme = prefs.backgroundTheme,
            motionNavEnabled = prefs.motionNavEnabled
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardTvState()
    )

    fun setLayoutMode(mode: DashboardLayoutMode) {
        scope.launch { settingsRepository.setDashboardLayoutMode(mode) }
    }

    fun setSortMode(mode: DashboardSortMode) {
        scope.launch { settingsRepository.setDashboardSortMode(mode) }
    }

    fun setGroupByCategory(enabled: Boolean) {
        scope.launch { settingsRepository.setDashboardGroupByCategory(enabled) }
        if (!enabled) {
            _selectedCategory.value = null
        }
    }

    fun selectCategoryFilter(category: String?) {
        _selectedCategory.value = category?.takeIf { it in GameCatalog.categoryOrder }
    }

    fun setBackgroundTheme(theme: DashboardBackgroundTheme) {
        scope.launch { settingsRepository.setDashboardBackgroundTheme(theme) }
    }

    fun setMotionNavEnabled(enabled: Boolean) {
        scope.launch { settingsRepository.setDashboardMotionNavEnabled(enabled) }
        if (!enabled) {
            _dashboardCursorState.update {
                it.copy(
                    hoveredGameId = null,
                    dwellProgress = 0f,
                    isHandTracked = false,
                    motionHint = "Use phone or enable Motion TV Nav"
                )
            }
        }
    }

    fun recordGameLaunch(gameId: GameId) {
        scope.launch { settingsRepository.recordGameLaunch(gameId) }
    }

    fun updateTvMotionState(
        hoveredGameId: GameId?,
        dwellProgress: Float,
        cursorX: Float,
        cursorY: Float,
        isHandTracked: Boolean,
        motionHint: String
    ) {
        _dashboardCursorState.update {
            it.copy(
                hoveredGameId = hoveredGameId,
                dwellProgress = dwellProgress,
                cursorX = cursorX,
                cursorY = cursorY,
                isHandTracked = isHandTracked,
                motionHint = motionHint
            )
        }
    }
}
