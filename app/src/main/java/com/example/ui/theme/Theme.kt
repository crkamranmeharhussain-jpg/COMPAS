package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CompasDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = VoidNavy,
    primaryContainer = ElectricCyanContainer,
    onPrimaryContainer = ElectricCyan,
    secondary = CommandBlue,
    onSecondary = VoidNavy,
    secondaryContainer = RiskBlueContainer,
    onSecondaryContainer = CommandBlue,
    tertiary = AdvisoryAmber,
    onTertiary = VoidNavy,
    tertiaryContainer = AdvisoryAmberContainer,
    onTertiaryContainer = AdvisoryAmber,
    background = VoidNavy,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VoidNavy,
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = BorderSubtle,
    outline = BorderSubtle,
    outlineVariant = BorderStrong,
    error = RiskRed,
    onError = TextPrimary,
    errorContainer = RiskRedContainer,
    onErrorContainer = RiskRed
)

val CompasShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ProjectCompasTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CompasDarkColorScheme,
        typography = Typography,
        shapes = CompasShapes,
        content = content
    )
}
