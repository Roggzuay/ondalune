package io.github.roggzuay.ondalune.ui.components

import io.github.roggzuay.ondalune.data.model.SubsonicArtist
import io.github.roggzuay.ondalune.data.model.AlbumPageOptions
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.Dp
import io.github.roggzuay.ondalune.data.model.AlbumBackdrop
import io.github.roggzuay.ondalune.ui.theme.LocalStyleSpec
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.platform.testTag
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import io.github.roggzuay.ondalune.data.model.SubsonicAlbum
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.PlayerBackgroundAnimationStyle
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.theme.ArtworkPalette
import io.github.roggzuay.ondalune.ui.theme.LocalReducedMotion
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * The Now Playing backdrop. Every style is painted from the cover's own colours, taken from the
 * region of the cover they sit in (top-left colour drifts around the top-left of the screen and
 * so on), so the background reads as the artwork spilling out rather than a generic tint.
 *
 * Blurred cover (the default) is the cover itself, zoomed and blurred behind the whole player.
 *
 * Motion runs on a clock that only ticks while music plays (scaled by playback speed), and every
 * animated value is read in the draw phase, so the scene moves at full frame rate without
 * recomposing; pausing freezes it in place.
 */
@Composable
fun PlayerBackdrop(
    track: SubsonicTrack,
    palette: ArtworkPalette,
    style: PlayerBackgroundAnimationStyle,
    isPlaying: Boolean,
    playbackSpeed: Float,
    modifier: Modifier = Modifier,
    /** The songs that play next, nearest first. Orbits shows their covers. */
    upcoming: List<SubsonicTrack> = emptyList(),
    /** Bass, middle and top of what is playing, each 0..1. Only scenes that listen read it. */
    readLevels: (FloatArray) -> Unit = {},
    /** Told while a scene that listens is on screen, so nothing is measured for nobody. */
    onWantLevels: (Boolean) -> Unit = {}
) {
    val reducedMotion = LocalReducedMotion.current
    val clock = remember { mutableFloatStateOf(0f) }
    val coverBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    // Some scenes listen to the music; the rest move on their own clock. Blurred cover does not
    // move at all, which is the point of it.
    val listens = !reducedMotion && style.listensToMusic
    // Only these two hurry with the music. A sea or an atom that speeds up and slows down on
    // every phrase is hard to look at.
    val keepsPace = style == PlayerBackgroundAnimationStyle.ARTWORK_REACTIVE ||
        style == PlayerBackgroundAnimationStyle.RIPPLE
    val moves = style != PlayerBackgroundAnimationStyle.ARTWORK_GLOW
    val animate = isPlaying && !reducedMotion && (moves || !coverBlur)

    // The three bands, smoothed once more for the eye. Written in the frame loop and read in the
    // draw and layer phases, so the picture moves without a single recomposition.
    val low = remember { mutableFloatStateOf(0f) }
    val mid = remember { mutableFloatStateOf(0f) }
    val high = remember { mutableFloatStateOf(0f) }
    val levels = remember { FloatArray(3) }
    val buffers = remember { SceneBuffers() }
    val balls = rememberOrbitBalls(upcoming, wanted = style == PlayerBackgroundAnimationStyle.ORBITS)

    /** Ripples in flight: x, y, the moment each started, and how hard it was hit. */
    val ripples = remember { FloatArray(RippleSlots * 4) }
    val nextRipple = remember { intArrayOf(0) }
    val lastLow = remember { floatArrayOf(0f) }
    val lastSpawn = remember { floatArrayOf(-9f) }
    val wallSeconds = remember { floatArrayOf(0f) }
    val spawnRandom = remember { kotlin.random.Random(7) }

    DisposableEffect(listens) {
        onWantLevels(listens)
        onDispose { onWantLevels(false) }
    }

    // Read inside the loop instead of keying it. A slide into a saved sound moves the speed every
    // 50ms for three and a half seconds; keyed on it, this effect was torn down and rebuilt about
    // seventy times, and each rebuild spends a frame re-reading the clock before it can advance,
    // so the picture stuttered for exactly as long as "Easing into your sound" was on screen.
    val speedNow by rememberUpdatedState(playbackSpeed)
    LaunchedEffect(animate, listens, keepsPace) {
        if (!animate) {
            // Coming to rest over about a third of a second rather than snapping flat, which
            // would read as the picture being switched off. Timed, not counted in frames: the
            // same fade on a 60 Hz screen and a 120 Hz one.
            var last = withFrameNanos { it }
            while (low.floatValue > 0.004f || mid.floatValue > 0.004f || high.floatValue > 0.004f) {
                withFrameNanos { now ->
                    val dt = ((now - last) / 1_000_000_000.0).coerceIn(0.0, 0.1)
                    last = now
                    val keep = kotlin.math.exp(-dt / RestingSeconds).toFloat()
                    low.floatValue *= keep
                    mid.floatValue *= keep
                    high.floatValue *= keep
                }
            }
            low.floatValue = 0f
            mid.floatValue = 0f
            high.floatValue = 0f
            return@LaunchedEffect
        }
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val dt = (now - last) / 1_000_000_000f
                // Drift carries on with the music; the reactive scene speeds up a little with it.
                val pace = if (listens && keepsPace) 1f + mid.floatValue * 0.6f else 1f
                clock.floatValue += dt * speedNow.coerceIn(0.5f, 2f) * pace
                last = now
                if (listens) {
                    readLevels(levels)
                    low.floatValue += (levels[0] - low.floatValue) * EyeSmoothing
                    mid.floatValue += (levels[1] - mid.floatValue) * EyeSmoothing
                    high.floatValue += (levels[2] - high.floatValue) * EyeSmoothing
                } else {
                    // Switching to a scene that does not listen used to leave the bands frozen at
                    // whatever they held at that instant, so the glass swayed by a stuck amount.
                    val keep = kotlin.math.exp(-dt / RestingSeconds).toFloat()
                    low.floatValue *= keep
                    mid.floatValue *= keep
                    high.floatValue *= keep
                }
                val bass = low.floatValue
                // A kick is the bass climbing quickly, not merely being loud: a sustained bass
                // note would otherwise spawn a ripple on every frame of itself.
                val rise = bass - lastLow[0]
                lastLow[0] = bass
                // Wall time, not the music clock: at double speed the music clock would let a
                // kick through twice as often as a listener could tell them apart.
                wallSeconds[0] += dt
                if (bass > 0.38f && rise > 0.055f && wallSeconds[0] - lastSpawn[0] > 0.11f) {
                    lastSpawn[0] = wallSeconds[0]
                    val slot = nextRipple[0] % RippleSlots
                    nextRipple[0] = slot + 1
                    ripples[slot * 4] = 0.12f + spawnRandom.nextFloat() * 0.76f
                    ripples[slot * 4 + 1] = 0.10f + spawnRandom.nextFloat() * 0.62f
                    ripples[slot * 4 + 2] = clock.floatValue
                    ripples[slot * 4 + 3] = bass
                }
            }
        }
    }

    val scheme = MaterialTheme.colorScheme
    val base = scheme.surface
    val dark = base.luminance() < 0.5f
    val source = palette.backdropColors()
    fun pick(i: Int) = tune(source.getOrElse(i) { source.getOrElse(i % source.size.coerceAtLeast(1)) { palette.seed } }, dark)
    val c0 by animateColorAsState(pick(0), tween(1600), label = "bd0")
    val c1 by animateColorAsState(pick(1), tween(1600), label = "bd1")
    val c2 by animateColorAsState(pick(2), tween(1600), label = "bd2")
    val c3 by animateColorAsState(pick(3), tween(1600), label = "bd3")
    val c4 by animateColorAsState(pick(4), tween(1600), label = "bd4")
    val colors = Colors(c0, c1, c2, c3, c4)
    // The drawn scenes get colours that stand clear of the page rather than glow under a photo.
    fun vividPick(i: Int) = vivid(source.getOrElse(i) { source.getOrElse(i % source.size.coerceAtLeast(1)) { palette.seed } }, dark)
    val v0 by animateColorAsState(vividPick(0), tween(1600), label = "bv0")
    val v1 by animateColorAsState(vividPick(1), tween(1600), label = "bv1")
    val v2 by animateColorAsState(vividPick(2), tween(1600), label = "bv2")
    val v3 by animateColorAsState(vividPick(3), tween(1600), label = "bv3")
    val v4 by animateColorAsState(vividPick(4), tween(1600), label = "bv4")
    val drawn = Colors(v0, v1, v2, v3, v4)

    BoxWithConstraints(modifier.fillMaxSize().background(base), contentAlignment = Alignment.Center) {
        // The cover itself, zoomed past the screen's edges and blurred: the picture at the top of
        // the player carries on, out of focus, behind everything below it.
        val fill = max(maxWidth / CoverBox, maxHeight / CoverBox) * 1.08f
        when {
            // Blurring a cover under a scene that covers it is work nobody sees.
            style.paintsItsOwnGround -> Unit
            // Night light breathes the same picture: it swells on the bass and drifts on the
            // mids, read in the layer phase so it costs no recomposition.
            style == PlayerBackgroundAnimationStyle.ARTWORK_REACTIVE -> if (coverBlur) {
                BlurredCover(track, fill) {
                    CoverMotion(1f + low.floatValue * ReactiveSwell, mid.floatValue)
                }
            }
            else -> if (coverBlur) BlurredCover(track, fill)
        }
        Canvas(Modifier.fillMaxSize()) {
            val t = clock.floatValue
            when (style) {
                // Before Android 12 there is no blur: the cover's colours stand in for it.
                PlayerBackgroundAnimationStyle.ARTWORK_GLOW ->
                    if (!coverBlur) mesh(colors, t, alpha = 0.55f, amplitude = 0.16f)

                PlayerBackgroundAnimationStyle.MESH_SPIN ->
                    liquidGlass(drawn, t, overCover = coverBlur, buffers.glass, buffers.scratch)

                PlayerBackgroundAnimationStyle.COMIC -> comicPage(drawn, t)

                PlayerBackgroundAnimationStyle.TIDE ->
                    tide(drawn, base, t, low.floatValue, high.floatValue, buffers.path, buffers.trail(density))

                PlayerBackgroundAnimationStyle.LAVA ->
                    lavaLamp(drawn, base, t, buffers.lava, buffers.blobs, buffers.scratch)

                PlayerBackgroundAnimationStyle.ORBITS ->
                    orbits(drawn, base, t, low.floatValue, buffers.thin(density), buffers.path, balls)

                PlayerBackgroundAnimationStyle.STARDUST ->
                    stardust(drawn, base, t, high.floatValue, buffers.path)

                // Rings leaving the cover on the bass.
                PlayerBackgroundAnimationStyle.RIPPLE ->
                    ripple(drawn, base, t, low.floatValue, ripples, fullBleed = !coverBlur)

                PlayerBackgroundAnimationStyle.ARTWORK_REACTIVE -> {
                    mesh(
                        colors,
                        t,
                        alpha = (if (coverBlur) 0.20f else 0.50f) + high.floatValue * 0.45f,
                        amplitude = (if (coverBlur) 0.12f else 0.18f) + low.floatValue * 0.34f
                    )
                    sheen(t, colors.c4.copy(alpha = 0.3f + mid.floatValue * 0.7f))
                }
            }
            // Legibility: the cover lies over the top; from the title down the colour settles.
            // A drawn scene is the picture rather than a wash under one, so it keeps far more of
            // itself --- scrimming Comic or Ripple as heavily as a photograph is what made the
            // old backdrops indistinguishable from each other.
            drawRect(
                when {
                    style.isDrawnScene -> Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.5f to base.copy(alpha = 0.10f),
                        1f to base.copy(alpha = if (dark) 0.34f else 0.40f)
                    )
                    coverBlur -> Brush.verticalGradient(
                        0f to base.copy(alpha = 0.08f),
                        0.45f to base.copy(alpha = if (dark) 0.3f else 0.4f),
                        1f to base.copy(alpha = if (dark) 0.5f else 0.6f)
                    )
                    else -> Brush.verticalGradient(
                        0f to base.copy(alpha = 0.30f),
                        0.45f to base.copy(alpha = 0.56f),
                        1f to base.copy(alpha = 0.78f)
                    )
                }
            )
        }
    }
}

