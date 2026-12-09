package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.AccentPreset

@Immutable
data class CinePulseExtendedColors(
    val starGold: Color = StarGold,
    val glassSurface: Color = ObsidianGlass,
    val cardBorder: Color = ObsidianBorder,
    val success: Color = StatusSuccess,
    val warning: Color = StatusWarning,
    val mutedText: Color = TextMuted,
    val accentGlow: Color = EmeraldPrimary.copy(alpha = 0.25f)
)

val LocalCinePulseColors = staticCompositionLocalOf { CinePulseExtendedColors() }

private fun buildColorScheme(preset: AccentPreset): ColorScheme {
    val (primary, onPrimary, container, onContainer, secondary) = when (preset) {
        AccentPreset.EMERALD -> Tuple5(
            EmeraldPrimary, EmeraldOnPrimary, EmeraldContainer, EmeraldOnContainer, EmeraldSecondary
        )
        AccentPreset.CRIMSON -> Tuple5(
            CrimsonPrimary, CrimsonOnPrimary, CrimsonContainer, CrimsonOnContainer, CrimsonSecondary
        )
        AccentPreset.AMBER -> Tuple5(
            AmberPrimary, AmberOnPrimary, AmberContainer, AmberOnContainer, AmberSecondary
        )
    }

    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        secondary = secondary,
        onSecondary = ObsidianBlack,
        secondaryContainer = ObsidianSurfaceHigh,
        onSecondaryContainer = TextPrimary,
        tertiary = StarGold,
        onTertiary = ObsidianBlack,
        background = ObsidianBlack,
        onBackground = TextPrimary,
        surface = ObsidianSurface,
        onSurface = TextPrimary,
        surfaceVariant = ObsidianSurfaceElevated,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = ObsidianBlack,
        surfaceContainerLow = ObsidianSurface,
        surfaceContainer = ObsidianSurfaceElevated,
        surfaceContainerHigh = ObsidianSurfaceHigh,
        surfaceContainerHighest = Color(0xFF253040),
        outline = ObsidianBorder,
        outlineVariant = Color(0xFF1F2733),
        error = StatusDanger,
        onError = OnDanger,
        errorContainer = Color(0xFF471316),
        onErrorContainer = Color(0xFFFFD6D9)
    )
}

private data class Tuple5<A, B, C, D, E>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val e: E
)

val CinePulseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CinePulseTheme(
    accentPreset: AccentPreset = AccentPreset.EMERALD,
    content: @Composable () -> Unit
) {
    val colorScheme = buildColorScheme(accentPreset)
    val extended = CinePulseExtendedColors(
        accentGlow = colorScheme.primary.copy(alpha = 0.28f)
    )

    CompositionLocalProvider(LocalCinePulseColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CinePulseTypography,
            shapes = CinePulseShapes,
            content = content
        )
    }
}
