package com.glinet.configurator.presentation.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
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

/**
 * Light color scheme for the Material3 theme
 */
private val LightColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = TextInverse,
    primaryContainer = PrimaryLight,
    onPrimaryContainer = TextPrimary,
    secondary = Secondary,
    onSecondary = TextInverse,
    secondaryContainer = SecondaryLight,
    onSecondaryContainer = TextPrimary,
    tertiary = Tertiary,
    onTertiary = TextInverse,
    tertiaryContainer = TertiaryLight,
    onTertiaryContainer = TextPrimary,
    error = Error,
    onError = TextInverse,
    errorContainer = ErrorLight,
    onErrorContainer = ErrorDark,
    background = Background,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
    surfaceVariant = Neutral200,
    onSurfaceVariant = TextSecondary,
    outline = Neutral400,
    outlineVariant = Neutral300,
    scrim = Color(0x00000000)
)

/**
 * Dark color scheme for the Material3 theme
 */
private val DarkColorScheme = darkColorScheme(
    primary = PrimaryLight,
    onPrimary = TextPrimary,
    primaryContainer = PrimaryDark,
    onPrimaryContainer = TextInverse,
    secondary = SecondaryLight,
    onSecondary = TextPrimary,
    secondaryContainer = SecondaryDark,
    onSecondaryContainer = TextInverse,
    tertiary = TertiaryLight,
    onTertiary = TextPrimary,
    tertiaryContainer = TertiaryDark,
    onTertiaryContainer = TextInverse,
    error = ErrorLight,
    onError = ErrorDark,
    errorContainer = ErrorDark,
    onErrorContainer = ErrorLight,
    background = BackgroundDark,
    onBackground = TextInverse,
    surface = SurfaceDark,
    onSurface = TextInverse,
    surfaceVariant = Neutral800,
    onSurfaceVariant = TextSecondary,
    outline = Neutral600,
    outlineVariant = Neutral700,
    scrim = Color(0xFF000000)
)

/**
 * Material3 theme for the GL.iNet Mudi Configurator application
 *
 * Supports both light and dark themes with dynamic colors on Android 12+
 *
 * @param darkTheme Whether to use the dark theme
 * @param dynamicColor Whether to use dynamic colors (Android 12+)
 * @param content The composable content to apply the theme to
 */
@Composable
fun MudiConfiguratorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view)?.isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MudiTypography,
        content = content
    )
}

/**
 * Typography styles for the Material3 theme
 */
val MudiTypography = androidx.compose.material3.Typography()
