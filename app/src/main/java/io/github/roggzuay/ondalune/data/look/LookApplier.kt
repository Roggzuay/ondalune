package io.github.roggzuay.ondalune.data.look

import io.github.roggzuay.ondalune.data.model.*

object LookApplier {
    fun apply(settings: PlayerCustomizationSettings, look: Look, sections: Set<LookSection> = LookSection.entries.toSet()): PlayerCustomizationSettings {
        var next = settings
        if (LookSection.COLORS in sections) look.colors?.let { part -> next = next.copy(
            themeMode = part.mode ?: next.themeMode,
            appColorSource = part.source ?: next.appColorSource,
            colorSeedHex = part.seed ?: next.colorSeedHex,
            paletteStyle = part.palette ?: next.paletteStyle,
            contrast = part.contrast ?: next.contrast
        ) }
        if (LookSection.TEXT in sections) look.text?.let { part -> next = next.copy(
            headerFont = part.header ?: next.headerFont,
            bodyFont = part.body ?: next.bodyFont,
            monoBadges = part.monoBadges ?: next.monoBadges,
            eyebrows = part.eyebrows ?: next.eyebrows
        ) }
        if (LookSection.SHAPES in sections) look.shapes?.let { part -> next = next.copy(
            cornerStylePreset = part.corners ?: next.cornerStylePreset,
            artShape = part.art ?: next.artShape,
            rowArtShape = part.rowArt ?: next.rowArtShape,
            artBorder = part.artBorder ?: next.artBorder,
            standardShapes = part.standardShapes ?: next.standardShapes
        ) }
        if (LookSection.LISTS in sections) look.lists?.let { part -> next = next.copy(
            cardRows = part.cardRows ?: next.cardRows,
            cardTiles = part.cardTiles ?: next.cardTiles,
            shelfPlayButtons = part.shelfPlayButtons ?: next.shelfPlayButtons,
            nowPlayingRow = part.nowPlayingRow ?: next.nowPlayingRow,
            showCodecBadgesInLists = part.codecBadges ?: next.showCodecBadgesInLists,
            pages = next.pages.copy(lists = part.options.applyTo(PageOptionFields.Lists, next.pages.lists))
        ) }
        if (LookSection.HOME in sections) look.home?.let { part -> next = next.copy(
            homeSections = when (val choice = part.sections) { HomeChoice.Default -> emptyList(); is HomeChoice.Sections -> choice.list; null -> next.homeSections },
            pages = next.pages.copy(home = part.options.applyTo(PageOptionFields.Home, next.pages.home))
        ) }
        if (LookSection.HERO in sections) look.hero?.let { part -> next = next.copy(
            heroLayout = part.layout ?: next.heroLayout,
            heroShapes = part.shapes ?: next.heroShapes,
            heroVariety = part.variety ?: next.heroVariety
        ) }
        if (LookSection.PLAYER in sections) look.player?.let { part -> next = next.copy(
            playerBackgroundStyle = part.background ?: next.playerBackgroundStyle,
            seekBarStyle = part.seekBar ?: next.seekBarStyle,
            animatedSquigglyWave = part.seekBar?.let { it == SeekBarStyle.SQUIGGLY_WAVE } ?: next.animatedSquigglyWave,
            showRemainingTime = part.remainingTime ?: next.showRemainingTime,
            showTechnicalFormatBadge = part.formatBadge ?: next.showTechnicalFormatBadge,
            showPlayerStarButton = part.starButton ?: next.showPlayerStarButton
        ) }
        if (LookSection.NAVIGATION in sections) look.navigation?.let { part -> next = next.copy(
            dockStyle = part.dock ?: next.dockStyle,
            hideMiniPlayerOnScroll = part.hideMiniPlayerOnScroll ?: next.hideMiniPlayerOnScroll,
            navigationLayout = part.buttons ?: next.navigationLayout,
            pages = next.pages.copy(nav = part.options.applyTo(PageOptionFields.Nav, next.pages.nav))
        ) }
        if (LookSection.FEEL in sections) look.feel?.let { part -> next = next.copy(
            motionStyle = part.motion ?: next.motionStyle,
            hapticWobbleButtons = part.haptics ?: next.hapticWobbleButtons
        ) }
        if (LookSection.LIBRARY in sections) look.library?.let { part ->
            next = next.copy(pages = next.pages.copy(library = part.applyTo(PageOptionFields.Library, next.pages.library)))
        }
        if (LookSection.ALBUM in sections) look.album?.let { part ->
            next = next.copy(pages = next.pages.copy(album = part.applyTo(PageOptionFields.Album, next.pages.album)))
        }
        if (LookSection.ARTIST in sections) look.artist?.let { part ->
            next = next.copy(pages = next.pages.copy(artist = part.applyTo(PageOptionFields.Artist, next.pages.artist)))
        }
        return next
    }