private val CoverBox = 200.dp

/** How long the bands take to fall away once the music stops. */
private const val RestingSeconds = 0.1

/** How much of a new level reading is taken each frame, so the picture glides instead of jumping. */
private const val EyeSmoothing = 0.18f

/** The blurred cover grows by at most this much on the bass. */
private const val ReactiveSwell = 0.16f

/** The furthest the blurred cover drifts, in density-independent pixels. */
private const val ReactiveDriftPx = 44f

private const val RippleRings = 5

/** How many kick-born ripples can be in the air at once, and how long each lives. */
private const val RippleSlots = 12
private const val RippleLifeSeconds = 1.9f

/**
 * Keep the cover's hue but push it clear of the page, so a drawn scene reads against the surface
 * instead of dissolving into it. On a light theme that means darker; on a dark one, lighter.
 *
 * The glow tuning below is right for a wash lying under a photograph. It is wrong for a scene
 * that is itself the picture --- Comic, Ripple and Mesh were drawing pale shapes onto a pale page
 * and then having a scrim put over the top of them.
 */
private fun vivid(color: Color, dark: Boolean): Color {
    val hsl = FloatArray(3)
    androidx.core.graphics.ColorUtils.colorToHSL(color.toArgb(), hsl)
    // A black-and-white sleeve has nothing to saturate, and squeezing its swatches into a narrow
    // band left every one of them the same grey, so the scenes drew in a single flat tone. Keep
    // the lightness spread wide when there is no colour to work with.
    val grey = hsl[1] < 0.12f
    hsl[2] = when {
        grey -> hsl[2].coerceIn(0.14f, 0.86f)
        dark -> hsl[2].coerceIn(0.44f, 0.72f)
        else -> hsl[2].coerceIn(0.26f, 0.52f)
    }
    hsl[1] = (hsl[1] * 1.35f).coerceAtMost(1f)
    return Color(androidx.core.graphics.ColorUtils.HSLToColor(hsl))
}

