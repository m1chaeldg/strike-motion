package com.kodersoft.games.paddlesmash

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.motion.PoseCameraView
import com.kodersoft.core.ui.components.ArcadeActionButton
import com.kodersoft.core.ui.screens.CameraPermissionOverlay
import com.kodersoft.core.ui.screens.CelebrationOverlay
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy

@Composable
fun PaddleSmashArenaScreen(
    state: PaddleSmashUiState,
    settings: AppSettings,
    liveArFrame: ImageBitmap?,
    onPoseDetected: (PoseSnapshot?) -> Unit,
    onDualPoseDetected: (PoseSnapshot?, PoseSnapshot?) -> Unit,
    onLiveCameraFrame: (ImageBitmap?) -> Unit,
    onTouchDrag: (Float) -> Unit,
    onTouchLaunch: () -> Unit,
    onFlipCamera: () -> Unit,
    onToggleTouchMode: () -> Unit,
    onToggleLiveRoomAr: () -> Unit,
    onToggleSound: () -> Unit,
    onTogglePause: () -> Unit,
    onRematch: () -> Unit,
    onBackToSetup: () -> Unit,
    onBackHome: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    BackHandler {
        if (state.matchPhase == PaddleSmashMatchPhase.PLAYING) {
            onTogglePause()
        } else {
            onBackToSetup()
        }
    }

    var arenaWidthPx by remember { mutableStateOf(1f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy)
            .onSizeChanged { arenaWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onTouchDrag((change.position.x / arenaWidthPx).coerceIn(0.05f, 0.95f))
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onTouchLaunch() }
                )
            }
    ) {
        // 1. Arena Canvas
        PaddleSmashArenaCanvas(
            state = state,
            liveArFrame = liveArFrame,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Camera PiP / Pose Detection
        if (hasCameraPermission && !state.isTouchFallback) {
            val isAr = state.config.theme.isLiveCameraAr
            Box(
                modifier = if (isAr) {
                    Modifier.size(1.dp)
                } else {
                    Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(12.dp)
                        .size(width = 112.dp, height = 148.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.5f))
                }
            ) {
                PoseCameraView(
                    modifier = Modifier.fillMaxSize(),
                    cameraLens = settings.cameraLens,
                    mirrorTracking = settings.mirrorTracking,
                    activeHandedness = if (state.config.dominantHand == PaddleDominantHand.RIGHT) {
                        Handedness.RIGHT
                    } else {
                        Handedness.LEFT
                    },
                    trackingPhase = TrackingPhase.READY_POSE,
                    poseSnapshot = state.latestPose,
                    p2PoseSnapshot = state.latestSecondPose,
                    dualPlayerSplitTracking = state.config.mode.isTwoPlayer,
                    emitLiveFrames = isAr,
                    onLiveFrame = onLiveCameraFrame,
                    onPoseDetected = { pose -> onPoseDetected(pose) },
                    onDualPoseDetected = { p1, p2 -> onDualPoseDetected(p1, p2) }
                )
            }
        }

        // 3. Top HUD (Lives, Stage/Wave, Score, Controls)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Lives + Stage Pill
                Surface(
                    color = Color(0xFF0B1120).copy(alpha = 0.85f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ArcadeAqua.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            for (i in 0 until state.maxLives) {
                                Icon(
                                    imageVector = if (i < state.lives) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Life",
                                    tint = if (i < state.lives) ArcadeCoral else Color.White.copy(alpha = 0.3f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = if (state.config.mode.isEndless) {
                                "WAVE ${state.waveNumber}"
                            } else {
                                "STAGE ${state.stageNumber}/30"
                            },
                            color = ArcadeGold,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Score & Combo Pill
                Surface(
                    color = Color(0xFF0B1120).copy(alpha = 0.85f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ArcadeMint.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${state.score}",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black
                        )
                        if (state.combo >= 2) {
                            Text(
                                text = "Ã—${state.combo}",
                                color = ArcadeAqua,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                // Quick action buttons
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onToggleTouchMode,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (state.isTouchFallback) ArcadeGold else Color(0xFF0B1120).copy(alpha = 0.8f))
                    ) {
                        Icon(
                            Icons.Filled.TouchApp,
                            contentDescription = "Touch Mode",
                            tint = if (state.isTouchFallback) ArcadeNavy else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleLiveRoomAr,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (state.config.theme.isLiveCameraAr) ArcadeMint else Color(0xFF0B1120).copy(alpha = 0.8f))
                    ) {
                        Icon(
                            Icons.Filled.Videocam,
                            contentDescription = "Live AR",
                            tint = if (state.config.theme.isLiveCameraAr) ArcadeNavy else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onFlipCamera,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0B1120).copy(alpha = 0.8f))
                    ) {
                        Icon(
                            Icons.Filled.Cameraswitch,
                            contentDescription = "Flip Camera",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0B1120).copy(alpha = 0.8f))
                    ) {
                        Icon(
                            if (state.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Sound",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0B1120).copy(alpha = 0.8f))
                    ) {
                        Icon(
                            if (state.matchPhase == PaddleSmashMatchPhase.PAUSED) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = "Pause",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Tracking status & active power-up indicators
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (state.isTouchFallback) "Touch Drag Active â€¢ Tap to Serve" else state.trackingStatus,
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val anyWide = state.paddles.any { it.wideTimerMs > 0L }
                    val anyLaser = state.paddles.any { it.laserTimerMs > 0L }
                    if (anyWide) {
                        PowerUpActiveChip("WIDE", ArcadeMint)
                    }
                    if (anyLaser) {
                        PowerUpActiveChip("LASER", ArcadeCoral)
                    }
                }
            }
        }

        // 4. Celebration Callout
        Box(modifier = Modifier.align(Alignment.Center)) {
            CelebrationOverlay(
                callout = state.activeCallout
            )
        }

        // 5. Countdown Overlay
        AnimatedVisibility(
            visible = state.matchPhase == PaddleSmashMatchPhase.COUNTDOWN,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                color = Color(0xFF0B1120).copy(alpha = 0.88f),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(2.dp, ArcadeAqua)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 36.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = state.stageName.uppercase(),
                        color = ArcadeAqua,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${state.countdownSeconds.coerceAtLeast(1)}",
                        color = Color.White,
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        // 6. Pause / Game Over / Victory Overlay
        if (state.matchPhase == PaddleSmashMatchPhase.PAUSED ||
            state.matchPhase == PaddleSmashMatchPhase.GAME_OVER ||
            state.matchPhase == PaddleSmashMatchPhase.VICTORY
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF050814).copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 380.dp)
                        .fillMaxWidth(),
                    color = Color(0xFF0F172A),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(
                        2.dp,
                        when (state.matchPhase) {
                            PaddleSmashMatchPhase.VICTORY -> ArcadeGold
                            PaddleSmashMatchPhase.GAME_OVER -> ArcadeCoral
                            else -> ArcadeAqua
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = when (state.matchPhase) {
                                PaddleSmashMatchPhase.PAUSED -> "PAUSED"
                                PaddleSmashMatchPhase.VICTORY -> "ALL 30 STAGES CLEARED!"
                                else -> "GAME OVER"
                            },
                            color = when (state.matchPhase) {
                                PaddleSmashMatchPhase.VICTORY -> ArcadeGold
                                PaddleSmashMatchPhase.GAME_OVER -> ArcadeCoral
                                else -> ArcadeAqua
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "Score: ${state.score} â€¢ Bricks: ${state.bricksBroken} â€¢ Best Combo: Ã—${state.bestCombo}",
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )

                        state.rewardSummary?.let { reward ->
                            Text(
                                text = "+${reward.totalCoinsEarned} Coins â€¢ +${reward.rewardPointsAdded} XP",
                                color = ArcadeGold,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (state.matchPhase == PaddleSmashMatchPhase.PAUSED) {
                            ArcadeActionButton(
                                text = "RESUME",
                                onClick = onTogglePause,
                                containerColor = ArcadeMint,
                                contentColor = ArcadeNavy,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        ArcadeActionButton(
                            text = "PLAY AGAIN",
                            onClick = onRematch,
                            containerColor = ArcadeAqua,
                            contentColor = ArcadeNavy,
                            icon = Icons.Filled.Refresh,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onBackToSetup,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Setup", color = Color.White)
                            }
                            OutlinedButton(
                                onClick = onBackHome,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Home, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Home", color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // 7. Camera Permission Overlay
        if (!hasCameraPermission && !state.isTouchFallback) {
            CameraPermissionOverlay(
                onRequestCamera = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onUseTouchFallback = onToggleTouchMode
            )
        }
    }
}

@Composable
private fun PowerUpActiveChip(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.22f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color)
    ) {
        Text(
            text = label,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
