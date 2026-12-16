package io.github.roggzuay.ondalune

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.look.*
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.ui.viewmodel.SettingsStore
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Every option of every page, walked from the tables, so a new one is covered the day it is added. */
@RunWith(RobolectricTestRunner::class)
class PageOptionsTest {
    private fun prefs(name: String) = ApplicationProvider.getApplicationContext<Context>()
        .getSharedPreferences(name, Context.MODE_PRIVATE).also { it.edit().clear().commit() }

    /** A value that isn't the default, for any kind of option. */
    private fun <G : Any, T : Any> changed(field: OptionField<G, T>, default: G): G {
        val usual = field.get(default)
        @Suppress("UNCHECKED_CAST")
        val other: Any = when (val type = field.type) {
            is FlagType -> !(usual as Boolean)
            is WholeType -> listOf(0, 3, 60, 1, 40, 300).first { it != usual && type.read(it, "", mutableListOf()) != null }
            is ChoiceType<*> -> type.entries.first { it != usual }
            is OrderType<*> -> type.entries.reversed().take(type.count.last).filter { true }.let { if (it == usual) it.reversed() else it }
            is MapType<*, *> -> mapOf(HomeSection.MOST_PLAYED to HomeRow(20, ItemSize.LARGE), HomeSection.TOP_ARTISTS to HomeRow(5, ItemSize.SMALL))
            else -> error("no sample for ${field.name}")
        }
        @Suppress("UNCHECKED_CAST")
        return field.set(default, other as T)
    }

    private val lenses: List<Triple<OptionGroup<Any>, (PageOptions) -> Any, (PageOptions, Any) -> PageOptions>> = listOf(
        lens(PageOptionFields.Nav, { it.nav }) { p, v -> p.copy(nav = v) },
        lens(PageOptionFields.Lists, { it.lists }) { p, v -> p.copy(lists = v) },
        lens(PageOptionFields.Home, { it.home }) { p, v -> p.copy(home = v) },
        lens(PageOptionFields.Library, { it.library }) { p, v -> p.copy(library = v) },
        lens(PageOptionFields.Album, { it.album }) { p, v -> p.copy(album = v) },
        lens(PageOptionFields.Artist, { it.artist }) { p, v -> p.copy(artist = v) },
        lens(PageOptionFields.Actions, { it.actions }) { p, v -> p.copy(actions = v) },
        lens(PageOptionFields.Tablet, { it.tablet }) { p, v -> p.copy(tablet = v) }
    )
    @Suppress("UNCHECKED_CAST")
    private fun <G : Any> lens(group: OptionGroup<G>, get: (PageOptions) -> G, set: (PageOptions, G) -> PageOptions) =
        Triple(group as OptionGroup<Any>, get as (PageOptions) -> Any, { p: PageOptions, v: Any -> set(p, v as G) })

    @Test fun everyOptionSurvivesSavingAndLoading() {
        var count = 0
        for ((group, _, set) in lenses) for (field in group.fields) {
            val pages = set(PageOptions(), changed(field, group.default))
            assertNotEquals("${group.key}.${field.name} sample", PageOptions(), pages)
            val prefs = prefs("one")
            SettingsStore(prefs).setPages { pages }
            assertEquals("${group.key}.${field.name}", pages, SettingsStore(prefs).customization.value.pages)
            count++
        }
        assertTrue("$count options", count >= 35)
    }

    @Test fun everyThemedOptionSurvivesExportAndImportAndActionsAndTheTabletStayHome() {
        val all = lenses.fold(PageOptions()) { pages, (group, _, set) ->
            set(pages, group.fields.fold(group.default) { value, field -> changed(field, value) })
        }
        val mine = PlayerCustomizationSettings(pages = all)
        val text = LookCodec.encode(LookApplier.capture(mine, "11111111-1111-4111-8111-111111111111", "Mine"))
        assertTrue("${text.length}", text.toByteArray().size <= LookCodec.MaxBytes)
        assertFalse(JSONObject(text).has("actions"))
        assertFalse(JSONObject(text).has("tablet"))
        for (key in listOf("swipeRight", "startPage", "longPress")) assertFalse(key, text.contains(key))
        val result = LookCodec.decode(text)
        assertTrue("$result", result is LookResult.Ok)
        val theirs = PlayerCustomizationSettings(pages = PageOptions(actions = ActionOptions(tap = TapAction.QUEUE), tablet = TabletOptions(sidebarOpen = false)))
        val applied = LookApplier.apply(theirs, (result as LookResult.Ok).look).pages
        assertEquals(all.copy(actions = theirs.pages.actions, tablet = theirs.pages.tablet), applied)
    }

