package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val StageLightColorScheme = lightColorScheme(
    primary = StageAzure,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5F1FC),
    onPrimaryContainer = Color(0xFF003A75),
    secondary = StageObsidianInk,
    onSecondary = Color.White,
    secondaryContainer = StageAlabaster,
    onSecondaryContainer = StageObsidianInk,
    tertiary = StageChampagneGold,
    onTertiary = Color.White,
    background = StagePorcelain,
    onBackground = StageObsidianInk,
    surface = StagePorcelain,
    onSurface = StageObsidianInk,
    surfaceVariant = StageAlabaster,
    onSurfaceVariant = StageSlateMuted,
    surfaceContainerLowest = StagePorcelain,
    surfaceContainerLow = StageAlabaster,
    surfaceContainer = StageWarmStone,
    outline = StageHairlineLight,
    outlineVariant = Color(0xFFE8E8ED),
    error = StageCrimsonLike,
    onError = Color.White
)

private val StageDarkColorScheme = darkColorScheme(
    primary = StageAzureDark,
    onPrimary = Color(0xFF00244D),
    primaryContainer = Color(0xFF0D2B4E),
    onPrimaryContainer = Color(0xFFCFE6FF),
    secondary = StageAlabasterText,
    onSecondary = StageNight,
    secondaryContainer = StageCharcoal,
    onSecondaryContainer = StageAlabasterText,
    tertiary = StageChampagneGold,
    onTertiary = StageNight,
    background = StageNight,
    onBackground = StageAlabasterText,
    surface = StageNight,
    onSurface = StageAlabasterText,
    surfaceVariant = StageCarbon,
    onSurfaceVariant = StageZincMuted,
    surfaceContainerLowest = StageNight,
    surfaceContainerLow = StageCarbon,
    surfaceContainer = StageCharcoal,
    outline = StageHairlineDark,
    outlineVariant = Color(0xFF27272A),
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519)
)

val StageShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun StageTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) StageDarkColorScheme else StageLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = StageTypography,
        shapes = StageShapes,
        content = content
    )
}
