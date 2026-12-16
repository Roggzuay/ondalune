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
class LookCodecTest {
    private val minimal = Look("11111111-1111-4111-8111-111111111111", "My look")
    @Test fun roundTripMinimal() { assertEquals(LookResult.Ok(minimal), LookCodec.decode(LookCodec.encode(minimal))) }
    @Test fun roundTripFullAndPreserveNavigationGaps() {
        val source = File("../themes/schema/fixtures/valid/full.json").readText()
        val decoded = LookCodec.decode(source)
        assertTrue("$decoded", decoded is LookResult.Ok)
        val look = (decoded as LookResult.Ok).look
        assertEquals(LookSection.entries.toSet(), look.sections)
        assertEquals(listOf("artists", "home", "favourites", "library", "playlists"), look.navigation!!.buttons!!.ids)
        assertEquals(LookResult.Ok(look), LookCodec.decode(LookCodec.encode(look)))
    }
    @Test fun absentSectionsStayNullAndEmptySectionStaysPresent() {
        val decoded = LookCodec.decode(LookCodec.encode(minimal.copy(hero = LookHero()))) as LookResult.Ok
        assertNull(decoded.look.colors)
        assertNull(decoded.look.home)
        assertEquals(setOf(LookSection.HERO), decoded.look.sections)
        assertNull(decoded.look.hero!!.layout)
    }
    @Test fun acceptsBomAndCrlf() { assertEquals(LookResult.Ok(minimal), LookCodec.decode("\uFEFF" + LookCodec.encode(minimal).replace("\n", "\r\n"))) }
    @Test fun tooNewSaysUpdate() {
        assertEquals(LookResult.TooNew, LookCodec.decode(JSONObject(LookCodec.encode(minimal)).put("version", 99).toString()))
    }
    @Test fun collectsAllErrorsInDocumentOrder() {
        val text = """{"format":"ondalune-theme","version":1,"id":"11111111-1111-4111-8111-111111111111","name":"My look","hero":{"shapes":"oops","layout":"oops"},"text":{"monoBadges":3}}"""
        val result = LookCodec.decode(text) as LookResult.Invalid
        assertEquals(listOf("hero.shapes", "hero.layout", "text.monoBadges"), result.errors.map { it.path })
    }
    @Test fun rejectsNullsTrailingTextInvalidNumbersAndCustomSeed() {
        for (fields in listOf("\"colors\":null", "\"feel\":{\"haptics\":null}", "\"colors\":{\"contrast\":2}", "\"navigation\":{\"buttons\":[]}", "\"colors\":{\"source\":\"custom\"}")) {
            val text = LookCodec.encode(minimal).dropLast(1) + "," + fields + "}"
            assertTrue("$text", LookCodec.decode(text) is LookResult.Invalid)
        }
        assertTrue(LookCodec.decode(LookCodec.encode(minimal) + "{}") is LookResult.Invalid)
    }
    @Test fun namesArePinnedAndExhaustive() {
        assertEquals(mapOf(AppThemeMode.SYSTEM to "system", AppThemeMode.LIGHT to "light", AppThemeMode.DARK to "dark", AppThemeMode.AMOLED to "black"), LookNames.AppThemeModes)
        assertEquals(AppThemeMode.entries.toSet(), LookNames.AppThemeModes.keys)
        assertEquals(AppThemeMode.entries.size, LookNames.AppThemeModes.values.toSet().size)
        assertEquals(mapOf(AppColorSource.COVER to "cover", AppColorSource.SOLID to "system", AppColorSource.CUSTOM to "custom"), LookNames.AppColorSources)
        assertEquals(AppColorSource.entries.toSet(), LookNames.AppColorSources.keys)
        assertEquals(AppColorSource.entries.size, LookNames.AppColorSources.values.toSet().size)
        assertEquals(mapOf(ThemePalette.TONAL_SPOT to "tonalSpot", ThemePalette.NEUTRAL to "neutral", ThemePalette.VIBRANT to "vibrant", ThemePalette.EXPRESSIVE to "expressive", ThemePalette.RAINBOW to "rainbow", ThemePalette.FRUIT_SALAD to "fruitSalad", ThemePalette.MONOCHROME to "monochrome", ThemePalette.FIDELITY to "fidelity", ThemePalette.CONTENT to "content"), LookNames.ThemePalettes)
        assertEquals(ThemePalette.entries.toSet(), LookNames.ThemePalettes.keys)
        assertEquals(ThemePalette.entries.size, LookNames.ThemePalettes.values.toSet().size)
        assertEquals(mapOf(AppFont.AUTO to "theme", AppFont.SYSTEM to "system", AppFont.FIGTREE to "figtree", AppFont.UNBOUNDED to "unbounded", AppFont.FLEX_WIDE to "flexWide", AppFont.FLEX to "robotoFlex", AppFont.BRICOLAGE to "bricolage", AppFont.SYNE to "syne", AppFont.FRAUNCES to "fraunces", AppFont.SPACE_GROTESK to "spaceGrotesk", AppFont.FREDOKA to "fredoka", AppFont.MONO to "mono"), LookNames.AppFonts)
        assertEquals(AppFont.entries.toSet(), LookNames.AppFonts.keys)
        assertEquals(AppFont.entries.size, LookNames.AppFonts.values.toSet().size)
        assertEquals(mapOf(CornerStylePreset.EXPRESSIVE_ROUNDED to "expressive", CornerStylePreset.PILL_ORGANIC to "pill", CornerStylePreset.SHARP_STUDIO to "studio"), LookNames.CornerStylePresets)
        assertEquals(CornerStylePreset.entries.toSet(), LookNames.CornerStylePresets.keys)
        assertEquals(CornerStylePreset.entries.size, LookNames.CornerStylePresets.values.toSet().size)
        assertEquals(mapOf(ArtShape.SQUIRCLE to "squircle", ArtShape.ROUNDED to "rounded", ArtShape.SQUARE to "square", ArtShape.CIRCLE to "circle", ArtShape.PILL to "pill", ArtShape.FLOWER to "flower", ArtShape.COOKIE to "cookie", ArtShape.CLOVER to "clover", ArtShape.SUNNY to "sunny", ArtShape.PUFFY to "puffy", ArtShape.GEM to "gem", ArtShape.ARCH to "arch", ArtShape.MIXED to "mixed"), LookNames.ArtShapes)
        assertEquals(ArtShape.entries.toSet(), LookNames.ArtShapes.keys)
        assertEquals(ArtShape.entries.size, LookNames.ArtShapes.values.toSet().size)
        assertEquals(mapOf(NowPlayingRow.FIXED to "fixed", NowPlayingRow.TONAL to "tonal", NowPlayingRow.TERTIARY to "tertiary", NowPlayingRow.SOLID to "solid", NowPlayingRow.SOFT to "soft"), LookNames.NowPlayingRows)
        assertEquals(NowPlayingRow.entries.toSet(), LookNames.NowPlayingRows.keys)
        assertEquals(NowPlayingRow.entries.size, LookNames.NowPlayingRows.values.toSet().size)
        assertEquals(mapOf(HeroLayout.SCATTER to "scatter", HeroLayout.ORBIT to "orbit", HeroLayout.STACK to "stack", HeroLayout.MOSAIC to "mosaic", HeroLayout.BLOOM to "bloom", HeroLayout.SKYLINE to "skyline", HeroLayout.DUO to "duo", HeroLayout.CONFETTI to "confetti"), LookNames.HeroLayouts)
        assertEquals(HeroLayout.entries.toSet(), LookNames.HeroLayouts.keys)
        assertEquals(HeroLayout.entries.size, LookNames.HeroLayouts.values.toSet().size)
        assertEquals(mapOf(HeroShapeSet.CLASSIC to "classic", HeroShapeSet.PETALS to "petals", HeroShapeSet.SPIKY to "spiky", HeroShapeSet.GEOMETRIC to "geometric", HeroShapeSet.PIXEL to "pixel", HeroShapeSet.MIXED to "mixed"), LookNames.HeroShapeSets)
        assertEquals(HeroShapeSet.entries.toSet(), LookNames.HeroShapeSets.keys)
        assertEquals(HeroShapeSet.entries.size, LookNames.HeroShapeSets.values.toSet().size)
        assertEquals(mapOf(HeroVariety.FIXED to "fixed", HeroVariety.EACH_MIX to "eachMix"), LookNames.HeroVarietys)
        assertEquals(HeroVariety.entries.toSet(), LookNames.HeroVarietys.keys)
        assertEquals(HeroVariety.entries.size, LookNames.HeroVarietys.values.toSet().size)
        assertEquals(mapOf(PlayerBackgroundAnimationStyle.ARTWORK_GLOW to "artworkGlow", PlayerBackgroundAnimationStyle.MESH_SPIN to "meshSpin", PlayerBackgroundAnimationStyle.COMIC to "comic", PlayerBackgroundAnimationStyle.RIPPLE to "ripple", PlayerBackgroundAnimationStyle.ARTWORK_REACTIVE to "artworkReactive", PlayerBackgroundAnimationStyle.TIDE to "tide", PlayerBackgroundAnimationStyle.LAVA to "lava", PlayerBackgroundAnimationStyle.ORBITS to "orbits", PlayerBackgroundAnimationStyle.STARDUST to "stardust"), LookNames.PlayerBackgroundAnimationStyles)
        assertEquals(PlayerBackgroundAnimationStyle.entries.toSet(), LookNames.PlayerBackgroundAnimationStyles.keys)
        assertEquals(PlayerBackgroundAnimationStyle.entries.size, LookNames.PlayerBackgroundAnimationStyles.values.toSet().size)
        assertEquals(mapOf(SeekBarStyle.SQUIGGLY_WAVE to "squiggly", SeekBarStyle.CLASSIC_LINEAR to "linear"), LookNames.SeekBarStyles)
        assertEquals(SeekBarStyle.entries.toSet(), LookNames.SeekBarStyles.keys)
        assertEquals(SeekBarStyle.entries.size, LookNames.SeekBarStyles.values.toSet().size)
        assertEquals(mapOf(DockStyle.FLOATING to "floating", DockStyle.STATIC to "standard", DockStyle.BALL to "ball"), LookNames.DockStyles)
        assertEquals(DockStyle.entries.toSet(), LookNames.DockStyles.keys)
        assertEquals(DockStyle.entries.size, LookNames.DockStyles.values.toSet().size)
        assertEquals(mapOf(MotionStyle.EXPRESSIVE to "expressive", MotionStyle.CALM to "calm"), LookNames.MotionStyles)
        assertEquals(MotionStyle.entries.toSet(), LookNames.MotionStyles.keys)
        assertEquals(MotionStyle.entries.size, LookNames.MotionStyles.values.toSet().size)
        assertEquals(mapOf(HomeSection.YOUR_MIX to "yourMix", HomeSection.MIXES to "mixes", HomeSection.QUICK_ACTIONS to "quickActions", HomeSection.FEATURED to "featured", HomeSection.JUMP_BACK_IN to "jumpBackIn", HomeSection.RECENTLY_ADDED to "recentlyAdded", HomeSection.FAVOURITE_TRACKS to "favouriteTracks", HomeSection.MOST_PLAYED to "mostPlayed", HomeSection.TOP_ARTISTS to "topArtists", HomeSection.RECENTLY_PLAYED to "recentlyPlayed", HomeSection.REDISCOVER to "rediscover", HomeSection.SOUND_PROFILES to "soundProfiles"), LookNames.HomeSections)
        assertEquals(HomeSection.entries.toSet(), LookNames.HomeSections.keys)
        assertEquals(HomeSection.entries.size, LookNames.HomeSections.values.toSet().size)
    }    @Test fun textLimitsCountUnicodeCharactersLikeTheSchema() {
        val look = minimal.copy(name = "🌙".repeat(60), author = "🎵".repeat(40), description = "✨".repeat(280))
        assertEquals(LookResult.Ok(look), LookCodec.decode(LookCodec.encode(look)))
        val tooLong = LookCodec.decode(LookCodec.encode(look.copy(name = "🌙".repeat(61)))) as LookResult.Invalid
        assertEquals("name", tooLong.errors.single().path)
    }

}
