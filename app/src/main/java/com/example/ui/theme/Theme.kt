package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val VaaniDarkColorScheme = darkColorScheme(
    primary = RosePrimary,
    onPrimary = OnRosePrimary,
    primaryContainer = RoseContainer,
    onPrimaryContainer = RosePrimaryLight,
    secondary = GoldCoin,
    onSecondary = Color(0xFF1A1100),
    secondaryContainer = GoldCoinContainer,
    onSecondaryContainer = GoldCoinSoft,
    tertiary = EmeraldOnline,
    onTertiary = Color(0xFF02200D),
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = Color(0xFF86EFAC),
    background = VelvetBackground,
    onBackground = TextPrimary,
    surface = VelvetSurface,
    onSurface = TextPrimary,
    surfaceVariant = VelvetSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = VelvetSurface,
    surfaceContainer = VelvetSurfaceElevated,
    surfaceContainerHigh = VelvetSurfaceBright,
    outline = VelvetOutline,
    error = CrimsonEndCall,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = Color(0xFFFCA5A5)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun VaaniTalkTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VaaniDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
