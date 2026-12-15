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
import com.kodersoft.model.BodyCalibration
import com.kodersoft.model.CameraLensOption
import com.kodersoft.model.Handedness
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
        val REQUIRE_READY_POSE = booleanPreferencesKey("require_ready_pose")
        val BACK_CAMERA_COUNTDOWN = booleanPreferencesKey("back_camera_countdown")
        val LUNGE_BOOST_ENABLED = booleanPreferencesKey("lunge_boost_enabled")
        val AUTO_REPLAY_ON_STRIKE = booleanPreferencesKey("auto_replay_on_strike")
        val BUMPER_AUTO_DISABLE_STREAK = booleanPreferencesKey("bumper_auto_disable_streak")
        val BUMPER_AUTO_DISABLE_TENTH = booleanPreferencesKey("bumper_auto_disable_tenth")
        val DEAD_ZONE_RATIO = floatPreferencesKey("dead_zone_ratio")
        val SWING_SENSITIVITY = floatPreferencesKey("swing_sensitivity")
        val SPIN_SENSITIVITY = floatPreferencesKey("spin_sensitivity")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SELECTED_LANE_THEME = stringPreferencesKey("selected_lane_theme")
        val SELECTED_PIN_THEME = stringPreferencesKey("selected_pin_theme")

        val CAL_IS_CALIBRATED = booleanPreferencesKey("cal_is_calibrated")
        val CAL_BODY_HEIGHT = floatPreferencesKey("cal_body_height")
        val CAL_SHOULDER_WIDTH = floatPreferencesKey("cal_shoulder_width")
        val CAL_STANDING_HIP_Y = floatPreferencesKey("cal_standing_hip_y")
        val CAL_DOMINANT_HAND = stringPreferencesKey("cal_dominant_hand")
        val CAL_FULL_BODY = booleanPreferencesKey("cal_full_body")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val calibration = BodyCalibration(
            isCalibrated = prefs[Keys.CAL_IS_CALIBRATED] ?: false,
            bodyHeightNorm = prefs[Keys.CAL_BODY_HEIGHT] ?: 0f,
            shoulderWidthNorm = prefs[Keys.CAL_SHOULDER_WIDTH] ?: 0f,
            standingHipYNorm = prefs[Keys.CAL_STANDING_HIP_Y] ?: 0f,
            dominantHand = prefs[Keys.CAL_DOMINANT_HAND]?.let { name ->
                Handedness.entries.firstOrNull { it.name == name }
            } ?: Handedness.RIGHT,
            fullBodyCaptured = prefs[Keys.CAL_FULL_BODY] ?: false
        )

        AppSettings(
            cameraLens = prefs[Keys.CAMERA_LENS]?.let { name ->
                CameraLensOption.entries.firstOrNull { it.name == name }
            } ?: CameraLensOption.BACK,
            mirrorTracking = prefs[Keys.MIRROR_TRACKING] ?: true,
            screenOrientation = prefs[Keys.SCREEN_ORIENTATION]?.let { name ->
                ScreenOrientationOption.entries.firstOrNull { it.name == name }
            } ?: ScreenOrientationOption.AUTO,
            handsFreeMode = prefs[Keys.HANDS_FREE_MODE] ?: true,
            requireReadyPose = prefs[Keys.REQUIRE_READY_POSE] ?: true,
            backCameraCountdownEnabled = prefs[Keys.BACK_CAMERA_COUNTDOWN] ?: true,
            lungeBoostEnabled = prefs[Keys.LUNGE_BOOST_ENABLED] ?: true,
            autoReplayOnStrike = prefs[Keys.AUTO_REPLAY_ON_STRIKE] ?: true,
            bumperAutoDisableStreak = prefs[Keys.BUMPER_AUTO_DISABLE_STREAK] ?: true,
            bumperAutoDisableTenthFrame = prefs[Keys.BUMPER_AUTO_DISABLE_TENTH] ?: false,
            deadZoneRatio = (prefs[Keys.DEAD_ZONE_RATIO] ?: 0.15f).coerceIn(0f, 0.25f),
            swingSensitivity = prefs[Keys.SWING_SENSITIVITY] ?: 1.0f,
            spinSensitivity = prefs[Keys.SPIN_SENSITIVITY] ?: 1.0f,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            selectedLaneTheme = prefs[Keys.SELECTED_LANE_THEME]?.let { name ->
                com.kodersoft.model.LaneTheme.entries.firstOrNull { it.name == name }
            } ?: com.kodersoft.model.LaneTheme.SUNLIT_MAPLE,
            selectedPinSetTheme = prefs[Keys.SELECTED_PIN_THEME]?.let { name ->
                com.kodersoft.model.PinSetTheme.entries.firstOrNull { it.name == name }
            } ?: com.kodersoft.model.PinSetTheme.CLASSIC_RED,
            calibration = calibration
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

    suspend fun setRequireReadyPose(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.REQUIRE_READY_POSE] = enabled }
    }

    suspend fun setBackCameraCountdownEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BACK_CAMERA_COUNTDOWN] = enabled }
    }

    suspend fun setLungeBoostEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.LUNGE_BOOST_ENABLED] = enabled }
    }

    suspend fun setAutoReplayOnStrike(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_REPLAY_ON_STRIKE] = enabled }
    }

    suspend fun setBumperAutoDisableStreak(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BUMPER_AUTO_DISABLE_STREAK] = enabled }
    }

    suspend fun setBumperAutoDisableTenthFrame(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BUMPER_AUTO_DISABLE_TENTH] = enabled }
    }

    suspend fun setDeadZoneRatio(value: Float) {
        context.settingsDataStore.edit { it[Keys.DEAD_ZONE_RATIO] = value.coerceIn(0f, 0.25f) }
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

    suspend fun setSelectedLaneTheme(theme: com.kodersoft.model.LaneTheme) {
        context.settingsDataStore.edit { it[Keys.SELECTED_LANE_THEME] = theme.name }
    }

    suspend fun setSelectedPinSetTheme(theme: com.kodersoft.model.PinSetTheme) {
        context.settingsDataStore.edit { it[Keys.SELECTED_PIN_THEME] = theme.name }
    }

    suspend fun saveCalibration(calibration: BodyCalibration) {
        context.settingsDataStore.edit {
            it[Keys.CAL_IS_CALIBRATED] = calibration.isCalibrated
            it[Keys.CAL_BODY_HEIGHT] = calibration.bodyHeightNorm
            it[Keys.CAL_SHOULDER_WIDTH] = calibration.shoulderWidthNorm
            it[Keys.CAL_STANDING_HIP_Y] = calibration.standingHipYNorm
            it[Keys.CAL_DOMINANT_HAND] = calibration.dominantHand.name
            it[Keys.CAL_FULL_BODY] = calibration.fullBodyCaptured
        }
    }

    suspend fun clearCalibration() {
        saveCalibration(BodyCalibration())
    }
}
