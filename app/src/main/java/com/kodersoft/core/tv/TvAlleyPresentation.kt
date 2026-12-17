package com.kodersoft.core.tv

import android.app.Presentation
import android.content.Context
import android.os.Bundle
import android.view.Display
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.kodersoft.core.data.BowlerProfileEntity
import com.kodersoft.core.data.CareerStatsSummary
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.BallTheme
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.BowlingUiState
import com.kodersoft.core.model.CameraLensOption
import com.kodersoft.core.model.GameMode
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.MatchPhase
import com.kodersoft.core.model.PlayerIdentityStatus
import com.kodersoft.core.model.PlayerMatchState
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.ThemeMode
import com.kodersoft.core.model.TrajectoryPreviewMode
import com.kodersoft.core.motion.LobbyCheckedInPlayer
import com.kodersoft.core.ui.components.ArcadeScoreboardStrip
import com.kodersoft.core.ui.components.DashboardAtmosphericBackground
import com.kodersoft.core.ui.components.GameGridTileCard
import com.kodersoft.core.ui.components.MotionAirCursorOverlay
import com.kodersoft.core.ui.components.StylizedBowlerAvatar
import com.kodersoft.core.ui.components.OverheadHoldBadge
import com.kodersoft.core.ui.screens.CelebrationOverlay
import com.kodersoft.core.ui.screens.HandsFreePostGamePrompt
import com.kodersoft.core.ui.screens.MatchCompleteOverlay
import com.kodersoft.core.ui.screens.TurnTransitionOverlay
import com.kodersoft.core.ui.theme.AlleyWallDark
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import com.kodersoft.core.ui.theme.StrikeMotionTheme
import com.kodersoft.games.airslash.AirSlashArenaCanvas
import com.kodersoft.games.airslash.AirSlashMatchPhase
import com.kodersoft.games.airslash.AirSlashUiState
import com.kodersoft.games.balloon.BalloonArenaCanvas
import com.kodersoft.games.balloon.BalloonUiState
import com.kodersoft.games.bladeorchard.BladeOrchardArenaCanvas
import com.kodersoft.games.bladeorchard.BladeOrchardGameMode
import com.kodersoft.games.bladeorchard.BladeOrchardUiState
import com.kodersoft.games.bonkburrow.BonkBurrowArenaCanvas
import com.kodersoft.games.bonkburrow.BonkBurrowGameMode
import com.kodersoft.games.bonkburrow.BonkBurrowUiState
import com.kodersoft.games.barnyardblitz.BarnyardBlitzArenaCanvas
import com.kodersoft.games.barnyardblitz.BarnyardUiState
import com.kodersoft.games.quiverquest.QuiverQuestArenaCanvas
import com.kodersoft.games.quiverquest.QuiverUiState
import com.kodersoft.games.clankbrawlers.ClankBrawlersArenaCanvas
import com.kodersoft.games.clankbrawlers.ClankUiState
import com.kodersoft.games.hoopstreak.HoopStreakArenaCanvas
import com.kodersoft.games.hoopstreak.HoopUiState
import com.kodersoft.games.sluggerderby.SluggerDerbyArenaCanvas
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
import com.kodersoft.games.mazechomper.MazeChomperArenaCanvas
import com.kodersoft.games.mazechomper.MazeUiState
import com.kodersoft.games.sketchinvaders.SketchInvadersArenaCanvas
import com.kodersoft.games.sketchinvaders.SketchUiState
import com.kodersoft.games.reflexlab.ReflexLabArenaCanvas
import com.kodersoft.games.reflexlab.ReflexUiState
import com.kodersoft.games.netguardian.NetGuardianArenaCanvas
import com.kodersoft.games.netguardian.NetGuardianGameMode
import com.kodersoft.games.netguardian.NetGuardianUiState
import com.kodersoft.games.bowling.BowlingAlleyCanvas
import com.kodersoft.games.bowling.PinDeckRadarOverlay
import com.kodersoft.games.court.CourtArenaCanvas
import com.kodersoft.games.court.CourtCameraPerspective
import com.kodersoft.games.court.CourtMatchCompleteOverlay
import com.kodersoft.games.court.CourtMatchPhase
import com.kodersoft.games.court.CourtSport
import com.kodersoft.games.court.CourtTeam
import com.kodersoft.games.court.CourtUiState
import com.kodersoft.games.juglr.JuglrArenaCanvas
import com.kodersoft.games.juglr.JuglrGameMode
import com.kodersoft.games.juglr.JuglrUiState
import com.kodersoft.games.paddlesmash.PaddleSmashArenaCanvas
import com.kodersoft.games.paddlesmash.PaddleSmashUiState
import com.kodersoft.games.registry.DashboardTvState
import com.kodersoft.games.soccer.SoccerArenaCanvas
import com.kodersoft.games.soccer.SoccerMatchCompleteOverlay
import com.kodersoft.games.soccer.SoccerMatchPhase
import com.kodersoft.games.soccer.SoccerUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Dedicated second-screen Android Presentation rendering a clean, full-bleed broadcast bowling
 * alley on an external TV/HDMI/wireless display while camera framing & touch controls remain
 * exclusively on the phone.
 */
