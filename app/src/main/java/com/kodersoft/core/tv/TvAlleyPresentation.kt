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

enum class TvLobbyGame(val title: String, val subtitle: String, val accent: Color) {
    BOWLING("Motion Bowling", "10-Frame, Spare & Knockout", ArcadeCoral),
    COURT("Court Rally", "Tennis, Badminton & Pickleball", ArcadeAqua),
    SOCCER("Penalty Kick", "Shootout & Golden Ball", ArcadeMint),
    JUGLR("AR Juglr", "Full-Body Reflex Juggling", ArcadeGold),
    AIRSLASH("AirSlash", "3D Slash & 2D Catch Rhythm", ArcadeCoral),
    PADDLE_SMASH("Paddle Smash", "Neon Motion Brick Buster", ArcadeAqua),
    BLADE_ORCHARD("Blade Orchard", "Katana Fruit Slicer & Combo Blitz", ArcadeCoral),
    BONK_BURROW("Bonk Burrow", "Whac-a-Mole Reflex Burrows", ArcadeGold),
    NET_GUARDIAN("Net Guardian", "Full-Body Goalkeeper Saves", ArcadeMint),
    BARNYARD_BLITZ("Barnyard Blitz", "2P Party Micro-Games", ArcadeGold),
    REFLEX_LAB("Reflex Lab", "Box Touch, Laser Dodge & Cone Sprint", ArcadeAqua),
    QUIVER_QUEST("Quiver Quest", "Two-Handed Bow Archery", ArcadeMint),
    SKETCH_INVADERS("Sketch Invaders", "Notebook Doodle Arcade Shooter", ArcadeCoral),
    MAZE_CHOMPER("Maze Chomper", "Neon Maze Arm-Joystick Chase", ArcadeGold),
    CLANK_BRAWLERS("Clank Brawlers", "1v1 Robot Physics Brawler", ArcadeAqua),
    HOOP_STREAK("Hoop Streak", "Arc Basketball Shootout", ArcadeCoral),
    SLUGGER_DERBY("Slugger Derby", "Baseball Home Run Derby", ArcadeMint)
}

data class TvLobbyUiState(
    val selectedGame: TvLobbyGame = TvLobbyGame.BOWLING,
    val isOnSetupScreen: Boolean = false,
    val setupGameTitle: String = "",
    val pose: PoseSnapshot? = null,
    val isFramed: Boolean = false,
    val launchProgress: Float = 0f,
    val prevGameProgress: Float = 0f,
    val nextGameProgress: Float = 0f,
    val checkInProgress: Float = 0f,
    val skipOrUndoProgress: Float = 0f,
    val backHomeProgress: Float = 0f,
    val checkedInPlayers: List<LobbyCheckedInPlayer> = emptyList(),
    val maxPlayers: Int = 6,
    val checkInBanner: String? = null
)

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

