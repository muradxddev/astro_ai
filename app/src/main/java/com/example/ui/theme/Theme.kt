package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

data class AstraVisualConfig(
    val isDark: Boolean = true,
    val accent: AstraAccent = AstraAccent.CYAN_CYBER,
    val animationsEnabled: Boolean = true,
    val fontScaleMultiplier: Float = 1f,
)

val LocalAstraVisualConfig = staticCompositionLocalOf { AstraVisualConfig() }

private fun buildDarkScheme(accent: AstraAccent): ColorScheme = darkColorScheme(
    primary = accent.primaryDark,
    onPrimary = ObsidianVoid,
    primaryContainer = GlassPanelElevated,
    onPrimaryContainer = accent.primaryDark,
    secondary = accent.secondaryDark,
    onSecondary = TextPrimaryDark,
    secondaryContainer = Color(0xFF1F1A3D),
    onSecondaryContainer = PurpleGlow,
    tertiary = accent.tertiaryDark,
    onTertiary = TextPrimaryDark,
    tertiaryContainer = Color(0xFF102447),
    onTertiaryContainer = CyanSoft,
    background = ObsidianVoid,
    onBackground = TextPrimaryDark,
    surface = MidnightNavy,
    onSurface = TextPrimaryDark,
    surfaceVariant = DeepSpaceSurface,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = MidnightNavy,
    surfaceContainer = DeepSpaceSurface,
    surfaceContainerHigh = GlassPanel,
    surfaceContainerHighest = GlassPanelElevated,
    outline = GlassBorder,
    outlineVariant = GlassBorderGlow.copy(alpha = 0.45f),
    error = RoseAlert,
    onError = Color.White,
)

private fun buildLightScheme(accent: AstraAccent): ColorScheme = lightColorScheme(
    primary = accent.primaryLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = accent.primaryLight,
    secondary = accent.secondaryLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = VioletLight,
    tertiary = ElectricBlueLight,
    onTertiary = Color.White,
    background = FrostCanvas,
    onBackground = TextPrimaryLight,
    surface = FrostSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = FrostElevated,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = FrostSurface,
    surfaceContainerLow = FrostCanvas,
    surfaceContainer = FrostElevated,
    surfaceContainerHigh = Color(0xFFE1E8F5),
    surfaceContainerHighest = Color(0xFFD6E0F0),
    outline = FrostBorder,
    outlineVariant = FrostBorder.copy(alpha = 0.65f),
    error = Color(0xFFD92D4E),
    onError = Color.White,
)

val AstraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AstraTheme(
    darkTheme: Boolean = true,
    accent: AstraAccent = AstraAccent.CYAN_CYBER,
    animationsEnabled: Boolean = true,
    fontScaleMultiplier: Float = 1f,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) buildDarkScheme(accent) else buildLightScheme(accent)
    val visualConfig = AstraVisualConfig(
        isDark = darkTheme,
        accent = accent,
        animationsEnabled = animationsEnabled,
        fontScaleMultiplier = fontScaleMultiplier,
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalAstraVisualConfig provides visualConfig) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildAstraTypography(fontScaleMultiplier),
            shapes = AstraShapes,
            content = content,
        )
    }
}
