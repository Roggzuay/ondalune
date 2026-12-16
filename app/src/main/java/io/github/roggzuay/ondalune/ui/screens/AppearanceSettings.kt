package io.github.roggzuay.ondalune.ui.screens

import io.github.roggzuay.ondalune.data.model.deviceWord
import androidx.compose.foundation.shape.CircleShape
import io.github.roggzuay.ondalune.data.model.ArtistPart
import io.github.roggzuay.ondalune.ui.screens.appearance.LocalPageEditor
import io.github.roggzuay.ondalune.ui.screens.appearance.SongRowControls
import io.github.roggzuay.ondalune.data.model.TabletDesk
import io.github.roggzuay.ondalune.ui.components.isTabletDevice
import io.github.roggzuay.ondalune.ui.screens.appearance.NavigationControls
import io.github.roggzuay.ondalune.ui.screens.appearance.TabletControls
import io.github.roggzuay.ondalune.ui.screens.appearance.LibraryPageControls
import io.github.roggzuay.ondalune.ui.screens.appearance.AlbumPageControls
import io.github.roggzuay.ondalune.ui.screens.appearance.ArtistPageControls
import io.github.roggzuay.ondalune.ui.screens.appearance.GestureControls
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.AppColorSource
import io.github.roggzuay.ondalune.data.model.ArtShape
import io.github.roggzuay.ondalune.data.model.MotionStyle
import io.github.roggzuay.ondalune.data.model.NowPlayingRow
import io.github.roggzuay.ondalune.data.model.ThemePalette
import io.github.roggzuay.ondalune.ui.screens.appearance.ArtShapeTiles
import io.github.roggzuay.ondalune.ui.screens.appearance.ColourPickerSheet
import io.github.roggzuay.ondalune.ui.screens.appearance.ContrastSlider
import io.github.roggzuay.ondalune.ui.screens.appearance.MotionTiles
import io.github.roggzuay.ondalune.ui.screens.appearance.NowPlayingRowTiles
import io.github.roggzuay.ondalune.ui.screens.appearance.PaletteStyleTiles
import io.github.roggzuay.ondalune.ui.theme.buildOndaluneColorScheme
import io.github.roggzuay.ondalune.ui.theme.parseHexColor
import io.github.roggzuay.ondalune.ui.viewmodel.SettingsStore
import io.github.roggzuay.ondalune.data.model.AppFont
import io.github.roggzuay.ondalune.data.model.AppThemeMode
import io.github.roggzuay.ondalune.data.model.CornerStylePreset
import io.github.roggzuay.ondalune.data.model.DockStyle
import io.github.roggzuay.ondalune.data.model.NavigationLayout
import io.github.roggzuay.ondalune.ui.screens.appearance.NavigationLayoutEditor
import androidx.compose.ui.draw.clip
import io.github.roggzuay.ondalune.data.model.PlayerBackgroundAnimationStyle
import io.github.roggzuay.ondalune.ui.components.BackdropPreview
import io.github.roggzuay.ondalune.ui.theme.LocalArtworkPalette
import io.github.roggzuay.ondalune.data.model.HeroLayout
import io.github.roggzuay.ondalune.data.model.HeroShapeSet
import io.github.roggzuay.ondalune.data.model.HeroVariety
import io.github.roggzuay.ondalune.data.model.HomeSection
import io.github.roggzuay.ondalune.ui.screens.hero.HeroStyleControls
import io.github.roggzuay.ondalune.ui.viewmodel.HomeShelves
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import io.github.roggzuay.ondalune.ui.components.SpringPressableSurface
import io.github.roggzuay.ondalune.ui.theme.LocalStyleSpec

/**
 * One collapsed row per group of Appearance settings. Only the group being changed is open, so the
 * screen is a short list of what is set rather than a long scroll of every control at once (the
 * Home layout alone is eleven rows). The summary is the setting's current value, so the list still
 * answers "what is this on?" without opening anything.
 *
 * Toggles are deliberately not wrapped in one of these: a switch is already its own answer, and
 * hiding it behind a row would cost a tap to read and a tap to set.
 */
