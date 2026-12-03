package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MindGamesDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianBg,
    primaryContainer = NeonCyanDim,
    onPrimaryContainer = TextPrimary,
    secondary = NeonMagenta,
    onSecondary = ObsidianBg,
    secondaryContainer = ColorTokens.MagentaContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = NeonEmerald,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorderSubtle,
    error = NeonCoral,
    onError = ObsidianBg
)

private object ColorTokens {
    val MagentaContainer = androidx.compose.ui.graphics.Color(0xFF3E1854)
}

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MindGamesTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MindGamesDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
