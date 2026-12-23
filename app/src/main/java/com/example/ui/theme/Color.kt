package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Obsidian Observatory Surfaces
val ObsidianBg = Color(0xFF0B1016)
val SlateSurface = Color(0xFF101720)
val SlateSurfaceElevated = Color(0xFF16202C)
val SlateSurfaceHigh = Color(0xFF1E2B3B)
val SlateBorder = Color(0xFF263648)
val SlateBorderSoft = Color(0xFF1C2938)

// Text Hierarchy
val InkPrimary = Color(0xFFF1F5F9)
val InkSecondary = Color(0xFF9FB0C3)
val InkTertiary = Color(0xFF6B7F95)

// Core App Accent
val TealSafe = Color(0xFF10D9A0)
val TealSafeContainer = Color(0xFF0C2E26)
val CyanMinor = Color(0xFF38BDF8)
val CyanMinorContainer = Color(0xFF0E293A)

// User-Requested 4-Level Seismic Intensity Color System:
// Verde = Suave | Amarillo = Medio | Rojo = Fuerte | Morado = Mega fuerte
val LevelGreen = Color(0xFF22C55E)
val LevelGreenContainer = Color(0xFF0D2E1B)
val LevelYellow = Color(0xFFFACC15)
val LevelYellowContainer = Color(0xFF332A09)
val LevelRed = Color(0xFFEF4444)
val LevelRedContainer = Color(0xFF3A1014)
val LevelPurple = Color(0xFFA855F7)
val LevelPurpleContainer = Color(0xFF2B1242)

// Semantic aliases kept across UI chrome
val AmberModerate = LevelYellow
val AmberModerateContainer = LevelYellowContainer
val OrangeStrong = LevelRed
val OrangeStrongContainer = LevelRedContainer
val CrimsonAlert = LevelRed
val CrimsonAlertContainer = LevelRedContainer
val CrimsonGlow = Color(0xFFFF6B6B)

// Venezuela Tectonic Map Colors
val MapWater = Color(0xFF09121B)
val MapLand = Color(0xFF14212E)
val MapLandStroke = Color(0xFF2C4257)
val MapGridLine = Color(0xFF152534)
val MapNeighborLand = Color(0xFF0E161F)
val MapFaultLine = Color(0xFFE86A33)
val MapStateBorder = Color(0xFF1D3042)
val MapUserBeacon = Color(0xFF38BDF8)

fun magnitudeColor(magnitude: Double): Color = when {
    magnitude >= 6.5 -> LevelPurple  // Mega fuerte
    magnitude >= 5.0 -> LevelRed     // Fuerte
    magnitude >= 3.5 -> LevelYellow  // Medio
    else -> LevelGreen               // Suave
}

fun magnitudeContainerColor(magnitude: Double): Color = when {
    magnitude >= 6.5 -> LevelPurpleContainer
    magnitude >= 5.0 -> LevelRedContainer
    magnitude >= 3.5 -> LevelYellowContainer
    else -> LevelGreenContainer
}

fun magnitudeLabelEs(magnitude: Double): String = when {
    magnitude >= 6.5 -> "Mega fuerte"
    magnitude >= 5.0 -> "Fuerte"
    magnitude >= 3.5 -> "Medio"
    else -> "Suave"
}
