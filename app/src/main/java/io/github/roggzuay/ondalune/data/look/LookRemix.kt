package io.github.roggzuay.ondalune.data.look

import io.github.roggzuay.ondalune.data.model.AlbumBackdrop
import io.github.roggzuay.ondalune.data.model.AlbumHeader
import io.github.roggzuay.ondalune.data.model.AppColorSource
import io.github.roggzuay.ondalune.data.model.AppFont
import io.github.roggzuay.ondalune.data.model.ArtShape
import io.github.roggzuay.ondalune.data.model.CornerStylePreset
import io.github.roggzuay.ondalune.data.model.HeroLayout
import io.github.roggzuay.ondalune.data.model.HeroShapeSet
import io.github.roggzuay.ondalune.data.model.ItemSize
import io.github.roggzuay.ondalune.data.model.NowPlayingRow
import io.github.roggzuay.ondalune.data.model.PlayerBackgroundAnimationStyle
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import io.github.roggzuay.ondalune.data.model.SeekBarStyle
import io.github.roggzuay.ondalune.data.model.ThemePalette
import java.util.UUID
import kotlin.math.abs
import kotlin.random.Random

/**
 * Deals a look at random that still hangs together. Every deal starts from a [Mood], a family of
 * fonts, shapes, hues and layouts that belong side by side, and draws each part from it. Light or
 * dark, motion, haptics and where things sit are left alone: those are habits, not looks.
 */
object LookRemix {
    /** The parts a remix deals, in the order their reels stop. */
    val Reels = listOf(
        LookSection.COLORS, LookSection.TEXT, LookSection.SHAPES, LookSection.LISTS,
        LookSection.HERO, LookSection.PLAYER, LookSection.ALBUM
    )

    class Mood(
        val name: String,
        val hues: List<Int>,
        val palettes: List<ThemePalette>,
        val headers: List<AppFont>,
        val bodies: List<AppFont>,
        val corners: List<CornerStylePreset>,
        val covers: List<ArtShape>,
        val rows: List<NowPlayingRow>,
        val layouts: List<HeroLayout>,
        val shapes: List<HeroShapeSet>,
        val backgrounds: List<PlayerBackgroundAnimationStyle>,
        val albums: List<AlbumHeader>,
        val seekBar: SeekBarStyle,
        val mono: Boolean = false,
        val kicker: Boolean = false
    )