@Composable
fun CompactSettingsGroup(
    title: String,
    summary: String,
    testTag: String,
    initiallyExpanded: Boolean = false,
    content: @Composable () -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val chevron by animateFloatAsState(if (expanded) 180f else 0f, label = "groupChevron")
    val container by animateColorAsState(
        if (expanded) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
        label = "groupContainer"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(container, RoundedCornerShape(20.dp))
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .heightIn(min = 56.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("${testTag}_header"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.rotate(chevron)
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                content()
            }
        }
    }
}

/** A selectable tile: the preview on top, its name under it, a tick when it is the one in use. */
/**
 * What moves behind the player. Every tile is drawn by the backdrop's own code in the playing
 * song's colours, so the choice is made on the thing itself rather than on a description of it.
 */
@Composable
private fun PlayerBackgroundTiles(
    selected: PlayerBackgroundAnimationStyle,
    onSelect: (PlayerBackgroundAnimationStyle) -> Unit
) {
    val palette = LocalArtworkPalette.current
    val styles = PlayerBackgroundAnimationStyle.entries
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        styles.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { style ->
                    ChoiceTile(
                        label = style.label,
                        selected = style == selected,
                        testTag = "player_background_${style.name}",
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .selectable(style == selected, role = Role.RadioButton) { onSelect(style) }
                    ) {
                        BackdropPreview(
                            style = style,
                            palette = palette,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(13.dp))
                        )
                    }
                }
                // A short last row keeps its tiles the same width as the ones above.
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
internal fun ChoiceTile(
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit
) {
    val border by animateDpAsState(if (selected) 2.dp else 1.dp, label = "tileBorder")
    val borderColor by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        label = "tileBorderColor"
    )
    Column(
        modifier = modifier.testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .border(border, borderColor, RoundedCornerShape(16.dp))
                .padding(3.dp)
        ) {
            preview()
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(18.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** A miniature page: the ground, a heading bar and two list lines, in the theme's own colours. */
@Composable
private fun ThemeMiniature(background: Color, ink: Color, accent: Color) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background, RoundedCornerShape(13.dp))
            .padding(7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth(0.55f)
                .height(7.dp)
                .background(accent, RoundedCornerShape(4.dp))
        )
        Box(
            Modifier
                .fillMaxWidth(0.85f)
                .height(4.dp)
                .background(ink.copy(alpha = 0.55f), RoundedCornerShape(2.dp))
        )
        Box(
            Modifier
                .fillMaxWidth(0.7f)
                .height(4.dp)
                .background(ink.copy(alpha = 0.3f), RoundedCornerShape(2.dp))
        )
    }
}

/** The four light/dark choices, each drawn in the colours it actually produces. */
@Composable
private fun ThemeModeTiles(selected: AppThemeMode, onSelect: (AppThemeMode) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppThemeMode.entries.forEach { mode ->
            // Black is a true #000 ground, which is what makes it worth having on an OLED panel.
            val (bg, ink) = when (mode) {
                AppThemeMode.LIGHT -> Color(0xFFF7F7FA) to Color(0xFF14151A)
                AppThemeMode.DARK -> Color(0xFF16171C) to Color(0xFFECEDF2)
                AppThemeMode.AMOLED -> Color.Black to Color(0xFFECEDF2)
                AppThemeMode.SYSTEM -> scheme.surfaceContainerHighest to scheme.onSurface
            }
            ChoiceTile(
                label = mode.label,
                selected = selected == mode,
                testTag = "theme_mode_${mode.name.lowercase()}",
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelect(mode) }
            ) {
                if (mode == AppThemeMode.SYSTEM) {
                    // Half light, half dark: it is whichever the phone is.
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f).fillMaxSize()) {
                            ThemeMiniature(Color(0xFFF7F7FA), Color(0xFF14151A), scheme.primary)
                        }
                        Box(Modifier.weight(1f).fillMaxSize()) {
                            ThemeMiniature(Color(0xFF16171C), Color(0xFFECEDF2), scheme.primary)
                        }
                    }
                } else {
                    ThemeMiniature(bg, ink, scheme.primary)
                }
            }
        }
    }
}

