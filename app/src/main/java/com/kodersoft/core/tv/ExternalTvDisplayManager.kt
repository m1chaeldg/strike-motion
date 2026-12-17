package com.kodersoft.core.tv

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.ImageBitmap
import com.kodersoft.core.data.BowlerProfileEntity
import com.kodersoft.core.data.CareerStatsSummary
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.BowlingUiState
import com.kodersoft.core.model.ExternalDisplayInfo
import com.kodersoft.core.model.ExternalTvState
import com.kodersoft.games.airslash.AirSlashUiState
import com.kodersoft.games.balloon.BalloonUiState
import com.kodersoft.games.bladeorchard.BladeOrchardUiState
import com.kodersoft.games.bonkburrow.BonkBurrowUiState
import com.kodersoft.games.barnyardblitz.BarnyardUiState
import com.kodersoft.games.quiverquest.QuiverUiState
import com.kodersoft.games.clankbrawlers.ClankUiState
import com.kodersoft.games.hoopstreak.HoopUiState
import com.kodersoft.games.sluggerderby.SluggerUiState
import com.kodersoft.games.skyglider.SkyGliderUiState
import com.kodersoft.games.posemimic.PoseMimicUiState
import com.kodersoft.games.flamehop.FlameHopUiState
import com.kodersoft.games.fourinarow.FourInARowUiState
import com.kodersoft.games.chompfrenzy.ChompFrenzyUiState
import com.kodersoft.games.jumptrivia.JumpTriviaUiState
import com.kodersoft.games.swipe2048.Swipe2048UiState
import com.kodersoft.games.constellationmatch.ConstellationUiState
import com.kodersoft.games.skyalphabet.SkyAlphabetUiState
import com.kodersoft.games.puddlehopper.PuddleHopperUiState
import com.kodersoft.games.mazechomper.MazeUiState
import com.kodersoft.games.sketchinvaders.SketchUiState
import com.kodersoft.games.reflexlab.ReflexUiState
import com.kodersoft.games.netguardian.NetGuardianUiState
import com.kodersoft.games.court.CourtUiState
import com.kodersoft.games.juglr.JuglrUiState
import com.kodersoft.games.paddlesmash.PaddleSmashUiState
import com.kodersoft.games.registry.DashboardTvState
import com.kodersoft.games.soccer.SoccerUiState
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
    private val balloonStateFlow: StateFlow<BalloonUiState> = MutableStateFlow(BalloonUiState()),
    private val isInBalloonArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val balloonLiveArFrameFlow: StateFlow<ImageBitmap?> = MutableStateFlow(null),
    private val juglrStateFlow: StateFlow<JuglrUiState> = MutableStateFlow(JuglrUiState()),
    private val isInJuglrArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val juglrLiveArFrameFlow: StateFlow<ImageBitmap?> = MutableStateFlow(null),
    private val airSlashStateFlow: StateFlow<AirSlashUiState> = MutableStateFlow(AirSlashUiState()),
    private val isInAirSlashArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val paddleSmashStateFlow: StateFlow<PaddleSmashUiState> = MutableStateFlow(PaddleSmashUiState()),
    private val isInPaddleSmashArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val paddleSmashLiveArFrameFlow: StateFlow<ImageBitmap?> = MutableStateFlow(null),
    private val bladeOrchardStateFlow: StateFlow<BladeOrchardUiState> = MutableStateFlow(BladeOrchardUiState()),
    private val isInBladeOrchardArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val bladeOrchardLiveArFrameFlow: StateFlow<ImageBitmap?> = MutableStateFlow(null),
    private val bonkBurrowStateFlow: StateFlow<BonkBurrowUiState> = MutableStateFlow(BonkBurrowUiState()),
    private val isInBonkBurrowArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val bonkBurrowLiveArFrameFlow: StateFlow<ImageBitmap?> = MutableStateFlow(null),
    private val netGuardianStateFlow: StateFlow<NetGuardianUiState> = MutableStateFlow(NetGuardianUiState()),
    private val isInNetGuardianArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val netGuardianLiveArFrameFlow: StateFlow<ImageBitmap?> = MutableStateFlow(null),
    private val barnyardBlitzStateFlow: StateFlow<BarnyardUiState> = MutableStateFlow(BarnyardUiState()),
    private val isInBarnyardBlitzArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val barnyardBlitzLiveArFrameFlow: StateFlow<ImageBitmap?> = MutableStateFlow(null),
    private val reflexLabStateFlow: StateFlow<ReflexUiState> = MutableStateFlow(ReflexUiState()),
    private val isInReflexLabArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val reflexLabLiveArFrameFlow: StateFlow<ImageBitmap?> = MutableStateFlow(null),
    private val quiverQuestStateFlow: StateFlow<QuiverUiState> = MutableStateFlow(QuiverUiState()),
    private val isInQuiverQuestArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val quiverQuestLiveArFrameFlow: StateFlow<ImageBitmap?> = MutableStateFlow(null),
    private val sketchInvadersStateFlow: StateFlow<SketchUiState> = MutableStateFlow(SketchUiState()),
    private val isInSketchInvadersArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val sketchInvadersLiveArFrameFlow: StateFlow<ImageBitmap?> = MutableStateFlow(null),
    private val mazeChomperStateFlow: StateFlow<MazeUiState> = MutableStateFlow(MazeUiState()),
    private val isInMazeChomperArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val clankBrawlersStateFlow: StateFlow<ClankUiState> = MutableStateFlow(ClankUiState()),
    private val isInClankBrawlersArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val hoopStreakStateFlow: StateFlow<HoopUiState> = MutableStateFlow(HoopUiState()),
    private val isInHoopStreakArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val sluggerDerbyStateFlow: StateFlow<SluggerUiState> = MutableStateFlow(SluggerUiState()),
    private val isInSluggerDerbyArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val skyGliderStateFlow: StateFlow<SkyGliderUiState> = MutableStateFlow(SkyGliderUiState()),
    private val isInSkyGliderArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val poseMimicStateFlow: StateFlow<PoseMimicUiState> = MutableStateFlow(PoseMimicUiState()),
    private val isInPoseMimicArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val flameHopStateFlow: StateFlow<FlameHopUiState> = MutableStateFlow(FlameHopUiState()),
    private val isInFlameHopArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val fourInARowStateFlow: StateFlow<FourInARowUiState> = MutableStateFlow(FourInARowUiState()),
    private val isInFourInARowArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val chompFrenzyStateFlow: StateFlow<ChompFrenzyUiState> = MutableStateFlow(ChompFrenzyUiState()),
    private val isInChompFrenzyArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val jumpTriviaStateFlow: StateFlow<JumpTriviaUiState> = MutableStateFlow(JumpTriviaUiState()),
    private val isInJumpTriviaArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val swipe2048StateFlow: StateFlow<Swipe2048UiState> = MutableStateFlow(Swipe2048UiState()),
    private val isInSwipe2048ArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val constellationStateFlow: StateFlow<ConstellationUiState> = MutableStateFlow(ConstellationUiState()),
    private val isInConstellationArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val skyAlphabetStateFlow: StateFlow<SkyAlphabetUiState> = MutableStateFlow(SkyAlphabetUiState()),
    private val isInSkyAlphabetArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val puddleHopperStateFlow: StateFlow<PuddleHopperUiState> = MutableStateFlow(PuddleHopperUiState()),
    private val isInPuddleHopperArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val dashboardTvStateFlow: StateFlow<DashboardTvState> = MutableStateFlow(DashboardTvState()),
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
                balloonStateFlow = balloonStateFlow,
                isInBalloonArenaFlow = isInBalloonArenaFlow,
                balloonLiveArFrameFlow = balloonLiveArFrameFlow,
                juglrStateFlow = juglrStateFlow,
                isInJuglrArenaFlow = isInJuglrArenaFlow,
                juglrLiveArFrameFlow = juglrLiveArFrameFlow,
                airSlashStateFlow = airSlashStateFlow,
                isInAirSlashArenaFlow = isInAirSlashArenaFlow,
                paddleSmashStateFlow = paddleSmashStateFlow,
                isInPaddleSmashArenaFlow = isInPaddleSmashArenaFlow,
                paddleSmashLiveArFrameFlow = paddleSmashLiveArFrameFlow,
                bladeOrchardStateFlow = bladeOrchardStateFlow,
                isInBladeOrchardArenaFlow = isInBladeOrchardArenaFlow,
                bladeOrchardLiveArFrameFlow = bladeOrchardLiveArFrameFlow,
                bonkBurrowStateFlow = bonkBurrowStateFlow,
                isInBonkBurrowArenaFlow = isInBonkBurrowArenaFlow,
                bonkBurrowLiveArFrameFlow = bonkBurrowLiveArFrameFlow,
                netGuardianStateFlow = netGuardianStateFlow,
                isInNetGuardianArenaFlow = isInNetGuardianArenaFlow,
                netGuardianLiveArFrameFlow = netGuardianLiveArFrameFlow,
                barnyardBlitzStateFlow = barnyardBlitzStateFlow,
                isInBarnyardBlitzArenaFlow = isInBarnyardBlitzArenaFlow,
                barnyardBlitzLiveArFrameFlow = barnyardBlitzLiveArFrameFlow,
                reflexLabStateFlow = reflexLabStateFlow,
                isInReflexLabArenaFlow = isInReflexLabArenaFlow,
                reflexLabLiveArFrameFlow = reflexLabLiveArFrameFlow,
                quiverQuestStateFlow = quiverQuestStateFlow,
                isInQuiverQuestArenaFlow = isInQuiverQuestArenaFlow,
                quiverQuestLiveArFrameFlow = quiverQuestLiveArFrameFlow,
                sketchInvadersStateFlow = sketchInvadersStateFlow,
                isInSketchInvadersArenaFlow = isInSketchInvadersArenaFlow,
                sketchInvadersLiveArFrameFlow = sketchInvadersLiveArFrameFlow,
                mazeChomperStateFlow = mazeChomperStateFlow,
                isInMazeChomperArenaFlow = isInMazeChomperArenaFlow,
                clankBrawlersStateFlow = clankBrawlersStateFlow,
                isInClankBrawlersArenaFlow = isInClankBrawlersArenaFlow,
                hoopStreakStateFlow = hoopStreakStateFlow,
                isInHoopStreakArenaFlow = isInHoopStreakArenaFlow,
                sluggerDerbyStateFlow = sluggerDerbyStateFlow,
                isInSluggerDerbyArenaFlow = isInSluggerDerbyArenaFlow,
                skyGliderStateFlow = skyGliderStateFlow,
                isInSkyGliderArenaFlow = isInSkyGliderArenaFlow,
                poseMimicStateFlow = poseMimicStateFlow,
                isInPoseMimicArenaFlow = isInPoseMimicArenaFlow,
                flameHopStateFlow = flameHopStateFlow,
                isInFlameHopArenaFlow = isInFlameHopArenaFlow,
                fourInARowStateFlow = fourInARowStateFlow,
                isInFourInARowArenaFlow = isInFourInARowArenaFlow,
                chompFrenzyStateFlow = chompFrenzyStateFlow,
                isInChompFrenzyArenaFlow = isInChompFrenzyArenaFlow,
                jumpTriviaStateFlow = jumpTriviaStateFlow,
                isInJumpTriviaArenaFlow = isInJumpTriviaArenaFlow,
                swipe2048StateFlow = swipe2048StateFlow,
                isInSwipe2048ArenaFlow = isInSwipe2048ArenaFlow,
                constellationStateFlow = constellationStateFlow,
                isInConstellationArenaFlow = isInConstellationArenaFlow,
                skyAlphabetStateFlow = skyAlphabetStateFlow,
                isInSkyAlphabetArenaFlow = isInSkyAlphabetArenaFlow,
                puddleHopperStateFlow = puddleHopperStateFlow,
                isInPuddleHopperArenaFlow = isInPuddleHopperArenaFlow,
                dashboardTvStateFlow = dashboardTvStateFlow,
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
