package com.kodersoft.games.bladeorchard

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.kodersoft.core.model.CameraLensOption
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.motion.PoseCameraView
import com.kodersoft.core.ui.components.ArcadeActionButton
import com.kodersoft.core.ui.screens.CameraPermissionOverlay
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import kotlin.math.ceil

@Composable
fun BladeOrchardArenaScreen(
    state: BladeOrchardUiState,
    liveArFrame: ImageBitmap?,
    onPoseDetected: (PoseSnapshot?) -> Unit,
    onDualPoseDetected: (PoseSnapshot?, PoseSnapshot?) -> Unit,
    onLiveCameraFrame: (ImageBitmap?) -> Unit,
    onAspectRatioChanged: (Float) -> Unit,
    onTouchSliceStart: (Float, Float) -> Unit,
    onTouchSliceMove: (Float, Float) -> Unit,
    onTouchSliceEnd: () -> Unit,
    onSkipCalibration: () -> Unit,
    onTogglePause: () -> Unit,
    onRematch: () -> Unit,
    onFlipCamera: () -> Unit,
    onToggleTouchMode: () -> Unit,
    onToggleLiveRoomAr: () -> Unit,
    onToggleSound: () -> Unit,
    onDwellTargetsChanged: (List<DwellButtonTarget>) -> Unit,
    onExitHome: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    BackHandler {
        if (state.phase == BladeOrchardPhase.PLAYING) {
            onTogglePause()
        } else {
            onExitHome()
        }
    }

    var arenaSize by remember { mutableStateOf(IntSize(1, 1)) }
    var resumeTarget by remember { mutableStateOf<DwellButtonTarget?>(null) }
    var rematchTarget by remember { mutableStateOf<DwellButtonTarget?>(null) }
    var homeTarget by remember { mutableStateOf<DwellButtonTarget?>(null) }

    LaunchedEffect(state.phase, resumeTarget, rematchTarget, homeTarget) {
        val list = when (state.phase) {
            BladeOrchardPhase.PAUSED -> listOfNotNull(resumeTarget, rematchTarget, homeTarget)
            BladeOrchardPhase.GAME_OVER -> listOfNotNull(rematchTarget, homeTarget)
            else -> emptyList()
        }
        onDwellTargetsChanged(list)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A100A))
            .onSizeChanged { size ->
                arenaSize = size
                if (size.width > 0 && size.height > 0) {
                    onAspectRatioChanged(size.width.toFloat() / size.height.toFloat())
                }
            }
    ) {
        // Background PoseCameraView (renders hidden or provides frames for Live Room AR)
        if (hasCameraPermission && !state.touchFallbackEnabled) {
            val trackingPhase = if (state.phase == BladeOrchardPhase.CALIBRATING) {
                TrackingPhase.AIMING
            } else {
                TrackingPhase.READY_POSE
            }
            PoseCameraView(
                cameraLens = if (state.isFrontCamera) CameraLensOption.FRONT else CameraLensOption.BACK,
                mirrorTracking = state.isFrontCamera,
                activeHandedness = Handedness.RIGHT,
                trackingPhase = trackingPhase,
                poseSnapshot = state.p1Pose,
                onPoseDetected = onPoseDetected,
                dualPlayerSplitTracking = state.setup.playerMode.playerCount >= 2,
                p2Handedness = Handedness.RIGHT,
                p2TrackingPhase = trackingPhase,
                p2PoseSnapshot = state.p2Pose,
                onDualPoseDetected = onDualPoseDetected,
                showSkeletonOverlay = false,
                emitLiveFrames = state.setup.backdrop == BladeOrchardBackdrop.LIVE_AR,
                onLiveFrame = onLiveCameraFrame,
                modifier = Modifier
                    .size(1.dp)
                    .alpha(0f)
            )
        }

        // Main Dojo / AR Canvas + Touch-Drag Slicing Fallback
        BladeOrchardArenaCanvas(
            state = state,
            liveArFrame = liveArFrame,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state.phase) {
                    if (state.phase == BladeOrchardPhase.PLAYING) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val w = arenaSize.width.coerceAtLeast(1).toFloat()
                                val h = arenaSize.height.coerceAtLeast(1).toFloat()
                                onTouchSliceStart(offset.x / w, offset.y / h)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val w = arenaSize.width.coerceAtLeast(1).toFloat()
                                val h = arenaSize.height.coerceAtLeast(1).toFloat()
                                onTouchSliceMove(change.position.x / w, change.position.y / h)
                            },
                            onDragEnd = { onTouchSliceEnd() },
                            onDragCancel = { onTouchSliceEnd() }
                        )
                    }
                }
        )

        // Top HUD: Score (top-left), 3 X-markers or Timer (top-right), Toolbar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Top-left Score Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    if (state.setup.playerMode.isSplitScreen) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Column {
                                Text(state.setup.player1Name, color = ArcadeAqua, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text("${state.p1Score}", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                            }
                            Column {
                                Text(state.setup.player2Name, color = ArcadeCoral, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text("${state.p2Score}", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                            }
                        }
                    } else {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                            Text(
                                text = "${state.setup.gameMode.label.uppercase()} â€¢ BEST ${state.bestScoreForMode}",
                                color = ArcadeGold,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${state.p1Score}",
                                color = Color.White,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                // Quick Controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HudIconButton(
                        icon = Icons.Filled.Videocam,
                        tint = if (state.setup.backdrop == BladeOrchardBackdrop.LIVE_AR) ArcadeMint else Color.White,
                        contentDescription = "Toggle Live AR",
                        onClick = onToggleLiveRoomAr
                    )
                    HudIconButton(
                        icon = Icons.Filled.TouchApp,
                        tint = if (state.touchFallbackEnabled) ArcadeGold else Color.White,
                        contentDescription = "Toggle Touch Mode",
                        onClick = onToggleTouchMode
                    )
                    HudIconButton(
                        icon = Icons.Filled.Cameraswitch,
                        tint = Color.White,
                        contentDescription = "Flip Camera",
                        onClick = onFlipCamera
                    )
                    HudIconButton(
                        icon = if (state.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        tint = Color.White,
                        contentDescription = "Toggle Sound",
                        onClick = onToggleSound
                    )
                    HudIconButton(
                        icon = Icons.Filled.Pause,
                        tint = Color.White,
                        contentDescription = "Pause",
                        onClick = onTogglePause
                    )
                }

                // Top-right 3 X-markers (Classic) or Timer (Zen / Arcade)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    if (state.setup.gameMode == BladeOrchardGameMode.CLASSIC) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            val misses = if (state.setup.playerMode.isSplitScreen) maxOf(state.p1Misses, state.p2Misses) else state.p1Misses
                            repeat(BladeOrchardPhysics.MAX_MISSES_CLASSIC) { idx ->
                                val isMissed = idx < misses
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Miss ${idx + 1}",
                                    tint = if (isMissed) ArcadeCoral else Color.White.copy(alpha = 0.28f),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    } else {
                        val secs = ceil(state.timeRemainingSec.toDouble()).toInt().coerceAtLeast(0)
                        val mins = secs / 60
                        val rem = secs % 60
                        Text(
                            text = "%d:%02d".format(mins, rem),
                            color = if (secs <= 10) ArcadeCoral else ArcadeGold,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Active Arcade Power-up Pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                if (state.freezeRemainingSec > 0f) {
                    BuffPill("FREEZE ${"%.1f".format(state.freezeRemainingSec)}s", ArcadeAqua)
                }
                if (state.frenzyRemainingSec > 0f) {
                    BuffPill("FRENZY ${"%.1f".format(state.frenzyRemainingSec)}s", ArcadeCoral)
                }
                if (state.doubleScoreRemainingSec > 0f) {
                    BuffPill("2X SCORE ${"%.1f".format(state.doubleScoreRemainingSec)}s", ArcadeGold)
                }
            }
        }

        // Camera Permission Overlay
        if (!hasCameraPermission && !state.touchFallbackEnabled) {
            CameraPermissionOverlay(
                onRequestCamera = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onUseTouchFallback = {
                    onToggleTouchMode()
                    onSkipCalibration()
                }
            )
        } else if (state.phase == BladeOrchardPhase.CALIBRATING) {
            // 3-Second Framing Calibration Overlay
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF1A1412),
                    border = BorderStroke(2.dp, ArcadeGold),
                    modifier = Modifier.widthIn(max = 460.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "DOJO CALIBRATION",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = ArcadeGold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = state.calibrationHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        LinearProgressIndicator(
                            progress = { state.calibrationProgress },
                            color = ArcadeMint,
                            trackColor = Color.White.copy(alpha = 0.18f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onSkipCalibration) {
                                Text("Skip Check", color = Color.White)
                            }
                            OutlinedButton(onClick = {
                                onToggleTouchMode()
                                onSkipCalibration()
                            }) {
                                Text("Use Touch Mode", color = ArcadeGold)
                            }
                        }
                    }
                }
            }
        } else if (state.phase == BladeOrchardPhase.COUNTDOWN) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Text(
                    text = "${state.countdownSec}",
                    fontSize = 96.sp,
                    fontWeight = FontWeight.Black,
                    color = ArcadeGold
                )
            }
        } else if (state.phase == BladeOrchardPhase.PAUSED) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.68f))
                    .padding(24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF1A1412),
                    border = BorderStroke(2.dp, ArcadeAqua),
                    modifier = Modifier.widthIn(max = 420.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "PAUSED",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Text(
                            text = "Tap or hover wrist for 1.2s to select",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                        DwellActionButton(
                            id = "resume",
                            label = "Resume",
                            icon = Icons.Filled.PlayArrow,
                            containerColor = ArcadeMint,
                            rimColor = Color(0xFF0A8F5E),
                            arenaSize = arenaSize,
                            hoveredId = state.hoveredButtonId,
                            dwellProgress = state.dwellProgress,
                            onBoundsReady = { resumeTarget = it },
                            onClick = onTogglePause
                        )
                        DwellActionButton(
                            id = "rematch",
                            label = "Restart",
                            icon = Icons.Filled.Refresh,
                            containerColor = ArcadeGold,
                            rimColor = Color(0xFFB38F00),
                            arenaSize = arenaSize,
                            hoveredId = state.hoveredButtonId,
                            dwellProgress = state.dwellProgress,
                            onBoundsReady = { rematchTarget = it },
                            onClick = onRematch
                        )
                        DwellActionButton(
                            id = "home",
                            label = "Exit to Home",
                            icon = Icons.Filled.Home,
                            containerColor = ArcadeCoral,
                            rimColor = ArcadeCoralDark,
                            arenaSize = arenaSize,
                            hoveredId = state.hoveredButtonId,
                            dwellProgress = state.dwellProgress,
                            onBoundsReady = { homeTarget = it },
                            onClick = onExitHome
                        )
                    }
                }
            }
        } else if (state.phase == BladeOrchardPhase.GAME_OVER) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .navigationBarsPadding()
                    .padding(24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF1A1412),
                    border = BorderStroke(2.dp, ArcadeGold),
                    modifier = Modifier.widthIn(max = 460.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = state.winnerLabel,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = ArcadeGold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = state.gameOverReason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            modifier = Modifier.padding(vertical = 6.dp)
                        ) {
                            StatCol("FRUITS", "${state.p1FruitsSliced + state.p2FruitsSliced}")
                            StatCol("BEST COMBO", "${maxOf(state.p1BestCombo, state.p2BestCombo)}x")
                            StatCol("MODE BEST", "${state.bestScoreForMode}")
                        }
                        Text(
                            text = "Tap or hover wrist for 1.2s to select",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        DwellActionButton(
                            id = "rematch",
                            label = "Play Again",
                            icon = Icons.Filled.Refresh,
                            containerColor = ArcadeCoral,
                            rimColor = ArcadeCoralDark,
                            arenaSize = arenaSize,
                            hoveredId = state.hoveredButtonId,
                            dwellProgress = state.dwellProgress,
                            onBoundsReady = { rematchTarget = it },
                            onClick = onRematch
                        )
                        DwellActionButton(
                            id = "home",
                            label = "Exit to Home",
                            icon = Icons.Filled.Home,
                            containerColor = ArcadeAqua,
                            rimColor = Color(0xFF00838F),
                            arenaSize = arenaSize,
                            hoveredId = state.hoveredButtonId,
                            dwellProgress = state.dwellProgress,
                            onBoundsReady = { homeTarget = it },
                            onClick = onExitHome
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.45f)
    ) {
        IconButton(onClick = onClick, modifier = Modifier.size(38.dp)) {
            Icon(imageVector = icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun BuffPill(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.25f),
        border = BorderStroke(1.dp, color)
    ) {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun StatCol(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Text(value, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun DwellActionButton(
    id: String,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    rimColor: Color,
    arenaSize: IntSize,
    hoveredId: String?,
    dwellProgress: Float,
    onBoundsReady: (DwellButtonTarget) -> Unit,
    onClick: () -> Unit
) {
    val isHovered = hoveredId == id
    Box(
        contentAlignment = Alignment.CenterEnd,
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val w = arenaSize.width.coerceAtLeast(1).toFloat()
                val h = arenaSize.height.coerceAtLeast(1).toFloat()
                val b = coords.boundsInRoot()
                onBoundsReady(
                    DwellButtonTarget(
                        id = id,
                        left = (b.left / w).coerceIn(0f, 1f),
                        top = (b.top / h).coerceIn(0f, 1f),
                        right = (b.right / w).coerceIn(0f, 1f),
                        bottom = (b.bottom / h).coerceIn(0f, 1f)
                    )
                )
            }
    ) {
        ArcadeActionButton(
            text = label,
            icon = icon,
            containerColor = containerColor,
            rimColor = rimColor,
            contentColor = Color.White,
            onClick = onClick,
            modifier = Modifier.fillMaxWidth()
        )
        if (isHovered && dwellProgress > 0f) {
            CircularProgressIndicator(
                progress = { dwellProgress },
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.25f),
                strokeWidth = 4.dp,
                modifier = Modifier
                    .padding(end = 14.dp)
                    .size(28.dp)
            )
        }
    }
}
