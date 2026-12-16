package io.github.roggzuay.ondalune.data.model

import android.content.res.Configuration

/** A tablet, whichever way it is held: not a phone on its side, nor a window made narrow on one. */
val Configuration.isTablet: Boolean get() = smallestScreenWidthDp >= 600

/** What the app calls the thing it runs on, "phone" or "tablet". Set when the app starts and when a foldable is opened or closed. */
@Volatile
var deviceWord: String = "phone"
    private set

/** [deviceWord] at the start of a sentence or a name. */
val deviceWordCapital: String get() = deviceWord.replaceFirstChar(Char::uppercase)

fun nameDevice(configuration: Configuration) {
    deviceWord = if (configuration.isTablet) "tablet" else "phone"
}
