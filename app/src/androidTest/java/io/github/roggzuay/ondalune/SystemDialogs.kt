package io.github.roggzuay.ondalune

import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry

/**
 * A slow emulator can leave "… isn't responding" standing over the app from its own start. Taps
 * inside the app still land, but Back and the clipboard go to whatever has the focus. This presses
 * Wait on it, as a person would, and returns once no such dialog is in front.
 */
internal fun clearSystemDialogs() {
    val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
    repeat(20) {
        val wait = automation.rootInActiveWindow?.findAccessibilityNodeInfosByViewId("android:id/aerr_wait")?.firstOrNull() ?: return
        android.util.Log.w("SystemDialogs", "pressing Wait on ${automation.rootInActiveWindow?.window?.title}")
        wait.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        Thread.sleep(500)
    }
}

/** For `whats_new_seen`: a device that had an older version installed opens the guide over the app. */
internal val guideVersion = io.github.roggzuay.ondalune.ui.components.releaseNumber(BuildConfig.VERSION_NAME)
