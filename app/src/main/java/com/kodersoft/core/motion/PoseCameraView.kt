package com.kodersoft.core.motion

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseDetector
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import com.kodersoft.core.model.CameraLensOption
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.JointPoint
import com.kodersoft.core.model.PoseSnapshot
import com.kodersoft.games.soccer.PreferredFoot
import com.kodersoft.core.model.TrackingPhase
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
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
    isLungeActive: Boolean = false,
    highlightLegsForKick: Boolean = false,
    kickFootHint: PreferredFoot = PreferredFoot.AUTO,
    dualPlayerSplitTracking: Boolean = false,
    p2Handedness: Handedness = Handedness.RIGHT,
    p2TrackingPhase: TrackingPhase = TrackingPhase.NO_POSE,
    p2PoseSnapshot: PoseSnapshot? = null,
    onDualPoseDetected: ((p1Pose: PoseSnapshot?, p2Pose: PoseSnapshot?) -> Unit)? = null,
    showSkeletonOverlay: Boolean = true,
    emitLiveFrames: Boolean = false,
    onLiveFrame: ((ImageBitmap?) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnPose by rememberUpdatedState(onPoseDetected)
    val latestOnDualPose by rememberUpdatedState(onDualPoseDetected)
    val latestOnError by rememberUpdatedState(onCameraError)
    val latestMirror by rememberUpdatedState(mirrorTracking)
    val latestDualSplit by rememberUpdatedState(dualPlayerSplitTracking)
    val latestEmitLiveFrames by rememberUpdatedState(emitLiveFrames)
    val latestOnLiveFrame by rememberUpdatedState(onLiveFrame)
    val lastLiveFrameMsRef = remember { java.util.concurrent.atomic.AtomicLong(0L) }
    val isDisposed = remember { java.util.concurrent.atomic.AtomicBoolean(false) }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val poseDetector = remember {
        val options = PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build()
        PoseDetection.getClient(options)
    }
    val secondaryPoseDetector = remember {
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

    var activeBoundLens by remember(cameraLens) { mutableStateOf(cameraLens) }

    val desiredPreviewScaleX = when (activeBoundLens) {
        CameraLensOption.FRONT -> if (mirrorTracking) 1f else -1f
        CameraLensOption.BACK -> if (mirrorTracking) -1f else 1f
    }
    previewView.scaleX = desiredPreviewScaleX

    val hasCameraPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    DisposableEffect(lifecycleOwner, cameraLens, hasCameraPermission) {
        if (!hasCameraPermission) {
            latestOnError("Camera permission required")
            return@DisposableEffect onDispose { }
        }
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        var effectCancelled = false
        var boundProvider: ProcessCameraProvider? = null
        var boundPreview: Preview? = null
        var boundAnalysis: ImageAnalysis? = null

        cameraProviderFuture.addListener({
            if (effectCancelled ||
                isDisposed.get() ||
                lifecycleOwner.lifecycle.currentState == androidx.lifecycle.Lifecycle.State.DESTROYED
            ) {
                return@addListener
            }
            try {
                val cameraProvider = cameraProviderFuture.get()
                if (effectCancelled || isDisposed.get()) return@addListener
                boundProvider = cameraProvider

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { analysis ->
                        analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                            if (effectCancelled || isDisposed.get()) {
                                imageProxy.close()
                                return@setAnalyzer
                            }
                            val dualCb = latestOnDualPose
                            val shouldEmitFrame = latestEmitLiveFrames && latestOnLiveFrame != null &&
                                run {
                                    val nowMs = System.currentTimeMillis()
                                    val prev = lastLiveFrameMsRef.get()
                                    if (nowMs - prev >= 42L) {
                                        lastLiveFrameMsRef.set(nowMs)
                                        true
                                    } else {
                                        false
                                    }
                                }
                            val frameCb = if (shouldEmitFrame) latestOnLiveFrame else null
                            if (latestDualSplit && dualCb != null) {
                                analyzeDualZoneFrame(
                                    imageProxy = imageProxy,
                                    p1Detector = poseDetector,
                                    p2Detector = secondaryPoseDetector,
                                    mirrorX = latestMirror,
                                    isDisposed = isDisposed,
                                    onDualPose = dualCb,
                                    onLiveFrame = frameCb
                                )
                            } else {
                                analyzeFrame(
                                    imageProxy = imageProxy,
                                    poseDetector = poseDetector,
                                    mirrorX = latestMirror,
                                    isDisposed = isDisposed,
                                    onPose = latestOnPose,
                                    onLiveFrame = frameCb
                                )
                            }
                        }
                    }

                val (selector, resolvedLens) = selectCameraWithFallback(cameraProvider, cameraLens)
                activeBoundLens = resolvedLens
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    imageAnalysis
                )
                boundPreview = preview
                boundAnalysis = imageAnalysis
            } catch (t: Throwable) {
                Log.e("PoseCameraView", "Failed to bind CameraX", t)
                latestOnError(t.localizedMessage ?: "Camera unavailable")
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            effectCancelled = true
            try {
                boundAnalysis?.clearAnalyzer()
                val toUnbind = listOfNotNull(boundPreview, boundAnalysis)
                if (toUnbind.isNotEmpty()) {
                    boundProvider?.unbind(*toUnbind.toTypedArray())
                }
            } catch (_: Throwable) {
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            isDisposed.set(true)
            try {
                analysisExecutor.execute {
                    runCatching { poseDetector.close() }
                    runCatching { secondaryPoseDetector.close() }
                }
            } catch (_: Exception) {
                runCatching { poseDetector.close() }
                runCatching { secondaryPoseDetector.close() }
            }
            analysisExecutor.shutdown()
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { previewView },
            update = { it.scaleX = desiredPreviewScaleX },
            modifier = Modifier.fillMaxSize()
        )

        if (showSkeletonOverlay) {
            ArSkeletonOverlay(
                pose = poseSnapshot,
                activeHandedness = activeHandedness,
                phase = trackingPhase,
                isLungeActive = isLungeActive,
                highlightLegsForKick = highlightLegsForKick,
                kickFootHint = kickFootHint,
                dualPlayerSplitTracking = dualPlayerSplitTracking,
                p2Pose = p2PoseSnapshot,
                p2Handedness = p2Handedness,
                p2Phase = p2TrackingPhase,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private fun selectCameraWithFallback(
    cameraProvider: ProcessCameraProvider,
    desiredLens: CameraLensOption
): Pair<CameraSelector, CameraLensOption> {
    val primary = if (desiredLens == CameraLensOption.BACK) {
        CameraSelector.DEFAULT_BACK_CAMERA
    } else {
        CameraSelector.DEFAULT_FRONT_CAMERA
    }
    val fallbackLens = if (desiredLens == CameraLensOption.BACK) {
        CameraLensOption.FRONT
    } else {
        CameraLensOption.BACK
    }
    val fallback = if (fallbackLens == CameraLensOption.BACK) {
        CameraSelector.DEFAULT_BACK_CAMERA
    } else {
        CameraSelector.DEFAULT_FRONT_CAMERA
    }
    val hasPrimary = runCatching { cameraProvider.hasCamera(primary) }.getOrDefault(false)
    val hasFallback = runCatching { cameraProvider.hasCamera(fallback) }.getOrDefault(false)
    return when {
        hasPrimary -> primary to desiredLens
        hasFallback -> fallback to fallbackLens
        else -> primary to desiredLens
    }
}

@OptIn(ExperimentalGetImage::class)
private fun analyzeFrame(
    imageProxy: ImageProxy,
    poseDetector: com.google.mlkit.vision.pose.PoseDetector,
    mirrorX: Boolean,
    isDisposed: java.util.concurrent.atomic.AtomicBoolean,
    onPose: (PoseSnapshot?) -> Unit,
    onLiveFrame: ((ImageBitmap?) -> Unit)? = null
) {
    if (isDisposed.get()) {
        imageProxy.close()
        return
    }
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }
    val rotationDegrees = imageProxy.imageInfo.rotationDegrees

    if (onLiveFrame != null && !isDisposed.get()) {
        runCatching {
            val rawBmp = imageProxy.toBitmap()
            val frameBmp = if (!rawBmp.isRecycled && rawBmp.width > 0 && rawBmp.height > 0) {
                buildUprightPreviewBitmap(
                    source = rawBmp,
                    rotationDegrees = rotationDegrees,
                    mirrorX = mirrorX
                )
            } else null
            if (frameBmp !== rawBmp) rawBmp.recycle()
            if (frameBmp != null && !frameBmp.isRecycled && !isDisposed.get()) {
                onLiveFrame(frameBmp.asImageBitmap())
            }
        }
    }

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

    try {
        poseDetector.process(inputImage)
            .addOnSuccessListener { pose ->
                if (!isDisposed.get()) {
                    onPose(pose.toSnapshot(imageProxy, rotationDegrees, effectiveWidth, effectiveHeight, mirrorX))
                }
            }
            .addOnFailureListener {
                if (!isDisposed.get()) {
                    onPose(null)
                }
            }
            .addOnCompleteListener {
                runCatching { imageProxy.close() }
            }
    } catch (_: Throwable) {
        runCatching { imageProxy.close() }
    }
}

private fun analyzeDualZoneFrame(
    imageProxy: ImageProxy,
    p1Detector: PoseDetector,
    p2Detector: PoseDetector,
    mirrorX: Boolean,
    isDisposed: java.util.concurrent.atomic.AtomicBoolean,
    onDualPose: (PoseSnapshot?, PoseSnapshot?) -> Unit,
    onLiveFrame: ((ImageBitmap?) -> Unit)? = null
) {
    if (isDisposed.get()) {
        imageProxy.close()
        return
    }
    val rawBitmap = try {
        imageProxy.toBitmap()
    } catch (_: Throwable) {
        null
    }
    if (rawBitmap == null) {
        imageProxy.close()
        if (!isDisposed.get()) onDualPose(null, null)
        return
    }

    val rotationDegrees = imageProxy.imageInfo.rotationDegrees
    val uprightBitmap = if (rotationDegrees != 0) {
        val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
        Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true).also {
            if (it !== rawBitmap) rawBitmap.recycle()
        }
    } else {
        rawBitmap
    }

    if (onLiveFrame != null && !isDisposed.get()) {
        runCatching {
            val previewBmp = buildUprightPreviewBitmap(
                source = uprightBitmap,
                rotationDegrees = 0,
                mirrorX = mirrorX
            )
            if (previewBmp != null && !previewBmp.isRecycled && !isDisposed.get()) {
                onLiveFrame(previewBmp.asImageBitmap())
            }
        }
    }

    val fullW = uprightBitmap.width
    val fullH = uprightBitmap.height
    if (fullW < 8 || fullH < 4 || isDisposed.get()) {
        uprightBitmap.recycle()
        imageProxy.close()
        if (!isDisposed.get()) onDualPose(null, null)
        return
    }

    val halfW = fullW / 2
    val rawLeftBmp = Bitmap.createBitmap(uprightBitmap, 0, 0, halfW, fullH)
    val rawRightBmp = Bitmap.createBitmap(uprightBitmap, halfW, 0, fullW - halfW, fullH)
    uprightBitmap.recycle()

    val p1Bmp = if (mirrorX) rawRightBmp else rawLeftBmp
    val p2Bmp = if (mirrorX) rawLeftBmp else rawRightBmp
    val fullAspect = (fullW.toFloat() / fullH.toFloat()).coerceIn(0.3f, 3.0f)

    try {
        val p1Task = p1Detector.process(InputImage.fromBitmap(p1Bmp, 0))
        val p2Task = p2Detector.process(InputImage.fromBitmap(p2Bmp, 0))

        Tasks.whenAllComplete(p1Task, p2Task)
            .addOnCompleteListener {
                try {
                    if (!isDisposed.get()) {
                        val p1Pose = if (p1Task.isSuccessful) {
                            p1Task.result?.toZoneSnapshot(
                                cropWidth = p1Bmp.width.toFloat(),
                                cropHeight = p1Bmp.height.toFloat(),
                                fullAspectRatio = fullAspect,
                                mirrorX = mirrorX,
                                zoneOffsetX = 0f,
                                zoneScaleX = 0.5f
                            )
                        } else null

                        val p2Pose = if (p2Task.isSuccessful) {
                            p2Task.result?.toZoneSnapshot(
                                cropWidth = p2Bmp.width.toFloat(),
                                cropHeight = p2Bmp.height.toFloat(),
                                fullAspectRatio = fullAspect,
                                mirrorX = mirrorX,
                                zoneOffsetX = 0.5f,
                                zoneScaleX = 0.5f
                            )
                        } else null

                        onDualPose(p1Pose, p2Pose)
                    }
                } finally {
                    rawLeftBmp.recycle()
                    rawRightBmp.recycle()
                    runCatching { imageProxy.close() }
                }
            }
    } catch (_: Throwable) {
        rawLeftBmp.recycle()
        rawRightBmp.recycle()
        runCatching { imageProxy.close() }
    }
}

private fun buildUprightPreviewBitmap(
    source: Bitmap,
    rotationDegrees: Int,
    mirrorX: Boolean
): Bitmap? {
    if (source.isRecycled || source.width <= 0 || source.height <= 0) return null
    val maxDim = 560f
    val w = source.width.coerceAtLeast(1)
    val h = source.height.coerceAtLeast(1)
    val rotSwapped = rotationDegrees == 90 || rotationDegrees == 270
    val effW = if (rotSwapped) h else w
    val effH = if (rotSwapped) w else h
    val scale = (maxDim / maxOf(effW, effH).toFloat()).coerceAtMost(1f)
    val matrix = Matrix().apply {
        if (rotationDegrees != 0) postRotate(rotationDegrees.toFloat())
        postScale(if (mirrorX) -scale else scale, scale)
    }
    val created = Bitmap.createBitmap(source, 0, 0, w, h, matrix, true)
    // Guarantee an independent bitmap so callers can always safely recycle `source`.
    return if (created === source) {
        source.copy(source.config ?: Bitmap.Config.ARGB_8888, false)
    } else {
        created
    }
}

private fun Pose.toZoneSnapshot(
    cropWidth: Float,
    cropHeight: Float,
    fullAspectRatio: Float,
    mirrorX: Boolean,
    zoneOffsetX: Float,
    zoneScaleX: Float
): PoseSnapshot? {
    if (allPoseLandmarks.isEmpty() || cropWidth <= 1f || cropHeight <= 1f) return null

    fun lm(type: Int): JointPoint? {
        val landmark = getPoseLandmark(type) ?: return null
        val px = landmark.position.x
        val py = landmark.position.y
        if (!px.isFinite() || !py.isFinite()) return null
        val localNormX = (px / cropWidth).coerceIn(0f, 1f)
        val localDisplayX = if (mirrorX) 1f - localNormX else localNormX
        val fullX = (zoneOffsetX + localDisplayX * zoneScaleX).coerceIn(0f, 1f)
        val fullY = (py / cropHeight).coerceIn(0f, 1f)
        val conf = landmark.inFrameLikelihood.takeIf { it.isFinite() } ?: 0f
        return JointPoint(
            x = fullX,
            y = fullY,
            confidence = conf
        )
    }

    return PoseSnapshot(
        timestampMs = System.currentTimeMillis(),
        nose = lm(PoseLandmark.NOSE),
        leftEar = lm(PoseLandmark.LEFT_EAR),
        rightEar = lm(PoseLandmark.RIGHT_EAR),
        leftShoulder = lm(PoseLandmark.LEFT_SHOULDER),
        rightShoulder = lm(PoseLandmark.RIGHT_SHOULDER),
        leftElbow = lm(PoseLandmark.LEFT_ELBOW),
        rightElbow = lm(PoseLandmark.RIGHT_ELBOW),
        leftWrist = lm(PoseLandmark.LEFT_WRIST),
        rightWrist = lm(PoseLandmark.RIGHT_WRIST),
        leftHip = lm(PoseLandmark.LEFT_HIP),
        rightHip = lm(PoseLandmark.RIGHT_HIP),
        leftKnee = lm(PoseLandmark.LEFT_KNEE),
        rightKnee = lm(PoseLandmark.RIGHT_KNEE),
        leftAnkle = lm(PoseLandmark.LEFT_ANKLE),
        rightAnkle = lm(PoseLandmark.RIGHT_ANKLE),
        leftIndex = lm(PoseLandmark.LEFT_INDEX),
        rightIndex = lm(PoseLandmark.RIGHT_INDEX),
        leftPinky = lm(PoseLandmark.LEFT_PINKY),
        rightPinky = lm(PoseLandmark.RIGHT_PINKY),
        imageAspectRatio = fullAspectRatio.takeIf { it.isFinite() } ?: 1f,
        torsoColorRgb = null
    )
}

private fun Pose.toSnapshot(
    imageProxy: ImageProxy,
    rotationDegrees: Int,
    width: Float,
    height: Float,
    mirrorX: Boolean
): PoseSnapshot? {
    if (allPoseLandmarks.isEmpty()) return null

    fun lm(type: Int): JointPoint? {
        val landmark = getPoseLandmark(type) ?: return null
        val px = landmark.position.x
        val py = landmark.position.y
        if (!px.isFinite() || !py.isFinite()) return null
        val normX = (px / width).coerceIn(0f, 1f)
        val normY = (py / height).coerceIn(0f, 1f)
        val finalX = if (mirrorX) 1f - normX else normX
        val conf = landmark.inFrameLikelihood.takeIf { it.isFinite() } ?: 0f
        return JointPoint(
            x = finalX,
            y = normY,
            confidence = conf
        )
    }

    val ls = lm(PoseLandmark.LEFT_SHOULDER)
    val rs = lm(PoseLandmark.RIGHT_SHOULDER)
    val lh = lm(PoseLandmark.LEFT_HIP)
    val rh = lm(PoseLandmark.RIGHT_HIP)
    val torsoRgb = sampleTorsoColorRgb(
        imageProxy = imageProxy,
        rotationDegrees = rotationDegrees,
        mirrorX = mirrorX,
        ls = ls,
        rs = rs,
        lh = lh,
        rh = rh
    )

    return PoseSnapshot(
        timestampMs = System.currentTimeMillis(),
        nose = lm(PoseLandmark.NOSE),
        leftEar = lm(PoseLandmark.LEFT_EAR),
        rightEar = lm(PoseLandmark.RIGHT_EAR),
        leftShoulder = ls,
        rightShoulder = rs,
        leftElbow = lm(PoseLandmark.LEFT_ELBOW),
        rightElbow = lm(PoseLandmark.RIGHT_ELBOW),
        leftWrist = lm(PoseLandmark.LEFT_WRIST),
        rightWrist = lm(PoseLandmark.RIGHT_WRIST),
        leftHip = lh,
        rightHip = rh,
        leftKnee = lm(PoseLandmark.LEFT_KNEE),
        rightKnee = lm(PoseLandmark.RIGHT_KNEE),
        leftAnkle = lm(PoseLandmark.LEFT_ANKLE),
        rightAnkle = lm(PoseLandmark.RIGHT_ANKLE),
        leftIndex = lm(PoseLandmark.LEFT_INDEX),
        rightIndex = lm(PoseLandmark.RIGHT_INDEX),
        leftPinky = lm(PoseLandmark.LEFT_PINKY),
        rightPinky = lm(PoseLandmark.RIGHT_PINKY),
        imageAspectRatio = (width / height).coerceIn(0.3f, 3.0f),
        torsoColorRgb = torsoRgb
    )
}

private fun sampleTorsoColorRgb(
    imageProxy: ImageProxy,
    rotationDegrees: Int,
    mirrorX: Boolean,
    ls: JointPoint?,
    rs: JointPoint?,
    lh: JointPoint?,
    rh: JointPoint?
): Int? {
    if (ls == null || rs == null || lh == null || rh == null) return null
    if (minOf(ls.confidence, rs.confidence, lh.confidence, rh.confidence) < 0.35f) return null

    return runCatching {
        val planes = imageProxy.planes
        if (planes.size < 3) return null
        val yPlane = planes[0]
        val uPlane = planes[1]
        val vPlane = planes[2]

        val rawX = ((ls.x + rs.x + lh.x + rh.x) * 0.25f).let { if (mirrorX) 1f - it else it }.coerceIn(0.05f, 0.95f)
        val rawY = ((ls.y + rs.y + lh.y + rh.y) * 0.25f).coerceIn(0.05f, 0.95f)

        val (bufNormX, bufNormY) = when (rotationDegrees) {
            90 -> rawY to (1f - rawX)
            180 -> (1f - rawX) to (1f - rawY)
            270 -> (1f - rawY) to rawX
            else -> rawX to rawY
        }

        val imgW = imageProxy.width
        val imgH = imageProxy.height
        if (imgW <= 4 || imgH <= 4) return null

        val centerPx = (bufNormX * (imgW - 1)).toInt().coerceIn(2, imgW - 3)
        val centerPy = (bufNormY * (imgH - 1)).toInt().coerceIn(2, imgH - 3)

        val yBuf = yPlane.buffer
        val uBuf = uPlane.buffer
        val vBuf = vPlane.buffer

        var rSum = 0
        var gSum = 0
        var bSum = 0
        var count = 0

        for (dy in -2..2 step 2) {
            for (dx in -2..2 step 2) {
                val px = (centerPx + dx).coerceIn(0, imgW - 1)
                val py = (centerPy + dy).coerceIn(0, imgH - 1)
                val yIdx = py * yPlane.rowStride + px * yPlane.pixelStride
                val uvX = px / 2
                val uvY = py / 2
                val uIdx = uvY * uPlane.rowStride + uvX * uPlane.pixelStride
                val vIdx = uvY * vPlane.rowStride + uvX * vPlane.pixelStride

                if (yIdx in 0 until yBuf.limit() && uIdx in 0 until uBuf.limit() && vIdx in 0 until vBuf.limit()) {
                    val yVal = (yBuf.get(yIdx).toInt() and 0xFF)
                    val uVal = (uBuf.get(uIdx).toInt() and 0xFF) - 128
                    val vVal = (vBuf.get(vIdx).toInt() and 0xFF) - 128

                    val r = (yVal + 1.370705f * vVal).toInt().coerceIn(0, 255)
                    val g = (yVal - 0.337633f * uVal - 0.698001f * vVal).toInt().coerceIn(0, 255)
                    val b = (yVal + 1.732446f * uVal).toInt().coerceIn(0, 255)
                    rSum += r
                    gSum += g
                    bSum += b
                    count++
                }
            }
        }
        if (count == 0) return null
        val rAvg = rSum / count
        val gAvg = gSum / count
        val bAvg = bSum / count
        (0xFF shl 24) or (rAvg shl 16) or (gAvg shl 8) or bAvg
    }.getOrNull()
}

@Composable
fun ArSkeletonOverlay(
    pose: PoseSnapshot?,
    activeHandedness: Handedness,
    phase: TrackingPhase,
    isLungeActive: Boolean = false,
    highlightLegsForKick: Boolean = false,
    kickFootHint: PreferredFoot = PreferredFoot.AUTO,
    dualPlayerSplitTracking: Boolean = false,
    p2Pose: PoseSnapshot? = null,
    p2Handedness: Handedness = Handedness.RIGHT,
    p2Phase: TrackingPhase = TrackingPhase.NO_POSE,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas

        if (dualPlayerSplitTracking) {
            drawLine(
                color = Color.White.copy(alpha = 0.65f),
                start = Offset(size.width * 0.5f, 0f),
                end = Offset(size.width * 0.5f, size.height),
                strokeWidth = 2.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
            )
        }

        if (pose != null) {
            drawSkeletonForPose(
                pose = pose,
                activeHandedness = activeHandedness,
                phase = phase,
                isLungeActive = isLungeActive,
                highlightLegsForKick = highlightLegsForKick,
                kickFootHint = kickFootHint,
                baseBodyColor = ArcadeAqua.copy(alpha = 0.88f)
            )
        }

        if (dualPlayerSplitTracking && p2Pose != null) {
            drawSkeletonForPose(
                pose = p2Pose,
                activeHandedness = p2Handedness,
                phase = p2Phase,
                isLungeActive = false,
                highlightLegsForKick = false,
                kickFootHint = PreferredFoot.AUTO,
                baseBodyColor = ArcadeCoral.copy(alpha = 0.88f)
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSkeletonForPose(
    pose: PoseSnapshot,
    activeHandedness: Handedness,
    phase: TrackingPhase,
    isLungeActive: Boolean,
    highlightLegsForKick: Boolean,
    kickFootHint: PreferredFoot,
    baseBodyColor: Color
) {
    // Match PreviewView ScaleType.FILL_CENTER so skeleton joints align with the center-cropped camera feed
    val viewAspect = size.width / size.height
    val imgAspect = pose.imageAspectRatio.coerceIn(0.3f, 3.0f)
    val drawWidth: Float
    val drawHeight: Float
    if (imgAspect > viewAspect) {
        drawHeight = size.height
        drawWidth = size.height * imgAspect
    } else {
        drawWidth = size.width
        drawHeight = size.width / imgAspect
    }
    val offsetX = (size.width - drawWidth) * 0.5f
    val offsetY = (size.height - drawHeight) * 0.5f

    fun toOffset(joint: JointPoint?): Offset? {
        if (joint == null || joint.confidence < 0.35f) return null
        return Offset(
            x = offsetX + joint.x * drawWidth,
            y = offsetY + joint.y * drawHeight
        )
    }

    val lShoulder = toOffset(pose.leftShoulder)
    val rShoulder = toOffset(pose.rightShoulder)
    val lElbow = toOffset(pose.leftElbow)
    val rElbow = toOffset(pose.rightElbow)
    val lWrist = toOffset(pose.leftWrist)
    val rWrist = toOffset(pose.rightWrist)
    val lHip = toOffset(pose.leftHip)
    val rHip = toOffset(pose.rightHip)
    val lKnee = toOffset(pose.leftKnee)
    val rKnee = toOffset(pose.rightKnee)
    val lAnkle = toOffset(pose.leftAnkle)
    val rAnkle = toOffset(pose.rightAnkle)

    val activeColor = when (phase) {
        TrackingPhase.READY_POSE -> ArcadeMint
        TrackingPhase.BACKSWING -> ArcadeGold
        TrackingPhase.RELEASED -> ArcadeMint
        else -> ArcadeCoral
    }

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

    if ((phase == TrackingPhase.AIMING || phase == TrackingPhase.READY_POSE) && lHip != null && rHip != null) {
        val hipY = (lHip.y + rHip.y) * 0.5f
        val hipLineColor = if (phase == TrackingPhase.READY_POSE) ArcadeMint else ArcadeGold
        drawLine(
            color = hipLineColor.copy(alpha = 0.45f),
            start = Offset(size.width * 0.14f, hipY),
            end = Offset(size.width * 0.86f, hipY),
            strokeWidth = 2.5f,
            cap = StrokeCap.Round
        )
    }

    drawBone(lShoulder, rShoulder, baseBodyColor, 5f)
    drawBone(lShoulder, lHip, baseBodyColor, 4f)
    drawBone(rShoulder, rHip, baseBodyColor, 4f)
    drawBone(lHip, rHip, baseBodyColor, 4f)

    val leftLegHot = highlightLegsForKick && (kickFootHint == PreferredFoot.LEFT || kickFootHint == PreferredFoot.AUTO)
    val rightLegHot = highlightLegsForKick && (kickFootHint == PreferredFoot.RIGHT || kickFootHint == PreferredFoot.AUTO)
    val lLegColor = if (leftLegHot) activeColor else if (isLungeActive) ArcadeGold else baseBodyColor
    val rLegColor = if (rightLegHot) activeColor else if (isLungeActive) ArcadeGold else baseBodyColor

    drawBone(lHip, lKnee, lLegColor, if (isLungeActive || leftLegHot) 6.5f else 4f)
    drawBone(lKnee, lAnkle, lLegColor, if (isLungeActive || leftLegHot) 7f else 4f)
    drawBone(rHip, rKnee, rLegColor, if (isLungeActive || rightLegHot) 6.5f else 4f)
    drawBone(rKnee, rAnkle, rLegColor, if (isLungeActive || rightLegHot) 7f else 4f)

    val rightActive = !highlightLegsForKick && activeHandedness == Handedness.RIGHT
    val leftActive = !highlightLegsForKick && activeHandedness == Handedness.LEFT
    drawBone(rShoulder, rElbow, if (rightActive) activeColor else baseBodyColor, if (rightActive) 7f else 4f)
    drawBone(rElbow, rWrist, if (rightActive) activeColor else baseBodyColor, if (rightActive) 7f else 4f)
    drawBone(lShoulder, lElbow, if (leftActive) activeColor else baseBodyColor, if (leftActive) 7f else 4f)
    drawBone(lElbow, lWrist, if (leftActive) activeColor else baseBodyColor, if (leftActive) 7f else 4f)

    val joints = listOf(lShoulder, rShoulder, lElbow, rElbow, lHip, rHip, lKnee, rKnee, lAnkle, rAnkle)
    joints.forEach { pt ->
        if (pt != null) {
            drawCircle(color = Color.White, radius = 5.5f, center = pt)
            drawCircle(color = baseBodyColor, radius = 8.5f, center = pt, style = Stroke(width = 2.2f))
        }
    }

    if (highlightLegsForKick) {
        listOfNotNull(
            lAnkle.takeIf { leftLegHot },
            rAnkle.takeIf { rightLegHot }
        ).forEach { anklePt ->
            drawCircle(color = activeColor.copy(alpha = 0.28f), radius = 22f, center = anklePt)
            drawCircle(color = activeColor, radius = 12f, center = anklePt)
            drawCircle(color = Color.White, radius = 5.5f, center = anklePt)
        }
        listOfNotNull(
            lKnee.takeIf { leftLegHot },
            rKnee.takeIf { rightLegHot }
        ).forEach { kneePt ->
            drawCircle(color = ArcadeGold.copy(alpha = 0.25f), radius = 16f, center = kneePt)
            drawCircle(color = ArcadeGold, radius = 8f, center = kneePt)
        }
    } else {
        val activeWristPt = if (activeHandedness == Handedness.RIGHT) rWrist else lWrist
        if (activeWristPt != null) {
            drawCircle(color = activeColor.copy(alpha = 0.28f), radius = 22f, center = activeWristPt)
            drawCircle(color = activeColor, radius = 12f, center = activeWristPt)
            drawCircle(color = Color.White, radius = 5.5f, center = activeWristPt)
        }
    }
}
