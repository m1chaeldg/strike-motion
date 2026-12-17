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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.automirrored.filled.Logout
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
internal fun LiveCameraPreviewPanel(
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
                        text = "${settings.cameraLens.label} â€¢ ${if (pose != null) "BODY LOCKED" else "STEP INTO VIEW"}",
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

