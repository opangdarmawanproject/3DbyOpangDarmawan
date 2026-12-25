package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MuseumDarkColorScheme = darkColorScheme(
    primary = BrassAmber,
    onPrimary = OnBrassAmber,
    primaryContainer = BrassAmberContainer,
    onPrimaryContainer = BoneIvory,
    secondary = SoapstoneBlue,
    onSecondary = OnSoapstone,
    secondaryContainer = SoapstoneContainer,
    onSecondaryContainer = BoneIvory,
    tertiary = MineralTeal,
    onTertiary = ObsidianCanvas,
    tertiaryContainer = MineralTealContainer,
    onTertiaryContainer = BoneIvory,
    background = ObsidianCanvas,
    onBackground = BoneIvory,
    surface = ObsidianSurface,
    onSurface = BoneIvory,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = BoneIvorySecondary,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = ObsidianBorder,
    outline = ObsidianBorder,
    outlineVariant = ColorTokens.SubtleDivider
)

private object ColorTokens {
    val SubtleDivider = ObsidianBorder.copy(alpha = 0.45f)
}

private val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun Artefak3DTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MuseumDarkColorScheme,
        typography = AppTypography,
        shapes = StudioShapes,
        content = content
    )
}
