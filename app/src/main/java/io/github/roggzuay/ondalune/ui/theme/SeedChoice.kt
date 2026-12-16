package io.github.roggzuay.ondalune.ui.theme

import io.github.roggzuay.ondalune.data.model.AppColorSource
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings

/**
 * The colour the app is painted from: the portrait on an artist's page, else the playing cover or
 * the listener's own colour, whichever they chose. Null is the phone's Material You colours.
 */
fun appSeedHex(portraitSeed: String?, coverSeed: String?, settings: PlayerCustomizationSettings): String? =
    portraitSeed ?: when (settings.appColorSource) {
        AppColorSource.COVER -> coverSeed
        AppColorSource.CUSTOM -> settings.colorSeedHex
        AppColorSource.SOLID -> null
    }
