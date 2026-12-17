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

@Composable
internal fun TvBroadcastArenaContent(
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
                        GameMode.PRACTICE -> "PRACTICE Ã¢â‚¬Â¢ ROLL #${state.practiceRollsCount + 1}"
                        GameMode.KNOCKOUT -> "KNOCKOUT R${state.knockoutRound} Ã¢â‚¬Â¢ F${state.currentFrameIndex + 1}"
                        else -> buildString {
                            append("FRAME ${state.currentFrameIndex + 1}/${activePlayer.frames.size} Ã¢â‚¬Â¢ BALL ${state.ballInFrame}")
                            state.activeSpecialLane?.id?.let { append(" Ã¢â‚¬Â¢ $it") }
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
                                    "Camera sees $it Ã¢â‚¬â€ step aside or tap Re-Scan on phone"
                                } ?: "Different bowler detected Ã¢â‚¬â€ waiting for ${activePlayer.name}",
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
                                text = "OBSTACLE PREVIEW Ã¢â‚¬Â¢ ${state.activeSpecialLane?.name ?: "Special Lane"}",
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
internal fun TvReadyCheckBroadcastBanner(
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
internal fun TvMultiplayerBroadcastStrip(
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

