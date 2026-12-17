package com.kodersoft

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.kodersoft.core.auth.AuthScreen
import com.kodersoft.core.auth.authStateFlow
import com.kodersoft.core.data.BowlingDatabase
import com.kodersoft.core.data.CloudSyncRepository
import com.kodersoft.core.data.CloudSyncViewModel
import com.kodersoft.core.data.CrashReporter
import com.kodersoft.core.data.ScoreRepository
import com.kodersoft.core.data.SettingsRepository
import com.kodersoft.core.model.ScreenOrientationOption
import com.kodersoft.core.model.ThemeMode
import com.kodersoft.core.ui.theme.StrikeMotionTheme
import com.kodersoft.games.bowling.StrikeMotionViewModel

@Composable
fun StrikeMotionAuthGate(
    onApplyOrientation: (ScreenOrientationOption) -> Unit,
    auth: FirebaseAuth? = null
) {
    val context = LocalContext.current
    val firebaseAuth = remember(context, auth) {
        auth ?: runCatching {
            if (FirebaseApp.getApps(context).isNotEmpty()) Firebase.auth else null
        }.getOrNull()
    }

    if (firebaseAuth == null) {
        StrikeMotionSession(
            uid = OFFLINE_LOCAL_USER_ID,
            displayName = null,
            cloudViewModel = null,
            onApplyOrientation = onApplyOrientation
        )
        return
    }

    var useOfflineMode by rememberSaveable { mutableStateOf(false) }
    val currentUser by firebaseAuth.authStateFlow().collectAsStateWithLifecycle(initialValue = firebaseAuth.currentUser)
    val user = currentUser

    if (user == null && !useOfflineMode) {
        StrikeMotionTheme(darkTheme = isSystemInDarkTheme()) {
            AuthScreen(
                onAuthSuccess = {
                    // AuthStateListener updates currentUser reactively
                },
                onContinueOffline = {
                    useOfflineMode = true
                }
            )
        }
    } else if (user == null) {
        StrikeMotionSession(
            uid = OFFLINE_LOCAL_USER_ID,
            displayName = null,
            cloudViewModel = null,
            onApplyOrientation = onApplyOrientation,
            onExitOfflineToSignIn = { useOfflineMode = false }
        )
    } else {
        val uid = user.uid
        key(uid) {
            val cloudViewModel: CloudSyncViewModel = viewModel(
                key = "cloud_$uid",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        CloudSyncViewModel(
                            cloudRepository = CloudSyncRepository(db),
                            scoreRepository = ScoreRepository(BowlingDatabase.getInstance(app).bowlingDao()),
                            settingsRepository = SettingsRepository(app),
                            currentUserId = uid,
                            initialDisplayName = user.displayName.orEmpty().ifBlank { "Bowler" },
                            initialEmail = user.email.orEmpty()
                        )
                    }
                }
            )

            StrikeMotionSession(
                uid = uid,
                displayName = user.displayName,
                cloudViewModel = cloudViewModel,
                onApplyOrientation = onApplyOrientation
            )
        }
    }
}

@Composable
private fun StrikeMotionSession(
    uid: String,
    displayName: String?,
    cloudViewModel: CloudSyncViewModel?,
    onApplyOrientation: (ScreenOrientationOption) -> Unit,
    onExitOfflineToSignIn: (() -> Unit)? = null
) {
    key(uid) {
        val gameViewModel: StrikeMotionViewModel = viewModel(
            key = "game_$uid",
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY]) {
                        "APPLICATION_KEY missing from CreationExtras"
                    }
                    StrikeMotionViewModel(app)
                }
            }
        )

        LaunchedEffect(uid, displayName) {
            CrashReporter.setUserId(uid)
            CrashReporter.setCustomKey(
                "auth_mode",
                if (uid == OFFLINE_LOCAL_USER_ID) "offline" else "signed_in"
            )
            displayName?.takeIf { it.isNotBlank() }?.let { name ->
                gameViewModel.seedDefaultPlayerName(name)
            }
        }

        StrikeMotionRoot(
            onApplyOrientation = onApplyOrientation,
            viewModel = gameViewModel,
            cloudViewModel = cloudViewModel,
            currentUserId = uid,
            displayName = displayName,
            onExitOfflineToSignIn = onExitOfflineToSignIn
        )
    }
}

@Composable
fun StrikeMotionRoot(
    onApplyOrientation: (ScreenOrientationOption) -> Unit,
    viewModel: StrikeMotionViewModel,
    cloudViewModel: CloudSyncViewModel?,
    currentUserId: String,
    displayName: String? = null,
    onExitOfflineToSignIn: (() -> Unit)? = null
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val useDarkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    StrikeMotionTheme(darkTheme = useDarkTheme) {
        StrikeMotionApp(
            onApplyOrientation = onApplyOrientation,
            viewModel = viewModel,
            cloudViewModel = cloudViewModel,
            currentUserId = currentUserId,
            displayName = displayName,
            onExitOfflineToSignIn = onExitOfflineToSignIn
        )
    }
}