/** Keep the cover's hue but pull its lightness into a range that glows on the page. */
private fun tune(color: Color, dark: Boolean): Color {
    val hsl = FloatArray(3)
    androidx.core.graphics.ColorUtils.colorToHSL(color.toArgb(), hsl)
    hsl[2] = if (dark) hsl[2].coerceIn(0.24f, 0.62f) else hsl[2].coerceIn(0.55f, 0.85f)
    hsl[1] = (hsl[1] * 1.12f).coerceAtMost(1f)
    return Color(androidx.core.graphics.ColorUtils.HSLToColor(hsl))
}

/**
 * Album pages' covers, handed up to the app shell so the one on screen lies under the whole
 * screen, the top bar included, instead of stopping at the page's own top edge. Every album page
 * that is composed holds its own entry ([pages], keyed by a token of its own) from its first frame
 * until it leaves, so pages crossing in a transition, or one coming back mid-slide, never take
 * each other's cover away. The shell draws the entry for the album on screen and feeds [haze],
 * which the pages' glass reads.
 */
class PageBackdrop {
    val pages = mutableStateMapOf<Any, SubsonicAlbum>()

    /** The same for artist pages and their portraits. */
    val portraits = mutableStateMapOf<Any, SubsonicArtist>()
    val haze = HazeState()