    fun capture(settings: PlayerCustomizationSettings, id: String, name: String, author: String? = null, description: String? = null, createdAt: String? = null): Look = Look(
        id = id, name = name, author = author, description = description, createdAt = createdAt,
        colors = LookColors(
            mode = settings.themeMode,
            source = settings.appColorSource,
            seed = settings.colorSeedHex,
            palette = settings.paletteStyle,
            contrast = settings.contrast
        ),
        text = LookText(
            header = settings.headerFont,
            body = settings.bodyFont,
            monoBadges = settings.monoBadges,
            eyebrows = settings.eyebrows
        ),
        shapes = LookShapes(
            corners = settings.cornerStylePreset,
            art = settings.artShape,
            rowArt = settings.rowArtShape,
            artBorder = settings.artBorder,
            standardShapes = settings.standardShapes
        ),
        lists = LookLists(
            cardRows = settings.cardRows,
            cardTiles = settings.cardTiles,
            shelfPlayButtons = settings.shelfPlayButtons,
            nowPlayingRow = settings.nowPlayingRow,
            codecBadges = settings.showCodecBadgesInLists,
            options = PageOptionFields.Lists.capture(settings.pages.lists)
        ),
        home = LookHome(
            sections = if (settings.homeSections.isEmpty()) HomeChoice.Default else HomeChoice.Sections(settings.homeSections),
            options = PageOptionFields.Home.capture(settings.pages.home)
        ),
        hero = LookHero(
            layout = settings.heroLayout,
            shapes = settings.heroShapes,
            variety = settings.heroVariety
        ),
        player = LookPlayer(
            background = settings.playerBackgroundStyle,
            seekBar = if (settings.animatedSquigglyWave) SeekBarStyle.SQUIGGLY_WAVE else SeekBarStyle.CLASSIC_LINEAR,
            remainingTime = settings.showRemainingTime,
            formatBadge = settings.showTechnicalFormatBadge,
            starButton = settings.showPlayerStarButton
        ),
        navigation = LookNavigation(
            dock = settings.dockStyle,
            hideMiniPlayerOnScroll = settings.hideMiniPlayerOnScroll,
            buttons = settings.navigationLayout,
            options = PageOptionFields.Nav.capture(settings.pages.nav)
        ),
        feel = LookFeel(
            motion = settings.motionStyle,
            haptics = settings.hapticWobbleButtons
        ),
        library = PageOptionFields.Library.capture(settings.pages.library),
        album = PageOptionFields.Album.capture(settings.pages.album),
        artist = PageOptionFields.Artist.capture(settings.pages.artist)
    )

    fun isEdited(settings: PlayerCustomizationSettings, look: Look): Boolean {
        val applied = apply(settings, look)
        return applied.copy(colorSeedHex = applied.colorSeedHex.uppercase()) != settings.copy(colorSeedHex = settings.colorSeedHex.uppercase())
    }
}