/** Where the app's colours come from: the playing cover, one steady palette, or a colour of your own. */
@Composable
private fun ColorSourceChoice(selected: AppColorSource, seedHex: String, onSelect: (AppColorSource) -> Unit) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val cover = LocalArtworkPalette.current
    val steady = remember(isDark) { buildOndaluneColorScheme(context, null, isDark, isAmoled = false).primary }
    val own = remember(seedHex) { parseHexColor(seedHex, cover.seed) }

    @Composable
    fun tile(source: AppColorSource, modifier: Modifier) {
        ColorSourceTile(
            source = source,
            // Each in its own colours, whichever one is in use.
            colors = when (source) {
                AppColorSource.COVER -> cover.swatches.take(3).ifEmpty { listOf(cover.seed) }
                AppColorSource.SOLID -> listOf(steady)
                AppColorSource.CUSTOM -> listOf(own)
            },
            isSelected = selected == source,
            onClick = { onSelect(source) },
            modifier = modifier
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tile(AppColorSource.COVER, Modifier.weight(1f))
            tile(AppColorSource.SOLID, Modifier.weight(1f))
        }
        tile(AppColorSource.CUSTOM, Modifier.fillMaxWidth())
    }
}

@Composable
private fun ColorSourceTile(
    source: AppColorSource,
    colors: List<Color>,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val scheme = MaterialTheme.colorScheme
    SpringPressableSurface(
        onClick = onClick,
        color = if (isSelected) scheme.primaryContainer else scheme.surfaceContainerHighest,
        cornerRadius = 18.dp,
        modifier = modifier.testTag("color_source_${source.name.lowercase()}")
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .background(
                        Brush.horizontalGradient(if (colors.size > 1) colors else colors + colors),
                        RoundedCornerShape(9.dp)
                    )
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = source.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isSelected) scheme.onPrimaryContainer else scheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = scheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = source.description,
                style = MaterialTheme.typography.bodySmall,
                color = LocalContentColor.current.copy(alpha = 0.78f)
            )
        }
    }
}

/** The colour controls: where the colours come from, the palette made from them, and its contrast. */
@Composable
private fun ColourControls(
    settings: PlayerCustomizationSettings,
    onSetAppColorSource: (AppColorSource) -> Unit,
    look: LookActions
) {
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    val seedHex = if (settings.appColorSource == AppColorSource.CUSTOM) settings.colorSeedHex else LocalArtworkPalette.current.seedHex

    GroupLabel("Where the colours come from")
    ColorSourceChoice(selected = settings.appColorSource, seedHex = settings.colorSeedHex) { source ->
        if (source == AppColorSource.CUSTOM) pickerOpen = true else onSetAppColorSource(source)
    }
    GroupLabel("Palette")
    PaletteStyleTiles(
        selected = settings.paletteStyle,
        seedHex = seedHex,
        isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f,
        onSelect = look.setPaletteStyle
    )
    GroupLabel("Contrast")
    ContrastSlider(value = settings.contrast, onChange = look.setContrast)
    Text(
        text = "Shapes the colours made from your colour and from covers. Your $deviceWord's own colours stay as they are.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    if (pickerOpen) {
        ColourPickerSheet(
            initialHex = settings.colorSeedHex,
            onPick = {
                look.setColorSeed(it)
                pickerOpen = false
            },
            onDismiss = { pickerOpen = false },
            palette = settings.paletteStyle,
            contrast = settings.contrast
        )
    }
}

@Composable
internal fun GroupLabel(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.primary
)

