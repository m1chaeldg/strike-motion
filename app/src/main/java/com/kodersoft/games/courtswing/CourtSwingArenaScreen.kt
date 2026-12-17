package com.kodersoft.games.courtswing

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

data class CourtSwingArenaCallbacks(
    val onPoseFrame: (PoseSnapshot?, PoseSnapshot?) -> Unit,
    val onTouchAction: (Float, Float) -> Unit,
    val onSkipCalibration: () -> Unit,
    val onTogglePause: () -> Unit,
    val onToggleSound: () -> Unit,
    val onRematch: () -> Unit,
    val onExitHome: () -> Unit
)

@Composable
fun CourtSwingArenaScreen(
    state: CourtSwingUiState,
    cameraLens: CameraLensOption,
    mirrorTracking: Boolean,
    callbacks: CourtSwingArenaCallbacks
) {
    val cameraPermission = rememberCameraPermissionState()
    var permissionDismissedForTouch by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(state.phase) {
                detectTapGestures { offset ->
                    if (state.phase == CourtSwingPhase.PLAYING && size.width > 0 && size.height > 0) {
                        callbacks.onTouchAction(offset.x / size.width, offset.y / size.height)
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
        CourtSwingArenaCanvas(state = state, modifier = Modifier.fillMaxSize())
        CourtTopHud(state = state, callbacks = callbacks)
        CourtCenterOverlay(state = state, callbacks = callbacks)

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
private fun CourtTopHud(state: CourtSwingUiState, callbacks: CourtSwingArenaCallbacks) {
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ArcadeNavy.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, ArcadeAqua.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                val scoreText = if (state.setup.mode == CourtSwingMode.RALLY_SURVIVAL) {
                    "RALLY ${state.rallyCount}  •  BEST ${state.bestRally}"
                } else {
                    "P1 ${state.tennisScoreLabel(state.p1Points)} (${state.p1Games})  |  P2 ${state.tennisScoreLabel(state.p2Points)} (${state.p2Games})"
                }
                Text(scoreText, color = ArcadeGold, fontWeight = FontWeight.Black)
                Text("${state.setup.mode.label} • Round ${state.roundNumber}", color = Color.White, style = MaterialTheme.typography.labelSmall)
            }
        }
        Row {
            IconButton(onClick = callbacks.onToggleSound) {
                Icon(
                    if (state.setup.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = "Sound",
                    tint = Color.White
                )
            }
            IconButton(onClick = callbacks.onTogglePause) {
                Icon(
                    if (state.phase == CourtSwingPhase.PAUSED) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = "Pause",
                    tint = Color.White
                )
            }
            IconButton(onClick = callbacks.onExitHome) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Exit", tint = Color.White)
            }
        }
    }
}

@Composable
private fun CourtCenterOverlay(state: CourtSwingUiState, callbacks: CourtSwingArenaCallbacks) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (state.phase) {
            CourtSwingPhase.CALIBRATING -> Surface(shape = RoundedCornerShape(20.dp), color = ArcadeNavy.copy(alpha = 0.9f), border = BorderStroke(1.dp, ArcadeAqua)) {
                Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("STEP ON COURT", color = ArcadeGold, fontWeight = FontWeight.Black)
                    Text("Move hips left/right & swing to hit!", color = Color.White)
                    LinearProgressIndicator(progress = { state.calibrationProgress }, modifier = Modifier.fillMaxWidth(0.7f))
                    OutlinedButton(onClick = callbacks.onSkipCalibration) { Text("Start Now (Touch)", color = Color.White) }
                }
            }
            CourtSwingPhase.COUNTDOWN -> Text(state.countdownSec.toString(), fontSize = 84.sp, fontWeight = FontWeight.Black, color = ArcadeGold)
            CourtSwingPhase.PLAYING -> state.calloutText?.let {
                Surface(shape = RoundedCornerShape(14.dp), color = ArcadeNavy.copy(alpha = 0.72f)) {
                    Text(it, color = ArcadeGold, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                }
            }
            CourtSwingPhase.PAUSED -> Surface(shape = RoundedCornerShape(20.dp), color = ArcadeNavy.copy(alpha = 0.92f)) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("PAUSED", color = ArcadeGold, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall)
                    Button(onClick = callbacks.onTogglePause) { Text("Resume") }
                    OutlinedButton(onClick = callbacks.onExitHome) { Text("Exit", color = Color.White) }
                }
            }
            CourtSwingPhase.GAME_OVER -> Surface(shape = RoundedCornerShape(22.dp), color = ArcadeNavy.copy(alpha = 0.94f), border = BorderStroke(2.dp, ArcadeGold)) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("MATCH COMPLETE", color = ArcadeGold, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall)
                    Text("Games: ${state.p1Games} - ${state.p2Games} • Best Rally: ${state.bestRally}", color = Color.White, fontWeight = FontWeight.Bold)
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
