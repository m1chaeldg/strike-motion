package com.kodersoft.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kodersoft.model.AppSettings
import com.kodersoft.model.CameraLensOption
import com.kodersoft.model.ScreenOrientationOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "strike_motion_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val CAMERA_LENS = stringPreferencesKey("camera_lens")
        val MIRROR_TRACKING = booleanPreferencesKey("mirror_tracking")
        val SCREEN_ORIENTATION = stringPreferencesKey("screen_orientation")
        val HANDS_FREE_MODE = booleanPreferencesKey("hands_free_mode")
        val SWING_SENSITIVITY = floatPreferencesKey("swing_sensitivity")
        val SPIN_SENSITIVITY = floatPreferencesKey("spin_sensitivity")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            cameraLens = prefs[Keys.CAMERA_LENS]?.let { name ->
                CameraLensOption.entries.firstOrNull { it.name == name }
            } ?: CameraLensOption.BACK,
            mirrorTracking = prefs[Keys.MIRROR_TRACKING] ?: true,
            screenOrientation = prefs[Keys.SCREEN_ORIENTATION]?.let { name ->
                ScreenOrientationOption.entries.firstOrNull { it.name == name }
            } ?: ScreenOrientationOption.AUTO,
            handsFreeMode = prefs[Keys.HANDS_FREE_MODE] ?: true,
            swingSensitivity = prefs[Keys.SWING_SENSITIVITY] ?: 1.0f,
            spinSensitivity = prefs[Keys.SPIN_SENSITIVITY] ?: 1.0f,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true
        )
    }

    suspend fun setCameraLens(lens: CameraLensOption) {
        context.settingsDataStore.edit { it[Keys.CAMERA_LENS] = lens.name }
    }

    suspend fun setMirrorTracking(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.MIRROR_TRACKING] = enabled }
    }

    suspend fun setScreenOrientation(orientation: ScreenOrientationOption) {
        context.settingsDataStore.edit { it[Keys.SCREEN_ORIENTATION] = orientation.name }
    }

    suspend fun setHandsFreeMode(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HANDS_FREE_MODE] = enabled }
    }

    suspend fun setSwingSensitivity(value: Float) {
        context.settingsDataStore.edit { it[Keys.SWING_SENSITIVITY] = value.coerceIn(0.7f, 1.4f) }
    }

    suspend fun setSpinSensitivity(value: Float) {
        context.settingsDataStore.edit { it[Keys.SPIN_SENSITIVITY] = value.coerceIn(0.6f, 1.5f) }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }
}
