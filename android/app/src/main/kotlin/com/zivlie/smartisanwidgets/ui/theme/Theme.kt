package com.zivlie.smartisanwidgets.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SmartisanLightColorScheme = lightColorScheme(
    primary = SmBlueBottom,
    onPrimary = Color.White,
    primaryContainer = SmWellTop,
    onPrimaryContainer = SmTextPrimary,
    secondary = SmGraphite,
    onSecondary = Color.White,
    tertiary = SmRedAccent,
    onTertiary = Color.White,
    background = SmCanvas,
    onBackground = SmTextPrimary,
    surface = SmCardTop,
    onSurface = SmTextPrimary,
    surfaceVariant = SmWellTop,
    onSurfaceVariant = SmTextSecondary,
    outline = SmHairlineStrong,
    outlineVariant = SmHairline,
)

@Composable
fun SmartisanWidgetsTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SmartisanLightColorScheme,
        typography = Typography,
        content = content,
    )
}
