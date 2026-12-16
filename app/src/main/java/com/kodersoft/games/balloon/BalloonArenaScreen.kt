package com.kodersoft.games.balloon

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.PointerEventType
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
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.AvatarMood
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.motion.PoseCameraView
import com.kodersoft.core.ui.components.ArcadeActionButton
import com.kodersoft.core.ui.components.StylizedBowlerAvatar
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import kotlin.math.ceil
import com.kodersoft.core.ui.screens.CameraPermissionOverlay
import com.kodersoft.core.ui.screens.CelebrationOverlay

@Composable
fun BalloonArenaScreen(
    state: BalloonUiState,
    settings: AppSettings,
    bowlerLoadout: BowlerLoadout,
    onPoseDetected: (PoseSnapshot?) -> Unit,
    onDualPoseDetected: (PoseSnapshot?, PoseSnapshot?) -> Unit,
    onLiveCameraFrame: (ImageBitmap?) -> Unit = {},
    onTouchPop: (Float, Float) -> Unit,
    onStartNextRelayTurn: () -> Unit,
    onEndZenSession: () -> Unit,
    onFlipCamera: () -> Unit,
    onToggleTouchMode: () -> Unit,
    onToggleLiveRoomAr: () -> Unit = {},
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

    BackHandler(enabled = state.phase != BalloonMatchPhase.MATCH_COMPLETE) {
        onTogglePause()
    }

    val isLiveRoomAr = state.config.theme.isLiveCameraAr
    val isSplit = state.config.playMode.isTwoPlayerSplit
    val p1Phase = if (state.motion.isBodyFramed) TrackingPhase.READY_POSE else TrackingPhase.NO_POSE
    val p2Phase = if (state.motion.p2BodyFramed) TrackingPhase.READY_POSE else TrackingPhase.NO_POSE

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy)
    ) {
        // 0. Full-bleed Mirror AR Live Room Camera Backdrop (when Live Room AR is active)
        if (isLiveRoomAr && hasCameraPermission) {
            PoseCameraView(
                cameraLens = settings.cameraLens,
                mirrorTracking = settings.mirrorTracking,
                activeHandedness = Handedness.RIGHT,
                trackingPhase = p1Phase,
                poseSnapshot = state.motion.pose,
                onPoseDetected = onPoseDetected,
                dualPlayerSplitTracking = isSplit,
                p2Handedness = Handedness.RIGHT,
                p2TrackingPhase = p2Phase,
                p2PoseSnapshot = state.motion.p2Pose,
                onDualPoseDetected = onDualPoseDetected,
                showSkeletonOverlay = false,
                emitLiveFrames = true,
                onLiveFrame = onLiveCameraFrame,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 1. Full-bleed Multi-Touch Balloon Arena Canvas (transparent in Live Room AR)
        BalloonArenaCanvas(
            state = state,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state.phase, state.isPaused) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (state.phase == BalloonMatchPhase.PLAYING && !state.isPaused &&
                                event.type == PointerEventType.Press
                            ) {
                                event.changes.forEach { change ->
                                    if (change.pressed && !change.previousPressed) {
                                        val normX = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        val normY = (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                                        onTouchPop(normX, normY)
                                        change.consume()
                                    }
                                }
                            }
                        }
                    }
                }
        )

        // 2. Top Scoreboard HUD + Controls
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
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
                BalloonScoreboardCard(
                    state = state,
                    onEndZen = onEndZenSession,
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
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isLiveRoomAr) ArcadeMint else Color.White.copy(alpha = 0.10f),
                            border = BorderStroke(
                                1.dp,
                                if (isLiveRoomAr) ArcadeMint else Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleLiveRoomAr() }
                                .testTag("balloon_toggle_ar_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = stringResource(R.string.cd_toggle_ar),
                                    tint = if (isLiveRoomAr) ArcadeNavy else ArcadeMint,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "AR",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isLiveRoomAr) ArcadeNavy else Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = onToggleTouchMode,
                            modifier = Modifier.testTag("balloon_toggle_touch_button")
                        ) {
                            Icon(
                                imageVector = if (state.motion.isTouchFallback) Icons.Filled.TouchApp else Icons.Filled.Videocam,
                                contentDescription = stringResource(R.string.cd_toggle_touch),
                                tint = if (state.motion.isTouchFallback) ArcadeGold else ArcadeAqua
                            )
                        }
                        if (!state.motion.isTouchFallback || isLiveRoomAr) {
                            IconButton(
                                onClick = onFlipCamera,
                                modifier = Modifier.testTag("balloon_flip_camera_button")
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
                            modifier = Modifier.testTag("balloon_toggle_sound_button")
                        ) {
                            Icon(
                                imageVector = if (settings.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                contentDescription = stringResource(R.string.cd_toggle_sound),
                                tint = if (settings.soundEnabled) ArcadeMint else Color.White.copy(alpha = 0.6f)
                            )
                        }
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier.testTag("balloon_pause_button")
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

            // Rainbow Fever Meter / Status Hint Strip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (state.isFeverActive) ArcadeGold else ArcadeNavy.copy(alpha = 0.84f),
                    border = BorderStroke(1.5.dp, if (state.isFeverActive) Color.White else Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = if (state.isFeverActive) Icons.Filled.AutoAwesome else Icons.Filled.PanTool,
                            contentDescription = null,
                            tint = if (state.isFeverActive) ArcadeNavy else ArcadeMint,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (state.motion.isTouchFallback) {
                                state.statusBanner
                            } else if (!state.motion.isBodyFramed && state.phase == BalloonMatchPhase.PLAYING) {
                                state.motion.framingHint
                            } else {
                                state.statusBanner
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.isFeverActive) ArcadeNavy else Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!state.config.playMode.isKidsZen) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ArcadeNavy.copy(alpha = 0.88f),
                        border = BorderStroke(1.5.dp, if (state.isFeverActive) ArcadeGold else ArcadeBerry)
                    ) {
                        Column(
                            modifier = Modifier
                                .width(104.dp)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (state.isFeverActive) {
                                    "FEVER ${ceil(state.feverRemainingSec).toInt()}s!"
                                } else {
                                    "FEVER ${(state.feverProgress * 100).toInt()}%"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.isFeverActive) ArcadeGold else Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            LinearProgressIndicator(
                                progress = {
                                    if (state.isFeverActive) (state.feverRemainingSec / 8f).coerceIn(0f, 1f)
                                    else state.feverProgress.coerceIn(0f, 1f)
                                },
                                color = if (state.isFeverActive) ArcadeGold else ArcadeBerry,
                                trackColor = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }

        // 3. Camera PiP Overlay (virtual themes) OR compact AR status pill (Live Room AR)
        if (hasCameraPermission && isLiveRoomAr) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ArcadeNavy.copy(alpha = 0.82f),
                border = BorderStroke(1.5.dp, if (state.motion.cursors.isNotEmpty()) ArcadeMint else ArcadeGold),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 14.dp, bottom = 14.dp)
            ) {
                Text(
                    text = when {
                        state.motion.isTouchFallback -> "LIVE ROOM AR • TAP TO POP"
                        state.motion.cursors.isNotEmpty() ->
                            "AR • ${state.motion.cursors.size} HAND${if (state.motion.cursors.size > 1) "S" else ""} LOCKED"
                        else -> "AR • WAVE HANDS"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.motion.cursors.isNotEmpty() || state.motion.isTouchFallback) ArcadeMint else ArcadeGold,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        } else if (hasCameraPermission && !state.motion.isTouchFallback) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    2.5.dp,
                    if (state.motion.isBodyFramed) ArcadeMint else ArcadeGold
                ),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 14.dp, bottom = 14.dp)
                    .size(width = if (isSplit) 152.dp else 112.dp, height = 146.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    PoseCameraView(
                        cameraLens = settings.cameraLens,
                        mirrorTracking = settings.mirrorTracking,
                        activeHandedness = Handedness.RIGHT,
                        trackingPhase = p1Phase,
                        poseSnapshot = state.motion.pose,
                        onPoseDetected = onPoseDetected,
                        dualPlayerSplitTracking = isSplit,
                        p2Handedness = Handedness.RIGHT,
                        p2TrackingPhase = p2Phase,
                        p2PoseSnapshot = state.motion.p2Pose,
                        onDualPoseDetected = onDualPoseDetected,
                        showSkeletonOverlay = true,
                        emitLiveFrames = false,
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
                            text = if (state.motion.cursors.isNotEmpty()) {
                                "${state.motion.cursors.size} HAND${if (state.motion.cursors.size > 1) "S" else ""} LOCKED"
                            } else {
                                "WAVE HANDS"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.motion.cursors.isNotEmpty()) ArcadeMint else ArcadeGold,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // 4. Countdown Overlay
        AnimatedVisibility(
            visible = state.phase == BalloonMatchPhase.COUNTDOWN && !state.isPaused,
            enter = fadeIn() + scaleIn(initialScale = 0.7f),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = ArcadeNavy.copy(alpha = 0.92f),
                border = BorderStroke(3.dp, ArcadeGold),
                shadowElevation = 10.dp
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 36.dp, vertical = 24.dp)
                ) {
                    Text(
                        text = state.activeRelayPlayer.name.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = ArcadeAqua,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${state.countdownSeconds.coerceAtLeast(1)}",
                        style = MaterialTheme.typography.displayLarge,
                        color = ArcadeGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Get Ready to Pop!",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }

        // 5. Celebration Callout
        state.callout?.let { callout ->
            Box(modifier = Modifier.align(Alignment.Center)) {
                CelebrationOverlay(callout = callout, bowlerLoadout = bowlerLoadout)
            }
        }

        // 6. Family Relay Turn Transition Overlay
        if (state.phase == BalloonMatchPhase.TURN_TRANSITION && !state.isPaused) {
            val finishedPlayer = state.activeRelayPlayer
            val nextPlayer = state.players.getOrNull(state.activeRelayIndex + 1)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(ArcadeNavy.copy(alpha = 0.78f))
                    .padding(24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(3.dp, ArcadeGold),
                    shadowElevation = 12.dp,
                    modifier = Modifier.widthIn(max = 440.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "Awesome Round, ${finishedPlayer.name}!",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${finishedPlayer.score} Points • ${finishedPlayer.poppedCount} Balloons",
                            style = MaterialTheme.typography.titleMedium,
                            color = ArcadeCoral,
                            fontWeight = FontWeight.Bold
                        )
                        if (nextPlayer != null) {
                            Spacer(modifier = Modifier.height(18.dp))
                            StylizedBowlerAvatar(
                                loadout = nextPlayer.loadout,
                                mood = AvatarMood.CHEER,
                                size = 76.dp,
                                ringColor = nextPlayer.accentColor
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Pass to ${nextPlayer.name}!",
                                style = MaterialTheme.typography.headlineMedium,
                                color = ArcadeAqua,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        ArcadeActionButton(
                            text = "Start ${nextPlayer?.name ?: "Next"}'s Turn",
                            icon = Icons.Filled.PlayArrow,
                            containerColor = ArcadeMint,
                            rimColor = Color(0xFF0A8F5E),
                            contentColor = ArcadeNavy,
                            onClick = onStartNextRelayTurn,
                            testTagName = "balloon_next_relay_turn_button"
                        )
                    }
                }
            }
        }

        // 7. Camera Permission Overlay
        if (!hasCameraPermission && !state.motion.isTouchFallback && !permissionDismissedForTouch) {
            CameraPermissionOverlay(
                onRequestCamera = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onUseTouchFallback = {
                    permissionDismissedForTouch = true
                    onToggleTouchMode()
                }
            )
        }

        // 8. Pause Menu
        if (state.isPaused && state.phase != BalloonMatchPhase.MATCH_COMPLETE) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(ArcadeNavy.copy(alpha = 0.78f))
                    .padding(24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(3.dp, ArcadeAqua),
                    shadowElevation = 12.dp,
                    modifier = Modifier.widthIn(max = 420.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "Party Paused",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        ArcadeActionButton(
                            text = "Resume Party",
                            icon = Icons.Filled.PlayArrow,
                            containerColor = ArcadeMint,
                            rimColor = Color(0xFF0A8F5E),
                            contentColor = ArcadeNavy,
                            onClick = onTogglePause,
                            testTagName = "balloon_resume_button"
                        )
                        if (state.config.playMode.isKidsZen) {
                            ArcadeActionButton(
                                text = "Finish & Save Session",
                                icon = Icons.Filled.CheckCircle,
                                containerColor = ArcadeGold,
                                rimColor = Color(0xFFD49200),
                                contentColor = ArcadeNavy,
                                onClick = {
                                    onTogglePause()
                                    onEndZenSession()
                                },
                                testTagName = "balloon_pause_finish_zen"
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onTogglePause()
                                onRematch()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("balloon_pause_restart")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Restart Party")
                        }
                        OutlinedButton(
                            onClick = onExitHome,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("balloon_pause_home")
                        ) {
                            Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Back to Home")
                        }
                    }
                }
            }
        }

        // 9. Match Complete Celebration Overlay
        if (state.phase == BalloonMatchPhase.MATCH_COMPLETE) {
            BalloonMatchCompleteOverlay(
                state = state,
                onRematch = onRematch,
                onOpenProShop = onOpenProShop,
                onOpenPlayHistory = onOpenPlayHistory,
                onExitHome = onExitHome
            )
        }
    }
}

