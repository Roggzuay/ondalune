package io.github.roggzuay.ondalune.ui.screens.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.Choice
import io.github.roggzuay.ondalune.data.model.ItemSize
import io.github.roggzuay.ondalune.data.model.PlayerBeside
import io.github.roggzuay.ondalune.data.model.SidePanel
import io.github.roggzuay.ondalune.data.model.SidebarList
import io.github.roggzuay.ondalune.data.model.SidebarStyle
import io.github.roggzuay.ondalune.data.model.TabletDesk
import io.github.roggzuay.ondalune.data.model.TabletNavPlace
import io.github.roggzuay.ondalune.data.model.TabletOptions
import io.github.roggzuay.ondalune.ui.screens.SettingsToggleRow

/** The parts of a tablet's screen that can be arranged, as the map shows them. */
internal enum class DeskPart(override val key: String, override val label: String) : Choice {
    NAVIGATION("navigation", "Navigation"),
    PANEL("panel", "Side panel"),
    PAGES("pages", "Pages"),
    PLAYER("player", "Player")
}

@Composable
internal fun TabletControls(editor: PageEditor) {
    val desk = editor.pages.tablet
    val onRight = editor.pages.nav.railOnRight
    val window = LocalConfiguration.current.screenWidthDp
    var part by rememberSaveable { mutableStateOf(DeskPart.NAVIGATION) }
    fun set(change: TabletOptions) = editor.set { it.copy(tablet = change) }

    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val current = TabletDesk.of(desk)
        TabletDesk.entries.forEach { ready -> DeskTile(ready, onRight, ready == current) { set(ready.options) } }
    }
    Text("Tap a part of the screen to change it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    DeskMap(desk, onRight, part, { part = it }, Modifier.widthIn(max = 460.dp).fillMaxWidth().testTag("desk_map"))
    ChoiceChips("Change", DeskPart.entries, part, "desk_part") { part = it }

    when (part) {
        DeskPart.NAVIGATION -> {
            ChoiceChips("Where the bar stands", TabletNavPlace.entries, desk.navPlace, "tablet_nav_place") { set(desk.copy(navPlace = it)) }
            if (desk.navPlace == TabletNavPlace.BOTTOM) Note("It uses the bar you picked under Navigation bar, the Ball too.")
            else {
                NarrowNote(window, "The sidebar")
                ChoiceChips("Sidebar", SidebarStyle.entries, desk.sidebarStyle, "tablet_sidebar_style") { set(desk.copy(sidebarStyle = it)) }
                ChoiceChips("Under the pages", SidebarList.entries, desk.sidebarList, "tablet_sidebar_list") { set(desk.copy(sidebarList = it)) }
                NumberSlider("Sidebar width", desk.sidebarWidth, TabletOptions.SidebarWidths, "tablet_sidebar_width", { "$it dp" }) { set(desk.copy(sidebarWidth = it)) }
                SettingsToggleRow("Folded to icons", "Swiping the sidebar does this too", !desk.sidebarOpen, { set(desk.copy(sidebarOpen = !it)) }, "toggle_tablet_folded")
                SettingsToggleRow("Sidebar on the right", "The side panel then stands on the left", onRight, { right -> editor.set { it.copy(nav = it.nav.copy(railOnRight = right)) } }, "toggle_tablet_right")
            }
        }
        DeskPart.PANEL -> {
            ChoiceChips("Beside the page", SidePanel.entries, desk.panel, "tablet_panel_choice") { set(desk.copy(panel = it)) }
            if (desk.panel != SidePanel.NONE) {
                NumberSlider("Panel width", desk.panelWidth, TabletOptions.PanelWidths, "tablet_panel_width", { "$it dp" }) { set(desk.copy(panelWidth = it)) }
                val side = if (desk.navPlace == TabletNavPlace.BOTTOM) 0f else if (desk.sidebarOpen) desk.sidebarWidth.toFloat() else TabletOptions.FoldedSidebar.toFloat()
                if (window < TabletOptions.MinWindow) NarrowNote(window, "The side panel")
                else if (!desk.panelFits(window.toFloat(), side)) Note("The page would get too narrow, so the panel stays away. Fold the sidebar, or make either of them narrower.")
                else Note("It comes out once a song plays, on every page but Settings.")
            }
        }
        DeskPart.PAGES -> {
            TileSliders(editor, "tablet")
            SettingsToggleRow("Album beside its songs", "The cover and its buttons stay while the songs scroll", desk.albumSplit, { set(desk.copy(albumSplit = it)) }, "toggle_album_split")
            if (desk.albumSplit) {
                NarrowNote(window, "The album beside its songs")
                NumberSlider("Room for the album", desk.splitWidth, TabletOptions.SplitWidths, "tablet_split_width", { "$it%" }) { set(desk.copy(splitWidth = it)) }
            }
        }
        DeskPart.PLAYER -> {
            ChoiceChips("Beside the cover, tablet sideways", PlayerBeside.entries, desk.playerBeside, "tablet_player_beside") { set(desk.copy(playerBeside = it)) }
            ChoiceChips("Cover size", ItemSize.entries, desk.playerCover, "tablet_player_cover") { set(desk.copy(playerCover = it)) }
            SettingsToggleRow("Cover on the right", "The lyrics or the queue then stand on the left", desk.playerCoverRight, { set(desk.copy(playerCoverRight = it)) }, "toggle_cover_right")
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton({ set(TabletOptions()) }, Modifier.testTag("reset_tablet"), enabled = desk != TabletOptions()) { Text("Reset tablet layout") }
    }
}

@Composable
private fun Note(text: String) = Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("desk_note"))