    fun albumFor(id: String?): SubsonicAlbum? = id?.let { wanted -> pages.values.firstOrNull { it.id == wanted } }
}

/** Present inside the app shell; without it (a test, a preview) the album page draws its own. */
val LocalPageBackdrop = staticCompositionLocalOf<PageBackdrop?> { null }

/**
 * The shell's half of [PageBackdrop]: the open album's blurred cover, full screen, fading in and
 * out as album pages come and go. It shows only while the page on screen is that album
 * ([shownAlbumId]), so leaving starts the fade at once. It also feeds [dockHaze], so the dock's
 * own blur still sees the cover.
 */
@Composable
fun ShellAlbumBackdrop(backdrop: PageBackdrop, shownAlbumId: String?, dockHaze: HazeState, shownArtistId: String? = null) {
    val albumOptions = LocalStyleSpec.current.pages.album
    val cover = when {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> null
        shownAlbumId != null -> backdrop.albumFor(shownAlbumId)
            ?.takeIf { albumOptions.backdrop != AlbumBackdrop.PLAIN }
            ?.let { ShellCover("album:${it.id}", it.paletteSeedHex, it.accentHex, it.artStyleIndex, it.coverArtUrl, albumOptions) }
        // How an album page's cover looks is chosen for albums; a portrait always gets the usual blur.
        else -> backdrop.portraits.values.firstOrNull { it.id == shownArtistId }
            ?.let { ShellCover("artist:${it.id}", it.paletteSeedHex, it.accentHex, it.artStyleIndex, it.coverArtUrl, AlbumPageOptions()) }
    }?.takeIf { it.url.isNotBlank() }
    // The top bar has no ground of its own, and the page's veil is thinnest just below the status
    // bar: a band the bar's own height, so its title and icons hold their contrast on any cover.
    val barBand = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp + 28.dp
    val page = MaterialTheme.colorScheme.background
    AnimatedContent(
        targetState = cover,
        contentKey = { it?.key },
        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(260)) },
        label = "shellAlbumBackdrop"
    ) { shown ->
        if (shown != null) Box(
            Modifier
                .fillMaxSize()
                .hazeSource(backdrop.haze)
                .hazeSource(dockHaze, zIndex = -1f)
                .testTag("shell_album_backdrop")
        ) {
            BlurredCoverPage(
                seedHex = shown.seedHex,
                accentHex = shown.accentHex,
                artStyleIndex = shown.artStyleIndex,
                coverArtUrl = shown.url,
                modifier = Modifier.fillMaxSize(),
                options = shown.options
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(barBand)
                    .background(Brush.verticalGradient(0f to page.copy(alpha = 0.32f), 0.7f to page.copy(alpha = 0.22f), 1f to Color.Transparent))
            )
        }
    }
}

