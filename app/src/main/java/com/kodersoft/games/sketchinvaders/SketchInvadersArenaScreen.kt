package com.kodersoft.games.sketchinvaders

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
import com.kodersoft.core.ui.theme.ArcadeNavy

@Composable
fun SketchInvadersArenaScreen(
    state: SketchUiState,
    liveArFrame: ImageBitmap?,
    cameraLens: CameraLensOption,
    mirrorTracking: Boolean,
    onPoseDetected: (PoseSnapshot?, PoseSnapshot?) -> Unit,
    onLiveArFrame: (ImageBitmap?) -> Unit,
    onArenaSizeChanged: (Int, Int) -> Unit,
    onTouchControl: (Float) -> Unit,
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
                    if (state.phase == SketchPhase.PLAYING && size.width > 0) {
                        onTouchControl((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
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
                onPoseDetected = { p -> onPoseDetected(p, null) },
                dualPlayerSplitTracking = state.setup.gameMode == SketchGameMode.COOP_2P,
                p2Handedness = Handedness.RIGHT,
                p2TrackingPhase = TrackingPhase.READY_POSE,
                p2PoseSnapshot = state.p2Pose,
                onDualPoseDetected = onPoseDetected,
                showSkeletonOverlay = false,
                emitLiveFrames = state.setup.backdrop == SketchBackdrop.LIVE_AR,
                onLiveFrame = onLiveArFrame,
                modifier = Modifier.size(1.dp).alpha(0f)
            )
        }

        SketchInvadersArenaCanvas(state = state, liveArFrame = liveArFrame, modifier = Modifier.fillMaxSize())

        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.78f)) {
                Text(
                    text = "WAVE ${state.wave}  •  SCORE ${state.score}  •  ♥ ${state.lives}",
                    color = ArcadeGold,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.72f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onToggleBackdrop) { Icon(Icons.Filled.Cameraswitch, contentDescription = "Toggle AR", tint = Color.White) }
                    IconButton(onClick = onToggleSound) {
                        Icon(if (state.setup.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff, contentDescription = "Sound", tint = Color.White)
                    }
                    IconButton(onClick = onTogglePause) {
                        Icon(if (state.phase == SketchPhase.PAUSED) Icons.Filled.PlayArrow else Icons.Filled.Pause, contentDescription = "Pause", tint = Color.White)
                    }
                    IconButton(onClick = onExitHome) { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Exit", tint = Color.White) }
                }
            }
        }

        if (!cameraPermission.hasPermission && !permissionDismissedForTouch && state.phase == SketchPhase.CALIBRATING) {
            CameraPermissionOverlay(
                onRequestCamera = { cameraPermission.requestPermission() },
                onUseTouchFallback = {
                    permissionDismissedForTouch = true
                    onSkipCalibration()
                }
            )
        } else if (state.phase == SketchPhase.CALIBRATING) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Surface(shape = RoundedCornerShape(22.dp), color = Color.Black.copy(alpha = 0.85f), border = BorderStroke(2.dp, ArcadeAqua), modifier = Modifier.padding(24.dp)) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("PILOT CHECK (3s)", color = ArcadeAqua, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)
                        Text(state.calibrationHint, color = Color.White)
                        LinearProgressIndicator(progress = { state.calibrationProgress }, modifier = Modifier.fillMaxWidth().height(10.dp), color = ArcadeGold)
                        OutlinedButton(onClick = onSkipCalibration) { Text("Skip & Play", color = Color.White) }
                    }
                }
            }
        }

        if (state.phase == SketchPhase.COUNTDOWN) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("${state.countdownSec}", color = ArcadeCoral, fontSize = 72.sp, fontWeight = FontWeight.Black)
            }
        }

        if (state.phase == SketchPhase.PAUSED) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Surface(shape = RoundedCornerShape(22.dp), color = Color.Black.copy(alpha = 0.85f), border = BorderStroke(2.dp, ArcadeGold)) {
                    Column(modifier = Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("PAUSED", color = ArcadeGold, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall)
                        Button(onClick = onTogglePause) { Text("Resume") }
                        OutlinedButton(onClick = onExitHome) { Text("Back to Hub", color = Color.White) }
                    }
                }
            }
        }

        if (state.phase == SketchPhase.GAME_OVER) {
            Box(modifier = Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.Center) {
                Surface(shape = RoundedCornerShape(24.dp), color = Color(0xEE1A237E), border = BorderStroke(2.dp, ArcadeGold), modifier = Modifier.padding(24.dp)) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("GAME OVER!", color = ArcadeGold, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall)
                        Text("Wave ${state.wave}  •  Score: ${state.score}", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        Text("High Score: ${state.bestScore}", color = ArcadeAqua, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(onClick = onRematch, colors = ButtonDefaults.buttonColors(containerColor = ArcadeGold, contentColor = ArcadeNavy)) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Text("Play Again", modifier = Modifier.padding(start = 6.dp), fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = onExitHome) { Text("Home", color = Color.White) }
                        }
                    }
                }
            }
        }
    }
}
