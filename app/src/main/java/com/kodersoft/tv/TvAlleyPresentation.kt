package com.kodersoft.tv

import android.app.Presentation
import android.content.Context
import android.os.Bundle
import android.view.Display
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.StrokeCap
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
import com.kodersoft.data.BowlerProfileEntity
import com.kodersoft.data.CareerStatsSummary
import com.kodersoft.model.AirSlashMatchPhase
import com.kodersoft.model.AirSlashUiState
import com.kodersoft.model.AppSettings
import com.kodersoft.model.BallTheme
import com.kodersoft.model.BowlerLoadout
import com.kodersoft.model.BowlingUiState
import com.kodersoft.model.CameraLensOption
import com.kodersoft.model.CourtCameraPerspective
import com.kodersoft.model.CourtMatchPhase
import com.kodersoft.model.CourtSport
import com.kodersoft.model.CourtTeam
import com.kodersoft.model.CourtUiState
import com.kodersoft.model.GameMode
import com.kodersoft.model.Handedness
import com.kodersoft.model.JuglrMatchPhase
import com.kodersoft.model.JuglrUiState
import com.kodersoft.model.MatchPhase
import com.kodersoft.model.PlayerIdentityStatus
import com.kodersoft.model.PlayerMatchState
import com.kodersoft.model.PoseSnapshot
import com.kodersoft.model.SoccerMatchPhase
import com.kodersoft.model.SoccerUiState
import com.kodersoft.model.ThemeMode
import com.kodersoft.model.TrajectoryPreviewMode
import com.kodersoft.ui.components.ArcadeScoreboardStrip
import com.kodersoft.ui.components.BowlingAlleyCanvas
import com.kodersoft.ui.components.AirSlashArenaCanvas
import com.kodersoft.ui.components.CourtArenaCanvas
import com.kodersoft.ui.components.JuglrArenaCanvas
import com.kodersoft.ui.components.PinDeckRadarOverlay
import com.kodersoft.ui.components.SoccerArenaCanvas
import com.kodersoft.ui.components.StylizedBowlerAvatar
import com.kodersoft.ui.screens.CelebrationOverlay
import com.kodersoft.ui.screens.CourtMatchCompleteOverlay
import com.kodersoft.ui.screens.HandsFreePostGamePrompt
import com.kodersoft.ui.screens.MatchCompleteOverlay
import com.kodersoft.ui.screens.OverheadHoldBadge
import com.kodersoft.ui.screens.SoccerMatchCompleteOverlay
import com.kodersoft.ui.screens.TurnTransitionOverlay
import com.kodersoft.ui.theme.AlleyWallDark
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.ArcadeMint
import com.kodersoft.ui.theme.ArcadeNavy
import com.kodersoft.ui.theme.StrikeMotionTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

import com.kodersoft.motion.LobbyCheckedInPlayer

enum class TvLobbyGame(val title: String, val subtitle: String, val accent: Color) {
    BOWLING("Motion Bowling", "10-Frame, Spare & Knockout", ArcadeCoral),
    COURT("Court Rally", "Tennis, Badminton & Pickleball", ArcadeAqua),
    SOCCER("Penalty Kick", "Shootout & Golden Ball", ArcadeMint),
    JUGLR("AR Juglr", "Full-Body Reflex Juggling", ArcadeGold),
    AIRSLASH("AirSlash", "3D Slash & 2D Catch Rhythm", ArcadeCoral)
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
    private val juglrStateFlow: StateFlow<JuglrUiState> = MutableStateFlow(JuglrUiState()),
    private val isInJuglrArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
    private val airSlashStateFlow: StateFlow<AirSlashUiState> = MutableStateFlow(AirSlashUiState()),
    private val isInAirSlashArenaFlow: StateFlow<Boolean> = MutableStateFlow(false),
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
                val isInJuglrArena by isInJuglrArenaFlow.collectAsStateWithLifecycle()
                val isInAirSlashArena by isInAirSlashArenaFlow.collectAsStateWithLifecycle()
                val gameState by gameStateFlow.collectAsStateWithLifecycle()
                val courtState by courtStateFlow.collectAsStateWithLifecycle()
                val soccerState by soccerStateFlow.collectAsStateWithLifecycle()
                val juglrState by juglrStateFlow.collectAsStateWithLifecycle()
                val airSlashState by airSlashStateFlow.collectAsStateWithLifecycle()
                val tvLobbyState by tvLobbyStateFlow.collectAsStateWithLifecycle()
                val kickerLoadout by kickerLoadoutFlow.collectAsStateWithLifecycle()
                val obstaclePhase by obstacleAnimPhaseFlow.collectAsStateWithLifecycle()
                val savedProfiles by savedProfilesFlow.collectAsStateWithLifecycle()
                val careerStats by careerStatsFlow.collectAsStateWithLifecycle()