private data class ShellCover(
    val key: String, val seedHex: String, val accentHex: String, val artStyleIndex: Int, val url: String, val options: AlbumPageOptions
)

/**
 * How tall the app's top bar is right now, status bar included. The shell keeps every page clear of
 * it; a page that wants its picture under the bar takes the room back with [underTopBar]. Read it
 * while laying out or drawing, never while composing: a page coming back with the bar is then
 * measured at the bar's real height from its first frame, and reopens where it was left.
 */
val LocalTopBarRoom = staticCompositionLocalOf<() -> Dp> { { 0.dp } }

/** Keeps this below a top bar [room] tall. */
fun Modifier.belowTopBar(room: () -> Dp): Modifier = layout { measurable, constraints ->
    val top = room().roundToPx()
    val placeable = measurable.measure(constraints.offset(vertical = -top))
    layout(placeable.width, placeable.height + top) { placeable.place(0, top) }
}

/** Undoes [belowTopBar]: the content runs on up behind the bar to the top of the screen. */
fun Modifier.underTopBar(room: () -> Dp): Modifier = layout { measurable, constraints ->
    val top = room().roundToPx()
    val placeable = measurable.measure(constraints.offset(vertical = top))
    layout(placeable.width, (placeable.height - top).coerceAtLeast(0)) { placeable.place(0, -top) }
}

/**
 * How opaque the page's veil is over its cover. [dim] 50 is [usual]; 0 lets far more of the cover
 * through but never all of it, since song titles are read on it, and 100 nearly hides it.
 */
internal fun pageVeil(usual: Float, dim: Int): Float {
    val at = dim.coerceIn(0, 100) / 50f
    return if (at <= 1f) usual * (0.6f + 0.4f * at) else usual + (0.94f - usual) * (at - 1f)
}

/**
 * The player's backdrop behind a whole page: [coverArtUrl] zoomed past the edges and blurred,
 * standing still while the page scrolls over it. The veil is the player's, a little heavier at
 * the foot where rows of small text sit. Nothing before Android 12, which has no blur.
 */
@Composable
fun BlurredCoverPage(
    seedHex: String,
    accentHex: String,
    artStyleIndex: Int,
    coverArtUrl: String,
    modifier: Modifier = Modifier,
    options: AlbumPageOptions = LocalStyleSpec.current.pages.album
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || coverArtUrl.isBlank()) return
    val page = MaterialTheme.colorScheme.background
    val dark = page.luminance() < 0.5f
    val sharp = options.backdrop == AlbumBackdrop.SHARP
    // A sharp cover has edges and lettering of its own, so it's veiled more to start with.
    fun veil(usual: Float) = page.copy(alpha = pageVeil(if (sharp) usual + 0.16f else usual, options.dim))
    BoxWithConstraints(modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        val fill = max(maxWidth / CoverBox, maxHeight / CoverBox) * 1.08f
        if (sharp) ExpressiveArtwork(
            seedHex = seedHex,
            accentHex = accentHex,
            artStyleIndex = artStyleIndex,
            coverArtUrl = coverArtUrl,
            fullBleed = true,
            modifier = Modifier.matchParentSize()
        ) else ExpressiveArtwork(
            seedHex = seedHex,
            accentHex = accentHex,
            artStyleIndex = artStyleIndex,
            coverArtUrl = coverArtUrl,
            fullBleed = true,
            modifier = Modifier
                .requiredSize(CoverBox)
                .graphicsLayer {
                    scaleX = fill
                    scaleY = fill
                }
                .blur(14.dp, BlurredEdgeTreatment.Rectangle)
        )
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        // Songs scroll over every part of it, so the top is veiled nearly as much
                        // as the foot: a bright corner of a cover swallowed the track numbers.
                        // The first stop sits under the status bar and keeps its icons readable.
                        0f to veil(0.62f),
                        0.06f to veil(if (dark) 0.34f else 0.44f),
                        0.45f to veil(if (dark) 0.46f else 0.56f),
                        1f to veil(if (dark) 0.62f else 0.72f)
                    )
                )
        )
    }
}

