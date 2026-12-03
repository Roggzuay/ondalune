package io.github.roggzuay.ondalune.data.local

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Hands files the user chose to share (a now-playing card, a diagnostic report) to the app they
 * pick. Separate from the updater's provider, which the F-Droid and Play builds leave out, so
 * sharing works in every build. Serves only `cacheDir/shared/`.
 */
class ShareFileProvider : FileProvider() {
    companion object {
        fun authority(context: Context) = "${context.packageName}.share"

        fun uriFor(context: Context, file: File): Uri = getUriForFile(context, authority(context), file)
    }
}
