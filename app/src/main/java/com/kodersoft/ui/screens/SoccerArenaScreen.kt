package com.kodersoft.ui.screens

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
import androidx.compose.material.icons.filled.DirectionsRun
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
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kodersoft.R
import com.kodersoft.model.AppSettings
import com.kodersoft.model.BowlerLoadout
import com.kodersoft.model.Handedness
import com.kodersoft.model.PoseSnapshot
import com.kodersoft.model.PreferredFoot
import com.kodersoft.model.SoccerKickImpulse
import com.kodersoft.model.SoccerMatchPhase
import com.kodersoft.model.SoccerRoundRecord
import com.kodersoft.model.SoccerUiState
import com.kodersoft.model.TrackingPhase
import com.kodersoft.motion.PoseCameraView
import com.kodersoft.ui.components.ArcadeActionButton
import com.kodersoft.ui.components.SoccerArenaCanvas
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeBerry
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeCoralDark
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.ArcadeMint
import com.kodersoft.ui.theme.ArcadeNavy
import kotlin.math.hypot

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
                                imageVector = if (settings.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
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
                            imageVector = Icons.Filled.DirectionsRun,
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

@Composable
private fun SoccerScoreboardCard(
    state: SoccerUiState,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ArcadeNavy.copy(alpha = 0.90f),
        border = BorderStroke(
            1.5.dp,
            if (state.isGoldenBallRound) ArcadeGold else Color.White.copy(alpha = 0.18f)
        ),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (state.isSuddenDeath) {
                        "SUDDEN DEATH • RD ${state.currentRound}"
                    } else if (state.isGoldenBallRound) {
                        "GOLDEN BALL (2x) • RD ${state.currentRound}/${state.totalRounds}"
                    } else {
                        "${state.config.playMode.label.uppercase()} • RD ${state.currentRound}/${state.totalRounds}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.isGoldenBallRound) ArcadeGold else ArcadeAqua,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = if (state.config.playMode.isTwoPlayer) {
                        "P1 ${state.player1Points} - ${state.player2Points} P2"
                    } else {
                        "${state.player1Points} PTS (Goal: ${state.targetWinScore})"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = ArcadeMint,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Penalty Kick Pip Strip (5 rounds)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                RoundPipRow(
                    label = state.config.player1Name.take(6),
                    records = state.player1Rounds,
                    total = state.totalRounds,
                    isActive = state.activeKickerSlot == 1
                )
                if (state.config.playMode.isTwoPlayer) {
                    Spacer(modifier = Modifier.width(6.dp))
                    RoundPipRow(
                        label = state.config.player2Name.take(6),
                        records = state.player2Rounds,
                        total = state.totalRounds,
                        isActive = state.activeKickerSlot == 2
                    )
                }
            }
        }
    }
}

@Composable
private fun RoundPipRow(
    label: String,
    records: List<SoccerRoundRecord>,
    total: Int,
    isActive: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) ArcadeGold else Color.White.copy(alpha = 0.72f),
            fontWeight = FontWeight.Bold
        )
        val pipCount = maxOf(total, records.size)
        for (i in 0 until pipCount) {
            val rec = records.getOrNull(i)
            val color = when {
                rec == null -> Color.White.copy(alpha = 0.20f)
                rec.outcome.isGoal -> if (rec.isGoldenBall) ArcadeGold else ArcadeMint
                else -> ArcadeCoral
            }
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun QuickKickPill(
    label: String,
    color: Color,
    isHighlighted: Boolean = false,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isHighlighted) color else ArcadeNavy.copy(alpha = 0.88f),
        border = BorderStroke(2.dp, color),
        shadowElevation = if (isHighlighted) 8.dp else 3.dp,
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTagName)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp)
        ) {
            if (isHighlighted) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (isHighlighted) Color.White else color,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SoccerPauseOverlay(
    onResume: () -> Unit,
    onRematch: () -> Unit,
    onExitHome: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy.copy(alpha = 0.84f))
            .padding(24.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(3.dp, ArcadeMint),
            modifier = Modifier.widthIn(max = 400.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "Shootout Paused",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(18.dp))
                ArcadeActionButton(
                    text = "Resume Shootout",
                    icon = Icons.Filled.PlayArrow,
                    containerColor = ArcadeMint,
                    rimColor = Color(0xFF0A8F5E),
                    onClick = onResume,
                    testTagName = "soccer_pause_resume"
                )
                Spacer(modifier = Modifier.height(10.dp))
                ArcadeActionButton(
                    text = "Restart Shootout",
                    icon = Icons.Filled.Refresh,
                    containerColor = ArcadeAqua,
                    rimColor = Color(0xFF0088A3),
                    onClick = onRematch,
                    testTagName = "soccer_pause_rematch"
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onExitHome,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("soccer_pause_home")
                ) {
                    Icon(Icons.Filled.Home, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Exit to Home")
                }
            }
        }
    }
}

