package com.kodersoft.motion

import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import com.kodersoft.model.CameraLensOption
import com.kodersoft.model.Handedness
import com.kodersoft.model.JointPoint
import com.kodersoft.model.PoseSnapshot
import com.kodersoft.model.TrackingPhase
import com.kodersoft.ui.theme.ArcadeAqua
import com.kodersoft.ui.theme.ArcadeCoral
import com.kodersoft.ui.theme.ArcadeGold
import com.kodersoft.ui.theme.ArcadeMint
import java.util.concurrent.Executors

@Composable
fun PoseCameraView(
    cameraLens: CameraLensOption,
    mirrorTracking: Boolean,
    activeHandedness: Handedness,
    trackingPhase: TrackingPhase,
    poseSnapshot: PoseSnapshot?,
    onPoseDetected: (PoseSnapshot?) -> Unit,
    onCameraError: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnPose by rememberUpdatedState(onPoseDetected)
    val latestOnError by rememberUpdatedState(onCameraError)
    val latestMirror by rememberUpdatedState(mirrorTracking)

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val poseDetector = remember {
        val options = PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build()
        PoseDetection.getClient(options)
    }

    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val desiredPreviewScaleX = when (cameraLens) {
        CameraLensOption.FRONT -> if (mirrorTracking) 1f else -1f
        CameraLensOption.BACK -> if (mirrorTracking) -1f else 1f
    }
    previewView.scaleX = desiredPreviewScaleX

    DisposableEffect(lifecycleOwner, cameraLens) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        var boundProvider: ProcessCameraProvider? = null

        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                boundProvider = cameraProvider

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { analysis ->
                        analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                            analyzeFrame(
                                imageProxy = imageProxy,
                                poseDetector = poseDetector,
                                mirrorX = latestMirror,
                                onPose = latestOnPose
                            )
                        }
                    }

                val selector = selectCameraWithFallback(cameraProvider, cameraLens)
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    imageAnalysis
                )
            } catch (e: Exception) {
                Log.e("PoseCameraView", "Failed to bind CameraX", e)
                latestOnError(e.localizedMessage ?: "Camera unavailable")
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            try {
                boundProvider?.unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            poseDetector.close()
            analysisExecutor.shutdown()
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        ArSkeletonOverlay(
            pose = poseSnapshot,
            activeHandedness = activeHandedness,
            phase = trackingPhase,
            modifier = Modifier.fillMaxSize()
        )
    }
}

private fun selectCameraWithFallback(
    cameraProvider: ProcessCameraProvider,
    desiredLens: CameraLensOption
): CameraSelector {
    val primary = if (desiredLens == CameraLensOption.BACK) {
        CameraSelector.DEFAULT_BACK_CAMERA
    } else {
        CameraSelector.DEFAULT_FRONT_CAMERA
    }
    val fallback = if (desiredLens == CameraLensOption.BACK) {
        CameraSelector.DEFAULT_FRONT_CAMERA
    } else {
        CameraSelector.DEFAULT_BACK_CAMERA
    }
    return when {
        cameraProvider.hasCamera(primary) -> primary
        cameraProvider.hasCamera(fallback) -> fallback
        else -> primary
    }
}

@OptIn(ExperimentalGetImage::class)
private fun analyzeFrame(
    imageProxy: ImageProxy,
    poseDetector: com.google.mlkit.vision.pose.PoseDetector,
    mirrorX: Boolean,
    onPose: (PoseSnapshot?) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }
    val rotationDegrees = imageProxy.imageInfo.rotationDegrees
    val inputImage = InputImage.fromMediaImage(mediaImage, rotationDegrees)

    val effectiveWidth = if (rotationDegrees == 90 || rotationDegrees == 270) {
        imageProxy.height.toFloat()
    } else {
        imageProxy.width.toFloat()
    }.coerceAtLeast(1f)
    val effectiveHeight = if (rotationDegrees == 90 || rotationDegrees == 270) {
        imageProxy.width.toFloat()
    } else {
        imageProxy.height.toFloat()
    }.coerceAtLeast(1f)

    poseDetector.process(inputImage)
        .addOnSuccessListener { pose ->
            onPose(pose.toSnapshot(effectiveWidth, effectiveHeight, mirrorX))
        }
        .addOnFailureListener {
            onPose(null)
        }
        .addOnCompleteListener {
            imageProxy.close()
        }
}

