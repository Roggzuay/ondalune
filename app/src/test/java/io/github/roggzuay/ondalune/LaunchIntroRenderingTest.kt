package io.github.roggzuay.ondalune

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import io.github.roggzuay.ondalune.ui.screens.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Actual Canvas/painter and Home layers, independent of an emulator's video encoder. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LaunchIntroRenderingTest {
    @get:Rule val compose = createComposeRule()
    @After fun cleanup() = OndaluneLaunchIntroTracker.resetForTesting()

    @Test fun returningLogoAndHomeDrawDistinctIntermediateFramesAndFinish() {
        OndaluneLaunchIntroTracker.resetForTesting()
        OndaluneLaunchIntroTracker.shouldPlayIntroOnColdStart(false)
        OndaluneLaunchIntroTracker.splashGone.value = true
        compose.mainClock.autoAdvance = false
        var showing by mutableStateOf(true)
        var finished = 0
        compose.setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                CompositionLocalProvider(LocalLaunchReveal provides { OndaluneLaunchIntroTracker.homeReveal }) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).testTag("launch_picture")) {
                        YourMixHero(mixOf(8), { null }, {}, {}, {})
                        if (showing) OndaluneAnimatedLaunchIntroOverlay {
                            showing = false
                            finished++
                            OndaluneLaunchIntroTracker.markCompleted()
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        while (OndaluneLaunchIntroTracker.homeReveal == 0f && compose.mainClock.currentTime < 5_000L) {
            compose.mainClock.advanceTimeBy(16)
            compose.waitForIdle()
        }
        assertTrue(OndaluneLaunchIntroTracker.homeReveal in 0.001f..0.3f)
        assertEquals(0, finished)
        val frames = mutableSetOf<Int>()
        for (step in 0..6) {
            val bitmap = compose.onNodeWithTag("launch_picture").captureToImage().asAndroidBitmap()
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            frames += pixels.contentHashCode()
            System.getenv("ONDALUNE_SHOTS")?.let { path ->
                File(path, "launch-frame-$step.png").apply { parentFile.mkdirs() }.outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
            compose.mainClock.advanceTimeBy(96)
            compose.waitForIdle()
        }
        assertEquals("the returning logo and arriving Home change every captured frame", 7, frames.size)
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        assertEquals(1, finished)
        assertEquals(1f, OndaluneLaunchIntroTracker.homeReveal)
        assertTrue(OndaluneLaunchIntroTracker.settled.value)
    }

    @Test fun interruptedIntroCompletesOnceAndRestoresHome() {
        OndaluneLaunchIntroTracker.resetForTesting()
        OndaluneLaunchIntroTracker.shouldPlayIntroOnColdStart(false)
        OndaluneLaunchIntroTracker.splashGone.value = true
        compose.mainClock.autoAdvance = false
        var showing by mutableStateOf(true)
        var finished = 0
        compose.setContent {
            MaterialTheme {
                if (showing) OndaluneAnimatedLaunchIntroOverlay {
                    finished++
                    OndaluneLaunchIntroTracker.markCompleted()
                }
            }
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(100)
        compose.waitForIdle()
        compose.runOnIdle { showing = false }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(16)
        compose.waitForIdle()
        assertEquals(1, finished)
        assertEquals(1f, OndaluneLaunchIntroTracker.homeReveal)
        compose.mainClock.advanceTimeBy(3_000)
        compose.waitForIdle()
        assertEquals(1, finished)
    }
}