/** The bar styles, each drawn as the bar it produces rather than named in a box. */
@Composable
private fun DockStyleTiles(selected: DockStyle, onSelect: (DockStyle) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DockStyle.entries.forEach { style ->
            val isSelected = selected == style
            SpringPressableSurface(
                onClick = { onSelect(style) },
                color = if (isSelected) scheme.primaryContainer else scheme.surfaceContainerHighest,
                cornerRadius = 18.dp,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dock_style_${style.name.lowercase()}")
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // A tiny page with its bar at the foot, drawn the way that style sits on it.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .background(scheme.surface, RoundedCornerShape(10.dp))
                            .padding(5.dp)
                    ) {
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(
                                Modifier
                                    .fillMaxWidth(0.8f)
                                    .height(3.dp)
                                    .background(scheme.onSurface.copy(alpha = 0.25f), RoundedCornerShape(2.dp))
                            )
                            Box(
                                Modifier
                                    .fillMaxWidth(0.6f)
                                    .height(3.dp)
                                    .background(scheme.onSurface.copy(alpha = 0.18f), RoundedCornerShape(2.dp))
                            )
                        }
                        if (style == DockStyle.FLOATING) {
                            // Two separate capsules lifted off the page.
                            Column(
                                modifier = Modifier.align(Alignment.BottomCenter),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth(0.92f)
                                        .height(11.dp)
                                        .background(scheme.surfaceContainerHighest, RoundedCornerShape(6.dp))
                                )
                                Box(
                                    Modifier
                                        .fillMaxWidth(0.92f)
                                        .height(11.dp)
                                        .background(scheme.surfaceContainerHighest, RoundedCornerShape(6.dp))
                                )
                            }
                        } else if (style == DockStyle.BALL) {
                            // The mini player with the ball beside it.
                            Row(
                                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(Modifier.weight(1f).height(11.dp).background(scheme.surfaceContainerHighest, RoundedCornerShape(6.dp)))
                                Box(Modifier.size(16.dp).background(scheme.secondaryContainer, CircleShape))
                            }
                        } else {
                            // One blended slab running edge to edge, the page fading under it.
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(25.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                scheme.surfaceContainer.copy(alpha = 0.35f),
                                                scheme.surfaceContainer.copy(alpha = 0.85f)
                                            )
                                        ),
                                        RoundedCornerShape(bottomStart = 7.dp, bottomEnd = 7.dp)
                                    )
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isSelected) scheme.onPrimaryContainer else scheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = scheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
    Text(selected.description, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
    }
}

/** Corner roundness, each shown as the corner it gives rather than as a word. */
@Composable
private fun CornerTiles(selected: CornerStylePreset, onSelect: (CornerStylePreset) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CornerStylePreset.entries.forEach { preset ->
            // The preset's own multiplier, so each tile really is the shape it sets.
            val radius = (18.dp * preset.scaleMultiplier).coerceIn(0.dp, 22.dp)
            ChoiceTile(
                label = preset.label.split(" ").first(),
                selected = selected == preset,
                testTag = "corner_preset_${preset.name.lowercase()}",
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelect(preset) }
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(7.dp)
                        .background(scheme.primary.copy(alpha = 0.85f), RoundedCornerShape(radius))
                )
            }
        }
    }
}

/**
 * Home layout: the rows Home shows, in order, and the ones it does not. Visible and hidden are two
 * named lists rather than one list with a divider, so it is clear which side a row is on and what
 * the switch will do to it. The whole thing lives inside a [CompactSettingsGroup], which is what
 * keeps eleven rows off the screen until they are wanted.
 */
@Composable
private fun HomeLayoutGroup(
    settings: PlayerCustomizationSettings,
    onSetHomeSections: (List<HomeSection>) -> Unit,
    onResetHomeSections: () -> Unit
) {
    val defaults = LocalStyleSpec.current.defaultHome
    val sections = settings.homeSections.ifEmpty { defaults }
    HomeLayoutEditor(
        sections = sections,
        isCustom = settings.homeSections.isNotEmpty(),
        onChange = onSetHomeSections,
        onReset = onResetHomeSections
    )
}

/**
 * The Appearance settings, as a short list of groups: theme, fonts, Home layout, the navigation
 * bar and corner roundness. Each group is collapsed to its current value and opens on a tap; the
 * one switch stays out in the open, where a switch belongs.
 *
 * Every setting here is the same state and the same callback as before: this is how they are
 * presented, not what they do.
 */
