package com.example.mobiledev.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Green40,
    onPrimary = Color.White,
    primaryContainer = GreenContainerLight,
    onPrimaryContainer = Color(0xFF0B2E0E),
    secondary = Color(0xFF55624F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8E7CF),
    onSecondaryContainer = Color(0xFF131F0E),
    tertiary = Orange40,
    onTertiary = Color.White,
    tertiaryContainer = OrangeContainerLight,
    onTertiaryContainer = Color(0xFF3A0B00),
    background = NeutralLight,
    onBackground = Color(0xFF1A1C19),
    surface = NeutralLight,
    onSurface = Color(0xFF1A1C19),
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = Color(0xFF41493E)
)

private val DarkColorScheme = darkColorScheme(
    primary = Green80,
    onPrimary = Color(0xFF003910),
    primaryContainer = GreenContainerDark,
    onPrimaryContainer = GreenContainerLight,
    secondary = Color(0xFFBCCBB3),
    onSecondary = Color(0xFF273422),
    secondaryContainer = Color(0xFF3D4A37),
    onSecondaryContainer = Color(0xFFD8E7CF),
    tertiary = Orange80,
    onTertiary = Color(0xFF592000),
    tertiaryContainer = OrangeContainerDark,
    onTertiaryContainer = OrangeContainerLight,
    background = NeutralDark,
    onBackground = Color(0xFFE2E3DD),
    surface = NeutralDark,
    onSurface = Color(0xFFE2E3DD),
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = Color(0xFFC1C9BA)
)

/** Huisstijl van de app (G4): volgt de licht/donker-instelling van het toestel. */
@Composable
fun MobiledevTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}