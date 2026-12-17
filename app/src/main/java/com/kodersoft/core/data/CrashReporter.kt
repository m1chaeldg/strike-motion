package com.kodersoft.core.data

import com.google.firebase.Firebase
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.crashlytics.crashlytics

/**
 * Safe wrapper around [FirebaseCrashlytics] so calls are no-ops in unit tests or environments
 * where FirebaseApp is not initialized.
 */
object CrashReporter {
    private val crashlytics: FirebaseCrashlytics?
        get() = runCatching { Firebase.crashlytics }.getOrNull()

    fun setUserId(userId: String) {
        crashlytics?.setUserId(userId)
    }

    fun setCustomKey(key: String, value: String) {
        crashlytics?.setCustomKey(key, value)
    }

    fun setCustomKey(key: String, value: Boolean) {
        crashlytics?.setCustomKey(key, value)
    }

    fun setCustomKey(key: String, value: Int) {
        crashlytics?.setCustomKey(key, value)
    }

    fun log(message: String) {
        crashlytics?.log(message)
    }

    fun recordException(throwable: Throwable, contextMessage: String? = null) {
        val instance = crashlytics ?: return
        if (!contextMessage.isNullOrBlank()) {
            instance.log(contextMessage)
        }
        instance.recordException(throwable)
    }
}
