package io.github.roggzuay.ondalune.data.model

/** One answer of a setting: [key] is what is saved and what theme files hold, so it never changes. */
interface Choice {
    val key: String
    val label: String
}

enum class NavLabels(override val key: String, override val label: String) : Choice {
    ALWAYS("always", "Always"),
    SELECTED("selected", "Current page"),
    NEVER("never", "Icons only")
}

/** One fact about a song that a row can show. */
enum class RowDetail(override val key: String, override val label: String) : Choice {
    NONE("none", "Nothing"),
    DURATION("duration", "Length"),
    PLAYS("plays", "Plays"),
    YEAR("year", "Year"),
    GENRE("genre", "Genre"),
    BPM("bpm", "BPM"),
    KEY("key", "Key"),
    TRACK_NUMBER("trackNumber", "Track number"),
    ALBUM("album", "Album")
}

enum class ItemSize(override val key: String, override val label: String, val factor: Float) : Choice {
    SMALL("small", "Small", 0.78f),
    NORMAL("normal", "Normal", 1f),
    LARGE("large", "Large", 1.3f)
}

enum class ItemSpacing(override val key: String, override val label: String, val factor: Float) : Choice {
    TIGHT("tight", "Tight", 0.4f),
    NORMAL("normal", "Normal", 1f),
    AIRY("airy", "Airy", 1.8f)
}

enum class TitlePlace(override val key: String, override val label: String) : Choice {
    START("start", "Side"),
    CENTRE("centre", "Centre")
}

/** What stands in the row at the top of Library: its own lists, and pages that can live there too. */
enum class LibraryShortcut(override val key: String, override val label: String, val isList: Boolean) : Choice {
    ALBUMS("albums", "Albums", true),
    GENRES("genres", "Genres", true),
    FOLDERS("folders", "Folders", true),
    SONGS("songs", "Songs", true),
    ARTISTS("artists", "Artists", false),
    PLAYLISTS("playlists", "Playlists", false),
    FAVOURITES("favourites", "Favourites", false)
}

/** The round shortcuts of Home's Quick actions row. */
enum class HomeAction(override val key: String, override val label: String) : Choice {
    HISTORY("history", "History"),
    LAST_ADDED("lastAdded", "Last added"),
    MOST_PLAYED("mostPlayed", "Most played"),
    SHUFFLE("shuffle", "Shuffle"),
    MAKE_MIX("makeMix", "Make a mix"),
    FAVOURITES("favourites", "Favourites"),
    REDISCOVER("rediscover", "Rediscover"),
    RECENT_ALBUMS("recentAlbums", "Recent albums")
}

enum class AlbumHeader(override val key: String, override val label: String, val description: String, val usualTitle: TitlePlace) : Choice {
    CARD("card", "Card", "Words beside the cover", TitlePlace.START),
    POSTER("poster", "Poster", "A big cover with the title under it", TitlePlace.CENTRE),
    BANNER("banner", "Banner", "The cover edge to edge, the title on it", TitlePlace.START)
}

enum class AlbumBackdrop(override val key: String, override val label: String) : Choice {
    BLUR("blur", "Blurred cover"),
    SHARP("sharp", "Sharp cover"),
    PLAIN("plain", "Plain")
}

enum class ArtistPart(override val key: String, override val label: String) : Choice {
    LATEST("latest", "Latest release"),
    POPULAR("popular", "Popular"),
    ALBUMS("albums", "Albums"),
    SINGLES("singles", "Singles & EPs"),
    SIMILAR("similar", "Similar artists"),
    ABOUT("about", "About")
}

enum class SwipeAction(override val key: String, override val label: String) : Choice {
    NONE("none", "Nothing"),
    FAVOURITE("favourite", "Favourite"),
    PLAY_NEXT("playNext", "Play next"),
    QUEUE("queue", "Add to queue"),
    DOWNLOAD("download", "Download")
}

enum class TapAction(override val key: String, override val label: String) : Choice {
    PLAY("play", "Play"),
    PLAY_NEXT("playNext", "Play next"),
    QUEUE("queue", "Add to queue"),
    OPTIONS("options", "Show options")
}

enum class LongPressAction(override val key: String, override val label: String) : Choice {
    OPTIONS("options", "Show options"),
    SELECT("select", "Select songs")
}

enum class StartPage(override val key: String, override val label: String) : Choice {
    HOME("home", "Home"),
    LIBRARY("library", "Library"),
    FAVOURITES("favourites", "Favourites"),
    PLAYLISTS("playlists", "Playlists"),
    ARTISTS("artists", "Artists")
}

data class NavOptions(
    val labels: NavLabels = NavLabels.ALWAYS,
    /** 0 = solid, 40 = Ondalune's own glass, 100 = clear. */
    val transparency: Int = 40,
    val railOnRight: Boolean = false,
    val searchButton: Boolean = true
)

