package io.github.roggzuay.ondalune.ui.theme

import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.AppFont
import io.github.roggzuay.ondalune.data.model.AppThemeMode
import io.github.roggzuay.ondalune.data.model.CornerStylePreset
import io.github.roggzuay.ondalune.data.model.MotionStyle
import io.github.roggzuay.ondalune.data.model.ThemePalette
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import com.materialkolor.dynamiccolor.ColorSpec

/**
 * CompositionLocal indicating whether system-level reduced motion (`ANIMATOR_DURATION_SCALE == 0f`
 * or `TRANSITION_ANIMATION_SCALE == 0f`) is enabled.
 */
val LocalReducedMotion = compositionLocalOf { false }

/** Raised while a dark full-screen layer (the launch intro) is up: the bars keep light icons. */
object DarkFullScreen {
    val active = kotlinx.coroutines.flow.MutableStateFlow(false)
}

fun isSystemReducedMotionEnabled(context: Context): Boolean {
    return try {
        val animScale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1.0f
        )
        val transScale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.TRANSITION_ANIMATION_SCALE,
            1.0f
        )
        animScale <= 0.01f || transScale <= 0.01f
    } catch (_: Throwable) {
        false
    }
}

/**
 * Centralized high-refresh-rate motion tokens for Ondalune.
 * Uses critically damped (`DampingRatioNoBouncy`) springs for structural navigation and sheets so
 * routine tab and screen transitions never overshoot or jitter at 120Hz.
 */
object OndaluneMotionSpec {
    fun navigationOffsetSpring(): FiniteAnimationSpec<IntOffset> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    fun navigationFadeIn(): FiniteAnimationSpec<Float> = tween(
        durationMillis = 200,
        easing = FastOutSlowInEasing
    )

    fun navigationFadeOut(): FiniteAnimationSpec<Float> = tween(
        durationMillis = 140,
        easing = FastOutLinearInEasing
    )

    fun sheetExpansionSpring(): FiniteAnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun interactivePressSpring(): FiniteAnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMedium
    )
}

/**
 * M3 Expressive shape scale, multiplied by the user's corner preset. Corners stay on the spec's
 * ladder (6/10/16/24/32 + increased steps) so containers read as distinct families instead of
 * one uniform pill.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun buildShapesForPreset(preset: CornerStylePreset): Shapes {
    fun r(base: Float) = RoundedCornerShape((base * preset.scaleMultiplier).dp)
    return Shapes(
        extraSmall = r(6f),
        small = r(10f),
        medium = r(16f),
        large = r(24f),
        largeIncreased = r(28f),
        extraLarge = r(32f),
        extraLargeIncreased = r(40f),
        extraExtraLarge = r(48f)
    )
}

val ExpressiveShapes = buildShapesForPreset(CornerStylePreset.EXPRESSIVE_ROUNDED)

/** Stock Material 3 shape scale (4/8/12/16/20/28/32/48), scaled by the corner preset. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun buildStandardShapes(preset: CornerStylePreset): Shapes {
    fun r(base: Float) = RoundedCornerShape((base * preset.scaleMultiplier).dp)
    return Shapes(
        extraSmall = r(4f),
        small = r(8f),
        medium = r(12f),
        large = r(16f),
        largeIncreased = r(20f),
        extraLarge = r(28f),
        extraLargeIncreased = r(32f),
        extraExtraLarge = r(48f)
    )
}

/** The playing song's colour scheme (see MainShellScreen); null outside the app shell. */
val LocalSongScheme = compositionLocalOf<ColorScheme?> { null }

/**
 * Multiplier applied to every hand-tuned corner radius in the UI ([cornerShape],
 * SpringPressableSurface), so the corner preset and interface style reshape the whole app.
 */
val LocalCornerScale = staticCompositionLocalOf { 1f }

/** A rounded rectangle whose [radius] follows the active corner preset and interface style. */
@Composable
@ReadOnlyComposable
fun cornerShape(radius: Dp) = RoundedCornerShape(radius * LocalCornerScale.current)