/** What a live scene does to the blurred cover, read fresh in the layer phase every frame. */
internal class CoverMotion(val scale: Float, val drift: Float)

@Composable
private fun BlurredCover(
    track: SubsonicTrack,
    fill: Float,
    /** Live scenes only: swell and drift, both read in the layer phase, per frame. */
    motion: (() -> CoverMotion)? = null
) {
    // Blurring a small box and scaling the cached result is far cheaper than blurring the screen.
    // The scale wraps the crossfade so the box edge never shows on track change.
    Box(
        Modifier
            .requiredSize(CoverBox)
            .graphicsLayer {
                if (motion == null) {
                    scaleX = fill
                    scaleY = fill
                } else {
                    val m = motion()
                    scaleX = fill * m.scale
                    scaleY = fill * m.scale
                    // A hand's width of drift at the loudest, and never more than that.
                    translationX = m.drift * ReactiveDriftPx * density
                    translationY = m.drift * ReactiveDriftPx * 0.6f * density
                }
            }
    ) {
        AnimatedContent(
            targetState = track,
            contentKey = { it.coverArtUrl.ifBlank { it.id } },
            transitionSpec = { (fadeIn(tween(900)) togetherWith fadeOut(tween(900))).using(SizeTransform(clip = false)) },
            label = "glowCover"
        ) { shown ->
            ExpressiveArtwork(
                seedHex = shown.paletteSeedHex,
                accentHex = shown.accentHex,
                artStyleIndex = shown.artStyleIndex,
                coverArtUrl = shown.coverArtUrl,
                fullBleed = true,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(14.dp, BlurredEdgeTreatment.Rectangle)
            )
        }
    }
}


/**
 * Rings leaving the cover on the bass.
 *
 * One set keeps travelling out of the middle so the scene is alive in a quiet passage, and each
 * kick drops another ring somewhere else on the screen. The middle set is deliberately short —
 * it is the heartbeat under the rest, not the whole picture.
 *
 * The ring colour is chosen for contrast against the ground rather than taken from the palette as
 * it comes: a cover whose colours all sit near the surface used to draw rings nobody could see.
 */
private fun DrawScope.ripple(
    c: Colors,
    base: Color,
    t: Float,
    bass: Float,
    live: FloatArray,
    fullBleed: Boolean
) {
    val centre = Offset(size.width / 2f, size.height * 0.40f)
    // Without a blurred cover underneath there is nothing at the edges, so the wash covers all.
    if (fullBleed) drawRect(Brush.linearGradient(listOf(c.c0, c.c3, c.c1)))
    drawRect(
        Brush.radialGradient(
            listOf(c.c0.copy(alpha = 0.55f), c.c3.copy(alpha = 0.26f), Color.Transparent),
            center = centre,
            radius = size.maxDimension * 0.75f
        )
    )
    // The rings sit on that wash, not on the bare surface.
    val ink = againstGround(c, washed(base, c.c0, 0.55f))

    // The heartbeat in the middle, on a short radius.
    val middleReach = size.minDimension * 0.30f
    for (i in 0 until RippleRings) {
        val phase = ((t * (0.22f + bass * 0.30f)) + i.toFloat() / RippleRings) % 1f
        val fade = 1f - phase
        drawCircle(
            color = ink,
            radius = phase * middleReach,
            center = centre,
            // Squared fade put most of a ring's life under 20% alpha, which is why rings were
            // there but nobody could see them.
            alpha = fade * (0.42f + bass * 0.40f),
            style = Stroke(width = (2f + bass * 7f) * (0.4f + fade) * density)
        )
    }

    // One ring per kick, wherever it landed, spreading and fading out.
    val reach = size.minDimension * 0.58f
    // Walk what the caller actually gave: the picker's tile passes a single ring.
    for (slot in 0 until minOf(RippleSlots, live.size / 4)) {
        val born = live[slot * 4 + 2]
        if (born <= 0f) continue
        val age = (t - born) / RippleLifeSeconds
        if (age <= 0f || age >= 1f) continue
        val strength = live[slot * 4 + 3]
        val fade = 1f - age
        drawCircle(
            color = ink,
            radius = age * reach * (0.55f + strength * 0.65f),
            center = Offset(live[slot * 4] * size.width, live[slot * 4 + 1] * size.height),
            alpha = fade * (0.40f + strength * 0.50f),
            style = Stroke(width = (2.5f + strength * 9f) * (0.3f + fade) * density)
        )
    }
}

