package io.github.roggzuay.ondalune

import android.graphics.Bitmap
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.PlayerBackgroundAnimationStyle
import io.github.roggzuay.ondalune.ui.components.BackdropPreview
import io.github.roggzuay.ondalune.ui.theme.ArtworkPalette
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BackdropRenderingTest {
    @get:Rule val compose = createComposeRule()
    private var style by mutableStateOf(PlayerBackgroundAnimationStyle.COMIC)
    private var moment by mutableStateOf(0f)

    private fun renderAll(emptyPalette: Boolean = false) {
        val palette = ArtworkPalette(Color(0xFFFF6B5B), if (emptyPalette) emptyList() else listOf(
            Color(0xFFEF6C42), Color(0xFF427D87), Color(0xFFD8B978), Color(0xFF854D65), Color(0xFFBBD4CB)
        ))
        compose.setContent {
            MaterialTheme(colorScheme = androidx.compose.material3.darkColorScheme()) {
                BackdropPreview(style, palette, Modifier.size(180.dp, 320.dp).testTag("scene")) { moment }
            }
        }
        val pictures = mutableSetOf<Int>()
        for (choice in PlayerBackgroundAnimationStyle.entries) {
            compose.runOnIdle { style = choice; moment = 0f }
            val first = pixels()
            assertTrue("$choice must paint a scene", first.toSet().size > 10)
            compose.runOnIdle { moment = 8f }
            val later = pixels()
            if (choice == PlayerBackgroundAnimationStyle.ARTWORK_GLOW) assertArrayEquals(first, later)
            else assertFalse("$choice must move within its scene", first.contentEquals(later))
            pictures += later.contentHashCode()
            System.getenv("ONDALUNE_SHOTS")?.let { directory ->
                val file = File(directory, "${choice.name}-${android.os.Build.VERSION.SDK_INT}-${if (emptyPalette) "fallback" else "colours"}.png")
                file.parentFile.mkdirs()
                file.outputStream().use { compose.onNodeWithTag("scene").captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
        assertEquals("all choices have their own picture", PlayerBackgroundAnimationStyle.entries.size, pictures.size)
    }

    private fun pixels(): IntArray {
        compose.waitForIdle()
        val bitmap = compose.onNodeWithTag("scene").captureToImage().asAndroidBitmap()
        return IntArray(bitmap.width * bitmap.height).also {
            bitmap.getPixels(it, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        }
    }

    @Test fun everySceneDrawsAndAnimates() = renderAll()
    @Test fun missingCoverColoursStillProduceEveryScene() = renderAll(emptyPalette = true)
    @Test @Config(sdk = [28]) fun olderAndroidUsesTheRenderingFallback() = renderAll()
}
