package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OpenSubsonicRecipeTest {
    @Test fun musicBrainzIdIsParsedAndAbsentIdsStayNull() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            server.enqueue(MockResponse().setBody("""{"subsonic-response":{"status":"ok","playlist":{"entry":[
                {"id":"one","musicBrainzId":"8f3471b5-7e6a-48ad-87c8-0123456789ab"},
                {"id":"two"},{"id":"three","musicBrainzId":null},{"id":"four","musicBrainzId":""}
            ]}}}"""))
            val config = SubsonicServerConfig(name = "Test", baseUrl = server.url("/").toString(), username = "test", passwordOrToken = "test")
            val tracks = OpenSubsonicClient().fetchPlaylistSongs(config, "playlist")!!
            assertEquals(4, tracks.size)
            assertEquals("8f3471b5-7e6a-48ad-87c8-0123456789ab", tracks[0].musicBrainzId)
            tracks.drop(1).forEach { assertNull(it.musicBrainzId) }
        }
    }
}
