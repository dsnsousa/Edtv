package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SaimoDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = TextPrimary,
    primaryContainer = ElectricBlueContainer,
    onPrimaryContainer = ElectricBlueSoft,
    secondary = NeonViolet,
    onSecondary = TextPrimary,
    secondaryContainer = NeonVioletContainer,
    onSecondaryContainer = NeonVioletSoft,
    tertiary = CyanAccent,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = GraphiteSurface,
    onSurface = TextPrimary,
    surfaceVariant = GraphiteCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = GraphiteSurface,
    surfaceContainer = GraphiteElevated,
    surfaceContainerHigh = GraphiteCard,
    outline = GraphiteOutline,
    outlineVariant = GraphiteOutline.copy(alpha = 0.5f),
    error = LiveCrimson,
    onError = TextPrimary
)

private val SaimoLightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = LightSurface,
    primaryContainer = ElectricBlueSoft.copy(alpha = 0.2f),
    onPrimaryContainer = ElectricBlueContainer,
    secondary = NeonViolet,
    onSecondary = LightSurface,
    secondaryContainer = NeonVioletSoft.copy(alpha = 0.2f),
    onSecondaryContainer = NeonVioletContainer,
    tertiary = CyanAccent,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightCard,
    onSurfaceVariant = LightTextSecondary,
    error = LiveCrimson,
    onError = LightSurface
)

val SaimoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SaimoPlayTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SaimoDarkColorScheme else SaimoLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SaimoTypography,
        shapes = SaimoShapes,
        content = content
    )
}
