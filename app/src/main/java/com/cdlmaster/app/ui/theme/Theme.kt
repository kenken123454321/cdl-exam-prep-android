package com.cdlmaster.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.cdlmaster.app.data.model.ThemePreference

val CdlLightColorScheme = lightColorScheme(
    primary = CloudBlue,
    onPrimary = Color.White,
    primaryContainer = CloudBlueContainerLight,
    onPrimaryContainer = CloudBlueOnContainerLight,
    secondary = CloudTeal,
    onSecondary = Color.White,
    secondaryContainer = CloudTealContainerLight,
    onSecondaryContainer = CloudTealOnContainerLight,
    tertiary = CloudPurple,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = CloudRed,
    onError = Color.White
)

val CdlDarkColorScheme = darkColorScheme(
    primary = CloudBlueNight,
    onPrimary = CloudBlueOnPrimaryNight,
    primaryContainer = CloudBlueContainerNight,
    onPrimaryContainer = CloudBlueOnContainerNight,
    secondary = CloudTealNight,
    onSecondary = Color(0xFF003730),
    secondaryContainer = CloudTealContainerNight,
    onSecondaryContainer = CloudTealOnContainerNight,
    tertiary = Color(0xFFD7AEFB),
    onTertiary = Color(0xFF3E0059),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF0C0F14),
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = CloudRedNight,
    onError = Color(0xFF5F1412)
)

@Composable
fun shouldUseDarkTheme(themePreference: ThemePreference): Boolean = when (themePreference) {
    ThemePreference.SYSTEM -> isSystemInDarkTheme()
    ThemePreference.LIGHT -> false
    ThemePreference.DARK -> true
}

@Composable
fun CdlTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) CdlDarkColorScheme else CdlLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CdlTypography,
        content = content
    )
}
