package com.nswlko.promptbuildermax

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// --- DEFINITIVE FIX APPLIED: Corrected to AppTheme data class and added all 10 themes ---
data class AppTheme(
    val name: String,
    val sfwColor: Color,
    val nsfwColor: Color,
    val sfwPageBg: Color,
    val nsfwPageBg: Color
)

val AppThemes = listOf(
    AppTheme("Matrix", Color(0xFF34d399), Color(0xFFf87171), Color(0xFF020617), Color(0xFF1a0505)),
    AppTheme("Danger", Color(0xFFf87171), Color(0xFF34d399), Color(0xFF1a0505), Color(0xFF020617)),
    AppTheme("Synthwave", Color(0xFFe879f9), Color(0xFFfacc15), Color(0xFF15021a), Color(0xFF1a1002)),
    AppTheme("Abyss", Color(0xFF38bdf8), Color(0xFFfb923c), Color(0xFF02091a), Color(0xFF1a0a02)),
    AppTheme("Golden", Color(0xFFfbbf24), Color(0xFF22d3ee), Color(0xFF1a1202), Color(0xFF02101a)),
    AppTheme("Ruby", Color(0xFFE53935), Color(0xFF22D3EE), Color(0xFF1a0505), Color(0xFF02101a)),
    AppTheme("Sapphire", Color(0xFF1E88E5), Color(0xFFFB923C), Color(0xFF02091a), Color(0xFF1a0a02)),
    AppTheme("Emerald", Color(0xFF43A047), Color(0xFFFACC15), Color(0xFF020617), Color(0xFF1a1002)),
    AppTheme("Amethyst", Color(0xFF8E24AA), Color(0xFFD4E157), Color(0xFF15021a), Color(0xFF1a1202)),
    AppTheme("Quartz", Color(0xFFE0E0E0), Color(0xFFF06292), Color(0xFF1c1c1c), Color(0xFF1a0505))
)

fun generateColorScheme(primary: Color, background: Color): ColorScheme {
    return darkColorScheme(
        primary = primary,
        primaryContainer = primary.copy(alpha = 0.3f),
        background = background,
        surface = Color(0xFF1E293B),
        onPrimary = if (primary.luminance() > 0.4) Color.Black else Color.White,
        surfaceVariant = Color(0xFF334155),
        outline = Color(0xFF475569),
        error = Color(0xFFf87171),
        secondary = primary.copy(alpha = 0.8f) // Added for more color depth
    )
}

fun getPrimaryGradient(colors: ColorScheme): Brush {
    return Brush.horizontalGradient(
        colors = listOf(
            colors.primary,
            colors.primary.copy(alpha = 0.7f)
        )
    )
}
