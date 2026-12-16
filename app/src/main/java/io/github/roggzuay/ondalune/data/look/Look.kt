package io.github.roggzuay.ondalune.data.look

import io.github.roggzuay.ondalune.data.model.*

enum class LookSection(val label: String) {
    COLORS("Colours"),
    TEXT("Fonts"),
    SHAPES("Shapes"),
    LISTS("Lists"),
    HOME("Home"),
    HERO("Hero"),
    PLAYER("Player"),
    NAVIGATION("Navigation"),
    FEEL("Feel"),
    LIBRARY("Library page"),
    ALBUM("Album page"),
    ARTIST("Artist page")
}

sealed interface HomeChoice {
    data object Default : HomeChoice
    data class Sections(val list: List<HomeSection>) : HomeChoice
}

data class LookColors(
    val mode: AppThemeMode? = null,
    val source: AppColorSource? = null,
    val seed: String? = null,
    val palette: ThemePalette? = null,
    val contrast: Float? = null
)

data class LookText(
    val header: AppFont? = null,
    val body: AppFont? = null,
    val monoBadges: Boolean? = null,
    val eyebrows: Boolean? = null
)

data class LookShapes(
    val corners: CornerStylePreset? = null,
    val art: ArtShape? = null,
    val rowArt: ArtShape? = null,
    val artBorder: Boolean? = null,
    val standardShapes: Boolean? = null
)

data class LookLists(
    val cardRows: Boolean? = null,
    val cardTiles: Boolean? = null,
    val shelfPlayButtons: Boolean? = null,
    val nowPlayingRow: NowPlayingRow? = null,
    val codecBadges: Boolean? = null,
    /** The rest of this part's options, from its table in [PageOptionFields]. */
    val options: OptionPatch = OptionPatch()
)

data class LookHome(
    val sections: HomeChoice? = null,
    /** The rest of this part's options, from its table in [PageOptionFields]. */
    val options: OptionPatch = OptionPatch()
)

data class LookHero(
    val layout: HeroLayout? = null,
    val shapes: HeroShapeSet? = null,
    val variety: HeroVariety? = null
)

data class LookPlayer(
    val background: PlayerBackgroundAnimationStyle? = null,
    val seekBar: SeekBarStyle? = null,
    val remainingTime: Boolean? = null,
    val formatBadge: Boolean? = null,
    val starButton: Boolean? = null
)

data class LookNavigation(
    val dock: DockStyle? = null,
    val hideMiniPlayerOnScroll: Boolean? = null,
    val buttons: NavigationLayout? = null,
    /** The rest of this part's options, from its table in [PageOptionFields]. */
    val options: OptionPatch = OptionPatch()
)

data class LookFeel(
    val motion: MotionStyle? = null,
    val haptics: Boolean? = null
)

data class Look(
    val id: String,
    val name: String,
    val author: String? = null,
    val description: String? = null,
    val createdAt: String? = null,
    val colors: LookColors? = null,
    val text: LookText? = null,
    val shapes: LookShapes? = null,
    val lists: LookLists? = null,
    val home: LookHome? = null,
    val hero: LookHero? = null,
    val player: LookPlayer? = null,
    val navigation: LookNavigation? = null,
    val feel: LookFeel? = null,
    val library: OptionPatch? = null,
    val album: OptionPatch? = null,
    val artist: OptionPatch? = null
) {
    val sections: Set<LookSection> get() = setOfNotNull(
        LookSection.COLORS.takeIf { colors != null },
        LookSection.TEXT.takeIf { text != null },
        LookSection.SHAPES.takeIf { shapes != null },
        LookSection.LISTS.takeIf { lists != null },
        LookSection.HOME.takeIf { home != null },
        LookSection.HERO.takeIf { hero != null },
        LookSection.PLAYER.takeIf { player != null },
        LookSection.NAVIGATION.takeIf { navigation != null },
        LookSection.FEEL.takeIf { feel != null },
        LookSection.LIBRARY.takeIf { library != null },
        LookSection.ALBUM.takeIf { album != null },
        LookSection.ARTIST.takeIf { artist != null }
    )
}
