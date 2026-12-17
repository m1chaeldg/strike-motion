package com.kodersoft.games.skyglider

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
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
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy

@Composable
fun SkyGliderArenaScreen(
    state: SkyGliderUiState,
    cameraLens: CameraLensOption,
    mirrorTracking: Boolean,
    onPoseDetected: (PoseSnapshot?) -> Unit,
    onTouchSteer: (Float, Float) -> Unit,
    onSkipCalibration: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleSound: () -> Unit,
    onRematch: () -> Unit,
    onExitHome: () -> Unit
) {
    val cameraPermission = rememberCameraPermissionState()
    var permissionDismissedForTouch by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(state.phase) {
                detectTapGestures { offset ->
                    if (state.phase == SkyGliderPhase.PLAYING && size.width > 0 && size.height > 0) {
                        onTouchSteer(offset.x / size.width, offset.y / size.height)
                    }
                }
            }
            .pointerInput(state.phase) {
                detectDragGestures { change, _ ->
                    if (state.phase == SkyGliderPhase.PLAYING && size.width > 0 && size.height > 0) {
                        onTouchSteer(change.position.x / size.width, change.position.y / size.height)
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
                onPoseDetected = onPoseDetected,
                modifier = Modifier.fillMaxSize().alpha(0.01f)
            )
        }

        SkyGliderArenaCanvas(state = state, modifier = Modifier.fillMaxSize())

        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(14.dp), color = Color.Black.copy(alpha = 0.65f)) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(
                        "SCORE ${state.p1.score} • RINGS ${state.p1.ringsCleared}",
                        color = ArcadeGold,
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        "SPEED ${state.p1.speedKts.toInt()} KTS • COMBO x${1 + state.p1.combo.coerceAtMost(8) / 2}",
                        color = ArcadeAqua,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(12.dp), color = Color.Black.copy(alpha = 0.65f)) {
                    val tailText = if (state.setup.gameMode == SkyGliderMode.TIME_TRIAL) {
                        "${state.elapsedSec.toInt()}s"
                    } else {
                        "${state.timeRemainingSec.toInt()}s"
                    }
                    Text(tailText, color = ArcadeMint, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                }
                IconButton(onClick = onToggleSound) {
                    Icon(if (state.setup.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff, contentDescription = "Sound", tint = Color.White)
                }
                IconButton(onClick = onTogglePause) {
                    Icon(if (state.phase == SkyGliderPhase.PAUSED) Icons.Filled.PlayArrow else Icons.Filled.Pause, contentDescription = "Pause", tint = Color.White)
                }
            }
        }

        state.calloutText?.let { callout ->
            if (state.phase == SkyGliderPhase.PLAYING) {
                Surface(
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 92.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, ArcadeGold)
                ) {
                    Text(callout, color = ArcadeGold, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                }
            }
        }

        when (state.phase) {
            SkyGliderPhase.CALIBRATING -> {
                if (!cameraPermission.hasPermission && !permissionDismissedForTouch) {
                    CameraPermissionOverlay(
                        onRequestCamera = { cameraPermission.requestPermission() },
                        onUseTouchFallback = {
                            permissionDismissedForTouch = true
                            onSkipCalibration()
                        }
                    )
                } else {
                    Surface(
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFF0B132B).copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, ArcadeAqua)
                    ) {
                        Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("WING CALIBRATION", color = ArcadeAqua, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
                            Text(state.calibrationHint, color = Color.White)
                            LinearProgressIndicator(progress = { state.calibrationProgress }, modifier = Modifier.fillMaxWidth())
                            OutlinedButton(onClick = onSkipCalibration) { Text("Skip Calibration", color = Color.White) }
                        }
                    }
                }
            }
            SkyGliderPhase.COUNTDOWN -> {
                Text(state.countdownSec.toString(), color = ArcadeGold, fontSize = 84.sp, fontWeight = FontWeight.Black, modifier = Modifier.align(Alignment.Center))
            }
            SkyGliderPhase.PAUSED -> {
                Surface(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF0B132B).copy(alpha = 0.94f)
                ) {
                    Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("FLIGHT PAUSED", color = Color.White, fontWeight = FontWeight.Black)
                        Button(onClick = onTogglePause) { Text("Resume") }
                        OutlinedButton(onClick = onExitHome) { Text("Exit", color = Color.White) }
                    }
                }
            }
            SkyGliderPhase.GAME_OVER -> {
                Surface(
                    modifier = Modifier.align(Alignment.Center).navigationBarsPadding().padding(24.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF0B132B).copy(alpha = 0.95f),
                    border = BorderStroke(2.dp, ArcadeGold)
                ) {
                    Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("FLIGHT COMPLETE!", color = ArcadeGold, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall)
                        Text("Final Score: ${state.p1.score} • Best: ${state.bestScore}", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Rings Cleared: ${state.p1.ringsCleared}", color = ArcadeAqua)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = onRematch, colors = ButtonDefaults.buttonColors(containerColor = ArcadeAqua, contentColor = ArcadeNavy)) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Text(" Fly Again", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = onExitHome) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = Color.White)
                                Text(" Home", color = Color.White)
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}
