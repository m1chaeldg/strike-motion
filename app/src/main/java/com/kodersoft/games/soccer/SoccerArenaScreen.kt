package com.kodersoft.games.soccer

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
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.kodersoft.core.ui.screens.HandsFreePostGamePrompt
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kodersoft.R
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.motion.PoseCameraView
import com.kodersoft.core.ui.components.ArcadeActionButton
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import kotlin.math.hypot
import com.kodersoft.core.ui.screens.CameraPermissionOverlay

@Composable
fun SoccerArenaScreen(
    state: SoccerUiState,
    settings: AppSettings,
    kickerLoadout: BowlerLoadout,
    onPoseDetected: (PoseSnapshot?) -> Unit,
    onTouchKick: (SoccerKickImpulse) -> Unit,
    onFlipCamera: () -> Unit,
    onToggleTouchMode: () -> Unit,
    onCycleFoot: () -> Unit,
    onToggleSound: () -> Unit,
    onTogglePause: () -> Unit,
    onRematch: () -> Unit,
    onOpenProShop: () -> Unit,
    onOpenPlayHistory: () -> Unit,
    onExitHome: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDismissedForTouch by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted && !state.motion.isTouchFallback) {
            permissionDismissedForTouch = true
            onToggleTouchMode()
        }
    }

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    BackHandler(enabled = state.phase != SoccerMatchPhase.MATCH_COMPLETE) {
        onTogglePause()
    }

    var dragStart by remember { mutableStateOf(Offset.Zero) }
    var dragEnd by remember { mutableStateOf(Offset.Zero) }
    var isDragging by remember { mutableStateOf(false) }

    val dragAimPreview: Pair<Float, Float>? = if (isDragging && state.phase == SoccerMatchPhase.READY_TO_KICK) {
        val dx = dragEnd.x - dragStart.x
        val dy = dragStart.y - dragEnd.y
        val aimX = (dx / 240f).coerceIn(-1.05f, 1.05f)
        val loft = (dy / 320f).coerceIn(0.15f, 0.96f)
        aimX to loft
    } else null

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Full-bleed 3D Soccer Stadium Canvas + Drag-to-Shoot Input
        SoccerArenaCanvas(
            state = state,
            kickerLoadout = kickerLoadout,
            touchDragAim = dragAimPreview,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state.phase, state.isPaused) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            dragStart = offset
                            dragEnd = offset
                            isDragging = true
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            dragEnd = change.position
                        },
                        onDragEnd = {
                            isDragging = false
                            if (state.phase == SoccerMatchPhase.READY_TO_KICK && !state.isPaused) {
                                val dx = dragEnd.x - dragStart.x
                                val dy = dragStart.y - dragEnd.y // upward swipe = positive dy
                                val dist = hypot(dx, dy)
                                if (dist >= 24f && dy > 10f) {
                                    val aimX = (dx / (size.width * 0.30f)).coerceIn(-1.08f, 1.08f)
                                    val loft = (dy / (size.height * 0.34f)).coerceIn(0.16f, 0.96f)
                                    val power = (dist / (size.height * 0.32f)).coerceIn(0.48f, 1.0f)
                                    val curl = (dx / (size.width * 0.45f)).coerceIn(-0.9f, 0.9f)
                                    onTouchKick(
                                        SoccerKickImpulse(
                                            aimX = aimX,
                                            loftNorm = loft,
                                            powerNorm = power,
                                            curlSpin = curl
                                        )
                                    )
                                }
                            }
                        },
                        onDragCancel = { isDragging = false }
                    )
                }
        )

        // 2. Top Scoreboard HUD + Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SoccerScoreboardCard(
                    state = state,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ArcadeNavy.copy(alpha = 0.88f),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        IconButton(
                            onClick = onToggleTouchMode,
                            modifier = Modifier.testTag("soccer_toggle_touch_button")
                        ) {
                            Icon(
                                imageVector = if (state.motion.isTouchFallback) Icons.Filled.TouchApp else Icons.Filled.Videocam,
                                contentDescription = stringResource(R.string.cd_toggle_touch),
                                tint = if (state.motion.isTouchFallback) ArcadeGold else ArcadeAqua
                            )
                        }
                        if (!state.motion.isTouchFallback) {
                            IconButton(
                                onClick = onFlipCamera,
                                modifier = Modifier.testTag("soccer_flip_camera_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Cameraswitch,
                                    contentDescription = stringResource(R.string.cd_flip_camera),
                                    tint = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("soccer_toggle_sound_button")
                        ) {
                            Icon(
                                imageVector = if (settings.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = stringResource(R.string.cd_toggle_sound),
                                tint = if (settings.soundEnabled) ArcadeMint else Color.White.copy(alpha = 0.6f)
                            )
                        }
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier.testTag("soccer_pause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = stringResource(R.string.cd_pause),
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Hint + Foot Toggle + Live Kick Power Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (state.isGoldenBallRound) ArcadeGold else ArcadeNavy.copy(alpha = 0.84f),
                    border = BorderStroke(
                        1.5.dp,
                        if (state.isGoldenBallRound) Color.White else Color.White.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                            contentDescription = null,
                            tint = if (state.isGoldenBallRound) ArcadeNavy else ArcadeMint,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (state.motion.isTouchFallback) {
                                state.statusHint
                            } else if (state.phase == SoccerMatchPhase.READY_TO_KICK) {
                                state.motion.framingHint
                            } else {
                                state.statusHint
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.isGoldenBallRound) ArcadeNavy else Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ArcadeNavy.copy(alpha = 0.88f),
                    border = BorderStroke(1.5.dp, ArcadeAqua),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onCycleFoot)
                        .testTag("soccer_cycle_foot_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Foot: ${state.config.preferredFoot.shortLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcadeAqua,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // 3. Camera PiP Overlay (Highlighting Ankles & Knees)
        if (hasCameraPermission && !state.motion.isTouchFallback) {
            val mappedPhase = when {
                state.phase == SoccerMatchPhase.BALL_IN_FLIGHT -> TrackingPhase.RELEASED
                state.motion.windupProgress >= 0.45f -> TrackingPhase.BACKSWING
                state.motion.isLowerBodyVisible -> TrackingPhase.READY_POSE
                state.motion.isBodyFramed -> TrackingPhase.AIMING
                else -> TrackingPhase.NO_POSE
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    2.5.dp,
                    when {
                        state.motion.windupProgress >= 0.45f -> ArcadeCoral
                        state.motion.isLowerBodyVisible -> ArcadeMint
                        state.motion.isBodyFramed -> ArcadeAqua
                        else -> ArcadeGold
                    }
                ),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 14.dp, bottom = 90.dp)
                    .size(width = 114.dp, height = 152.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    PoseCameraView(
                        cameraLens = settings.cameraLens,
                        mirrorTracking = settings.mirrorTracking,
                        activeHandedness = Handedness.RIGHT,
                        trackingPhase = mappedPhase,
                        poseSnapshot = state.motion.pose,
                        onPoseDetected = onPoseDetected,
                        highlightLegsForKick = true,
                        kickFootHint = state.config.preferredFoot,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ArcadeNavy.copy(alpha = 0.80f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 5.dp)
                    ) {
                        Text(
                            text = when {
                                !state.motion.isLowerBodyVisible -> "SHOW LEGS"
                                state.motion.isUsingKneeFallback -> "KNEE MODE"
                                else -> "ANKLE LOCK"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.motion.isLowerBodyVisible) ArcadeMint else ArcadeGold,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // 4. Bottom Live Kick Power Bar + Quick-Kick Targets
        if (state.phase != SoccerMatchPhase.MATCH_COMPLETE && !state.isPaused) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
            ) {
                if (!state.motion.isTouchFallback && state.phase == SoccerMatchPhase.READY_TO_KICK) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ArcadeNavy.copy(alpha = 0.82f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "LEG KICK METER (${state.motion.detectedFoot.shortLabel})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcadeAqua,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${(state.motion.windupProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcadeGold,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { state.motion.windupProgress.coerceIn(0f, 1f) },
                                color = if (state.motion.windupProgress >= 0.55f) ArcadeCoral else ArcadeMint,
                                trackColor = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QuickKickPill(
                        label = "Top Left",
                        color = ArcadeAqua,
                        onClick = {
                            onTouchKick(
                                SoccerKickImpulse(
                                    aimX = -0.78f,
                                    loftNorm = 0.82f,
                                    powerNorm = 0.80f,
                                    curlSpin = 0.35f
                                )
                            )
                        },
                        testTagName = "soccer_kick_top_left",
                        modifier = Modifier.weight(1f)
                    )
                    QuickKickPill(
                        label = "Low Drive",
                        color = ArcadeMint,
                        onClick = {
                            onTouchKick(
                                SoccerKickImpulse(
                                    aimX = -0.35f,
                                    loftNorm = 0.20f,
                                    powerNorm = 0.88f,
                                    curlSpin = -0.25f
                                )
                            )
                        },
                        testTagName = "soccer_kick_low",
                        modifier = Modifier.weight(1f)
                    )
                    QuickKickPill(
                        label = "POWER!",
                        color = ArcadeCoral,
                        isHighlighted = true,
                        onClick = {
                            onTouchKick(
                                SoccerKickImpulse(
                                    aimX = 0.72f,
                                    loftNorm = 0.74f,
                                    powerNorm = 0.96f,
                                    curlSpin = -0.50f
                                )
                            )
                        },
                        testTagName = "soccer_kick_power",
                        modifier = Modifier.weight(1.1f)
                    )
                    QuickKickPill(
                        label = "Top Right",
                        color = ArcadeGold,
                        onClick = {
                            onTouchKick(
                                SoccerKickImpulse(
                                    aimX = 0.80f,
                                    loftNorm = 0.84f,
                                    powerNorm = 0.82f,
                                    curlSpin = -0.35f
                                )
                            )
                        },
                        testTagName = "soccer_kick_top_right",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5. Floating Goal / Save Callout
        AnimatedVisibility(
            visible = state.callout != null && state.phase != SoccerMatchPhase.MATCH_COMPLETE,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            state.callout?.let { callout ->
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ArcadeNavy.copy(alpha = 0.92f),
                    border = BorderStroke(3.dp, callout.accentColor),
                    shadowElevation = 10.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp)
                    ) {
                        Text(
                            text = callout.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = callout.accentColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (callout.subtitle.isNotBlank()) {
                            Text(
                                text = callout.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // 6. Camera Permission Gate
        if (!hasCameraPermission && !state.motion.isTouchFallback && !permissionDismissedForTouch) {
            CameraPermissionOverlay(
                onRequestCamera = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onUseTouchFallback = {
                    permissionDismissedForTouch = true
                    onToggleTouchMode()
                }
            )
        }

        // 7. Pause Overlay
        if (state.isPaused) {
            SoccerPauseOverlay(
                onResume = onTogglePause,
                onRematch = {
                    onTogglePause()
                    onRematch()
                },
                onExitHome = onExitHome
            )
        }

        // 8. Match Complete Overlay
        if (state.phase == SoccerMatchPhase.MATCH_COMPLETE) {
            SoccerMatchCompleteOverlay(
                state = state,
                handsFreeEnabled = settings.handsFreeMode && !state.motion.isTouchFallback,
                onRematch = onRematch,
                onOpenProShop = onOpenProShop,
                onOpenPlayHistory = onOpenPlayHistory,
                onExitHome = onExitHome
            )
        }
    }
}
