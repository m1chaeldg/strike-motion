package com.kodersoft.games.bonkburrow

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kodersoft.core.model.CameraLensOption
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.motion.PoseCameraView
import com.kodersoft.core.motion.rememberCameraPermissionState
import com.kodersoft.core.ui.screens.CameraPermissionOverlay
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy

@Composable
fun BonkBurrowArenaScreen(
    state: BonkBurrowUiState,
    liveArFrame: ImageBitmap?,
    cameraLens: CameraLensOption,
    mirrorTracking: Boolean,
    onPoseDetected: (PoseSnapshot?, PoseSnapshot?) -> Unit,
    onLiveArFrame: (ImageBitmap?) -> Unit,
    onArenaSizeChanged: (Int, Int) -> Unit,
    onTouchBonk: (Float, Float) -> Unit,
    onSkipCalibration: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleBackdrop: () -> Unit,
    onRematch: () -> Unit,
    onExitHome: () -> Unit
) {
    val cameraPermission = rememberCameraPermissionState()
    var permissionDismissedForTouch by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { onArenaSizeChanged(it.width, it.height) }
            .pointerInput(state.phase) {
                detectTapGestures { offset ->
                    if (state.phase == BonkBurrowPhase.PLAYING && size.width > 0 && size.height > 0) {
                        onTouchBonk(
                            (offset.x / size.width.toFloat()).coerceIn(0f, 1f),
                            (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                        )
                    }
                }
            }
    ) {
        if (cameraPermission.hasPermission) {
            PoseCameraView(
                cameraLens = cameraLens,
                mirrorTracking = mirrorTracking,
                activeHandedness = Handedness.RIGHT,
                trackingPhase = TrackingPhase.READY_POSE,
                poseSnapshot = state.p1Pose,
                onPoseDetected = { pose -> onPoseDetected(pose, null) },
                dualPlayerSplitTracking = state.setup.gameMode == BonkBurrowGameMode.COMPETITIVE_2P,
                p2Handedness = Handedness.RIGHT,
                p2TrackingPhase = TrackingPhase.READY_POSE,
                p2PoseSnapshot = state.p2Pose,
                onDualPoseDetected = onPoseDetected,
                showSkeletonOverlay = false,
                emitLiveFrames = state.setup.backdrop == BonkBurrowBackdrop.LIVE_AR,
                onLiveFrame = onLiveArFrame,
                modifier = Modifier
                    .size(1.dp)
                    .alpha(0f)
            )
        }

        BonkBurrowArenaCanvas(
            state = state,
            liveArFrame = liveArFrame,
            modifier = Modifier.fillMaxSize()
        )

        // Top HUD + Countdown bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.70f)
                ) {
                    val scoreText = if (state.setup.gameMode == BonkBurrowGameMode.COMPETITIVE_2P) {
                        "${state.setup.player1Name}: ${state.p1Score}  •  ${state.setup.player2Name}: ${state.p2Score}"
                    } else {
                        "SCORE ${state.p1Score}  •  COMBO x${state.p1Combo}"
                    }
                    Text(
                        text = scoreText,
                        color = ArcadeGold,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onToggleBackdrop) {
                        Icon(Icons.Filled.Cameraswitch, contentDescription = "Toggle AR", tint = Color.White)
                    }
                    IconButton(onClick = onToggleSound) {
                        Icon(
                            if (state.setup.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Sound",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = onTogglePause) {
                        Icon(
                            if (state.phase == BonkBurrowPhase.PAUSED) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = "Pause",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = onExitHome) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Exit", tint = Color.White)
                    }
                }
            }

            if (state.setup.gameMode.durationSec != null) {
                val total = state.setup.gameMode.durationSec.toFloat().coerceAtLeast(1f)
                LinearProgressIndicator(
                    progress = { (state.timeRemainingSec / total).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = if (state.timeRemainingSec <= 10f) ArcadeCoral else ArcadeMint,
                    trackColor = Color.White.copy(alpha = 0.2f)
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = "MISSES ${state.misses} / ${state.maxMisses}",
                        color = if (state.misses >= 3) ArcadeCoral else Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Camera permission / Calibration overlay
        if (!cameraPermission.hasPermission && !permissionDismissedForTouch && state.phase == BonkBurrowPhase.CALIBRATING) {
            CameraPermissionOverlay(
                onRequestCamera = { cameraPermission.requestPermission() },
                onUseTouchFallback = {
                    permissionDismissedForTouch = true
                    onSkipCalibration()
                }
            )
        } else if (state.phase == BonkBurrowPhase.CALIBRATING) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Black.copy(alpha = 0.84f),
                    border = BorderStroke(2.dp, ArcadeAqua),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("FRAMING CHECK (3s)", color = ArcadeAqua, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)
                        Text(state.calibrationHint, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(
                            progress = { state.calibrationProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp),
                            color = ArcadeGold,
                            trackColor = Color.White.copy(alpha = 0.2f)
                        )
                        OutlinedButton(onClick = onSkipCalibration) {
                            Text("Skip & Play (Touch / Camera)", color = Color.White)
                        }
                    }
                }
            }
        }

        // Countdown / Banner overlay
        if (state.phase == BonkBurrowPhase.COUNTDOWN || state.bannerText != null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = state.bannerText ?: state.countdownSec.toString(),
                    color = ArcadeGold,
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        // Paused overlay
        if (state.phase == BonkBurrowPhase.PAUSED) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Black.copy(alpha = 0.85f),
                    border = BorderStroke(2.dp, ArcadeGold)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("PAUSED", color = ArcadeGold, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall)
                        Button(onClick = onTogglePause) { Text("Resume") }
                        OutlinedButton(onClick = onExitHome) { Text("Back to Hub", color = Color.White) }
                    }
                }
            }
        }

        // Game Over overlay
        if (state.phase == BonkBurrowPhase.GAME_OVER) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xEE101824),
                    border = BorderStroke(2.dp, ArcadeGold),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("BURROW COMPLETE!", color = ArcadeGold, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall)
                        if (state.setup.gameMode == BonkBurrowGameMode.COMPETITIVE_2P) {
                            val winner = when {
                                state.p1Score > state.p2Score -> "${state.setup.player1Name} Wins!"
                                state.p2Score > state.p1Score -> "${state.setup.player2Name} Wins!"
                                else -> "Tie Game!"
                            }
                            Text(winner, color = ArcadeMint, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                            Text("${state.setup.player1Name}: ${state.p1Score}  •  ${state.setup.player2Name}: ${state.p2Score}", color = Color.White)
                        } else {
                            Text("Final Score: ${state.p1Score}", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                            Text("Best Combo: ${state.p1BestCombo}  •  Critters Bonked: ${state.p1Bonks}", color = Color.White.copy(alpha = 0.8f))
                        }
                        Text("High Score: ${state.bestScore}", color = ArcadeAqua, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = onRematch,
                                colors = ButtonDefaults.buttonColors(containerColor = ArcadeGold, contentColor = ArcadeNavy)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Text("Play Again", modifier = Modifier.padding(start = 6.dp), fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = onExitHome) {
                                Text("Home", color = Color.White)
                            }
                        }
                        if (state.setup.handsFreeMenuNav) {
                            Text(
                                "Raise hand overhead to Rematch • T-Pose to Exit",
                                color = Color.White.copy(alpha = 0.65f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}
