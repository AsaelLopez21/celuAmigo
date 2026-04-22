package com.example.celuamigo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary           = BluePrimary,
    onPrimary         = OnPrimary,
    primaryContainer  = BluePrimary.copy(alpha = 0.1f),
    onPrimaryContainer = BluePrimary,
    secondary         = GreenSecondary,
    onSecondary       = OnSecondary,
    tertiary          = StatusWarning,
    onTertiary        = OnPrimary,
    tertiaryContainer = StatusWarning.copy(alpha = 0.1f),
    onTertiaryContainer = StatusWarning,
    background        = BackgroundLight,
    surface           = SurfaceLight,
    onBackground      = TextPrimary,
    onSurface         = TextPrimary,
    surfaceVariant    = Color(0xFFE5E7EB),
    onSurfaceVariant  = TextSecondary,
    error             = StatusError,
    outline           = Color(0xFFE5E7EB)
)

private val DarkColorScheme = darkColorScheme(
    primary           = BluePrimary,
    onPrimary         = OnPrimary,
    primaryContainer  = BluePrimary.copy(alpha = 0.2f),
    onPrimaryContainer = BluePrimary,
    secondary         = GreenSecondary,
    onSecondary       = OnSecondary,
    tertiary          = StatusWarning,
    onTertiary        = OnPrimary,
    tertiaryContainer = StatusWarning.copy(alpha = 0.2f),
    onTertiaryContainer = StatusWarning,
    background        = BackgroundDark,
    surface           = SurfaceDark,
    onBackground      = SurfaceLight,
    onSurface         = SurfaceLight,
    surfaceVariant    = Color(0xFF374151),
    onSurfaceVariant  = TextSecondary,
    error             = StatusError,
    outline           = Color(0xFF4B5563)
)

@Composable
fun CeluamigoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        content     = content
    )
}
