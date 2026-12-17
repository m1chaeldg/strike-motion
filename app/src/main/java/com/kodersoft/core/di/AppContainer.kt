package com.kodersoft.core.di

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.kodersoft.core.data.BowlingDatabase
import com.kodersoft.core.data.ScoreRepository
import com.kodersoft.core.data.SettingsRepository
import com.kodersoft.games.bowling.StrikeMotionViewModel

/**
 * Lightweight manual dependency injection container for app-scoped repositories and ViewModel factories.
 */
class AppContainer(val application: Application) {

    val database: BowlingDatabase by lazy {
        BowlingDatabase.getInstance(application)
    }

    val scoreRepository: ScoreRepository by lazy {
        ScoreRepository(database.bowlingDao())
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(application)
    }

    val strikeMotionViewModelFactory: ViewModelProvider.Factory by lazy {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(StrikeMotionViewModel::class.java)) {
                    return StrikeMotionViewModel(
                        application = application,
                        settingsRepository = settingsRepository,
                        scoreRepository = scoreRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
