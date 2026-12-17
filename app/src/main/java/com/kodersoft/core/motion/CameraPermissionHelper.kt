package com.kodersoft.core.motion

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

@Stable
class CameraPermissionState internal constructor(
    initialGranted: Boolean,
    private val launchRequest: () -> Unit
) {
    var hasPermission by mutableStateOf(initialGranted)
        internal set

    fun requestPermission() {
        launchRequest()
    }
}

@Composable
fun rememberCameraPermissionState(): CameraPermissionState {
    val context = LocalContext.current
    var stateHolder: CameraPermissionState? = null
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        stateHolder?.hasPermission = granted
    }
    val initialGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED
    val state = remember(context) {
        CameraPermissionState(
            initialGranted = initialGranted,
            launchRequest = { launcher.launch(Manifest.permission.CAMERA) }
        )
    }
    state.hasPermission = initialGranted || state.hasPermission
    stateHolder = state
    return state
}