data class ListOptions(
    /** Lines of text in a song row: the title, then the artist, then the details. */
    val lines: Int = 3,
    val detail: RowDetail = RowDetail.DURATION,
    val secondDetail: RowDetail = RowDetail.PLAYS,
    val coverSize: ItemSize = ItemSize.NORMAL,
    val heart: Boolean = true,
    val offlineBadge: Boolean = true,
    val centreTiles: Boolean = false,
    val counts: Boolean = true
)

/** How one row of Home looks. */
data class HomeRow(val items: Int = 12, val size: ItemSize = ItemSize.NORMAL) {
    companion object {
        val Items = 4..30
        /** Rows made of cards or portraits; the others have nothing to count or resize. */
        val Sections = listOf(
            HomeSection.MIXES, HomeSection.JUMP_BACK_IN, HomeSection.RECENTLY_ADDED, HomeSection.FAVOURITE_TRACKS,
            HomeSection.MOST_PLAYED, HomeSection.TOP_ARTISTS, HomeSection.RECENTLY_PLAYED, HomeSection.REDISCOVER,
            HomeSection.SOUND_PROFILES
        )
        fun defaultFor(section: HomeSection) = HomeRow(items = if (section == HomeSection.TOP_ARTISTS) 15 else 12)
    }
}

data class HomeOptions(
    val rows: Map<HomeSection, HomeRow> = emptyMap(),
    val quickActions: List<HomeAction> = listOf(
        HomeAction.HISTORY, HomeAction.LAST_ADDED, HomeAction.MOST_PLAYED, HomeAction.SHUFFLE, HomeAction.MAKE_MIX
    )
) {
    fun row(section: HomeSection): HomeRow = rows[section] ?: HomeRow.defaultFor(section)

    /** Only rows that differ from the usual are kept. */
    fun with(section: HomeSection, row: HomeRow): HomeOptions =
        copy(rows = if (row == HomeRow.defaultFor(section)) rows - section else rows + (section to row))
}

data class LibraryOptions(
    val tabs: List<LibraryShortcut> = LibraryShortcut.entries.filter { it.isList },
    /** Tiles side by side; 0 = as many as suit the width. */
    val columnsPortrait: Int = 0,
    val columnsLandscape: Int = 0,
    val spacing: ItemSpacing = ItemSpacing.NORMAL
) {
    /** Never shrinks a tile under 64 dp, whatever was asked for. */
    fun columns(widthDp: Float, landscape: Boolean): Int {
        val asked = if (landscape) columnsLandscape else columnsPortrait
        if (asked > 0) return asked.coerceAtMost((widthDp / 64f).toInt().coerceAtLeast(1))
        return when {
            widthDp >= 900f -> 6
            widthDp >= 580f -> 4
            else -> 3
        }
    }
}

data class AlbumPageOptions(
    val header: AlbumHeader = AlbumHeader.CARD,
    val coverSize: ItemSize = ItemSize.NORMAL,
    val titlePlace: TitlePlace = TitlePlace.START,
    val boldTitle: Boolean = false,
    val backdrop: AlbumBackdrop = AlbumBackdrop.BLUR,
    /** How much the page dims its cover: 50 is Ondalune's own. */
    val dim: Int = 50,
    val favouriteButton: Boolean = false,
    /** Track numbers in the list; off, each row shows the cover. */
    val numbers: Boolean = true
) {
    /** The title goes where [next] usually has it, unless it was moved by hand. */
    fun with(next: AlbumHeader): AlbumPageOptions =
        copy(header = next, titlePlace = if (titlePlace == header.usualTitle) next.usualTitle else titlePlace)
}

data class ArtistPageOptions(
    /** Percent of the usual portrait height. */
    val headerHeight: Int = 100,
    val titlePlace: TitlePlace = TitlePlace.START,
    val boldTitle: Boolean = true,
    val parts: List<ArtistPart> = ArtistPart.entries
)

/** What gestures do. Habits, not looks: never part of a theme. */
data class ActionOptions(
    val tap: TapAction = TapAction.PLAY,
    val longPress: LongPressAction = LongPressAction.OPTIONS,
    val swipeRight: SwipeAction = SwipeAction.FAVOURITE,
    val swipeLeft: SwipeAction = SwipeAction.PLAY_NEXT,
    /** Open the full player when a song or album starts from a tap. */
    val expandPlayer: Boolean = false,
    val startPage: StartPage = StartPage.HOME
)

enum class TabletNavPlace(override val key: String, override val label: String) : Choice {
    SIDE("side", "Beside the page"),
    BOTTOM("bottom", "At the bottom")
}

