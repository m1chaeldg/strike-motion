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
internal fun TvBroadcastCourtContent(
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
                            if (isLocalPvp) append(" Ã¢â‚¬Â¢ SPLIT PVP")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isLocalPvp) ArcadeGold else ArcadeAqua,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isTennis) {
                            "$leftLabel ${state.score.playerGames} (${state.score.playerDisplayPoint})  Ã¢â‚¬â€  ${state.score.opponentGames} (${state.score.opponentDisplayPoint}) $rightLabel"
                        } else {
                            "$leftLabel ${state.score.playerDisplayPoint}  Ã¢â‚¬â€  ${state.score.opponentDisplayPoint} $rightLabel"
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
                    text = "Stand side-by-side in front of camera: $p1Name (Left) Ã¢â‚¬Â¢ $p2Name (Right)",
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
internal fun TvSplitPlayerBadge(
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
internal fun TvBroadcastSoccerContent(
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
                        "${state.config.player1Name} ${state.player1Points}  Ã¢â‚¬â€  ${state.player2Points} ${state.config.player2Name}"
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