/**
 * Builds the full tonal scheme (every role, correct on-colors) using the Material Color Utilities
 * 2025 spec, the same pipeline Android uses for wallpaper color.
 *
 * With no [seedHex] it is the app's own scheme: the phone's Material You colours (Ondalune's coral
 * before Android 12). With one it is painted from a picture: the playing cover for the player, or
 * an artist's portrait for their page. [palette] and [contrast] shape a scheme made from a seed;
 * the phone's own colours stay as they are.
 */
fun buildOndaluneColorScheme(
    context: Context,
    seedHex: String?,
    isDark: Boolean,
    isAmoled: Boolean,
    palette: ThemePalette = ThemePalette.VIBRANT,
    contrast: Double = 0.0
): ColorScheme {
    if (seedHex == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val system = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        return if (isAmoled) system.copy(background = Color.Black, surface = Color.Black, surfaceContainerLowest = Color.Black) else system
    }
    val seed = parseHexColor(seedHex ?: "", OndaluneCoral)
    return dynamicColorScheme(
        seedColor = seed,
        isDark = isDark,
        isAmoled = isAmoled,
        // A grey seed means black-and-white artwork: every style except Monochrome would
        // invent a colour for it (grey's hue is 0, so it came out red/pink).
        style = if (seed.isNeutral()) PaletteStyle.Monochrome else palette.toPaletteStyle(),
        contrastLevel = contrast,
        specVersion = ColorSpec.SpecVersion.SPEC_2025
    )
}

private val OndaluneCoral = Color(0xFFFF6B5B)

private fun Color.isNeutral(): Boolean {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), hsv)
    return hsv[1] < 0.06f
}

/**
 * Resolved ARGB palette used by the Media Notification and Home Screen AppWidget so they
 * recolor from the same tonal scheme the app renders with.
 */
data class DynamicSurfacePalette(
    val primaryArgb: Int,
    val accentArgb: Int,
    val containerArgb: Int,
    val containerHighArgb: Int,
    val onContainerArgb: Int,
    val onSurfaceVariantArgb: Int,
    val seedHex: String,
    val accentHex: String
)

fun resolveDynamicSurfacePalette(
    context: Context,
    seedHex: String
): DynamicSurfacePalette {
    val scheme = buildOndaluneColorScheme(context, seedHex, isDark = true, isAmoled = false)
    return DynamicSurfacePalette(
        primaryArgb = scheme.primary.toArgb(),
        accentArgb = scheme.tertiary.toArgb(),
        containerArgb = scheme.surfaceContainer.toArgb(),
        containerHighArgb = scheme.surfaceContainerHighest.toArgb(),
        onContainerArgb = scheme.onSurface.toArgb(),
        onSurfaceVariantArgb = scheme.onSurfaceVariant.toArgb(),
        seedHex = colorToHex(scheme.primary),
        accentHex = colorToHex(scheme.tertiary)
    )
}

private fun colorToHex(color: Color): String = "#%06X".format(color.toArgb() and 0xFFFFFF)

/** [buildOndaluneColorScheme], built again only when something it is made from changes. */
@Composable
fun rememberSeededScheme(
    seedHex: String?,
    isDark: Boolean,
    isAmoled: Boolean,
    palette: ThemePalette,
    contrast: Float
): ColorScheme {
    val context = LocalContext.current
    return remember(seedHex, isDark, isAmoled, palette, contrast) {
        buildOndaluneColorScheme(context, seedHex, isDark, isAmoled, palette, contrast.toDouble())
    }
}

