package com.kodersoft

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.kodersoft.core.data.SettingsRepository
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.CameraLensOption
import com.kodersoft.games.airslash.AirSlashUiState
import com.kodersoft.games.airslash.AirSlashViewModel
import com.kodersoft.games.bladeorchard.BladeOrchardUiState
import com.kodersoft.games.bladeorchard.BladeOrchardViewModel
import com.kodersoft.games.bowling.StrikeMotionViewModel
import com.kodersoft.games.court.CourtViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CameraStandardizationRobolectricTest {

    private suspend fun waitUntil(timeoutMs: Long = 5_000L, predicate: suspend () -> Boolean) {
        withTimeout(timeoutMs) {
            while (!predicate()) {
                delay(20L)
            }
        }
    }

    @Test
    fun defaultCameraLensIsConsistentAcrossModels() {
        assertEquals(CameraLensOption.BACK, AppSettings().cameraLens)
        assertEquals(CameraLensOption.BACK, BladeOrchardUiState().cameraLens)
        assertFalse(BladeOrchardUiState().isFrontCamera)
        assertEquals(CameraLensOption.BACK, AirSlashUiState().cameraLens)
    }

    @Test
    fun selectedCameraLensPersistsAndPropagatesAcrossAllViewModels() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val settingsRepo = SettingsRepository(app)
        settingsRepo.setCameraLens(CameraLensOption.BACK)
        settingsRepo.setMirrorTracking(true)

        val strikeVm = StrikeMotionViewModel(app, settingsRepo)
        val bladeVm = BladeOrchardViewModel(app)
        val airSlashVm = AirSlashViewModel(app)
        val courtVm = CourtViewModel(app)

        // Choose FRONT globally
        strikeVm.setCameraLens(CameraLensOption.FRONT)

        waitUntil {
            settingsRepo.settingsFlow.first().cameraLens == CameraLensOption.FRONT &&
                bladeVm.uiState.value.cameraLens == CameraLensOption.FRONT &&
                bladeVm.uiState.value.isFrontCamera &&
                airSlashVm.uiState.value.cameraLens == CameraLensOption.FRONT
        }

        // Starting a BladeOrchard match preserves FRONT camera
        bladeVm.startNewMatch(skipCalibration = true)
        waitUntil {
            bladeVm.uiState.value.cameraLens == CameraLensOption.FRONT &&
                bladeVm.uiState.value.isFrontCamera
        }
        bladeVm.stopMatchLoop()

        // Flipping from CourtViewModel (even without collecting courtVm.settings) atomically flips FRONT -> BACK
        courtVm.flipCameraLens()
        waitUntil {
            settingsRepo.settingsFlow.first().cameraLens == CameraLensOption.BACK &&
                bladeVm.uiState.value.cameraLens == CameraLensOption.BACK &&
                !bladeVm.uiState.value.isFrontCamera &&
                airSlashVm.uiState.value.cameraLens == CameraLensOption.BACK
        }

        // Flipping from BladeOrchardViewModel persists BACK -> FRONT globally
        bladeVm.flipCameraLens()
        waitUntil {
            settingsRepo.settingsFlow.first().cameraLens == CameraLensOption.FRONT &&
                bladeVm.uiState.value.cameraLens == CameraLensOption.FRONT &&
                bladeVm.uiState.value.isFrontCamera &&
                airSlashVm.uiState.value.cameraLens == CameraLensOption.FRONT
        }

        // Flipping from AirSlashViewModel persists FRONT -> BACK globally
        airSlashVm.flipCameraLens()
        waitUntil {
            settingsRepo.settingsFlow.first().cameraLens == CameraLensOption.BACK &&
                bladeVm.uiState.value.cameraLens == CameraLensOption.BACK &&
                !bladeVm.uiState.value.isFrontCamera &&
                airSlashVm.uiState.value.cameraLens == CameraLensOption.BACK
        }

        assertTrue(settingsRepo.settingsFlow.first().mirrorTracking)
    }
}