/** What the look controls change. Each reports one choice, which the settings store keeps. */
class LookActions(
    val setColorSeed: (String) -> Unit = {},
    val setPaletteStyle: (ThemePalette) -> Unit = {},
    val setContrast: (Float) -> Unit = {},
    val setArtShape: (ArtShape) -> Unit = {},
    val setRowArtShape: (ArtShape) -> Unit = {},
    val setArtBorder: (Boolean) -> Unit = {},
    val setStandardShapes: (Boolean) -> Unit = {},
    val setCardRows: (Boolean) -> Unit = {},
    val setCardTiles: (Boolean) -> Unit = {},
    val setShelfPlayButtons: (Boolean) -> Unit = {},
    val setNowPlayingRow: (NowPlayingRow) -> Unit = {},
    val setMonoBadges: (Boolean) -> Unit = {},
    val setEyebrows: (Boolean) -> Unit = {},
    val setMotionStyle: (MotionStyle) -> Unit = {},
    val setHeroLayout: (HeroLayout) -> Unit = {},
    val setHeroShapes: (HeroShapeSet) -> Unit = {},
    val setHeroVariety: (HeroVariety) -> Unit = {},
    val setHeroLast: (String) -> Unit = {},
    val setNavigationLayout: (NavigationLayout) -> Unit = {},
    val themeController: io.github.roggzuay.ondalune.ui.viewmodel.ThemeController? = null,
    val themeSnackbar: androidx.compose.material3.SnackbarHostState? = null,
    val pendingThemeUri: String? = null,
    val onThemeUriConsumed: () -> Unit = {}
)

fun SettingsStore.lookActions(
    themeController: io.github.roggzuay.ondalune.ui.viewmodel.ThemeController? = null,
    themeSnackbar: androidx.compose.material3.SnackbarHostState? = null,
    pendingThemeUri: String? = null,
    onThemeUriConsumed: () -> Unit = {}
) = LookActions(
    themeController = themeController,
    themeSnackbar = themeSnackbar,
    pendingThemeUri = pendingThemeUri,
    onThemeUriConsumed = onThemeUriConsumed,
    setColorSeed = ::setColorSeed,
    setPaletteStyle = ::setPaletteStyle,
    setContrast = ::setContrast,
    setArtShape = ::setArtShape,
    setRowArtShape = ::setRowArtShape,
    setArtBorder = ::setArtBorder,
    setStandardShapes = ::setStandardShapes,
    setCardRows = ::setCardRows,
    setCardTiles = ::setCardTiles,
    setShelfPlayButtons = ::setShelfPlayButtons,
    setNowPlayingRow = ::setNowPlayingRow,
    setMonoBadges = ::setMonoBadges,
    setEyebrows = ::setEyebrows,
    setMotionStyle = ::setMotionStyle,
    setHeroLayout = ::setHeroLayout,
    setHeroShapes = ::setHeroShapes,
    setHeroVariety = ::setHeroVariety,
    setHeroLast = ::setHeroLast,
    setNavigationLayout = ::setNavigationLayout
)

