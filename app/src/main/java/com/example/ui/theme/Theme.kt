package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val FutureCafeShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun FutureCafeTheme(
    themeSettings: ThemeSettings = ThemeSettings(),
    content: @Composable () -> Unit
) {
    val preset = themeSettings.colorPreset
    val colorScheme = darkColorScheme(
        primary = preset.primary,
        onPrimary = OledBlack,
        primaryContainer = preset.primary.copy(alpha = 0.25f),
        onPrimaryContainer = preset.primaryBright,
        secondary = preset.secondary,
        onSecondary = OledBlack,
        secondaryContainer = preset.secondary.copy(alpha = 0.22f),
        onSecondaryContainer = preset.secondary,
        tertiary = preset.tertiary,
        onTertiary = OledBlack,
        background = OledBlack,
        onBackground = TextPrimary,
        surface = DeepSpaceSurface,
        onSurface = TextPrimary,
        surfaceVariant = GlassCardSurface,
        onSurfaceVariant = TextSecondary,
        outline = preset.secondary.copy(alpha = 0.25f),
        outlineVariant = preset.primary.copy(alpha = 0.35f),
        error = NeonCoral,
        onError = OledBlack
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalThemeSettings provides themeSettings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FutureCafeTypography,
            shapes = FutureCafeShapes,
            content = content
        )
    }
}