/**
 * The palette colour that stands furthest from what a scene has actually painted, so a drawn line
 * is visible whatever the cover happens to be.
 *
 * [ground] is the colour the lines will sit on — not the bare surface. Measuring against the
 * surface was wrong: Ripple paints its own wash over the surface first, and the brightest swatch
 * it then picked for the rings was often the very colour that wash is made of, so the rings were
 * drawn in the colour they were drawn onto.
 */
internal fun againstGround(c: Colors, ground: Color): Color {
    val groundLight = ground.luminance()
    var best = c.c4
    var bestGap = -1f
    for (candidate in arrayOf(c.c0, c.c1, c.c2, c.c3, c.c4)) {
        val gap = kotlin.math.abs(candidate.luminance() - groundLight)
        if (gap > bestGap) { bestGap = gap; best = candidate }
    }
    if (bestGap > 0.22f) return best
    val hsl = FloatArray(3)
    androidx.core.graphics.ColorUtils.colorToHSL(best.toArgb(), hsl)
    hsl[2] = if (groundLight < 0.5f) 0.86f else 0.16f
    return Color(androidx.core.graphics.ColorUtils.HSLToColor(hsl))
}

/** What a translucent wash of [over] actually leaves on [under], for measuring contrast against. */
private fun washed(under: Color, over: Color, amount: Float): Color = lerp(under, over, amount)

internal fun fract(v: Float): Float = v - kotlin.math.floor(v)