@Composable
internal fun SoccerMatchCompleteOverlay(
    state: SoccerUiState,
    handsFreeEnabled: Boolean = true,
    isDisplayOnly: Boolean = false,
    onRematch: () -> Unit = {},
    onOpenProShop: () -> Unit = {},
    onOpenPlayHistory: () -> Unit = {},
    onExitHome: () -> Unit = {}
) {
    val playerWon = if (state.config.playMode.isTwoPlayer) {
        state.player1Points >= state.player2Points
    } else {
        state.player1Points >= state.targetWinScore
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy.copy(alpha = 0.86f))
            .padding(20.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(3.dp, if (playerWon) ArcadeGold else ArcadeCoral),
            shadowElevation = 12.dp,
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = (if (playerWon) ArcadeGold else ArcadeCoral).copy(alpha = 0.18f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (playerWon) Icons.Filled.EmojiEvents else Icons.Filled.SportsSoccer,
                            contentDescription = null,
                            tint = if (playerWon) ArcadeGold else ArcadeCoral,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (state.config.playMode.isTwoPlayer) {
                        val winner = if (state.player1Points >= state.player2Points) state.config.player1Name else state.config.player2Name
                        "$winner WINS!"
                    } else if (playerWon) {
                        "SHOOTOUT VICTORY!"
                    } else {
                        "FULL TIME!"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (playerWon) ArcadeGold else ArcadeCoral,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (state.config.playMode.isTwoPlayer) {
                        "${state.player1Points} - ${state.player2Points} Pts"
                    } else {
                        "${state.player1Points} Points • ${state.player1Goals}/${state.player1Rounds.size} Goals"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SoccerStatChip("Goals", state.player1Goals.toString(), ArcadeMint, Modifier.weight(1f))
                    SoccerStatChip("Top Bins", state.topBinGoals.toString(), ArcadeGold, Modifier.weight(1f))
                    SoccerStatChip("Power", state.powerGoals.toString(), ArcadeCoral, Modifier.weight(1f))
                }

                state.lastMatchReward?.let { reward ->
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ArcadeGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.5.dp, ArcadeGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MonetizationOn,
                                    contentDescription = null,
                                    tint = ArcadeGold
                                )
                                Text(
                                    text = "+${reward.totalCoinsEarned} Strike Coins",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (reward.giftTokensEarned > 0) {
                                Text(
                                    text = "+${reward.giftTokensEarned} Gift!",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ArcadeBerry
                                )
                            } else {
                                Text(
                                    text = "+${reward.rewardPointsAdded} Gift Pts",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (handsFreeEnabled) {
                    HandsFreePostGamePrompt(
                        overheadProgress = state.motion.overheadHoldProgress,
                        exitHomeProgress = state.motion.exitHomeHoldProgress
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                if (!isDisplayOnly) {
                    ArcadeActionButton(
                        text = "Kick Again",
                        icon = Icons.Filled.Refresh,
                        containerColor = ArcadeCoral,
                        rimColor = ArcadeCoralDark,
                        onClick = onRematch,
                        testTagName = "soccer_complete_rematch"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ArcadeActionButton(
                            text = "Pro Shop",
                            icon = Icons.Filled.Storefront,
                            containerColor = ArcadeBerry,
                            rimColor = Color(0xFF9C1F68),
                            onClick = onOpenProShop,
                            testTagName = "soccer_complete_shop",
                            modifier = Modifier.weight(1f)
                        )
                        ArcadeActionButton(
                            text = "Home",
                            icon = Icons.Filled.Home,
                            containerColor = ArcadeAqua,
                            rimColor = Color(0xFF0088A3),
                            onClick = onExitHome,
                            testTagName = "soccer_complete_home",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenPlayHistory,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, ArcadeAqua),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("soccer_complete_history")
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = ArcadeAqua)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("View Play History & Stats", fontWeight = FontWeight.ExtraBold)
                    }
                } else if (!handsFreeEnabled) {
                    Text(
                        text = "Use Phone Controller to Kick Again or Return Home",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArcadeAqua,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun SoccerStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
