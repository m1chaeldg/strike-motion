package com.kodersoft.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kodersoft.model.Handedness
import com.kodersoft.model.JuglrMatchPhase
import com.kodersoft.model.JuglrUiState
import com.kodersoft.model.PoseSnapshot
import com.kodersoft.model.TrackingPhase
import com.kodersoft.motion.PoseCameraView
import com.kodersoft.ui.components.JuglrArenaCanvas
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeBerry
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.ArcadeMint
import com.kodersoft.ui.theme.ArcadeNavy
import kotlinx.coroutines.delay

@Composable
fun JuglrArenaScreen(
    state: JuglrUiState,
    onPoseDetected: (PoseSnapshot?) -> Unit,
    onTouchBump: (Float, Float) -> Unit,
    onAspectRatioChanged: (Float) -> Unit,
    onSkipCalibration: () -> Unit,
    onTogglePause: () -> Unit,
    onRestart: () -> Unit,
    onFlipCamera: () -> Unit,
    onToggleSound: () -> Unit,
    onUpdateMenuHover: (Map<String, Pair<Pair<Float, Float>, Pair<Float, Float>>>, (String) -> Unit) -> Unit,
    onExit: () -> Unit
) {
    // Poll gesture menu hover while paused or on game over
    LaunchedEffect(state.matchPhase) {
        if (state.matchPhase == JuglrMatchPhase.PAUSED || state.matchPhase == JuglrMatchPhase.GAME_OVER) {
            val bounds = mapOf(
                "primary" to ((0.25f to 0.48f) to (0.75f to 0.62f)),
                "exit" to ((0.25f to 0.65f) to (0.75f to 0.78f))
            )
            while (true) {
                onUpdateMenuHover(bounds) { triggeredId ->
                    when (triggeredId) {
                        "primary" -> if (state.matchPhase == JuglrMatchPhase.PAUSED) onTogglePause() else onRestart()
                        "exit" -> onExit()
                    }
                }
                delay(16L)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy)
    ) {
        // Mirrored Live Camera + Pose Detection
        PoseCameraView(
            cameraLens = state.cameraLens,
            mirrorTracking = state.mirrorTracking,
            activeHandedness = Handedness.RIGHT,
            trackingPhase = TrackingPhase.READY_POSE,
            poseSnapshot = state.poseSnapshot,
            onPoseDetected = onPoseDetected,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle dark scrim for crisp arcade contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ArcadeNavy.copy(alpha = 0.24f))
        )

        // Gameplay Canvas
        JuglrArenaCanvas(
            theme = state.setup.arenaTheme,
            objects = state.objects,
            colliders = state.colliders,
            particles = state.particles,
            floatingTexts = state.floatingTexts,
            showColliders = state.setup.showSkeletonOverlay,
            onTouchBump = onTouchBump,
            onAspectRatioChanged = onAspectRatioChanged,
            modifier = Modifier.fillMaxSize()
        )

        // HUD Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Top-Left: Score + Combo Multiplier + Phase
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ArcadeNavy.copy(alpha = 0.82f),
                border = BorderStroke(1.5.dp, ArcadeAqua.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${state.score}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        if (state.combo > 1) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ArcadeGold
                            ) {
                                Text(
                                    text = "${state.combo}x COMBO",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ArcadeNavy,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.difficultyPhase.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ArcadeAqua
                        )
                        if (state.feverRemainingSec > 0f) {
                            Text(
                                text = "2X FEVER ${state.feverRemainingSec.toInt()}s",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ArcadeBerry
                            )
                        }
                    }
                }
            }

            // Top-Right: Lives (3 Hearts) + Pause Gesture + Quick Actions
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ArcadeNavy.copy(alpha = 0.82f),
                border = BorderStroke(1.5.dp, ArcadeCoral.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeat(state.maxLives) { idx ->
                        val alive = idx < state.lives
                        Icon(
                            imageVector = if (alive) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = null,
                            tint = if (alive) ArcadeCoral else Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    if (state.overheadPauseProgress > 0.05f) {
                        CircularProgressIndicator(
                            progress = { state.overheadPauseProgress },
                            color = ArcadeGold,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(onClick = onFlipCamera, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.Cameraswitch, contentDescription = "Flip Camera", tint = Color.White)
                    }
                    IconButton(onClick = onToggleSound, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = if (state.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                            contentDescription = "Toggle Sound",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = onTogglePause, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.Pause, contentDescription = "Pause", tint = ArcadeGold)
                    }
                }
            }
        }

        // Calibration Overlay
        if (state.matchPhase == JuglrMatchPhase.CALIBRATING) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ArcadeNavy.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                // Full-body silhouette target outline
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val topY = size.height * 0.16f
                    val headR = size.height * 0.055f
                    drawCircle(
                        color = ArcadeAqua.copy(alpha = 0.65f),
                        radius = headR,
                        center = Offset(cx, topY),
                        style = Stroke(width = 5f)
                    )
                    drawLine(
                        color = ArcadeAqua.copy(alpha = 0.55f),
                        start = Offset(cx, topY + headR),
                        end = Offset(cx, size.height * 0.62f),
                        strokeWidth = 6f
                    )
                    drawLine(
                        color = ArcadeAqua.copy(alpha = 0.55f),
                        start = Offset(cx - size.height * 0.14f, size.height * 0.30f),
                        end = Offset(cx + size.height * 0.14f, size.height * 0.30f),
                        strokeWidth = 6f
                    )
                    drawLine(
                        color = ArcadeAqua.copy(alpha = 0.55f),
                        start = Offset(cx, size.height * 0.62f),
                        end = Offset(cx - size.height * 0.09f, size.height * 0.88f),
                        strokeWidth = 6f
                    )
                    drawLine(
                        color = ArcadeAqua.copy(alpha = 0.55f),
                        start = Offset(cx, size.height * 0.62f),
                        end = Offset(cx + size.height * 0.09f, size.height * 0.88f),
                        strokeWidth = 6f
                    )
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ArcadeNavy.copy(alpha = 0.90f),
                    border = BorderStroke(2.dp, ArcadeAqua),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Text(
                            text = state.calibrationHint,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { state.calibrationProgress },
                            color = ArcadeMint,
                            trackColor = Color.White.copy(alpha = 0.15f),
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(8.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(onClick = onSkipCalibration) {
                            Text("Skip Calibration", color = ArcadeGold)
                        }
                    }
                }
            }
        }

        // Pause / Game Over Overlay with 1.2s Hand-Hover Gesture Buttons
        if (state.matchPhase == JuglrMatchPhase.PAUSED || state.matchPhase == JuglrMatchPhase.GAME_OVER) {
            val isGameOver = state.matchPhase == JuglrMatchPhase.GAME_OVER
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ArcadeNavy.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(2.dp, if (isGameOver) ArcadeCoral else ArcadeGold),
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth(0.85f)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = if (isGameOver) "GAME OVER" else "PAUSED",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isGameOver) ArcadeCoral else ArcadeGold
                        )
                        Text(
                            text = "Score: ${state.score}  •  Best: ${state.bestScore}  •  Max Combo: ${state.maxCombo}x",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Tap, hover hand, or use overhead / T-pose gestures",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        if (isGameOver) {
                            HandsFreePostGamePrompt(
                                overheadProgress = state.overheadRematchProgress,
                                exitHomeProgress = state.exitHomeHoldProgress
                            )
                        } else {
                            OverheadHoldBadge(
                                progress = state.exitHomeHoldProgress,
                                label = "Hold arms wide (T-Pose) to Exit Home"
                            )
                        }

                        GestureHoverButton(
                            label = if (isGameOver) "RETRY" else "RESUME",
                            icon = if (isGameOver) Icons.Filled.Refresh else Icons.Filled.PlayArrow,
                            containerColor = ArcadeMint,
                            contentColor = ArcadeNavy,
                            hoverProgress = if (state.hoveredButtonId == "primary") state.hoverProgress else 0f,
                            onClick = { if (isGameOver) onRestart() else onTogglePause() }
                        )

                        GestureHoverButton(
                            label = "EXIT",
                            icon = Icons.AutoMirrored.Filled.ExitToApp,
                            containerColor = ArcadeCoral,
                            contentColor = Color.White,
                            hoverProgress = if (state.hoveredButtonId == "exit") state.hoverProgress else 0f,
                            onClick = onExit
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GestureHoverButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    contentColor: Color,
    hoverProgress: Float,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        if (hoverProgress > 0.02f) {
            CircularProgressIndicator(
                progress = { hoverProgress },
                color = contentColor,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .size(22.dp)
                    .background(Color.Transparent, CircleShape)
            )
            Spacer(modifier = Modifier.width(10.dp))
        } else {
            Icon(imageVector = icon, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = label, fontWeight = FontWeight.ExtraBold)
    }
}