enum class SidebarStyle(override val key: String, override val label: String) : Choice {
    PLAIN("plain", "On the page"),
    GLASS("glass", "Floating glass")
}

/** What the sidebar lists under its pages. */
enum class SidebarList(override val key: String, override val label: String) : Choice {
    NONE("none", "Nothing"),
    PLAYLISTS("playlists", "Playlists"),
    ALBUMS("albums", "Recent albums")
}

/** What stands beside the page, opposite the sidebar. */
enum class SidePanel(override val key: String, override val label: String) : Choice {
    NONE("none", "Nothing"),
    PLAYER("player", "Now playing"),
    QUEUE("queue", "Up next"),
    LYRICS("lyrics", "Lyrics")
}

enum class PlayerBeside(override val key: String, override val label: String) : Choice {
    LYRICS("lyrics", "Lyrics, when open"),
    QUEUE("queue", "Up next")
}

/** How a tablet's screen is arranged. It belongs to the device, so it is never part of a theme. */
data class TabletOptions(
    val navPlace: TabletNavPlace = TabletNavPlace.SIDE,
    val sidebarStyle: SidebarStyle = SidebarStyle.PLAIN,
    val sidebarWidth: Int = 232,
    val sidebarOpen: Boolean = true,
    val sidebarList: SidebarList = SidebarList.NONE,
    val panel: SidePanel = SidePanel.NONE,
    val panelWidth: Int = 340,
    /** Tiles side by side in Library; 0 = as Library's own setting says, [AutomaticTiles] = as many as fit. */
    val columnsPortrait: Int = 0,
    val columnsLandscape: Int = 0,
    /** An album's cover and buttons stay beside its songs. */
    val albumSplit: Boolean = false,
    /** Percent of the page the album's side takes. */
    val splitWidth: Int = 38,
    val playerBeside: PlayerBeside = PlayerBeside.LYRICS,
    val playerCoverRight: Boolean = false,
    val playerCover: ItemSize = ItemSize.NORMAL
) {
    /** The panel never leaves the page under [MinPage] dp: then it steps aside. */
    fun panelFits(windowDp: Float, sidebarDp: Float): Boolean =
        panel != SidePanel.NONE && windowDp >= MinWindow && windowDp - sidebarDp - panelWidth >= MinPage

    /** The number to go by in [landscape] or upright, where Library's own setting says [library]. 0 = as many as fit. */
    fun tiles(landscape: Boolean, library: LibraryOptions): Int {
        val own = if (landscape) columnsLandscape else columnsPortrait
        return if (own == 0) (if (landscape) library.columnsLandscape else library.columnsPortrait) else own.coerceAtLeast(0)
    }

    companion object {
        /** Chosen on the tablet, so it stands even where Library's setting has a number for the phone. */
        const val AutomaticTiles = -1
        const val MinWindow = 840f
        const val MinPage = 480f
        const val FoldedSidebar = 88
        val SidebarWidths = 200..320
        val PanelWidths = 280..440
        val SplitWidths = 30..50
    }
}

/** A whole arrangement in one tap. Folding the sidebar by hand doesn't leave it. */
enum class TabletDesk(val label: String, val description: String, val options: TabletOptions) {
    CLASSIC("Classic", "Sidebar and page", TabletOptions()),
    STUDIO("Studio", "Playlists, page and the queue", TabletOptions(
        sidebarStyle = SidebarStyle.GLASS, sidebarList = SidebarList.PLAYLISTS, panel = SidePanel.QUEUE, albumSplit = true, playerBeside = PlayerBeside.QUEUE
    )),
    GALLERY("Gallery", "Covers wall to wall", TabletOptions(
        navPlace = TabletNavPlace.BOTTOM, columnsPortrait = 4, columnsLandscape = 6, albumSplit = true, splitWidth = 46, playerCover = ItemSize.LARGE
    )),
    LISTENING("Listening", "The song and its lyrics stay out", TabletOptions(
        sidebarOpen = false, panel = SidePanel.PLAYER, panelWidth = 400, playerCoverRight = true
    ));

    companion object {
        fun of(options: TabletOptions): TabletDesk? = entries.firstOrNull { it.options.copy(sidebarOpen = options.sidebarOpen) == options }
    }
}

/** Everything a page can be told about itself. Untouched, every page looks as Ondalune made it. */
data class PageOptions(
    val nav: NavOptions = NavOptions(),
    val lists: ListOptions = ListOptions(),
    val home: HomeOptions = HomeOptions(),
    val library: LibraryOptions = LibraryOptions(),
    val album: AlbumPageOptions = AlbumPageOptions(),
    val artist: ArtistPageOptions = ArtistPageOptions(),
    val actions: ActionOptions = ActionOptions(),
    val tablet: TabletOptions = TabletOptions()
)