internal fun DrawScope.blob(color: Color, cx: Float, cy: Float, radius: Float, alpha: Float) {
    val center = Offset(cx * size.width, cy * size.height)
    drawCircle(
        Brush.radialGradient(
            0f to color.copy(alpha = alpha),
            0.55f to color.copy(alpha = alpha * 0.45f),
            1f to color.copy(alpha = 0f),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}

/**
 * Mesh gradient: five large blobs, each starting where its colour sits on the cover and wandering
 * on its own Lissajous path (periods of roughly 15–30 s) so the field keeps re-mixing.
 */
internal fun DrawScope.mesh(c: Colors, t: Float, alpha: Float, amplitude: Float) {
    val r = size.maxDimension * 0.62f
    val a = amplitude
    blob(c.c0, 0.18f + a * sin(t * 0.33f), 0.16f + a * 0.8f * cos(t * 0.27f), r, alpha)
    blob(c.c1, 0.84f + a * cos(t * 0.29f + 1f), 0.20f + a * 0.9f * sin(t * 0.37f), r, alpha)
    blob(c.c2, 0.16f + a * cos(t * 0.24f + 2f), 0.78f + a * 0.7f * sin(t * 0.31f + 1f), r, alpha)
    blob(c.c3, 0.86f + a * sin(t * 0.21f + 3f), 0.82f + a * 0.8f * cos(t * 0.35f), r, alpha)
    blob(c.c4, 0.50f + a * 1.2f * sin(t * 0.19f + 4f), 0.46f + a * cos(t * 0.23f + 2f), r * 0.8f, alpha * 0.8f)
}

/** A soft diagonal band of light that sweeps across every ~12 s, like light on velvet. */
internal fun DrawScope.sheen(t: Float, tint: Color) {
    val travel = ((t * 0.085f) % 1f) * 2.4f - 0.7f
    val x = travel * size.width
    drawRect(
        Brush.linearGradient(
            0f to Color.Transparent,
            0.5f to Color.White.copy(alpha = 0.07f).compositeOver(tint.copy(alpha = 0.06f)),
            1f to Color.Transparent,
            start = Offset(x - size.width * 0.35f, 0f),
            end = Offset(x + size.width * 0.35f, size.height)
        )
    )
}

private fun Color.compositeOver(under: Color): Color = Color(
    red = red * alpha + under.red * (1 - alpha),
    green = green * alpha + under.green * (1 - alpha),
    blue = blue * alpha + under.blue * (1 - alpha),
    alpha = alpha + under.alpha * (1 - alpha)
)




/**
 * A still of what a backdrop does, for the picker in Appearance.
 *
 * It is drawn by the same code that draws the real thing, at a fixed moment, in the playing
 * song's own colours — so a tile shows the scene you would actually get rather than an artist's
 * impression of it. The two styles built on the blurred cover stand in with the cover's colours,
 * since a tile this size cannot show a blurred photograph meaningfully.
 */
@Composable
fun BackdropPreview(
    style: PlayerBackgroundAnimationStyle,
    palette: ArtworkPalette,
    modifier: Modifier = Modifier,
    /** The scene's clock, read while drawing: a fixed moment, or one that runs for a live tile. */
    moment: () -> Float = { PreviewMoment }
) {
    val buffers = remember { SceneBuffers() }
    val scheme = MaterialTheme.colorScheme
    val base = scheme.surface
    val dark = base.luminance() < 0.5f
    val source = palette.backdropColors()
    fun pick(i: Int) = tune(source.getOrElse(i) { source.getOrElse(i % source.size.coerceAtLeast(1)) { palette.seed } }, dark)
    val colors = Colors(pick(0), pick(1), pick(2), pick(3), pick(4))
    fun vividPick(i: Int) = vivid(source.getOrElse(i) { source.getOrElse(i % source.size.coerceAtLeast(1)) { palette.seed } }, dark)
    val drawn = Colors(vividPick(0), vividPick(1), vividPick(2), vividPick(3), vividPick(4))

    Canvas(modifier.background(base)) {
        // A moment part-way through, so every scene is caught mid-movement rather than at rest.
        val t = moment()
        when (style) {
            // The plain one: a photograph out of focus, with no structure of its own. Drawing a
            // mesh here made it look like the two scenes that do have one.
            PlayerBackgroundAnimationStyle.ARTWORK_GLOW -> drawRect(
                Brush.linearGradient(
                    listOf(colors.c0, colors.c2, colors.c3),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
            )
            PlayerBackgroundAnimationStyle.MESH_SPIN ->
                liquidGlass(drawn, t, overCover = false, buffers.glass, buffers.scratch)
            PlayerBackgroundAnimationStyle.COMIC -> comicPage(drawn, t)
            PlayerBackgroundAnimationStyle.TIDE ->
                tide(drawn, base, t, bass = 0.3f, high = 0.3f, buffers.path, buffers.thin(density))
            PlayerBackgroundAnimationStyle.LAVA ->
                lavaLamp(drawn, base, t, buffers.lava, buffers.blobs, buffers.scratch)
            PlayerBackgroundAnimationStyle.ORBITS ->
                orbits(drawn, base, t, bass = 0.3f, buffers.thin(density), buffers.path, OrbitBalls.Plain)
            PlayerBackgroundAnimationStyle.STARDUST ->
                stardust(drawn, base, t, high = 0.4f, buffers.path)
            // One off-centre ring in the tile, so it shows what the beat does.
            PlayerBackgroundAnimationStyle.RIPPLE -> ripple(
                drawn,
                base,
                t,
                bass = 0.55f,
                live = floatArrayOf(0.72f, 0.30f, t - 0.8f, 0.8f),
                fullBleed = true
            )
            // The blurred cover with the music in it: a soft ground, lit where the sound is.
            PlayerBackgroundAnimationStyle.ARTWORK_REACTIVE -> {
                drawRect(Brush.verticalGradient(listOf(colors.c0, colors.c3)))
                mesh(colors, t, alpha = 0.62f, amplitude = 0.30f)
                sheen(t, colors.c4)
            }
        }
    }
}

/** Far enough into the scene's clock that nothing is caught at its starting position. */
internal const val PreviewMoment = 2.4f

/** Keep the scenes shaded even before a cover has supplied its regional colours. */
private fun ArtworkPalette.backdropColors(): List<Color> = regions.ifEmpty { swatches }.ifEmpty {
    listOf(seed, lerp(seed, Color.White, 0.3f), lerp(seed, Color.Black, 0.25f),
        lerp(seed, Color.Black, 0.45f), lerp(seed, Color.White, 0.55f))
}
