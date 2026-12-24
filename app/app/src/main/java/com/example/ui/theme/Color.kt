package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Obsidian & Midnight Navy Palette
val ObsidianVoid = Color(0xFF04070F)
val MidnightNavy = Color(0xFF090F1E)
val DeepSpaceSurface = Color(0xFF0E1629)
val GlassPanel = Color(0xFF131E36)
val GlassPanelElevated = Color(0xFF1A2744)
val GlassBorder = Color(0xFF24355C)
val GlassBorderGlow = Color(0xFF34568B)

// Neon & Electric Accents
val CyanNeon = Color(0xFF00E5FF)
val CyanSoft = Color(0xFF67F0FF)
val ElectricBlue = Color(0xFF2979FF)
val VioletCore = Color(0xFF7C4DFF)
val PurpleGlow = Color(0xFFA78BFA)
val EmeraldLive = Color(0xFF10B981)
val AmberWarn = Color(0xFFF59E0B)
val RoseAlert = Color(0xFFF43F5E)

// Typography Colors (Dark)
val TextPrimaryDark = Color(0xFFF1F5FB)
val TextSecondaryDark = Color(0xFF9FB0D0)
val TextMutedDark = Color(0xFF647596)

// Light Mode Palette (Clean Futuristic Frost)
val FrostCanvas = Color(0xFFF4F7FC)
val FrostSurface = Color(0xFFFFFFFF)
val FrostElevated = Color(0xFFEAF0FA)
val FrostBorder = Color(0xFFCFD9EC)
val TextPrimaryLight = Color(0xFF0B1221)
val TextSecondaryLight = Color(0xFF425270)
val ElectricBlueLight = Color(0xFF1D5CE5)
val CyanLight = Color(0xFF0088A3)
val VioletLight = Color(0xFF6035D6)

// Accent Preset Definitions
enum class AstraAccent(
    val label: String,
    val primaryDark: Color,
    val secondaryDark: Color,
    val tertiaryDark: Color,
    val primaryLight: Color,
    val secondaryLight: Color,
) {
    CYAN_CYBER(
        label = "Cyber Cyan",
        primaryDark = CyanNeon,
        secondaryDark = VioletCore,
        tertiaryDark = ElectricBlue,
        primaryLight = CyanLight,
        secondaryLight = VioletLight,
    ),
    ELECTRIC_BLUE(
        label = "Electric Blue",
        primaryDark = ElectricBlue,
        secondaryDark = CyanNeon,
        tertiaryDark = PurpleGlow,
        primaryLight = ElectricBlueLight,
        secondaryLight = CyanLight,
    ),
    VIOLET_PULSE(
        label = "Violet Pulse",
        primaryDark = PurpleGlow,
        secondaryDark = CyanNeon,
        tertiaryDark = ElectricBlue,
        primaryLight = VioletLight,
        secondaryLight = ElectricBlueLight,
    ),
    EMERALD_NOVA(
        label = "Emerald Nova",
        primaryDark = Color(0xFF2DD4BF),
        secondaryDark = ElectricBlue,
        tertiaryDark = VioletCore,
        primaryLight = Color(0xFF0D9488),
        secondaryLight = ElectricBlueLight,
    ),
}
