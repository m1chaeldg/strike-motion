package com.kodersoft.core.tv

import android.app.Presentation
import android.content.Context
import android.os.Bundle
import android.view.Display
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.kodersoft.core.model.ThemeMode
import com.kodersoft.core.ui.theme.StrikeMotionTheme

/**
 * Dedicated second-screen Android Presentation rendering either the active arena's registered
 * broadcast view or the lobby standby screen on an external TV/HDMI/wireless display.
 */
class TvAlleyPresentation(
    outerContext: Context,
    display: Display,
    private val hostViewModelStoreOwner: ViewModelStoreOwner,
    private val tvBroadcastRegistry: TvBroadcastRegistry
) : Presentation(outerContext, display), LifecycleOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedStateRegistryController.performRestore(savedInstanceState)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
            decor.setViewTreeViewModelStoreOwner(hostViewModelStoreOwner)
        }

        val composeView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(this@TvAlleyPresentation)
            setViewTreeSavedStateRegistryOwner(this@TvAlleyPresentation)
            setViewTreeViewModelStoreOwner(hostViewModelStoreOwner)
            setContent {
                val settings by tvBroadcastRegistry.lobbyFlows.settingsFlow.collectAsStateWithLifecycle()
                val activeBroadcast by tvBroadcastRegistry.activeBroadcast.collectAsStateWithLifecycle()

                val useDarkTheme = when (settings.themeMode) {
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }

                StrikeMotionTheme(darkTheme = useDarkTheme) {
                    val tvDisplayName = display.name ?: "External TV"
                    val active = activeBroadcast
                    if (active != null) {
                        active.content(tvDisplayName)
                    } else {
                        val savedProfiles by tvBroadcastRegistry.lobbyFlows.savedProfilesFlow.collectAsStateWithLifecycle()
                        val careerStats by tvBroadcastRegistry.lobbyFlows.careerStatsFlow.collectAsStateWithLifecycle()
                        val dashboardTvState by tvBroadcastRegistry.lobbyFlows.dashboardTvStateFlow.collectAsStateWithLifecycle()
                        val tvLobbyState by tvBroadcastRegistry.lobbyFlows.tvLobbyStateFlow.collectAsStateWithLifecycle()
                        TvLobbyStandbyContent(
                            displayName = tvDisplayName,
                            savedProfiles = savedProfiles,
                            careerStats = careerStats,
                            settings = settings,
                            lobbyState = tvLobbyState,
                            dashboardState = dashboardTvState
                        )
                    }
                }
            }
        }

        setContentView(composeView)
    }

    override fun onStart() {
        super.onStart()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onStop() {
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
        super.onStop()
    }

    override fun dismiss() {
        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
        super.dismiss()
    }
}
