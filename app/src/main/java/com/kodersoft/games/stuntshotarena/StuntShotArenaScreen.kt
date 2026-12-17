package com.kodersoft.games.stuntshotarena

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
import androidx.compose.ui.input.pointer.pointerInput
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
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeNavy

data class StuntShotArenaCallbacks(
    val onPoseFrame: (PoseSnapshot?, PoseSnapshot?) -> Unit,
    val onTouchThrow: (Float, Float) -> Unit,
    val onSkipCalibration: () -> Unit,
    val onTogglePause: () -> Unit,
    val onToggleSound: () -> Unit,
    val onRematch: () -> Unit,
    val onExitHome: () -> Unit
)

@Composable
fun StuntShotArenaScreen(
    state: StuntShotUiState,
    cameraLens: CameraLensOption,
    mirrorTracking: Boolean,
    callbacks: StuntShotArenaCallbacks
) {
    val cameraPermission = rememberCameraPermissionState()
    var permissionDismissedForTouch by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(state.phase) {
                detectTapGestures { offset ->
                    if (state.phase == StuntShotPhase.PLAYING && size.width > 0 && size.height > 0) {
                        callbacks.onTouchThrow(offset.x / size.width, offset.y / size.height)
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
                onPoseDetected = { p1 -> callbacks.onPoseFrame(p1, null) },
                p2PoseSnapshot = if (state.setup.mode.isTwoPlayer) state.p2Pose else null,
                onDualPoseDetected = if (state.setup.mode.isTwoPlayer) callbacks.onPoseFrame else null,
                modifier = Modifier.fillMaxSize().alpha(0.01f)
            )
        }
        StuntShotArenaCanvas(state = state, modifier = Modifier.fillMaxSize())
        StuntTopHud(state = state, callbacks = callbacks)
        StuntCenterOverlay(state = state, callbacks = callbacks)

        if (!cameraPermission.hasPermission && !permissionDismissedForTouch) {
            CameraPermissionOverlay(
                onGrantPermission = { cameraPermission.requestPermission() },
                onContinueTouch = { permissionDismissedForTouch = true },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun StuntTopHud(state: StuntShotUiState, callbacks: StuntShotArenaCallbacks) {
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(shape = RoundedCornerShape(14.dp), color = ArcadeNavy.copy(alpha = 0.85f), border = BorderStroke(1.dp, ArcadeAqua.copy(alpha = 0.4f))) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text(
                    if (state.setup.mode.isTwoPlayer) "P1 ${state.p1Score} | P2 ${state.p2Score}" else "SCORE ${state.p1Score}",
                    color = ArcadeGold,
                    fontWeight = FontWeight.Black
                )
                Text("Stage ${state.stageNumber}/${state.maxStages} • Shots ${state.shotsRemaining}", color = Color.White, style = MaterialTheme.typography.labelSmall)
            }
        }
        Row {
            IconButton(onClick = callbacks.onToggleSound) {
                Icon(if (state.setup.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff, contentDescription = "Sound", tint = Color.White)
            }
            IconButton(onClick = callbacks.onTogglePause) {
                Icon(if (state.phase == StuntShotPhase.PAUSED) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = "Pause", tint = Color.White)
            }
            IconButton(onClick = callbacks.onExitHome) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Exit", tint = Color.White)
            }
        }
    }
}

@Composable
private fun StuntCenterOverlay(state: StuntShotUiState, callbacks: StuntShotArenaCallbacks) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (state.phase) {
            StuntShotPhase.CALIBRATING -> Surface(shape = RoundedCornerShape(20.dp), color = ArcadeNavy.copy(alpha = 0.9f), border = BorderStroke(1.dp, ArcadeAqua)) {
                Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("LINE UP THE TRICKSHOT", color = ArcadeGold, fontWeight = FontWeight.Black)
                    Text("Aim with your arm & throw, or tap anywhere to launch!", color = Color.White)
                    LinearProgressIndicator(progress = { state.calibrationProgress }, modifier = Modifier.fillMaxWidth(0.7f))
                    OutlinedButton(onClick = callbacks.onSkipCalibration) { Text("Start Now (Touch)", color = Color.White) }
                }
            }
            StuntShotPhase.COUNTDOWN -> Text(state.countdownSec.toString(), fontSize = 84.sp, fontWeight = FontWeight.Black, color = ArcadeGold)
            StuntShotPhase.PLAYING -> state.calloutText?.let {
                Surface(shape = RoundedCornerShape(14.dp), color = ArcadeNavy.copy(alpha = 0.72f)) {
                    Text(it, color = ArcadeGold, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                }
            }
            StuntShotPhase.PAUSED -> Surface(shape = RoundedCornerShape(20.dp), color = ArcadeNavy.copy(alpha = 0.92f)) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("PAUSED", color = ArcadeGold, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall)
                    Button(onClick = callbacks.onTogglePause) { Text("Resume") }
                    OutlinedButton(onClick = callbacks.onExitHome) { Text("Exit", color = Color.White) }
                }
            }
            StuntShotPhase.GAME_OVER -> Surface(shape = RoundedCornerShape(22.dp), color = ArcadeNavy.copy(alpha = 0.94f), border = BorderStroke(2.dp, ArcadeGold)) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ARENA COMPLETE!", color = ArcadeGold, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall)
                    Text("Score: ${state.p1Score} • Best: ${state.bestScore}", color = Color.White, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = callbacks.onRematch, colors = ButtonDefaults.buttonColors(containerColor = ArcadeGold, contentColor = ArcadeNavy)) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Text(" Rematch", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = callbacks.onExitHome) { Text("Home", color = Color.White) }
                    }
                }
            }
        }
    }
}
