package io.github.roggzuay.ondalune.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos

// Keep the waves visible at their furthest point, ready to return to the logo's grooves.
internal const val IntroOutwardProgress = 0.62f

/** Only the launching shell supplies a clock; standalone components and previews are at rest. */
internal val LocalLaunchReveal = staticCompositionLocalOf<() -> Float> { { 1f } }

internal fun returningLaunchRing(index: Int, outward: Float, returning: Float, travel: Float): LaunchRing {
    val from = launchRing(index, outward, travel)
    val to = launchRing(index, 0f, travel)
    val p = (returning / 0.72f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
    return LaunchRing(
        from.radius + (to.radius - from.radius) * p,
        to.stroke,
        from.alpha + (to.alpha - from.alpha) * p
    )
}

internal fun introLogoScale(exit: Float): Float {
    val p = exit.coerceIn(0f, 1f)
    return 1f - 0.82f * p * p * (3f - 2f * p)
}

/** A short stagger, one soft overshoot, then an exact resting position. */
internal fun homeArrival(reveal: Float, order: Int): Float {
    val delay = order.coerceIn(0, 8) * 0.018f
    val t = ((reveal - delay) / (1f - delay)).coerceIn(0f, 1f)
    val remaining = 1f - t
    return 1f - remaining * remaining * remaining * cos(t * Math.PI.toFloat() * 1.5f)
}

/** Read the clock in the layer: the already laid-out Home flies into place without recomposing. */
@Composable
internal fun Modifier.launchArrival(x: Dp = 0.dp, y: Dp = 0.dp, order: Int = 0): Modifier {
    val reveal = LocalLaunchReveal.current
    return graphicsLayer {
        val arrived = homeArrival(reveal(), order)
        translationX = x.toPx() * (1f - arrived)
        translationY = y.toPx() * (1f - arrived)
        scaleX = 0.8f + 0.2f * arrived
        scaleY = scaleX
        alpha = arrived.coerceIn(0f, 1f)
    }
}
