package com.stagepass.admin.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val BlueGrey800 = Color(0xFF37474F)
val BlueGrey600 = Color(0xFF546E7A)
val BlueGrey200 = Color(0xFFB0BEC5)
val BlueGreyContainer = Color(0xFFECEFF1)
val AccentTeal = Color(0xFF00897B)
val DangerRed = Color(0xFFE53935)

private val LightColors = lightColorScheme(
    primary = BlueGrey800,
    onPrimary = Color.White,
    primaryContainer = BlueGreyContainer,
    onPrimaryContainer = BlueGrey800,
    secondary = AccentTeal,
    onSecondary = Color.White,
    tertiary = AccentTeal,
    error = DangerRed
)

private val DarkColors = darkColorScheme(
    primary = BlueGrey200,
    onPrimary = BlueGrey800,
    primaryContainer = BlueGrey800,
    secondary = AccentTeal,
    error = DangerRed
)

@Composable
fun AdminTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(colorScheme = colorScheme, content = content)
}
