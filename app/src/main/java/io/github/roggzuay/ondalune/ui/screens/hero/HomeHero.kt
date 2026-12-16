package io.github.roggzuay.ondalune.ui.screens.hero

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.roggzuay.ondalune.data.model.HeroVariety
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import io.github.roggzuay.ondalune.ui.screens.HeroLaunch
import io.github.roggzuay.ondalune.ui.screens.LookActions
import io.github.roggzuay.ondalune.ui.screens.YourMixHero
import io.github.roggzuay.ondalune.ui.screens.mixKey
import io.github.roggzuay.ondalune.ui.viewmodel.HomeShelves
import kotlinx.coroutines.Job

/** Your Mix on Home, in the chosen style or a new one for each mix. Holding it opens the style sheet. */
@Composable
fun HomeHero(
    settings: PlayerCustomizationSettings,
    look: LookActions,
    shelves: HomeShelves,
    onPlay: (startAfter: Job?) -> Job?,
    onNewMix: () -> Unit,
    onMakeAMix: () -> Unit,
    onOpenPlayer: () -> Unit,
    heroLaunch: HeroLaunch = remember { HeroLaunch() }
) {
    val style = rememberHeroStyle(settings, shelves)
    val stored = style.encode()
    // Kept so the mix looks the same after a restart, and the next one knows what to differ from.
    if (settings.heroVariety == HeroVariety.EACH_MIX && shelves.yourMix.isNotEmpty()) {
        LaunchedEffect(stored) { if (settings.heroLast != stored) look.setHeroLast(stored) }
    }
    var styling by rememberSaveable { mutableStateOf(false) }
    YourMixHero(
        shelves = shelves,
        onPlay = onPlay,
        onNewMix = onNewMix,
        onMakeAMix = onMakeAMix,
        onOpenPlayer = onOpenPlayer,
        heroLaunch = heroLaunch,
        layout = style.layout,
        shapes = style.shapes,
        onLongPress = { styling = true }
    )
    if (styling) HeroStyleSheet(settings, shelves, look, onDismiss = { styling = false })
}

@Composable
internal fun rememberHeroStyle(settings: PlayerCustomizationSettings, shelves: HomeShelves): HeroDeal {
    val mixKey = remember(shelves) { shelves.mixKey }
    return remember(mixKey, settings.heroLayout, settings.heroShapes, settings.heroVariety, settings.heroLast) {
        heroStyle(settings, mixKey, hasMix = shelves.yourMix.isNotEmpty())
    }
}
