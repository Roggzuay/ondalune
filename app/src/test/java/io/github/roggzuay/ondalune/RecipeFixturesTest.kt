package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.recipe.RecipeCodec
import io.github.roggzuay.ondalune.data.recipe.RecipeResult
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/**
 * The fixtures in presets/schema/fixtures are the contract between the JSON Schema (which the gallery check runs)
 * and [RecipeCodec] (which the app runs). Gradle runs unit tests with app/ as the working directory.
 */
@RunWith(RobolectricTestRunner::class)
class RecipeFixturesTest {
    private val schemaDir = File("../presets/schema")
    private val fixtures = File(schemaDir, "fixtures")

    private fun jsonFiles(kind: String): List<File> =
        File(fixtures, kind).listFiles { f -> f.name.endsWith(".json") }.orEmpty().sortedBy { it.name }

    @Test
    fun everyValidFixtureDecodes() {
        val files = jsonFiles("valid")
        // Guards against a wrong working directory turning this into a vacuous pass.
        val expected = setOf(
            "minimal.json", "full-every-effect.json", "eq-absent.json", "arabic-emoji-name.json",
            "moments-all-actions.json"
        )
        assertTrue("missing valid fixtures: ${expected - files.map { it.name }.toSet()}", files.map { it.name }.containsAll(expected))
        for (f in files) {
            val result = RecipeCodec.decode(f.readText())
            assertTrue("${f.name} -> $result", result is RecipeResult.Ok)
        }
    }

    @Test
    fun everyInvalidFixtureIsRejected() {
        val files = jsonFiles("invalid")
        val expected = setOf(
            "unknown-field.json", "speed-out-of-range.json", "url-in-description.json", "html-in-name.json",
            "bidi-override.json", "version-2.json", "65-moments.json", "oversize.json", "wrong-format.json", "nan-speed.json"
        )
        assertTrue("missing invalid fixtures: ${expected - files.map { it.name }.toSet()}", files.map { it.name }.containsAll(expected))
        for (f in files) {
            val result = RecipeCodec.decode(f.readText())
            assertTrue("${f.name} should be rejected, got $result", result is RecipeResult.Rejected)
            assertTrue("${f.name} has no reasons", (result as RecipeResult.Rejected).reasons.isNotEmpty())
            val why = File(f.parentFile, f.name.removeSuffix(".json") + ".why.txt")
            assertTrue("${f.name} has no .why.txt", why.isFile && why.readText().isNotBlank())
        }
    }

    @Test
    fun newerVersionSaysUpdate() {
        val result = RecipeCodec.decode(File(fixtures, "invalid/version-2.json").readText())
        assertEquals(RecipeResult.Rejected(listOf("newer-version")), result)
    }

    @Test
    fun oversizeFixtureIsOnlyTooBig() {
        val text = File(fixtures, "invalid/oversize.json").readText()
        assertTrue(text.toByteArray().size > RecipeCodec.MaxBytes)
        // Trimmed, it is a valid recipe, so size is its one defect.
        assertTrue(RecipeCodec.decode(text.trim()) is RecipeResult.Ok)
    }

    @Test
    fun theSchemaStatesTheSameTextRulesAsTheCodec() {
        val schema = JSONObject(File(schemaDir, "ondalune-preset.schema.json").readText())
        val defs = schema.getJSONObject("\$defs")
        assertEquals(RecipeCodec.TextForbiddenPattern, defs.getJSONObject("plainText").getJSONObject("not").getString("pattern"))
        assertEquals(RecipeCodec.SongTextForbiddenPattern, defs.getJSONObject("songText").getJSONObject("not").getString("pattern"))
        val props = schema.getJSONObject("properties")
        assertEquals(RecipeCodec.IdForbiddenPattern, props.getJSONObject("id").getJSONObject("not").getString("pattern"))
        assertEquals(RecipeCodec.CreatedAtPattern, props.getJSONObject("createdAt").getString("pattern"))
        assertEquals(RecipeCodec.MusicBrainzIdPattern, defs.getJSONObject("madeOn").getJSONObject("properties").getJSONObject("musicBrainzId").getString("pattern"))
        assertEquals(RecipeCodec.MaxName, props.getJSONObject("name").getInt("maxLength"))
        assertEquals(RecipeCodec.MaxAuthor, props.getJSONObject("author").getInt("maxLength"))
        assertEquals(RecipeCodec.MaxDescription, props.getJSONObject("description").getInt("maxLength"))
        assertEquals(RecipeCodec.MaxMoments, props.getJSONObject("moments").getInt("maxItems"))
        assertEquals(RecipeCodec.Format, props.getJSONObject("format").getString("const"))
        assertEquals(RecipeCodec.Version, props.getJSONObject("version").getInt("const"))
        assertEquals(RecipeCodec.MaxId, props.getJSONObject("id").getInt("maxLength"))
        assertEquals(RecipeCodec.MaxCreatedAt, props.getJSONObject("createdAt").getInt("maxLength"))
        val madeOn = defs.getJSONObject("madeOn").getJSONObject("properties")
        assertEquals(RecipeCodec.MaxMusicBrainzId, madeOn.getJSONObject("musicBrainzId").getInt("maxLength"))
        assertEquals(RecipeCodec.MaxSongText, defs.getJSONObject("songText").getInt("maxLength"))
        val bands = defs.getJSONObject("sound").getJSONObject("properties").getJSONObject("eq").getJSONObject("properties").getJSONObject("bandsDb")
        assertEquals(RecipeCodec.EqBands, bands.getInt("minItems"))
        assertEquals(RecipeCodec.EqBands, bands.getInt("maxItems"))
    }