private fun Pose.toSnapshot(width: Float, height: Float, mirrorX: Boolean): PoseSnapshot? {
    if (allPoseLandmarks.isEmpty()) return null

    fun lm(type: Int): JointPoint? {
        val landmark = getPoseLandmark(type) ?: return null
        val normX = (landmark.position.x / width).coerceIn(0f, 1f)
        val normY = (landmark.position.y / height).coerceIn(0f, 1f)
        val finalX = if (mirrorX) 1f - normX else normX
        return JointPoint(
            x = finalX,
            y = normY,
            confidence = landmark.inFrameLikelihood
        )
    }

    return PoseSnapshot(
        timestampMs = System.currentTimeMillis(),
        nose = lm(PoseLandmark.NOSE),
        leftShoulder = lm(PoseLandmark.LEFT_SHOULDER),
        rightShoulder = lm(PoseLandmark.RIGHT_SHOULDER),
        leftElbow = lm(PoseLandmark.LEFT_ELBOW),
        rightElbow = lm(PoseLandmark.RIGHT_ELBOW),
        leftWrist = lm(PoseLandmark.LEFT_WRIST),
        rightWrist = lm(PoseLandmark.RIGHT_WRIST),
        leftHip = lm(PoseLandmark.LEFT_HIP),
        rightHip = lm(PoseLandmark.RIGHT_HIP),
        leftIndex = lm(PoseLandmark.LEFT_INDEX),
        rightIndex = lm(PoseLandmark.RIGHT_INDEX),
        leftPinky = lm(PoseLandmark.LEFT_PINKY),
        rightPinky = lm(PoseLandmark.RIGHT_PINKY)
    )
}

@Composable
fun ArSkeletonOverlay(
    pose: PoseSnapshot?,
    activeHandedness: Handedness,
    phase: TrackingPhase,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (pose == null) return@Canvas

        fun toOffset(joint: JointPoint?): Offset? {
            if (joint == null || joint.confidence < 0.35f) return null
            return Offset(joint.x * size.width, joint.y * size.height)
        }

        val lShoulder = toOffset(pose.leftShoulder)
        val rShoulder = toOffset(pose.rightShoulder)
        val lElbow = toOffset(pose.leftElbow)
        val rElbow = toOffset(pose.rightElbow)
        val lWrist = toOffset(pose.leftWrist)
        val rWrist = toOffset(pose.rightWrist)
        val lHip = toOffset(pose.leftHip)
        val rHip = toOffset(pose.rightHip)

        val activeColor = when (phase) {
            TrackingPhase.BACKSWING -> ArcadeGold
            TrackingPhase.RELEASED -> ArcadeMint
            else -> ArcadeCoral
        }
        val bodyColor = ArcadeAqua.copy(alpha = 0.88f)

        fun drawBone(a: Offset?, b: Offset?, color: Color, strokeWidth: Float) {
            if (a != null && b != null) {
                drawLine(
                    color = color.copy(alpha = 0.35f),
                    start = a,
                    end = b,
                    strokeWidth = strokeWidth * 2.2f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = a,
                    end = b,
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
            }
        }

        drawBone(lShoulder, rShoulder, bodyColor, 5f)
        drawBone(lShoulder, lHip, bodyColor, 4f)
        drawBone(rShoulder, rHip, bodyColor, 4f)
        drawBone(lHip, rHip, bodyColor, 4f)

        val rightActive = activeHandedness == Handedness.RIGHT
        drawBone(rShoulder, rElbow, if (rightActive) activeColor else bodyColor, if (rightActive) 7f else 4f)
        drawBone(rElbow, rWrist, if (rightActive) activeColor else bodyColor, if (rightActive) 7f else 4f)
        drawBone(lShoulder, lElbow, if (!rightActive) activeColor else bodyColor, if (!rightActive) 7f else 4f)
        drawBone(lElbow, lWrist, if (!rightActive) activeColor else bodyColor, if (!rightActive) 7f else 4f)

        val joints = listOf(lShoulder, rShoulder, lElbow, rElbow, lHip, rHip)
        joints.forEach { pt ->
            if (pt != null) {
                drawCircle(color = Color.White, radius = 6f, center = pt)
                drawCircle(color = bodyColor, radius = 9f, center = pt, style = Stroke(width = 2.5f))
            }
        }

        val activeWristPt = if (rightActive) rWrist else lWrist
        if (activeWristPt != null) {
            drawCircle(color = activeColor.copy(alpha = 0.28f), radius = 22f, center = activeWristPt)
            drawCircle(color = activeColor, radius = 12f, center = activeWristPt)
            drawCircle(color = Color.White, radius = 5.5f, center = activeWristPt)
        }
    }
}