@Composable
private fun NarrowNote(window: Int, what: String) {
    if (window < TabletOptions.MinWindow) Note("$what needs a wider screen than this. Turn the tablet sideways to see it.")
}

@Composable
private fun DeskTile(desk: TabletDesk, onRight: Boolean, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier
            .width(172.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) scheme.secondaryContainer else scheme.surfaceContainerHigh)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp)
            .testTag("desk_${desk.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        DeskMap(desk.options, onRight, null, null, Modifier.fillMaxWidth())
        Text(desk.label, style = MaterialTheme.typography.titleSmall, color = if (selected) scheme.onSecondaryContainer else scheme.onSurface)
        Text(desk.description, style = MaterialTheme.typography.bodySmall, color = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant)
    }
}

/**
 * The tablet's screen drawn small, in the proportions of a 1280 dp one. With [onPick], its parts
 * can be tapped; a panel that isn't there leaves a thin outline to tap.
 */
@Composable
internal fun DeskMap(desk: TabletOptions, onRight: Boolean, part: DeskPart?, onPick: ((DeskPart) -> Unit)?, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val block = RoundedCornerShape(5.dp)
    @Composable
    fun Modifier.piece(of: DeskPart, color: Color, filled: Boolean = true): Modifier = this
        .clip(block)
        .background(if (!filled) Color.Transparent else if (part == of) scheme.primary else color)
        .then(if (part == of || !filled) Modifier.border(1.dp, if (part == of) scheme.primary else scheme.outline, block) else Modifier)
        .then(if (onPick != null) Modifier.clickable(onClickLabel = of.label) { onPick(of) }.testTag("map_${of.key}") else Modifier)

    Box(modifier.aspectRatio(1.6f).clip(RoundedCornerShape(12.dp)).background(scheme.surface).border(1.dp, scheme.outlineVariant, RoundedCornerShape(12.dp)).padding(6.dp)) {
        if (part == DeskPart.PLAYER) {
            PlayerMap(desk)
            return@Box
        }
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                val bar: @Composable RowScope.() -> Unit = {
                    if (desk.navPlace == TabletNavPlace.SIDE) Box(
                        Modifier.weight(if (desk.sidebarOpen) desk.sidebarWidth.toFloat() else TabletOptions.FoldedSidebar.toFloat())
                            .fillMaxHeight()
                            .piece(DeskPart.NAVIGATION, if (desk.sidebarStyle == SidebarStyle.GLASS) scheme.secondaryContainer else scheme.surfaceContainerHighest)
                    )
                }
                val panel: @Composable RowScope.() -> Unit = {
                    val there = desk.panel != SidePanel.NONE
                    if (there || onPick != null) Box(
                        Modifier.weight(if (there) desk.panelWidth.toFloat() else 70f).fillMaxHeight().piece(DeskPart.PANEL, scheme.tertiaryContainer, there)
                    )
                }
                if (onRight) panel() else bar()
                Box(Modifier.weight(700f).fillMaxHeight().piece(DeskPart.PAGES, scheme.surfaceContainerHigh).padding(5.dp)) {
                    PageMap(desk, if (part == DeskPart.PAGES) scheme.onPrimary else scheme.outline)
                }
                if (onRight) bar() else panel()
            }
            if (desk.navPlace == TabletNavPlace.BOTTOM) Box(
                Modifier.align(Alignment.CenterHorizontally).width(96.dp).height(if (onPick != null) 18.dp else 9.dp).piece(DeskPart.NAVIGATION, scheme.secondaryContainer)
            )
        }
    }
}

/** Tiles as many as chosen, or an album beside its songs. */
@Composable
private fun PageMap(desk: TabletOptions, ink: Color) {
    val faint = ink.copy(alpha = 0.45f)
    if (desk.albumSplit) Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.weight(desk.splitWidth.toFloat()).aspectRatio(1f).background(faint, RoundedCornerShape(4.dp)))
        Column(Modifier.weight(100f - desk.splitWidth), verticalArrangement = Arrangement.spacedBy(4.dp)) { repeat(4) { Line(faint) } }
    } else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val across = desk.columnsLandscape.takeIf { it > 0 } ?: 6
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(across) { Box(Modifier.weight(1f).aspectRatio(1f).background(faint, RoundedCornerShape(3.dp))) }
            }
        }
    }
}

@Composable
private fun ColumnScope.Line(color: Color) = Box(Modifier.fillMaxWidth().height(4.dp).background(color, RoundedCornerShape(2.dp)))

@Composable
private fun PlayerMap(desk: TabletOptions) = Row(
    Modifier.fillMaxSize().testTag("map_player"),
    horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
    verticalAlignment = Alignment.CenterVertically
) {
    val scheme = MaterialTheme.colorScheme
    val cover: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(96.dp * desk.playerCover.factor).background(scheme.primary, RoundedCornerShape(10.dp)))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { repeat(3) { Box(Modifier.size(9.dp).background(scheme.onSurfaceVariant, RoundedCornerShape(5.dp))) } }
        }
    }
    if (!desk.playerCoverRight) cover()
    Column(Modifier.width(110.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        val ink = if (desk.playerBeside == PlayerBeside.QUEUE) scheme.tertiary else scheme.outlineVariant
        repeat(5) { Line(ink) }
    }
    if (desk.playerCoverRight) cover()
}
