package io.github.roggzuay.ondalune.ui.screens

import io.github.roggzuay.ondalune.ui.screens.appearance.LocalPageEditor
import io.github.roggzuay.ondalune.ui.screens.appearance.HomeRowControls
import io.github.roggzuay.ondalune.ui.screens.appearance.hasOptions
import io.github.roggzuay.ondalune.data.model.HomeAction
import io.github.roggzuay.ondalune.data.model.HomeOptions
import io.github.roggzuay.ondalune.data.model.HomeRow
import io.github.roggzuay.ondalune.data.model.ItemSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Album
import io.github.roggzuay.ondalune.ui.components.LocalHold
import io.github.roggzuay.ondalune.ui.components.HoldTarget
import androidx.compose.foundation.combinedClickable
import io.github.roggzuay.ondalune.ui.components.ArtworkImage
import io.github.roggzuay.ondalune.ui.components.ExpressiveArtwork
import io.github.roggzuay.ondalune.ui.components.LocalHapticFeedbackManager
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.zIndex
import androidx.compose.runtime.derivedStateOf
import kotlinx.coroutines.Job
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.unit.DpOffset
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.launch
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import io.github.roggzuay.ondalune.data.model.HeroLayout
import io.github.roggzuay.ondalune.data.model.HeroShapeSet
import io.github.roggzuay.ondalune.data.model.HomeSection
import io.github.roggzuay.ondalune.data.model.LibraryMix
import io.github.roggzuay.ondalune.data.model.MixCover
import io.github.roggzuay.ondalune.data.model.mixCover
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.components.LocalTrackActions
import io.github.roggzuay.ondalune.ui.components.MorphShape
import io.github.roggzuay.ondalune.ui.screens.hero.PieceRect
import io.github.roggzuay.ondalune.ui.screens.hero.arrangement
import io.github.roggzuay.ondalune.ui.screens.hero.buttonMorph
import io.github.roggzuay.ondalune.ui.screens.hero.resolve
import io.github.roggzuay.ondalune.ui.screens.hero.shapeFor
import io.github.roggzuay.ondalune.ui.theme.LocalReducedMotion
import io.github.roggzuay.ondalune.ui.theme.PolygonShape
import io.github.roggzuay.ondalune.ui.theme.LocalStyleSpec
import io.github.roggzuay.ondalune.ui.viewmodel.HomeShelves
import io.github.roggzuay.ondalune.ui.viewmodel.HomeShelfKind
import kotlin.math.sin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.DragIndicator

/** Cover art and the artist line shown on the Your Mix hero: from the songs the mix plays. */
internal class MixArt(val covers: List<MixCover>, val artists: String)

/** Names the mix on Home: it changes when a new one is dealt, and not when the rest of Home does. */
internal val HomeShelves.mixKey: Int get() = yourMix.map { it.id }.hashCode()

internal fun mixArt(shelves: HomeShelves): MixArt {
    val mix = shelves.yourMix
    // One cover per album (each track has its own cover URL, so de-duplicating URLs would let a
    // single album fill every shape), in play order: the first eight albums you'll hear, as many as the fullest layout shows.
    val covers = mix.distinctBy { it.albumId }.take(8).map { it.mixCover() }
    val artists = mix.groupingBy { it.artist }.eachCount().entries
        .sortedByDescending { it.value }
        .map { it.key }
        .filter { it.isNotBlank() }
        .take(3)
        .joinToString(", ")
    return MixArt(covers, artists.ifBlank { "A smart blend of your library" })
}

/**
 * "Your Mix": a big playful hero. Library artwork floats in a cluster of Material shapes and a
 * large play button morphs as it is pressed; tapping either plays today's mix, whose songs the artwork comes from.
 *
 * Starting the mix launches into the player: the play button swells to fill the screen while the
 * artwork shapes and the title rush away from it and grow, as if the camera dived past them into
 * the button. Then [onOpenPlayer] takes over. Coming back to Home, the shapes pop back in.
 */
/**
 * The Your Mix launch, shared with the shell: the zoom's progress (0..1) and the play button's
 * centre on screen. Home's button stops at the edges of its list, so the shell draws the same
 * growing circle over its app bars too: the button swallows them as it reaches them.
 */
