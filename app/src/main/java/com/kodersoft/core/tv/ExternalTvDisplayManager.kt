package com.kodersoft.core.tv

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import com.kodersoft.core.model.ExternalDisplayInfo
import com.kodersoft.core.model.ExternalTvState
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
    private val tvBroadcastRegistry: TvBroadcastRegistry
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
        val targetDisplay = displays.firstOrNull { runCatching { it.isValid }.getOrDefault(false) }

        if (!isStarted || !externalTvEnabled || targetDisplay == null || activity.isFinishing || activity.isDestroyed) {
            dismissPresentation()
            publishState(displays, active = null)
            return
        }

        val currentPres = presentation
        val currentValid = runCatching { currentPres?.display?.isValid == true }.getOrDefault(false)
        if (currentPres != null && currentValid && activeDisplayId == targetDisplay.displayId && currentPres.isShowing) {
            publishState(displays, active = targetDisplay)
            return
        }

        dismissPresentation()
        val shown = showPresentationOn(targetDisplay)
        publishState(displays, active = if (shown) targetDisplay else null)
    }

    private fun showPresentationOn(display: Display): Boolean {
        if (!runCatching { display.isValid }.getOrDefault(false)) return false
        var createdPres: TvAlleyPresentation? = null
        return try {
            val pres = TvAlleyPresentation(
                outerContext = activity,
                display = display,
                hostViewModelStoreOwner = activity,
                tvBroadcastRegistry = tvBroadcastRegistry
            )
            createdPres = pres
            pres.show()
            presentation = pres
            activeDisplayId = display.displayId
            true
        } catch (_: WindowManager.InvalidDisplayException) {
            runCatching { createdPres?.dismiss() }
            dismissPresentation()
            false
        } catch (_: Throwable) {
            runCatching { createdPres?.dismiss() }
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
        val infos = displays.mapNotNull { d ->
            runCatching {
                @Suppress("DEPRECATION")
                val mode = runCatching { d.mode }.getOrNull()
                ExternalDisplayInfo(
                    displayId = d.displayId,
                    name = runCatching { d.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: "External Display",
                    width = mode?.physicalWidth ?: 1920,
                    height = mode?.physicalHeight ?: 1080,
                    refreshRate = mode?.refreshRate ?: 60f
                )
            }.getOrNull()
        }
        val activeName = if (active != null) {
            runCatching { active.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: "External TV"
        } else {
            null
        }
        _tvState.value = ExternalTvState(
            availableDisplays = infos,
            isExternalDisplayConnected = infos.isNotEmpty(),
            isTvModeActive = active != null,
            activeDisplayName = activeName
        )
    }
}
