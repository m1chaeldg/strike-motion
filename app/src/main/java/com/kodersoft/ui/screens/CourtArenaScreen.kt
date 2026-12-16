package com.kodersoft.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kodersoft.R
import com.kodersoft.model.AppSettings
import com.kodersoft.model.CourtCameraPerspective
import com.kodersoft.model.CourtMatchPhase
import com.kodersoft.model.CourtPlayMode
import com.kodersoft.model.CourtSport
import com.kodersoft.model.CourtTeam
import com.kodersoft.model.CourtUiState
import com.kodersoft.model.Handedness
import com.kodersoft.model.PoseSnapshot
import com.kodersoft.model.RacketSwingImpulse
import com.kodersoft.model.ShotSpinType
import com.kodersoft.model.ShotType
import com.kodersoft.model.TrackingPhase
import com.kodersoft.motion.PoseCameraView
import com.kodersoft.ui.components.ArcadeActionButton
import com.kodersoft.ui.components.CourtArenaCanvas
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeBerry
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeCoralDark
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.ArcadeMint
import com.kodersoft.ui.theme.ArcadeNavy
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun CourtArenaScreen(
    state: CourtUiState,
    settings: AppSettings,
    onPoseDetected: (PoseSnapshot?) -> Unit,
    onDualPoseDetected: (PoseSnapshot?, PoseSnapshot?) -> Unit = { _, _ -> },
    onTouchSwing: (RacketSwingImpulse) -> Unit,
    onFlipCamera: () -> Unit,
    onToggleTouchMode: () -> Unit,
    onToggleSound: () -> Unit,
    onTogglePause: () -> Unit,
    onRematch: () -> Unit,
    onOpenProShop: () -> Unit,
    onOpenPlayHistory: () -> Unit = {},
    onExitHome: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDismissedForTouch by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted && !state.motion.isTouchFallback) {
            permissionDismissedForTouch = true
            onToggleTouchMode()
        }
    }

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    BackHandler(enabled = state.phase != CourtMatchPhase.MATCH_COMPLETE) {
        onTogglePause()
    }

    var dragStart by remember { mutableStateOf(Offset.Zero) }
    var dragEnd by remember { mutableStateOf(Offset.Zero) }

    val isLocalPvp = state.config.playMode.isLocalPvp
    val isTwoPlayer = state.config.playMode.isTwoPlayer
    val isPreServeHuman = state.phase == CourtMatchPhase.PRE_SERVE &&
        (state.score.servingTeam == CourtTeam.PLAYER || isLocalPvp)
    val servingSlot = when {
        isLocalPvp -> if (state.score.servingTeam == CourtTeam.OPPONENT) 2 else 1
        state.config.playMode == CourtPlayMode.DOUBLES_COOP -> state.score.servingPlayerSlot
        else -> 1
    }
    val canSmashNow = state.motion.isSmashWindowOpen || (isTwoPlayer && state.motion.p2SmashWindowOpen)

    val isBadminton = state.config.sport == CourtSport.BADMINTON
    val swipeModifier = Modifier
        .fillMaxSize()
        .pointerInput(state.phase, state.isPaused, isTwoPlayer, isLocalPvp, isBadminton) {
            detectDragGestures(
                onDragStart = { offset ->
                    dragStart = offset
                    dragEnd = offset
                },
                onDrag = { change, _ ->
                    change.consume()
                    dragEnd = change.position
                },
                onDragEnd = {
                    val slot = if (isTwoPlayer && dragStart.x >= size.width * 0.5f) 2 else 1
                    val dx = dragEnd.x - dragStart.x
                    val dy = dragEnd.y - dragStart.y
                    val dist = hypot(dx, dy)
                    val isPreServeForSlot = state.phase == CourtMatchPhase.PRE_SERVE &&
                        (!isLocalPvp && state.score.servingTeam == CourtTeam.PLAYER ||
                            isLocalPvp && ((slot == 1 && state.score.servingTeam == CourtTeam.PLAYER) ||
                                (slot == 2 && state.score.servingTeam == CourtTeam.OPPONENT)))
                    if (dist < 18f) {
                        onTouchSwing(
                            RacketSwingImpulse(
                                aimX = 0f,
                                speedNorm = if (isPreServeForSlot && isBadminton) 0.58f else 0.72f,
                                shotType = if (isPreServeForSlot) ShotType.SERVE else ShotType.FOREHAND,
                                playerSlotHint = slot,
                                spinY = if (isPreServeForSlot && isBadminton) -0.35f else 0f,
                                spinType = if (isPreServeForSlot && isBadminton) ShotSpinType.SLICE else ShotSpinType.FLAT
                            )
                        )
                    } else {
                        val widthDenom = if (isLocalPvp) size.width * 0.18f else size.width * 0.35f
                        val aimX = (dx / widthDenom).coerceIn(-0.92f, 0.92f)
                        val power = (dist / (size.height * 0.28f)).coerceIn(0.42f, 1.12f)
                        val slotSmash = if (slot == 2) state.motion.p2SmashWindowOpen else state.motion.isSmashWindowOpen
                        val shotType = when {
                            isPreServeForSlot -> ShotType.SERVE
                            slotSmash && dy > 25f -> ShotType.SMASH
                            isBadminton && dy < -size.height * 0.14f && abs(dx) < size.width * 0.24f -> ShotType.LOB_CLEAR
                            isBadminton && (dist < size.height * 0.11f || dy > size.height * 0.06f) -> ShotType.DROP_SHOT
                            dist < size.height * 0.10f -> ShotType.DROP_SHOT
                            dy < -size.height * 0.30f && abs(dx) < size.width * 0.12f -> ShotType.LOB_CLEAR
                            dx < 0f -> ShotType.BACKHAND
                            else -> ShotType.FOREHAND
                        }
                        val (spinY, spinType) = if (isBadminton) {
                            when (shotType) {
                                ShotType.SERVE -> {
                                    if (dist > size.height * 0.22f || dy < -size.height * 0.10f) {
                                        0.35f to ShotSpinType.TOPSPIN
                                    } else {
                                        -0.35f to ShotSpinType.SLICE
                                    }
                                }
                                ShotType.SMASH -> 0.15f to ShotSpinType.FLAT
                                ShotType.DROP_SHOT -> -0.68f to ShotSpinType.SLICE
                                ShotType.LOB_CLEAR -> 0.32f to ShotSpinType.TOPSPIN
                                else -> 0.05f to ShotSpinType.FLAT
                            }
                        } else {
                            when (shotType) {
                                ShotType.SERVE -> {
                                    if (abs(dx) > size.width * 0.11f) 0.45f to ShotSpinType.KICK
                                    else 0.18f to ShotSpinType.FLAT
                                }
                                ShotType.SMASH -> 0.16f to ShotSpinType.FLAT
                                ShotType.DROP_SHOT -> -0.62f to ShotSpinType.SLICE
                                ShotType.LOB_CLEAR -> 0.28f to ShotSpinType.TOPSPIN
                                else -> when {
                                    dy < -size.height * 0.08f -> {
                                        val amt = ((-dy / (size.height * 0.25f))).coerceIn(0.38f, 0.95f)
                                        amt to ShotSpinType.TOPSPIN
                                    }
                                    dy > size.height * 0.05f -> {
                                        val amt = (-(dy / (size.height * 0.24f))).coerceIn(-0.88f, -0.38f)
                                        amt to ShotSpinType.SLICE
                                    }
                                    else -> 0.12f to ShotSpinType.FLAT
                                }
                            }
                        }
                        onTouchSwing(
                            RacketSwingImpulse(
                                aimX = aimX,
                                speedNorm = power,
                                shotType = shotType,
                                isOverhead = shotType == ShotType.SMASH || (shotType == ShotType.SERVE && !isBadminton),
                                playerSlotHint = slot,
                                spinY = spinY,
                                spinType = spinType
                            )
                        )
                    }
                }
            )
        }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Full-bleed 3D Court Canvas (Split-Screen when 1v1 Local PvP) + Swipe Layer
        if (isLocalPvp) {
            Row(modifier = swipeModifier) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    CourtArenaCanvas(
                        state = state,
                        perspective = CourtCameraPerspective.NEAR_PLAYER,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.verticalGradient(listOf(ArcadeAqua, ArcadeGold, ArcadeCoral))
                        )
                )
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    CourtArenaCanvas(
                        state = state,
                        perspective = CourtCameraPerspective.FAR_PLAYER,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        } else {
            CourtArenaCanvas(
                state = state,
                perspective = CourtCameraPerspective.NEAR_PLAYER,
                modifier = swipeModifier
            )
        }

        // 2. Top Scoreboard HUD & Utility Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CourtScoreboardCard(
                    state = state,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ArcadeNavy.copy(alpha = 0.88f),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        IconButton(
                            onClick = onToggleTouchMode,
                            modifier = Modifier.testTag("court_toggle_touch_button")
                        ) {
                            Icon(
                                imageVector = if (state.motion.isTouchFallback) Icons.Filled.TouchApp else Icons.Filled.Videocam,
                                contentDescription = stringResource(R.string.cd_toggle_touch),
                                tint = if (state.motion.isTouchFallback) ArcadeGold else ArcadeAqua
                            )
                        }
                        if (!state.motion.isTouchFallback) {
                            IconButton(
                                onClick = onFlipCamera,
                                modifier = Modifier.testTag("court_flip_camera_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Cameraswitch,
                                    contentDescription = stringResource(R.string.cd_flip_camera),
                                    tint = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("court_toggle_sound_button")
                        ) {
                            Icon(
                                imageVector = if (settings.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                contentDescription = stringResource(R.string.cd_toggle_sound),
                                tint = if (settings.soundEnabled) ArcadeMint else Color.White.copy(alpha = 0.6f)
                            )
                        }
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier.testTag("court_pause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = stringResource(R.string.cd_pause),
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Status / Hint + Timing Badge Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (canSmashNow) ArcadeCoral else ArcadeNavy.copy(alpha = 0.80f),
                    border = BorderStroke(1.5.dp, if (canSmashNow) ArcadeGold else Color.White.copy(alpha = 0.16f))
                ) {
                    Text(
                        text = state.activeHitterHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                state.motion.lastTimingRating?.let { rating ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = rating.color
                    ) {
                        Text(
                            text = rating.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcadeNavy,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // 3. Camera PiP Overlay (supports Single-Zone or Left/Right Split-Zone 2P tracking)
        if (hasCameraPermission && !state.motion.isTouchFallback) {
            val mappedPhase = when {
                state.motion.isSmashWindowOpen -> TrackingPhase.BACKSWING
                state.motion.canHitNow -> TrackingPhase.READY_POSE
                state.motion.isBodyFramed -> TrackingPhase.AIMING
                else -> TrackingPhase.NO_POSE
            }
            val p2MappedPhase = when {
                state.motion.p2SmashWindowOpen -> TrackingPhase.BACKSWING
                state.motion.p2CanHitNow -> TrackingPhase.READY_POSE
                state.motion.p2BodyFramed -> TrackingPhase.AIMING
                else -> TrackingPhase.NO_POSE
            }
            val pipWidth = if (isTwoPlayer) 168.dp else 112.dp
            val pipHeight = if (isTwoPlayer) 128.dp else 146.dp
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    2.5.dp,
                    when {
                        canSmashNow -> ArcadeCoral
                        state.motion.canHitNow || (isTwoPlayer && state.motion.p2CanHitNow) -> ArcadeMint
                        state.motion.isBodyFramed && (!isTwoPlayer || state.motion.p2BodyFramed) -> ArcadeAqua
                        else -> ArcadeGold
                    }
                ),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 14.dp, bottom = 86.dp)
                    .size(width = pipWidth, height = pipHeight)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    PoseCameraView(
                        cameraLens = settings.cameraLens,
                        mirrorTracking = settings.mirrorTracking,
                        activeHandedness = state.config.player1Handedness,
                        trackingPhase = mappedPhase,
                        poseSnapshot = state.motion.pose,
                        onPoseDetected = onPoseDetected,
                        dualPlayerSplitTracking = isTwoPlayer,
                        p2Handedness = state.config.player2Handedness,
                        p2TrackingPhase = p2MappedPhase,
                        p2PoseSnapshot = state.motion.p2Pose,
                        onDualPoseDetected = onDualPoseDetected,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (isTwoPlayer) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ArcadeNavy.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = "P1",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (state.motion.isBodyFramed) ArcadeAqua else ArcadeGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ArcadeNavy.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = "P2",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (state.motion.p2BodyFramed) ArcadeCoral else ArcadeGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Bottom Quick-Shot Controls (works alongside Swipe-to-Swing & Camera Motion)
        if (state.phase != CourtMatchPhase.MATCH_COMPLETE && !state.isPaused) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
            ) {
                if (isPreServeHuman) {
                    val serveNoun = if (isBadminton) "SHUTTLE" else "BALL"
                    val serveLabel = when {
                        isLocalPvp && servingSlot == 1 ->
                            "${state.config.player1Name.ifBlank { "P1" }.uppercase()} SERVE"
                        isLocalPvp ->
                            "${state.config.player2Name.ifBlank { "P2" }.uppercase()} SERVE"
                        else -> "SERVE $serveNoun"
                    }
                    ArcadeActionButton(
                        text = serveLabel,
                        icon = Icons.Filled.SportsTennis,
                        containerColor = if (servingSlot == 2 && isLocalPvp) ArcadeAqua else ArcadeCoral,
                        rimColor = if (servingSlot == 2 && isLocalPvp) Color(0xFF0088A3) else ArcadeCoralDark,
                        onClick = {
                            onTouchSwing(
                                RacketSwingImpulse(
                                    aimX = if (state.score.serveFromRight) -0.45f else 0.45f,
                                    speedNorm = if (isBadminton) 0.58f else 0.80f,
                                    shotType = ShotType.SERVE,
                                    isOverhead = !isBadminton,
                                    playerSlotHint = servingSlot,
                                    spinY = if (isBadminton) -0.35f else 0.18f,
                                    spinType = if (isBadminton) ShotSpinType.SLICE else ShotSpinType.FLAT
                                )
                            )
                        },
                        testTagName = "court_serve_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (isLocalPvp) {
                    val p1Tag = state.config.player1Name.ifBlank { "P1" }.take(8)
                    val p2Tag = state.config.player2Name.ifBlank { "P2" }.take(8)
                    QuickShotPill(
                        label = "$p1Tag Hit",
                        color = ArcadeAqua,
                        isHighlighted = state.motion.canHitNow,
                        onClick = {
                            onTouchSwing(
                                RacketSwingImpulse(
                                    aimX = 0.35f,
                                    speedNorm = if (state.motion.isSmashWindowOpen) 1.04f else 0.82f,
                                    shotType = if (state.motion.isSmashWindowOpen) ShotType.SMASH else ShotType.FOREHAND,
                                    isOverhead = state.motion.isSmashWindowOpen,
                                    playerSlotHint = 1,
                                    spinY = if (state.motion.isSmashWindowOpen) 0.16f else 0.45f,
                                    spinType = if (state.motion.isSmashWindowOpen) ShotSpinType.FLAT else ShotSpinType.TOPSPIN
                                )
                            )
                        },
                        testTagName = "court_p1_hit",
                        modifier = Modifier.weight(1f)
                    )
                    QuickShotPill(
                        label = "$p1Tag Drop",
                        color = ArcadeGold,
                        onClick = {
                            onTouchSwing(
                                RacketSwingImpulse(
                                    aimX = -0.30f,
                                    speedNorm = 0.52f,
                                    shotType = ShotType.DROP_SHOT,
                                    playerSlotHint = 1,
                                    spinY = -0.62f,
                                    spinType = ShotSpinType.SLICE
                                )
                            )
                        },
                        testTagName = "court_p1_drop",
                        modifier = Modifier.weight(1f)
                    )
                    QuickShotPill(
                        label = "$p2Tag Drop",
                        color = ArcadeGold,
                        onClick = {
                            onTouchSwing(
                                RacketSwingImpulse(
                                    aimX = 0.30f,
                                    speedNorm = 0.52f,
                                    shotType = ShotType.DROP_SHOT,
                                    playerSlotHint = 2,
                                    spinY = -0.62f,
                                    spinType = ShotSpinType.SLICE
                                )
                            )
                        },
                        testTagName = "court_p2_drop",
                        modifier = Modifier.weight(1f)
                    )
                    QuickShotPill(
                        label = "$p2Tag Hit",
                        color = ArcadeCoral,
                        isHighlighted = state.motion.p2CanHitNow,
                        onClick = {
                            onTouchSwing(
                                RacketSwingImpulse(
                                    aimX = -0.35f,
                                    speedNorm = if (state.motion.p2SmashWindowOpen) 1.04f else 0.82f,
                                    shotType = if (state.motion.p2SmashWindowOpen) ShotType.SMASH else ShotType.FOREHAND,
                                    isOverhead = state.motion.p2SmashWindowOpen,
                                    playerSlotHint = 2,
                                    spinY = if (state.motion.p2SmashWindowOpen) 0.16f else 0.45f,
                                    spinType = if (state.motion.p2SmashWindowOpen) ShotSpinType.FLAT else ShotSpinType.TOPSPIN
                                )
                            )
                        },
                        testTagName = "court_p2_hit",
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    QuickShotPill(
                        label = if (isBadminton) "Drive L" else "Left",
                        color = ArcadeAqua,
                        onClick = {
                            onTouchSwing(
                                RacketSwingImpulse(
                                    aimX = -0.68f,
                                    speedNorm = if (isBadminton) 0.88f else 0.82f,
                                    shotType = ShotType.BACKHAND,
                                    spinY = if (isBadminton) 0.05f else 0.45f,
                                    spinType = if (isBadminton) ShotSpinType.FLAT else ShotSpinType.TOPSPIN
                                )
                            )
                        },
                        testTagName = "court_shot_left",
                        modifier = Modifier.weight(1f)
                    )
                    QuickShotPill(
                        label = if (isBadminton) "Net Drop" else "Drop",
                        color = ArcadeGold,
                        onClick = {
                            onTouchSwing(
                                RacketSwingImpulse(
                                    aimX = 0.22f,
                                    speedNorm = 0.50f,
                                    shotType = ShotType.DROP_SHOT,
                                    spinY = if (isBadminton) -0.68f else -0.62f,
                                    spinType = ShotSpinType.SLICE
                                )
                            )
                        },
                        testTagName = "court_shot_drop",
                        modifier = Modifier.weight(1f)
                    )
                    QuickShotPill(
                        label = if (canSmashNow) "SMASH!" else "Clear",
                        color = if (canSmashNow) ArcadeCoral else ArcadeMint,
                        isHighlighted = canSmashNow,
                        onClick = {
                            onTouchSwing(
                                RacketSwingImpulse(
                                    aimX = if (canSmashNow) 0.55f else 0.0f,
                                    speedNorm = if (canSmashNow) 1.06f else 0.78f,
                                    shotType = if (canSmashNow) ShotType.SMASH else ShotType.LOB_CLEAR,
                                    isOverhead = canSmashNow,
                                    spinY = if (canSmashNow) 0.16f else 0.30f,
                                    spinType = if (canSmashNow) ShotSpinType.FLAT else ShotSpinType.TOPSPIN
                                )
                            )
                        },
                        testTagName = "court_shot_smash_clear",
                        modifier = Modifier.weight(1.15f)
                    )
                    QuickShotPill(
                        label = if (isBadminton) "Drive R" else "Right",
                        color = ArcadeAqua,
                        onClick = {
                            onTouchSwing(
                                RacketSwingImpulse(
                                    aimX = 0.68f,
                                    speedNorm = if (isBadminton) 0.88f else 0.82f,
                                    shotType = ShotType.FOREHAND,
                                    spinY = if (isBadminton) 0.05f else 0.45f,
                                    spinType = if (isBadminton) ShotSpinType.FLAT else ShotSpinType.TOPSPIN
                                )
                            )
                        },
                        testTagName = "court_shot_right",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5. Floating Celebration / Point Callout
        AnimatedVisibility(
            visible = state.callout != null && state.phase != CourtMatchPhase.MATCH_COMPLETE,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            state.callout?.let { callout ->
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ArcadeNavy.copy(alpha = 0.92f),
                    border = BorderStroke(3.dp, callout.accentColor),
                    shadowElevation = 10.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp)
                    ) {
                        Text(
                            text = callout.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = callout.accentColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (callout.subtitle.isNotBlank()) {
                            Text(
                                text = callout.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // 6. Camera Permission Gate
        if (!hasCameraPermission && !state.motion.isTouchFallback && !permissionDismissedForTouch) {
            CameraPermissionOverlay(
                onRequestCamera = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onUseTouchFallback = {
                    permissionDismissedForTouch = true
                    onToggleTouchMode()
                }
            )
        }

        // 7. Pause Overlay
        if (state.isPaused) {
            CourtPauseOverlay(
                sport = state.config.sport,
                onResume = onTogglePause,
                onRematch = {
                    onTogglePause()
                    onRematch()
                },
                onExitHome = onExitHome
            )
        }

        // 8. Match Complete Overlay
        if (state.phase == CourtMatchPhase.MATCH_COMPLETE) {
            CourtMatchCompleteOverlay(
                state = state,
                handsFreeEnabled = settings.handsFreeMode && !state.motion.isTouchFallback,
                onRematch = onRematch,
                onOpenProShop = onOpenProShop,
                onOpenPlayHistory = onOpenPlayHistory,
                onExitHome = onExitHome
            )
        }
    }
}

@Composable
private fun CourtScoreboardCard(
    state: CourtUiState,
    modifier: Modifier = Modifier
) {
    val isTennis = state.config.sport == CourtSport.TENNIS
    val isLocalPvp = state.config.playMode.isLocalPvp
    val isCoop = state.config.playMode == CourtPlayMode.DOUBLES_COOP
    val p1Name = state.config.player1Name.ifBlank { "P1" }
    val p2Name = state.config.player2Name.ifBlank { "P2" }
    val leftLabel = when {
        isLocalPvp -> p1Name.take(8)
        isCoop -> "${p1Name.take(5)}&${p2Name.take(5)}"
        else -> "YOU"
    }
    val rightLabel = if (isLocalPvp) p2Name.take(8) else "CPU"

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ArcadeNavy.copy(alpha = 0.90f),
        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.18f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${state.config.sport.label.uppercase()} • ${state.score.matchStatusLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArcadeAqua,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isTennis) {
                            "$leftLabel ${state.score.playerGames} (${state.score.playerDisplayPoint})"
                        } else {
                            "$leftLabel ${state.score.playerDisplayPoint}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = ArcadeMint,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "vs",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                    Text(
                        text = if (isTennis) {
                            "${state.score.opponentGames} (${state.score.opponentDisplayPoint}) $rightLabel"
                        } else {
                            "${state.score.opponentDisplayPoint} $rightLabel"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = ArcadeCoral,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            if (state.score.rallyCount > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ArcadeGold.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = "${state.score.rallyCount}x",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcadeGold,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickShotPill(
    label: String,
    color: Color,
    isHighlighted: Boolean = false,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isHighlighted) color else ArcadeNavy.copy(alpha = 0.88f),
        border = BorderStroke(2.dp, color),
        shadowElevation = if (isHighlighted) 8.dp else 3.dp,
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTagName)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            if (isHighlighted) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (isHighlighted) Color.White else color,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CourtPauseOverlay(
    sport: CourtSport,
    onResume: () -> Unit,
    onRematch: () -> Unit,
    onExitHome: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy.copy(alpha = 0.84f))
            .padding(24.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(3.dp, ArcadeAqua),
            modifier = Modifier.widthIn(max = 400.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "${sport.label} Paused",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(18.dp))
                ArcadeActionButton(
                    text = "Resume Match",
                    icon = Icons.Filled.PlayArrow,
                    containerColor = ArcadeMint,
                    rimColor = Color(0xFF0A8F5E),
                    onClick = onResume,
                    testTagName = "court_pause_resume"
                )
                Spacer(modifier = Modifier.height(10.dp))
                ArcadeActionButton(
                    text = "Restart Match",
                    icon = Icons.Filled.Refresh,
                    containerColor = ArcadeAqua,
                    rimColor = Color(0xFF0088A3),
                    onClick = onRematch,
                    testTagName = "court_pause_rematch"
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onExitHome,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("court_pause_home")
                ) {
                    Icon(Icons.Filled.Home, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Exit to Home")
                }
            }
        }
    }
}

@Composable
internal fun CourtMatchCompleteOverlay(
    state: CourtUiState,
    handsFreeEnabled: Boolean = true,
    isDisplayOnly: Boolean = false,
    onRematch: () -> Unit = {},
    onOpenProShop: () -> Unit = {},
    onOpenPlayHistory: () -> Unit = {},
    onExitHome: () -> Unit = {}
) {
    val playerWon = if (state.config.sport == CourtSport.TENNIS) {
        state.score.playerGames > state.score.opponentGames
    } else {
        state.score.playerPoints > state.score.opponentPoints
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy.copy(alpha = 0.86f))
            .padding(20.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(3.dp, if (playerWon) ArcadeGold else ArcadeCoral),
            shadowElevation = 12.dp,
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = (if (playerWon) ArcadeGold else ArcadeCoral).copy(alpha = 0.18f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = if (playerWon) ArcadeGold else ArcadeCoral,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                val headlineText = if (state.config.playMode.isLocalPvp) {
                    val winnerName = if (playerWon) {
                        state.config.player1Name.ifBlank { "Player 1" }
                    } else {
                        state.config.player2Name.ifBlank { "Player 2" }
                    }
                    "${winnerName.uppercase()} WINS!"
                } else {
                    if (playerWon) "MATCH VICTORY!" else "GOOD MATCH!"
                }
                Text(
                    text = headlineText,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (playerWon || state.config.playMode.isLocalPvp) ArcadeGold else ArcadeCoral,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${state.config.sport.label} • ${state.score.matchStatusLabel}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Match Highlights
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StatChip("Winners", state.score.playerWinners.toString(), ArcadeMint, Modifier.weight(1f))
                    StatChip("Smashes", state.score.playerSmashes.toString(), ArcadeCoral, Modifier.weight(1f))
                    StatChip("Best Rally", "${state.score.bestRally}x", ArcadeAqua, Modifier.weight(1f))
                }

                state.lastMatchReward?.let { reward ->
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ArcadeGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.5.dp, ArcadeGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MonetizationOn,
                                    contentDescription = null,
                                    tint = ArcadeGold
                                )
                                Text(
                                    text = "+${reward.totalCoinsEarned} Strike Coins",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (reward.giftTokensEarned > 0) {
                                Text(
                                    text = "+${reward.giftTokensEarned} Gift!",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ArcadeBerry
                                )
                            } else {
                                Text(
                                    text = "+${reward.rewardPointsAdded} Gift Pts",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (handsFreeEnabled) {
                    HandsFreePostGamePrompt(
                        overheadProgress = state.motion.overheadHoldProgress,
                        exitHomeProgress = state.motion.exitHomeHoldProgress
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                if (!isDisplayOnly) {
                    ArcadeActionButton(
                        text = "Play Again",
                        icon = Icons.Filled.Refresh,
                        containerColor = ArcadeCoral,
                        rimColor = ArcadeCoralDark,
                        onClick = onRematch,
                        testTagName = "court_complete_rematch"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ArcadeActionButton(
                            text = "Pro Shop",
                            icon = Icons.Filled.Storefront,
                            containerColor = ArcadeBerry,
                            rimColor = Color(0xFF9C1F68),
                            onClick = onOpenProShop,
                            testTagName = "court_complete_shop",
                            modifier = Modifier.weight(1f)
                        )
                        ArcadeActionButton(
                            text = "Home",
                            icon = Icons.Filled.Home,
                            containerColor = ArcadeAqua,
                            rimColor = Color(0xFF0088A3),
                            onClick = onExitHome,
                            testTagName = "court_complete_home",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenPlayHistory,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, ArcadeAqua),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("court_complete_history")
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = ArcadeAqua)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("View Play History & Stats", fontWeight = FontWeight.ExtraBold)
                    }
                } else if (!handsFreeEnabled) {
                    Text(
                        text = "Use Phone Controller to Play Again or Return Home",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArcadeAqua,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
