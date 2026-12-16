package com.kodersoft.core.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kodersoft.R
import com.kodersoft.core.data.BowlerProfileEntity
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.BodyCalibration
import com.kodersoft.core.model.CameraLensOption
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.motion.BodyCalibrationProcessor
import com.kodersoft.core.motion.CalibrationLiveStatus
import com.kodersoft.core.motion.PoseCameraView
import com.kodersoft.core.ui.components.ArcadeActionButton
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeCoralDark
import com.kodersoft.core.ui.theme.ArcadeCream
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy
import com.kodersoft.core.ui.theme.ArcadeSurfaceWarm
import kotlinx.coroutines.delay

@Composable
fun CalibrationScreen(
    settings: AppSettings,
    savedProfiles: List<BowlerProfileEntity> = emptyList(),
    targetSlotId: Int = 1,
    onSelectSlot: (Int) -> Unit = {},
    onClearSlotCalibration: (Int) -> Unit = {},
    onBack: () -> Unit,
    onFlipCamera: () -> Unit,
    onCountdownTick: (Boolean) -> Unit,
    onSaveCalibration: (BodyCalibration) -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val selectedProfile = savedProfiles.firstOrNull { it.slotIndex == targetSlotId }
    val initialHand = selectedProfile?.handednessName?.let { name ->
        Handedness.entries.firstOrNull { it.name == name }
    } ?: settings.calibration.dominantHand

    val processor = remember(targetSlotId) { BodyCalibrationProcessor(initialHand) }
    var livePose by remember { mutableStateOf<PoseSnapshot?>(null) }
    var liveStatus by remember(targetSlotId) {
        mutableStateOf(CalibrationLiveStatus(detectedHand = initialHand))
    }
    var allowUpperBodyFallback by remember { mutableStateOf(false) }
    var countdownSec by remember(targetSlotId) { mutableIntStateOf(0) }
    var hasSavedResult by remember(targetSlotId) { mutableStateOf(false) }

    LaunchedEffect(countdownSec) {
        if (countdownSec > 0) {
            onCountdownTick(countdownSec <= 3)
            delay(1000L)
            countdownSec -= 1
        }
    }

    LaunchedEffect(liveStatus.completedCalibration, targetSlotId) {
        val result = liveStatus.completedCalibration
        if (result != null && !hasSavedResult) {
            hasSavedResult = true
            onSaveCalibration(result)
        }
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
        val isWide = maxWidth > maxHeight && maxWidth >= 620.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Header bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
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
                                .testTag("calibration_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.calibration_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Memorizes ${selectedProfile?.name ?: "Player $targetSlotId"}'s stance, proportions & jersey color",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ArcadeNavy,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onFlipCamera)
                        .testTag("calibration_flip_camera_chip")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Cameraswitch,
                            contentDescription = stringResource(R.string.cd_flip_camera),
                            tint = ArcadeAqua,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (settings.cameraLens == CameraLensOption.BACK) "Back Cam" else "Front Cam",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            }

            // Player 1..6 Recognition Profile Selector
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                (1..6).forEach { slot ->
                    val profile = savedProfiles.firstOrNull { it.slotIndex == slot }
                    val isMemorized = profile?.toCalibration()?.hasBiometricSignature == true ||
                        (slot == 1 && settings.calibration.hasBiometricSignature)
                    val selected = slot == targetSlotId
                    val labelName = profile?.name?.take(10) ?: "P$slot"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) ArcadeNavy else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            when {
                                selected -> ArcadeAqua
                                isMemorized -> ArcadeMint
                                else -> MaterialTheme.colorScheme.outline
                            }
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectSlot(slot) }
                            .testTag("calibration_slot_$slot")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = "P$slot $labelName",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            if (isMemorized) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Memorized",
                                    tint = ArcadeMint,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
                val activeSlotMemorized = selectedProfile?.toCalibration()?.hasBiometricSignature == true ||
                    (targetSlotId == 1 && settings.calibration.hasBiometricSignature)
                if (activeSlotMemorized) {
                    OutlinedButton(
                        onClick = {
                            onClearSlotCalibration(targetSlotId)
                            hasSavedResult = false
                            processor.reset()
                            liveStatus = CalibrationLiveStatus(detectedHand = initialHand)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("calibration_clear_slot_button")
                    ) {
                        Text("Forget P$targetSlotId")
                    }
                }
            }

            if (isWide) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    CalibrationCameraCard(
                        settings = settings,
                        hasCameraPermission = hasCameraPermission,
                        pose = livePose,
                        status = liveStatus,
                        countdownSec = countdownSec,
                        onPoseDetected = { pose ->
                            livePose = pose
                            liveStatus = processor.processFrame(
                                pose = pose,
                                allowUpperBodyOnly = allowUpperBodyFallback,
                                canCapture = countdownSec == 0
                            )
                        },
                        onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                            .padding(bottom = 10.dp)
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 12.dp)
                    ) {
                        CalibrationControlColumn(
                            settings = settings,
                            status = liveStatus,
                            allowUpperBodyFallback = allowUpperBodyFallback,
                            countdownSec = countdownSec,
                            onSelectHand = { hand ->
                                processor.setSelectedHand(hand)
                                liveStatus = liveStatus.copy(detectedHand = hand)
                            },
                            onToggleUpperBody = { allowUpperBodyFallback = !allowUpperBodyFallback },
                            onStartBackCamTimer = {
                                hasSavedResult = false
                                processor.reset()
                                countdownSec = 10
                            },
                            onRecalibrate = {
                                hasSavedResult = false
                                countdownSec = 0
                                processor.reset()
                                liveStatus = CalibrationLiveStatus(detectedHand = liveStatus.detectedHand)
                            },
                            onDone = onBack
                        )
                    }
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    CalibrationCameraCard(
                        settings = settings,
                        hasCameraPermission = hasCameraPermission,
                        pose = livePose,
                        status = liveStatus,
                        countdownSec = countdownSec,
                        onPoseDetected = { pose ->
                            livePose = pose
                            liveStatus = processor.processFrame(
                                pose = pose,
                                allowUpperBodyOnly = allowUpperBodyFallback,
                                canCapture = countdownSec == 0
                            )
                        },
                        onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(310.dp)
                    )

                    CalibrationControlColumn(
                        settings = settings,
                        status = liveStatus,
                        allowUpperBodyFallback = allowUpperBodyFallback,
                        countdownSec = countdownSec,
                        onSelectHand = { hand ->
                            processor.setSelectedHand(hand)
                            liveStatus = liveStatus.copy(detectedHand = hand)
                        },
                        onToggleUpperBody = { allowUpperBodyFallback = !allowUpperBodyFallback },
                        onStartBackCamTimer = {
                            hasSavedResult = false
                            processor.reset()
                            countdownSec = 10
                        },
                        onRecalibrate = {
                            hasSavedResult = false
                            countdownSec = 0
                            processor.reset()
                            liveStatus = CalibrationLiveStatus(detectedHand = liveStatus.detectedHand)
                        },
                        onDone = onBack
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }
}

