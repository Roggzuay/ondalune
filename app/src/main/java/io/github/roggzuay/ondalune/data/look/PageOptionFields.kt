package io.github.roggzuay.ondalune.data.look

import io.github.roggzuay.ondalune.data.model.*
import org.json.JSONObject
import org.json.JSONTokener

/** The tables. Adding an option to a page is one line here, plus the control that sets it. */
object PageOptionFields {
    val Nav = OptionGroup("nav", NavOptions(), listOf(
        OptionField("labels", ChoiceType(NavLabels.entries), { it.labels }, { o, v -> o.copy(labels = v) }),
        OptionField("transparency", WholeType(0..100), { it.transparency }, { o, v -> o.copy(transparency = v) }),
        OptionField("railOnRight", FlagType, { it.railOnRight }, { o, v -> o.copy(railOnRight = v) }),
        OptionField("searchButton", FlagType, { it.searchButton }, { o, v -> o.copy(searchButton = v) })
    ))
    val Lists = OptionGroup("lists", ListOptions(), listOf(
        OptionField("lines", WholeType(1..3), { it.lines }, { o, v -> o.copy(lines = v) }),
        OptionField("detail", ChoiceType(RowDetail.entries), { it.detail }, { o, v -> o.copy(detail = v) }),
        OptionField("secondDetail", ChoiceType(RowDetail.entries), { it.secondDetail }, { o, v -> o.copy(secondDetail = v) }),
        OptionField("coverSize", ChoiceType(ItemSize.entries), { it.coverSize }, { o, v -> o.copy(coverSize = v) }),
        OptionField("heart", FlagType, { it.heart }, { o, v -> o.copy(heart = v) }),
        OptionField("offlineBadge", FlagType, { it.offlineBadge }, { o, v -> o.copy(offlineBadge = v) }),
        OptionField("centreTiles", FlagType, { it.centreTiles }, { o, v -> o.copy(centreTiles = v) }),
        OptionField("counts", FlagType, { it.counts }, { o, v -> o.copy(counts = v) })
    ))
    private val Row = OptionGroup("row", HomeRow(), listOf(
        OptionField("items", WholeType(HomeRow.Items), { it.items }, { o, v -> o.copy(items = v) }),
        OptionField("size", ChoiceType(ItemSize.entries), { it.size }, { o, v -> o.copy(size = v) })
    ))
    val QuickActions = OrderType(HomeAction.entries, 1..6)
    val Home = OptionGroup("home", HomeOptions(), listOf(
        OptionField("rows", MapType(HomeRow.Sections.associateWith(LookNames.HomeSections::getValue), Row, HomeRow::defaultFor),
            { it.rows }, { o, v -> o.copy(rows = v) }),
        OptionField("quickActions", QuickActions, { it.quickActions }, { o, v -> o.copy(quickActions = v) })
    ))
    val LibraryTabs = OrderType(LibraryShortcut.entries, 1..LibraryShortcut.entries.size, LibraryShortcut.entries.filter { it.isList })
    val Library = OptionGroup("library", LibraryOptions(), listOf(
        OptionField("tabs", LibraryTabs, { it.tabs }, { o, v -> o.copy(tabs = v) }),
        OptionField("columnsPortrait", WholeType(0..6), { it.columnsPortrait }, { o, v -> o.copy(columnsPortrait = v) }),
        OptionField("columnsLandscape", WholeType(0..10), { it.columnsLandscape }, { o, v -> o.copy(columnsLandscape = v) }),
        OptionField("spacing", ChoiceType(ItemSpacing.entries), { it.spacing }, { o, v -> o.copy(spacing = v) })
    ))
    val Album = OptionGroup("album", AlbumPageOptions(), listOf(
        OptionField("header", ChoiceType(AlbumHeader.entries), { it.header }, { o, v -> o.copy(header = v) }),
        OptionField("coverSize", ChoiceType(ItemSize.entries), { it.coverSize }, { o, v -> o.copy(coverSize = v) }),
        OptionField("titlePlace", ChoiceType(TitlePlace.entries), { it.titlePlace }, { o, v -> o.copy(titlePlace = v) }),
        OptionField("boldTitle", FlagType, { it.boldTitle }, { o, v -> o.copy(boldTitle = v) }),
        OptionField("backdrop", ChoiceType(AlbumBackdrop.entries), { it.backdrop }, { o, v -> o.copy(backdrop = v) }),
        OptionField("dim", WholeType(0..100), { it.dim }, { o, v -> o.copy(dim = v) }),
        OptionField("favouriteButton", FlagType, { it.favouriteButton }, { o, v -> o.copy(favouriteButton = v) }),
        OptionField("numbers", FlagType, { it.numbers }, { o, v -> o.copy(numbers = v) })
    ))
    val ArtistParts = OrderType(ArtistPart.entries, 1..ArtistPart.entries.size)
    val Artist = OptionGroup("artist", ArtistPageOptions(), listOf(
        OptionField("headerHeight", WholeType(60..130), { it.headerHeight }, { o, v -> o.copy(headerHeight = v) }),
        OptionField("titlePlace", ChoiceType(TitlePlace.entries), { it.titlePlace }, { o, v -> o.copy(titlePlace = v) }),
        OptionField("boldTitle", FlagType, { it.boldTitle }, { o, v -> o.copy(boldTitle = v) }),
        OptionField("parts", ArtistParts, { it.parts }, { o, v -> o.copy(parts = v) })
    ))
    /** Saved like the rest, but with no part in a theme. */
    val Actions = OptionGroup("actions", ActionOptions(), listOf(
        OptionField("tap", ChoiceType(TapAction.entries), { it.tap }, { o, v -> o.copy(tap = v) }),
        OptionField("longPress", ChoiceType(LongPressAction.entries), { it.longPress }, { o, v -> o.copy(longPress = v) }),
        OptionField("swipeRight", ChoiceType(SwipeAction.entries), { it.swipeRight }, { o, v -> o.copy(swipeRight = v) }),
        OptionField("swipeLeft", ChoiceType(SwipeAction.entries), { it.swipeLeft }, { o, v -> o.copy(swipeLeft = v) }),
        OptionField("expandPlayer", FlagType, { it.expandPlayer }, { o, v -> o.copy(expandPlayer = v) }),
        OptionField("startPage", ChoiceType(StartPage.entries), { it.startPage }, { o, v -> o.copy(startPage = v) })
    ))

