package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.model.PitchCorrectionMode
import io.github.roggzuay.ondalune.data.model.ReverbPreset
import io.github.roggzuay.ondalune.data.model.ReverbState
import io.github.roggzuay.ondalune.data.model.VinylMode
import io.github.roggzuay.ondalune.data.recipe.AutoPanSettings
import io.github.roggzuay.ondalune.data.recipe.EchoDivision
import io.github.roggzuay.ondalune.data.recipe.EchoSettings
import io.github.roggzuay.ondalune.data.recipe.FilterMode
import io.github.roggzuay.ondalune.data.recipe.FilterSettings
import io.github.roggzuay.ondalune.data.recipe.LofiSettings
import io.github.roggzuay.ondalune.data.recipe.MadeOn
import io.github.roggzuay.ondalune.data.recipe.Moment
import io.github.roggzuay.ondalune.data.recipe.MovementKind
import io.github.roggzuay.ondalune.data.recipe.MovementSettings
import io.github.roggzuay.ondalune.data.recipe.RecipeCodec
import io.github.roggzuay.ondalune.data.recipe.RecipeEq
import io.github.roggzuay.ondalune.data.recipe.RecipePitch
import io.github.roggzuay.ondalune.data.recipe.RecipeResult
import io.github.roggzuay.ondalune.data.recipe.RecipeSound
import io.github.roggzuay.ondalune.data.recipe.SoundRecipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class RecipeCodecTest {
    private val fixtures = File("../presets/schema/fixtures")
    private fun fixture(path: String) = File(fixtures, path).readText()

    private fun ok(text: String): SoundRecipe {
        val result = RecipeCodec.decode(text)
        assertTrue("expected Ok, got $result", result is RecipeResult.Ok)
        return (result as RecipeResult.Ok).recipe
    }

    private fun reasons(text: String): List<String> {
        val result = RecipeCodec.decode(text)
        assertTrue("expected Rejected, got $result", result is RecipeResult.Rejected)
        return (result as RecipeResult.Rejected).reasons
    }

    /** A valid recipe with [extra] spliced in after the id. */
    private fun doc(extra: String = "", id: String = "abc-123") =
        """{"format":"ondalune-preset","version":1,"id":"$id"${if (extra.isEmpty()) "" else ",$extra"}}"""

    private fun assertRejectedAt(path: String, text: String) {
        val r = reasons(text)
        assertTrue("no reason mentions $path: $r", r.any { it.contains(path) })
    }

    @Test
    fun roundTripIsLossless() {
        val full = ok(fixture("valid/full-every-effect.json"))
        // The fixture really is full.
        val s = full.sound
        assertNotNull(s.speed); assertNotNull(s.pitch); assertNotNull(s.eq); assertNotNull(s.vinyl)
        assertNotNull(s.reverb); assertNotNull(s.filter); assertNotNull(s.echo); assertNotNull(s.movement)
        assertNotNull(s.pan8d); assertNotNull(s.width); assertNotNull(s.warmth); assertNotNull(s.lofi); assertNotNull(s.punch)
        assertNotNull(full.madeOn)
        assertEquals(RecipeResult.Ok(full), RecipeCodec.decode(RecipeCodec.encode(full)))
    }

    @Test
    fun everyValidFixtureRoundTrips() {
        for (f in File(fixtures, "valid").listFiles { x -> x.name.endsWith(".json") }!!) {
            val r = ok(f.readText())
            assertEquals(f.name, RecipeResult.Ok(r), RecipeCodec.decode(RecipeCodec.encode(r)))
        }
    }

    @Test
    fun absentEqStaysAbsent() {
        val r = ok(fixture("valid/eq-absent.json"))
        assertNull(r.sound.eq)
        assertNull(r.sound.vinyl)
        assertNull(RecipeCodec.decode(RecipeCodec.encode(r)).let { (it as RecipeResult.Ok).recipe.sound.eq })
        assertTrue(!RecipeCodec.encode(r).contains("\"eq\""))
    }

    @Test
    fun outOfRangeIsRejectedNotClamped() {
        val r = reasons(doc("\"sound\":{\"speed\":2.5}"))
        assertTrue(r.toString(), r.any { it.contains("sound.speed") })
    }

    @Test
    fun rangeEdgesAreAccepted() {
        val sound = """"sound":{"speed":0.8,"pitch":{"mode":"INDEPENDENT_SEMITONES","ratio":2.0},
            "eq":{"bandsDb":[-12,12,-12,12,0],"bassDb":-12,"trebleDb":12},
            "reverb":{"preset":"CUSTOM","mix":1,"roomSize":0,"decay":0.05,"damping":1},
            "filter":{"mode":"HIGH_PASS","cutoffHz":20,"resonance":8},
            "echo":{"timeMs":2000,"feedback":0.9,"mix":1,"pingPong":true,"toneHz":20000},
            "movement":{"kind":"FLANGER","rateHz":8,"depth":1,"mix":1,"feedback":0.9},
            "pan8d":{"periodSec":2,"depth":1},"width":2,"warmth":1,
            "lofi":{"bits":4,"rateReduction":16,"mix":1},"punch":1}"""
        val r = ok(doc(sound))
        assertEquals(0.9f, r.sound.echo!!.feedback)
        // The top of a range survives a trip through text, without drifting above the limit.
        assertEquals(RecipeResult.Ok(r), RecipeCodec.decode(RecipeCodec.encode(r)))
    }

    @Test
    fun justPastEachRangeIsRejected() {
        val cases = mapOf(
            "sound.speed" to "\"sound\":{\"speed\":0.79}",
            "sound.pitch.ratio" to "\"sound\":{\"pitch\":{\"mode\":\"INDEPENDENT_SEMITONES\",\"ratio\":2.01}}",
            "sound.eq.bandsDb[4]" to "\"sound\":{\"eq\":{\"bandsDb\":[0,0,0,0,12.1]}}",
            "sound.eq.bassDb" to "\"sound\":{\"eq\":{\"bandsDb\":[0,0,0,0,0],\"bassDb\":-12.5}}",
            "sound.eq.trebleDb" to "\"sound\":{\"eq\":{\"bandsDb\":[0,0,0,0,0],\"trebleDb\":13}}",
            "sound.filter.cutoffHz" to "\"sound\":{\"filter\":{\"mode\":\"LOW_PASS\",\"cutoffHz\":19,\"resonance\":1}}",
            "sound.filter.resonance" to "\"sound\":{\"filter\":{\"mode\":\"LOW_PASS\",\"cutoffHz\":900,\"resonance\":8.5}}",
            "sound.echo.feedback" to "\"sound\":{\"echo\":{\"timeMs\":300,\"feedback\":0.95,\"mix\":0.3,\"pingPong\":false,\"toneHz\":8000}}",
            "sound.echo.timeMs" to "\"sound\":{\"echo\":{\"timeMs\":19,\"feedback\":0.3,\"mix\":0.3,\"pingPong\":false,\"toneHz\":8000}}",
            "sound.echo.toneHz" to "\"sound\":{\"echo\":{\"timeMs\":300,\"feedback\":0.3,\"mix\":0.3,\"pingPong\":false,\"toneHz\":500}}",
            "sound.movement.rateHz" to "\"sound\":{\"movement\":{\"kind\":\"CHORUS\",\"rateHz\":0.01,\"depth\":0.5,\"mix\":0.5,\"feedback\":0}}",
            "sound.pan8d.periodSec" to "\"sound\":{\"pan8d\":{\"periodSec\":31,\"depth\":0.5}}",
            "sound.width" to "\"sound\":{\"width\":2.1}",
            "sound.warmth" to "\"sound\":{\"warmth\":-0.1}",
            "sound.lofi.bits" to "\"sound\":{\"lofi\":{\"bits\":3,\"rateReduction\":2,\"mix\":0.5}}",
            "sound.lofi.rateReduction" to "\"sound\":{\"lofi\":{\"bits\":8,\"rateReduction\":17,\"mix\":0.5}}",
            "sound.punch" to "\"sound\":{\"punch\":1.01}",
            "sound.reverb.decay" to "\"sound\":{\"reverb\":{\"preset\":\"CUSTOM\",\"mix\":0.3,\"roomSize\":0.5,\"decay\":0.01,\"damping\":0.5}}"
        )
        for ((path, extra) in cases) assertRejectedAt(path, doc(extra))
    }

    @Test
    fun wrongTypesAreRejectedNotCoerced() {
        assertRejectedAt("sound.speed", doc("\"sound\":{\"speed\":\"0.9\"}"))
        assertRejectedAt("sound.speed", doc("\"sound\":{\"speed\":null}"))
        assertRejectedAt("sound.speed", doc("\"sound\":{\"speed\":true}"))
        assertRejectedAt("name", doc("\"name\":5"))
        assertRejectedAt("sound.echo.pingPong", doc("\"sound\":{\"echo\":{\"timeMs\":300,\"feedback\":0.3,\"mix\":0.3,\"pingPong\":\"true\",\"toneHz\":8000}}"))
        assertRejectedAt("sound.lofi.bits", doc("\"sound\":{\"lofi\":{\"bits\":8.5,\"rateReduction\":2,\"mix\":0.5}}"))
        assertRejectedAt("sound.vinyl", doc("\"sound\":{\"vinyl\":\"SHINY\"}"))
        assertRejectedAt("sound", doc("\"sound\":[]"))
        assertRejectedAt("moments", doc("\"moments\":{}"))
    }

    @Test
    fun anIntegerWrittenWithADecimalPointIsStillAnInteger() {
        val r = ok(doc("\"sound\":{\"lofi\":{\"bits\":8.0,\"rateReduction\":2,\"mix\":0.5}}"))
        assertEquals(8, r.sound.lofi!!.bits)
    }

    @Test
    fun unknownFieldsAreRejectedAtEveryLevel() {
        assertRejectedAt("colour", doc("\"colour\":1"))
        assertRejectedAt("sound.gain", doc("\"sound\":{\"gain\":1}"))
        assertRejectedAt("sound.filter.slope", doc("\"sound\":{\"filter\":{\"mode\":\"OFF\",\"cutoffHz\":900,\"resonance\":1,\"slope\":12}}"))
        assertRejectedAt("sound.eq.extra", doc("\"sound\":{\"eq\":{\"bandsDb\":[0,0,0,0,0],\"extra\":1}}"))
        assertRejectedAt("madeOn.year", doc("\"madeOn\":{\"title\":\"a\",\"artist\":\"b\",\"durationMs\":1000,\"year\":1999}"))
        assertRejectedAt("moments[0].volume", doc("\"moments\":[{\"atMs\":0,\"action\":\"start\",\"volume\":1}]"))
        assertRejectedAt("moments[0].set.gain", doc("\"moments\":[{\"atMs\":0,\"action\":\"change\",\"glideMs\":0,\"set\":{\"gain\":1}}]"))
    }

    @Test
    fun textRules() {
        assertRejectedAt("name", doc("\"name\":\"a<b\""))
        assertRejectedAt("name", doc("\"name\":\"a>b\""))
        assertRejectedAt("author", doc("\"author\":\"tab\\there\""))
        assertRejectedAt("description", doc("\"description\":\"line\\nbreak\""))
        assertRejectedAt("name", doc("\"name\":\"nul\\u0000\""))
        assertRejectedAt("name", doc("\"name\":\"c1\\u0085\""))
        assertRejectedAt("description", doc("\"description\":\"see www.example.com\""))
        assertRejectedAt("description", doc("\"description\":\"HTTP://EXAMPLE.COM\""))
        assertRejectedAt("description", doc("\"description\":\"ftp://x\""))
        // Every bidi-override character.
        for (cp in (0x202A..0x202E) + (0x2066..0x2069)) {
            assertRejectedAt("name", doc("\"name\":\"a\\u${"%04x".format(cp)}b\""))
        }
    }

    @Test
    fun textLimitsCountCharactersNotBytes() {
        ok(doc("\"name\":\"${"a".repeat(60)}\",\"author\":\"${"b".repeat(40)}\",\"description\":\"${"c".repeat(280)}\""))
        assertRejectedAt("name", doc("\"name\":\"${"a".repeat(61)}\""))
        assertRejectedAt("author", doc("\"author\":\"${"b".repeat(41)}\""))
        assertRejectedAt("description", doc("\"description\":\"${"c".repeat(281)}\""))
        // 60 emoji are 120 UTF-16 units and 240 bytes; they count as 60.
        val emoji = "🌙".repeat(60)
        assertEquals(emoji, ok(doc("\"name\":\"$emoji\"")).name)
        assertRejectedAt("name", doc("\"name\":\"$emoji🌙\""))
    }

    @Test
    fun nonLatinTextPasses() {
        val r = ok(fixture("valid/arabic-emoji-name.json"))
        assertTrue(r.name.contains("ليلة"))
        assertTrue(r.name.contains("夜の海"))
        assertTrue(r.name.contains("🌙"))
    }

    @Test
    fun songTextMayHoldAngleBracketsButNotControls() {
        val r = ok(doc("\"madeOn\":{\"title\":\"I <3 You\",\"artist\":\"b\",\"durationMs\":1000}"))
        assertEquals("I <3 You", r.madeOn!!.title)
        assertRejectedAt("madeOn.title", doc("\"madeOn\":{\"title\":\"a\\u202eb\",\"artist\":\"b\",\"durationMs\":1000}"))
        assertRejectedAt("madeOn.artist", doc("\"madeOn\":{\"title\":\"a\",\"artist\":\"x\\ny\",\"durationMs\":1000}"))
    }

    @Test
    fun madeOnRules() {
        assertRejectedAt("madeOn.durationMs", doc("\"madeOn\":{\"title\":\"a\",\"artist\":\"b\"}"))
        assertRejectedAt("madeOn.durationMs", doc("\"madeOn\":{\"title\":\"a\",\"artist\":\"b\",\"durationMs\":0}"))
        assertRejectedAt("madeOn.bpm", doc("\"madeOn\":{\"title\":\"a\",\"artist\":\"b\",\"durationMs\":1000,\"bpm\":500}"))
        assertRejectedAt("madeOn.musicBrainzId", doc("\"madeOn\":{\"title\":\"a\",\"artist\":\"b\",\"durationMs\":1000,\"musicBrainzId\":\"nope\"}"))
        val r = ok(doc("\"madeOn\":{\"title\":\"a\",\"artist\":\"b\",\"durationMs\":1000,\"musicBrainzId\":\"8f3471b5-7e6a-48ad-87c8-0123456789ab\",\"bpm\":92}"))
        assertEquals(92f, r.madeOn!!.bpm)
    }

    @Test
    fun idAndCreatedAtRules() {
        assertRejectedAt("id", doc(id = ""))
        assertRejectedAt("id", doc(id = "has space"))
        assertRejectedAt("id", doc(id = "x".repeat(65)))
        assertRejectedAt("id", """{"format":"ondalune-preset","version":1}""")
        assertRejectedAt("createdAt", doc("\"createdAt\":\"yesterday\""))
        assertRejectedAt("createdAt", doc("\"createdAt\":\"2026-12-07T21:00:00\""))
        assertEquals("2026-12-07T21:00:00.500Z", ok(doc("\"createdAt\":\"2026-12-07T21:00:00.500Z\"")).createdAt)
    }

    @Test
    fun eqNeedsFiveBands() {
        assertRejectedAt("sound.eq.bandsDb", doc("\"sound\":{\"eq\":{\"bandsDb\":[0,0,0,0]}}"))
        assertRejectedAt("sound.eq.bandsDb", doc("\"sound\":{\"eq\":{\"bandsDb\":[0,0,0,0,0,0]}}"))
        assertRejectedAt("sound.eq.bandsDb", doc("\"sound\":{\"eq\":{}}"))
        val r = ok(doc("\"sound\":{\"eq\":{\"bandsDb\":[1,2,3,-4,5.5]}}"))
        assertEquals(RecipeEq(listOf(1f, 2f, 3f, -4f, 5.5f)), r.sound.eq)
    }

    @Test
    fun echoNeedsExactlyOneTime() {
        val tail = ",\"feedback\":0.3,\"mix\":0.3,\"pingPong\":false,\"toneHz\":8000}}"
        assertRejectedAt("sound.echo", doc("\"sound\":{\"echo\":{${tail.drop(1)}"))
        assertRejectedAt("sound.echo", doc("\"sound\":{\"echo\":{\"timeMs\":300,\"division\":\"BAR\"$tail"))
        assertEquals(EchoDivision.BAR, ok(doc("\"sound\":{\"echo\":{\"division\":\"BAR\"$tail")).sound.echo!!.division)
        assertEquals(300f, ok(doc("\"sound\":{\"echo\":{\"timeMs\":300$tail")).sound.echo!!.timeMs)
    }

    @Test
    fun momentActionsDecodeToTheirTypes() {
        val r = ok(fixture("valid/moments-all-actions.json"))
        assertEquals(
            listOf(
                Moment.Start::class, Moment.FadeIn::class, Moment.Loop::class, Moment.Loop::class, Moment.Stutter::class,
                Moment.Stutter::class, Moment.Change::class, Moment.FadeOut::class, Moment.End::class
            ),
            r.moments.map { it::class }
        )
        assertEquals(Moment.Loop(30000, lengthBeats = 8f, repeats = 3), r.moments[2])
        assertEquals(Moment.Loop(52000, lengthMs = 1800, repeats = 4), r.moments[3])
        assertEquals(Moment.Stutter(70000, sliceBeats = 0.125f, holdMs = 900), r.moments[4])
        assertEquals(Moment.End(200000, fadeMs = 2000), r.moments[8])
        val change = r.moments[6] as Moment.Change
        assertEquals(1500L, change.glideMs)
        assertEquals(1.8f, change.set.width)
        assertNull(change.set.speed)
    }

    @Test
    fun momentRules() {
        fun m(body: String) = doc("\"moments\":[$body]")
        assertRejectedAt("moments[0].action", m("""{"atMs":0,"action":"explode"}"""))
        assertRejectedAt("moments[0].action", m("""{"atMs":0}"""))
        assertRejectedAt("moments[0].atMs", m("""{"atMs":-1,"action":"start"}"""))
        assertRejectedAt("moments[0].repeats", m("""{"atMs":0,"action":"loop","lengthBeats":4,"repeats":17}"""))
        assertRejectedAt("moments[0].lengthBeats", m("""{"atMs":0,"action":"loop","lengthBeats":3,"repeats":2}"""))
        assertRejectedAt("moments[0]", m("""{"atMs":0,"action":"loop","lengthBeats":4,"lengthMs":900,"repeats":2}"""))
        assertRejectedAt("moments[0]", m("""{"atMs":0,"action":"loop","repeats":2}"""))
        assertRejectedAt("moments[0].sliceBeats", m("""{"atMs":0,"action":"stutter","sliceBeats":0.3,"holdMs":100}"""))
        assertRejectedAt("moments[0]", m("""{"atMs":0,"action":"stutter","holdMs":100}"""))
        assertRejectedAt("moments[0].glideMs", m("""{"atMs":0,"action":"change","glideMs":10001,"set":{"width":1}}"""))
        assertRejectedAt("moments[0].set", m("""{"atMs":0,"action":"change","glideMs":0,"set":{}}"""))
        assertRejectedAt("moments[0].set", m("""{"atMs":0,"action":"change","glideMs":0}"""))
        assertRejectedAt("moments[0].fadeMs", m("""{"atMs":0,"action":"end"}"""))
        assertRejectedAt("moments[0].ms", m("""{"atMs":0,"action":"fadeIn"}"""))
        assertRejectedAt("moments[1].atMs", m("""{"atMs":0,"action":"start"},{"atMs":"1","action":"start"}"""))
        assertRejectedAt("moments[0]", doc("\"moments\":[3]"))
    }

    @Test
    fun sixtyFourMomentsPassAndSixtyFiveDoNot() {
        fun many(n: Int) = doc("\"moments\":[" + (0 until n).joinToString(",") { """{"atMs":${it * 1000},"action":"start"}""" } + "]")
        assertEquals(64, ok(many(64)).moments.size)
        assertRejectedAt("moments", many(65))
    }

    @Test
    fun sizeLimitIsInBytes() {
        val pad = { n: Int -> " ".repeat(n) }
        val base = doc()
        val atLimit = base + pad(RecipeCodec.MaxBytes - base.toByteArray().size)
        assertEquals(RecipeCodec.MaxBytes, atLimit.toByteArray().size)
        ok(atLimit)
        assertTrue(reasons(atLimit + " ").isNotEmpty())
    }

    @Test
    fun versionAndFormat() {
        assertEquals(listOf("newer-version"), reasons("""{"format":"ondalune-preset","version":2,"id":"a","anything":[1]}"""))
        assertEquals(listOf("newer-version"), reasons("""{"format":"ondalune-preset","version":99,"id":"a"}"""))
        assertTrue(reasons("""{"format":"ondalune-preset","version":0,"id":"a"}""").any { it.contains("version") })
        assertTrue(reasons("""{"format":"ondalune-preset","version":"1","id":"a"}""").any { it.contains("version") })
        assertTrue(reasons("""{"format":"ondalune-preset","id":"a"}""").any { it.contains("version") })
        assertTrue(reasons("""{"format":"other","version":1,"id":"a"}""").any { it.contains("format") })
        assertTrue(reasons("""{"version":1,"id":"a"}""").any { it.contains("format") })
    }

    @Test
    fun notJsonIsRejected() {
        for (bad in listOf("", "   ", "hello", "[]", "{", "{\"format\":\"ondalune-preset\"", doc() + " trailing")) {
            assertTrue("'$bad'", RecipeCodec.decode(bad) is RecipeResult.Rejected)
        }
    }

    @Test
    fun reportsEveryProblemNotJustTheFirst() {
        val r = reasons(doc("\"sound\":{\"speed\":9,\"width\":9},\"name\":\"<\""))
        assertTrue(r.toString(), r.size >= 3)
    }

    @Test
    fun encodeBuildsCompactJsonWithTheHeader() {
        val text = RecipeCodec.encode(SoundRecipe(id = "r1", name = "N"))
        assertTrue(text, text.contains("\"format\":\"ondalune-preset\""))
        assertTrue(text, text.contains("\"version\":1"))
        assertEquals(SoundRecipe(id = "r1", name = "N"), ok(text))
    }

    @Test
    fun aDisabledReverbIsWrittenAsOffSoAChangeCanSwitchItOff() {
        val sound = RecipeSound(reverb = ReverbState(enabled = false, preset = ReverbPreset.HALL, wetDryMix = 0.4f))
        val recipe = SoundRecipe(id = "r", moments = listOf(Moment.Change(1000, sound, 500)))
        val back = ok(RecipeCodec.encode(recipe))
        val reverb = (back.moments[0] as Moment.Change).set.reverb!!
        assertEquals(ReverbPreset.OFF, reverb.preset)
        assertTrue(!reverb.enabled)
    }

    @Test
    fun anEnabledReverbReturnsEnabled() {
        val reverb = ReverbState(enabled = true, preset = ReverbPreset.AMBIENT, wetDryMix = 0.6f, roomSize = 0.95f, decay = 0.92f, damping = 0.24f)
        val r = SoundRecipe(id = "r", sound = RecipeSound(reverb = reverb))
        assertEquals(reverb, ok(RecipeCodec.encode(r)).sound.reverb)
    }

    @Test
    fun aHandBuiltRecipeRoundTrips() {
        val r = SoundRecipe(
            id = "hand-built", name = "Name", author = "me", description = "d", createdAt = "2026-01-02T03:04:05Z",
            madeOn = MadeOn("T", "A", "Al", 123456, "8f3471b5-7e6a-48ad-87c8-0123456789ab", 128.5f),
            sound = RecipeSound(
                speed = 1.1f, pitch = RecipePitch(PitchCorrectionMode.VARISPEED_NATURAL_LINKED, 1.1f),
                eq = RecipeEq(listOf(0.1f, 0.2f, 0.3f, 0.4f, 0.5f), 0.7f, -0.7f), vinyl = VinylMode.WORN,
                filter = FilterSettings(FilterMode.HIGH_PASS, 123.4f, 0.707f),
                echo = EchoSettings(null, EchoDivision.SIXTEENTH, 0.9f, 0.33f, false, 12345.6f),
                movement = MovementSettings(MovementKind.OFF, 0.05f, 0f, 1f, 0.9f),
                pan8d = AutoPanSettings(2.5f, 0.1f), width = 0f, warmth = 0.01f,
                lofi = LofiSettings(16, 1, 0f), punch = 0.99f
            ),
            moments = listOf(
                Moment.Start(0), Moment.End(5000, 100), Moment.Loop(10, lengthBeats = 16f, repeats = 16),
                Moment.Stutter(20, sliceMs = 5, holdMs = 0), Moment.FadeIn(30, 60000), Moment.FadeOut(40, 0),
                Moment.Change(50, RecipeSound(speed = 0.8f, vinyl = VinylMode.OFF, punch = 0f), 10000)
            )
        )
        assertEquals(RecipeResult.Ok(r), RecipeCodec.decode(RecipeCodec.encode(r)))
    }

    @Test
    fun deepNestingIsRejectedWithoutThrowing() {
        val bombs = listOf(
            "[".repeat(32_000),
            "{\"a\":".repeat(6_400),
            "{\"a\":[".repeat(4_000),
            // A single-quoted string can hide a double quote from a scanner, so the scanner refuses single quotes.
            "'\"'" + "[".repeat(30_000),
            "[".repeat(11) + "]".repeat(11)
        )
        for (bomb in bombs) {
            assertTrue(bomb.toByteArray().size <= RecipeCodec.MaxBytes)
            val result = RecipeCodec.decode(bomb)
            assertTrue("${bomb.take(12)}: $result", result is RecipeResult.Rejected)
        }
        assertTrue(reasons("[".repeat(32_000)).single().contains("nested"))
        assertTrue(reasons("{\"a\":".repeat(6_400)).single().contains("nested"))
    }

    @Test
    fun bracketsInsideStringsDoNotCountAsNesting() {
        val r = ok(doc("\"name\":\"say \\\"" + "[".repeat(30) + "\""))
        assertTrue(r.name.endsWith("["))
        assertEquals(30, r.name.count { it == '[' })
    }

    @Test
    fun hiddenCharactersAreRejected() {
        val hidden = listOf(0x200B, 0x2028, 0x2029, 0xFEFF, 0x2060, 0x2061, 0x2062, 0x2063, 0x2064, 0x00AD, 0x200E, 0x200F, 0x061C)
        for (cp in hidden) {
            val ch = String(Character.toChars(cp))
            assertRejectedAt("name", doc("\"name\":\"a${ch}b\""))
            assertRejectedAt("madeOn.title", doc("\"madeOn\":{\"title\":\"a${ch}b\",\"artist\":\"b\",\"durationMs\":1000}"))
        }
    }

    @Test
    fun joinersAndVariationSelectorsStayAllowed() {
        val zwj = Char(0x200D); val zwnj = Char(0x200C); val fe0f = Char(0xFE0F); val fe0e = Char(0xFE0E)
        val womanTechnologist = "\uD83D\uDC69${zwj}\uD83D\uDCBB"
        val persian = "\u0645\u06CC${zwnj}\u062E\u0648\u0627\u0647\u0645"
        val heart = "\u2764$fe0f \u2764$fe0e"
        for (t in listOf(womanTechnologist, persian, heart)) {
            assertEquals(t, ok(doc("\"name\":\"$t\"")).name)
            assertEquals(t, ok(doc("\"madeOn\":{\"title\":\"$t\",\"artist\":\"b\",\"durationMs\":1000}")).madeOn!!.title)
        }
    }

    @Test
    fun songFieldsRejectUrls() {
        for (bad in listOf("see www.example.com", "https://example.com", "x ftp://y")) {
            assertRejectedAt("madeOn.title", doc("\"madeOn\":{\"title\":\"$bad\",\"artist\":\"b\",\"durationMs\":1000}"))
            assertRejectedAt("madeOn.artist", doc("\"madeOn\":{\"title\":\"a\",\"artist\":\"$bad\",\"durationMs\":1000}"))
            assertRejectedAt("madeOn.album", doc("\"madeOn\":{\"title\":\"a\",\"artist\":\"b\",\"album\":\"$bad\",\"durationMs\":1000}"))
        }
        assertEquals("I <3 U", ok(doc("\"madeOn\":{\"title\":\"I <3 U\",\"artist\":\"b\",\"durationMs\":1000}")).madeOn!!.title)
    }

    @Test
    fun reasonsAreCappedAtTwenty() {
        val many = (1..30).joinToString(",") { "\"k$it\":1" }
        val r = reasons(doc(many))
        assertEquals(RecipeCodec.MaxReasons + 1, r.size)
        assertEquals(RecipeCodec.MoreReasons, r.last())
        val exactly = reasons(doc((1..20).joinToString(",") { "\"k$it\":1" }))
        assertEquals(20, exactly.size)
        assertTrue(exactly.none { it == RecipeCodec.MoreReasons })
    }

    @Test
    fun reasonsDoNotEchoHiddenOrLongKeys() {
        val key = "a" + Char(0x202E) + Char(0x200B) + Char(0x0007) + "b".repeat(100)
        val r = reasons(doc("\"$key\":1"))
        val shown = r.single().substringBefore(":")
        assertTrue(shown, shown.none { it.code == 0x202E || it.code == 0x200B || it.code == 0x0007 })
        assertTrue(shown, shown.codePointCount(0, shown.length) <= 41)
        assertTrue(shown, shown.startsWith("ab"))
    }

    @Test
    fun beatValuesAreComparedExactly() {
        fun loop(v: String) = doc("\"moments\":[{\"atMs\":0,\"action\":\"loop\",\"lengthBeats\":$v,\"repeats\":2}]")
        fun slice(v: String) = doc("\"moments\":[{\"atMs\":0,\"action\":\"stutter\",\"sliceBeats\":$v,\"holdMs\":10}]")
        assertRejectedAt("moments[0].lengthBeats", loop("4.0000000001"))
        assertRejectedAt("moments[0].lengthBeats", loop("3.9999999999"))
        assertRejectedAt("moments[0].sliceBeats", slice("0.1250000001"))
        assertEquals(4f, (ok(loop("4")).moments[0] as Moment.Loop).lengthBeats)
        assertEquals(4f, (ok(loop("4.0")).moments[0] as Moment.Loop).lengthBeats)
        assertEquals(0.0625f, (ok(slice("0.0625")).moments[0] as Moment.Stutter).sliceBeats)
    }

    @Test
    fun nonJsonNumbersAreRejected() {
        for (v in listOf("NaN", "Infinity", "-Infinity", "1e999", "0x10")) {
            val r = RecipeCodec.decode(doc("\"sound\":{\"speed\":$v}"))
            assertTrue("$v -> $r", r is RecipeResult.Rejected)
        }
    }
}