class TvAlleyPresentation(
    outerContext: Context,
    display: Display,
    private val hostViewModelStoreOwner: ViewModelStoreOwner,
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
                val settings by settingsFlow.collectAsStateWithLifecycle()
                val isInArena by isInArenaFlow.collectAsStateWithLifecycle()
                val isInCourtArena by isInCourtArenaFlow.collectAsStateWithLifecycle()
                val isInSoccerArena by isInSoccerArenaFlow.collectAsStateWithLifecycle()
                val isInBalloonArena by isInBalloonArenaFlow.collectAsStateWithLifecycle()
                val isInJuglrArena by isInJuglrArenaFlow.collectAsStateWithLifecycle()
                val isInAirSlashArena by isInAirSlashArenaFlow.collectAsStateWithLifecycle()
                val isInPaddleSmashArena by isInPaddleSmashArenaFlow.collectAsStateWithLifecycle()
                val isInBladeOrchardArena by isInBladeOrchardArenaFlow.collectAsStateWithLifecycle()
                val isInBonkBurrowArena by isInBonkBurrowArenaFlow.collectAsStateWithLifecycle()
                val isInNetGuardianArena by isInNetGuardianArenaFlow.collectAsStateWithLifecycle()
                val isInBarnyardBlitzArena by isInBarnyardBlitzArenaFlow.collectAsStateWithLifecycle()
                val isInReflexLabArena by isInReflexLabArenaFlow.collectAsStateWithLifecycle()
                val isInQuiverQuestArena by isInQuiverQuestArenaFlow.collectAsStateWithLifecycle()
                val isInSketchInvadersArena by isInSketchInvadersArenaFlow.collectAsStateWithLifecycle()
                val isInMazeChomperArena by isInMazeChomperArenaFlow.collectAsStateWithLifecycle()
                val isInClankBrawlersArena by isInClankBrawlersArenaFlow.collectAsStateWithLifecycle()
                val isInHoopStreakArena by isInHoopStreakArenaFlow.collectAsStateWithLifecycle()
                val isInSluggerDerbyArena by isInSluggerDerbyArenaFlow.collectAsStateWithLifecycle()
                val isInSkyGliderArena by isInSkyGliderArenaFlow.collectAsStateWithLifecycle()
                val isInPoseMimicArena by isInPoseMimicArenaFlow.collectAsStateWithLifecycle()
                val isInFlameHopArena by isInFlameHopArenaFlow.collectAsStateWithLifecycle()
                val isInFourInARowArena by isInFourInARowArenaFlow.collectAsStateWithLifecycle()
                val isInChompFrenzyArena by isInChompFrenzyArenaFlow.collectAsStateWithLifecycle()
                val isInJumpTriviaArena by isInJumpTriviaArenaFlow.collectAsStateWithLifecycle()
                val isInSwipe2048Arena by isInSwipe2048ArenaFlow.collectAsStateWithLifecycle()
                val isInConstellationArena by isInConstellationArenaFlow.collectAsStateWithLifecycle()
                val isInSkyAlphabetArena by isInSkyAlphabetArenaFlow.collectAsStateWithLifecycle()
                val isInPuddleHopperArena by isInPuddleHopperArenaFlow.collectAsStateWithLifecycle()
                val gameState by gameStateFlow.collectAsStateWithLifecycle()
                val courtState by courtStateFlow.collectAsStateWithLifecycle()
                val soccerState by soccerStateFlow.collectAsStateWithLifecycle()
                val balloonState by balloonStateFlow.collectAsStateWithLifecycle()
                val balloonLiveArFrame by balloonLiveArFrameFlow.collectAsStateWithLifecycle()
                val juglrState by juglrStateFlow.collectAsStateWithLifecycle()
                val juglrLiveArFrame by juglrLiveArFrameFlow.collectAsStateWithLifecycle()
                val airSlashState by airSlashStateFlow.collectAsStateWithLifecycle()
                val paddleSmashState by paddleSmashStateFlow.collectAsStateWithLifecycle()
                val paddleSmashLiveArFrame by paddleSmashLiveArFrameFlow.collectAsStateWithLifecycle()
                val bladeOrchardState by bladeOrchardStateFlow.collectAsStateWithLifecycle()
                val bladeOrchardLiveArFrame by bladeOrchardLiveArFrameFlow.collectAsStateWithLifecycle()
                val bonkBurrowState by bonkBurrowStateFlow.collectAsStateWithLifecycle()
                val bonkBurrowLiveArFrame by bonkBurrowLiveArFrameFlow.collectAsStateWithLifecycle()
                val netGuardianState by netGuardianStateFlow.collectAsStateWithLifecycle()
                val netGuardianLiveArFrame by netGuardianLiveArFrameFlow.collectAsStateWithLifecycle()
                val barnyardBlitzState by barnyardBlitzStateFlow.collectAsStateWithLifecycle()
                val barnyardBlitzLiveArFrame by barnyardBlitzLiveArFrameFlow.collectAsStateWithLifecycle()
                val reflexLabState by reflexLabStateFlow.collectAsStateWithLifecycle()
                val reflexLabLiveArFrame by reflexLabLiveArFrameFlow.collectAsStateWithLifecycle()
                val quiverQuestState by quiverQuestStateFlow.collectAsStateWithLifecycle()
                val quiverQuestLiveArFrame by quiverQuestLiveArFrameFlow.collectAsStateWithLifecycle()
                val sketchInvadersState by sketchInvadersStateFlow.collectAsStateWithLifecycle()
                val sketchInvadersLiveArFrame by sketchInvadersLiveArFrameFlow.collectAsStateWithLifecycle()
                val mazeChomperState by mazeChomperStateFlow.collectAsStateWithLifecycle()
                val clankBrawlersState by clankBrawlersStateFlow.collectAsStateWithLifecycle()
                val hoopStreakState by hoopStreakStateFlow.collectAsStateWithLifecycle()
                val sluggerDerbyState by sluggerDerbyStateFlow.collectAsStateWithLifecycle()
                val skyGliderState by skyGliderStateFlow.collectAsStateWithLifecycle()
                val poseMimicState by poseMimicStateFlow.collectAsStateWithLifecycle()
                val flameHopState by flameHopStateFlow.collectAsStateWithLifecycle()
                val fourInARowState by fourInARowStateFlow.collectAsStateWithLifecycle()
                val chompFrenzyState by chompFrenzyStateFlow.collectAsStateWithLifecycle()
                val jumpTriviaState by jumpTriviaStateFlow.collectAsStateWithLifecycle()
                val swipe2048State by swipe2048StateFlow.collectAsStateWithLifecycle()
                val constellationState by constellationStateFlow.collectAsStateWithLifecycle()
                val skyAlphabetState by skyAlphabetStateFlow.collectAsStateWithLifecycle()
                val puddleHopperState by puddleHopperStateFlow.collectAsStateWithLifecycle()
                val tvLobbyState by tvLobbyStateFlow.collectAsStateWithLifecycle()
                val kickerLoadout by kickerLoadoutFlow.collectAsStateWithLifecycle()
                val obstaclePhase by obstacleAnimPhaseFlow.collectAsStateWithLifecycle()
                val savedProfiles by savedProfilesFlow.collectAsStateWithLifecycle()
                val careerStats by careerStatsFlow.collectAsStateWithLifecycle()
                val dashboardTvState by dashboardTvStateFlow.collectAsStateWithLifecycle()

                val useDarkTheme = when (settings.themeMode) {
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }

                StrikeMotionTheme(darkTheme = useDarkTheme) {
                    when {
                        isInPuddleHopperArena -> {
                            TvBroadcastPuddleHopperContent(
                                state = puddleHopperState,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInSkyAlphabetArena -> {
                            TvBroadcastSkyAlphabetContent(
                                state = skyAlphabetState,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInConstellationArena -> {
                            TvBroadcastConstellationContent(
                                state = constellationState,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInSwipe2048Arena -> {
                            TvBroadcastSwipe2048Content(
                                state = swipe2048State,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInJumpTriviaArena -> {
                            TvBroadcastJumpTriviaContent(
                                state = jumpTriviaState,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInChompFrenzyArena -> {
                            TvBroadcastChompFrenzyContent(
                                state = chompFrenzyState,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInFourInARowArena -> {
                            TvBroadcastFourInARowContent(
                                state = fourInARowState,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInFlameHopArena -> {
                            TvBroadcastFlameHopContent(
                                state = flameHopState,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInPoseMimicArena -> {
                            TvBroadcastPoseMimicContent(
                                state = poseMimicState,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInSkyGliderArena -> {
                            TvBroadcastSkyGliderContent(
                                state = skyGliderState,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInSluggerDerbyArena -> {
                            TvBroadcastSluggerDerbyContent(
                                state = sluggerDerbyState,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInHoopStreakArena -> {
                            TvBroadcastHoopStreakContent(
                                state = hoopStreakState,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInClankBrawlersArena -> {
                            TvBroadcastClankBrawlersContent(
                                state = clankBrawlersState,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInMazeChomperArena -> {
                            TvBroadcastMazeChomperContent(
                                state = mazeChomperState,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInSketchInvadersArena -> {
                            TvBroadcastSketchInvadersContent(
                                state = sketchInvadersState,
                                liveArFrame = sketchInvadersLiveArFrame,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInQuiverQuestArena -> {
                            TvBroadcastQuiverQuestContent(
                                state = quiverQuestState,
                                liveArFrame = quiverQuestLiveArFrame,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInReflexLabArena -> {
                            TvBroadcastReflexLabContent(
                                state = reflexLabState,
                                liveArFrame = reflexLabLiveArFrame,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInBarnyardBlitzArena -> {
                            TvBroadcastBarnyardBlitzContent(
                                state = barnyardBlitzState,
                                liveArFrame = barnyardBlitzLiveArFrame,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInNetGuardianArena -> {
                            TvBroadcastNetGuardianContent(
                                state = netGuardianState,
                                liveArFrame = netGuardianLiveArFrame,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInBonkBurrowArena -> {
                            TvBroadcastBonkBurrowContent(
                                state = bonkBurrowState,
                                liveArFrame = bonkBurrowLiveArFrame,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInBladeOrchardArena -> {
                            TvBroadcastBladeOrchardContent(
                                state = bladeOrchardState,
                                liveArFrame = bladeOrchardLiveArFrame,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInPaddleSmashArena -> {
                            TvBroadcastPaddleSmashContent(
                                state = paddleSmashState,
                                liveArFrame = paddleSmashLiveArFrame,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInAirSlashArena -> {
                            TvBroadcastAirSlashContent(
                                state = airSlashState,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInJuglrArena -> {
                            TvBroadcastJuglrContent(
                                state = juglrState,
                                liveArFrame = juglrLiveArFrame,
                                bowlerLoadout = kickerLoadout,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInBalloonArena -> {
                            TvBroadcastBalloonContent(
                                state = balloonState,
                                liveArFrame = balloonLiveArFrame,
                                bowlerLoadout = kickerLoadout,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInSoccerArena -> {
                            TvBroadcastSoccerContent(
                                state = soccerState,
                                settings = settings,
                                kickerLoadout = kickerLoadout,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInCourtArena -> {
                            TvBroadcastCourtContent(
                                state = courtState,
                                settings = settings,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInArena -> {
                            TvBroadcastArenaContent(
                                state = gameState,
                                settings = settings,
                                obstacleAnimPhase = obstaclePhase,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        else -> {
                            TvLobbyStandbyContent(
                                displayName = display.name ?: "External TV",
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
