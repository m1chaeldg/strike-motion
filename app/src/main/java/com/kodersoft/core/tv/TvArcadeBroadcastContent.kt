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
internal fun TvBroadcastAirSlashContent(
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
                    Text("AIRSLASH Ã¢â‚¬Â¢ $displayName", color = ArcadeGold, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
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
internal fun TvBroadcastBalloonContent(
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
                        isLiveAr -> "${state.config.playMode.label.uppercase()} Ã¢â‚¬Â¢ LIVE AR"
                        else -> state.config.playMode.label.uppercase()
                    }
                    Text(
                        text = modeText,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (state.isFeverActive) ArcadeGold else if (isLiveAr) ArcadeMint else ArcadeAqua,
                        fontWeight = FontWeight.ExtraBold
                    )
                    val scoreText = if (state.config.playMode.isTwoPlayerSplit && state.players.size >= 2) {
                        "${state.players[0].name} ${state.players[0].score}  Ã¢â‚¬â€  ${state.players[1].score} ${state.players[1].name}"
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
                        text = if (isLiveAr) "$displayName Ã¢â‚¬Â¢ AR" else displayName,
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
internal fun TvBroadcastJuglrContent(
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
                        text = if (isLiveAr) "JUGLR Ã¢â‚¬Â¢ LIVE AR" else "JUGLR Ã¢â‚¬Â¢ ${state.config.mode.label.uppercase()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isLiveAr) ArcadeMint else ArcadeAqua,
                        fontWeight = FontWeight.ExtraBold
                    )
                    val scoreText = when (state.config.mode) {
                        JuglrGameMode.VERSUS_2P -> {
                            val p1 = state.players.getOrNull(0)
                            val p2 = state.players.getOrNull(1)
                            "${p1?.name ?: "P1"} ${p1?.score ?: 0} (${p1?.lives ?: 0}Ã¢â„¢Â¥)  Ã¢â‚¬â€  (${p2?.lives ?: 0}Ã¢â„¢Â¥) ${p2?.score ?: 0} ${p2?.name ?: "P2"}"
                        }
                        JuglrGameMode.COOP_2P -> {
                            "TEAM ${state.teamScore} PTS Ã¢â‚¬Â¢ ${state.teamLives}Ã¢â„¢Â¥"
                        }
                        JuglrGameMode.TIME_ATTACK -> {
                            val secs = kotlin.math.ceil(state.timeRemainingSec).toInt().coerceAtLeast(0)
                            "${state.primaryPlayer.name}: ${state.primaryPlayer.score} PTS Ã¢â‚¬Â¢ ${secs}s"
                        }
                        JuglrGameMode.ENDLESS -> {
                            "${state.primaryPlayer.name}: ${state.primaryPlayer.score} PTS Ã¢â‚¬Â¢ ${state.primaryPlayer.lives}Ã¢â„¢Â¥ Ã¢â‚¬Â¢ ${state.primaryPlayer.comboCount}x"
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
                        text = if (isLiveAr) "$displayName Ã¢â‚¬Â¢ AR" else displayName,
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
internal fun TvBroadcastPaddleSmashContent(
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
                    text = "PADDLE SMASH â€¢ ${if (state.config.mode.isEndless) "WAVE ${state.waveNumber}" else "STAGE ${state.stageNumber}/30"} â€¢ SCORE ${state.score} â€¢ LIVES ${state.lives}",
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
internal fun TvBroadcastBladeOrchardContent(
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
                    text = "BLADE ORCHARD â€¢ ${state.setup.gameMode.label.uppercase()} â€¢ $scoreText â€¢ $modeTail",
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

