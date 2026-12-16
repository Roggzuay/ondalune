package io.github.roggzuay.ondalune.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import io.github.roggzuay.ondalune.data.model.NavigationLayout

/** Everything the navigation bar can show; the same names and icons wherever they appear. */
val NavigationEntries: Map<String, ExpressiveNavItem<String>> = listOf(
    ExpressiveNavItem("home", "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_tab_home"),
    ExpressiveNavItem("library", "Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_tab_library"),
    ExpressiveNavItem("favourites", "Favourites", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, "nav_tab_favourites"),
    ExpressiveNavItem("playlists", "Playlists", Icons.AutoMirrored.Filled.QueueMusic, Icons.AutoMirrored.Outlined.QueueMusic, "nav_tab_playlists"),
    ExpressiveNavItem("artists", "Artists", Icons.Filled.Person, Icons.Outlined.Person, "nav_tab_artists"),
    ExpressiveNavItem(NavigationLayout.Search, "Search", Icons.Filled.Search, Icons.Outlined.Search, "nav_tab_search"),
    ExpressiveNavItem(NavigationLayout.Settings, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_tab_settings")
).associateBy { it.id }

fun NavigationLayout.entries(): List<ExpressiveNavItem<String>> = sanitized().ids.map(NavigationEntries::getValue)

/** Music pages the bar leaves out. Library lists them, so nothing becomes unreachable. */
fun NavigationLayout.pagesInLibrary(): List<ExpressiveNavItem<String>> = sanitized().ids.let { shown ->
    listOf("favourites", "playlists", "artists").filter { it !in shown }.map(NavigationEntries::getValue)
}

/** The entry to light up for the page at [route]: a page opened from Library lights Library. */
fun NavigationLayout.entryFor(route: String): String? = sanitized().ids.let { shown ->
    when {
        route in shown -> route
        route == NavigationLayout.Settings || route == NavigationLayout.Search -> null
        else -> "library"
    }
}
