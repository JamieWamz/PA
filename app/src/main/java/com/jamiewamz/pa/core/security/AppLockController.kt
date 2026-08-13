package com.jamiewamz.pa.core.security

import android.os.SystemClock
import com.jamiewamz.pa.core.settings.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppLockController(
    private val elapsedRealtime: () -> Long = SystemClock::elapsedRealtime,
) {
    private val _isLocked = MutableStateFlow(true)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()
    private var backgroundedAt: Long? = null

    fun onForeground(settings: AppSettings) {
        if (!settings.biometricEnabled) {
            _isLocked.value = false
            backgroundedAt = null
            return
        }
        val elapsedInBackground = backgroundedAt?.let { elapsedRealtime() - it }
        if (elapsedInBackground != null && elapsedInBackground >= settings.lockTimeoutMillis) {
            _isLocked.value = true
        }
        backgroundedAt = null
    }

    fun onBackground(settings: AppSettings) {
        backgroundedAt = elapsedRealtime()
        if (settings.biometricEnabled && settings.lockTimeoutMillis == 0L) {
            _isLocked.value = true
        }
    }

    fun unlock() {
        _isLocked.value = false
        backgroundedAt = null
    }

    fun lock() {
        _isLocked.value = true
    }
}

