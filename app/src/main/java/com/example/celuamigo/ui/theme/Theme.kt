package com.example.celuamigo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary           = BluePrimary,
    onPrimary         = OnPrimary,
    secondary         = GreenSecondary,
    onSecondary       = OnSecondary,
    background        = BackgroundLight,
    surface           = SurfaceLight,
    onBackground      = TextPrimary,
    onSurface         = TextPrimary,
    onSurfaceVariant  = TextSecondary,
    error             = StatusError,
)

private val DarkColorScheme = darkColorScheme(
    primary           = BluePrimary,
    onPrimary         = OnPrimary,
    secondary         = GreenSecondary,
    onSecondary       = OnSecondary,
    background        = BackgroundDark,
    surface           = SurfaceDark,
    onBackground      = SurfaceLight,
    onSurface         = SurfaceLight,
    onSurfaceVariant  = TextSecondary,
    error             = StatusError,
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