package com.jamiewamz.pa.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import com.jamiewamz.pa.core.settings.ThemeMode

private val PaDarkColors = darkColorScheme(
    primary = Color(0xFF78D8C6),
    onPrimary = Color(0xFF00382F),
    secondary = Color(0xFF9CCAFF),
    tertiary = Color(0xFFE9B3FF),
    background = Color(0xFF0B1220),
    surface = Color(0xFF111A2A),
    surfaceVariant = Color(0xFF1A2638),
    error = Color(0xFFFFB4AB),
)

private val PaLightColors = lightColorScheme(
    primary = Color(0xFF006B5D),
    onPrimary = Color.White,
    secondary = Color(0xFF35618C),
    tertiary = Color(0xFF77558D),
    background = Color(0xFFF7F9FC),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE7EDF4),
    error = Color(0xFFBA1A1A),
)

@Composable
fun PaTheme(
    mode: ThemeMode,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dark ->
            dynamicDarkColorScheme(context)
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            dynamicLightColorScheme(context)
        dark -> PaDarkColors
        else -> PaLightColors
    }

    (context as? Activity)?.window?.let { window ->
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = !dark
    }
    MaterialTheme(colorScheme = colors, content = content)
}

