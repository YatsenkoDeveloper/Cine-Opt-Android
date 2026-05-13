package com.cineopt.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary          = Color(0xFFBB86FC),
    onPrimary        = Color(0xFF000000),
    primaryContainer = Color(0xFF3700B3),
    secondary        = Color(0xFF03DAC6),
    background       = Color(0xFF121212),
    surface          = Color(0xFF1E1E1E),
    onBackground     = Color(0xFFFFFFFF),
    onSurface        = Color(0xFFFFFFFF)
)

private val LightColorScheme = lightColorScheme(
    primary          = Color(0xFF6200EE),
    onPrimary        = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEDE7F6),
    secondary        = Color(0xFF018786),
    background       = Color(0xFFFAFAFA),
    surface          = Color(0xFFFFFFFF),
    onBackground     = Color(0xFF000000),
    onSurface        = Color(0xFF000000)
)

@Composable
fun CineOptTheme(
    darkTheme             : Boolean = isSystemInDarkTheme(),
    dynamicColor          : Boolean = true,
    content               : @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context)
            else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else      -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography  = Typography(),
        content     = content
    )
}
