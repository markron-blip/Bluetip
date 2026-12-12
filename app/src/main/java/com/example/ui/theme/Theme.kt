package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PulseDarkColorScheme = darkColorScheme(
    primary = PulseCoral,
    onPrimary = Color.White,
    primaryContainer = PulseCoralContainer,
    onPrimaryContainer = Color(0xFFFFD9E2),
    secondary = NeonCyan,
    onSecondary = Color(0xFF002022),
    secondaryContainer = NeonCyanContainer,
    onSecondaryContainer = Color(0xFFA2F9F6),
    tertiary = AmberSpark,
    onTertiary = Color(0xFF281B00),
    tertiaryContainer = AmberSparkContainer,
    onTertiaryContainer = Color(0xFFFFE09B),
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = MidnightSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceContainerHigh,
    outline = BorderSubtle,
    outlineVariant = Color(0xFF27213B),
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFFDADF)
)

private val PulseLightColorScheme = lightColorScheme(
    primary = PulseCoral,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9E2),
    onPrimaryContainer = Color(0xFF3E0014),
    secondary = Color(0xFF008F8C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC2F7F5),
    onSecondaryContainer = Color(0xFF002022),
    tertiary = Color(0xFFB37B00),
    onTertiary = Color.White,
    background = LightBg,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    outline = Color(0xFFD5CEE8)
)

val PulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PulseReelTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) PulseDarkColorScheme else PulseLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PulseTypography,
        shapes = PulseShapes,
        content = content
    )
}