/**
 * Material 3 Expressive theme: Material You color for the app, a picture's color for the player and artist pages,
 * expressive spring motion (standard when the system asks for reduced motion), emphasized type,
 * and the expressive shape scale scaled by the corner preset.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OndaluneExpressiveTheme(
    /** Changing this fades the colour scheme across; changing only the seed switches it at once. */
    transitionKey: String = "",
    /** A picture's colour to paint the scheme from; null = the phone's Material You colours. */
    seedHex: String? = null,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    cornerStylePreset: CornerStylePreset = CornerStylePreset.EXPRESSIVE_ROUNDED,
    headerFont: AppFont = AppFont.AUTO,
    bodyFont: AppFont = AppFont.AUTO,
    spec: StyleSpec = OndaluneStyle,
    motionStyle: MotionStyle = MotionStyle.EXPRESSIVE,
    palette: ThemePalette = ThemePalette.VIBRANT,
    contrast: Float = 0f,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.DARK, AppThemeMode.AMOLED -> true
        AppThemeMode.LIGHT -> false
    }
    val isAmoled = themeMode == AppThemeMode.AMOLED || (spec.pureBlack && isDark)

    val standard = spec.standardShapes
    // Applied instantly: animating the scheme recomposed every color reader on every frame of the
    // fade, which was the stutter on track change. The artwork crossfade carries the transition.
    val targetScheme = rememberSeededScheme(seedHex, isDark, isAmoled, palette, contrast)
    // Only a change of [transitionKey] (an artist page taking over the colours, or giving them
    // back) fades, for 380 ms; it happens without playback starting at the same time.
    val fade = remember { SchemeFade(targetScheme, transitionKey) }
    val progress = remember { Animatable(1f) }
    if (fade.to !== targetScheme) {
        val animate = fade.key != transitionKey && !isSystemReducedMotionEnabled(context)
        fade.from = if (animate) fade.shown else targetScheme
        fade.to = targetScheme
        fade.pending = animate
    }
    // Kept even when the colours stay the same, or the next cover would fade on a change long past.
    fade.key = transitionKey
    LaunchedEffect(targetScheme) {
        if (fade.pending) {
            progress.snapTo(0f)
            fade.pending = false
            progress.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        } else progress.snapTo(1f)
    }
    // Read every time: a branch that skipped it left the theme unsubscribed from the fade.
    val p = progress.value
    val colorScheme = when {
        fade.pending -> fade.from
        p >= 1f -> targetScheme
        else -> lerpScheme(fade.from, targetScheme, p)
    }
    fade.shown = colorScheme
    val resolvedShapes = remember(cornerStylePreset, standard) {
        if (standard) buildStandardShapes(cornerStylePreset) else buildShapesForPreset(cornerStylePreset)
    }
    val cornerScale = cornerStylePreset.scaleMultiplier * spec.cornerFactor
    val resolvedHeader = if (headerFont == AppFont.AUTO) spec.headerFont else headerFont
    val resolvedBody = if (bodyFont == AppFont.AUTO) spec.bodyFont else bodyFont
    val typography = remember(resolvedHeader, resolvedBody) {
        if (resolvedHeader == AppFont.SYSTEM && resolvedBody == AppFont.SYSTEM) StandardTypography
        else buildTypography(appFontFamily(resolvedHeader, display = true), appFontFamily(resolvedBody, display = false))
    }
    val reducedMotion = remember(context) { isSystemReducedMotionEnabled(context) }

    // Status and navigation bar icons follow the app's own light/dark choice, not the phone's,
    // except while something dark covers the whole screen (the launch intro).
    val view = androidx.compose.ui.platform.LocalView.current
    val darkScreen by DarkFullScreen.active.collectAsState()
    val darkIcons = !isDark && !darkScreen
    androidx.compose.runtime.SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = darkIcons
            isAppearanceLightNavigationBars = darkIcons
        }
    }

    CompositionLocalProvider(
        LocalReducedMotion provides reducedMotion,
        LocalStyleSpec provides spec,
        LocalCornerScale provides cornerScale
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = if (reducedMotion || motionStyle == MotionStyle.CALM) MotionScheme.standard() else MotionScheme.expressive(),
            shapes = resolvedShapes,
            typography = typography,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    OndaluneExpressiveTheme(content = content)
}