@Composable
private fun CalibrationCameraCard(
    settings: AppSettings,
    hasCameraPermission: Boolean,
    pose: PoseSnapshot?,
    status: CalibrationLiveStatus,
    countdownSec: Int,
    onPoseDetected: (PoseSnapshot?) -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        status.completedCalibration != null -> ArcadeMint
        status.captureProgress > 0.05f -> ArcadeGold
        status.isFullBodyReady -> ArcadeMint
        else -> ArcadeAqua
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = ArcadeNavy,
        border = BorderStroke(3.dp, borderColor),
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasCameraPermission) {
                PoseCameraView(
                    cameraLens = settings.cameraLens,
                    mirrorTracking = settings.mirrorTracking,
                    activeHandedness = status.detectedHand,
                    trackingPhase = when {
                        status.completedCalibration != null -> TrackingPhase.READY_POSE
                        status.captureProgress > 0.05f -> TrackingPhase.BACKSWING
                        pose != null -> TrackingPhase.AIMING
                        else -> TrackingPhase.NO_POSE
                    },
                    poseSnapshot = pose,
                    onPoseDetected = onPoseDetected,
                    modifier = Modifier.fillMaxSize()
                )

                // Full-body guide box overlay
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val padX = size.width * 0.18f
                    val padY = size.height * 0.08f
                    val frameW = size.width - padX * 2f
                    val frameH = size.height - padY * 2f
                    drawRoundRect(
                        color = borderColor.copy(alpha = 0.65f),
                        topLeft = Offset(padX, padY),
                        size = Size(frameW, frameH),
                        cornerRadius = CornerRadius(24f, 24f),
                        style = Stroke(
                            width = 4f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f))
                        )
                    )
                }

                // Top status pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ArcadeNavy.copy(alpha = 0.86f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = when {
                            status.completedCalibration != null -> "CALIBRATION COMPLETE"
                            countdownSec > 0 -> "WALK BACK: ${countdownSec}s"
                            status.captureProgress > 0.05f -> "HOLD STILL ${(status.captureProgress * 100).toInt()}%"
                            else -> "FULL-BODY SCAN"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = borderColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                // Big center countdown or capture ring
                if (countdownSec > 0) {
                    Surface(
                        shape = CircleShape,
                        color = ArcadeCoral.copy(alpha = 0.92f),
                        border = BorderStroke(3.dp, Color.White),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(94.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = countdownSec.toString(),
                                style = MaterialTheme.typography.displayMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else if (status.captureProgress in 0.05f..0.99f) {
                    Surface(
                        shape = CircleShape,
                        color = ArcadeNavy.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(86.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { status.captureProgress },
                                strokeWidth = 6.dp,
                                color = ArcadeMint,
                                trackColor = Color.White.copy(alpha = 0.22f),
                                modifier = Modifier.fillMaxSize().padding(6.dp)
                            )
                            Text(
                                text = "${(status.captureProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Bottom live hint
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ArcadeNavy.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                ) {
                    Text(
                        text = status.hintText,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Videocam,
                        contentDescription = null,
                        tint = ArcadeAqua,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Camera Needed for Calibration",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Allow camera access so StrikeMotion can measure your standing height and arm reach on-device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onRequestPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = ArcadeCoral),
                        modifier = Modifier.testTag("calibration_allow_camera_button")
                    ) {
                        Text("Allow Camera")
                    }
                }
            }
        }
    }
}

@Composable
private fun CalibrationControlColumn(
    settings: AppSettings,
    status: CalibrationLiveStatus,
    allowUpperBodyFallback: Boolean,
    countdownSec: Int,
    onSelectHand: (Handedness) -> Unit,
    onToggleUpperBody: () -> Unit,
    onStartBackCamTimer: () -> Unit,
    onRecalibrate: () -> Unit,
    onDone: () -> Unit
) {
    // Checklist card
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.AccessibilityNew, contentDescription = null, tint = ArcadeCoral)
                Text(
                    text = "Full-Body Visibility Check",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            ChecklistItemRow("Head & Shoulders", status.hasHeadAndShoulders)
            ChecklistItemRow("Both Arms Visible", status.hasArmsVisible)
            ChecklistItemRow("Hips & Waist Line", status.hasHipsVisible)
            ChecklistItemRow(
                label = if (allowUpperBodyFallback) "Legs (Optional - Upper Body Mode)" else "Knees & Feet Visible",
                checked = status.hasLegsVisible || allowUpperBodyFallback
            )
            ChecklistItemRow("Good 2–3 m Distance", status.isDistanceGood)

            if (!status.hasLegsVisible && status.completedCalibration == null) {
                OutlinedButton(
                    onClick = onToggleUpperBody,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("calibration_upper_body_toggle")
                ) {
                    Text(
                        text = if (allowUpperBodyFallback) "Require Full Body Instead" else "Tight Room? Calibrate Upper Body Only",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }

    // Dominant hand selector
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Dominant Throwing Hand",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Tap below or raise your throwing hand above your shoulder",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Handedness.entries.forEach { hand ->
                    val selected = status.detectedHand == hand
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) ArcadeNavy else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            if (selected) 2.dp else 1.5.dp,
                            if (selected) ArcadeAqua else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectHand(hand) }
                            .testTag("calibration_hand_${hand.name}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = hand.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    // Actions: 10s tripod timer or Done / Recalibrate
    if (status.completedCalibration != null) {
        val cal = status.completedCalibration
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ArcadeMint.copy(alpha = 0.2f),
            border = BorderStroke(2.dp, ArcadeMint),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Saved Calibration Profile",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Height Scale ${(cal.bodyHeightNorm * 100).toInt()}% • ${cal.dominantHand.label} • ${if (cal.fullBodyCaptured) "Full-Body" else "Upper-Body"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onRecalibrate,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .weight(0.8f)
                    .height(54.dp)
                    .testTag("calibration_retry_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Retry")
            }
            ArcadeActionButton(
                text = "Done & Bowl",
                icon = Icons.Filled.CheckCircle,
                containerColor = ArcadeCoral,
                rimColor = ArcadeCoralDark,
                onClick = onDone,
                testTagName = "calibration_done_button",
                modifier = Modifier.weight(1.2f)
            )
        }
    } else if (settings.cameraLens == CameraLensOption.BACK || countdownSec > 0) {
        ArcadeActionButton(
            text = if (countdownSec > 0) "Walking Back (${countdownSec}s)..." else "Start 10s Tripod Timer",
            icon = Icons.Filled.Timer,
            containerColor = ArcadeNavy,
            rimColor = Color(0xFF0A1224),
            onClick = onStartBackCamTimer,
            testTagName = "calibration_10s_timer_button"
        )
    }
}

@Composable
private fun ChecklistItemRow(label: String, checked: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = if (checked) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (checked) ArcadeMint else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (checked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
