package io.github.roggzuay.ondalune.ui.screens.themes

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.look.*
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.ui.screens.hero.HeroLayoutMiniature
import io.github.roggzuay.ondalune.ui.theme.*

/** A still preview: it never changes system bars, fetches artwork, plays audio or runs a background scene. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ThemePreview(look: Look, base: PlayerCustomizationSettings, coverSeed: String?, modifier: Modifier = Modifier, modeOverride: AppThemeMode? = null) {
    val settings = remember(look, base) { LookApplier.apply(base, look) }
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val mode = modeOverride ?: settings.themeMode
    val dark = when (mode) { AppThemeMode.SYSTEM -> systemDark; AppThemeMode.LIGHT -> false; else -> true }
    val seed = when (settings.appColorSource) {
        AppColorSource.COVER -> coverSeed ?: "#FF6B5B"
        AppColorSource.CUSTOM -> settings.colorSeedHex
        AppColorSource.SOLID -> null
    }
    val spec = remember(settings) { settings.styleSpec() }
    val scheme = remember(seed, dark, mode, settings.paletteStyle, settings.contrast) {
        buildOndaluneColorScheme(context, seed, dark, mode == AppThemeMode.AMOLED, settings.paletteStyle, settings.contrast.toDouble())
    }
    val typography = remember(settings.headerFont, settings.bodyFont, spec.headerFont, spec.bodyFont) {
        buildTypography(appFontFamily(if (settings.headerFont == AppFont.AUTO) spec.headerFont else settings.headerFont, true),
            appFontFamily(if (settings.bodyFont == AppFont.AUTO) spec.bodyFont else settings.bodyFont, false))
    }
    val shapes = remember(settings.cornerStylePreset, settings.standardShapes) {
        if (settings.standardShapes) buildStandardShapes(settings.cornerStylePreset) else buildShapesForPreset(settings.cornerStylePreset)
    }
    CompositionLocalProvider(LocalStyleSpec provides spec, LocalReducedMotion provides true) {
        MaterialExpressiveTheme(colorScheme = scheme, typography = typography, shapes = shapes, motionScheme = MotionScheme.standard()) {
            Column(modifier.size(112.dp, 148.dp).clip(MaterialTheme.shapes.medium).background(scheme.background)
                .clearAndSetSemantics {}.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Your mix", style = MaterialTheme.typography.labelSmall, color = scheme.onBackground, maxLines = 1)
                Box(Modifier.fillMaxWidth().height(43.dp)) { HeroLayoutMiniature(settings.heroLayout, settings.heroShapes, 0, maxPieces = 3) }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(2) { Box(Modifier.size(27.dp).clip(artShape(settings.artShape, it)).background(if (it == 0) scheme.primaryContainer else scheme.tertiaryContainer)) }
                }
                val playing = settings.nowPlayingRow.colors(scheme)
                Row(Modifier.fillMaxWidth().height(19.dp).clip(shapes.small).background(playing.container).padding(horizontal = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("A song", style = MaterialTheme.typography.labelSmall, color = playing.content)
                    Icon(Icons.Default.PlayArrow, null, Modifier.size(15.dp), tint = playing.accent)
                }
                Box(Modifier.width(41.dp).height(11.dp).clip(shapes.small).background(scheme.primary))
            }
        }
    }
}