/** Technical readouts (codec, bitrate): monospace where the theme wants it, else the label style. */
@Composable
@ReadOnlyComposable
fun monoLabelSmall() = MaterialTheme.typography.labelSmall.let {
    if (LocalStyleSpec.current.monoBadges) it.copy(fontFamily = MonoFontFamily) else it
}

/**
 * Gives [content] the theme's colours, faded across over 600 ms whenever they change. For the open
 * player, whose colours follow each new cover: fading only there keeps the rest of the app from
 * recomposing every frame, which is what made an app-wide fade stutter.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FadingColors(content: @Composable () -> Unit) {
    val target = MaterialTheme.colorScheme
    val fade = remember { SchemeFade(target, "") }
    val progress = remember { Animatable(1f) }
    val reducedMotion = LocalReducedMotion.current
    if (fade.to !== target) {
        fade.from = if (reducedMotion) target else fade.shown
        fade.to = target
        fade.pending = !reducedMotion
    }
    LaunchedEffect(target) {
        if (fade.pending) {
            progress.snapTo(0f)
            fade.pending = false
            progress.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
        } else progress.snapTo(1f)
    }
    val p = progress.value
    val scheme = when {
        fade.pending -> fade.from
        p >= 1f -> target
        else -> lerpScheme(fade.from, target, p)
    }
    fade.shown = scheme
    MaterialExpressiveTheme(colorScheme = scheme, content = content)
}

/** Bookkeeping for a colour-scheme fade ([OndaluneExpressiveTheme], [FadingColors]). */
private class SchemeFade(initial: ColorScheme, var key: String) {
    var from = initial
    var to = initial
    var shown = initial
    var pending = false
}

private fun lerpScheme(a: ColorScheme, b: ColorScheme, t: Float): ColorScheme {
    fun l(x: Color, y: Color) = androidx.compose.ui.graphics.lerp(x, y, t)
    return b.copy(
        primary = l(a.primary, b.primary), onPrimary = l(a.onPrimary, b.onPrimary),
        primaryContainer = l(a.primaryContainer, b.primaryContainer), onPrimaryContainer = l(a.onPrimaryContainer, b.onPrimaryContainer),
        inversePrimary = l(a.inversePrimary, b.inversePrimary),
        secondary = l(a.secondary, b.secondary), onSecondary = l(a.onSecondary, b.onSecondary),
        secondaryContainer = l(a.secondaryContainer, b.secondaryContainer), onSecondaryContainer = l(a.onSecondaryContainer, b.onSecondaryContainer),
        tertiary = l(a.tertiary, b.tertiary), onTertiary = l(a.onTertiary, b.onTertiary),
        tertiaryContainer = l(a.tertiaryContainer, b.tertiaryContainer), onTertiaryContainer = l(a.onTertiaryContainer, b.onTertiaryContainer),
        background = l(a.background, b.background), onBackground = l(a.onBackground, b.onBackground),
        surface = l(a.surface, b.surface), onSurface = l(a.onSurface, b.onSurface),
        surfaceVariant = l(a.surfaceVariant, b.surfaceVariant), onSurfaceVariant = l(a.onSurfaceVariant, b.onSurfaceVariant),
        surfaceTint = l(a.surfaceTint, b.surfaceTint),
        inverseSurface = l(a.inverseSurface, b.inverseSurface), inverseOnSurface = l(a.inverseOnSurface, b.inverseOnSurface),
        outline = l(a.outline, b.outline), outlineVariant = l(a.outlineVariant, b.outlineVariant),
        surfaceBright = l(a.surfaceBright, b.surfaceBright), surfaceDim = l(a.surfaceDim, b.surfaceDim),
        surfaceContainer = l(a.surfaceContainer, b.surfaceContainer),
        surfaceContainerHigh = l(a.surfaceContainerHigh, b.surfaceContainerHigh),
        surfaceContainerHighest = l(a.surfaceContainerHighest, b.surfaceContainerHighest),
        surfaceContainerLow = l(a.surfaceContainerLow, b.surfaceContainerLow),
        surfaceContainerLowest = l(a.surfaceContainerLowest, b.surfaceContainerLowest)
    )
}
