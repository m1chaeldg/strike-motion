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
import com.kodersoft.games.registry.GameCatalog
import com.kodersoft.games.soccer.SoccerArenaCanvas
import com.kodersoft.games.soccer.SoccerMatchCompleteOverlay
import com.kodersoft.games.soccer.SoccerMatchPhase
import com.kodersoft.games.soccer.SoccerUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
internal fun TvLobbyStandbyContent(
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
                                text = "TV HUB ACTIVE Ã¢â‚¬Â¢ $displayName",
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
                        val tvCategoryLabel = dashboardState.selectedCategory?.uppercase()
                        val showcaseHeader = when {
                            lobbyState.isOnSetupScreen ->
                                "CHECK-IN LOBBY: ${lobbyState.setupGameTitle.uppercase()} Ã¢â‚¬Â¢ Raise Both Hands to Check In!"
                            tvCategoryLabel != null ->
                                "CHOOSE A GAME Ã¢â‚¬Â¢ CATEGORY: $tvCategoryLabel"
                            dashboardState.groupByCategory ->
                                "CHOOSE A GAME Ã¢â‚¬Â¢ GROUPED BY CATEGORY (${dashboardState.sortMode.label.uppercase()})"
                            else ->
                                "CHOOSE A GAME Ã¢â‚¬Â¢ SORTED BY ${dashboardState.sortMode.label.uppercase()}"
                        }
                        Text(
                            text = showcaseHeader,
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcadeGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (dashboardState.motionNavEnabled) {
                                "MOTION POINTER ON Ã¢â‚¬Â¢ ${dashboardState.motionHint}"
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
                        GameCatalog.filterItemsByCategory(dashboardState.items, dashboardState.selectedCategory)
                            .take(6)
                            .forEach { item ->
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
internal fun TvGesturePill(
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
internal fun TvStatCard(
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
internal fun TvGamePausedOverlay(displayName: String) {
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
internal fun TvRearCameraSkeletonOverlay(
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
                text = if (isFramed && pose != null) "FRAMED Ã¢Å“â€œ" else hint,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

