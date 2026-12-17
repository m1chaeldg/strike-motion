package com.kodersoft.games.court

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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
import com.kodersoft.core.ui.screens.HandsFreePostGamePrompt
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kodersoft.R
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.motion.PoseCameraView
import com.kodersoft.core.ui.components.ArcadeActionButton
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import kotlin.math.abs
import kotlin.math.hypot
import com.kodersoft.core.ui.screens.CameraPermissionOverlay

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
                                imageVector = if (settings.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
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

