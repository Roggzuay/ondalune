package io.github.roggzuay.ondalune

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/** A scheme's roles as a list: [ColorScheme] has no equality of its own, so comparing two compares this. */
fun schemeColors(s: ColorScheme): List<Color> = listOf(
    s.primary, s.onPrimary, s.primaryContainer, s.onPrimaryContainer, s.inversePrimary,
    s.secondary, s.onSecondary, s.secondaryContainer, s.onSecondaryContainer,
    s.tertiary, s.onTertiary, s.tertiaryContainer, s.onTertiaryContainer,
    s.background, s.onBackground, s.surface, s.onSurface, s.surfaceVariant, s.onSurfaceVariant,
    s.surfaceTint, s.inverseSurface, s.inverseOnSurface, s.error, s.onError, s.errorContainer, s.onErrorContainer,
    s.outline, s.outlineVariant, s.scrim, s.surfaceBright, s.surfaceDim,
    s.surfaceContainer, s.surfaceContainerHigh, s.surfaceContainerHighest, s.surfaceContainerLow, s.surfaceContainerLowest,
    s.primaryFixed, s.onPrimaryFixedVariant
)