@Stable
class HeroLaunch {
    var progress by mutableFloatStateOf(0f)
    var centre by mutableStateOf(Offset.Unspecified)
    var maxZoom by mutableFloatStateOf(17f)
}

/** The play button's scale at launch progress [t]: still until 0.15, then swelling to [maxZoom]. */
fun heroZoom(t: Float, maxZoom: Float): Float =
    if (t <= 0.15f) 1f else 1f + ((t - 0.15f) / 0.85f).let { it * it } * (maxZoom - 1f)

/** Radius of the Your Mix play button at rest. */
val HeroButtonRadius = 64.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun YourMixHero(
    shelves: HomeShelves,
    onPlay: (startAfter: Job?) -> Job?,
    /** Deals and plays a new mix, without opening the player. */
    onNewMix: () -> Unit,
    /** Opens the dials that make a mix to order. */
    onMakeAMix: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    /** Mirrors the launch for the shell, which draws the zoom over its bars as well. */
    heroLaunch: HeroLaunch = remember { HeroLaunch() },
    layout: HeroLayout = HeroLayout.SCATTER,
    shapes: HeroShapeSet = HeroShapeSet.CLASSIC,
    /** A picture of the hero for choosing its style: a tap replays the entrance and plays nothing. */
    preview: Boolean = false,
    /** Holding a cover or the play button. */
    onLongPress: (() -> Unit)? = null
) {
    val art = remember(shelves) { mixArt(shelves) }
    val mixKey = remember(shelves) { shelves.mixKey }
    // Its own tags, so a preview never answers for Home's hero behind the sheet.
    val tagPrefix = if (preview) "preview_" else ""
    val reduced = LocalReducedMotion.current
    val haptics = LocalHapticFeedbackManager.current
    val scope = rememberCoroutineScope()
    // 0 = resting, 1 = shapes gone and the button covering the screen.
    val launch = remember { Animatable(0f) }
    // Home can leave mid-zoom (its scope is cancelled with it); never leave the bars covered.
    DisposableEffect(heroLaunch) { onDispose { heroLaunch.progress = 0f } }
    // Shapes pop in one after another the first time Home appears.
    val entrance = remember { Animatable(if (reduced) 1f else 0f) }
    suspend fun popIn() {
        if (reduced) return
        entrance.snapTo(0f)
        entrance.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessVeryLow))
    }
    // And again for each new mix.
    LaunchedEffect(mixKey) { popIn() }
    val start: () -> Unit = start@{
        if (preview) {
            scope.launch { popIn() }
            return@start
        }
        if (launch.isRunning) return@start
        haptics?.performSubtleTick()
        if (reduced) {
            onPlay(null)
            onOpenPlayer()
            return@start
        }
        // The songs are picked in the background while the shapes fly, but playback only starts
        // once the button covers the screen, and the player opens after it. Both are heavy
        // main-thread work, so they land behind a still colour instead of stuttering the zoom.
        val covered = Job()
        val mix = onPlay(covered)
        scope.launch {
            try {
                // Follows the animation rather than the clock, so a slow frame never starts the
                // mix before the button has grown.
                snapshotFlow { launch.value }.first { it >= 0.88f }
            } finally {
                // Never leave the mix waiting, even if Home goes away mid-zoom.
                covered.complete()
            }
            mix?.join()
            snapshotFlow { launch.value }.first { it >= 0.9f }
            onOpenPlayer()
        }
        scope.launch {
            // Written from the animation's own frame callback, so the shell's circle grows in the same frame.
            launch.animateTo(1f, tween(560, easing = FastOutSlowInEasing)) { heroLaunch.progress = value }
            // Stay covered until the mix is playing, then reset under the player and let the
            // shapes pop back in for when Home shows again.
            mix?.join()
            delay(600)
            launch.snapTo(0f)
            heroLaunch.progress = 0f
            popIn()
        }
    }
    val longPress = onLongPress?.let { open -> { haptics?.performSubtleTick(); open() } }
    val launchValue = { launch.value }
    val entranceValue = { entrance.value }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            // Above the shelves below it, so the launch zoom swells over them rather than under.
            .zIndex(1f)
            .padding(horizontal = 20.dp)
            .testTag(if (preview) "preview_your_mix" else "home_your_mix")
    ) {
        // Phones stack the title over the collage. Wide screens (tablets, landscape, unfolded
        // foldables) put the title and play button on the left and the collage, kept at phone
        // size, beside it, so the shapes never stretch with the screen.
        val fullWidth = maxWidth
        val wide = fullWidth >= 600.dp
        val w = if (wide) minOf(fullWidth * 0.58f, 470.dp) else fullWidth
        val left = fullWidth - w
        val rise = if (wide) 200.dp else 0.dp
        // Wide screens put the play button under the title, clear of "New mix" at any text size.
        val density = LocalDensity.current
        var titleBottom by remember { mutableStateOf(0.dp) }
        val buttonTop = if (wide) maxOf(200.dp, titleBottom + 16.dp) else 86.dp
        // Centre of the play button: the point the launch zooms into.
        val focus = if (wide) DpOffset(64.dp, buttonTop + HeroButtonRadius) else DpOffset(fullWidth - 64.dp, 150.dp)
        Box(Modifier.fillMaxWidth().height(if (wide) maxOf(380.dp, buttonTop + HeroButtonRadius * 2 + 16.dp) else 540.dp)) {
        Column(modifier = Modifier
            .onSizeChanged { titleBottom = with(density) { it.height.toDp() } }
            .padding(top = 8.dp)
            .then(if (preview) Modifier else Modifier.launchArrival(x = (-100).dp, y = (-80).dp))
            // Offscreen: the text is drawn once and the cached picture scales, instead of the
            // glyphs being re-rendered at a new size every frame.
            .flyOut(DpOffset(if (wide) 110.dp else fullWidth * 0.25f, 90.dp), focus, launchValue, CompositingStrategy.Offscreen)
        ) {
            Text(
                text = "Your\nMix",
                style = MaterialTheme.typography.displayLargeEmphasized.copy(
                    fontSize = 70.sp, lineHeight = 66.sp, letterSpacing = (-1.5).sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = art.artists,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(if (wide) left - 24.dp else w * 0.55f)
            )
            // "Make one" sits beside "New mix" because this hero is the one row always on Home.
            // The Mixes shelf hides itself on a library that yields no ready-made mixes, and the
            // Quick actions row is not in the default layout, so neither can be the only door.
            if (!preview) Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = {
                        haptics?.performSubtleTick()
                        onNewMix()
                    },
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("your_mix_new_mix")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New mix", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.width(14.dp))
                TextButton(
                    onClick = {
                        haptics?.performSubtleTick()
                        onMakeAMix()
                    },
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("your_mix_make_a_mix")
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Make one", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // The button is drawn last (below) so it swells over the shapes.

        // The collage. Positions are fractions of the width so it composes the same on any phone.
        val cover = { i: Int -> art.covers.getOrNull(i % art.covers.size.coerceAtLeast(1)) }
        val collage = Modifier.combinedClickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onLongClickLabel = longPress?.let { HeroStyleLabel },
            onLongClick = longPress,
            hapticFeedbackEnabled = false,
            onClick = start
        )
        val rects = remember(layout, w, left, rise) {
            layout.arrangement().pieces.map { piece -> piece to piece.resolve(w, left).let { it.copy(top = it.top - rise) } }
        }
        // A fuller layout takes its turns closer together, so the last piece is in at the same time.
        val turnStep = minOf(0.12f, 0.6f / rects.maxOf { (piece, _) -> piece.order })
        rects.forEachIndexed { i, (piece, rect) ->
            key(layout, i) {
                MixPiece(
                    cover(piece.cover), shapes.shapeFor(piece.role, piece.variant, i, mixKey), rect, piece.sway,
                    entranceValue, piece.order * turnStep, collage, launchValue, focus, tag = "${tagPrefix}hero_piece_$i",
                    arrival = if (preview) Modifier else Modifier.launchArrival(
                        x = if (rect.left + rect.width / 2 < fullWidth / 2) (-180).dp else 180.dp,
                        y = if (rect.top + rect.height / 2 < 320.dp) (-180).dp else 180.dp,
                        order = piece.order
                    )
                )
            }
        }

        // Swell far enough to cover the whole screen, however wide it is.
        val maxZoom = maxOf(17f, fullWidth.value * 3.2f / 128f)
        SideEffect { heroLaunch.maxZoom = maxZoom }
        MixPlayButton(
            onClick = start,
            launch = launchValue,
            maxZoom = maxZoom,
            onCentre = { heroLaunch.centre = it },
            shapes = shapes,
            onLongPress = longPress,
            description = if (preview) "Replay the entrance" else "Play your mix",
            tag = if (preview) "preview_your_mix_play" else "home_your_mix_play",
            modifier = Modifier
                .align(if (wide) Alignment.TopStart else Alignment.TopEnd)
                .padding(top = buttonTop)
                .then(if (preview) Modifier else Modifier.launchArrival(x = 150.dp, y = (-130).dp, order = 2))
                .resting(0.6f, entranceValue, 0f)
        )
        }
    }
}

/**
 * The launch zoom: as [launch] goes 0 → 1 the element rushes away from [focus] (the play button's
 * centre) and grows, as if the camera dived past it. Elements on different sides of the button
 * part in different directions. Read in the draw layer, so nothing recomposes or re-lays out.
 */
private fun Modifier.flyOut(
    centre: DpOffset,
    focus: DpOffset,
    launch: () -> Float,
    compositing: CompositingStrategy = CompositingStrategy.ModulateAlpha
): Modifier = graphicsLayer {
    val t = launch()
    if (t <= 0f) return@graphicsLayer
    val dx = (centre.x - focus.x).toPx()
    val dy = (centre.y - focus.y).toPx()
    val distance = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
    // Far elements travel further, and even the nearest one clears the button.
    val push = t * (1.2f + 160.dp.toPx() / distance)
    translationX = dx * push
    translationY = dy * push
    val s = 1f + 1.3f * t
    scaleX = s; scaleY = s
    alpha = 1f - ((t - 0.4f) / 0.45f).coerceIn(0f, 1f)
    compositingStrategy = compositing
}

/** Each piece's own small lift and tilt, and its pop-in; read in the draw layer, so no recomposition. */
private fun Modifier.resting(
    offset: Float,
    entrance: () -> Float,
    /** How far into the entrance its turn comes, at most 0.6 so that it finishes. */
    turn: Float
): Modifier = graphicsLayer {
    translationY = sin(offset) * 7.dp.toPx()
    rotationZ = sin(offset) * 3f
    val local = ((entrance() * 1.6f) - turn).coerceIn(0f, 1f)
    scaleX = 0.6f + 0.4f * local
    scaleY = 0.6f + 0.4f * local
    alpha = local
}

@Composable
private fun MixPiece(
    cover: MixCover?,
    pieceShape: Shape,
    rect: PieceRect,
    offset: Float,
    entrance: () -> Float,
    turn: Float,
    modifier: Modifier,
    launch: () -> Float,
    focus: DpOffset,
    tag: String,
    arrival: Modifier = Modifier
) {
    val (x, y, width, height, rotation) = rect
    Box(
        modifier = Modifier
            .offset(x = x, y = y)
            .size(width, height)
            .then(arrival)
            .flyOut(DpOffset(x + width / 2, y + height / 2), focus, launch)
            .resting(offset, entrance, turn)
            .graphicsLayer { rotationZ += rotation }
            .testTag(tag)
            .clip(pieceShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .then(modifier)
    ) {
        if (cover != null) {
            ExpressiveArtwork(
                seedHex = cover.seedHex,
                accentHex = cover.accentHex,
                artStyleIndex = cover.artStyleIndex,
                coverArtUrl = cover.url,
                fullBleed = true,
                modifier = if (rotation != 0f) {
                    // Upright artwork inside the tilted pill: a square as wide as the pill's
                    // diagonal always covers it, whatever the pill's length.
                    Modifier
                        .requiredSize(kotlin.math.hypot(width.value, height.value).dp)
                        .graphicsLayer { rotationZ = -rotation }
                } else {
                    Modifier.fillMaxSize()
                }
            )
        }
    }
}

/** What a long press on the hero does, for screen readers. */
private const val HeroStyleLabel = "Change the hero style"

/** Big play button that squishes into its shape set's other shape while pressed: a circle into a cookie, at first. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MixPlayButton(
    onClick: () -> Unit,
    launch: () -> Float,
    maxZoom: Float,
    onCentre: (Offset) -> Unit,
    shapes: HeroShapeSet,
    onLongPress: (() -> Unit)?,
    description: String,
    tag: String,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val progress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
        label = "mixPress"
    )
    val (rest, squished) = remember(shapes) { shapes.buttonMorph() }
    val morph = remember(rest, squished) { Morph(rest, squished) }
    val restShape = remember(rest) { if (rest == MaterialShapes.Circle) CircleShape else PolygonShape(rest) }
    // A morphed outline is a path clip, costly once the button has swelled to many times its
    // size, so the launch always zooms the plain circle.
    val launching by remember { derivedStateOf { launch() > 0f } }
    val shape = when {
        launching -> CircleShape
        progress == 0f -> restShape
        else -> MorphShape(morph, progress)
    }
    Box(
        modifier = modifier
            .size(HeroButtonRadius * 2)
            // Unclipped centre in window coordinates, for the shell's copy of the zoom.
            .onGloballyPositioned { onCentre(it.localToRoot(Offset(it.size.width / 2f, it.size.height / 2f))) }
            .graphicsLayer {
                // On launch the button swells past the screen edges: the zoom into the player.
                val t = launch()
                val s = (1f - 0.06f * progress) * heroZoom(t, maxZoom)
                scaleX = s; scaleY = s
                rotationZ = progress * 20f + t * 40f
            }
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onLongClickLabel = onLongPress?.let { HeroStyleLabel },
                onLongClick = onLongPress,
                hapticFeedbackEnabled = false,
                onClick = onClick
            )
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier
                .size(44.dp)
                .graphicsLayer {
                    rotationZ = -progress * 20f
                    alpha = 1f - (launch() * 4f).coerceAtMost(1f)
                }
        )
    }
}

/** A row of round shortcuts: [chosen], in that order. */
@Composable
fun HomeQuickActions(
    onOpenShelf: (HomeShelfKind) -> Unit,
    onShuffle: () -> Unit,
    /**
     * Opens the dials that make a mix to order. It lives here rather than only on the Mixes
     * shelf, because that shelf hides itself when a library yields no ready-made mixes --- which
     * is exactly the library where making one to order is most useful.
     */
    onMakeAMix: () -> Unit,
    chosen: List<HomeAction> = HomeOptions().quickActions
) {
    fun run(action: HomeAction) = when (action) {
        HomeAction.HISTORY -> onOpenShelf(HomeShelfKind.JUMP_BACK_IN)
        HomeAction.LAST_ADDED -> onOpenShelf(HomeShelfKind.RECENTLY_ADDED)
        HomeAction.MOST_PLAYED -> onOpenShelf(HomeShelfKind.MOST_PLAYED)
        HomeAction.SHUFFLE -> onShuffle()
        HomeAction.MAKE_MIX -> onMakeAMix()
        HomeAction.FAVOURITES -> onOpenShelf(HomeShelfKind.FAVOURITE_TRACKS)
        HomeAction.REDISCOVER -> onOpenShelf(HomeShelfKind.REDISCOVER)
        HomeAction.RECENT_ALBUMS -> onOpenShelf(HomeShelfKind.RECENTLY_PLAYED)
    }
    // Five share the width; more than that and the row slides, rather than squeezing the words.
    val slides = chosen.size > 5
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (slides) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = 12.dp)
            .testTag("home_quick_actions"),
        horizontalArrangement = if (slides) Arrangement.spacedBy(4.dp) else Arrangement.SpaceEvenly
    ) {
        chosen.forEach { a ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { run(a) }
                    .testTag("quick_action_${a.key}")
                    .padding(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        // One neutral tone for all: colour belongs to the music, not the shortcuts.
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) { Icon(a.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                Spacer(Modifier.height(6.dp))
                Text(a.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

internal val HomeAction.icon: ImageVector
    get() = when (this) {
        HomeAction.HISTORY -> Icons.Filled.History
        HomeAction.LAST_ADDED -> Icons.Filled.LibraryAdd
        HomeAction.MOST_PLAYED -> Icons.AutoMirrored.Filled.TrendingUp
        HomeAction.SHUFFLE -> Icons.Filled.Shuffle
        HomeAction.MAKE_MIX -> Icons.Filled.Tune
        HomeAction.FAVOURITES -> Icons.Filled.Favorite
        HomeAction.REDISCOVER -> Icons.Filled.Explore
        HomeAction.RECENT_ALBUMS -> Icons.Filled.Album
    }

/** Artists ranked by plays across top and favourite tracks; each opens the artist page. */
@Composable
fun TopArtistsShelf(shelves: HomeShelves, row: HomeRow = HomeRow.defaultFor(HomeSection.TOP_ARTISTS), header: @Composable () -> Unit) {
    val top = remember(shelves, row.items) {
        (shelves.mostPlayed + shelves.favouriteTracks).distinctBy { it.id }
            .groupBy { it.artist }
            .filterKeys { it.isNotBlank() }
            .map { (_, tracks) -> tracks.maxBy { it.playCount } to tracks.sumOf { it.playCount + if (it.starred) 3 else 0 } }
            .sortedByDescending { it.second }
            .take(row.items)
            .map { it.first }
    }
    if (top.isEmpty()) return
    val actions = LocalTrackActions.current
    val hold = LocalHold.current
    Column {
        header()
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Unkeyed like the shelves, so a newly top artist shows at the start.
            items(top) { track: SubsonicTrack ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(104.dp * row.size.factor)
                        .clip(RoundedCornerShape(16.dp))
                        .combinedClickable(
                            onLongClick = hold?.let { { it(HoldTarget.Artist(track.artistId, track.artist, track.coverArtUrl)) } },
                            onClick = { actions?.openArtist(track) }
                        )
                        .testTag("top_artist_${track.artist}")
                ) {
                    // Same picture as the Artists tab: the cover, or the artist's initials on generated art.
                    ExpressiveArtwork(
                        seedHex = track.paletteSeedHex,
                        accentHex = track.accentHex,
                        artStyleIndex = track.artStyleIndex,
                        coverArtUrl = track.coverArtUrl,
                        monogramText = track.artist,
                        modifier = Modifier
                            .size(104.dp * row.size.factor)
                            .clip(CircleShape)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** Opens the Home layout editor from the bottom of Home. */
@Composable
fun CustomizeHomeButton(onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        OutlinedButton(onClick = onClick, modifier = Modifier.testTag("home_customize_button")) {
            Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Customize home")
        }
    }
}

/**
 * Reorder and show/hide Home sections. Drag a row by its handle (or long-press anywhere on it)
 * to move it; the order is saved when the finger lifts. [sections] is the visible order;
 * hidden sections are listed after it.
 */
@Composable
fun HomeLayoutEditor(
    sections: List<HomeSection>,
    isCustom: Boolean,
    onChange: (List<HomeSection>) -> Unit,
    onReset: () -> Unit
) {
    var order by remember(sections) { mutableStateOf(sections) }
    var dragging by remember { mutableStateOf<HomeSection?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var rowHeight by remember { mutableFloatStateOf(1f) }
    val haptics = LocalHapticFeedbackManager.current
    val hidden = HomeSection.entries.filter { it !in order }
    val editor = LocalPageEditor.current
    // The row whose gear is open. Picking a row up closes it, so every row dragged past is one row high.
    var opened by remember { mutableStateOf<HomeSection?>(null) }

    val drag = DragCallbacks(
        onStart = { section -> opened = null; dragging = section; dragOffset = 0f; haptics?.performSubtleTick() },
        onDrag = { delta ->
            val section = dragging
            if (section != null) {
                dragOffset += delta
                val index = order.indexOf(section)
                // Swap with a neighbour once the row passes half of it.
                if (dragOffset > rowHeight / 2 && index < order.lastIndex) {
                    order = order.toMutableList().apply { add(index + 1, removeAt(index)) }
                    dragOffset -= rowHeight
                    haptics?.performSubtleTick()
                } else if (dragOffset < -rowHeight / 2 && index > 0) {
                    order = order.toMutableList().apply { add(index - 1, removeAt(index)) }
                    dragOffset += rowHeight
                    haptics?.performSubtleTick()
                }
            }
        },
        onEnd = {
            // Only a real drag commits. The detectors also end when a row leaves the list (its
            // switch was turned off), and committing then put the section straight back.
            if (dragging != null) {
                dragging = null
                dragOffset = 0f
                onChange(order)
            }
        }
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HomeLayoutGroupLabel("Shown on Home", "${order.size}")
        order.forEach { section ->
            key(section) {
                val lifted = dragging == section
                val elevation by animateFloatAsState(if (lifted) 1f else 0f, label = "lift")
                HomeSectionRow(
                    section = section,
                    visible = true,
                    drag = drag,
                    // Keep one section, so Home never ends up empty.
                    canToggle = order.size > 1,
                    onToggle = { onChange(order - section) },
                    onOptions = if (editor != null && section.hasOptions()) ({ opened = section.takeIf { it != opened } }) else null,
                    modifier = Modifier
                        .zIndex(if (lifted) 1f else 0f)
                        .onSizeChanged { rowHeight = it.height.toFloat() }
                        .graphicsLayer {
                            translationY = if (lifted) dragOffset else 0f
                            scaleX = 1f + 0.03f * elevation
                            scaleY = scaleX
                            shadowElevation = 14.dp.toPx() * elevation
                            shape = RoundedCornerShape(18.dp)
                            clip = elevation > 0f
                        }
                )
                if (editor != null && opened == section) HomeRowControls(section, editor)
            }
        }
        if (hidden.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            HomeLayoutGroupLabel("Hidden", "${hidden.size}")
            hidden.forEach { section ->
                key(section) {
                    HomeSectionRow(section, visible = false, drag = null, onToggle = { onChange(order + section) })
                }
            }
        }
        TextButton(onClick = onReset, enabled = isCustom, modifier = Modifier.align(Alignment.End)) {
            Text("Use the theme's layout")
        }
    }
}

/** "Shown on Home 8" — which list the rows under it belong to, and how many are in it. */
@Composable
private fun HomeLayoutGroupLabel(title: String, count: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = count,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .background(
                    MaterialTheme.colorScheme.surfaceContainerHighest,
                    RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 7.dp, vertical = 1.dp)
        )
    }
}

private class DragCallbacks(
    val onStart: (HomeSection) -> Unit,
    val onDrag: (Float) -> Unit,
    val onEnd: () -> Unit
)

@Composable
private fun HomeSectionRow(
    section: HomeSection,
    visible: Boolean,
    drag: DragCallbacks?,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    canToggle: Boolean = true,
    /** Opens what this row itself can change; null when there's nothing. */
    onOptions: (() -> Unit)? = null
) {
    // The detectors below outlive recompositions; read the latest callbacks, whose `order` is
    // current, rather than the ones captured when the row first appeared.
    val currentDrag by rememberUpdatedState(drag)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (drag != null) Modifier.pointerInput(section) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { currentDrag?.onStart(section) },
                        onDragEnd = { currentDrag?.onEnd() },
                        onDragCancel = { currentDrag?.onEnd() }
                    ) { change, amount -> change.consume(); currentDrag?.onDrag(amount.y) }
                } else Modifier
            )
            // A shown row is a card you can pick up; a hidden one is a plain outline, so which
            // list a row is in reads before its switch does.
            .background(
                if (visible) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
                RoundedCornerShape(18.dp)
            )
            .then(
                if (visible) Modifier
                else Modifier.border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    RoundedCornerShape(18.dp)
                )
            )
            .padding(vertical = 6.dp, horizontal = 4.dp)
            .testTag("home_section_${section.name.lowercase()}")
    ) {
        if (drag != null) {
            // Two columns of dots read as "pick me up" where a single bar reads as a divider.
            Icon(
                Icons.Filled.DragIndicator,
                contentDescription = "Drag to reorder ${section.label}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(44.dp)
                    .pointerInput(section) {
                        detectVerticalDragGestures(
                            onDragStart = { currentDrag?.onStart(section) },
                            onDragEnd = { currentDrag?.onEnd() },
                            onDragCancel = { currentDrag?.onEnd() }
                        ) { change, amount -> change.consume(); currentDrag?.onDrag(amount) }
                    }
                    .padding(10.dp)
                    .testTag("home_section_handle_${section.name.lowercase()}")
            )
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                section.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (visible) FontWeight.SemiBold else FontWeight.Normal,
                color = if (visible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                section.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (visible) 1f else 0.75f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onOptions != null) IconButton(onClick = onOptions, modifier = Modifier.testTag("home_section_options_${section.name.lowercase()}")) {
            Icon(Icons.Filled.Tune, contentDescription = "Change ${section.label}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = visible, enabled = canToggle, onCheckedChange = { onToggle() })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeLayoutSheet(
    customSections: List<HomeSection>,
    onChange: (List<HomeSection>) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val sections = customSections.ifEmpty { LocalStyleSpec.current.defaultHome }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("Customize Home", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Drag the handles to reorder, switch off what you don't use, and tap the sliders to change a row.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )
            HomeLayoutEditor(sections, customSections.isNotEmpty(), onChange, onReset)
        }
    }
}

/**
 * "Mixes for you": mixes made from the library (genres, the most played artist, favourites, new
 * arrivals, forgotten favourites), each a card with a collage of its covers. Tapping plays it.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MixesShelf(mixes: List<LibraryMix>, onPlay: (LibraryMix) -> Unit, onMakeAMix: () -> Unit = {}, size: ItemSize = ItemSize.NORMAL) {
    val side = 156.dp * size.factor
    val hold = LocalHold.current
    Column {
        // "Make one" opens the dials, for when none of the ready-made mixes is what you want.
        ShelfHeader("Mixes for you", onMore = onMakeAMix, moreLabel = "Make one")
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(mixes, key = { it.key }) { mix ->
                Column(
                    modifier = Modifier
                        .width(side)
                        .clip(RoundedCornerShape(20.dp))
                        .combinedClickable(
                            onClickLabel = "Play ${mix.title}",
                            onLongClick = hold?.let { { it(HoldTarget.Songs(mix.title, mix.subtitle, mix.covers.firstOrNull()?.url.orEmpty(), mix.tracks)) } },
                            onClick = { onPlay(mix) }
                        )
                        // Room inside the rounded corner, so the clip never touches the text.
                        .padding(bottom = 12.dp)
                        .testTag("mix_${mix.key}")
                ) {
                    MixCollage(mix.covers, Modifier.size(side))
                    Text(
                        mix.title,
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp, start = 6.dp, end = 6.dp)
                    )
                    Text(
                        mix.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 6.dp, end = 6.dp)
                    )
                }
            }
        }
    }
}

/** One square of a mix card's collage: the server's cover over the song's own painted art. */
@Composable
private fun MixCollageCell(cover: MixCover, modifier: Modifier) {
    ExpressiveArtwork(
        seedHex = cover.seedHex,
        accentHex = cover.accentHex,
        artStyleIndex = cover.artStyleIndex,
        coverArtUrl = cover.url,
        fullBleed = true,
        modifier = modifier
    )
}

/** Four covers in a rounded square (fewer fill what they can), on the theme's container colour. */
@Composable
internal fun MixCollage(covers: List<MixCover>, modifier: Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        val cells = covers.take(4)
        if (cells.size < 4) {
            cells.firstOrNull()?.let { MixCollageCell(it, Modifier.fillMaxSize()) }
        } else {
            Column(Modifier.fillMaxSize()) {
                cells.chunked(2).forEach { row ->
                    Row(Modifier.weight(1f)) {
                        row.forEach { cell ->
                            MixCollageCell(cell, Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }
        }
    }
}
