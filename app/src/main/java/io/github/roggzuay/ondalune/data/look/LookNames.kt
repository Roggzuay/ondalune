package io.github.roggzuay.ondalune.data.look

import io.github.roggzuay.ondalune.data.model.*

/** Stable JSON names; enum renames must not silently change shared themes. */
object LookNames {
    val AppThemeModes: Map<AppThemeMode, String> = AppThemeMode.entries.associateWith {
        when (it) {
            AppThemeMode.SYSTEM -> "system"
            AppThemeMode.LIGHT -> "light"
            AppThemeMode.DARK -> "dark"
            AppThemeMode.AMOLED -> "black"
        }
    }
    val AppColorSources: Map<AppColorSource, String> = AppColorSource.entries.associateWith {
        when (it) {
            AppColorSource.COVER -> "cover"
            AppColorSource.SOLID -> "system"
            AppColorSource.CUSTOM -> "custom"
        }
    }
    val ThemePalettes: Map<ThemePalette, String> = ThemePalette.entries.associateWith {
        when (it) {
            ThemePalette.TONAL_SPOT -> "tonalSpot"
            ThemePalette.NEUTRAL -> "neutral"
            ThemePalette.VIBRANT -> "vibrant"
            ThemePalette.EXPRESSIVE -> "expressive"
            ThemePalette.RAINBOW -> "rainbow"
            ThemePalette.FRUIT_SALAD -> "fruitSalad"
            ThemePalette.MONOCHROME -> "monochrome"
            ThemePalette.FIDELITY -> "fidelity"
            ThemePalette.CONTENT -> "content"
        }
    }
    val AppFonts: Map<AppFont, String> = AppFont.entries.associateWith {
        when (it) {
            AppFont.AUTO -> "theme"
            AppFont.SYSTEM -> "system"
            AppFont.FIGTREE -> "figtree"
            AppFont.UNBOUNDED -> "unbounded"
            AppFont.FLEX_WIDE -> "flexWide"
            AppFont.FLEX -> "robotoFlex"
            AppFont.BRICOLAGE -> "bricolage"
            AppFont.SYNE -> "syne"
            AppFont.FRAUNCES -> "fraunces"
            AppFont.SPACE_GROTESK -> "spaceGrotesk"
            AppFont.FREDOKA -> "fredoka"
            AppFont.MONO -> "mono"
        }
    }
    val CornerStylePresets: Map<CornerStylePreset, String> = CornerStylePreset.entries.associateWith {
        when (it) {
            CornerStylePreset.EXPRESSIVE_ROUNDED -> "expressive"
            CornerStylePreset.PILL_ORGANIC -> "pill"
            CornerStylePreset.SHARP_STUDIO -> "studio"
        }
    }
    val ArtShapes: Map<ArtShape, String> = ArtShape.entries.associateWith {
        when (it) {
            ArtShape.SQUIRCLE -> "squircle"
            ArtShape.ROUNDED -> "rounded"
            ArtShape.SQUARE -> "square"
            ArtShape.CIRCLE -> "circle"
            ArtShape.PILL -> "pill"
            ArtShape.FLOWER -> "flower"
            ArtShape.COOKIE -> "cookie"
            ArtShape.CLOVER -> "clover"
            ArtShape.SUNNY -> "sunny"
            ArtShape.PUFFY -> "puffy"
            ArtShape.GEM -> "gem"
            ArtShape.ARCH -> "arch"
            ArtShape.MIXED -> "mixed"
        }
    }
    val NowPlayingRows: Map<NowPlayingRow, String> = NowPlayingRow.entries.associateWith {
        when (it) {
            NowPlayingRow.FIXED -> "fixed"
            NowPlayingRow.TONAL -> "tonal"
            NowPlayingRow.TERTIARY -> "tertiary"
            NowPlayingRow.SOLID -> "solid"
            NowPlayingRow.SOFT -> "soft"
        }
    }
    val HeroLayouts: Map<HeroLayout, String> = HeroLayout.entries.associateWith {
        when (it) {
            HeroLayout.SCATTER -> "scatter"
            HeroLayout.ORBIT -> "orbit"
            HeroLayout.STACK -> "stack"
            HeroLayout.MOSAIC -> "mosaic"
            HeroLayout.BLOOM -> "bloom"
            HeroLayout.SKYLINE -> "skyline"
            HeroLayout.DUO -> "duo"
            HeroLayout.CONFETTI -> "confetti"
        }
    }
    val HeroShapeSets: Map<HeroShapeSet, String> = HeroShapeSet.entries.associateWith {
        when (it) {
            HeroShapeSet.CLASSIC -> "classic"
            HeroShapeSet.PETALS -> "petals"
            HeroShapeSet.SPIKY -> "spiky"
            HeroShapeSet.GEOMETRIC -> "geometric"
            HeroShapeSet.PIXEL -> "pixel"
            HeroShapeSet.MIXED -> "mixed"
        }
    }
    val HeroVarietys: Map<HeroVariety, String> = HeroVariety.entries.associateWith {
        when (it) {
            HeroVariety.FIXED -> "fixed"
            HeroVariety.EACH_MIX -> "eachMix"
        }
    }
    val PlayerBackgroundAnimationStyles: Map<PlayerBackgroundAnimationStyle, String> = PlayerBackgroundAnimationStyle.entries.associateWith {
        when (it) {
            PlayerBackgroundAnimationStyle.ARTWORK_GLOW -> "artworkGlow"
            PlayerBackgroundAnimationStyle.MESH_SPIN -> "meshSpin"
            PlayerBackgroundAnimationStyle.COMIC -> "comic"
            PlayerBackgroundAnimationStyle.RIPPLE -> "ripple"
            PlayerBackgroundAnimationStyle.ARTWORK_REACTIVE -> "artworkReactive"
            PlayerBackgroundAnimationStyle.TIDE -> "tide"
            PlayerBackgroundAnimationStyle.LAVA -> "lava"
            PlayerBackgroundAnimationStyle.ORBITS -> "orbits"
            PlayerBackgroundAnimationStyle.STARDUST -> "stardust"
        }
    }
    val SeekBarStyles: Map<SeekBarStyle, String> = SeekBarStyle.entries.associateWith {
        when (it) {
            SeekBarStyle.SQUIGGLY_WAVE -> "squiggly"
            SeekBarStyle.CLASSIC_LINEAR -> "linear"
        }
    }
    val DockStyles: Map<DockStyle, String> = DockStyle.entries.associateWith {
        when (it) {
            DockStyle.FLOATING -> "floating"
            DockStyle.STATIC -> "standard"
            DockStyle.BALL -> "ball"
        }
    }
    val MotionStyles: Map<MotionStyle, String> = MotionStyle.entries.associateWith {
        when (it) {
            MotionStyle.EXPRESSIVE -> "expressive"
            MotionStyle.CALM -> "calm"
        }
    }
    val HomeSections: Map<HomeSection, String> = HomeSection.entries.associateWith {
        when (it) {
            HomeSection.YOUR_MIX -> "yourMix"
            HomeSection.MIXES -> "mixes"
            HomeSection.QUICK_ACTIONS -> "quickActions"
            HomeSection.FEATURED -> "featured"
            HomeSection.JUMP_BACK_IN -> "jumpBackIn"
            HomeSection.RECENTLY_ADDED -> "recentlyAdded"
            HomeSection.FAVOURITE_TRACKS -> "favouriteTracks"
            HomeSection.MOST_PLAYED -> "mostPlayed"
            HomeSection.TOP_ARTISTS -> "topArtists"
            HomeSection.RECENTLY_PLAYED -> "recentlyPlayed"
            HomeSection.REDISCOVER -> "rediscover"
            HomeSection.SOUND_PROFILES -> "soundProfiles"
        }
    }
}
