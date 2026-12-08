package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.domain.model.AccentPalette

// Base surface neutrals (Nordic Architectural Glass)
val DarkSurfaceBase = Color(0xFF0B0F19)
val DarkSurfaceElevated = Color(0xFF131926)
val DarkSurfaceContainer = Color(0xFF1A2233)
val DarkSurfaceContainerHigh = Color(0xFF232D42)
val DarkOnSurface = Color(0xFFF1F5F9)
val DarkOnSurfaceVariant = Color(0xFF94A3B8)
val DarkOutline = Color(0xFF334155)

val LightSurfaceBase = Color(0xFFF8FAFC)
val LightSurfaceElevated = Color(0xFFFFFFFF)
val LightSurfaceContainer = Color(0xFFF1F5F9)
val LightSurfaceContainerHigh = Color(0xFFE2E8F0)
val LightOnSurface = Color(0xFF0F172A)
val LightOnSurfaceVariant = Color(0xFF475569)
val LightOutline = Color(0xFFCBD5E1)

// Curated Accent Seeds
val CobaltPrimaryDark = Color(0xFF60A5FA)
val CobaltPrimaryLight = Color(0xFF2563EB)
val CobaltContainerDark = Color(0xFF1E3A5F)
val CobaltContainerLight = Color(0xFFDBEAFE)

val EmeraldPrimaryDark = Color(0xFF34D399)
val EmeraldPrimaryLight = Color(0xFF059669)
val EmeraldContainerDark = Color(0xFF064E3B)
val EmeraldContainerLight = Color(0xFFD1FAE5)

val AmberPrimaryDark = Color(0xFFFBBF24)
val AmberPrimaryLight = Color(0xFFD97706)
val AmberContainerDark = Color(0xFF5C3409)
val AmberContainerLight = Color(0xFFFEF3C7)

val CoralPrimaryDark = Color(0xFFFB7185)
val CoralPrimaryLight = Color(0xFFE11D48)
val CoralContainerDark = Color(0xFF64122B)
val CoralContainerLight = Color(0xFFFFE4E6)

val IndigoPrimaryDark = Color(0xFF818CF8)
val IndigoPrimaryLight = Color(0xFF4F46E5)
val IndigoContainerDark = Color(0xFF272462)
val IndigoContainerLight = Color(0xFFE0E7FF)

val SlatePrimaryDark = Color(0xFFCBD5E1)
val SlatePrimaryLight = Color(0xFF334155)
val SlateContainerDark = Color(0xFF273449)
val SlateContainerLight = Color(0xFFE2E8F0)

fun accentPreviewColor(palette: AccentPalette): Color = when (palette) {
    AccentPalette.COBALT -> Color(0xFF3B82F6)
    AccentPalette.EMERALD -> Color(0xFF10B981)
    AccentPalette.AMBER -> Color(0xFFF59E0B)
    AccentPalette.CORAL -> Color(0xFFF43F5E)
    AccentPalette.INDIGO -> Color(0xFF6366F1)
    AccentPalette.SLATE -> Color(0xFF64748B)
}

fun buildNovaDarkScheme(palette: AccentPalette): ColorScheme {
    val (primary, onPrimary, container, onContainer, secondary) = when (palette) {
        AccentPalette.COBALT -> SchemeColors(CobaltPrimaryDark, Color(0xFF061A36), CobaltContainerDark, Color(0xFFDBEAFE), Color(0xFF7DD3FC))
        AccentPalette.EMERALD -> SchemeColors(EmeraldPrimaryDark, Color(0xFF022C22), EmeraldContainerDark, Color(0xFFD1FAE5), Color(0xFF5EEAD4))
        AccentPalette.AMBER -> SchemeColors(AmberPrimaryDark, Color(0xFF2E1600), AmberContainerDark, Color(0xFFFEF3C7), Color(0xFFFCD34D))
        AccentPalette.CORAL -> SchemeColors(CoralPrimaryDark, Color(0xFF3A0415), CoralContainerDark, Color(0xFFFFE4E6), Color(0xFFFDA4AF))
        AccentPalette.INDIGO -> SchemeColors(IndigoPrimaryDark, Color(0xFF141145), IndigoContainerDark, Color(0xFFE0E7FF), Color(0xFFA5B4FC))
        AccentPalette.SLATE -> SchemeColors(SlatePrimaryDark, Color(0xFF0F172A), SlateContainerDark, Color(0xFFF1F5F9), Color(0xFF94A3B8))
    }
    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        secondary = secondary,
        onSecondary = Color(0xFF0F172A),
        secondaryContainer = DarkSurfaceContainerHigh,
        onSecondaryContainer = DarkOnSurface,
        tertiary = Color(0xFF38BDF8),
        background = DarkSurfaceBase,
        onBackground = DarkOnSurface,
        surface = DarkSurfaceBase,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceElevated,
        onSurfaceVariant = DarkOnSurfaceVariant,
        surfaceContainerLowest = Color(0xFF070A12),
        surfaceContainerLow = DarkSurfaceElevated,
        surfaceContainer = DarkSurfaceContainer,
        surfaceContainerHigh = DarkSurfaceContainerHigh,
        surfaceContainerHighest = Color(0xFF2C3852),
        outline = DarkOutline,
        outlineVariant = Color(0xFF1E293B),
        error = Color(0xFFF87171),
        onError = Color(0xFF3B0606)
    )
}

fun buildNovaLightScheme(palette: AccentPalette): ColorScheme {
    val (primary, onPrimary, container, onContainer, secondary) = when (palette) {
        AccentPalette.COBALT -> SchemeColors(CobaltPrimaryLight, Color.White, CobaltContainerLight, Color(0xFF1E3A8A), Color(0xFF0284C7))
        AccentPalette.EMERALD -> SchemeColors(EmeraldPrimaryLight, Color.White, EmeraldContainerLight, Color(0xFF065F46), Color(0xFF0D9488))
        AccentPalette.AMBER -> SchemeColors(AmberPrimaryLight, Color.White, AmberContainerLight, Color(0xFF78350F), Color(0xFFEA580C))
        AccentPalette.CORAL -> SchemeColors(CoralPrimaryLight, Color.White, CoralContainerLight, Color(0xFF881337), Color(0xFFDB2777))
        AccentPalette.INDIGO -> SchemeColors(IndigoPrimaryLight, Color.White, IndigoContainerLight, Color(0xFF312E81), Color(0xFF4338CA))
        AccentPalette.SLATE -> SchemeColors(SlatePrimaryLight, Color.White, SlateContainerLight, Color(0xFF0F172A), Color(0xFF475569))
    }
    return lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = LightSurfaceContainerHigh,
        onSecondaryContainer = LightOnSurface,
        tertiary = Color(0xFF0284C7),
        background = LightSurfaceBase,
        onBackground = LightOnSurface,
        surface = LightSurfaceBase,
        onSurface = LightOnSurface,
        surfaceVariant = LightSurfaceContainer,
        onSurfaceVariant = LightOnSurfaceVariant,
        surfaceContainerLowest = LightSurfaceElevated,
        surfaceContainerLow = LightSurfaceBase,
        surfaceContainer = LightSurfaceContainer,
        surfaceContainerHigh = LightSurfaceContainerHigh,
        surfaceContainerHighest = Color(0xFFCBD5E1),
        outline = LightOutline,
        outlineVariant = Color(0xFFE2E8F0),
        error = Color(0xFFDC2626),
        onError = Color.White
    )
}

private data class SchemeColors(
    val primary: Color,
    val onPrimary: Color,
    val container: Color,
    val onContainer: Color,
    val secondary: Color
)