@Composable
private fun BalloonScoreboardCard(
    state: BalloonUiState,
    onEndZen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ArcadeNavy.copy(alpha = 0.90f),
        border = BorderStroke(1.5.dp, ArcadeGold.copy(alpha = 0.65f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            when {
                state.config.playMode.isTwoPlayerSplit && state.players.size >= 2 -> {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${state.players[0].name}: ${state.players[0].score}  •  ${state.players[1].name}: ${state.players[1].score}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Left vs Right Showdown",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcadeAqua
                        )
                    }
                }

                state.config.playMode == BalloonPlayMode.COOP_FEVER -> {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Team: ${state.totalTeamScore} / ${state.coopGoalScore} Pts",
                            style = MaterialTheme.typography.titleSmall,
                            color = ArcadeGold,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.totalTeamPopped} Popped • ${state.activeRelayPlayer.currentCombo}x Combo",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcadeMint
                        )
                    }
                }

                else -> {
                    val active = state.activeRelayPlayer
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.config.playMode == BalloonPlayMode.FAMILY_RELAY) {
                                "${active.name} (${state.activeRelayIndex + 1}/${state.players.size}): ${active.score} Pts"
                            } else {
                                "${active.score} Pts • ${active.poppedCount} Popped"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (active.currentCombo >= 2) {
                                "Streak ${active.currentCombo}x!"
                            } else if (state.config.playMode.isKidsZen) {
                                "Musical Zen Mode"
                            } else {
                                state.config.playMode.label
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active.currentCombo >= 3) ArcadeGold else ArcadeAqua
                        )
                    }
                }
            }

            if (state.config.playMode.isKidsZen) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ArcadeMint,
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onEndZen)
                        .testTag("balloon_finish_zen_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Finish",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcadeNavy,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            } else {
                val secs = ceil(state.timeRemainingSec).toInt().coerceAtLeast(0)
                val timerColor = when {
                    state.freezeRemainingSec > 0f -> ArcadeAqua
                    secs <= 10 -> ArcadeCoral
                    else -> ArcadeGold
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = timerColor.copy(alpha = 0.2f),
                    border = BorderStroke(1.5.dp, timerColor)
                ) {
                    Text(
                        text = "${secs}s",
                        style = MaterialTheme.typography.titleSmall,
                        color = timerColor,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BalloonMatchCompleteOverlay(
    state: BalloonUiState,
    onRematch: () -> Unit,
    onOpenProShop: () -> Unit,
    onOpenPlayHistory: () -> Unit,
    onExitHome: () -> Unit
) {
    val ranked = remember(state.players) { state.players.sortedByDescending { it.score } }
    val winner = ranked.firstOrNull()
    val reward = state.lastMatchReward

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy.copy(alpha = 0.84f))
            .padding(20.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(3.dp, ArcadeGold),
            shadowElevation = 14.dp,
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = ArcadeGold.copy(alpha = 0.22f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (state.config.playMode.isMultiplayer) Icons.Filled.EmojiEvents else Icons.Filled.Celebration,
                            contentDescription = null,
                            tint = ArcadeGold,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = state.statusBanner,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${state.totalTeamPopped} Balloons Popped • Best Streak ${state.players.maxOfOrNull { it.bestCombo } ?: 0}x",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // Player Standings
                if (ranked.size > 1) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ranked.forEachIndexed { idx, p ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (idx == 0) ArcadeGold.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (idx == 0) ArcadeGold else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "#${idx + 1}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (idx == 0) ArcadeGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = p.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "${p.score} Pts (${p.poppedCount})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (idx == 0) ArcadeCoral else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                } else if (winner != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BalloonResultStatTile("Score", "${winner.score}", ArcadeCoral, Modifier.weight(1f))
                        BalloonResultStatTile("Golden", "${winner.goldenPopped}", ArcadeGold, Modifier.weight(1f))
                        BalloonResultStatTile("Rainbows", "${winner.rainbowPopped}", ArcadeBerry, Modifier.weight(1f))
                    }
                }

                // Strike Coins & Gift Progress
                if (reward != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ArcadeNavy,
                        border = BorderStroke(1.5.dp, ArcadeGold.copy(alpha = 0.7f)),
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
                                    tint = ArcadeGold,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "+${reward.totalCoinsEarned} Strike Coins",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ArcadeGold,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            if (reward.giftTokensEarned > 0) {
                                Text(
                                    text = "+${reward.giftTokensEarned} GIFT!",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ArcadeMint,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            } else {
                                Text(
                                    text = "Meter ${reward.rewardPointsAfter}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ArcadeAqua
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                ArcadeActionButton(
                    text = "Pop Again!",
                    icon = Icons.Filled.Refresh,
                    containerColor = ArcadeCoral,
                    rimColor = ArcadeCoralDark,
                    onClick = onRematch,
                    testTagName = "balloon_rematch_button"
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onOpenProShop,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("balloon_complete_shop_button")
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pro Shop", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenPlayHistory,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("balloon_complete_history_button")
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("History", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onExitHome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("balloon_complete_home_button")
                ) {
                    Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Back to Home")
                }
            }
        }
    }
}

@Composable
private fun BalloonResultStatTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, color.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = color,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
