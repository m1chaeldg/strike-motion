package com.kodersoft

import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.CameraLensOption
import com.kodersoft.games.airslash.AirSlashUiState
import com.kodersoft.games.bladeorchard.BladeOrchardUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraStandardizationUnitTest {

    @Test
    fun allUiStatesMatchGlobalCameraDefaults() {
        val defaultSettings = AppSettings()
        assertEquals(CameraLensOption.BACK, defaultSettings.cameraLens)
        assertTrue(defaultSettings.mirrorTracking)

        val bladeState = BladeOrchardUiState()
        assertEquals(defaultSettings.cameraLens, bladeState.cameraLens)
        assertEquals(defaultSettings.mirrorTracking, bladeState.mirrorTracking)
        assertFalse(bladeState.isFrontCamera)

        val airSlashState = AirSlashUiState()
        assertEquals(defaultSettings.cameraLens, airSlashState.cameraLens)
        assertEquals(defaultSettings.mirrorTracking, airSlashState.mirrorTracking)
    }
}
