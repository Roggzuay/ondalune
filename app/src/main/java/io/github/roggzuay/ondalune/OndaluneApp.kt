package io.github.roggzuay.ondalune

import android.content.res.Configuration
import io.github.roggzuay.ondalune.data.model.nameDevice
import android.app.Application
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import io.github.roggzuay.ondalune.ui.viewmodel.SharedPlayer

class OndaluneApp : Application(), ImageLoaderFactory {
    val player = SharedPlayer(this)

    override fun onCreate() {
        super.onCreate()
        nameDevice(resources.configuration)
        // First, so a crash anywhere after it is kept for the next launch's report.
        io.github.roggzuay.ondalune.data.diagnostics.Diagnostics.installCrashHandler(this)
        QuickPlayActivity.publishShortcuts(this)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        nameDevice(newConfig)
    }

    /**
     * Artwork-friendly Coil setup: a large disk cache that ignores the no-cache headers many
     * Subsonic servers send for getCoverArt, so covers load once and then come from disk. It sits
     * under files rather than the cache folder, so clearing the cache doesn't send every screen
     * back to loading covers (ArtworkStore keeps the whole library's there).
     */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.25).build() }
        .diskCache {
            DiskCache.Builder()
                .directory(filesDir.resolve("artwork"))
                .maxSizeBytes(512L * 1024 * 1024)
                .build()
        }
        .respectCacheHeaders(false)
        // The lyric-search intro shows short recordings of the feature.
        .components {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) add(ImageDecoderDecoder.Factory())
            else add(GifDecoder.Factory())
        }
        .build()
}
