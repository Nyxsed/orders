package ru.nyxsed.orders.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = DarkPalette.Primary,
    onPrimary = DarkPalette.OnPrimary,
    primaryContainer = DarkPalette.PrimaryContainer,
    onPrimaryContainer = DarkPalette.OnPrimaryContainer,
    secondary = DarkPalette.Secondary,
    onSecondary = DarkPalette.OnSecondary,
    secondaryContainer = DarkPalette.SecondaryContainer,
    onSecondaryContainer = DarkPalette.OnSecondaryContainer,
    tertiary = DarkPalette.Tertiary,
    onTertiary = DarkPalette.OnTertiary,
    tertiaryContainer = DarkPalette.TertiaryContainer,
    onTertiaryContainer = DarkPalette.OnTertiaryContainer,
    error = DarkPalette.Error,
    onError = DarkPalette.OnError,
    errorContainer = DarkPalette.ErrorContainer,
    onErrorContainer = DarkPalette.OnErrorContainer,
    background = DarkPalette.Background,
    onBackground = DarkPalette.OnBackground,
    surface = DarkPalette.Surface,
    onSurface = DarkPalette.OnSurface,
    surfaceVariant = DarkPalette.SurfaceVariant,
    onSurfaceVariant = DarkPalette.OnSurfaceVariant,
    surfaceContainerLowest = DarkPalette.SurfaceContainerLowest,
    surfaceContainerLow = DarkPalette.SurfaceContainerLow,
    surfaceContainer = DarkPalette.SurfaceContainer,
    surfaceContainerHigh = DarkPalette.SurfaceContainerHigh,
    surfaceContainerHighest = DarkPalette.SurfaceContainerHighest,
    outline = DarkPalette.Outline,
    outlineVariant = DarkPalette.OutlineVariant,
    inverseSurface = DarkPalette.InverseSurface,
    inverseOnSurface = DarkPalette.InverseOnSurface,
    inversePrimary = DarkPalette.InversePrimary,
    scrim = DarkPalette.Scrim
)

private val LightColorScheme = lightColorScheme(
    primary = LightPalette.Primary,
    onPrimary = LightPalette.OnPrimary,
    primaryContainer = LightPalette.PrimaryContainer,
    onPrimaryContainer = LightPalette.OnPrimaryContainer,
    secondary = LightPalette.Secondary,
    onSecondary = LightPalette.OnSecondary,
    secondaryContainer = LightPalette.SecondaryContainer,
    onSecondaryContainer = LightPalette.OnSecondaryContainer,
    tertiary = LightPalette.Tertiary,
    onTertiary = LightPalette.OnTertiary,
    tertiaryContainer = LightPalette.TertiaryContainer,
    onTertiaryContainer = LightPalette.OnTertiaryContainer,
    error = LightPalette.Error,
    onError = LightPalette.OnError,
    errorContainer = LightPalette.ErrorContainer,
    onErrorContainer = LightPalette.OnErrorContainer,
    background = LightPalette.Background,
    onBackground = LightPalette.OnBackground,
    surface = LightPalette.Surface,
    onSurface = LightPalette.OnSurface,
    surfaceVariant = LightPalette.SurfaceVariant,
    onSurfaceVariant = LightPalette.OnSurfaceVariant,
    surfaceContainerLowest = LightPalette.SurfaceContainerLowest,
    surfaceContainerLow = LightPalette.SurfaceContainerLow,
    surfaceContainer = LightPalette.SurfaceContainer,
    surfaceContainerHigh = LightPalette.SurfaceContainerHigh,
    surfaceContainerHighest = LightPalette.SurfaceContainerHighest,
    outline = LightPalette.Outline,
    outlineVariant = LightPalette.OutlineVariant,
    inverseSurface = LightPalette.InverseSurface,
    inverseOnSurface = LightPalette.InverseOnSurface,
    inversePrimary = LightPalette.InversePrimary,
    scrim = LightPalette.Scrim
)

/**
 * Fixed app palette instead of dynamic wallpaper colors: every layer
 * (background, panel, card, button) keeps a clearly visible contrast.
 */
@Composable
fun OrdersTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
