package com.jamiewamz.pa.core.settings

data class AppSettings(
    val biometricEnabled: Boolean = true,
    val lockTimeoutMillis: Long = 0L,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dailyBriefingEnabled: Boolean = true,
    val dailyBriefingHour: Int = 7,
)

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