    val Moods = listOf(
        Mood(
            "Atom Boy", hues = listOf(8, 190, 48), palettes = listOf(ThemePalette.VIBRANT, ThemePalette.EXPRESSIVE),
            headers = listOf(AppFont.UNBOUNDED, AppFont.FLEX_WIDE), bodies = listOf(AppFont.FIGTREE, AppFont.FLEX),
            corners = listOf(CornerStylePreset.EXPRESSIVE_ROUNDED), covers = listOf(ArtShape.SQUIRCLE, ArtShape.SUNNY, ArtShape.ARCH),
            rows = listOf(NowPlayingRow.FIXED, NowPlayingRow.SOLID), layouts = listOf(HeroLayout.ORBIT, HeroLayout.BLOOM, HeroLayout.SCATTER),
            shapes = listOf(HeroShapeSet.CLASSIC, HeroShapeSet.GEOMETRIC),
            backgrounds = listOf(PlayerBackgroundAnimationStyle.ORBITS, PlayerBackgroundAnimationStyle.RIPPLE),
            albums = listOf(AlbumHeader.POSTER, AlbumHeader.CARD), seekBar = SeekBarStyle.SQUIGGLY_WAVE
        ),
        Mood(
            "Rubber Hose", hues = listOf(38, 14, 355), palettes = listOf(ThemePalette.FRUIT_SALAD, ThemePalette.VIBRANT),
            headers = listOf(AppFont.FREDOKA, AppFont.BRICOLAGE), bodies = listOf(AppFont.FREDOKA, AppFont.FIGTREE),
            corners = listOf(CornerStylePreset.PILL_ORGANIC), covers = listOf(ArtShape.COOKIE, ArtShape.CLOVER, ArtShape.PUFFY),
            rows = listOf(NowPlayingRow.FIXED, NowPlayingRow.TERTIARY), layouts = listOf(HeroLayout.CONFETTI, HeroLayout.SCATTER, HeroLayout.BLOOM),
            shapes = listOf(HeroShapeSet.PETALS, HeroShapeSet.CLASSIC),
            backgrounds = listOf(PlayerBackgroundAnimationStyle.COMIC, PlayerBackgroundAnimationStyle.LAVA),
            albums = listOf(AlbumHeader.POSTER), seekBar = SeekBarStyle.SQUIGGLY_WAVE
        ),
        Mood(
            "Chrome 2001", hues = listOf(205, 285, 165), palettes = listOf(ThemePalette.FIDELITY, ThemePalette.EXPRESSIVE),
            headers = listOf(AppFont.SYNE, AppFont.SPACE_GROTESK), bodies = listOf(AppFont.SPACE_GROTESK, AppFont.FLEX),
            corners = listOf(CornerStylePreset.PILL_ORGANIC, CornerStylePreset.EXPRESSIVE_ROUNDED), covers = listOf(ArtShape.CIRCLE, ArtShape.PILL, ArtShape.SQUIRCLE),
            rows = listOf(NowPlayingRow.TONAL, NowPlayingRow.SOLID), layouts = listOf(HeroLayout.ORBIT, HeroLayout.DUO, HeroLayout.STACK),
            shapes = listOf(HeroShapeSet.GEOMETRIC, HeroShapeSet.MIXED),
            backgrounds = listOf(PlayerBackgroundAnimationStyle.MESH_SPIN, PlayerBackgroundAnimationStyle.TIDE, PlayerBackgroundAnimationStyle.ARTWORK_REACTIVE),
            albums = listOf(AlbumHeader.BANNER, AlbumHeader.CARD), seekBar = SeekBarStyle.CLASSIC_LINEAR
        ),
        Mood(
            "Arcade", hues = listOf(120, 320, 52), palettes = listOf(ThemePalette.RAINBOW, ThemePalette.VIBRANT),
            headers = listOf(AppFont.MONO, AppFont.SPACE_GROTESK), bodies = listOf(AppFont.SPACE_GROTESK, AppFont.MONO),
            corners = listOf(CornerStylePreset.SHARP_STUDIO), covers = listOf(ArtShape.SQUARE, ArtShape.GEM, ArtShape.ROUNDED),
            rows = listOf(NowPlayingRow.SOLID, NowPlayingRow.FIXED), layouts = listOf(HeroLayout.MOSAIC, HeroLayout.SKYLINE),
            shapes = listOf(HeroShapeSet.PIXEL, HeroShapeSet.SPIKY),
            backgrounds = listOf(PlayerBackgroundAnimationStyle.STARDUST, PlayerBackgroundAnimationStyle.COMIC),
            albums = listOf(AlbumHeader.CARD, AlbumHeader.BANNER), seekBar = SeekBarStyle.CLASSIC_LINEAR, mono = true, kicker = true
        ),
        Mood(
            "Gramophone", hues = listOf(28, 80, 340), palettes = listOf(ThemePalette.TONAL_SPOT, ThemePalette.CONTENT),
            headers = listOf(AppFont.FRAUNCES), bodies = listOf(AppFont.FIGTREE, AppFont.FLEX),
            corners = listOf(CornerStylePreset.EXPRESSIVE_ROUNDED, CornerStylePreset.SHARP_STUDIO), covers = listOf(ArtShape.ROUNDED, ArtShape.ARCH, ArtShape.CIRCLE),
            rows = listOf(NowPlayingRow.SOFT, NowPlayingRow.TONAL), layouts = listOf(HeroLayout.STACK, HeroLayout.DUO, HeroLayout.SKYLINE),
            shapes = listOf(HeroShapeSet.CLASSIC, HeroShapeSet.PETALS),
            backgrounds = listOf(PlayerBackgroundAnimationStyle.ARTWORK_GLOW, PlayerBackgroundAnimationStyle.ARTWORK_REACTIVE),
            albums = listOf(AlbumHeader.POSTER, AlbumHeader.BANNER), seekBar = SeekBarStyle.CLASSIC_LINEAR, kicker = true
        ),
        Mood(
            "Night Bus", hues = listOf(260, 230, 350), palettes = listOf(ThemePalette.EXPRESSIVE, ThemePalette.NEUTRAL),
            headers = listOf(AppFont.BRICOLAGE, AppFont.SYNE), bodies = listOf(AppFont.FIGTREE, AppFont.SPACE_GROTESK),
            corners = listOf(CornerStylePreset.EXPRESSIVE_ROUNDED), covers = listOf(ArtShape.SQUIRCLE, ArtShape.FLOWER, ArtShape.MIXED),
            rows = listOf(NowPlayingRow.SOFT, NowPlayingRow.TERTIARY), layouts = listOf(HeroLayout.SKYLINE, HeroLayout.MOSAIC, HeroLayout.BLOOM),
            shapes = listOf(HeroShapeSet.MIXED, HeroShapeSet.SPIKY),
            backgrounds = listOf(PlayerBackgroundAnimationStyle.TIDE, PlayerBackgroundAnimationStyle.STARDUST, PlayerBackgroundAnimationStyle.LAVA),
            albums = listOf(AlbumHeader.BANNER, AlbumHeader.POSTER), seekBar = SeekBarStyle.SQUIGGLY_WAVE
        )
    )

