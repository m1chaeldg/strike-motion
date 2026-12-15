package com.kodersoft.ui.screens

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.material.icons.filled.CameraFront
import androidx.compose.material.icons.filled.CameraRear
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.kodersoft.model.AppSettings
import com.kodersoft.model.CameraLensOption
import com.kodersoft.model.Handedness
import com.kodersoft.model.PoseSnapshot
import com.kodersoft.model.ScreenOrientationOption
import com.kodersoft.model.TrackingPhase
import com.kodersoft.motion.PoseCameraView
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeCream
import com.kodersoft.ui.theme.ArcadeMint
import com.kodersoft.ui.theme.ArcadeNavy
import com.kodersoft.ui.theme.ArcadeSurfaceWarm

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onSelectCameraLens: (CameraLensOption) -> Unit,
    onToggleMirror: (Boolean) -> Unit,
    onSelectOrientation: (ScreenOrientationOption) -> Unit,
    onToggleHandsFree: (Boolean) -> Unit,
    onSwingSensitivityChange: (Float) -> Unit,
    onSpinSensitivityChange: (Float) -> Unit,
    onToggleSound: (Boolean) -> Unit,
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
            .background(Brush.verticalGradient(listOf(ArcadeCream, ArcadeSurfaceWarm)))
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
                    color = Color.White,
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
                            tint = ArcadeNavy
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = ArcadeNavy
                    )
                    Text(
                        text = "Tune your TV stand camera & living-room motion tracking",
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
                            onSelectCameraLens = onSelectCameraLens,
                            onToggleMirror = onToggleMirror,
                            onSelectOrientation = onSelectOrientation,
                            onToggleHandsFree = onToggleHandsFree,
                            onSwingSensitivityChange = onSwingSensitivityChange,
                            onSpinSensitivityChange = onSpinSensitivityChange,
                            onToggleSound = onToggleSound,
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
                        onSelectCameraLens = onSelectCameraLens,
                        onToggleMirror = onToggleMirror,
                        onSelectOrientation = onSelectOrientation,
                        onToggleHandsFree = onToggleHandsFree,
                        onSwingSensitivityChange = onSwingSensitivityChange,
                        onSpinSensitivityChange = onSpinSensitivityChange,
                        onToggleSound = onToggleSound,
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
    onSelectCameraLens: (CameraLensOption) -> Unit,
    onToggleMirror: (Boolean) -> Unit,
    onSelectOrientation: (ScreenOrientationOption) -> Unit,
    onToggleHandsFree: (Boolean) -> Unit,
    onSwingSensitivityChange: (Float) -> Unit,
    onSpinSensitivityChange: (Float) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit
) {
    SettingsCard(title = "Camera Lens (Below TV vs Standalone)", icon = Icons.Filled.Videocam) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            CameraLensOption.entries.forEach { option ->
                val selected = settings.cameraLens == option
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) ArcadeNavy else ArcadeCream,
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
                            tint = if (selected) ArcadeAqua else ArcadeNavy,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) Color.White else ArcadeNavy,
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

    SettingsCard(title = "TV Cast & Screen Orientation", icon = Icons.Filled.ScreenRotation) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ScreenOrientationOption.entries.forEach { option ->
                val selected = settings.screenOrientation == option
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) ArcadeCoral else ArcadeCream,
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
                            color = if (selected) Color.White else ArcadeNavy,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    SettingsCard(title = "Living-Room Controls", icon = Icons.Filled.PanTool) {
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
    }

    SettingsCard(title = "Swing & Wrist Spin Tuning", icon = Icons.Filled.Tune) {
        Text(
            text = "Arm Swing Power Sensitivity (${String.format("%.1fx", settings.swingSensitivity)})",
            style = MaterialTheme.typography.titleSmall,
            color = ArcadeNavy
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
            color = ArcadeNavy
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

    SettingsCard(title = "Arcade Audio & Haptics", icon = Icons.Filled.VolumeUp) {
        SettingToggleRow(
            icon = Icons.Filled.VolumeUp,
            title = "Arcade Sound Effects",
            subtitle = "Pin crashes, bumper boings, and strike chimes",
            checked = settings.soundEnabled,
            onCheckedChange = onToggleSound,
            tag = "settings_sound_switch"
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
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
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
                    color = ArcadeNavy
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
                    color = ArcadeNavy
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
