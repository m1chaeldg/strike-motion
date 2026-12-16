package com.kodersoft.games.juglr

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
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.motion.PoseCameraView
import com.kodersoft.core.ui.components.ArcadeActionButton
import com.kodersoft.core.ui.screens.CameraPermissionOverlay
import com.kodersoft.core.ui.screens.CelebrationOverlay
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeBerry
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import kotlin.math.ceil

@Composable
fun JuglrArenaScreen(
    state: JuglrUiState,
    settings: AppSettings,
    bowlerLoadout: BowlerLoadout,
    onPoseDetected: (PoseSnapshot?) -> Unit,
    onDualPoseDetected: (PoseSnapshot?, PoseSnapshot?) -> Unit,
    onLiveCameraFrame: (ImageBitmap?) -> Unit = {},
    onTouchBounce: (Float, Float, Float, Float) -> Unit,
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

    BackHandler(enabled = state.phase != JuglrMatchPhase.MATCH_COMPLETE) {
        onTogglePause()
    }

    val isLiveRoomAr = state.config.theme.isLiveCameraAr
    val isTwoPlayer = state.config.mode.isTwoPlayer
    val p1Phase = if (state.motion.isBodyFramed) TrackingPhase.READY_POSE else TrackingPhase.NO_POSE
    val p2Phase = if (state.motion.p2BodyFramed) TrackingPhase.READY_POSE else TrackingPhase.NO_POSE

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeNavy)
    ) {
        // 0. Full-bleed Mirror AR Live Room Camera Backdrop
        if (isLiveRoomAr && hasCameraPermission) {
            PoseCameraView(
                cameraLens = settings.cameraLens,
                mirrorTracking = settings.mirrorTracking,
                activeHandedness = Handedness.RIGHT,
                trackingPhase = p1Phase,
                poseSnapshot = state.motion.pose,
                onPoseDetected = onPoseDetected,
                dualPlayerSplitTracking = isTwoPlayer,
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

        // 1. Full-bleed Juglr Physics Arena Canvas with Multi-Touch Tap/Swipe Juggling
        JuglrArenaCanvas(
            state = state,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state.phase, state.isPaused) {
                    val lastMoveBounceMs = mutableMapOf<Long, Long>()
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (state.phase != JuglrMatchPhase.PLAYING || state.isPaused) continue
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val now = System.currentTimeMillis()
                            when (event.type) {
                                PointerEventType.Press -> {
                                    event.changes.forEach { change ->
                                        if (change.pressed && !change.previousPressed) {
                                            val nx = (change.position.x / w).coerceIn(0f, 1f)
                                            val ny = (change.position.y / h).coerceIn(0f, 1f)
                                            onTouchBounce(nx, ny, 0f, -0.95f)
                                            lastMoveBounceMs[change.id.value] = now
                                            change.consume()
                                        }
                                    }
                                }
                                PointerEventType.Move -> {
                                    event.changes.forEach { change ->
                                        if (change.pressed) {
                                            val prevTime = lastMoveBounceMs[change.id.value] ?: 0L
                                            if (now - prevTime >= 75L) {
                                                val dx = (change.position.x - change.previousPosition.x) / w
                                                val dy = (change.position.y - change.previousPosition.y) / h
                                                val nx = (change.position.x / w).coerceIn(0f, 1f)
                                                val ny = (change.position.y / h).coerceIn(0f, 1f)
                                                val vx = (dx * 16f).coerceIn(-1.5f, 1.5f)
                                                val vy = (dy * 16f - 0.65f).coerceIn(-2.2f, -0.35f)
                                                onTouchBounce(nx, ny, vx, vy)
                                                lastMoveBounceMs[change.id.value] = now
                                            }
                                        }
                                    }
                                }
                                PointerEventType.Release -> {
                                    event.changes.forEach { change ->
                                        lastMoveBounceMs.remove(change.id.value)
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
                JuglrScoreboardCard(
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
                                .testTag("juglr_toggle_ar_button")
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
                            modifier = Modifier.testTag("juglr_toggle_touch_button")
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
                                modifier = Modifier.testTag("juglr_flip_camera_button")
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
                            modifier = Modifier.testTag("juglr_toggle_sound_button")
                        ) {
                            Icon(
                                imageVector = if (settings.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                contentDescription = stringResource(R.string.cd_toggle_sound),
                                tint = if (settings.soundEnabled) ArcadeMint else Color.White.copy(alpha = 0.6f)
                            )
                        }
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier.testTag("juglr_pause_button")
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

            // Flow Chain + Active Power-Ups + Status Strip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ArcadeNavy.copy(alpha = 0.84f),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccessibilityNew,
                            contentDescription = null,
                            tint = ArcadeAqua,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (state.motion.isTouchFallback) {
                                state.statusBanner
                            } else if (!state.motion.isBodyFramed && state.phase == JuglrMatchPhase.PLAYING) {
                                state.motion.framingHint
                            } else {
                                state.statusBanner
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Flow Bonus Progress Pills (Hand / Head / Knee)
                FlowChainPillRow(
                    flowChain = state.primaryPlayer.flowChain,
                    streakMult = state.primaryPlayer.streakMultiplier
                )
            }

            // Active Power-Up Countdown Strip
            state.activePowerUpSummary?.let { summary ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ArcadeGold.copy(alpha = 0.92f),
                    border = BorderStroke(1.5.dp, Color.White)
                ) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcadeNavy,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // 3. Camera PiP Overlay (virtual themes) OR compact AR badge (Live Room AR)
        if (hasCameraPermission && isLiveRoomAr) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ArcadeNavy.copy(alpha = 0.84f),
                border = BorderStroke(1.5.dp, if (state.motion.isBodyFramed) ArcadeMint else ArcadeGold),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 14.dp, bottom = 14.dp)
            ) {
                Text(
                    text = when {
                        state.motion.isTouchFallback -> "LIVE AR • TOUCH MODE"
                        state.motion.isFullBodyVisible -> "FULL BODY LOCKED"
                        state.motion.isBodyFramed -> "BODY LOCKED • STEP BACK FOR KNEES"
                        else -> "STEP INTO VIEW"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.motion.isBodyFramed || state.motion.isTouchFallback) ArcadeMint else ArcadeGold,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        } else if (hasCameraPermission && !state.motion.isTouchFallback) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    2.5.dp,
                    if (state.motion.isFullBodyVisible) ArcadeMint else if (state.motion.isBodyFramed) ArcadeAqua else ArcadeGold
                ),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 14.dp, bottom = 14.dp)
                    .size(width = if (isTwoPlayer) 152.dp else 112.dp, height = 146.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    PoseCameraView(
                        cameraLens = settings.cameraLens,
                        mirrorTracking = settings.mirrorTracking,
                        activeHandedness = Handedness.RIGHT,
                        trackingPhase = p1Phase,
                        poseSnapshot = state.motion.pose,
                        onPoseDetected = onPoseDetected,
                        dualPlayerSplitTracking = isTwoPlayer,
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
                            text = when {
                                state.motion.isFullBodyVisible -> "FULL BODY"
                                state.motion.isBodyFramed -> "UPPER BODY"
                                else -> "STEP BACK"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.motion.isFullBodyVisible) ArcadeMint else ArcadeGold,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // 4. Countdown Overlay
        AnimatedVisibility(
            visible = state.phase == JuglrMatchPhase.COUNTDOWN && !state.isPaused,
            enter = fadeIn() + scaleIn(initialScale = 0.7f),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = ArcadeNavy.copy(alpha = 0.92f),
                border = BorderStroke(3.dp, ArcadeAqua),
                shadowElevation = 10.dp
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 36.dp, vertical = 24.dp)
                ) {
                    Text(
                        text = state.config.mode.label.uppercase(),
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
                        text = "Get Ready to Juggle!",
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

        // 6. Camera Permission Overlay
        if (!hasCameraPermission && !state.motion.isTouchFallback && !permissionDismissedForTouch) {
            CameraPermissionOverlay(
                onRequestCamera = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onUseTouchFallback = {
                    permissionDismissedForTouch = true
                    onToggleTouchMode()
                }
            )
        }

        // 7. Pause Menu
        if (state.isPaused && state.phase != JuglrMatchPhase.MATCH_COMPLETE) {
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
                            text = "Juglr Paused",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        ArcadeActionButton(
                            text = "Resume Juggling",
                            icon = Icons.Filled.PlayArrow,
                            containerColor = ArcadeMint,
                            rimColor = Color(0xFF0A8F5E),
                            contentColor = ArcadeNavy,
                            onClick = onTogglePause,
                            testTagName = "juglr_resume_button"
                        )
                        OutlinedButton(
                            onClick = {
                                onTogglePause()
                                onRematch()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("juglr_pause_restart")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Restart Round")
                        }
                        OutlinedButton(
                            onClick = onExitHome,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("juglr_pause_home")
                        ) {
                            Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Back to Home")
                        }
                    }
                }
            }
        }

        // 8. Match Complete Overlay
        if (state.phase == JuglrMatchPhase.MATCH_COMPLETE) {
            JuglrMatchCompleteOverlay(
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
private fun JuglrScoreboardCard(
    state: JuglrUiState,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ArcadeNavy.copy(alpha = 0.90f),
        border = BorderStroke(1.5.dp, ArcadeAqua.copy(alpha = 0.72f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            when {
                state.config.mode == JuglrGameMode.VERSUS_2P && state.players.size >= 2 -> {
                    val p1 = state.players[0]
                    val p2 = state.players[1]
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${p1.name}: ${p1.score}  •  ${p2.name}: ${p2.score}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeartsRow(lives = p1.lives, tint = ArcadeAqua)
                            Text("vs", style = MaterialTheme.typography.labelSmall, color = ArcadeGold)
                            HeartsRow(lives = p2.lives, tint = ArcadeCoral)
                        }
                    }
                }

                state.config.mode == JuglrGameMode.COOP_2P -> {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Team: ${state.teamScore} Pts",
                            style = MaterialTheme.typography.titleSmall,
                            color = ArcadeGold,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = "${state.primaryPlayer.comboCount}x Streak • ${state.players.sumOf { it.passBonuses }} Passes",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcadeMint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    HeartsRow(lives = state.teamLives, tint = ArcadeCoral)
                }

                else -> {
                    val p = state.primaryPlayer
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${p.score} Pts • ${p.totalBounces} Hits",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${p.comboCount}x Combo (${p.streakMultiplier}x Mult)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (p.streakMultiplier > 1) ArcadeGold else ArcadeAqua,
                            maxLines = 1
                        )
                    }

                    if (state.config.mode == JuglrGameMode.TIME_ATTACK) {
                        val secs = ceil(state.timeRemainingSec).toInt().coerceAtLeast(0)
                        val timerColor = if (secs <= 10) ArcadeCoral else ArcadeGold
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
                    } else {
                        HeartsRow(lives = p.lives, tint = ArcadeCoral)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeartsRow(lives: Int, tint: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 0 until 3) {
            Icon(
                imageVector = if (i < lives) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = if (i < lives) "Life remaining" else "Life lost",
                tint = if (i < lives) tint else Color.White.copy(alpha = 0.30f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun FlowChainPillRow(
    flowChain: List<JuglrBodyPart>,
    streakMult: Int
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ArcadeNavy.copy(alpha = 0.88f),
        border = BorderStroke(1.5.dp, if (streakMult > 1) ArcadeGold else ArcadeAqua.copy(alpha = 0.65f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            val steps = listOf(
                "H" to (JuglrBodyPart.HAND_FOREARM in flowChain),
                "HD" to (JuglrBodyPart.HEAD_SHOULDER in flowChain),
                "KN" to (JuglrBodyPart.KNEE_FOOT in flowChain)
            )
            steps.forEach { (abbr, lit) ->
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (lit) ArcadeGold else Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = abbr,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (lit) ArcadeNavy else Color.White.copy(alpha = 0.72f),
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (streakMult > 1) ArcadeMint else ArcadeAqua.copy(alpha = 0.25f)
            ) {
                Text(
                    text = "${streakMult}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (streakMult > 1) ArcadeNavy else Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun JuglrMatchCompleteOverlay(
    state: JuglrUiState,
    onRematch: () -> Unit,
    onOpenProShop: () -> Unit,
    onOpenPlayHistory: () -> Unit,
    onExitHome: () -> Unit
) {
    val ranked = remember(state.players) { state.players.sortedByDescending { it.score } }
    val reward = state.lastMatchReward
    val totalBounces = state.players.sumOf { it.totalBounces }
    val bestCombo = state.players.maxOfOrNull { it.bestCombo } ?: 0
    val totalHeaders = state.players.sumOf { it.headerCount }
    val totalKnees = state.players.sumOf { it.hackySackCount }
    val totalFlow = state.players.sumOf { it.flowBonuses }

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
                            imageVector = if (state.config.mode.isTwoPlayer) Icons.Filled.EmojiEvents else Icons.Filled.Celebration,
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
                    text = "$totalBounces Bounces • Best Combo ${bestCombo}x",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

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
                                    Text(
                                        text = "#${idx + 1}  ${p.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${p.score} Pts (${p.totalBounces} hits)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (idx == 0) ArcadeCoral else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    JuglrResultStatTile("Headers", "$totalHeaders", ArcadeGold, Modifier.weight(1f))
                    JuglrResultStatTile("Hacky Sacks", "$totalKnees", ArcadeMint, Modifier.weight(1f))
                    JuglrResultStatTile("Flow +50", "$totalFlow", ArcadeBerry, Modifier.weight(1f))
                }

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
                    text = "Juggle Again!",
                    icon = Icons.Filled.Refresh,
                    containerColor = ArcadeCoral,
                    rimColor = ArcadeCoralDark,
                    onClick = onRematch,
                    testTagName = "juglr_rematch_button"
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
                            .testTag("juglr_complete_shop_button")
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
                            .testTag("juglr_complete_history_button")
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
                        .testTag("juglr_complete_home_button")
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
private fun JuglrResultStatTile(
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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
