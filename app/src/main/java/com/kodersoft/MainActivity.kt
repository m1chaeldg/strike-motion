package com.kodersoft

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kodersoft.core.model.ScreenOrientationOption

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StrikeMotionAuthGate(
                onApplyOrientation = { option ->
                    requestedOrientation = when (option) {
                        ScreenOrientationOption.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        ScreenOrientationOption.LANDSCAPE_TV -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        ScreenOrientationOption.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    }
                }
            )
        }
    }
}