    // ---- numeric ranges, enums and integer-ness: the schema against the codec's tables ----

    private class SchemaFacts {
        val ranges = sortedMapOf<String, ClosedFloatingPointRange<Double>>()
        val enums = sortedMapOf<String, Set<String>>()
        val whole = sortedSetOf<String>()
    }

    private fun readSchemaFacts(): SchemaFacts {
        val schema = JSONObject(File(schemaDir, "ondalune-preset.schema.json").readText())
        val facts = SchemaFacts()
        fun resolve(ref: String): JSONObject {
            var node: JSONObject = schema
            for (part in ref.removePrefix("#/").split("/")) node = node.getJSONObject(part)
            return node
        }
        fun walk(node: JSONObject, path: String) {
            node.optString("\$ref").takeIf { it.isNotEmpty() }?.let { ref ->
                // A change's "set" is a whole sound again; its numbers are the "sound." ones already seen.
                if (ref == "#/\$defs/sound" && path.startsWith("moment.")) return
                walk(resolve(ref), path)
            }
            if (node.has("minimum") || node.has("maximum")) {
                assertTrue("$path needs both minimum and maximum", node.has("minimum") && node.has("maximum"))
                val key = path.replace(Regex("^moment\\.[A-Za-z]+\\.atMs$"), "moment.atMs")
                facts.ranges[key] = node.getDouble("minimum")..node.getDouble("maximum")
                if (node.optString("type") == "integer") facts.whole += key
            }
            node.optJSONArray("enum")?.let { arr ->
                facts.enums[path] = (0 until arr.length()).map { i ->
                    val v = arr.get(i)
                    if (v is Number) v.toDouble().toString() else v.toString()
                }.toSet()
            }
            node.optJSONObject("properties")?.let { props ->
                for (k in props.keys()) walk(props.getJSONObject(k), if (path.isEmpty()) k else "$path.$k")
            }
            node.optJSONObject("items")?.let { walk(it, "$path[]") }
            node.optJSONArray("oneOf")?.let { branches ->
                for (i in 0 until branches.length()) {
                    val b = branches.getJSONObject(i)
                    val action = b.optJSONObject("properties")?.optJSONObject("action")?.optString("const").orEmpty()
                    walk(b, if (action.isNotEmpty()) "moment.$action" else path)
                }
            }
        }
        walk(schema, "")
        return facts
    }

    @Test
    fun theSchemaRangesAreTheCodecRanges() {
        val facts = readSchemaFacts()
        assertTrue("walked too little: ${facts.ranges.keys}", facts.ranges.size >= 30)
        assertEquals(RecipeCodec.Ranges.keys.toSortedSet(), facts.ranges.keys)
        for ((path, range) in RecipeCodec.Ranges) {
            assertEquals("$path minimum", range.start, facts.ranges.getValue(path).start, 0.0)
            assertEquals("$path maximum", range.endInclusive, facts.ranges.getValue(path).endInclusive, 0.0)
        }
    }

    @Test
    fun theSchemaEnumsAreTheCodecEnums() {
        val facts = readSchemaFacts()
        assertEquals(RecipeCodec.EnumValues.keys.toSortedSet(), facts.enums.keys)
        for ((path, values) in RecipeCodec.EnumValues) assertEquals("$path enum", values, facts.enums.getValue(path))
    }

    @Test
    fun theSchemaIntegersAreTheCodecWholeNumbers() {
        assertEquals(RecipeCodec.Whole.toSortedSet(), readSchemaFacts().whole)
    }
}