    /** A tablet's arrangement: saved like the rest, and like the actions with no part in a theme. */
    val Tablet = OptionGroup("tablet", TabletOptions(), listOf(
        OptionField("navPlace", ChoiceType(TabletNavPlace.entries), { it.navPlace }, { o, v -> o.copy(navPlace = v) }),
        OptionField("sidebarStyle", ChoiceType(SidebarStyle.entries), { it.sidebarStyle }, { o, v -> o.copy(sidebarStyle = v) }),
        OptionField("sidebarWidth", WholeType(TabletOptions.SidebarWidths), { it.sidebarWidth }, { o, v -> o.copy(sidebarWidth = v) }),
        OptionField("sidebarOpen", FlagType, { it.sidebarOpen }, { o, v -> o.copy(sidebarOpen = v) }),
        OptionField("sidebarList", ChoiceType(SidebarList.entries), { it.sidebarList }, { o, v -> o.copy(sidebarList = v) }),
        OptionField("panel", ChoiceType(SidePanel.entries), { it.panel }, { o, v -> o.copy(panel = v) }),
        OptionField("panelWidth", WholeType(TabletOptions.PanelWidths), { it.panelWidth }, { o, v -> o.copy(panelWidth = v) }),
        OptionField("columnsPortrait", WholeType(TabletOptions.AutomaticTiles..10), { it.columnsPortrait }, { o, v -> o.copy(columnsPortrait = v) }),
        OptionField("columnsLandscape", WholeType(TabletOptions.AutomaticTiles..14), { it.columnsLandscape }, { o, v -> o.copy(columnsLandscape = v) }),
        OptionField("albumSplit", FlagType, { it.albumSplit }, { o, v -> o.copy(albumSplit = v) }),
        OptionField("splitWidth", WholeType(TabletOptions.SplitWidths), { it.splitWidth }, { o, v -> o.copy(splitWidth = v) }),
        OptionField("playerBeside", ChoiceType(PlayerBeside.entries), { it.playerBeside }, { o, v -> o.copy(playerBeside = v) }),
        OptionField("playerCoverRight", FlagType, { it.playerCoverRight }, { o, v -> o.copy(playerCoverRight = v) }),
        OptionField("playerCover", ChoiceType(ItemSize.entries), { it.playerCover }, { o, v -> o.copy(playerCover = v) })
    ))

    /** The groups a theme may hold. */
    val Themed: List<OptionGroup<*>> = listOf(Nav, Lists, Home, Library, Album, Artist)

    fun encode(pages: PageOptions): String = JSONObject().apply {
        fun <G : Any> add(group: OptionGroup<G>, value: G) {
            group.changes(value).takeIf { it.length() > 0 }?.let { put(group.key, it) }
        }
        add(Nav, pages.nav); add(Lists, pages.lists); add(Home, pages.home); add(Library, pages.library)
        add(Album, pages.album); add(Artist, pages.artist); add(Actions, pages.actions); add(Tablet, pages.tablet)
    }.toString()

    fun decode(saved: String?): PageOptions {
        if (saved.isNullOrBlank()) return PageOptions()
        val root = runCatching { JSONTokener(saved).nextValue() as? JSONObject }.getOrNull() ?: return PageOptions()
        fun <G : Any> read(group: OptionGroup<G>): G = group.read(root.optJSONObject(group.key))
        return PageOptions(read(Nav), read(Lists), read(Home), read(Library), read(Album), read(Artist), read(Actions), read(Tablet))
    }
}