    @Test fun aWrongValueCostsOnlyThatOptionWhenLoading() {
        for ((group, get, set) in lenses) for (field in group.fields) {
            val full = group.fields.fold(group.default) { value, f -> changed(f, value) }
            val json = JSONObject(PageOptionFields.encode(set(PageOptions(), full)))
            json.getJSONObject(group.key).put(field.name, JSONObject().put("nonsense", -5))
            val read = get(PageOptionFields.decode(json.toString()))
            assertEquals("${group.key}.${field.name}", field.get(group.default), field.get(read))
            for (other in group.fields - field) assertEquals("${group.key}.${other.name}", other.get(full), other.get(read))
        }
    }

    @Test fun aWrongValueIsAnErrorAtItsOwnPathWhenImporting() {
        for (group in PageOptionFields.Themed) for (field in group.fields) {
            val errors = mutableListOf<LookError>()
            group.patch(JSONObject().put(field.name, JSONObject().put("nonsense", -5)), group.key, errors)
            assertTrue("${group.key}.${field.name}: $errors", errors.single().path.startsWith("${group.key}.${field.name}"))
        }
        val errors = mutableListOf<LookError>()
        PageOptionFields.Album.patch(JSONObject().put("sparkles", true), "album", errors)
        assertEquals(listOf("album.sparkles"), errors.map { it.path })
    }

    @Test fun damagedSettingsNeverStopTheApp() {
        for (saved in listOf(null, "", "{", "[]", "7", "{\"album\":3}", "{\"album\":{\"dim\":\"x\"}}", "{\"unknown\":{}}"))
            assertEquals("$saved", PageOptions(), PageOptionFields.decode(saved))
        val prefs = prefs("typed")
        prefs.edit().putBoolean("cfg_initialized", true).putInt("cfg_pages", 4).commit()
        assertEquals(PageOptions(), SettingsStore(prefs).customization.value.pages)
    }

    @Test fun untouchedOptionsAreNotWrittenDown() {
        assertEquals("{}", PageOptionFields.encode(PageOptions()))
        val one = PageOptionFields.encode(PageOptions(album = AlbumPageOptions(dim = 10)))
        assertEquals("""{"album":{"dim":10}}""", one)
    }

    @Test fun aThemeWithOneAlbumOptionLeavesTheOthers() {
        val mine = PlayerCustomizationSettings(pages = PageOptions(album = AlbumPageOptions(dim = 80, boldTitle = true)))
        val look = Look("11111111-1111-4111-8111-111111111111", "One", album = OptionPatch(mapOf("header" to AlbumHeader.POSTER)))
        assertEquals(AlbumPageOptions(header = AlbumHeader.POSTER, dim = 80, boldTitle = true), LookApplier.apply(mine, look).pages.album)
        assertEquals(mine, LookApplier.apply(mine, look, setOf(LookSection.ARTIST)))
    }

    @Test fun homeRowsKeepOnlyWhatDiffers() {
        val home = HomeOptions().with(HomeSection.TOP_ARTISTS, HomeRow(20))
        assertEquals(20, home.row(HomeSection.TOP_ARTISTS).items)
        assertEquals(HomeOptions(), home.with(HomeSection.TOP_ARTISTS, HomeRow(15)))
        assertEquals(12, home.row(HomeSection.REDISCOVER).items)
    }

    @Test fun columnsSuitTheWidthUntilChosenAndNeverShrinkTilesAway() {
        val auto = LibraryOptions()
        assertEquals(3, auto.columns(360f, false)); assertEquals(4, auto.columns(640f, true)); assertEquals(6, auto.columns(1000f, true))
        val mine = LibraryOptions(columnsPortrait = 6, columnsLandscape = 2)
        assertEquals(6, mine.columns(400f, false)); assertEquals(2, mine.columns(1000f, true))
        assertEquals(5, mine.columns(320f, false)); assertEquals(1, mine.columns(50f, false))
    }
}
