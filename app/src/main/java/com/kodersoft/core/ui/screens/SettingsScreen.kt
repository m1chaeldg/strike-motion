package com.kodersoft.core.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.CameraFront
import androidx.compose.material.icons.filled.CameraRear
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kodersoft.R
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.CameraLensOption
import com.kodersoft.core.model.CloudAccountState
import com.kodersoft.core.model.CloudSyncStatus
import com.kodersoft.core.model.ExternalTvState
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.ScreenOrientationOption
import com.kodersoft.core.model.ThemeMode
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.motion.PoseCameraView
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: AppSettings,
    externalTvState: ExternalTvState = ExternalTvState(),
    cloudAccount: CloudAccountState = CloudAccountState(),
    onSyncNow: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onBack: () -> Unit,
    onOpenCalibration: () -> Unit,
    onResetCalibration: () -> Unit,
    onOpenTutorial: () -> Unit = {},
    onSelectCameraLens: (CameraLensOption) -> Unit,
    onToggleMirror: (Boolean) -> Unit,
    onSelectOrientation: (ScreenOrientationOption) -> Unit,
    onToggleExternalTvMode: (Boolean) -> Unit = {},
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onToggleHandsFree: (Boolean) -> Unit,
    onToggleRequireReadyPose: (Boolean) -> Unit,
    onToggleBackCameraCountdown: (Boolean) -> Unit,
    onToggleLungeBoost: (Boolean) -> Unit,
    onToggleAutoReplay: (Boolean) -> Unit,
    onToggleBumperAutoDisableStreak: (Boolean) -> Unit,
    onToggleBumperAutoDisableTenthFrame: (Boolean) -> Unit,
    onDeadZoneChange: (Float) -> Unit,
    onSwingSensitivityChange: (Float) -> Unit,
    onSpinSensitivityChange: (Float) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit = {},
    onToggleAmbience: (Boolean) -> Unit = {},
    onMusicVolumeChange: (Float) -> Unit = {},
    onSfxVolumeChange: (Float) -> Unit = {},
    onVoiceVolumeChange: (Float) -> Unit = {},
    onToggleVoiceAnnouncer: (Boolean) -> Unit = {},
    onTogglePinDeckRadar: (Boolean) -> Unit = {},
    onToggleHaptics: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var livePreviewPose by remember { mutableStateOf<PoseSnapshot?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surfaceVariant)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isWide = maxWidth > maxHeight && maxWidth >= 640.dp

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Tune your TV stand camera, theme & living-room tracking",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isWide) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    LiveCameraPreviewPanel(
                        settings = settings,
                        hasCameraPermission = hasCameraPermission,
                        pose = livePreviewPose,
                        onPoseDetected = { livePreviewPose = it },
                        onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxSize()
                            .padding(bottom = 14.dp)
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 20.dp)
                    ) {
                        SettingsControlsList(
                            settings = settings,
                            externalTvState = externalTvState,
                            cloudAccount = cloudAccount,
                            onSyncNow = onSyncNow,
                            onSignOut = onSignOut,
                            onOpenCalibration = onOpenCalibration,
                            onResetCalibration = onResetCalibration,
                            onOpenTutorial = onOpenTutorial,
                            onSelectCameraLens = onSelectCameraLens,
                            onToggleMirror = onToggleMirror,
                            onSelectOrientation = onSelectOrientation,
                            onToggleExternalTvMode = onToggleExternalTvMode,
                            onSelectThemeMode = onSelectThemeMode,
                            onToggleHandsFree = onToggleHandsFree,
                            onToggleRequireReadyPose = onToggleRequireReadyPose,
                            onToggleBackCameraCountdown = onToggleBackCameraCountdown,
                            onToggleLungeBoost = onToggleLungeBoost,
                            onToggleAutoReplay = onToggleAutoReplay,
                            onToggleBumperAutoDisableStreak = onToggleBumperAutoDisableStreak,
                            onToggleBumperAutoDisableTenthFrame = onToggleBumperAutoDisableTenthFrame,
                            onDeadZoneChange = onDeadZoneChange,
                            onSwingSensitivityChange = onSwingSensitivityChange,
                            onSpinSensitivityChange = onSpinSensitivityChange,
                            onToggleSound = onToggleSound,
                            onToggleMusic = onToggleMusic,
                            onToggleAmbience = onToggleAmbience,
                            onMusicVolumeChange = onMusicVolumeChange,
                            onSfxVolumeChange = onSfxVolumeChange,
                            onVoiceVolumeChange = onVoiceVolumeChange,
                            onToggleVoiceAnnouncer = onToggleVoiceAnnouncer,
                            onTogglePinDeckRadar = onTogglePinDeckRadar,
                            onToggleHaptics = onToggleHaptics
                        )
                    }
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    LiveCameraPreviewPanel(
                        settings = settings,
                        hasCameraPermission = hasCameraPermission,
                        pose = livePreviewPose,
                        onPoseDetected = { livePreviewPose = it },
                        onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    )
                    SettingsControlsList(
                        settings = settings,
                        externalTvState = externalTvState,
                        cloudAccount = cloudAccount,
                        onSyncNow = onSyncNow,
                        onSignOut = onSignOut,
                        onOpenCalibration = onOpenCalibration,
                        onResetCalibration = onResetCalibration,
                        onOpenTutorial = onOpenTutorial,
                        onSelectCameraLens = onSelectCameraLens,
                        onToggleMirror = onToggleMirror,
                        onSelectOrientation = onSelectOrientation,
                        onToggleExternalTvMode = onToggleExternalTvMode,
                        onSelectThemeMode = onSelectThemeMode,
                        onToggleHandsFree = onToggleHandsFree,
                        onToggleRequireReadyPose = onToggleRequireReadyPose,
                        onToggleBackCameraCountdown = onToggleBackCameraCountdown,
                        onToggleLungeBoost = onToggleLungeBoost,
                        onToggleAutoReplay = onToggleAutoReplay,
                        onToggleBumperAutoDisableStreak = onToggleBumperAutoDisableStreak,
                        onToggleBumperAutoDisableTenthFrame = onToggleBumperAutoDisableTenthFrame,
                        onDeadZoneChange = onDeadZoneChange,
                        onSwingSensitivityChange = onSwingSensitivityChange,
                        onSpinSensitivityChange = onSpinSensitivityChange,
                        onToggleSound = onToggleSound,
                        onToggleMusic = onToggleMusic,
                        onToggleAmbience = onToggleAmbience,
                        onMusicVolumeChange = onMusicVolumeChange,
                        onSfxVolumeChange = onSfxVolumeChange,
                        onVoiceVolumeChange = onVoiceVolumeChange,
                        onToggleVoiceAnnouncer = onToggleVoiceAnnouncer,
                        onTogglePinDeckRadar = onTogglePinDeckRadar,
                        onToggleHaptics = onToggleHaptics
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun LiveCameraPreviewPanel(
    settings: AppSettings,
    hasCameraPermission: Boolean,
    pose: PoseSnapshot?,
    onPoseDetected: (PoseSnapshot?) -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ArcadeNavy,
        border = BorderStroke(3.dp, if (pose != null) ArcadeMint else ArcadeAqua),
        shadowElevation = 4.dp,
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasCameraPermission) {
                PoseCameraView(
                    cameraLens = settings.cameraLens,
                    mirrorTracking = settings.mirrorTracking,
                    activeHandedness = Handedness.RIGHT,
                    trackingPhase = if (pose != null) TrackingPhase.AIMING else TrackingPhase.NO_POSE,
                    poseSnapshot = pose,
                    onPoseDetected = onPoseDetected,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ArcadeNavy.copy(alpha = 0.84f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "${settings.cameraLens.label} • ${if (pose != null) "BODY LOCKED" else "STEP INTO VIEW"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (pose != null) ArcadeMint else Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ArcadeNavy.copy(alpha = 0.80f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (settings.cameraLens == CameraLensOption.BACK) {
                            "Place phone facing room below your TV"
                        } else {
                            "Prop phone upright facing you"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Videocam,
                        contentDescription = null,
                        tint = ArcadeAqua,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Live Framing Preview",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Allow camera access to verify your TV stand framing before playing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onRequestPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = ArcadeCoral),
                        modifier = Modifier.testTag("settings_allow_camera_button")
                    ) {
                        Text("Enable Preview")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsControlsList(
    settings: AppSettings,
    externalTvState: ExternalTvState,
    cloudAccount: CloudAccountState,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onOpenCalibration: () -> Unit,
    onResetCalibration: () -> Unit,
    onOpenTutorial: () -> Unit,
    onSelectCameraLens: (CameraLensOption) -> Unit,
    onToggleMirror: (Boolean) -> Unit,
    onSelectOrientation: (ScreenOrientationOption) -> Unit,
    onToggleExternalTvMode: (Boolean) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleHandsFree: (Boolean) -> Unit,
    onToggleRequireReadyPose: (Boolean) -> Unit,
    onToggleBackCameraCountdown: (Boolean) -> Unit,
    onToggleLungeBoost: (Boolean) -> Unit,
    onToggleAutoReplay: (Boolean) -> Unit,
    onToggleBumperAutoDisableStreak: (Boolean) -> Unit,
    onToggleBumperAutoDisableTenthFrame: (Boolean) -> Unit,
    onDeadZoneChange: (Float) -> Unit,
    onSwingSensitivityChange: (Float) -> Unit,
    onSpinSensitivityChange: (Float) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onToggleAmbience: (Boolean) -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onVoiceVolumeChange: (Float) -> Unit,
    onToggleVoiceAnnouncer: (Boolean) -> Unit,
    onTogglePinDeckRadar: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit
) {
    val context = LocalContext.current
    SettingsCard(
        title = "Account & Cloud Sync",
        icon = when (cloudAccount.syncStatus) {
            CloudSyncStatus.OFFLINE_OR_ERROR -> Icons.Filled.CloudOff
            CloudSyncStatus.SYNCING -> Icons.Filled.CloudSync
            else -> Icons.Filled.CloudDone
        }
    ) {
        val lastSyncedLabel = remember(cloudAccount.lastSyncedAtMs) {
            cloudAccount.lastSyncedAtMs?.let {
                SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(it))
            }
        }
        Text(
            text = cloudAccount.displayName.ifBlank { "Signed-In Bowler" },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        if (cloudAccount.email.isNotBlank()) {
            Text(
                text = cloudAccount.email,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = when (cloudAccount.syncStatus) {
                CloudSyncStatus.SYNCING -> "Syncing coins, cosmetics, records & leaderboards..."
                CloudSyncStatus.SYNCED -> "Status: Cloud Synced${lastSyncedLabel?.let { " • $it" }.orEmpty()}"
                CloudSyncStatus.OFFLINE_OR_ERROR -> cloudAccount.lastError ?: "Cloud sync paused — check connection and tap Sync Now."
                CloudSyncStatus.IDLE -> "Connected to Google Cloud Sync"
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (cloudAccount.syncStatus == CloudSyncStatus.OFFLINE_OR_ERROR) ArcadeCoral else ArcadeMint
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = onSyncNow,
                enabled = cloudAccount.syncStatus != CloudSyncStatus.SYNCING,
                colors = ButtonDefaults.buttonColors(containerColor = ArcadeAqua),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("settings_sync_now_button")
            ) {
                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (cloudAccount.syncStatus == CloudSyncStatus.SYNCING) "Syncing..." else "Sync Now")
            }
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("settings_sign_out_button")
            ) {
                Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sign Out")
            }
        }
    }

    SettingsCard(title = "Appearance & Theme", icon = Icons.Filled.Brightness6) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ThemeMode.entries.forEach { mode ->
                val selected = settings.themeMode == mode
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) ArcadeNavy else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        if (selected) 2.dp else 1.5.dp,
                        if (selected) ArcadeAqua else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectThemeMode(mode) }
                        .testTag("settings_theme_${mode.name}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    SettingsCard(title = "Full-Body Calibration & Guide", icon = Icons.Filled.AccessibilityNew) {
        val cal = settings.calibration
        Text(
            text = if (cal.isCalibrated) {
                "Calibrated (${if (cal.fullBodyCaptured) "Full Body" else "Upper Body"}) • Height Scale ${(cal.bodyHeightNorm * 100).toInt()}% • ${cal.dominantHand.label}"
            } else {
                "Not calibrated yet — run a quick 2-second stance scan to match throw speed to your height."
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (cal.isCalibrated) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = onOpenCalibration,
                colors = ButtonDefaults.buttonColors(containerColor = ArcadeCoral),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("settings_calibrate_button")
            ) {
                Text(if (cal.isCalibrated) "Recalibrate Body" else "Run Calibration")
            }
            if (cal.isCalibrated) {
                OutlinedButton(
                    onClick = onResetCalibration,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("settings_reset_calibration_button")
                ) {
                    Text("Reset")
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = onOpenTutorial,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("settings_replay_tutorial_button")
        ) {
            Icon(Icons.Filled.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Replay How-to-Play Tutorial")
        }
    }

    SettingsCard(title = "Camera Lens (Below TV vs Standalone)", icon = Icons.Filled.Videocam) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            CameraLensOption.entries.forEach { option ->
                val selected = settings.cameraLens == option
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) ArcadeNavy else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.5.dp,
                        color = if (selected) ArcadeAqua else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectCameraLens(option) }
                        .testTag("settings_camera_${option.name}")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Icon(
                            imageVector = if (option == CameraLensOption.BACK) Icons.Filled.CameraRear else Icons.Filled.CameraFront,
                            contentDescription = null,
                            tint = if (selected) ArcadeAqua else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = option.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selected) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    SettingsCard(title = "Dedicated External TV & Orientation", icon = Icons.Filled.Tv) {
        val connectedDisplay = externalTvState.availableDisplays.firstOrNull()
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (externalTvState.isExternalDisplayConnected) {
                ArcadeMint.copy(alpha = 0.14f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            border = BorderStroke(
                1.dp,
                if (externalTvState.isExternalDisplayConnected) ArcadeMint else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Tv,
                    contentDescription = null,
                    tint = if (externalTvState.isExternalDisplayConnected) ArcadeMint else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (connectedDisplay != null) {
                            "TV Connected: ${connectedDisplay.name}"
                        } else {
                            "No External TV Display Detected"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (connectedDisplay != null) {
                            "${connectedDisplay.width}×${connectedDisplay.height} @ ${connectedDisplay.refreshRate.toInt()}Hz • ${if (externalTvState.isTvModeActive) "Second-Screen Active" else "Mirroring"}"
                        } else {
                            "Connect via USB-C HDMI or Wireless Cast to show clean full-alley broadcast on TV while keeping camera & controls on phone."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleRow(
            icon = Icons.Filled.Cast,
            title = "Dedicated External TV Second-Screen",
            subtitle = "Sends clean full-alley view & scoreboard to TV while turning phone into camera setup & touch controller",
            checked = settings.externalTvModeEnabled,
            onCheckedChange = onToggleExternalTvMode,
            tag = "settings_external_tv_switch"
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = {
                val castIntent = Intent(Settings.ACTION_CAST_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val fallbackIntent = Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(castIntent) }
                    .onFailure { runCatching { context.startActivity(fallbackIntent) } }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("settings_open_cast_button")
        ) {
            Icon(Icons.Filled.Cast, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Connect TV (Cast / Display Settings)")
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ScreenOrientationOption.entries.forEach { option ->
                val selected = settings.screenOrientation == option
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) ArcadeCoral else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.5.dp,
                        if (selected) ArcadeCoral else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectOrientation(option) }
                        .testTag("settings_orientation_${option.name}")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    SettingsCard(title = "Living-Room Controls", icon = Icons.Filled.PanTool) {
        SettingToggleRow(
            icon = Icons.Filled.Lock,
            title = "Ready Pose Lock (0.5s Hip Hold)",
            subtitle = "Hold ball hand near hip for 0.5s before backswing to prevent accidental throws",
            checked = settings.requireReadyPose,
            onCheckedChange = onToggleRequireReadyPose,
            tag = "settings_ready_pose_switch"
        )
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleRow(
            icon = Icons.Filled.Timer,
            title = "Back-Camera 10s Countdown",
            subtitle = "Gives you 10 seconds with audio ticks to step back after propping phone on a tripod",
            checked = settings.backCameraCountdownEnabled,
            onCheckedChange = onToggleBackCameraCountdown,
            tag = "settings_back_countdown_switch"
        )
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleRow(
            icon = Icons.Filled.Bolt,
            title = "Lunge / Slide Power Boost",
            subtitle = "Drop into a bowling lunge or slide during your throw for up to +18% ball speed",
            checked = settings.lungeBoostEnabled,
            onCheckedChange = onToggleLungeBoost,
            tag = "settings_lunge_boost_switch"
        )
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleRow(
            icon = Icons.Filled.Replay,
            title = "Auto Follow-Cam Strike Replay",
            subtitle = "Automatically replay slow-motion ball-follow camera after every Strike",
            checked = settings.autoReplayOnStrike,
            onCheckedChange = onToggleAutoReplay,
            tag = "settings_auto_replay_switch"
        )
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleRow(
            icon = Icons.Filled.Flip,
            title = "Mirror Camera View",
            subtitle = "Moving right in front of the TV moves the ball right on screen",
            checked = settings.mirrorTracking,
            onCheckedChange = onToggleMirror,
            tag = "settings_mirror_switch"
        )
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleRow(
            icon = Icons.Filled.PanTool,
            title = "Hands-Free TV Mode",
            subtitle = "Raise hand overhead to Start/Rematch & auto-advance turns",
            checked = settings.handsFreeMode,
            onCheckedChange = onToggleHandsFree,
            tag = "settings_handsfree_switch"
        )
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleRow(
            icon = Icons.Filled.Shield,
            title = "Auto-Off Bumpers After 3 Marks",
            subtitle = "Turns bumpers off for a player after 3 strikes or spares in a row",
            checked = settings.bumperAutoDisableStreak,
            onCheckedChange = onToggleBumperAutoDisableStreak,
            tag = "settings_bumper_streak_switch"
        )
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleRow(
            icon = Icons.Filled.Shield,
            title = "Auto-Off Bumpers in 10th Frame",
            subtitle = "Automatically lowers bumpers in the final frame for extra drama",
            checked = settings.bumperAutoDisableTenthFrame,
            onCheckedChange = onToggleBumperAutoDisableTenthFrame,
            tag = "settings_bumper_tenth_switch"
        )
    }

    SettingsCard(title = "Swing, Spin & One-Euro Filter Tuning", icon = Icons.Filled.Tune) {
        Text(
            text = "Jitter Dead Zone (${(settings.deadZoneRatio * 100).toInt()}%)",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Ignores tiny standing wobble on aim and wrist spin (15% recommended)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = settings.deadZoneRatio,
            onValueChange = onDeadZoneChange,
            valueRange = 0f..0.25f,
            colors = SliderDefaults.colors(
                thumbColor = ArcadeMint,
                activeTrackColor = ArcadeMint
            ),
            modifier = Modifier.testTag("settings_deadzone_slider")
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Arm Swing Power Sensitivity (${String.format("%.1fx", settings.swingSensitivity)})",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Higher makes throws easier for kids, seated play, or further TV distance",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = settings.swingSensitivity,
            onValueChange = onSwingSensitivityChange,
            valueRange = 0.7f..1.4f,
            colors = SliderDefaults.colors(
                thumbColor = ArcadeCoral,
                activeTrackColor = ArcadeCoral
            ),
            modifier = Modifier.testTag("settings_swing_slider")
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Wrist Hook Spin Sensitivity (${String.format("%.1fx", settings.spinSensitivity)})",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Slider(
            value = settings.spinSensitivity,
            onValueChange = onSpinSensitivityChange,
            valueRange = 0.6f..1.5f,
            colors = SliderDefaults.colors(
                thumbColor = ArcadeAqua,
                activeTrackColor = ArcadeAqua
            ),
            modifier = Modifier.testTag("settings_spin_slider")
        )
    }

    SettingsCard(title = "Arcade Audio, Mixer & Haptics", icon = Icons.Filled.VolumeUp) {
        SettingToggleRow(
            icon = Icons.Filled.MusicNote,
            title = "Arcade Background Music",
            subtitle = "Upbeat bowling lounge groove that ducks automatically during callouts",
            checked = settings.musicEnabled,
            onCheckedChange = onToggleMusic,
            tag = "settings_music_switch"
        )
        Spacer(modifier = Modifier.height(6.dp))
        VolumeSliderRow(
            label = "Music Volume",
            value = settings.musicVolume,
            enabled = settings.musicEnabled,
            accentColor = ArcadeGold,
            onValueChange = onMusicVolumeChange,
            tag = "settings_music_volume_slider"
        )
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleRow(
            icon = Icons.Filled.SurroundSound,
            title = "Lane Ambience & Ball-Rolling Audio",
            subtitle = "Continuous alley room warmth and speed-reactive ball roll sound on wood",
            checked = settings.ambienceEnabled,
            onCheckedChange = onToggleAmbience,
            tag = "settings_ambience_switch"
        )
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleRow(
            icon = Icons.Filled.VolumeUp,
            title = "Arcade Sound Effects",
            subtitle = "Pin crashes, bumper boings, and strike chimes",
            checked = settings.soundEnabled,
            onCheckedChange = onToggleSound,
            tag = "settings_sound_switch"
        )
        Spacer(modifier = Modifier.height(6.dp))
        VolumeSliderRow(
            label = "SFX & Ambience Volume",
            value = settings.sfxVolume,
            enabled = settings.soundEnabled,
            accentColor = ArcadeCoral,
            onValueChange = onSfxVolumeChange,
            tag = "settings_sfx_volume_slider"
        )
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleRow(
            icon = Icons.Filled.RecordVoiceOver,
            title = "Voice Announcer Callouts",
            subtitle = "On-device sports announcer calls Strikes, Turkeys, Spares & Splits",
            checked = settings.voiceAnnouncerEnabled,
            onCheckedChange = onToggleVoiceAnnouncer,
            tag = "settings_voice_announcer_switch"
        )
        Spacer(modifier = Modifier.height(6.dp))
        VolumeSliderRow(
            label = "Voice Volume",
            value = settings.voiceVolume,
            enabled = settings.voiceAnnouncerEnabled,
            accentColor = ArcadeAqua,
            onValueChange = onVoiceVolumeChange,
            tag = "settings_voice_volume_slider"
        )
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleRow(
            icon = Icons.Filled.Radar,
            title = "Live Pin-Deck Radar HUD",
            subtitle = "Top-down standing pin diagram with split alerts & spare target guide",
            checked = settings.pinDeckRadarEnabled,
            onCheckedChange = onTogglePinDeckRadar,
            tag = "settings_pin_radar_switch"
        )
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleRow(
            icon = Icons.Filled.Vibration,
            title = "Haptic Feedback",
            subtitle = "Vibration feedback on releases and strikes",
            checked = settings.hapticsEnabled,
            onCheckedChange = onToggleHaptics,
            tag = "settings_haptics_switch"
        )
    }
}

@Composable
private fun VolumeSliderRow(
    label: String,
    value: Float,
    enabled: Boolean,
    accentColor: Color,
    onValueChange: (Float) -> Unit,
    tag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${(value * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ArcadeCoral,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ArcadeAqua,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ArcadeAqua
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}
