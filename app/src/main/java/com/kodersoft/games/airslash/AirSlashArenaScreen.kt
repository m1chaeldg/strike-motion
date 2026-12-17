package com.kodersoft.games.airslash

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kodersoft.games.airslash.AirSlashMatchPhase
import com.kodersoft.games.airslash.AirSlashPlayerState
import com.kodersoft.games.airslash.AirSlashUiState
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.motion.PoseCameraView
import com.kodersoft.core.motion.rememberCameraPermissionState
import com.kodersoft.core.ui.screens.CameraPermissionOverlay
import com.kodersoft.games.airslash.AirSlashArenaCanvas
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import kotlinx.coroutines.delay

@Composable
fun AirSlashArenaScreen(
    state: AirSlashUiState,
    settings: AppSettings = AppSettings(),
    onSinglePoseDetected: (PoseSnapshot?) -> Unit,
    onDualPoseDetected: (PoseSnapshot?, PoseSnapshot?) -> Unit,
    onCameraError: (String) -> Unit,
    onAspectRatioChanged: (Float) -> Unit,
    onSkipCalibration: () -> Unit,
    onTogglePause: () -> Unit,
    onRestart: () -> Unit,
    onFlipCamera: () -> Unit,
    onToggleSound: () -> Unit,
    onUpdateMenuHover: (Map<String, Pair<Pair<Float, Float>, Pair<Float, Float>>>, (String) -> Unit) -> Unit,
    onExit: () -> Unit
) {
    LaunchedEffect(state.matchPhase) {
        if (state.matchPhase == AirSlashMatchPhase.PAUSED || state.matchPhase == AirSlashMatchPhase.RESULTS) {
            val bounds = mapOf(
                "primary" to ((0.25f to 0.50f) to (0.75f to 0.63f)),
                "exit" to ((0.25f to 0.66f) to (0.75f to 0.79f))
            )
            while (true) {
                onUpdateMenuHover(bounds) { id ->
                    when (id) {
                        "primary" -> if (state.matchPhase == AirSlashMatchPhase.PAUSED) onTogglePause() else onRestart()
                        "exit" -> onExit()
                    }
                }
                delay(16L)
            }
        }
    }

    val cameraPermission = rememberCameraPermissionState()
    var permissionDismissedForTouch by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                if (size.height > 0) {
                    onAspectRatioChanged(size.width.toFloat() / size.height.toFloat())
                }
            }
    ) {
        // Live camera background (subtle) + ML Kit pose detection
        if (cameraPermission.hasPermission) {
            PoseCameraView(
                cameraLens = settings.cameraLens,
                mirrorTracking = settings.mirrorTracking,
                activeHandedness = Handedness.RIGHT,
                trackingPhase = TrackingPhase.READY_POSE,
                poseSnapshot = state.p1Pose,
                onPoseDetected = onSinglePoseDetected,
                onCameraError = onCameraError,
                dualPlayerSplitTracking = state.setup.playerCount == 2,
                p2PoseSnapshot = state.p2Pose,
                onDualPoseDetected = onDualPoseDetected,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.32f)
            )
        }

        // Rhythm Highway / 2D Catch Plane
        AirSlashArenaCanvas(
            setup = state.setup,
            songTimeSec = state.songTimeSec,
            p1 = state.p1,
            p2 = state.p2,
            modifier = Modifier.fillMaxSize()
        )

        // Top HUD
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            PlayerHudPill(
                player = state.p1,
                showCalories = state.setup.showCalorieCounter,
                accent = ArcadeAqua,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onFlipCamera) {
                    Icon(Icons.Filled.Cameraswitch, contentDescription = "Flip camera", tint = Color.White)
                }
                IconButton(onClick = onToggleSound) {
                    Icon(
                        if (state.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "Sound",
                        tint = Color.White
                    )
                }
                IconButton(onClick = onTogglePause) {
                    Icon(
                        if (state.matchPhase == AirSlashMatchPhase.PAUSED) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = "Pause",
                        tint = Color.White
                    )
                }
            }
            state.p2?.let { p2 ->
                PlayerHudPill(
                    player = p2,
                    showCalories = state.setup.showCalorieCounter,
                    accent = ArcadeCoral,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Camera permission / Calibration Overlay
        if (!cameraPermission.hasPermission && !permissionDismissedForTouch && state.matchPhase == AirSlashMatchPhase.CALIBRATING) {
            CameraPermissionOverlay(
                onRequestCamera = { cameraPermission.requestPermission() },
                onUseTouchFallback = {
                    permissionDismissedForTouch = true
                    onSkipCalibration()
                }
            )
        } else if (state.matchPhase == AirSlashMatchPhase.CALIBRATING) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.52f))
                    .padding(24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ArcadeNavy.copy(alpha = 0.94f),
                    border = BorderStroke(2.dp, ArcadeAqua)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(22.dp)
                    ) {
                        Text(
                            "BODY CALIBRATION",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = ArcadeAqua
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            state.p1.calibration.hintText,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { state.p1.calibration.progress },
                            color = ArcadeGold,
                            trackColor = Color.White.copy(alpha = 0.15f),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedButton(onClick = onSkipCalibration) {
                            Text("Skip Calibration", color = ArcadeGold)
                        }
                    }
                }
            }
        }

        // Countdown Overlay
        if (state.matchPhase == AirSlashMatchPhase.COUNTDOWN) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    text = state.countdownSec.toString(),
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = ArcadeGold
                )
            }
        }

        // Pause / Results Overlay
        if (state.matchPhase == AirSlashMatchPhase.PAUSED || state.matchPhase == AirSlashMatchPhase.RESULTS) {
            val isResults = state.matchPhase == AirSlashMatchPhase.RESULTS
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.68f))
                    .navigationBarsPadding()
                    .padding(24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ArcadeNavy.copy(alpha = 0.96f),
                    border = BorderStroke(2.dp, if (isResults) ArcadeGold else ArcadeAqua),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(22.dp)
                    ) {
                        Text(
                            text = if (isResults) "SONG COMPLETE!" else "PAUSED",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isResults) ArcadeGold else ArcadeAqua
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (isResults) {
                            PlayerResultSummary(state.p1)
                            state.p2?.let {
                                Spacer(modifier = Modifier.height(8.dp))
                                PlayerResultSummary(it)
                            }
                            state.lastMatchReward?.let { reward ->
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    "+${reward.totalCoinsEarned} StrikeCoins",
                                    color = ArcadeGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = if (isResults) onRestart else onTogglePause,
                            colors = ButtonDefaults.buttonColors(containerColor = ArcadeMint, contentColor = ArcadeNavy),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(if (isResults) Icons.Filled.Refresh else Icons.Filled.PlayArrow, contentDescription = null)
                            Text(if (isResults) "  PLAY AGAIN" else "  RESUME", fontWeight = FontWeight.ExtraBold)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onExit,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = Color.White)
                            Text("  EXIT TO HOME", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerHudPill(
    player: AirSlashPlayerState,
    showCalories: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ArcadeNavy.copy(alpha = 0.82f),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(player.playerName, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                Text("${player.multiplier}x", color = ArcadeGold, fontWeight = FontWeight.ExtraBold)
            }
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("${player.score}", color = accent, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${player.combo} COMBO â€¢ ${String.format("%.0f%%", player.accuracyPercent)}",
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelSmall
                )
            }
            if (showCalories) {
                Text(
                    "${String.format("%.1f", player.caloriesBurned)} kcal",
                    color = ArcadeMint,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun PlayerResultSummary(player: AirSlashPlayerState) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.06f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(12.dp)
        ) {
            Column {
                Text(player.playerName, color = Color.White, fontWeight = FontWeight.Bold)
                Text(
                    "Score ${player.score} â€¢ Max Combo ${player.maxCombo}",
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "P:${player.perfectCount}  G:${player.greatCount}  OK:${player.goodCount}  M:${player.missCount}",
                    color = ArcadeAqua,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Text(
                text = player.rank.label,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = player.rank.color
            )
        }
    }
}