@Composable
fun AppearanceSettingsContent(
    settings: PlayerCustomizationSettings,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetAppColorSource: (AppColorSource) -> Unit,
    onSetHeaderFont: (AppFont) -> Unit,
    onSetBodyFont: (AppFont) -> Unit,
    onSetHomeSections: (List<HomeSection>) -> Unit,
    onResetHomeSections: () -> Unit,
    onSetDockStyle: (DockStyle) -> Unit,
    onSetHideMiniPlayerOnScroll: (Boolean) -> Unit,
    onSetCornerStylePreset: (CornerStylePreset) -> Unit,
    onSetPlayerBackgroundStyle: (PlayerBackgroundAnimationStyle) -> Unit,
    onSetHapticFeedback: (Boolean) -> Unit,
    look: LookActions,
    /** Home's shelves, whose mix the hero preview shows. */
    shelves: HomeShelves = HomeShelves()
) {
    val defaults = LocalStyleSpec.current.defaultHome
    val shownCount = settings.homeSections.ifEmpty { defaults }.size
    // Both on AUTO is the common case, and "Theme • Theme" says nothing: name it once instead.
    val fontSummary = if (settings.headerFont == AppFont.AUTO && settings.bodyFont == AppFont.AUTO) {
        "Follows the theme"
    } else {
        "${settings.headerFont.label} headings • ${settings.bodyFont.label} text"
    }

    val editor = LocalPageEditor.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        look.themeController?.let { controller ->
            io.github.roggzuay.ondalune.ui.screens.themes.ThemesRow(
                controller, settings, coverSeed = LocalArtworkPalette.current.seedHex, snackbar = look.themeSnackbar,
                pendingUri = look.pendingThemeUri, onUriConsumed = look.onThemeUriConsumed
            )
        }
        CompactSettingsGroup(
            title = "Theme",
            summary = "${settings.themeMode.label} • ${settings.appColorSource.label}",
            testTag = "group_theme"
        ) {
            ThemeModeTiles(selected = settings.themeMode, onSelect = onSetThemeMode)
            ColourControls(settings, onSetAppColorSource, look)
        }

        CompactSettingsGroup(
            title = "Home hero",
            summary = if (settings.heroVariety == HeroVariety.EACH_MIX) "A new style with each mix"
            else "${settings.heroLayout.label} • ${settings.heroShapes.label}",
            testTag = "group_hero"
        ) {
            HeroStyleControls(settings, shelves, look)
        }

        CompactSettingsGroup(
            title = "Fonts",
            summary = fontSummary,
            testTag = "group_fonts"
        ) {
            Text(
                text = "Headings",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            FontPicker("Headings", settings.headerFont, display = true, onSelect = onSetHeaderFont, tag = "font_header")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            Text(
                text = "Songs & text",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            FontPicker("Songs & text", settings.bodyFont, display = false, onSelect = onSetBodyFont, tag = "font_body")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            SettingsToggleRow(
                title = "Mono badges",
                subtitle = "Times, formats and counts in evenly spaced letters",
                checked = settings.monoBadges,
                onCheckedChange = look.setMonoBadges,
                testTag = "toggle_mono_badges"
            )
            SettingsToggleRow(
                title = "Small labels over titles",
                subtitle = "A short line above a page's heading that says what it is",
                checked = settings.eyebrows,
                onCheckedChange = look.setEyebrows,
                testTag = "toggle_eyebrows"
            )
        }

        CompactSettingsGroup(
            title = "Artwork",
            summary = "${settings.artShape.label} covers • ${settings.rowArtShape.label} in lists",
            testTag = "group_artwork"
        ) {
            GroupLabel("Cover shape")
            ArtShapeTiles(selected = settings.artShape, onSelect = look.setArtShape)
            GroupLabel("List cover shape")
            ArtShapeTiles(selected = settings.rowArtShape, onSelect = look.setRowArtShape, tagPrefix = "row_art")
            SettingsToggleRow(
                title = "Cover outline",
                subtitle = "A thin line round each cover, so dark ones stand off a dark page",
                checked = settings.artBorder,
                onCheckedChange = look.setArtBorder,
                testTag = "toggle_art_border"
            )
        }

        CompactSettingsGroup(
            title = "Lists",
            summary = "${settings.nowPlayingRow.label} playing row",
            testTag = "group_lists"
        ) {
            SettingsToggleRow(
                title = "Rows as cards",
                subtitle = "Each song in a list sits on its own card",
                checked = settings.cardRows,
                onCheckedChange = look.setCardRows,
                testTag = "toggle_card_rows"
            )
            SettingsToggleRow(
                title = "Tiles as cards",
                subtitle = "Each album in a grid sits on its own card",
                checked = settings.cardTiles,
                onCheckedChange = look.setCardTiles,
                testTag = "toggle_card_tiles"
            )
            SettingsToggleRow(
                title = "Play buttons on shelves",
                subtitle = "Start an album from its cover without opening it",
                checked = settings.shelfPlayButtons,
                onCheckedChange = look.setShelfPlayButtons,
                testTag = "toggle_shelf_play"
            )
            GroupLabel("Now playing row")
            NowPlayingRowTiles(selected = settings.nowPlayingRow, onSelect = look.setNowPlayingRow)
            if (editor != null) {
                GroupLabel("Song rows")
                SongRowControls(editor)
            }
        }

        CompactSettingsGroup(
            title = "Player background",
            summary = settings.playerBackgroundStyle.label,
            testTag = "group_player_background"
        ) {
            PlayerBackgroundTiles(
                selected = settings.playerBackgroundStyle,
                onSelect = onSetPlayerBackgroundStyle
            )
            Text(
                text = settings.playerBackgroundStyle.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        CompactSettingsGroup(
            title = "Home layout",
            summary = "$shownCount of ${HomeSection.entries.size} rows shown",
            testTag = "group_home_layout"
        ) {
            HomeLayoutGroup(
                settings = settings,
                onSetHomeSections = onSetHomeSections,
                onResetHomeSections = onResetHomeSections
            )
        }

        CompactSettingsGroup(
            title = "Navigation bar",
            summary = if (settings.navigationLayout == NavigationLayout.Default) settings.dockStyle.label
                else "${settings.dockStyle.label} • Your own order",
            testTag = "group_navigation_bar"
        ) {
            DockStyleTiles(selected = settings.dockStyle, onSelect = onSetDockStyle)
            NavigationLayoutEditor(settings.navigationLayout, look.setNavigationLayout)
            if (editor != null) NavigationControls(editor)
        }

        if (editor != null) {
            val pages = editor.pages
            if (isTabletDevice()) CompactSettingsGroup(
                title = "Tablet layout",
                summary = TabletDesk.of(pages.tablet)?.let { "${it.label} • ${it.description}" } ?: "Your own",
                testTag = "group_tablet"
            ) { TabletControls(editor) }
            CompactSettingsGroup(
                title = "Library page",
                summary = pages.library.tabs.joinToString(", ") { it.label },
                testTag = "group_library_page"
            ) { LibraryPageControls(editor) }
            CompactSettingsGroup(
                title = "Album pages",
                summary = "${pages.album.header.label} • ${pages.album.backdrop.label}",
                testTag = "group_album_page"
            ) { AlbumPageControls(editor) }
            CompactSettingsGroup(
                title = "Artist pages",
                summary = "Portrait ${pages.artist.headerHeight}% • ${pages.artist.parts.size} of ${ArtistPart.entries.size} parts",
                testTag = "group_artist_page"
            ) { ArtistPageControls(editor) }
            CompactSettingsGroup(
                title = "Taps and swipes",
                summary = "Tap: ${pages.actions.tap.label} • Opens on ${pages.actions.startPage.label}",
                testTag = "group_gestures"
            ) { GestureControls(editor) }
        }

        // A switch answers itself: it stays in the open rather than behind a row to tap.
        SettingsToggleRow(
            title = "Hide mini player while scrolling",
            subtitle = "Slides away as you scroll down a list and comes back as soon as you scroll up",
            checked = settings.hideMiniPlayerOnScroll,
            onCheckedChange = onSetHideMiniPlayerOnScroll,
            testTag = "toggle_hide_mini_player"
        )

        CompactSettingsGroup(
            title = "Corner roundness",
            summary = settings.cornerStylePreset.label,
            testTag = "group_corner_roundness"
        ) {
            CornerTiles(selected = settings.cornerStylePreset, onSelect = onSetCornerStylePreset)
            SettingsToggleRow(
                title = "Standard Material shapes",
                subtitle = "Plain rounded corners in place of Ondalune's own",
                checked = settings.standardShapes,
                onCheckedChange = look.setStandardShapes,
                testTag = "toggle_standard_shapes"
            )
        }

        CompactSettingsGroup(
            title = "Feel",
            summary = "${settings.motionStyle.label} motion • Haptics ${if (settings.hapticWobbleButtons) "on" else "off"}",
            testTag = "group_feel"
        ) {
            GroupLabel("Motion")
            MotionTiles(selected = settings.motionStyle, onSelect = look.setMotionStyle)
            SettingsToggleRow(
                title = "Haptics",
                subtitle = "A light tap you feel on buttons, play and pause, and when you drag the progress line",
                checked = settings.hapticWobbleButtons,
                onCheckedChange = onSetHapticFeedback,
                testTag = "toggle_haptics"
            )
        }
    }
}