                val useDarkTheme = when (settings.themeMode) {
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }

                StrikeMotionTheme(darkTheme = useDarkTheme) {
                    when {
                        isInAirSlashArena -> {
                            TvBroadcastAirSlashContent(
                                state = airSlashState,
                                displayName = display.name ?: "External TV"
                            )
                        }
                        isInJuglrArena -> {
                            TvBroadcastJuglrContent(
                                state = juglrState,
                                settings = settings,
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
                                lobbyState = tvLobbyState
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
                        GameMode.PRACTICE -> "PRACTICE • ROLL #${state.practiceRollsCount + 1}"
                        GameMode.KNOCKOUT -> "KNOCKOUT R${state.knockoutRound} • F${state.currentFrameIndex + 1}"
                        else -> buildString {
                            append("FRAME ${state.currentFrameIndex + 1}/${activePlayer.frames.size} • BALL ${state.ballInFrame}")
                            state.activeSpecialLane?.id?.let { append(" • $it") }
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
                                    "Camera sees $it — step aside or tap Re-Scan on phone"
                                } ?: "Different bowler detected — waiting for ${activePlayer.name}",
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
                                text = "OBSTACLE PREVIEW • ${state.activeSpecialLane?.name ?: "Special Lane"}",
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
    lobbyState: TvLobbyUiState
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A1429), Color(0xFF15264A), Color(0xFF0A1324))
                )
            )
            .padding(28.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Brand & Connection Status
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ArcadeMint.copy(alpha = 0.18f),
                    border = BorderStroke(1.5.dp, ArcadeMint)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tv,
                            contentDescription = null,
                            tint = ArcadeMint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "TV HANDS-FREE MODE • $displayName • ${settings.cameraLens.label.uppercase()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcadeMint,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Text(
                    text = "STRIKEMOTION",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (lobbyState.isOnSetupScreen) {
                        "CHECK-IN LOBBY: ${lobbyState.setupGameTitle.uppercase()} • Raise Both Hands to Check In!"
                    } else {
                        "Pick a Game Hands-Free on TV — No Need to Touch Your Phone"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeAqua,
                    textAlign = TextAlign.Center
                )
                if (lobbyState.isOnSetupScreen) {
                    if (lobbyState.checkedInPlayers.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            lobbyState.checkedInPlayers.forEach { player ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ArcadeMint.copy(alpha = 0.22f),
                                    border = BorderStroke(1.5.dp, ArcadeMint)
                                ) {
                                    Text(
                                        text = "${player.slotNumber}. ${player.name}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                    lobbyState.checkInBanner?.let { banner ->
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcadeGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Center: 4 Hands-Free Game Launcher Cards + Career Stats
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(0.92f)
                ) {
                    TvLobbyGame.entries.forEach { game ->
                        val isSelected = lobbyState.selectedGame == game
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) game.accent.copy(alpha = 0.24f) else ArcadeNavy.copy(alpha = 0.85f),
                            border = BorderStroke(
                                width = if (isSelected) 3.dp else 1.5.dp,
                                color = if (isSelected) ArcadeGold else game.accent.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp)
                            ) {
                                Text(
                                    text = if (isSelected) "SELECTED" else "ARCADE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) ArcadeGold else game.accent,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = game.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = game.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvStatCard(label = "HOUSE HIGH SCORE", value = careerStats.highScore.toString(), accent = ArcadeGold)
                    TvStatCard(label = "MATCHES BOWLED", value = careerStats.totalMatches.toString(), accent = ArcadeAqua)
                    TvStatCard(label = "CAREER STRIKES", value = careerStats.totalStrikes.toString(), accent = ArcadeCoral)
                }

                if (savedProfiles.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        savedProfiles.take(6).forEach { profile ->
                            val ballTheme = BallTheme.entries.firstOrNull { it.name == profile.ballThemeName }
                                ?: BallTheme.CORAL_SWIRL
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ArcadeNavy.copy(alpha = 0.85f),
                                border = BorderStroke(1.5.dp, ballTheme.primaryColor.copy(alpha = 0.7f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    StylizedBowlerAvatar(
                                        loadout = profile.toLoadout(),
                                        size = 34.dp,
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
                                            text = if (profile.matchesPlayed > 0) "Best ${profile.highScore}" else "P${profile.slotIndex}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ArcadeGold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Hands-Free Gesture Bar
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
                    if (lobbyState.isOnSetupScreen) {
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
                    } else {
                        TvGesturePill(
                            label = "Left Hand: Prev Game",
                            progress = lobbyState.prevGameProgress,
                            accent = ArcadeAqua
                        )
                        TvGesturePill(
                            label = "Both Hands (1.2s): OPEN ${lobbyState.selectedGame.title.uppercase()}",
                            progress = lobbyState.launchProgress,
                            accent = ArcadeGold
                        )
                        TvGesturePill(
                            label = "Right Hand: Next Game",
                            progress = lobbyState.nextGameProgress,
                            accent = ArcadeAqua
                        )
                    }
                }
            }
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
    val isCoop = state.config.playMode == com.kodersoft.model.CourtPlayMode.DOUBLES_COOP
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
                            if (isLocalPvp) append(" • SPLIT PVP")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isLocalPvp) ArcadeGold else ArcadeAqua,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isTennis) {
                            "$leftLabel ${state.score.playerGames} (${state.score.playerDisplayPoint})  —  ${state.score.opponentGames} (${state.score.opponentDisplayPoint}) $rightLabel"
                        } else {
                            "$leftLabel ${state.score.playerDisplayPoint}  —  ${state.score.opponentDisplayPoint} $rightLabel"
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
                    text = "Stand side-by-side in front of camera: $p1Name (Left) • $p2Name (Right)",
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
                        "${state.config.player1Name} ${state.player1Points}  —  ${state.player2Points} ${state.config.player2Name}"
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
private fun TvBroadcastJuglrContent(
    state: JuglrUiState,
    settings: AppSettings,
    displayName: String
) {
    Box(modifier = Modifier.fillMaxSize()) {
        JuglrArenaCanvas(
            theme = state.setup.arenaTheme,
            objects = state.objects,
            colliders = state.colliders,
            particles = state.particles,
            floatingTexts = state.floatingTexts,
            showColliders = state.setup.showSkeletonOverlay,
            onTouchBump = { _, _ -> },
            onAspectRatioChanged = {},
            modifier = Modifier.fillMaxSize()
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 18.dp)
                .align(Alignment.TopCenter)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ArcadeNavy.copy(alpha = 0.90f),
                border = BorderStroke(2.dp, ArcadeGold)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "AR JUGLR",
                        style = MaterialTheme.typography.titleMedium,
                        color = ArcadeGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "SCORE ${state.score}  •  COMBO ${state.combo}x  •  LIVES ${state.lives}/${state.maxLives}",
                        style = MaterialTheme.typography.titleMedium,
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

        if (state.matchPhase == JuglrMatchPhase.CALIBRATING) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ArcadeNavy.copy(alpha = 0.92f),
                border = BorderStroke(2.dp, ArcadeAqua),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 28.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = state.calibrationHint,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    LinearProgressIndicator(
                        progress = { state.calibrationProgress.coerceIn(0f, 1f) },
                        color = ArcadeMint,
                        trackColor = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier
                            .width(260.dp)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }

        if (state.matchPhase == JuglrMatchPhase.PLAYING &&
            settings.cameraLens == CameraLensOption.BACK
        ) {
            TvRearCameraSkeletonOverlay(
                pose = state.poseSnapshot,
                isFramed = state.poseSnapshot != null,
                isRearCamera = true,
                hint = if (state.poseSnapshot != null) "Rear Cam Tracking" else "Step into view",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
            )
        }

        if (state.matchPhase == JuglrMatchPhase.PAUSED || state.matchPhase == JuglrMatchPhase.GAME_OVER) {
            val isGameOver = state.matchPhase == JuglrMatchPhase.GAME_OVER
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(ArcadeNavy.copy(alpha = 0.80f))
                    .padding(24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(3.dp, if (isGameOver) ArcadeCoral else ArcadeGold),
                    modifier = Modifier.widthIn(max = 480.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(28.dp)
                    ) {
                        Text(
                            text = if (isGameOver) "GAME OVER" else "GAME PAUSED",
                            style = MaterialTheme.typography.headlineLarge,
                            color = if (isGameOver) ArcadeCoral else ArcadeGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Score: ${state.score}  •  Best: ${state.bestScore}  •  Max Combo: ${state.maxCombo}x",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        if (isGameOver) {
                            HandsFreePostGamePrompt(
                                overheadProgress = state.overheadRematchProgress,
                                exitHomeProgress = state.exitHomeHoldProgress
                            )
                        } else {
                            OverheadHoldBadge(
                                progress = state.exitHomeHoldProgress,
                                label = "Hold arms wide (T-Pose) to Exit Home"
                            )
                        }
                    }
                }
            }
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
                    fun pt(j: com.kodersoft.model.JointPoint?): Offset? {
                        if (j == null || j.confidence < 0.25f) return null
                        return Offset(j.x.coerceIn(0f, 1f) * size.width, j.y.coerceIn(0f, 1f) * size.height)
                    }
                    fun bone(a: com.kodersoft.model.JointPoint?, b: com.kodersoft.model.JointPoint?, color: Color) {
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
                text = if (isFramed && pose != null) "FRAMED ✓" else hint,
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
                    Text("AIRSLASH • $displayName", color = ArcadeGold, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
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

