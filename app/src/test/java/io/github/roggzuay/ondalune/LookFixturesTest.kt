package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.look.*
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.data.recipe.RecipeCodec
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class LookFixturesTest {
    private val schemaDir = File("../themes/schema")
    private val fixtures = File(schemaDir, "fixtures")
    @Test fun everyValidFixtureDecodes() {
        val files = File(fixtures, "valid").listFiles { f -> f.extension == "json" }.orEmpty()
        assertEquals(9, files.size)
        for (file in files) assertTrue("${file.name}: ${LookCodec.decode(file.readText())}", LookCodec.decode(file.readText()) is LookResult.Ok)
    }
    @Test fun everyInvalidFixtureFailsAtExpectedPath() {
        val paths = JSONObject(File(fixtures, "expected-paths.json").readText())
        assertTrue(paths.length() >= 20)
        for (name in paths.keys()) {
            val result = LookCodec.decode(File(fixtures, "invalid/$name").readText())
            val path = paths.getString(name)
            if (path == "(too-new)") assertEquals(name, LookResult.TooNew, result)
            else {
                assertTrue("$name: $result", result is LookResult.Invalid)
                assertTrue("$name: $result", (result as LookResult.Invalid).errors.any { it.path == path })
            }
        }
    }
    @Test fun utf8LimitCountsBytesBeforeBomRemoval() {
        val json = LookCodec.encode(Look("11111111-1111-4111-8111-111111111111", "A look"))
        val exact = json + " ".repeat(LookCodec.MaxBytes - json.toByteArray(Charsets.UTF_8).size)
        assertTrue(LookCodec.decode(exact) is LookResult.Ok)
        val bom = LookCodec.decode("\uFEFF" + exact) as LookResult.Invalid
        assertTrue(bom.errors.single().message.contains("16 KiB"))
        val unicode = LookCodec.encode(Look("11111111-1111-4111-8111-111111111111", "é".repeat(60)))
        val tooManyBytes = unicode + " ".repeat(LookCodec.MaxBytes - unicode.length)
        assertEquals(LookCodec.MaxBytes, tooManyBytes.length)
        assertTrue((LookCodec.decode(tooManyBytes) as LookResult.Invalid).errors.single().message.contains("16 KiB"))

        for (text in listOf(" ".repeat(LookCodec.MaxBytes + 1), "é".repeat(LookCodec.MaxBytes / 2 + 1))) {
            assertEquals("(file)", (LookCodec.decode(text) as LookResult.Invalid).errors.single().path)
        }
    }
    @Test fun schemaMatchesNamesAndGuards() {
        val schema = JSONObject(File(schemaDir, "ondalune-theme.schema.json").readText())
        val props = schema.getJSONObject("properties")
        assertEquals(LookCodec.IdPattern, props.getJSONObject("id").getString("pattern"))
        assertEquals(RecipeCodec.TextForbiddenPattern, schema.getJSONObject("\$defs").getJSONObject("plainText").getJSONObject("not").getString("pattern"))
        val colors = props.getJSONObject("colors").getJSONObject("properties")
        assertEquals(-1.0, colors.getJSONObject("contrast").getDouble("minimum"), 0.0)
        assertEquals(1.0, colors.getJSONObject("contrast").getDouble("maximum"), 0.0)
        assertEquals(LookCodec.SeedPattern, colors.getJSONObject("seed").getString("pattern"))
        props.getJSONObject("colors").getJSONObject("properties").getJSONObject("mode").getJSONArray("enum").let { values ->
            assertEquals(LookNames.AppThemeModes.values.toList(), (0 until values.length()).map { values.getString(it) })
        }
        props.getJSONObject("colors").getJSONObject("properties").getJSONObject("source").getJSONArray("enum").let { values ->
            assertEquals(LookNames.AppColorSources.values.toList(), (0 until values.length()).map { values.getString(it) })
        }
        props.getJSONObject("colors").getJSONObject("properties").getJSONObject("palette").getJSONArray("enum").let { values ->
            assertEquals(LookNames.ThemePalettes.values.toList(), (0 until values.length()).map { values.getString(it) })
        }
        props.getJSONObject("text").getJSONObject("properties").getJSONObject("header").getJSONArray("enum").let { values ->
            assertEquals(LookNames.AppFonts.values.toList(), (0 until values.length()).map { values.getString(it) })
        }
        props.getJSONObject("text").getJSONObject("properties").getJSONObject("body").getJSONArray("enum").let { values ->
            assertEquals(LookNames.AppFonts.values.toList(), (0 until values.length()).map { values.getString(it) })
        }
        props.getJSONObject("shapes").getJSONObject("properties").getJSONObject("corners").getJSONArray("enum").let { values ->
            assertEquals(LookNames.CornerStylePresets.values.toList(), (0 until values.length()).map { values.getString(it) })
        }
        props.getJSONObject("shapes").getJSONObject("properties").getJSONObject("art").getJSONArray("enum").let { values ->
            assertEquals(LookNames.ArtShapes.values.toList(), (0 until values.length()).map { values.getString(it) })
        }
        props.getJSONObject("shapes").getJSONObject("properties").getJSONObject("rowArt").getJSONArray("enum").let { values ->
            assertEquals(LookNames.ArtShapes.values.toList(), (0 until values.length()).map { values.getString(it) })
        }
        props.getJSONObject("lists").getJSONObject("properties").getJSONObject("nowPlayingRow").getJSONArray("enum").let { values ->
            assertEquals(LookNames.NowPlayingRows.values.toList(), (0 until values.length()).map { values.getString(it) })
        }
        props.getJSONObject("hero").getJSONObject("properties").getJSONObject("layout").getJSONArray("enum").let { values ->
            assertEquals(LookNames.HeroLayouts.values.toList(), (0 until values.length()).map { values.getString(it) })
        }
        props.getJSONObject("hero").getJSONObject("properties").getJSONObject("shapes").getJSONArray("enum").let { values ->
            assertEquals(LookNames.HeroShapeSets.values.toList(), (0 until values.length()).map { values.getString(it) })
        }
        props.getJSONObject("hero").getJSONObject("properties").getJSONObject("variety").getJSONArray("enum").let { values ->
            assertEquals(LookNames.HeroVarietys.values.toList(), (0 until values.length()).map { values.getString(it) })
        }
        props.getJSONObject("player").getJSONObject("properties").getJSONObject("background").getJSONArray("enum").let { values ->
            assertEquals(LookNames.PlayerBackgroundAnimationStyles.values.toList(), (0 until values.length()).map { values.getString(it) })
        }
        props.getJSONObject("player").getJSONObject("properties").getJSONObject("seekBar").getJSONArray("enum").let { values ->
            assertEquals(LookNames.SeekBarStyles.values.toList(), (0 until values.length()).map { values.getString(it) })
        }
        props.getJSONObject("navigation").getJSONObject("properties").getJSONObject("dock").getJSONArray("enum").let { values ->
            assertEquals(LookNames.DockStyles.values.toList(), (0 until values.length()).map { values.getString(it) })
        }
        props.getJSONObject("feel").getJSONObject("properties").getJSONObject("motion").getJSONArray("enum").let { values ->
            assertEquals(LookNames.MotionStyles.values.toList(), (0 until values.length()).map { values.getString(it) })
        }
    }
    @Test fun schemaListsExactlyTheOptionTables() {
        val props = JSONObject(File(schemaDir, "ondalune-theme.schema.json").readText()).getJSONObject("properties")
        fun plain(value: Any?): Any? = when (value) {
            is JSONObject -> value.keys().asSequence().associateWith { plain(value.get(it)) }
            is org.json.JSONArray -> (0 until value.length()).map { plain(value.get(it)) }
            else -> value
        }
        val own = mapOf("nav" to setOf("dock", "hideMiniPlayerOnScroll", "buttons"), "home" to setOf("sections"),
            "lists" to setOf("cardRows", "cardTiles", "shelfPlayButtons", "nowPlayingRow", "codecBadges"))
        for (group in PageOptionFields.Themed) {
            val written = props.getJSONObject(if (group.key == "nav") "navigation" else group.key).getJSONObject("properties")
            val fields = group.schemaFields()
            assertEquals(group.key, fields.keys + own[group.key].orEmpty(), written.keys().asSequence().toSet())
            for ((name, schema) in fields) assertEquals("${group.key}.$name", plain(schema), plain(written.get(name)))
        }
        assertFalse("gestures are never part of a theme", props.has("actions"))
    }
}
