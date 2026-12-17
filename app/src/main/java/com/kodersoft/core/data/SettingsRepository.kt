package com.kodersoft.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kodersoft.games.registry.DashboardBackgroundTheme
import com.kodersoft.games.registry.DashboardLayoutMode
import com.kodersoft.games.registry.DashboardPreferences
import com.kodersoft.games.registry.DashboardSortMode
import com.kodersoft.games.registry.GameId
import com.kodersoft.core.model.AppSettings
import com.kodersoft.core.model.BodyCalibration
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.CameraLensOption
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.ScreenOrientationOption
import com.kodersoft.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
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
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val AMBIENCE_ENABLED = booleanPreferencesKey("ambience_enabled")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val VOICE_VOLUME = floatPreferencesKey("voice_volume")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val VOICE_ANNOUNCER_ENABLED = booleanPreferencesKey("voice_announcer_enabled")
        val PIN_DECK_RADAR_ENABLED = booleanPreferencesKey("pin_deck_radar_enabled")
        val EXTERNAL_TV_MODE_ENABLED = booleanPreferencesKey("external_tv_mode_enabled")
        val LAST_PLAYER_COUNT = intPreferencesKey("last_player_count")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TUTORIAL_COMPLETED = booleanPreferencesKey("tutorial_completed")
        val SELECTED_LANE_THEME = stringPreferencesKey("selected_lane_theme")
        val SELECTED_PIN_THEME = stringPreferencesKey("selected_pin_theme")

        val CAL_IS_CALIBRATED = booleanPreferencesKey("cal_is_calibrated")
        val CAL_BODY_HEIGHT = floatPreferencesKey("cal_body_height")
        val CAL_SHOULDER_WIDTH = floatPreferencesKey("cal_shoulder_width")
        val CAL_STANDING_HIP_Y = floatPreferencesKey("cal_standing_hip_y")
        val CAL_DOMINANT_HAND = stringPreferencesKey("cal_dominant_hand")
        val CAL_FULL_BODY = booleanPreferencesKey("cal_full_body")
        val CAL_SHOULDER_TO_TORSO = floatPreferencesKey("cal_shoulder_to_torso")
        val CAL_HIP_TO_SHOULDER = floatPreferencesKey("cal_hip_to_shoulder")
        val CAL_ARM_TO_TORSO = floatPreferencesKey("cal_arm_to_torso")
        val CAL_TORSO_TO_LEG = floatPreferencesKey("cal_torso_to_leg")
        val CAL_HEAD_TO_SHOULDER = floatPreferencesKey("cal_head_to_shoulder")
        val CAL_TORSO_RGB = intPreferencesKey("cal_torso_rgb")
        val CAL_HAS_COLOR = booleanPreferencesKey("cal_has_color")
        val CAL_MEMORIZED_AT = longPreferencesKey("cal_memorized_at")

        val LOADOUT_HAT = stringPreferencesKey("loadout_hat")
        val LOADOUT_COSTUME = stringPreferencesKey("loadout_costume")
        val LOADOUT_EYEWEAR = stringPreferencesKey("loadout_eyewear")
        val LOADOUT_TITLE = stringPreferencesKey("loadout_title")
        val LOADOUT_SKIN_TONE = intPreferencesKey("loadout_skin_tone")
        val LOADOUT_HAIR_COLOR = intPreferencesKey("loadout_hair_color")

        val DASHBOARD_LAYOUT_MODE = stringPreferencesKey("dashboard_layout_mode")
        val DASHBOARD_SORT_MODE = stringPreferencesKey("dashboard_sort_mode")
        val DASHBOARD_GROUP_BY_CATEGORY = booleanPreferencesKey("dashboard_group_by_category")
        val DASHBOARD_BG_THEME = stringPreferencesKey("dashboard_bg_theme")
        val DASHBOARD_MOTION_NAV = booleanPreferencesKey("dashboard_motion_nav")
        val PADDLE_SMASH_HIGHEST_STAGE = intPreferencesKey("paddle_smash_highest_stage")
        fun bladeOrchardBestScoreKey(modeName: String) = intPreferencesKey("blade_orchard_best_${modeName.lowercase()}")
        fun gameBestScoreKey(gameId: GameId, modeName: String) = intPreferencesKey("${gameId.storageKey}_best_${modeName.lowercase()}")

        fun gameLaunchCountKey(id: GameId) = intPreferencesKey("game_launch_count_${id.storageKey}")
        fun gameLastLaunchKey(id: GameId) = longPreferencesKey("game_last_launch_${id.storageKey}")
        val LAST_CLOUD_RESTORED_UID = stringPreferencesKey("last_cloud_restored_uid")
        fun cloudBestScoreKey(uid: String) = intPreferencesKey("cloud_best_score_$uid")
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
            fullBodyCaptured = prefs[Keys.CAL_FULL_BODY] ?: false,
            shoulderToTorsoRatio = prefs[Keys.CAL_SHOULDER_TO_TORSO] ?: 0f,
            hipToShoulderRatio = prefs[Keys.CAL_HIP_TO_SHOULDER] ?: 0f,
            armToTorsoRatio = prefs[Keys.CAL_ARM_TO_TORSO] ?: 0f,
            torsoToLegRatio = prefs[Keys.CAL_TORSO_TO_LEG] ?: 0f,
            headToShoulderRatio = prefs[Keys.CAL_HEAD_TO_SHOULDER] ?: 0f,
            torsoColorRgb = prefs[Keys.CAL_TORSO_RGB] ?: 0,
            hasColorSignature = prefs[Keys.CAL_HAS_COLOR] ?: false,
            memorizedAtMs = prefs[Keys.CAL_MEMORIZED_AT] ?: 0L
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
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            ambienceEnabled = prefs[Keys.AMBIENCE_ENABLED] ?: true,
            musicVolume = (prefs[Keys.MUSIC_VOLUME] ?: 0.65f).coerceIn(0f, 1f),
            sfxVolume = (prefs[Keys.SFX_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            voiceVolume = (prefs[Keys.VOICE_VOLUME] ?: 0.90f).coerceIn(0f, 1f),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            voiceAnnouncerEnabled = prefs[Keys.VOICE_ANNOUNCER_ENABLED] ?: true,
            pinDeckRadarEnabled = prefs[Keys.PIN_DECK_RADAR_ENABLED] ?: true,
            externalTvModeEnabled = prefs[Keys.EXTERNAL_TV_MODE_ENABLED] ?: true,
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: ThemeMode.SYSTEM,
            tutorialCompleted = prefs[Keys.TUTORIAL_COMPLETED] ?: false,
            selectedLaneTheme = prefs[Keys.SELECTED_LANE_THEME]?.let { name ->
                com.kodersoft.core.model.LaneTheme.entries.firstOrNull { it.name == name }
            } ?: com.kodersoft.core.model.LaneTheme.SUNLIT_MAPLE,
            selectedPinSetTheme = prefs[Keys.SELECTED_PIN_THEME]?.let { name ->
                com.kodersoft.core.model.PinSetTheme.entries.firstOrNull { it.name == name }
            } ?: com.kodersoft.core.model.PinSetTheme.CLASSIC_RED,
            calibration = calibration
        )
    }

    val lastPlayerCountFlow: Flow<Int> = context.settingsDataStore.data.map { prefs ->
        (prefs[Keys.LAST_PLAYER_COUNT] ?: 2).coerceIn(1, 6)
    }

    val bowlerLoadoutFlow: Flow<BowlerLoadout> = context.settingsDataStore.data.map { prefs ->
        BowlerLoadout(
            hatId = prefs[Keys.LOADOUT_HAT] ?: "hat_none",
            costumeId = prefs[Keys.LOADOUT_COSTUME] ?: "costume_classic_polo",
            eyewearId = prefs[Keys.LOADOUT_EYEWEAR] ?: "eye_none",
            titleId = prefs[Keys.LOADOUT_TITLE] ?: "title_rookie",
            skinToneIndex = (prefs[Keys.LOADOUT_SKIN_TONE] ?: 1).coerceIn(0, 4),
            hairColorIndex = (prefs[Keys.LOADOUT_HAIR_COLOR] ?: 0).coerceIn(0, 5)
        )
    }

    val dashboardPreferencesFlow: Flow<DashboardPreferences> = context.settingsDataStore.data.map { prefs ->
        val counts = GameId.entries.associateWith { id ->
            (prefs[Keys.gameLaunchCountKey(id)] ?: 0).coerceAtLeast(0)
        }
        val lastMs = GameId.entries.associateWith { id ->
            (prefs[Keys.gameLastLaunchKey(id)] ?: 0L).coerceAtLeast(0L)
        }
        DashboardPreferences(
            layoutMode = prefs[Keys.DASHBOARD_LAYOUT_MODE]?.let { name ->
                DashboardLayoutMode.entries.firstOrNull { it.name == name }
            } ?: DashboardLayoutMode.TILE,
            sortMode = prefs[Keys.DASHBOARD_SORT_MODE]?.let { name ->
                DashboardSortMode.entries.firstOrNull { it.name == name }
            } ?: DashboardSortMode.MOST_PLAYED,
            groupByCategory = prefs[Keys.DASHBOARD_GROUP_BY_CATEGORY] ?: false,
            backgroundTheme = prefs[Keys.DASHBOARD_BG_THEME]?.let { name ->
                DashboardBackgroundTheme.entries.firstOrNull { it.name == name }
            } ?: DashboardBackgroundTheme.ARCADE_LOUNGE,
            motionNavEnabled = prefs[Keys.DASHBOARD_MOTION_NAV] ?: false,
            launchCounts = counts,
            lastLaunchMs = lastMs
        )
    }

    suspend fun setCameraLens(lens: CameraLensOption) {
        context.settingsDataStore.edit { it[Keys.CAMERA_LENS] = lens.name }
    }

    suspend fun flipCameraLens(): CameraLensOption {
        var nextLens = CameraLensOption.BACK
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.CAMERA_LENS]?.let { name ->
                CameraLensOption.entries.firstOrNull { it.name == name }
            } ?: CameraLensOption.BACK
            nextLens = if (current == CameraLensOption.BACK) {
                CameraLensOption.FRONT
            } else {
                CameraLensOption.BACK
            }
            prefs[Keys.CAMERA_LENS] = nextLens.name
        }
        return nextLens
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

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun setAmbienceEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AMBIENCE_ENABLED] = enabled }
    }

    suspend fun setMusicVolume(volume: Float) {
        context.settingsDataStore.edit { it[Keys.MUSIC_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setSfxVolume(volume: Float) {
        context.settingsDataStore.edit { it[Keys.SFX_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setVoiceVolume(volume: Float) {
        context.settingsDataStore.edit { it[Keys.VOICE_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setVoiceAnnouncerEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.VOICE_ANNOUNCER_ENABLED] = enabled }
    }

    suspend fun setPinDeckRadarEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.PIN_DECK_RADAR_ENABLED] = enabled }
    }

    suspend fun setExternalTvModeEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.EXTERNAL_TV_MODE_ENABLED] = enabled }
    }

    suspend fun setLastPlayerCount(count: Int) {
        context.settingsDataStore.edit { it[Keys.LAST_PLAYER_COUNT] = count.coerceIn(1, 6) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setTutorialCompleted(completed: Boolean) {
        context.settingsDataStore.edit { it[Keys.TUTORIAL_COMPLETED] = completed }
    }

    suspend fun setSelectedLaneTheme(theme: com.kodersoft.core.model.LaneTheme) {
        context.settingsDataStore.edit { it[Keys.SELECTED_LANE_THEME] = theme.name }
    }

    suspend fun setSelectedPinSetTheme(theme: com.kodersoft.core.model.PinSetTheme) {
        context.settingsDataStore.edit { it[Keys.SELECTED_PIN_THEME] = theme.name }
    }

    suspend fun saveBowlerLoadout(loadout: BowlerLoadout) {
        context.settingsDataStore.edit {
            it[Keys.LOADOUT_HAT] = loadout.hatId
            it[Keys.LOADOUT_COSTUME] = loadout.costumeId
            it[Keys.LOADOUT_EYEWEAR] = loadout.eyewearId
            it[Keys.LOADOUT_TITLE] = loadout.titleId
            it[Keys.LOADOUT_SKIN_TONE] = loadout.skinToneIndex
            it[Keys.LOADOUT_HAIR_COLOR] = loadout.hairColorIndex
        }
    }

    suspend fun saveCalibration(calibration: BodyCalibration) {
        context.settingsDataStore.edit {
            it[Keys.CAL_IS_CALIBRATED] = calibration.isCalibrated
            it[Keys.CAL_BODY_HEIGHT] = calibration.bodyHeightNorm
            it[Keys.CAL_SHOULDER_WIDTH] = calibration.shoulderWidthNorm
            it[Keys.CAL_STANDING_HIP_Y] = calibration.standingHipYNorm
            it[Keys.CAL_DOMINANT_HAND] = calibration.dominantHand.name
            it[Keys.CAL_FULL_BODY] = calibration.fullBodyCaptured
            it[Keys.CAL_SHOULDER_TO_TORSO] = calibration.shoulderToTorsoRatio
            it[Keys.CAL_HIP_TO_SHOULDER] = calibration.hipToShoulderRatio
            it[Keys.CAL_ARM_TO_TORSO] = calibration.armToTorsoRatio
            it[Keys.CAL_TORSO_TO_LEG] = calibration.torsoToLegRatio
            it[Keys.CAL_HEAD_TO_SHOULDER] = calibration.headToShoulderRatio
            it[Keys.CAL_TORSO_RGB] = calibration.torsoColorRgb
            it[Keys.CAL_HAS_COLOR] = calibration.hasColorSignature
            it[Keys.CAL_MEMORIZED_AT] = calibration.memorizedAtMs
        }
    }

    suspend fun clearCalibration() {
        saveCalibration(BodyCalibration())
    }

    suspend fun setDashboardLayoutMode(mode: DashboardLayoutMode) {
        context.settingsDataStore.edit { it[Keys.DASHBOARD_LAYOUT_MODE] = mode.name }
    }

    suspend fun setDashboardSortMode(mode: DashboardSortMode) {
        context.settingsDataStore.edit { it[Keys.DASHBOARD_SORT_MODE] = mode.name }
    }

    suspend fun setDashboardGroupByCategory(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DASHBOARD_GROUP_BY_CATEGORY] = enabled }
    }

    suspend fun setDashboardBackgroundTheme(theme: DashboardBackgroundTheme) {
        context.settingsDataStore.edit { it[Keys.DASHBOARD_BG_THEME] = theme.name }
    }

    suspend fun setDashboardMotionNavEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DASHBOARD_MOTION_NAV] = enabled }
    }

    suspend fun recordGameLaunch(gameId: GameId, timestampMs: Long = System.currentTimeMillis()) {
        context.settingsDataStore.edit { prefs ->
            val countKey = Keys.gameLaunchCountKey(gameId)
            val tsKey = Keys.gameLastLaunchKey(gameId)
            prefs[countKey] = (prefs[countKey] ?: 0) + 1
            prefs[tsKey] = timestampMs
        }
    }

    val paddleSmashHighestStageFlow: Flow<Int> = context.settingsDataStore.data.map { prefs ->
        (prefs[Keys.PADDLE_SMASH_HIGHEST_STAGE] ?: 1).coerceIn(1, 30)
    }

    suspend fun unlockPaddleSmashStage(stage: Int) {
        val clamped = stage.coerceIn(1, 30)
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.PADDLE_SMASH_HIGHEST_STAGE] ?: 1
            if (clamped > current) {
                prefs[Keys.PADDLE_SMASH_HIGHEST_STAGE] = clamped
            }
        }
    }

    suspend fun getBladeOrchardBestScore(modeName: String): Int {
        val prefs = context.settingsDataStore.data.first()
        return prefs[Keys.bladeOrchardBestScoreKey(modeName)] ?: 0
    }

    suspend fun updateBladeOrchardBestScore(modeName: String, score: Int) {
        val key = Keys.bladeOrchardBestScoreKey(modeName)
        context.settingsDataStore.edit { prefs ->
            val current = prefs[key] ?: 0
            if (score > current) {
                prefs[key] = score
            }
        }
    }

    suspend fun getGameBestScore(gameId: GameId, modeName: String): Int {
        val prefs = context.settingsDataStore.data.first()
        return prefs[Keys.gameBestScoreKey(gameId, modeName)] ?: 0
    }

    suspend fun updateGameBestScore(gameId: GameId, modeName: String, score: Int) {
        val key = Keys.gameBestScoreKey(gameId, modeName)
        context.settingsDataStore.edit { prefs ->
            val current = prefs[key] ?: 0
            if (score > current) {
                prefs[key] = score
            }
        }
    }

    suspend fun getLastCloudRestoredUid(): String? =
        context.settingsDataStore.data.first()[Keys.LAST_CLOUD_RESTORED_UID]

    suspend fun setLastCloudRestoredUid(uid: String) {
        context.settingsDataStore.edit { it[Keys.LAST_CLOUD_RESTORED_UID] = uid }
    }

    suspend fun getCloudBestScore(uid: String): Int =
        (context.settingsDataStore.data.first()[Keys.cloudBestScoreKey(uid)] ?: 0).coerceIn(0, 450)

    suspend fun updateCloudBestScore(uid: String, score: Int) {
        val clamped = score.coerceIn(0, 450)
        val key = Keys.cloudBestScoreKey(uid)
        context.settingsDataStore.edit { prefs ->
            val current = prefs[key] ?: 0
            if (clamped > current) {
                prefs[key] = clamped
            }
        }
    }
}
