package io.github.roggzuay.ondalune.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import io.github.roggzuay.ondalune.data.model.RepeatMode
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.theme.LocalReducedMotion
import io.github.roggzuay.ondalune.ui.theme.artworkCacheKey

/** The ball in the middle, and the two that circle it. */
internal const val OrbitBallCount = 3

/**
 * What plays after [current], nearest first, by the same rules the player moves on with: the same
 * song on repeat-one, round to the top of the queue on repeat-all, and otherwise only what the
 * queue still holds. Fewer than [count] when the queue is about to end.
 */
internal fun upcomingTracks(
    queue: List<SubsonicTrack>,
    current: SubsonicTrack,
    repeat: RepeatMode,
    count: Int = OrbitBallCount
): List<SubsonicTrack> {
    if (repeat == RepeatMode.ONE) return listOf(current)
    if (queue.isEmpty()) return emptyList()
    val at = queue.indexOfFirst { it.id == current.id }
    return (1..count).mapNotNull { step ->
        if (repeat == RepeatMode.ALL) queue[(at + step).mod(queue.size)] else queue.getOrNull(at + step)
    }
}

/** Whether the songs moved up by one: what was to come second is now next. */
internal fun movedUpOne(before: List<String>, now: List<String>): Boolean =
    before != now && before.size > 1 && now.isNotEmpty() && before[1] == now[0]

/** A cover made ready to fill a ball, once, so drawing it on every frame allocates nothing. */
internal class OrbitCover(bitmap: ImageBitmap) {
    val brush = ShaderBrush(ImageShader(bitmap))
    val centre = Offset(bitmap.width / 2f, bitmap.height / 2f)
    val radius = minOf(bitmap.width, bitmap.height) / 2f
}

/** What the three balls show. [cover] and [shift] are read while drawing. */
internal interface OrbitBalls {
    /** The cover on ball [i], 0 in the middle, or null for a plain glossy ball. */
    fun cover(i: Int): OrbitCover?

    /** 1 just after the queue moved on, falling to 0 as each ball takes the place ahead of it. */
    val shift: Float

    object Plain : OrbitBalls {
        override fun cover(i: Int): OrbitCover? = null
        override val shift get() = 0f
    }
}

/** Loads the covers of [upcoming] while [wanted], and moves them up a place when the song changes. */
@Composable
internal fun rememberOrbitBalls(upcoming: List<SubsonicTrack>, wanted: Boolean): OrbitBalls {
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current
    val covers = remember { mutableStateMapOf<String, OrbitCover>() }
    val shown = if (wanted) upcoming.take(OrbitBallCount) else emptyList()
    val ids = shown.map { it.id }
    val urls = shown.map { it.coverArtUrl }

    val before = remember { arrayOf(ids) }
    val shift = remember(ids) {
        Animatable(if (!reducedMotion && movedUpOne(before[0], ids)) 1f else 0f)
    }
    SideEffect { before[0] = ids }
    LaunchedEffect(shift) { shift.animateTo(0f, tween(1100, easing = FastOutSlowInEasing)) }

    LaunchedEffect(urls) {
        covers.keys.retainAll(urls.toSet())
        for (url in urls.distinct()) {
            if (url.isBlank() || url in covers) continue
            val key = artworkCacheKey(url)
            // Its own place in memory: this small copy must not stand in for the player's cover.
            val request = ImageRequest.Builder(context).data(url)
                .memoryCacheKey("$key#orbit").diskCacheKey(key).size(OrbitCoverPx).build()
            val loaded = context.imageLoader.execute(request) as? SuccessResult ?: continue
            covers[url] = OrbitCover(loaded.drawable.toBitmap().asImageBitmap())
        }
    }
    return remember(urls, shift) {
        object : OrbitBalls {
            override fun cover(i: Int): OrbitCover? = urls.getOrNull(i)?.let { covers[it] }
            override val shift get() = shift.value
        }
    }
}

private const val OrbitCoverPx = 420
