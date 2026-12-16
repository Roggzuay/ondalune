package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.ui.components.releaseNumber
import io.github.roggzuay.ondalune.ui.components.IntroArt
import io.github.roggzuay.ondalune.ui.components.majorMinor
import io.github.roggzuay.ondalune.ui.components.releaseIntroPages
import io.github.roggzuay.ondalune.ui.components.newsOf
import io.github.roggzuay.ondalune.data.model.AlbumHeader
import io.github.roggzuay.ondalune.data.model.TabletDesk
import io.github.roggzuay.ondalune.data.model.DockStyle
import io.github.roggzuay.ondalune.data.model.PlayerBackgroundAnimationStyle
import io.github.roggzuay.ondalune.ui.components.whatsNewToShow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsNewTest {
    @Test
    fun majorMinorIgnoresPatchAndSuffix() {
        assertEquals("1.1", majorMinor("1.1.0-preview"))
        assertEquals("1.0", majorMinor("1.0.6.2-preview"))
        assertEquals("2.0", majorMinor("2.0"))
    }

    @Test
    fun updateToMinorReleaseShowsItsNotesOnce() {
        assertEquals("1.1", whatsNewToShow("1.1.0", lastSeen = null, isUpdate = true)?.version)
        assertEquals("1.1", whatsNewToShow("1.1.0", lastSeen = "1.0", isUpdate = true)?.version)
        assertNull(whatsNewToShow("1.1.0", lastSeen = "1.1", isUpdate = true))
    }

    @Test
    fun freshInstallsAndPatchReleasesStayQuiet() {
        assertNull(whatsNewToShow("1.1.0", lastSeen = null, isUpdate = false))
        assertNull(whatsNewToShow("1.1.2", lastSeen = "1.1", isUpdate = true))
        assertNull(whatsNewToShow("1.0.6", lastSeen = null, isUpdate = true))
    }

    @Test
    fun updatingTo22ShowsItsPagesOnceAndFreshInstallsStayQuiet() {
        assertEquals("2.2", whatsNewToShow("2.2.0", lastSeen = "2.1", isUpdate = true)?.version)
        assertNull(whatsNewToShow("2.2.0", lastSeen = "2.2", isUpdate = true))
        assertNull(whatsNewToShow("2.2.0", lastSeen = null, isUpdate = false))
        assertNull(whatsNewToShow("2.2.3", lastSeen = "2.2", isUpdate = true))
    }

    @Test
    fun theGitHubBuildExplainsYouTubeMusicThenOffersToSignInOrLater() {
        val pages = releaseIntroPages("2.2", youTube = true)!!
        assertEquals(
            listOf(
                IntroArt.YOUTUBE_LIBRARY, IntroArt.CATALOG_SEARCH, IntroArt.STREAM_ONLY, IntroArt.YOUTUBE_SIGN_IN,
                IntroArt.REPORT, IntroArt.ICON
            ),
            pages.map { it.art }
        )
        assertTrue(pages[0].body.contains("New: YouTube Music"))
        assertTrue(pages[1].body.contains("aren't in your library"))
        val streamOnly = pages[2].body
        assertTrue(streamOnly, streamOnly.contains("never downloads anything from YouTube"))
        assertTrue(streamOnly, streamOnly.contains("still download"))
        // Sign in only after reading what it does and doesn't do; later stays possible.
        assertEquals(listOf(3), pages.indices.filter { pages[it].youTubeSignIn })
        assertTrue(pages[3].body.contains("Later"))
        assertTrue(pages[3].body.contains("Settings → Music sources"))
    }

    @Test
    fun theBuildsWithoutYouTubeNeverMentionIt() {
        val pages = releaseIntroPages("2.2", youTube = false)!!
        assertEquals(listOf(IntroArt.REPORT, IntroArt.ICON), pages.map { it.art })
        assertTrue(pages.none { it.youTubeSignIn })
        pages.forEach { assertFalse(it.toString(), (it.title + it.body).contains("YouTube", ignoreCase = true)) }
    }

    @Test
    fun theGuideTo25SaysHowToReachEachNewThing() {
        val pages = releaseIntroPages("2.5")!!
        assertEquals(
            listOf(IntroArt.THEMES, IntroArt.REMIX, IntroArt.NAVIGATION, IntroArt.BALL, IntroArt.PAGES, IntroArt.ORBITS, IntroArt.SONGS),
            pages.map { it.art }
        )
        pages.forEach { page ->
            assertTrue(page.title, page.steps.size in 2..3 && page.steps.all { it.endsWith(".") && it.length < 90 })
            assertTrue(page.title, page.body.length < 200 && !page.youTubeSignIn)
        }
        // The names the steps send people to are the ones on the choices themselves.
        val words = pages.joinToString(" ") { it.body + it.steps.joinToString(" ") }
        for (name in listOf(DockStyle.BALL.label, AlbumHeader.BANNER.label, PlayerBackgroundAnimationStyle.ORBITS.label,
            PlayerBackgroundAnimationStyle.TIDE.label, PlayerBackgroundAnimationStyle.LAVA.label, PlayerBackgroundAnimationStyle.STARDUST.label))
            assertTrue(name, words.contains(name))
        // The same in every build, shown once after the update from any older one, and never on a fresh install.
        assertEquals(releaseIntroPages("2.5", youTube = true), releaseIntroPages("2.5", youTube = false))
        assertEquals("2.5", whatsNewToShow("2.5.0", lastSeen = "2.3", isUpdate = true)?.version)
        assertEquals("2.5", whatsNewToShow("2.5.0", lastSeen = "2.2", isUpdate = true)?.version)
        assertNull(whatsNewToShow("2.5.1", lastSeen = "2.5", isUpdate = true))
        assertNull(whatsNewToShow("2.5.0", lastSeen = null, isUpdate = false))
        assertEquals(pages.map { it.title }, newsOf("2.5")?.items)
        assertNull(newsOf("2.4"))
    }

    /** 2.5.1 is for tablets: on one, its page comes once; a phone that has 2.5 hears nothing. */
    @Test
    fun theNewsOf251IsForTabletsAndForWhoeverMissed25() {
        fun arts(lastSeen: String?, tablet: Boolean) = whatsNewToShow("2.5.1", lastSeen, isUpdate = true, tablet = tablet)?.pages?.map { it.art }
        val look = releaseIntroPages("2.5")!!.map { it.art }
        assertNull(arts("2.5", tablet = false))
        assertEquals(look, arts("2.3", tablet = false))
        assertEquals(look, arts(null, tablet = false))
        assertEquals(listOf(IntroArt.TABLET), arts("2.5", tablet = true))
        assertEquals(listOf(IntroArt.TABLET) + look, arts("2.3", tablet = true))
        assertNull(whatsNewToShow("2.5.1", lastSeen = null, isUpdate = false, tablet = true))
        // Once, also after a later patch, and whichever build of it this is.
        assertEquals("2.5.1", releaseNumber("2.5.1-preview"))
        assertNull(arts("2.5.1", tablet = true))
        assertEquals("its heading names what it is about", "2.5.1", whatsNewToShow("2.5.1", "2.5", isUpdate = true, tablet = true)?.version)
        assertEquals("2.5", whatsNewToShow("2.5.1", "2.3", isUpdate = true, tablet = true)?.version)
        assertNull(whatsNewToShow("2.5.2", lastSeen = "2.5.1", isUpdate = true, tablet = true))
        assertNull(whatsNewToShow("2.2.3", lastSeen = "2.2", isUpdate = true, tablet = true))
        // Asked for in Settings, all of it is there.
        assertEquals(look, newsOf("2.5")?.pages?.map { it.art })
        assertEquals(listOf(IntroArt.TABLET) + look, newsOf("2.5", tablet = true)?.pages?.map { it.art })
        val page = releaseIntroPages("2.5", tablet = true, since = "2.5")!!.single()
        assertTrue(page.steps.size in 2..3 && page.steps.all { it.endsWith(".") && it.length < 90 } && page.body.length < 200)
        for (desk in listOf(TabletDesk.STUDIO, TabletDesk.GALLERY, TabletDesk.LISTENING)) assertTrue(desk.label, page.steps[1].contains(desk.label))
    }

    @Test
    fun onlyReleasesWithPagesGetThem() {
        assertNull(releaseIntroPages("2.0"))
        assertNull(releaseIntroPages("2.1"))
        assertNotNull(releaseIntroPages("2.2"))
        // 2.0 still has its dialog notes.
        assertEquals("2.0", whatsNewToShow("2.0.1", lastSeen = "1.8", isUpdate = true)?.version)
    }
}