    /**
     * One deal. The same [seed] over the same [settings] always deals the same look, and each part
     * draws from luck of its own, so locking one never changes what the others get. [locked] parts
     * are absent from the result, which is how applying it leaves them as they are.
     */
    fun roll(settings: PlayerCustomizationSettings, locked: Set<LookSection>, seed: Long): Look {
        val mood = Moods[Random(seed).nextInt(Moods.size)]
        fun <T> part(section: LookSection, deal: (Random) -> T): T? =
            if (section in locked) null else deal(Random(seed * 31 + section.ordinal + 1))
        val album = settings.pages.album
        return Look(
            id = uuid(Random(seed)),
            name = mood.name,
            colors = part(LookSection.COLORS) { luck ->
                LookColors(
                    source = AppColorSource.CUSTOM,
                    seed = hex(
                        hue = (mood.hues.random(luck) + luck.nextInt(-12, 13) + 360) % 360,
                        saturation = luck.nextInt(62, 93) / 100f,
                        lightness = luck.nextInt(48, 63) / 100f
                    ),
                    palette = mood.palettes.random(luck),
                    contrast = 0f
                )
            },
            text = part(LookSection.TEXT) { luck ->
                LookText(mood.headers.other(settings.headerFont, luck), mood.bodies.random(luck), monoBadges = mood.mono, eyebrows = mood.kicker)
            },
            shapes = part(LookSection.SHAPES) { luck ->
                LookShapes(
                    corners = mood.corners.random(luck), art = mood.covers.other(settings.artShape, luck), rowArt = mood.covers.random(luck),
                    artBorder = luck.nextBoolean(), standardShapes = false
                )
            },
            lists = part(LookSection.LISTS) { luck ->
                LookLists(cardRows = luck.nextInt(3) == 0, cardTiles = luck.nextBoolean(), nowPlayingRow = mood.rows.other(settings.nowPlayingRow, luck))
            },
            hero = part(LookSection.HERO) { luck -> LookHero(mood.layouts.other(settings.heroLayout, luck), mood.shapes.random(luck)) },
            player = part(LookSection.PLAYER) { luck -> LookPlayer(mood.backgrounds.other(settings.playerBackgroundStyle, luck), mood.seekBar) },
            album = part(LookSection.ALBUM) { luck ->
                val header = mood.albums.other(album.header, luck)
                OptionPatch(
                    mapOf(
                        "header" to header,
                        "coverSize" to ItemSize.NORMAL,
                        "titlePlace" to header.usualTitle,
                        "boldTitle" to luck.nextBoolean(),
                        // Two sharp covers on top of each other fight; only a card or a poster may sit on one.
                        "backdrop" to if (header != AlbumHeader.BANNER && luck.nextInt(4) == 0) AlbumBackdrop.SHARP else AlbumBackdrop.BLUR,
                        "dim" to luck.nextInt(40, 71)
                    )
                )
            }
        )
    }

    /** Something other than [now] whenever there is a choice, so a spin is seen to do something. */
    private fun <T> List<T>.other(now: T, luck: Random): T = filter { it != now }.ifEmpty { this }.random(luck)

    private fun uuid(luck: Random): String {
        val high = (luck.nextLong() and 0x0FFFL.inv() and 0xF000L.inv()) or 0x4000L
        val low = (luck.nextLong() ushr 2) or Long.MIN_VALUE
        return UUID(high, low).toString()
    }

    internal fun hex(hue: Int, saturation: Float, lightness: Float): String {
        val chroma = (1f - abs(2f * lightness - 1f)) * saturation
        val x = chroma * (1f - abs((hue / 60f) % 2f - 1f))
        val m = lightness - chroma / 2f
        val (r, g, b) = when (hue / 60) {
            0 -> Triple(chroma, x, 0f)
            1 -> Triple(x, chroma, 0f)
            2 -> Triple(0f, chroma, x)
            3 -> Triple(0f, x, chroma)
            4 -> Triple(x, 0f, chroma)
            else -> Triple(chroma, 0f, x)
        }
        return listOf(r, g, b).joinToString("", prefix = "#") { "%02X".format(java.util.Locale.ROOT, ((it + m) * 255f).toInt().coerceIn(0, 255)) }
    }
}
