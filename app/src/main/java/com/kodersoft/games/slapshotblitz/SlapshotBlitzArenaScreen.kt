package com.kodersoft.games.slapshotblitz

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

data class SlapshotArenaCallbacks(
    val onPoseFrame: (PoseSnapshot?, PoseSnapshot?) -> Unit,
    val onTouchShot: (Float, Float) -> Unit,
    val onSkipCalibration: () -> Unit,
    val onTogglePause: () -> Unit,
    val onToggleSound: () -> Unit,
    val onRematch: () -> Unit,
    val onExitHome: () -> Unit
)

@Composable
fun SlapshotBlitzArenaScreen(
    state: SlapshotBlitzUiState,
    cameraLens: CameraLensOption,
    mirrorTracking: Boolean,
    callbacks: SlapshotArenaCallbacks
) {
    val cameraPermission = rememberCameraPermissionState()
    var permissionDismissedForTouch by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(state.phase) {
                detectTapGestures { offset ->
                    if (state.phase == SlapshotBlitzPhase.PLAYING && size.width > 0 && size.height > 0) {
                        callbacks.onTouchShot(offset.x / size.width, offset.y / size.height)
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

        SlapshotBlitzArenaCanvas(state = state, modifier = Modifier.fillMaxSize())
        ArenaTopHud(state = state, callbacks = callbacks)
        ArenaCenterBanner(state = state, callbacks = callbacks)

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
private fun ArenaTopHud(state: SlapshotBlitzUiState, callbacks: SlapshotArenaCallbacks) {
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
                val scoreLabel = if (state.setup.mode.isTwoPlayer) {
                    "P1 ${state.p1Score}  |  P2 ${state.p2Score}"
                } else {
                    "SCORE ${state.p1Score}  •  GOALS ${state.p1Goals}"
                }
                Text(scoreLabel, color = ArcadeGold, fontWeight = FontWeight.Black)
                Text(
                    "${state.timeRemainingSec.toInt()}s  •  ${state.lastShotMph} MPH  •  Wave ${state.wave}",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall
                )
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
                    if (state.phase == SlapshotBlitzPhase.PAUSED) Icons.Default.PlayArrow else Icons.Default.Pause,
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
private fun ArenaCenterBanner(state: SlapshotBlitzUiState, callbacks: SlapshotArenaCallbacks) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (state.phase) {
            SlapshotBlitzPhase.CALIBRATING -> CalibrationCard(state.calibrationProgress, callbacks.onSkipCalibration)
            SlapshotBlitzPhase.COUNTDOWN -> Text(
                state.countdownSec.toString(),
                fontSize = 84.sp,
                fontWeight = FontWeight.Black,
                color = ArcadeGold
            )
            SlapshotBlitzPhase.PLAYING -> state.calloutText?.let {
                Surface(shape = RoundedCornerShape(14.dp), color = ArcadeNavy.copy(alpha = 0.72f)) {
                    Text(
                        it,
                        color = ArcadeGold,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
            SlapshotBlitzPhase.PAUSED -> PausedCard(callbacks)
            SlapshotBlitzPhase.GAME_OVER -> GameOverCard(state, callbacks)
        }
    }
}

@Composable
private fun CalibrationCard(progress: Float, onSkip: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ArcadeNavy.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, ArcadeAqua)
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("STEP INTO THE RINK", color = ArcadeGold, fontWeight = FontWeight.Black)
            Text("Swing low-to-high to shoot or tap the net!", color = Color.White)
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(0.7f))
            OutlinedButton(onClick = onSkip) { Text("Start Now (Touch)", color = Color.White) }
        }
    }
}

@Composable
private fun PausedCard(callbacks: SlapshotArenaCallbacks) {
    Surface(shape = RoundedCornerShape(20.dp), color = ArcadeNavy.copy(alpha = 0.92f)) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("PAUSED", color = ArcadeGold, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall)
            Button(onClick = callbacks.onTogglePause) { Text("Resume") }
            OutlinedButton(onClick = callbacks.onExitHome) { Text("Exit", color = Color.White) }
        }
    }
}

@Composable
private fun GameOverCard(state: SlapshotBlitzUiState, callbacks: SlapshotArenaCallbacks) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ArcadeNavy.copy(alpha = 0.94f),
        border = BorderStroke(2.dp, ArcadeGold)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("FINAL HORN!", color = ArcadeGold, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall)
            if (state.setup.mode.isTwoPlayer) {
                Text("P1: ${state.p1Score}  •  P2: ${state.p2Score}", color = Color.White, fontWeight = FontWeight.Bold)
            } else {
                Text("Score: ${state.p1Score}  •  Goals: ${state.p1Goals}", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Text("Best: ${state.bestScore}", color = ArcadeAqua)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = callbacks.onRematch,
                    colors = ButtonDefaults.buttonColors(containerColor = ArcadeGold, contentColor = ArcadeNavy)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Text(" Rematch", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = callbacks.onExitHome) { Text("Home", color = Color.White) }
            }
        }
    }
}
