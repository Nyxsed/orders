package ru.nyxsed.orders.ui.theme

import androidx.compose.ui.graphics.Color

// Light palette: cool steel background, white cards, dark blue accents.
object LightPalette {
    val Primary = Color(0xFF1F4FBD)
    val OnPrimary = Color(0xFFFFFFFF)
    val PrimaryContainer = Color(0xFFB7CFFF)
    val OnPrimaryContainer = Color(0xFF0A2A66)

    val Secondary = Color(0xFF516480)
    val OnSecondary = Color(0xFFFFFFFF)
    val SecondaryContainer = Color(0xFFD5E2F5)
    val OnSecondaryContainer = Color(0xFF12263F)

    val Tertiary = Color(0xFF6F4C9F)
    val OnTertiary = Color(0xFFFFFFFF)
    val TertiaryContainer = Color(0xFFEBDDFF)
    val OnTertiaryContainer = Color(0xFF2E1554)

    val Error = Color(0xFFB3261E)
    val OnError = Color(0xFFFFFFFF)
    val ErrorContainer = Color(0xFFF9DEDC)
    val OnErrorContainer = Color(0xFF410E0B)

    // Deliberately separated layers: background < surface < surfaceVariant.
    val Background = Color(0xFFEDF1F7)
    val OnBackground = Color(0xFF141A24)
    val Surface = Color(0xFFFFFFFF)
    val OnSurface = Color(0xFF141A24)
    val SurfaceVariant = Color(0xFFC9D5E6)
    val OnSurfaceVariant = Color(0xFF3F4D63)
    val SurfaceContainerLowest = Color(0xFFFFFFFF)
    val SurfaceContainerLow = Color(0xFFF7F9FC)
    val SurfaceContainer = Color(0xFFF1F4F9)
    val SurfaceContainerHigh = Color(0xFFFFFFFF)
    val SurfaceContainerHighest = Color(0xFFB8C6DA)

    val Outline = Color(0xFF6C7B92)
    val OutlineVariant = Color(0xFFB5C0D2)
    val InverseSurface = Color(0xFF2D3138)
    val InverseOnSurface = Color(0xFFF1F3F8)
    val InversePrimary = Color(0xFFA8C7FF)
    val Scrim = Color(0xFF000000)
}

// Dark palette: blue-black background, visibly lighter cards and panels.
object DarkPalette {
    val Primary = Color(0xFFA6C8FF)
    val OnPrimary = Color(0xFF0A2C64)
    val PrimaryContainer = Color(0xFF23477F)
    val OnPrimaryContainer = Color(0xFFD7E4FF)

    val Secondary = Color(0xFFB9C7DE)
    val OnSecondary = Color(0xFF243244)
    val SecondaryContainer = Color(0xFF34465E)
    val OnSecondaryContainer = Color(0xFFD7E4FF)

    val Tertiary = Color(0xFFD3BBFF)
    val OnTertiary = Color(0xFF3D1470)
    val TertiaryContainer = Color(0xFF543A85)
    val OnTertiaryContainer = Color(0xFFEEDCFF)

    val Error = Color(0xFFFFB4AB)
    val OnError = Color(0xFF690005)
    val ErrorContainer = Color(0xFF8C1D18)
    val OnErrorContainer = Color(0xFFFFDAD6)

    // Each layer is clearly lighter than the one it sits on.
    val Background = Color(0xFF0F131A)
    val OnBackground = Color(0xFFE3E8F2)
    val Surface = Color(0xFF1D2634)
    val OnSurface = Color(0xFFE3E8F2)
    val SurfaceVariant = Color(0xFF313F54)
    val OnSurfaceVariant = Color(0xFFBBC7DA)
    val SurfaceContainerLowest = Color(0xFF0A0D13)
    val SurfaceContainerLow = Color(0xFF141A24)
    val SurfaceContainer = Color(0xFF161D28)
    val SurfaceContainerHigh = Color(0xFF273347)
    val SurfaceContainerHighest = Color(0xFF3A4A63)

    val Outline = Color(0xFF8B98AD)
    val OutlineVariant = Color(0xFF46546A)
    val InverseSurface = Color(0xFFE3E8F2)
    val InverseOnSurface = Color(0xFF1B1E26)
    val InversePrimary = Color(0xFF2456C7)
    val Scrim = Color(0xFF000000)
}
