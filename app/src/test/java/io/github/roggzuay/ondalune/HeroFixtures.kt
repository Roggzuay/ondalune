package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.viewmodel.HomeShelves

/** A mix of [albums] songs, each from its own album, so each brings a cover. */
fun mixOf(albums: Int, name: String = "a") = HomeShelves(yourMix = List(albums) { i ->
    SubsonicTrack(
        id = "$name$i", serverId = 1, title = "Song $i", artist = "Artist $i", artistId = "ar$i",
        album = "Album $i", albumId = "al$name$i", durationSec = 200, bitRate = 320, suffix = "MP3"
    )
})
