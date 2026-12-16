package com.kodersoft.tv

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import com.kodersoft.data.BowlerProfileEntity
import com.kodersoft.data.CareerStatsSummary
import com.kodersoft.model.AirSlashUiState
import com.kodersoft.model.AppSettings
import com.kodersoft.model.BowlerLoadout
import com.kodersoft.model.BowlingUiState
import com.kodersoft.model.CourtUiState
import com.kodersoft.model.ExternalDisplayInfo
import com.kodersoft.model.ExternalTvState
import com.kodersoft.model.JuglrUiState
import com.kodersoft.model.SoccerUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Monitors real Android external presentation displays (HDMI, USB-C DisplayPort, Miracast/Cast)
 * via [DisplayManager.DISPLAY_CATEGORY_PRESENTATION] and manages the [TvAlleyPresentation]
 * lifecycle cleanly without breaking screen mirroring when toggled off.
 */
class ExternalTvDisplayManager(
    private val activity: ComponentActivity,
    private val gameStateFlow: StateFlow<BowlingUiState>,
    private val settingsFlow: StateFlow<AppSettings>,
    private val obstacleAnimPhaseFlow: StateFlow<Float>,
    private val isInArenaFlow: StateFlow<Boolean>,
    private val savedProfilesFlow: StateFlow<List<BowlerProfileEntity>>,
    private val careerStatsFlow: StateFlow<CareerStatsSummary>,
    private val courtStateFlow: StateFlow<CourtUiState> = MutableStateFlow(CourtUiState()),
    private val isInCourtArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val soccerStateFlow: StateFlow<SoccerUiState> = MutableStateFlow(SoccerUiState()),
    private val isInSoccerArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val kickerLoadoutFlow: StateFlow<BowlerLoadout> = MutableStateFlow(BowlerLoadout()),
    private val juglrStateFlow: StateFlow<JuglrUiState> = MutableStateFlow(JuglrUiState()),
    private val isInJuglrArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val airSlashStateFlow: StateFlow<AirSlashUiState> = MutableStateFlow(AirSlashUiState()),
    private val isInAirSlashArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val tvLobbyStateFlow: StateFlow<TvLobbyUiState> = MutableStateFlow(TvLobbyUiState())
) {
    private val displayManager =
        activity.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _tvState = MutableStateFlow(ExternalTvState())
    val tvState: StateFlow<ExternalTvState> = _tvState.asStateFlow()

    private var presentation: TvAlleyPresentation? = null
    private var activeDisplayId: Int? = null
    private var isStarted: Boolean = false
    private var externalTvEnabled: Boolean = true
    private var isListenerRegistered: Boolean = false

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = refreshDisplays()
        override fun onDisplayRemoved(displayId: Int) = refreshDisplays()
        override fun onDisplayChanged(displayId: Int) = refreshDisplays()
    }

    fun start() {
        isStarted = true
        if (!isListenerRegistered) {
            displayManager.registerDisplayListener(displayListener, mainHandler)
            isListenerRegistered = true
        }
        refreshDisplays()
    }

    fun stop() {
        isStarted = false
        dismissPresentation()
        publishState(getPresentationDisplays(), active = null)
    }

    fun setExternalTvEnabled(enabled: Boolean) {
        if (externalTvEnabled == enabled) return
        externalTvEnabled = enabled
        refreshDisplays()
    }

    fun release() {
        isStarted = false
        if (isListenerRegistered) {
            runCatching { displayManager.unregisterDisplayListener(displayListener) }
            isListenerRegistered = false
        }
        dismissPresentation()
    }

    private fun getPresentationDisplays(): List<Display> {
        return runCatching {
            displayManager.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
                .filter { it.displayId != Display.DEFAULT_DISPLAY && it.isValid }
        }.getOrDefault(emptyList())
    }

    private fun refreshDisplays() {
        val displays = getPresentationDisplays()
        val targetDisplay = displays.firstOrNull()

        if (!isStarted || !externalTvEnabled || targetDisplay == null || activity.isFinishing || activity.isDestroyed) {
            dismissPresentation()
            publishState(displays, active = null)
            return
        }

        if (presentation != null && activeDisplayId == targetDisplay.displayId && presentation?.isShowing == true) {
            publishState(displays, active = targetDisplay)
            return
        }

        dismissPresentation()
        val shown = showPresentationOn(targetDisplay)
        publishState(displays, active = if (shown) targetDisplay else null)
    }

    private fun showPresentationOn(display: Display): Boolean {
        return try {
            val pres = TvAlleyPresentation(
                outerContext = activity,
                display = display,
                hostViewModelStoreOwner = activity,
                gameStateFlow = gameStateFlow,
                settingsFlow = settingsFlow,
                obstacleAnimPhaseFlow = obstacleAnimPhaseFlow,
                isInArenaFlow = isInArenaFlow,
                savedProfilesFlow = savedProfilesFlow,
                careerStatsFlow = careerStatsFlow,
                courtStateFlow = courtStateFlow,
                isInCourtArenaFlow = isInCourtArenaFlow,
                soccerStateFlow = soccerStateFlow,
                isInSoccerArenaFlow = isInSoccerArenaFlow,
                kickerLoadoutFlow = kickerLoadoutFlow,
                juglrStateFlow = juglrStateFlow,
                isInJuglrArenaFlow = isInJuglrArenaFlow,
                airSlashStateFlow = airSlashStateFlow,
                isInAirSlashArenaFlow = isInAirSlashArenaFlow,
                tvLobbyStateFlow = tvLobbyStateFlow
            )
            pres.show()
            presentation = pres
            activeDisplayId = display.displayId
            true
        } catch (_: WindowManager.InvalidDisplayException) {
            dismissPresentation()
            false
        } catch (_: Throwable) {
            dismissPresentation()
            false
        }
    }

    private fun dismissPresentation() {
        val existing = presentation
        presentation = null
        activeDisplayId = null
        if (existing != null) {
            runCatching { existing.dismiss() }
        }
    }

    private fun publishState(displays: List<Display>, active: Display?) {
        val infos = displays.map { d ->
            @Suppress("DEPRECATION")
            val mode = d.mode
            ExternalDisplayInfo(
                displayId = d.displayId,
                name = d.name?.takeIf { it.isNotBlank() } ?: "External Display",
                width = mode.physicalWidth,
                height = mode.physicalHeight,
                refreshRate = mode.refreshRate
            )
        }
        _tvState.value = ExternalTvState(
            availableDisplays = infos,
            isExternalDisplayConnected = infos.isNotEmpty(),
            isTvModeActive = active != null,
            activeDisplayName = active?.name?.takeIf { it.isNotBlank() } ?: if (active != null) "External TV" else null
        )
    }
}