@Composable
private fun TvBroadcastArenaContent(
    state: BowlingUiState,
    settings: AppSettings,
    obstacleAnimPhase: Float,
    displayName: String
) {
    val activePlayer = state.activePlayer ?: PlayerMatchState(
        id = 1,
        name = "Player 1",
        ballTheme = BallTheme.CORAL_SWIRL,
        handedness = Handedness.RIGHT,
        bumpersEnabled = false
    )

    val trajectoryPreviewMode = if (state.matchConfig.mode == GameMode.PRACTICE) {
        TrajectoryPreviewMode.FULL
    } else {
        state.matchConfig.difficulty.trajectoryPreview
    }

    val showAimGuide = !activePlayer.isAi && state.matchPhase == MatchPhase.ACTIVE_TURN && !state.isPaused

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AlleyWallDark)
    ) {
        val tvHudClearance = if (state.players.size > 1) 0.24f else 0.17f

        // Full-bleed clean alley view with touch controls disabled on the TV screen
        BowlingAlleyCanvas(
            ball = state.ball,
            ballTheme = activePlayer.ballTheme,
            pins = state.pins,
            obstacles = state.obstacles,
            laneTheme = state.matchConfig.laneTheme,
            pinSetTheme = state.matchConfig.pinSetTheme,
            bumpersEnabled = activePlayer.bumpersEnabled,
            showAimGuide = showAimGuide,
            trajectoryPreviewMode = trajectoryPreviewMode,
            lastThrowTrail = state.lastThrowTrail,
            aimOffsetMeters = state.motion.aimOffsetMeters,
            spinPreview = state.motion.spinPreview,
            chargePower = state.motion.chargePower,
            confetti = state.confetti,
            cameraShake = state.cameraShake,
            cameraFollowProgress = state.cameraFollowProgress,
            isPinDeckCloseUp = state.isPinDeckCloseUp,
            obstacleAnimPhase = obstacleAnimPhase,
            touchControlsEnabled = false,
            onTouchPreview = { _, _, _ -> },
            onTouchRelease = {},
            topHudClearanceFraction = tvHudClearance,
            modifier = Modifier.fillMaxSize()
        )

        // Clean Broadcast Top Bar: Mode Pill + Scoreboard + Multiplayer Standings
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ArcadeNavy.copy(alpha = 0.88f),
                    border = BorderStroke(1.5.dp, ArcadeGold)
                ) {
                    val modeBadge = when (state.matchConfig.mode) {
                        GameMode.PRACTICE -> "PRACTICE â€¢ ROLL #${state.practiceRollsCount + 1}"
                        GameMode.KNOCKOUT -> "KNOCKOUT R${state.knockoutRound} â€¢ F${state.currentFrameIndex + 1}"
                        else -> buildString {
                            append("FRAME ${state.currentFrameIndex + 1}/${activePlayer.frames.size} â€¢ BALL ${state.ballInFrame}")
                            state.activeSpecialLane?.id?.let { append(" â€¢ $it") }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tv,
                            contentDescription = null,
                            tint = ArcadeMint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = modeBadge,
                            style = MaterialTheme.typography.titleSmall,
                            color = ArcadeGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    ArcadeScoreboardStrip(
                        player = activePlayer,
                        currentFrameIndex = state.currentFrameIndex,
                        compact = state.players.size > 1,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (state.players.size > 1) {
                TvMultiplayerBroadcastStrip(
                    players = state.players,
                    activeIndex = state.activePlayerIndex
                )
            }

            if (state.matchConfig.mode == GameMode.CHALLENGE && state.challengeStatusText != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (state.challengeCompleted) ArcadeMint else ArcadeNavy.copy(alpha = 0.88f),
                    border = BorderStroke(1.5.dp, if (state.challengeCompleted) Color.White else ArcadeGold),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = if (state.challengeCompleted) ArcadeNavy else ArcadeGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = state.challengeStatusText,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (state.challengeCompleted) ArcadeNavy else Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Pin Deck Radar on Bottom-Left
        if (settings.pinDeckRadarEnabled && state.matchPhase != MatchPhase.MATCH_COMPLETE) {
            PinDeckRadarOverlay(
                pins = state.pins,
                handedness = activePlayer.handedness,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(24.dp)
            )
        }

        // Broadcast Status Pills on Bottom-Center
        when {
            state.motion.isWrongPlayerBlocked && !activePlayer.isAi -> {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ArcadeCoral.copy(alpha = 0.94f),
                    border = BorderStroke(2.dp, Color.White),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 28.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        StylizedBowlerAvatar(
                            loadout = activePlayer.loadout,
                            size = 42.dp,
                            ringColor = Color.White
                        )
                        Column {
                            Text(
                                text = "WAITING FOR ${activePlayer.name.uppercase()}",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = state.motion.recognizedPlayerName?.let {
                                    "Camera sees $it â€” step aside or tap Re-Scan on phone"
                                } ?: "Different bowler detected â€” waiting for ${activePlayer.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }
            state.matchPhase == MatchPhase.READY_CHECK -> {
                TvReadyCheckBroadcastBanner(
                    player = activePlayer,
                    countdownSec = state.readyCountdownSec,
                    isCountdownActive = state.isReadyCountdownActive,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 28.dp)
                )
            }
            state.matchPhase == MatchPhase.LANE_PREVIEW -> {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ArcadeNavy.copy(alpha = 0.92f),
                    border = BorderStroke(2.dp, ArcadeAqua),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 28.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Column {
                            Text(
                                text = "OBSTACLE PREVIEW â€¢ ${state.activeSpecialLane?.name ?: "Special Lane"}",
                                style = MaterialTheme.typography.titleSmall,
                                color = ArcadeAqua,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = state.activeSpecialLane?.description ?: "Study obstacle timing",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = ArcadeGold,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${state.lanePreviewCountdownSec.coerceAtLeast(1)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ArcadeNavy,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
            state.matchPhase == MatchPhase.REPLAYING -> {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ArcadeNavy.copy(alpha = 0.92f),
                    border = BorderStroke(2.dp, ArcadeGold),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 460.dp)
                        .padding(bottom = 28.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Replay,
                                contentDescription = null,
                                tint = ArcadeGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "INSTANT SLOW-MO REPLAY",
                                style = MaterialTheme.typography.titleSmall,
                                color = ArcadeGold,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { state.replayProgress.coerceIn(0f, 1f) },
                            color = ArcadeCoral,
                            trackColor = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
            activePlayer.isAi && (state.isAiThinking || state.matchPhase == MatchPhase.ACTIVE_TURN) -> {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ArcadeNavy.copy(alpha = 0.90f),
                    border = BorderStroke(1.5.dp, ArcadeMint),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 28.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = null,
                            tint = ArcadeMint,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "${activePlayer.name} (${activePlayer.aiSkill.shortLabel}) lining up shot...",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Celebrations & Turn Transitions
        CelebrationOverlay(
            callout = state.celebration,
            bowlerLoadout = activePlayer.loadout
        )

        if (state.matchPhase == MatchPhase.TURN_TRANSITION) {
            TurnTransitionOverlay(
                player = activePlayer,
                allPlayers = state.players,
                frameNumber = state.currentFrameIndex + 1,
                countdownSec = state.transitionCountdownSec,
                eliminationBanner = state.knockoutEliminatedBanner,
                specialLaneName = state.activeSpecialLane?.name
            )
        }

        if (state.matchPhase == MatchPhase.MATCH_COMPLETE) {
            MatchCompleteOverlay(
                players = state.players,
                overheadProgress = state.motion.overheadHoldProgress,
                exitHomeProgress = state.motion.exitHomeHoldProgress,
                handsFreeEnabled = settings.handsFreeMode,
                isKnockout = state.matchConfig.mode == GameMode.KNOCKOUT,
                challengeSummary = state.challengeStatusText,
                matchReward = state.lastMatchReward,
                totalGiftTokens = 0,
                isDisplayOnly = true,
                onShareScorecard = null,
                onOpenProShop = {},
                onRematch = {},
                onExitHome = {}
            )
        }

        if (!state.motion.isTouchFallback &&
            state.matchPhase != MatchPhase.MATCH_COMPLETE &&
            !state.isPaused &&
            (settings.cameraLens == CameraLensOption.BACK || !state.motion.isBodyFramed)
        ) {
            TvRearCameraSkeletonOverlay(
                pose = state.motion.pose,
                isFramed = state.motion.isBodyFramed,
                isRearCamera = settings.cameraLens == CameraLensOption.BACK,
                hint = state.motion.framingHint,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
            )
        }

        if (state.isPaused) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ArcadeNavy,
                    border = BorderStroke(2.dp, ArcadeGold)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 18.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = null,
                            tint = ArcadeGold,
                            modifier = Modifier.size(32.dp)
                        )
                        Column {
                            Text(
                                text = "GAME PAUSED",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Resume or adjust settings on your phone ($displayName)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvReadyCheckBroadcastBanner(
    player: PlayerMatchState,
    countdownSec: Int,
    isCountdownActive: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ArcadeNavy.copy(alpha = 0.94f),
        border = BorderStroke(2.dp, ArcadeMint),
        shadowElevation = 10.dp,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp)
        ) {
            StylizedBowlerAvatar(
                loadout = player.loadout,
                size = 54.dp,
                ringColor = player.ballTheme.primaryColor
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "STEP UP, ${player.name.uppercase()}!",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeMint,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (isCountdownActive) {
                        "Get into position in front of your phone camera..."
                    } else {
                        "Confirm camera framing or tap Start on your phone"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
            if (isCountdownActive && countdownSec > 0) {
                Surface(
                    shape = CircleShape,
                    color = ArcadeGold,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$countdownSec",
                            style = MaterialTheme.typography.titleLarge,
                            color = ArcadeNavy,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvMultiplayerBroadcastStrip(
    players: List<PlayerMatchState>,
    activeIndex: Int
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        players.forEachIndexed { idx, p ->
            val isActive = idx == activeIndex && !p.isEliminated
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = when {
                    p.isEliminated -> ArcadeNavy.copy(alpha = 0.50f)
                    isActive -> p.ballTheme.primaryColor
                    else -> ArcadeNavy.copy(alpha = 0.86f)
                },
                border = BorderStroke(
                    1.5.dp,
                    if (isActive) Color.White else Color.White.copy(alpha = 0.18f)
                ),
                modifier = Modifier.alpha(if (p.isEliminated) 0.6f else 1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    StylizedBowlerAvatar(
                        loadout = p.loadout,
                        size = 28.dp,
                        ringColor = if (isActive) Color.White else p.ballTheme.primaryColor
                    )
                    Text(
                        text = p.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = p.totalScore.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isActive) Color.White else ArcadeGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun TvLobbyStandbyContent(
    displayName: String,
    savedProfiles: List<BowlerProfileEntity>,
    careerStats: CareerStatsSummary,
    settings: AppSettings,
    lobbyState: TvLobbyUiState,
    dashboardState: DashboardTvState = DashboardTvState()
) {
    Box(modifier = Modifier.fillMaxSize()) {
        DashboardAtmosphericBackground(
            theme = dashboardState.backgroundTheme,
            isMotionCameraActive = false
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 36.dp, vertical = 28.dp)
        ) {
            // Top Brand, Motion Status & Sort Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ArcadeMint.copy(alpha = 0.20f),
                        border = BorderStroke(1.5.dp, ArcadeMint)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tv,
                                contentDescription = null,
                                tint = ArcadeMint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "TV HUB ACTIVE â€¢ $displayName",
                                style = MaterialTheme.typography.labelMedium,
                                color = ArcadeMint,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Text(
                        text = "STRIKEMOTION GAME HUB",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvStatCard(label = "BEST BOWLING", value = careerStats.highScore.toString(), accent = ArcadeGold)
                    TvStatCard(label = "TOTAL MATCHES", value = careerStats.totalMatches.toString(), accent = ArcadeAqua)
                    TvStatCard(label = "CAREER STRIKES", value = careerStats.totalStrikes.toString(), accent = ArcadeCoral)
                }
            }

            // Center Live Game Dashboard Showcase (synced with phone sort & hover selection)
            if (dashboardState.items.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (lobbyState.isOnSetupScreen) {
                                "CHECK-IN LOBBY: ${lobbyState.setupGameTitle.uppercase()} â€¢ Raise Both Hands to Check In!"
                            } else {
                                "CHOOSE A GAME â€¢ SORTED BY ${dashboardState.sortMode.label.uppercase()}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcadeGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (dashboardState.motionNavEnabled) {
                                "MOTION POINTER ON â€¢ ${dashboardState.motionHint}"
                            } else {
                                "Pick on phone or enable Motion TV Nav"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (dashboardState.motionNavEnabled) ArcadeMint else Color.White.copy(alpha = 0.78f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        dashboardState.items.take(6).forEach { item ->
                            val isHovered = dashboardState.hoveredGameId == item.entry.id
                            GameGridTileCard(
                                item = item,
                                isHovered = isHovered,
                                dwellProgress = if (isHovered) dashboardState.dwellProgress else 0f,
                                onClick = {},
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Bottom Saved Bowlers + Prompt (or Hands-Free Check-in Bar)
            if (lobbyState.isOnSetupScreen) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ArcadeNavy.copy(alpha = 0.92f),
                    border = BorderStroke(1.5.dp, ArcadeGold.copy(alpha = 0.7f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp)
                    ) {
                        TvGesturePill(
                            label = "Both Hands: Check In (${lobbyState.checkedInPlayers.size}/${lobbyState.maxPlayers})",
                            progress = lobbyState.checkInProgress,
                            accent = ArcadeGold
                        )
                        TvGesturePill(
                            label = if (lobbyState.checkedInPlayers.isEmpty()) "Left Hand: Skip & Start" else "Left Hand: Undo Last",
                            progress = lobbyState.skipOrUndoProgress,
                            accent = ArcadeAqua
                        )
                        if (lobbyState.checkedInPlayers.isNotEmpty()) {
                            TvGesturePill(
                                label = "Right Hand: START MATCH",
                                progress = lobbyState.launchProgress,
                                accent = ArcadeMint
                            )
                        }
                        TvGesturePill(
                            label = "T-Pose: BACK HOME",
                            progress = lobbyState.backHomeProgress,
                            accent = ArcadeCoral
                        )
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (savedProfiles.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            savedProfiles.take(5).forEach { profile ->
                                val ballTheme = BallTheme.entries.firstOrNull { it.name == profile.ballThemeName }
                                    ?: BallTheme.CORAL_SWIRL
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ArcadeNavy.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, ballTheme.primaryColor.copy(alpha = 0.7f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        StylizedBowlerAvatar(
                                            loadout = profile.toLoadout(),
                                            size = 32.dp,
                                            ringColor = ballTheme.primaryColor
                                        )
                                        Column {
                                            Text(
                                                text = profile.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = if (profile.matchesPlayed > 0) "Best ${profile.highScore}" else "Ready",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ArcadeGold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ArcadeNavy.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SportsScore,
                                contentDescription = null,
                                tint = ArcadeGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Aim your hand at any game & hold 1s to launch",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }
        }

        if (dashboardState.motionNavEnabled) {
            MotionAirCursorOverlay(
                cursorX = dashboardState.cursorX,
                cursorY = dashboardState.cursorY,
                isHandTracked = dashboardState.isHandTracked,
                isHoveringTarget = dashboardState.hoveredGameId != null,
                dwellProgress = dashboardState.dwellProgress,
                bothHandsOverheadProgress = 0f
            )
        }
        if (settings.handsFreeMode) {
            TvRearCameraSkeletonOverlay(
                pose = lobbyState.pose,
                isFramed = lobbyState.isFramed,
                isRearCamera = settings.cameraLens == CameraLensOption.BACK,
                hint = if (lobbyState.isFramed) "Ready for gestures!" else "Step into camera view",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 68.dp, end = 6.dp)
            )
        }
    }
}

@Composable
private fun TvGesturePill(
    label: String,
    progress: Float,
    accent: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.widthIn(min = 170.dp, max = 280.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = accent,
            trackColor = Color.White.copy(alpha = 0.16f),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun TvStatCard(
    label: String,
    value: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ArcadeNavy.copy(alpha = 0.90f),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
        modifier = Modifier.width(190.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge,
                color = accent,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.75f),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TvBroadcastCourtContent(
    state: CourtUiState,
    settings: AppSettings,
    displayName: String
) {
    val isTennis = state.config.sport == CourtSport.TENNIS
    val isLocalPvp = state.config.playMode.isLocalPvp
    val isCoop = state.config.playMode == com.kodersoft.games.court.CourtPlayMode.DOUBLES_COOP
    val p1Name = state.config.player1Name.ifBlank { "Player 1" }
    val p2Name = state.config.player2Name.ifBlank { "Player 2" }

    val leftLabel = when {
        isLocalPvp -> p1Name.uppercase()
        isCoop -> "${p1Name.uppercase()} & ${p2Name.uppercase()}"
        else -> p1Name.uppercase()
    }
    val rightLabel = if (isLocalPvp) p2Name.uppercase() else "CPU"

    Box(modifier = Modifier.fillMaxSize()) {
        if (isLocalPvp) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left Screen: Player 1 (near baseline looking forward)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    CourtArenaCanvas(
                        state = state,
                        perspective = CourtCameraPerspective.NEAR_PLAYER,
                        modifier = Modifier.fillMaxSize()
                    )
                    TvSplitPlayerBadge(
                        slotLabel = "P1",
                        playerName = p1Name,
                        accentColor = ArcadeAqua,
                        isServing = state.score.servingTeam == CourtTeam.PLAYER,
                        canHitNow = state.motion.canHitNow,
                        isSmashReady = state.motion.isSmashWindowOpen,
                        timingRating = state.motion.lastTimingRating?.label,
                        timingColor = state.motion.lastTimingRating?.color ?: ArcadeMint,
                        isBodyFramed = state.motion.isBodyFramed || state.motion.isTouchFallback,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(20.dp)
                    )
                }

                // Crisp Split-Screen Center Divider
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(ArcadeAqua, ArcadeGold, ArcadeCoral)
                            )
                        )
                )

                // Right Screen: Player 2 (mirrored behind P2's baseline looking forward)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    CourtArenaCanvas(
                        state = state,
                        perspective = CourtCameraPerspective.FAR_PLAYER,
                        modifier = Modifier.fillMaxSize()
                    )
                    TvSplitPlayerBadge(
                        slotLabel = "P2",
                        playerName = p2Name,
                        accentColor = ArcadeCoral,
                        isServing = state.score.servingTeam == CourtTeam.OPPONENT,
                        canHitNow = state.motion.p2CanHitNow,
                        isSmashReady = state.motion.p2SmashWindowOpen,
                        timingRating = state.motion.p2LastTimingRating?.label,
                        timingColor = state.motion.p2LastTimingRating?.color ?: ArcadeGold,
                        isBodyFramed = state.motion.p2BodyFramed || state.motion.isTouchFallback,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(20.dp)
                    )
                }
            }
        } else {
            CourtArenaCanvas(
                state = state,
                perspective = CourtCameraPerspective.NEAR_PLAYER,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top Broadcast Scoreboard Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 18.dp)
                .align(Alignment.TopCenter)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ArcadeNavy.copy(alpha = 0.92f),
                border = BorderStroke(2.dp, if (isLocalPvp) ArcadeGold else ArcadeAqua)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = buildString {
                            append(state.config.sport.label.uppercase())
                            if (isLocalPvp) append(" â€¢ SPLIT PVP")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isLocalPvp) ArcadeGold else ArcadeAqua,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isTennis) {
                            "$leftLabel ${state.score.playerGames} (${state.score.playerDisplayPoint})  â€”  ${state.score.opponentGames} (${state.score.opponentDisplayPoint}) $rightLabel"
                        } else {
                            "$leftLabel ${state.score.playerDisplayPoint}  â€”  ${state.score.opponentDisplayPoint} $rightLabel"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ArcadeNavy.copy(alpha = 0.85f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = ArcadeMint, modifier = Modifier.size(18.dp))
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }

        if (state.config.playMode.isTwoPlayer &&
            !state.motion.isTouchFallback &&
            (!state.motion.isBodyFramed || !state.motion.p2BodyFramed) &&
            state.phase != CourtMatchPhase.MATCH_COMPLETE
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ArcadeNavy.copy(alpha = 0.88f),
                border = BorderStroke(1.5.dp, ArcadeGold),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 22.dp)
            ) {
                Text(
                    text = "Stand side-by-side in front of camera: $p1Name (Left) â€¢ $p2Name (Right)",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArcadeGold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        state.callout?.let { callout ->
            if (state.phase != CourtMatchPhase.MATCH_COMPLETE) {
                Box(modifier = Modifier.align(Alignment.Center)) {
                    CelebrationOverlay(callout = callout)
                }
            }
        }

        if (!state.motion.isTouchFallback &&
            state.phase != CourtMatchPhase.MATCH_COMPLETE &&
            !state.isPaused &&
            (settings.cameraLens == CameraLensOption.BACK || !state.motion.isBodyFramed)
        ) {
            TvRearCameraSkeletonOverlay(
                pose = state.motion.pose,
                isFramed = state.motion.isBodyFramed,
                isRearCamera = settings.cameraLens == CameraLensOption.BACK,
                hint = state.motion.framingHint,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
            )
        }

        if (state.phase == CourtMatchPhase.MATCH_COMPLETE) {
            CourtMatchCompleteOverlay(
                state = state,
                handsFreeEnabled = settings.handsFreeMode && !state.motion.isTouchFallback,
                isDisplayOnly = true
            )
        }

        if (state.isPaused) {
            TvGamePausedOverlay(displayName = displayName)
        }
    }
}

@Composable
private fun TvSplitPlayerBadge(
    slotLabel: String,
    playerName: String,
    accentColor: Color,
    isServing: Boolean,
    canHitNow: Boolean,
    isSmashReady: Boolean,
    timingRating: String?,
    timingColor: Color,
    isBodyFramed: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ArcadeNavy.copy(alpha = 0.90f),
        border = BorderStroke(
            width = if (isSmashReady || canHitNow) 2.5.dp else 1.5.dp,
            color = when {
                isSmashReady -> ArcadeCoral
                canHitNow -> ArcadeMint
                else -> accentColor
            }
        ),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            Surface(shape = CircleShape, color = accentColor, modifier = Modifier.size(30.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = slotLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcadeNavy,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Column {
                Text(
                    text = playerName.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val statusText = when {
                    !isBodyFramed -> "Step into $slotLabel zone"
                    isSmashReady -> "SMASH WINDOW!"
                    canHitNow -> "SWING NOW!"
                    isServing -> "SERVING"
                    else -> "Ready"
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        !isBodyFramed -> ArcadeGold
                        isSmashReady -> ArcadeCoral
                        canHitNow -> ArcadeMint
                        else -> Color.White.copy(alpha = 0.78f)
                    },
                    fontWeight = FontWeight.Bold
                )
            }
            if (timingRating != null) {
                Surface(shape = RoundedCornerShape(8.dp), color = timingColor) {
                    Text(
                        text = timingRating,
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcadeNavy,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TvBroadcastSoccerContent(
    state: SoccerUiState,
    settings: AppSettings,
    kickerLoadout: BowlerLoadout,
    displayName: String
) {
    Box(modifier = Modifier.fillMaxSize()) {
        SoccerArenaCanvas(
            state = state,
            kickerLoadout = kickerLoadout,
            modifier = Modifier.fillMaxSize()
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 20.dp)
                .align(Alignment.TopCenter)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ArcadeNavy.copy(alpha = 0.90f),
                border = BorderStroke(2.dp, if (state.isGoldenBallRound) ArcadeGold else ArcadeAqua)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    val roundText = when {
                        state.isSuddenDeath -> "SUDDEN DEATH"
                        state.isGoldenBallRound -> "GOLDEN BALL x2"
                        else -> "KICK ${state.currentRound}/${state.totalRounds}"
                    }
                    Text(
                        text = roundText,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (state.isGoldenBallRound) ArcadeGold else ArcadeAqua,
                        fontWeight = FontWeight.ExtraBold
                    )
                    val scoreText = if (state.config.playMode.isTwoPlayer) {
                        "${state.config.player1Name} ${state.player1Points}  â€”  ${state.player2Points} ${state.config.player2Name}"
                    } else {
                        "${state.config.player1Name}: ${state.player1Points} PTS (${state.player1Goals}G)"
                    }
                    Text(
                        text = scoreText,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ArcadeNavy.copy(alpha = 0.85f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = ArcadeMint, modifier = Modifier.size(18.dp))
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }
        state.callout?.let { callout ->
            if (state.phase != SoccerMatchPhase.MATCH_COMPLETE) {
                Box(modifier = Modifier.align(Alignment.Center)) {
                    CelebrationOverlay(callout = callout, bowlerLoadout = kickerLoadout)
                }
            }
        }

        if (!state.motion.isTouchFallback &&
            state.phase != SoccerMatchPhase.MATCH_COMPLETE &&
            !state.isPaused &&
            (settings.cameraLens == CameraLensOption.BACK || !state.motion.isBodyFramed)
        ) {
            TvRearCameraSkeletonOverlay(
                pose = state.motion.pose,
                isFramed = state.motion.isBodyFramed,
                isRearCamera = settings.cameraLens == CameraLensOption.BACK,
                hint = state.motion.framingHint,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
            )
        }

        if (state.phase == SoccerMatchPhase.MATCH_COMPLETE) {
            SoccerMatchCompleteOverlay(
                state = state,
                handsFreeEnabled = settings.handsFreeMode && !state.motion.isTouchFallback,
                isDisplayOnly = true
            )
        }

        if (state.isPaused) {
            TvGamePausedOverlay(displayName = displayName)
        }
    }
}

@Composable
private fun TvGamePausedOverlay(displayName: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ArcadeNavy,
            border = BorderStroke(2.dp, ArcadeGold)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 18.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Pause,
                    contentDescription = null,
                    tint = ArcadeGold,
                    modifier = Modifier.size(32.dp)
                )
                Column {
                    Text(
                        text = "GAME PAUSED",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Resume or adjust settings on your phone ($displayName)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }
        }
    }
}

/**
 * Compact live skeleton & framing indicator rendered on the TV so players using the phone's
 * REAR camera can see their body framing and hand positions without looking at the phone screen.
 */
@Composable
private fun TvRearCameraSkeletonOverlay(
    pose: PoseSnapshot?,
    isFramed: Boolean,
    isRearCamera: Boolean,
    hint: String,
    modifier: Modifier = Modifier
) {
    val accent = if (isFramed && pose != null) ArcadeMint else ArcadeGold
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ArcadeNavy.copy(alpha = 0.88f),
        border = BorderStroke(1.5.dp, accent),
        shadowElevation = 8.dp,
        modifier = modifier.width(156.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(8.dp)
        ) {
            Text(
                text = if (isRearCamera) "REAR CAM VIEW" else "CAMERA FRAMING",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.ExtraBold
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF070E1F))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val p = pose ?: return@Canvas
                    fun pt(j: com.kodersoft.core.model.JointPoint?): Offset? {
                        if (j == null || j.confidence < 0.25f) return null
                        return Offset(j.x.coerceIn(0f, 1f) * size.width, j.y.coerceIn(0f, 1f) * size.height)
                    }
                    fun bone(a: com.kodersoft.core.model.JointPoint?, b: com.kodersoft.core.model.JointPoint?, color: Color) {
                        val pa = pt(a) ?: return
                        val pb = pt(b) ?: return
                        drawLine(color = color, start = pa, end = pb, strokeWidth = 4f, cap = StrokeCap.Round)
                    }
                    bone(p.leftShoulder, p.rightShoulder, ArcadeAqua)
                    bone(p.leftShoulder, p.leftElbow, ArcadeAqua)
                    bone(p.leftElbow, p.leftWrist, ArcadeMint)
                    bone(p.rightShoulder, p.rightElbow, ArcadeAqua)
                    bone(p.rightElbow, p.rightWrist, ArcadeMint)
                    bone(p.leftShoulder, p.leftHip, ArcadeAqua)
                    bone(p.rightShoulder, p.rightHip, ArcadeAqua)
                    bone(p.leftHip, p.rightHip, ArcadeAqua)
                    bone(p.leftHip, p.leftKnee, ArcadeGold)
                    bone(p.leftKnee, p.leftAnkle, ArcadeGold)
                    bone(p.rightHip, p.rightKnee, ArcadeGold)
                    bone(p.rightKnee, p.rightAnkle, ArcadeGold)
                    pt(p.nose)?.let { drawCircle(color = Color.White, radius = 6f, center = it) }
                    pt(p.leftWrist)?.let { drawCircle(color = ArcadeMint, radius = 5f, center = it) }
                    pt(p.rightWrist)?.let { drawCircle(color = ArcadeMint, radius = 5f, center = it) }
                }
            }
            Text(
                text = if (isFramed && pose != null) "FRAMED âœ“" else hint,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TvBroadcastAirSlashContent(
    state: AirSlashUiState,
    displayName: String
) {
    Box(modifier = Modifier.fillMaxSize()) {
        AirSlashArenaCanvas(
            setup = state.setup,
            songTimeSec = state.songTimeSec,
            p1 = state.p1,
            p2 = state.p2,
            modifier = Modifier.fillMaxSize()
        )
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ArcadeNavy.copy(alpha = 0.85f),
                border = BorderStroke(1.5.dp, ArcadeAqua)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text("AIRSLASH â€¢ $displayName", color = ArcadeGold, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                    Text("${state.p1.playerName}: ${state.p1.score} (${state.p1.combo}x)", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            state.p2?.let { p2 ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ArcadeNavy.copy(alpha = 0.85f),
                    border = BorderStroke(1.5.dp, ArcadeCoral)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Text("${p2.playerName}: ${p2.score} (${p2.combo}x)", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (state.matchPhase == AirSlashMatchPhase.CALIBRATING) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ArcadeNavy.copy(alpha = 0.92f),
                    border = BorderStroke(2.dp, ArcadeAqua)
                ) {
                    Text(
                        text = state.p1.calibration.hintText,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TvBroadcastBalloonContent(
    state: BalloonUiState,
    liveArFrame: ImageBitmap?,
    bowlerLoadout: BowlerLoadout,
    displayName: String
) {
    val isLiveAr = state.config.theme.isLiveCameraAr
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy)
    ) {
        if (isLiveAr && liveArFrame != null) {
            Image(
                bitmap = liveArFrame,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        BalloonArenaCanvas(
            state = state,
            modifier = Modifier.fillMaxSize()
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 20.dp)
                .align(Alignment.TopCenter)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ArcadeNavy.copy(alpha = 0.90f),
                border = BorderStroke(2.dp, if (state.isFeverActive) ArcadeGold else if (isLiveAr) ArcadeMint else ArcadeAqua)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    val modeText = when {
                        state.isFeverActive -> "RAINBOW FEVER x2"
                        isLiveAr -> "${state.config.playMode.label.uppercase()} â€¢ LIVE AR"
                        else -> state.config.playMode.label.uppercase()
                    }
                    Text(
                        text = modeText,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (state.isFeverActive) ArcadeGold else if (isLiveAr) ArcadeMint else ArcadeAqua,
                        fontWeight = FontWeight.ExtraBold
                    )
                    val scoreText = if (state.config.playMode.isTwoPlayerSplit && state.players.size >= 2) {
                        "${state.players[0].name} ${state.players[0].score}  â€”  ${state.players[1].score} ${state.players[1].name}"
                    } else {
                        "${state.activeRelayPlayer.name}: ${state.activeRelayPlayer.score} PTS (${state.activeRelayPlayer.poppedCount} Popped)"
                    }
                    Text(
                        text = scoreText,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ArcadeNavy.copy(alpha = 0.85f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = ArcadeMint, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (isLiveAr) "$displayName â€¢ AR" else displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }
        state.callout?.let { callout ->
            Box(modifier = Modifier.align(Alignment.Center)) {
                CelebrationOverlay(callout = callout, bowlerLoadout = bowlerLoadout)
            }
        }
    }
}

@Composable
private fun TvBroadcastJuglrContent(
    state: JuglrUiState,
    liveArFrame: ImageBitmap?,
    bowlerLoadout: BowlerLoadout,
    displayName: String
) {
    val isLiveAr = state.config.theme.isLiveCameraAr
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy)
    ) {
        if (isLiveAr && liveArFrame != null) {
            Image(
                bitmap = liveArFrame,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        JuglrArenaCanvas(
            state = state,
            modifier = Modifier.fillMaxSize()
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 20.dp)
                .align(Alignment.TopCenter)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ArcadeNavy.copy(alpha = 0.90f),
                border = BorderStroke(2.dp, if (state.activePowerUpSummary != null) ArcadeGold else if (isLiveAr) ArcadeMint else ArcadeAqua)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = if (isLiveAr) "JUGLR â€¢ LIVE AR" else "JUGLR â€¢ ${state.config.mode.label.uppercase()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isLiveAr) ArcadeMint else ArcadeAqua,
                        fontWeight = FontWeight.ExtraBold
                    )
                    val scoreText = when (state.config.mode) {
                        JuglrGameMode.VERSUS_2P -> {
                            val p1 = state.players.getOrNull(0)
                            val p2 = state.players.getOrNull(1)
                            "${p1?.name ?: "P1"} ${p1?.score ?: 0} (${p1?.lives ?: 0}â™¥)  â€”  (${p2?.lives ?: 0}â™¥) ${p2?.score ?: 0} ${p2?.name ?: "P2"}"
                        }
                        JuglrGameMode.COOP_2P -> {
                            "TEAM ${state.teamScore} PTS â€¢ ${state.teamLives}â™¥"
                        }
                        JuglrGameMode.TIME_ATTACK -> {
                            val secs = kotlin.math.ceil(state.timeRemainingSec).toInt().coerceAtLeast(0)
                            "${state.primaryPlayer.name}: ${state.primaryPlayer.score} PTS â€¢ ${secs}s"
                        }
                        JuglrGameMode.ENDLESS -> {
                            "${state.primaryPlayer.name}: ${state.primaryPlayer.score} PTS â€¢ ${state.primaryPlayer.lives}â™¥ â€¢ ${state.primaryPlayer.comboCount}x"
                        }
                    }
                    Text(
                        text = scoreText,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ArcadeNavy.copy(alpha = 0.85f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = ArcadeMint, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (isLiveAr) "$displayName â€¢ AR" else displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }
        state.callout?.let { callout ->
            Box(modifier = Modifier.align(Alignment.Center)) {
                CelebrationOverlay(callout = callout, bowlerLoadout = bowlerLoadout)
            }
        }
    }
}

@Composable
private fun TvBroadcastPaddleSmashContent(
    state: PaddleSmashUiState,
    liveArFrame: ImageBitmap?,
    displayName: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy)
    ) {
        PaddleSmashArenaCanvas(
            state = state,
            liveArFrame = liveArFrame,
            modifier = Modifier.fillMaxSize()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ArcadeNavy.copy(alpha = 0.85f)
            ) {
                Text(
                    text = "PADDLE SMASH • ${if (state.config.mode.isEndless) "WAVE ${state.waveNumber}" else "STAGE ${state.stageNumber}/30"} • SCORE ${state.score} • LIVES ${state.lives}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeAqua,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ArcadeNavy.copy(alpha = 0.85f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = ArcadeAqua, modifier = Modifier.size(18.dp))
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun TvBroadcastBladeOrchardContent(
    state: BladeOrchardUiState,
    liveArFrame: ImageBitmap?,
    displayName: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A100A))
    ) {
        BladeOrchardArenaCanvas(
            state = state,
            liveArFrame = liveArFrame,
            modifier = Modifier.fillMaxSize()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.72f)
            ) {
                val scoreText = if (state.setup.playerMode.isSplitScreen) {
                    "${state.setup.player1Name}: ${state.p1Score}  |  ${state.setup.player2Name}: ${state.p2Score}"
                } else {
                    "SCORE ${state.p1Score}"
                }
                val modeTail = if (state.setup.gameMode == BladeOrchardGameMode.CLASSIC) {
                    "MISSES ${state.p1Misses}/3"
                } else {
                    "TIME ${state.timeRemainingSec.toInt()}s"
                }
                Text(
                    text = "BLADE ORCHARD • ${state.setup.gameMode.label.uppercase()} • $scoreText • $modeTail",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeGold,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.72f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = ArcadeCoral, modifier = Modifier.size(18.dp))
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun TvBroadcastBonkBurrowContent(
    state: BonkBurrowUiState,
    liveArFrame: ImageBitmap?,
    displayName: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A3A1E))
    ) {
        BonkBurrowArenaCanvas(
            state = state,
            liveArFrame = liveArFrame,
            modifier = Modifier.fillMaxSize()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.72f)
            ) {
                val scoreText = if (state.setup.gameMode == BonkBurrowGameMode.COMPETITIVE_2P) {
                    "${state.setup.player1Name}: ${state.p1Score}  |  ${state.setup.player2Name}: ${state.p2Score}"
                } else {
                    "SCORE ${state.p1Score} • COMBO x${state.p1Combo}"
                }
                val modeTail = if (state.setup.gameMode.durationSec != null) {
                    "TIME ${state.timeRemainingSec.toInt()}s"
                } else {
                    "MISSES ${state.misses}/${state.maxMisses}"
                }
                Text(
                    text = "BONK BURROW • ${state.setup.gameMode.label.uppercase()} • $scoreText • $modeTail",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeGold,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.72f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = ArcadeGold, modifier = Modifier.size(18.dp))
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun TvBroadcastNetGuardianContent(
    state: NetGuardianUiState,
    liveArFrame: ImageBitmap?,
    displayName: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A192F))
    ) {
        NetGuardianArenaCanvas(
            state = state,
            liveArFrame = liveArFrame,
            modifier = Modifier.fillMaxSize()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.72f)) {
                val tail = if (state.setup.gameMode == NetGuardianGameMode.PENALTY_SHOOTOUT) {
                    "SHOT ${state.shotsFaced}/${state.totalShootoutShots}"
                } else {
                    "CONCEDED ${state.goalsConceded}/${state.maxConcededEndless}"
                }
                Text(
                    text = "NET GUARDIAN • SCORE ${state.score} • SAVES ${state.saves} • $tail",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeMint,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.72f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = ArcadeMint, modifier = Modifier.size(18.dp))
                    Text(text = displayName, style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun TvBroadcastBarnyardBlitzContent(
    state: BarnyardUiState,
    liveArFrame: ImageBitmap?,
    displayName: String
) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF3E2723))) {
        BarnyardBlitzArenaCanvas(state = state, liveArFrame = liveArFrame, modifier = Modifier.fillMaxSize())
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.72f)) {
                Text(
                    text = "BARNYARD BLITZ • ${state.currentMicroGame.title.uppercase()} • ${state.setup.player1Name} ${state.p1Wins} – ${state.p2Wins} ${state.setup.player2Name}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeGold,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.72f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = ArcadeGold, modifier = Modifier.size(18.dp))
                    Text(text = displayName, style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun TvBroadcastReflexLabContent(
    state: ReflexUiState,
    liveArFrame: ImageBitmap?,
    displayName: String
) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0F1E))) {
        ReflexLabArenaCanvas(state = state, liveArFrame = liveArFrame, modifier = Modifier.fillMaxSize())
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.72f)) {
                Text(
                    text = "REFLEX LAB • ${state.activeDrill.label.uppercase()} • SCORE ${state.score} • ${state.timeRemainingSec.toInt()}s",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeAqua,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.72f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = ArcadeAqua, modifier = Modifier.size(18.dp))
                    Text(text = displayName, style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun TvBroadcastQuiverQuestContent(
    state: QuiverUiState,
    liveArFrame: ImageBitmap?,
    displayName: String
) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF1B3A24))) {
        QuiverQuestArenaCanvas(state = state, liveArFrame = liveArFrame, modifier = Modifier.fillMaxSize())
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.72f)) {
                Text(
                    text = "QUIVER QUEST • SCORE ${state.p1Score} • HITS ${state.p1Hits} • ${state.timeRemainingSec.toInt()}s",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeMint,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.72f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = ArcadeMint, modifier = Modifier.size(18.dp))
                    Text(text = displayName, style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun TvBroadcastSketchInvadersContent(
    state: SketchUiState,
    liveArFrame: ImageBitmap?,
    displayName: String
) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFFDF8E7))) {
        SketchInvadersArenaCanvas(state = state, liveArFrame = liveArFrame, modifier = Modifier.fillMaxSize())
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.78f)) {
                Text(
                    text = "SKETCH INVADERS • WAVE ${state.wave} • SCORE ${state.score} • ♥ ${state.lives}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeGold,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.72f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = ArcadeCoral, modifier = Modifier.size(18.dp))
                    Text(text = displayName, style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun TvBroadcastMazeChomperContent(
    state: MazeUiState,
    displayName: String
) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF06091A))) {
        MazeChomperArenaCanvas(state = state, modifier = Modifier.fillMaxSize())
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.78f)) {
                val score = state.players.firstOrNull()?.score ?: 0
                Text(
                    text = "MAZE CHOMPER • LV ${state.level} • SCORE $score • ♥ ${state.lives}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeGold,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.72f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = ArcadeGold, modifier = Modifier.size(18.dp))
                    Text(text = displayName, style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun TvBroadcastClankBrawlersContent(
    state: ClankUiState,
    displayName: String
) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF1B1F2E))) {
        ClankBrawlersArenaCanvas(state = state, modifier = Modifier.fillMaxSize())
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.78f)) {
                Text(
                    text = "CLANK BRAWLERS • ${state.setup.player1Name} ${state.p1Wins} (${state.bot1.hp}%) – (${state.bot2.hp}%) ${state.p2Wins} ${state.setup.player2Name}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeAqua,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.72f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = ArcadeAqua, modifier = Modifier.size(18.dp))
                    Text(text = displayName, style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun TvBroadcastHoopStreakContent(
    state: HoopUiState,
    displayName: String
) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF1A1423))) {
        HoopStreakArenaCanvas(state = state, modifier = Modifier.fillMaxSize())
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.78f)) {
                Text(
                    text = "HOOP STREAK • SCORE ${state.p1Score} • STREAK ${state.streak}${if (state.isOnFire) " (ON FIRE 2X!)" else ""}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeGold,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.72f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = ArcadeCoral, modifier = Modifier.size(18.dp))
                    Text(text = displayName, style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun TvBroadcastSluggerDerbyContent(
    state: SluggerUiState,
    displayName: String
) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0D2818))) {
        SluggerDerbyArenaCanvas(state = state, modifier = Modifier.fillMaxSize())
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.78f)) {
                Text(
                    text = "SLUGGER DERBY • SCORE ${state.score} • HR ${state.homeRuns} • OUTS ${state.outs}/${state.maxOuts}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeGold,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.72f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = ArcadeMint, modifier = Modifier.size(18.dp))
                    Text(text = displayName, style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
    }
}

