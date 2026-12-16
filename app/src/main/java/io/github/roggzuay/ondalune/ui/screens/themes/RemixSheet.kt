package io.github.roggzuay.ondalune.ui.screens.themes

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.look.Look
import io.github.roggzuay.ondalune.data.look.LookApplier
import io.github.roggzuay.ondalune.data.look.LookCodec
import io.github.roggzuay.ondalune.data.look.LookRemix
import io.github.roggzuay.ondalune.data.look.LookResult
import io.github.roggzuay.ondalune.data.look.LookSection
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import io.github.roggzuay.ondalune.ui.components.LocalHapticFeedbackManager
import io.github.roggzuay.ondalune.ui.theme.LocalReducedMotion
import io.github.roggzuay.ondalune.ui.theme.parseHexColor
import kotlinx.coroutines.delay
import kotlin.random.Random

private const val DraftId = "00000000-0000-4000-8000-000000000000"

/**
 * Remix: a fruit machine for looks. Each reel is one part of the look; spinning deals all of them
 * from one mood, and a locked reel holds what it shows. Nothing in the app changes until
 * [onUse], which hands over the look and the parts it covers.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemixSheet(
    base: PlayerCustomizationSettings,
    coverSeed: String?,
    onDismiss: () -> Unit,
    nextSeed: () -> Long = { Random.nextLong() },
    onUse: (Look, Set<LookSection>) -> Unit
) {
    // The draft is kept as theme text, so a turned phone keeps the spin.
    var draft by rememberSaveable { mutableStateOf(LookCodec.encode(LookApplier.capture(base, DraftId, "Your look"))) }
    var locked by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var spins by rememberSaveable { mutableIntStateOf(0) }
    var lastSeed by rememberSaveable { mutableStateOf(0L) }
    val look = remember(draft) { (LookCodec.decode(draft) as LookResult.Ok).look }
    val held = locked.mapTo(HashSet()) { LookSection.valueOf(it) }

    fun spin() {
        val shown = LookApplier.apply(base, look)
        lastSeed = nextSeed()
        val dealt = LookRemix.roll(shown, held, lastSeed)
        draft = LookCodec.encode(LookApplier.capture(LookApplier.apply(shown, dealt), DraftId, dealt.name))
        spins++
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp).testTag("remix_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                ThemePreview(look, base, coverSeed)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (spins == 0) "Remix" else look.name,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("remix_name")
                    )
                    Text(
                        "Spin for a new look. Lock a reel to hold what it shows.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            LookRemix.Reels.forEachIndexed { index, section ->
                Reel(look, section, index, spins, lastSeed, locked = section in held) { lock ->
                    locked = if (lock) locked + section.name else locked - section.name
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(
                    onClick = ::spin,
                    enabled = held.size < LookRemix.Reels.size,
                    modifier = Modifier.weight(1f).height(56.dp).testTag("remix_spin")
                ) {
                    Icon(Icons.Filled.Casino, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Spin")
                }
                Button(
                    onClick = { onUse(look, LookRemix.Reels.toSet()) },
                    enabled = spins > 0,
                    modifier = Modifier.weight(1f).height(56.dp).testTag("remix_use")
                ) { Text("Use this look") }
            }
        }
    }
}

@Composable
private fun Reel(look: Look, section: LookSection, index: Int, spins: Int, seed: Long, locked: Boolean, onLock: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val still = LocalReducedMotion.current
    val haptics = LocalHapticFeedbackManager.current
    val name = sectionSummary(look, section).substringBefore(":")
    val result = sectionSummary(look, section).substringAfter(": ")
    // What the reel's window shows: other looks' values rush past, then it stops on its own.
    var shown by remember { mutableStateOf(result) }
    var seen by remember { mutableIntStateOf(spins) }
    LaunchedEffect(spins, result) {
        if (spins != seen && !locked && !still) {
            repeat(5 + index * 2) { turn ->
                shown = sectionSummary(LookRemix.roll(PlayerCustomizationSettings(), emptySet(), seed + turn + 1), section).substringAfter(": ")
                delay(55)
            }
            haptics?.performSubtleTick()
        }
        seen = spins
        shown = result
    }
    val rim by animateColorAsState(if (locked) scheme.primary else scheme.outlineVariant, label = "reelRim")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(scheme.surfaceContainerHighest)
            .border(if (locked) 2.dp else 1.dp, rim, RoundedCornerShape(18.dp))
            .padding(start = 16.dp, end = 4.dp)
            .testTag("remix_reel_${section.name.lowercase()}")
    ) {
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(name, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                look.colors?.seed?.takeIf { section == LookSection.COLORS }?.let {
                    Box(Modifier.size(14.dp).background(parseHexColor(it, scheme.primary), CircleShape))
                }
                AnimatedContent(
                    targetState = shown,
                    transitionSpec = {
                        if (still) fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                        else slideInVertically(tween(50)) { -it } togetherWith slideOutVertically(tween(50)) { it } using SizeTransform(clip = true)
                    },
                    label = "reel",
                    modifier = Modifier.weight(1f).clipToBounds()
                ) { value ->
                    Text(value, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        IconToggleButton(checked = locked, onCheckedChange = onLock, modifier = Modifier.testTag("remix_lock_${section.name.lowercase()}")) {
            Icon(
                if (locked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                contentDescription = if (locked) "Unlock $name" else "Lock $name",
                tint = if (locked) scheme.primary else scheme.onSurfaceVariant
            )
        }
    }
}
