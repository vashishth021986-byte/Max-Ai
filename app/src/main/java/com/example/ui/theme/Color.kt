package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Max AI Dark Futuristic Palette
val NeonCyan = Color(0xFF00F0FF)
val NeonCyanVariant = Color(0xFF00B8D4)
val ElectricBlue = Color(0xFF2979FF)
val DeepObsidian = Color(0xFF070B12)
val SurfaceDark = Color(0xFF0F172A)
val SurfaceCard = Color(0xFF162032)
val SurfaceCardBorder = Color(0xFF1E2E48)

// Boss Gold Accents
val BossGold = Color(0xFFFFB703)
val BossGoldDark = Color(0xFFFB8500)
val BossGoldContainer = Color(0xFF332600)

// Status Colors
val StatusSuccess = Color(0xFF00E676)
val StatusAlert = Color(0xFFFF5252)
val StatusWarning = Color(0xFFFFAB00)

// Neutral Text & Icons
val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)
val TextTertiary = Color(0xFF64748B)

val DarkColorScheme = androidx.compose.material3.darkColorScheme(
    primary = NeonCyan,
    onPrimary = Color(0xFF002022),
    primaryContainer = Color(0xFF004F55),
    onPrimaryContainer = Color(0xFF70F5FF),
    secondary = BossGold,
    onSecondary = Color(0xFF432C00),
    secondaryContainer = BossGoldContainer,
    onSecondaryContainer = Color(0xFFFFDEA3),
    tertiary = ElectricBlue,
    onTertiary = Color.White,
    background = DeepObsidian,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = TextSecondary,
    outline = SurfaceCardBorder
)

val LightColorScheme = DarkColorScheme // Keep high-contrast cyber theme for Max AI assistant
